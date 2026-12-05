# Tasks

Per-layer task breakdown. Each task names the package and the Kotlin files it creates or modifies. Port interfaces precede their implementations; `@EventListener`/`@Async` handler lives in `application.usecase`.

## 0. Project scaffolding

- [x] 0.1 Add dependencies to `pom.xml`: Spring Data JPA + PostgreSQL driver, ArchUnit, Testcontainers (postgres), Kotlin test. Keep existing starters. Persistence choice: **JPA** (entities live only in `adapter.outbound.persistence`; `domain` stays framework-free).
- [x] 0.2 Create `com.example.shortlink.config.ShortlinkApplication` (bootstrap) and `config/` package root.
- [x] 0.3 Add ArchUnit edge test `com.example.shortlink.arch.ArchitectureTest` with the rules from design.md (dependency direction, domain framework ban, application→adapter/config ban, inbound-adapter-only-inbound-ports, no `infrastructure`).

## 1. Domain — models

- [x] 1.1 `domain/model/Url.kt` — value object: `tryParse(raw): Url?`, safe-log form `safe()`; restricted construction.
- [x] 1.2 `domain/model/DeviceType.kt` — enum `MOBILE, DESKTOP, TABLET, OTHER, UNKNOWN, EMPTY`.
- [x] 1.3 `domain/model/TrafficSource.kt` — enum `RUSSIA, OTHER, UNKNOWN, EMPTY`.
- [x] 1.4 `domain/model/Redirectability.kt` — sealed `Active | Deactivated | Expired`.
- [x] 1.5 `domain/model/Link.kt` — aggregate: `code`, `targetUrl: Url`, `ownerId`, `expiresAt?`, `active`; `eligibility(now): Redirectability`, `deactivate()`, `isOwnedBy(ownerId)`.

## 2. Domain — services & exceptions

- [x] 2.1 `domain/service/UrlPolicy.kt` — ctor `allowedSchemes: Set<String>`; `validate(raw): Url`; `InvalidUrlException` on scheme/host violation; literal internal-address constants.
- [x] 2.2 `domain/service/ShortCodeGenerator.kt` — ctor alphabet/length/random; `generate(): String`.
- [x] 2.3 `domain/service/TransitionClassifier.kt` — ctor `ruHosts: Set<String>`; `classifyDevice(ua): DeviceType`, `classifySource(referer): TrafficSource` (reuses `Url.tryParse`).
- [x] 2.4 `domain/exception/InvalidUrlException.kt`, `domain/exception/CodeGenerationExhaustedException.kt`.

## 3. Domain tests

- [x] 3.1 Unit tests for `Url`/`UrlPolicy` (schemes, private/internal hosts, valid URL).
- [x] 3.2 Unit tests for `TransitionClassifier` (EMPTY/UNKNOWN/OTHER/RUSSIA/device matches).
- [x] 3.3 Unit tests for `Link.eligibility` / `deactivate` idempotency / `isOwnedBy`.
- [x] 3.4 Unit tests for `ShortCodeGenerator` (non-sequential, alphabet/length).

## 4. Application — ports

- [x] 4.1 `application/port/inbound/CreateLinkUseCase.kt`, `RedirectUseCase.kt`, `GetStatsUseCase.kt`, `DeactivateLinkUseCase.kt`.
- [x] 4.2 `application/port/outbound/SaveLinkPort.kt` (`create`, `save`), `LinkReadPort.kt` (`findByCode`).
- [x] 4.3 `application/port/outbound/RecordTransitionPort.kt` + `TransitionRecordDto.kt` (data class, top-level).
- [x] 4.4 `application/port/outbound/StatsQueryPort.kt` (four count methods) + `CounterPort.kt`.
- [x] 4.5 Define `CodeCollisionException` raised by `SaveLinkPort.create` (application-level exception, thrown by adapter).

## 5. Application — DTOs & event

