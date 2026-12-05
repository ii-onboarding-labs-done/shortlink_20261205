[lab.md](../../../../shortlink-arch/lab.md)# Architecture Rules — Hexagonal / Clean / Onion (Kotlin, Spring Boot 4.x)

This project layers three complementary ideas:

- **Clean Architecture** — the use case is the central unit of the application layer;
- **Hexagonal (Ports & Adapters)** — explicit `inbound`/`outbound` ports with dedicated adapters;
- **Onion** — strict layering with the dependency rule pointing inward only.

Architecture is **enforced by ArchUnit tests**. Changes to these rules go through a PR that updates this document and the corresponding ArchUnit rule. Substantive changes should be noted in an ADR.

## Dependency Rule

```
domain <- application <- adapter
                      <- config
```

- `domain` depends only on Kotlin stdlib, the JDK, and pure Kotlin libraries that carry no framework, transport, or I/O coupling (e.g. kotlinx-datetime).
- `application` depends **only** on `domain` plus Spring types used for DI, method-level transactions, and application-internal event handling (@Service, @Component, @Transactional, @EventListener, @TransactionalEventListener, @Async, and ApplicationEventPublisher); transport and persistence types are forbidden.
- `adapter` depends on `application` and `domain`.
- `config` may depend on all layers.
- **Core layers (`domain`, `application`) must not reference `adapter` or `config`.**
- Violations fail the build via ArchUnit.

## Package Structure

The tree below is a **vocabulary, not a checklist** — create only the packages a service actually needs.

```
com.example.<service>
├── domain
│   ├── model/          # entities, value objects, aggregates
│   ├── event/          # domain events (data classes / sealed interfaces)
│   ├── exception/      # domain exceptions
│   └── service/        # domain services (pure logic, no framework)
├── application
│   ├── port
│   │   ├── inbound/         # use case interfaces
│   │   └── outbound/        # repository / gateway / publisher interfaces
│   ├── usecase/        # port.inbound implementations (*Service) and internal event handlers (*Handler)
│   └── dto/            # commands, queries, views (data classes)
├── adapter
│   ├── inbound/
│   │   ├── web/        # controllers, filters, interceptors
│   │   ├── messaging/  # consumers
│   │   ├── cli/
│   │   └── scheduler/
│   └── outbound/
│       ├── persistence/
│       ├── client/     # external HTTP APIs
│       ├── messaging/  # event publishers
│       ├── counters/    # counter port implementations only (business counters; see Domain Events section)
│       └── cache/
└── config              # DI wiring, @Configuration, properties
```
No `infrastructure` package — its role is covered by `adapter` + `config`. Exception path: see Testing & Architecture Enforcement.

## Layer Responsibilities

### `domain`
- Business rules and invariants.
- Publishes domain events via the aggregate's event list.
- **Forbidden:** Spring, JPA, Kafka, HTTP, `@Service`, `@Component`, framework logging, framework DTOs, Jackson annotations.

### `application`
- Orchestration only: calls `domain` + `port.outbound`, and — for internal events — `ApplicationEventPublisher`. Business rules belong to `domain`.
- A use case is a scenario — an interface in `port.inbound` with an implementation in `usecase`. Closely related small scenarios may share one interface and one implementation; every `port.inbound` must have exactly one implementation bean.
- **Forbidden:** HTTP, Kafka, JPA, SQL, knowledge of transport. `@Transactional` may be applied at method level when a transactional boundary is genuinely needed; avoid class-level transactions.

### `adapter.inbound`
- Calls the application through `port.inbound`.
- Maps transport DTO → `application.dto`.
- **Forbidden:** calling `port.outbound` or `domain` directly (bypassing a use case), or invoking domain behavior. Referencing domain types in mappers is allowed.

### `adapter.outbound`
- Implements `port.outbound` (repositories, gateways, publishers, counters).
- Contains mapping between domain and persistence/transport.

### `config`
- `config` owns DI wiring and cross-cutting `@Bean` definitions. Adapters may declare their own framework wiring (e.g. a `router { }` DSL) but must not wire application or domain beans.
- Async pools, `TaskDecorator`, exception handlers, OTel, Jackson, security.

## Use Case Rules

- Prefer one public method per scenario (`execute`, `place`, `cancel`, …). Overloads or sync/async variants are acceptable when they express the same scenario.
- Write and read scenarios belong to separate use cases when they differ in responsibility. Every inbound call goes through a `port.inbound` interface. Trivial reads use a normal `port.inbound` interface + a thin class in `usecase` (e.g. `@Service class GetPaymentService(...) : GetPaymentUseCase`).
- A domain-event handler invoked from an external transport (broker listener, webhook, scheduler) is a use case and implements `port.inbound`. Event handlers used only inside the application may be plain @EventListener beans in `usecase`, not ports.
- If a use case accumulates unrelated `port.outbound` dependencies, that's usually a sign it should be split — judge by cohesion, not by a fixed count.

## Ports & Adapters Rules

- Every **domain-relevant** interaction with an external system goes through a port. Technical observability (latency, RPS, errors, tracing, health) is wired directly in `adapter` or `config`. Business counters go through `port.outbound`.
- New capability → define the port first, the adapter second.
- `port.inbound` interfaces live under `application/port/inbound`; their implementations live under `application/usecase`.
- `port.outbound` interfaces live under `application/port/outbound`; their implementations live under `adapter/outbound`.
- Controllers and listeners depend **only on the `port.inbound` interface**, never on the implementation class.
- A counter adapter lives in `counters/` regardless of its backing store (DB, cache, message broker).

