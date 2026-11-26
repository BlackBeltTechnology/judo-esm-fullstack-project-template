## ADDED Requirements

### Requirement: The served context path does not identify the frontend implementation

The context path a generated frontend actor is served on SHALL be determined by the model and the
actor alone. It SHALL NOT encode which frontend implementation was declared. Two projects that
declare different implementations of the same model and actor SHALL therefore serve their actor at
the same context path.

This follows from the runtime being declared alone: two implementations of one actor can no longer
be generated into one deployment, so no path needs to distinguish them. A project that needs both
reachable at once deploys them separately, and the separation is a property of the deployment, not
of the path.

#### Scenario: Runtime actor is served at the model and actor path

- **WHEN** a project declares `frontendType=runtime` and is generated with more than one actor
- **THEN** each runtime actor is served at the context path formed from the model and that actor
- **AND** no segment of that path names the frontend implementation

#### Scenario: Declared implementation does not move the actor

- **GIVEN** two projects for the same model and actor, one declaring `frontendType=react` and one
  declaring `frontendType=runtime`
- **WHEN** both are generated
- **THEN** both serve that actor at the same context path

#### Scenario: Single-actor mode is unaffected

- **WHEN** a project declaring `frontendType=runtime` is generated in single-actor mode
- **THEN** the runtime actor owns the configured root path exactly as a declared React actor would
- **AND** no implementation-specific segment is introduced

#### Scenario: Classic multiplicity behaviour is untouched

- **WHEN** the context path of a classic generated frontend is resolved
- **THEN** it is resolved exactly as it was before this change, including its existing
  multiplicity-dependent postfix
