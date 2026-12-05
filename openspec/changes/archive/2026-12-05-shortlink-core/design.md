# Design

## Context

See `proposal.md` — Why. Constraints that shape the approach come from `AGENTS.md` (layering `domain <- application <- adapter/config`, ports & adapters, ArchUnit-enforced) and `lab.md`. Greenfield: no existing source under `src/`. Spring Boot 4.1, Kotlin 2.2, Java 21 with the Kotlin Spring compiler plugin already configured in `pom.xml`.

## Goals / Non-Goals

**Goals:**
- A full hexagonal skeleton whose layer boundaries are enforceable by ArchUnit from day one.
- DB-only read path (no cache) that still meets the "redirect does not depend on analytics" requirement by construction.
- Async, best-effort transition recording that never blocks the redirect.
- A pure, testable domain that owns URL policy, code generation policy, classification, and link eligibility.

**Non-Goals:**
- Any cache (explicitly deferred; see Decisions).
- Exactly-once or at-least-once guarantees for transition facts.
- Authentication/authorization enforcement (owner comes from a gateway token).
- Multi-node/distributed coordination; single service instance assumed.

## Decisions

### D1. No cache — DB-only redirect path
See thread discussion in the change history. Expiry is a pure function of `now`; the only non-time state change is deactivation. Without a cache there is no eviction, no TTL, no stale-active window, and the "cache unavailable does not break redirect" requirement holds by construction. Alternatives: read-through cache with post-commit evict + TTL backstop (rejected as unnecessary complexity for this scope); cache with TTL only (rejected — violates "after deactivation, no redirect").

### D2. `TransitionEvent` is an application event, not a domain event
The redirect path only reads; there is no aggregate state change, so there is no domain event. "A transition happened" is orchestration knowledge, so `TransitionRecordedEvent` is published by `RedirectService` via `ApplicationEventPublisher` and consumed by an application handler. Alternative: domain event minted by `Link` (rejected — no state change on redirect).

### D3. Plain `@EventListener @Async` (not `@TransactionalEventListener`)
The redirect read path has no transaction, so `@TransactionalEventListener(AFTER_COMMIT)` would never fire. The handler is a plain `@EventListener` + `@Async`. Async executor (configured in `config`) is bounded and uses a discard-and-log rejection handler; it must never use `CallerRunsPolicy`/`AbortPolicy`, which would run on or throw to the redirect thread.

### D4. Event and port-input are distinct types
`TransitionRecordedEvent` (event) is mapped by `TransitionRecordedEventHandler` to `TransitionRecordDto` (port input, top-level `data class` in `application/port/outbound`). The event may grow without changing the persistence contract; the handler is the seam that absorbs such changes. Alternative: reuse one type (rejected — couples event evolution to the storage schema).

### D5. Uniqueness guarantee is the DB unique index; retry loop lives in the use case
`CreateLinkService` generates a code and calls `SaveLinkPort.create`; a unique-constraint violation is mapped by the adapter to `CodeCollisionException`, which the use case catches and retries with a fresh code (bounded attempts). Pre-checks are not a guarantee (TOCTOU). Code generation in the adapter is rejected (business rule leakage). Alternatives: domain `exists?` pre-check (rejected as the guarantee — race); retry inside the adapter (rejected — needs the generator in the adapter).

### D6. `UrlPolicy` is literal-only, no DNS
We redirect; the browser fetches. Literal checks for private/reserved IP literals, loopback/link-local, metadata endpoints, and `localhost`/`.local`/`.internal` cover the stated threat. DNS resolution would need a network port (not pure) and is racy. Scheme allow-list is config; private-range constants are a domain safety floor (deliberate asymmetry with `ruHosts`, which is config because it is a tunable business classification).

### D7. `Url` is a validated value object with a safe-log form
`Url.tryParse(raw): Url?` is the shared syntactic parser (also used by `TransitionClassifier`, mapping failure to `UNKNOWN`). `UrlPolicy.validate(raw): Url` adds scheme/host policy. `Link.targetUrl` is a `Url`, so validity is enforced by type. `Url.safe()` yields host + redacted path/query so logs never contain full URLs (lab L44).

### D8. Stats computed in SQL, shaped in the use case
`StatsQueryPort` exposes `countTotal`, `countByDay`, `countBySource`, `countByDevice` returning already-grouped rows; the use case assembles the view. No domain aggregator. Day buckets use `date_trunc('day', occurred_at)` in UTC. Alternative: load raw events and aggregate in memory (rejected at scale); single dimension-param method (rejected — loses row typing).

### D9. Ownership rejection collapses to not-found
`Link.isOwnedBy(ownerId)` is a domain predicate; the use case turns (missing link) OR (not owner) into the same `NotFound` outcome (404). No `ForbiddenException`; ownership is not disclosed. Redirect refusals: not-found 404; expired and deactivated 410 Gone.

### D10. Deactivation via load-modify-save with idempotent domain transition
`lab.md` makes everything except `active` immutable post-create, so a full `SaveLinkPort.save(link)` is safe (no lost-update to clobber). `Link.deactivate()` is a no-op when already inactive, giving idempotency in the domain. Alternative: dedicated `updateActive(code,false)` port (rejected — bypasses the aggregate and its idempotency rule).

## Package Placement

