# link-lifecycle Specification

## Purpose

Lets an owner permanently stop a link from redirecting while keeping all previously collected statistics intact.

## Requirements

### Requirement: Owner deactivates own link
The system SHALL let an owner deactivate a link they own through `DeactivateLinkUseCase.execute(command): result`, which reads the link via `LinkReadPort.findByCode(code)` and persists the change via `SaveLinkPort.save(link)`. After deactivation the link SHALL no longer redirect.

#### Scenario: Owner deactivates
- **GIVEN** an active link owned by the caller
- **WHEN** the owner deactivates it
- **THEN** subsequent requests to its code are refused as deactivated

#### Scenario: Deactivation preserves statistics
- **GIVEN** a link with recorded transitions
- **WHEN** the owner deactivates it
- **THEN** its statistics remain available to the owner

### Requirement: Deactivation is idempotent
Deactivating an already-deactivated link SHALL succeed without error and without changing the outcome.

#### Scenario: Repeat deactivation
- **GIVEN** a link already deactivated
- **WHEN** the owner deactivates it again
- **THEN** the system reports success and the link remains deactivated

### Requirement: Only the owner can deactivate
A caller who does not own the link SHALL be treated as if the link does not exist (not-found), so ownership is not disclosed.

#### Scenario: Non-owner deactivation
- **GIVEN** a link owned by someone else
- **WHEN** a different authenticated owner attempts to deactivate it
- **THEN** the system responds with not-found and the link stays unchanged

#### Scenario: Unknown code deactivation
- **GIVEN** no link exists for a code
- **WHEN** an owner attempts to deactivate it
- **THEN** the system responds with not-found
