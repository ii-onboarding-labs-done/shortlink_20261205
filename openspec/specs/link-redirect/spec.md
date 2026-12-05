# link-redirect Specification

## Purpose

Resolves an incoming short code to the original URL and decides whether to redirect or refuse, based on current eligibility, without waiting on analytics.

## Requirements

### Requirement: Redirect on a redirectable link
The system SHALL resolve a short code through `RedirectUseCase.execute(command): result`, which reads the link via `LinkReadPort.findByCode(code)` and asks the `Link` aggregate for its current eligibility. When the link is active and not expired, the system SHALL redirect to the target URL without waiting for transition recording.

#### Scenario: Active link redirects
- **GIVEN** an active, non-expired link
- **WHEN** a visitor requests its short code
- **THEN** the system responds with a redirect to the target URL

#### Scenario: Redirect does not depend on analytics
- **GIVEN** the transition-recording pipeline is failing or saturated
- **WHEN** a visitor requests an active link
- **THEN** the redirect still succeeds and the visitor is not delayed

### Requirement: Refuse non-redirectable links
The system SHALL refuse to redirect when the code does not exist (404), or when the link is expired or deactivated (410 Gone). In every refusal case the system SHALL return a clear error and SHALL NOT redirect.

#### Scenario: Unknown code
- **GIVEN** no link exists for a code
- **WHEN** a visitor requests it
- **THEN** the system responds with not-found and does not redirect

#### Scenario: Expired link
- **GIVEN** a link whose expiry is in the past
- **WHEN** a visitor requests its short code
- **THEN** the system responds with 410 Gone and does not redirect

#### Scenario: Deactivated link
- **GIVEN** a link that was deactivated
- **WHEN** a visitor requests its short code
- **THEN** the system responds with 410 Gone and does not redirect

### Requirement: Expiry evaluated at request time
Eligibility SHALL be evaluated against the current time on every request from the stored expiry, so that a link stops redirecting immediately once its expiry passes, without any scheduled job.

#### Scenario: Expiry takes effect without scheduling
- **GIVEN** a link expiring at time T
- **WHEN** a request arrives after T with no maintenance job having run
- **THEN** the system refuses the redirect as expired

### Requirement: Classify transition source and device
For each successful redirect decision, the system SHALL classify the request's source and device using a pure domain classifier fed by the raw request signals. Absent signals yield `EMPTY`, unparseable signals yield `UNKNOWN`, and parseable-but-unmatched signals yield `OTHER`; other values are named categories.

#### Scenario: Absent header
- **GIVEN** a request with no user-agent and no referer
- **WHEN** a redirect is decided
- **THEN** the recorded transition's device and source are both `EMPTY`

#### Scenario: Russian referer classified
- **GIVEN** a request whose referer host is in the configured Russian hosts set
- **WHEN** a redirect is decided
- **THEN** the recorded transition's source is `RUSSIA`

#### Scenario: Unparseable referer
- **GIVEN** a request whose referer is present but not a valid URL
- **WHEN** a redirect is decided
- **THEN** the recorded transition's source is `UNKNOWN`

### Requirement: Refusal metric
Each refusal SHALL increment an approximate business counter tagged with the refusal reason (not-found, expired, deactivated) through the outbound counter port. The failed-share ratio SHALL be derived as refused / (successful + refused).

#### Scenario: Refusal counted with reason
- **GIVEN** a visitor requests an expired code
- **WHEN** the system refuses the redirect
- **THEN** the refused counter increments with reason "expired"