```
com.example.shortlink
├── domain
│   ├── model
│   │   ├── Link.kt               (aggregate: eligibility, deactivate, isOwnedBy)
│   │   ├── Url.kt                (value object: tryParse, safe)
│   │   ├── DeviceType.kt         (MOBILE, DESKTOP, TABLET, OTHER, UNKNOWN, EMPTY)
│   │   ├── TrafficSource.kt      (RUSSIA, OTHER, UNKNOWN, EMPTY)
│   │   └── Redirectability.kt    (sealed: Active | Deactivated | Expired)
│   ├── service
│   │   ├── UrlPolicy.kt          (scheme allow-list + literal internal-address block)
│   │   ├── ShortCodeGenerator.kt (alphabet/length/random policy)
│   │   └── TransitionClassifier.kt (device/source, config ruHosts)
│   └── exception
│       ├── InvalidUrlException.kt
│       └── CodeGenerationExhaustedException.kt
├── application
│   ├── port
│   │   ├── inbound
│   │   │   ├── CreateLinkUseCase.kt
│   │   │   ├── RedirectUseCase.kt
│   │   │   ├── GetStatsUseCase.kt
│   │   │   └── DeactivateLinkUseCase.kt
│   │   └── outbound
│   │       ├── SaveLinkPort.kt        (create / save)
│   │       ├── LinkReadPort.kt        (findByCode)
│   │       ├── RecordTransitionPort.kt(record)
│   │       ├── TransitionRecordDto.kt (data class — port input carrier)
│   │       ├── StatsQueryPort.kt      (countTotal/ByDay/BySource/ByDevice)
│   │       └── CounterPort.kt         (increment name+tags)
│   ├── event
│   │   └── TransitionRecordedEvent.kt
│   ├── dto
│   │   ├── CreateLinkCommand.kt, CreateLinkResultDto.kt
│   │   ├── RedirectCommand.kt, RedirectResultDto.kt
│   │   ├── GetStatsQuery.kt, LinkStatsView.kt
│   │   └── DeactivateCommand.kt, DeactivateResultDto.kt
│   └── usecase
│       ├── CreateLinkService.kt
│       ├── RedirectService.kt
│       ├── GetStatsService.kt
│       ├── DeactivateLinkService.kt
│       └── TransitionRecordedEventHandler.kt
├── adapter
│   ├── inbound/web    (LinkController, RedirectController, StatsController, DeactivateController, mappings, requestId generation)
│   └── outbound
│       ├── persistence (LinkEntity, TransitionEntity, their *Mapper, LinkPersistenceAdapter, TransitionPersistenceAdapter, StatsQueryAdapter, *Entity)
│       └── counters    (CounterAdapter)
└── config             (DI wiring, @EnableAsync + bounded executor, properties: code length/alphabet, ruHosts, default TTL, max URL length, allowed schemes, requestId policy)
```

## Flows

Create: `LinkController -> CreateLinkUseCase -> CreateLinkService -> UrlPolicy.validate -> ShortCodeGenerator.generate -> SaveLinkPort.create (retry on CodeCollisionException) -> adapter.outbound`.

Redirect + record: `RedirectController -> RedirectUseCase -> RedirectService -> LinkReadPort.findByCode -> Link.eligibility -> [Active] Link.eligibility + TransitionClassifier -> ApplicationEventPublisher.publishEvent(TransitionRecordedEvent)`. Then internally: `TransitionRecordedEvent -> TransitionRecordedEventHandler (@EventListener @Async) -> RecordTransitionPort.record -> adapter.outbound`. On refusal, `CounterPort.increment("transitions.refused", reason)` in the same redirect path.

Stats: `StatsController -> GetStatsUseCase -> GetStatsService -> LinkReadPort.findByCode (404 if absent/not owner) -> StatsQueryPort.count* -> LinkStatsView`.

Deactivate: `DeactivateController -> DeactivateLinkUseCase -> DeactivateLinkService -> LinkReadPort.findByCode (404 if absent/not owner) -> Link.deactivate -> SaveLinkPort.save`.

## Metrics

- `transitions.success` — incremented asynchronously on successful record (best-effort; approximate).
- `transitions.refused{reason=not_found|expired|deactivated}` — incremented synchronously in the redirect path.
- Failed-share = `refused / (success + refused)`; excludes dropped recordings.
- Lost facts are logged with the request id; no drop counter (deliberately removed — not consumed by any metric).

## ArchUnit rules to guard

- Dependencies point inward: `domain` <- `application` <- `adapter`/`config`.
- `domain` imports no framework packages (Spring, JPA, Jackson, Kafka).
- `application` does not reference `adapter` or `config`; allowed Spring types restricted to stereotype, transaction.annotation/event, context.event, scheduling.annotation, `ApplicationEventPublisher`.
- `adapter.inbound` controllers depend only on `port.inbound` interfaces, never on `usecase` implementations.
- `adapter.inbound` does not depend on `port.outbound` or `adapter.outbound`.
- No `infrastructure` package.

## Risks / Trade-offs

- Best-effort facts can undercount → acceptable per spec; mitigation is request-id logging.
- DB-only redirect under peak → mitigated by unique index on `code` and pool sizing; noted as the capacity knob.
- Literal-only URL check misses hostnames resolving to internal IPs → accepted (browser fetches, not the service); documented in D6.
- Lost response after successful create leaves an orphan code the owner never saw → accepted; no idempotent-create requirement in scope.
- Async executor misconfiguration could block the caller → mitigated by the discard-and-log rejection handler and a design note forbidding CallerRuns/Abort.

## Open Questions

None blocking. API field-level shapes, exact table DDL, and ArchUnit rule code are resolved during implementation within the decisions above.
