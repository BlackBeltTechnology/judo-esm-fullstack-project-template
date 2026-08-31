## ADDED Requirements

### Requirement: The application locates its own resources relative to the served path

The runtime frontend application SHALL address the resources it ships with — including its UI
model — relative to the path it is actually served on, rather than to a path fixed at generation
time. Only the resource's own name SHALL be fixed by generation.

This is the same rule the application already applies to its authentication redirect targets,
applied to the rest of its self-references. Any deployment that changes the served path — the
single-actor root path being the case the template itself produces — must not require a source
edit for the application to find its own model.

#### Scenario: Model is found under a model and actor path

- **WHEN** a runtime actor is served at the context path formed from its model and actor
- **THEN** the application requests its UI model from that same path
- **AND** the request succeeds against the resources the actor's own bundle serves

#### Scenario: Model is found at the single-actor root path

- **WHEN** a runtime actor is served at the root path in single-actor mode
- **THEN** the application requests its UI model from that root path
- **AND** it does not request it from a model-and-actor path that the bundle does not serve

#### Scenario: Served path is not fixed at generation time

- **WHEN** the same generated runtime application is served from a different context path
- **THEN** it locates its UI model under the new path with no per-project source edit
