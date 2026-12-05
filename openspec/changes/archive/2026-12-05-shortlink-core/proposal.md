# Proposal

## Why

We need an internal short-link service that turns long URLs into short codes, redirects visitors, and reports per-link traffic — while staying fast under campaign peaks and keeping analytics off the redirect hot path. Nothing exists yet; this change establishes the full hexagonal skeleton and the five core use cases described in `lab.md`.

## What Changes

- Introduce a Kotlin/Spring Boot 4 service with strict `domain <- application <- adapter/config` layering, guarded by ArchUnit.
- Add five use cases: create link, redirect, record transition (async), get stats, deactivate link.
- Add domain value objects and services: `Url` (validated value object), `UrlPolicy` (scheme allow-list + literal internal-address rejection), `ShortCodeGenerator` (unpredictable, config-driven alphabet/length), `TransitionClassifier` (device/source classification), `Link` aggregate with `eligibility`/`deactivate`.
- Add outbound ports: `SaveLinkPort` (`create`/`save`), `LinkReadPort`, `RecordTransitionPort`, `StatsQueryPort`, `CounterPort`.
- Async, best-effort transition recording via an application event (`TransitionRecordedEvent`) consumed by a plain `@EventListener @Async` handler with a bounded executor (discard + log on rejection). No broker, no outbox, no dedup.
- Persist links and transition facts append-only (single-row INSERT, unique code) — codes are never reused; no deletes.
- Add observability: business counters (`transitions.success`, `transitions.refused{reason}`) via `CounterPort`; request id generated at the inbound adapter and carried through async stages.

**Out of scope** (per `lab.md`): authentication/authorization enforcement (owner arrives in a token from the gateway), UI, geolocation, A/B, billing, custom slugs, hit limits, arbitrary metadata, link edits other than deactivation, scheduled deletion, and any cache (DB-only read path this iteration).

## Capabilities

### New Capabilities

- `link-creation`: Create a short link from a URL with optional TTL — URL validation (scheme allow-list, literal internal-address rejection), unpredictable code generation with collision retry, and atomic "no half-created links" persistence.
- `link-redirect`: Resolve a code and decide redirect vs. refusal using current eligibility (not-found / expired / deactivated), independent of analytics.
- `link-lifecycle`: Owner-initiated, idempotent deactivation; statistics are preserved and the code is never reused.
- `transition-analytics`: Best-effort asynchronous recording of successful transitions and owner-only aggregated statistics (total, by day in UTC, by source, by device).

### Modified Capabilities

<!-- None: greenfield project, no existing specs. -->

## Impact

- **Layers affected**: `domain` (new models, services, exceptions), `application` (ports in/out, use cases, one application event + async handler, DTOs), `adapter.inbound` (web controllers), `adapter.outbound` (persistence, counters), `config` (DI, async executor, properties).
- **Ports**: new inbound `CreateLinkUseCase`, `RedirectUseCase`, `GetStatsUseCase`, `DeactivateLinkUseCase`; new outbound `SaveLinkPort`, `LinkReadPort`, `RecordTransitionPort`, `StatsQueryPort`, `CounterPort`.
- **Domain events / counters**: no domain events (redirect is read-only, deactivation has no downstream effect). One application event `TransitionRecordedEvent` for the async recording pipeline. Counters are approximate/analytics — no dedup; the acceptable tolerance is that some successful transitions may never be counted (bounded by logging drops with the request id).
- **Delivery guarantee**: best-effort, at-most-once-ish fire-and-forget for transition facts. No outbox (no business transaction exists on the redirect read path). Stats are exact over recorded facts; the owner-facing total may undercount.
- **ArchUnit rules**: dependency direction, domain framework ban, application→adapter/config ban, inbound-adapter-depends-only-on-inbound-ports, `adapter.inbound` must not depend on outbound ports, no `infrastructure` package.
- **Dependencies**: Spring Boot Web + Validation, Jackson Kotlin, Kotlin reflect (already in `pom.xml`); add persistence and ArchUnit/Testcontainers test dependencies during implementation.
- **APIs**: `POST /links`, `GET /{code}`, `GET /links/{code}/stats`, `POST /links/{code}/deactivate`.
- **Persistence**: new `links` and `transitions` tables; unique index on `links.code`.