- [x] 5.1 `application/dto/` commands/results/views: `CreateLinkCommand`, `CreateLinkResultDto`, `RedirectCommand`, `RedirectResultDto`, `GetStatsQuery`, `LinkStatsView`, `DeactivateCommand`, `DeactivateResultDto`.
- [x] 5.2 `application/event/TransitionRecordedEvent.kt`.

## 6. Application — use cases

- [x] 6.1 `application/usecase/CreateLinkService.kt` — validate → generate+retry (`CodeCollisionException`, bounded) → create.
- [x] 6.2 `application/usecase/RedirectService.kt` — read → eligibility → publish `TransitionRecordedEvent` / refuse + `CounterPort.increment("transitions.refused", reason)`.
- [x] 6.3 `application/usecase/GetStatsService.kt` — read → 404 if absent/not owner → four counts → view.
- [x] 6.4 `application/usecase/DeactivateLinkService.kt` — read → 404 if absent/not owner → `deactivate()` → save.
- [x] 6.5 `application/usecase/TransitionRecordedEventHandler.kt` — `@EventListener @Async`, map event → `TransitionRecordDto` → `RecordTransitionPort.record`; on failure log with requestId; on success increment `transitions.success` via `CounterPort`.

## 7. Application tests (mocked port.outbound)

- [x] 7.1 `CreateLinkService` — success, collision retry, exhausted attempts, invalid URL.
- [x] 7.2 `RedirectService` — redirect active, refuse not-found/expired/deactivated, publishes event, refused counter.
- [x] 7.3 `GetStatsService` / `DeactivateLinkService` — owner ok, non-owner 404, unknown 404, idempotent deactivate.
- [x] 7.4 `TransitionRecordedEventHandler` — maps and records; maps failure to log (no throw).

## 8. Adapter — inbound (web)

- [x] 8.1 `adapter/inbound/web/` controllers depending only on inbound ports: `LinkController` (POST /links), `RedirectController` (GET /{code}), `StatsController` (GET /links/{code}/stats), `DeactivateController` (POST /links/{code}/deactivate).
- [x] 8.2 Request/response DTO mappers (transport `*Request`/`*Response` → application DTOs).
- [x] 8.3 Request-id generation at the edge + propagation into `RedirectCommand`; refusal→HTTP mapping (404/410).
- [x] 8.4 Logging policy: never log full target URLs (use `Url.safe()`).

## 9. Adapter — outbound

- [x] 9.1 `adapter/outbound/persistence/` — `LinkEntity`, `LinkEntityMapper`, `LinkPersistenceAdapter` implementing `SaveLinkPort`+`LinkReadPort`; map unique-violation → `CodeCollisionException`.
- [x] 9.2 `TransitionEntity`, `TransitionEntityMapper`, `TransitionPersistenceAdapter` implementing `RecordTransitionPort`.
- [x] 9.3 `StatsQueryAdapter` implementing `StatsQueryPort` (SQL `GROUP BY`, `date_trunc('day', occurred_at)` UTC).
- [x] 9.4 `adapter/outbound/counters/CounterAdapter` implementing `CounterPort` (Micrometer).

## 10. Config

- [x] 10.1 `config/` properties: code length/alphabet, `ruHosts`, default TTL, max URL length, allowed schemes, request-id policy.
- [x] 10.2 `@EnableAsync` + bounded `ThreadPoolTaskExecutor` with discard-and-log rejection handler (never CallerRuns/Abort).
- [x] 10.3 DI wiring of domain services and application beans.

## 11. Migration & integration

- [x] 11.1 DB migration: `links` (unique `code`), `transitions` (indexed on link_id + occurred_at), append-only.
- [x] 11.2 Testcontainers integration tests for persistence adapters (create collision mapping, record, stats grouping).

## 12. Verification

- [x] 12.1 `mvn test` green, including ArchUnit and integration tests.
- [x] 12.2 Manual smoke: create → redirect → record → stats → deactivate → redirect refused (410).