## Domain Events, Counters & Logging

- The domain publishes events. Delivery is an adapter concern.
- When a delivery guarantee is required, publish within the same transaction as the business change — typically via an outbox. If a different transactional delivery mechanism is chosen, record why in an ADR.
- When event loss is acceptable and the consumer is purely internal, an in-process, post-commit asynchronous listener is sufficient; a message broker is not required.
- "What to count and in which dimension" belongs to `application.usecase` (handler), never to `domain`.
- Counter increments go through `port.outbound`. If the counter is correctness-critical (participates in an invariant or billing) and events are delivered at-least-once, deduplicate by `eventId`, with the counter write in the same transaction as the business change so dedup and increment are atomic. For approximate or analytics counters, at-least-once is acceptable — document the tolerance rather than paying for dedup; an independent transaction in a post-commit listener is fine.
- Technical metrics (latency, RPS, errors) via Micrometer / OpenTelemetry in `adapter` or `config`, **never in `domain`**.
- Audit logging is a port, not direct `log.info`.

## Kotlin & Spring Boot 4.x

- **Kotlin 2.2+, Java 21+, Spring Boot 4.x** is the baseline. Use the K2 compiler.
- Prefer `data class` for DTOs and domain events; `sealed interface` for closed hierarchies.
- Use Kotlin's `data class` and constructor properties instead of Java-style boilerplate. Lombok is not needed in this codebase. Constructor injection is idiomatic Kotlin: `class Foo(private val bar: Bar)`.
- Use **`val` by default**; `var` only when mutation is intentional and local.
- Spring's Kotlin extensions are welcome in adapters (e.g. the `org.springframework.web.servlet.function` DSL), but **no Spring types in `domain`**.
- Spring Boot 4.x brings JSpecify null-safety; use Kotlin's native `?` nullability at boundaries.
- **No field injection.** Rely on constructor injection; `@Autowired` is not needed on a single-constructor class.
- Keep Jackson annotations out of `domain`.

## Code Standards

- Explicit mappers (`*Mapper`) between layers; do not drag adapter DTOs into `domain`.
- Business transactions belong to the use case. Adapter-level transactions are allowed for adapter-specific atomicity (e.g. offset + side-effect in a listener, batched reads) and must not leak domain logic.
- Use the narrowest Kotlin visibility that works: `private`, then `internal` for implementation details that should not leave the module, then `public` for APIs.

### File naming convention
| Layer                     | Name / Suffix / Rule                                                              | Example                                |
|---------------------------|-----------------------------------------------------------------------------------|----------------------------------------|
| domain.model              | none / plain nouns                                                                | Payment, Money                         |
| domain.service            | domain-specific nouns like *Policy, *Calculator, *Validator or another plain noun |                                        |
| application.port.inbound  | *UseCase                                                                          | CreatePaymentUseCase                   |
| application.port.outbound | *Port / role name                                                                 | SavePaymentPort, PaymentEventPublisher |
| application.usecase       | *Service, *Handler (for @EventListener, @TransactionalEventListener)              | CreatePaymentService                   |
| adapter.inbound           | *Controller, *Listener, *Job                                                      | PaymentCommandListener                 |
| adapter.outbound          | *Adapter, *Publisher, *Client                                                     | PaymentPersistenceAdapter              |
| ORM model                 | *Entity                                                                           | PaymentEntity                          |
| Transport model           | *Request, *Response, *Message                                                     | PaymentEventMessage                    |
| Mapping                   | *Mapper                                                                           | PaymentEntityMapper                    |

## Testing & Architecture Enforcement

- `domain` — pure unit tests, no Spring.
- `application.usecase` — unit tests with mocked `port.outbound`.
- `adapter` — integration tests (Testcontainers for persistence and messaging).
- ArchUnit tests **should guard** at least the following (recommended rules):
  - dependency direction (`domain` ← `application` ← `adapter`/`config`);
  - `domain` does not import framework packages (Spring, JPA, Jackson, Kafka, etc.);
  - `application` does not import `adapter` or `config`;
  - Inbound adapter controllers/listeners (`adapter.inbound`) depend only on `port.inbound` interface, never on the implementation class. Internal application @EventListener / @TransactionalEventListener handlers are exempt.
  - `adapter.inbound` must not depend on `port.outbound` or `adapter.outbound`.
  - `infrastructure` is forbidden by this document and enforced by ArchUnit. Introducing one requires an ADR that updates both.
  - `application` may depend only on `domain`, `application`, Kotlin/JDK, and the whitelisted Spring types (`stereotype`, `transaction.annotation`, `transaction.event`, `context.event`, `scheduling.annotation`, `ApplicationEventPublisher`).
- ArchUnit runs on every build (`./gradlew test` / `mvn test`).

## Anti-patterns

- A single "god service" absorbing multiple scenarios.
- Business logic in controller or `adapter.outbound`.
- `domain` importing framework packages (Spring, JPA, Jackson, Kafka, …).
- A controller calling a repository directly, bypassing the use case.
- Counter or log increments inside `domain`.
- Mixing write and read scenarios in one use case when they differ in responsibility.
- Any `infrastructure` package.
