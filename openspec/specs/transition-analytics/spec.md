# transition-analytics Specification

## Purpose

Records each successful transition as a best-effort event and reports owner-scoped aggregate statistics over those events.

## Requirements

### Requirement: Record successful transitions asynchronously
On each redirect decision, the system SHALL publish an application event `TransitionRecordedEvent` (payload: requestId, linkId, occurredAt, source, device) and SHALL persist it via a plain asynchronous event listener calling `RecordTransitionPort.record(record)` through `SaveLinkPort`-style persistence. The redirect SHALL NOT wait for recording. A bounded queue SHALL discard-and-log (with the request id) when saturated, rather than block the caller.

#### Scenario: Successful transition recorded
- **GIVEN** a visitor is redirected to an active link
- **WHEN** recording completes
- **THEN** a transition fact exists with its request id, time, source, and device

#### Scenario: Recording failure does not affect redirect
- **GIVEN** the persistence of a transition fact fails
- **WHEN** the visitor's redirect was already returned
- **THEN** the redirect succeeded and the failure is only logged

#### Scenario: Saturation drops rather than blocks
- **GIVEN** the recording queue is full under peak load
- **WHEN** a new transition is published
- **THEN** it is discarded with a log entry and the redirect is not delayed

### Requirement: Accept bounded loss of transition facts
The system MAY permanently lose some transition facts under brief failures or peak load. The acceptable tolerance is best-effort recording with no retry and no deduplication; lost facts SHALL be observable in logs by request id, and the failed-share metric SHALL exclude lost facts (it covers refused redirects only).

#### Scenario: Loss is bounded and logged
- **GIVEN** a transition fact is lost to a recording failure
- **WHEN** operators investigate
- **THEN** a log entry exists identifying the request id of the lost fact

### Requirement: Owner-only aggregated statistics
The system SHALL provide `GetStatsUseCase.execute(query): view` for the link owner only, returning total transitions, counts by day (UTC), by source, and by device over an optional period. A caller who does not own the link SHALL receive not-found. Counts SHALL be computed over successfully recorded transition facts.

#### Scenario: Owner reads stats
- **GIVEN** an owner whose link has recorded transitions
- **WHEN** the owner requests statistics
- **THEN** the system returns totals and breakdowns by day, source, and device

#### Scenario: Non-owner denied
- **GIVEN** a link owned by someone else
- **WHEN** a caller requests its statistics
- **THEN** the system responds with not-found

### Requirement: Day bucketing in UTC
The by-day breakdown SHALL bucket transitions by calendar day in UTC.

#### Scenario: Day boundary in UTC
- **GIVEN** a transition recorded at 23:59 UTC
- **WHEN** statistics are requested
- **THEN** it is counted under that UTC date
