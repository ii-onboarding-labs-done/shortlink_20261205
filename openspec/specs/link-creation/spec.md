# link-creation Specification

## Purpose

Lets an authenticated owner turn a long URL into a short, shareable link code that is guaranteed valid, unpredictable, and immediately usable once created.

## Requirements

### Requirement: Create a short link
The system SHALL let an authenticated owner create a short link from a target URL and an optional lifetime, returning the full short address. The use case is `CreateLinkUseCase.execute(command): result`, backed by `SaveLinkPort.create(link)` (may raise `CodeCollisionException`) and config-driven code/URL limits. The owner identity is supplied by the inbound token, not established here.

#### Scenario: Create with explicit lifetime
- **GIVEN** an authenticated owner and a valid URL
- **WHEN** the owner creates a link with a lifetime of 7 days
- **THEN** the system returns a short address whose expiry is 7 days from creation

#### Scenario: Create with default lifetime
- **GIVEN** an authenticated owner and a valid URL
- **WHEN** the owner creates a link without a lifetime
- **THEN** the system applies the configured default lifetime

#### Scenario: Created link is immediately usable
- **GIVEN** a link that was just created successfully
- **WHEN** a visitor requests its short code
- **THEN** the system redirects to the target URL

### Requirement: Validate target URL scheme and host
The system SHALL reject URLs whose scheme is not in the configured allow-list (default `http`, `https`) and SHALL reject hosts that are literal internal or reserved addresses (private IPv4/IPv6 ranges, loopback, link-local, metadata endpoints, `localhost`/`.local`/`.internal` names). Validation is literal only — no DNS resolution — and produces an invalid-URL error.

#### Scenario: Dangerous scheme rejected
- **GIVEN** an authenticated owner
- **WHEN** the owner submits a `javascript:` or `data:` URL
- **THEN** the system rejects it as invalid and does not create a link

#### Scenario: Internal address rejected
- **GIVEN** an authenticated owner
- **WHEN** the owner submits `http://169.254.169.254/latest/meta-data` or `http://10.0.0.5/`
- **THEN** the system rejects it as invalid and does not create a link

#### Scenario: Ordinary public URL accepted
- **GIVEN** an authenticated owner
- **WHEN** the owner submits `https://example.com/path?q=1`
- **THEN** the system accepts it and creates a link

### Requirement: Unpredictable short code generation
The system SHALL generate short codes randomly from a configured alphabet and length, such that codes are not sequentially predictable. Code length SHALL be configured so that collisions are negligible, and a collision SHALL be retried with a new code up to a bounded number of attempts before failing.

#### Scenario: Non-sequential codes
- **GIVEN** several links created in succession
- **WHEN** their codes are compared
- **THEN** the codes do not form an ascending or predictable sequence

#### Scenario: Collision retried
- **GIVEN** a generated code that already exists
- **WHEN** the system attempts to persist the new link
- **THEN** it generates another code and retries, succeeding on a free code

### Requirement: No half-created links
A link SHALL be considered created only after its complete record is durably written in a single atomic insert guarded by a unique constraint on the code. There SHALL be no intermediate "pending" state; a link is either fully created and usable or not created at all.

#### Scenario: Atomic creation
- **GIVEN** a create request that passes validation
- **WHEN** persistence completes
- **THEN** the link record exists in full and the owner receives a success response

#### Scenario: No usable partial link on failure
- **GIVEN** a create request whose persistence fails
- **WHEN** the operation ends
- **THEN** no usable link exists for any code and the owner receives an error

### Requirement: Codes are never reused
Because links are stored append-only and never deleted, and the code column is unique, a short code SHALL never be reassigned to a different link.

#### Scenario: Code uniqueness over time
- **GIVEN** a code that was ever issued to a link
- **WHEN** any later link is created
- **THEN** that code is not issued again
