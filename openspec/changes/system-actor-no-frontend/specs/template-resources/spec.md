# Spec Delta

## ADDED Requirements

### Requirement: The registry SHALL gate frontend-side entries by frontend actor and validated parameter
The registry `fullstack-project.yaml` SHALL gate its frontend-side entries as follows: the 5 per-actor frontend-side entries (`frontend-react/actor/.generator-ignore`,
`frontend-react/actor/pom.xml`, `frontend-react/actor/generator-parameter.properties`, `e2e/actor/pom.xml`,
`launcher/RunFrontend.launch`) SHALL append `&& #systemActorFrontendsValid(#model) && #isFrontendActor(#actorType)`
to their existing condition; the 10 other `frontend-react/*` and `e2e/*` entries SHALL append
`&& #systemActorFrontendsValid(#model) && #hasFrontendActors(#model)`. The validating helper SHALL be evaluated
only after the module flag (SpEL short-circuit) and SHALL NOT be called from Handlebars.

#### Scenario: Module off, parameter inert
- **WHEN** the frontend, e2e and launcher modules are all disabled and `systemActorFrontends` names an unknown actor
- **THEN** generation succeeds and creates no `frontend-react/`, `e2e/` or `launcher/` file

#### Scenario: Unknown entry with the frontend module on
- **WHEN** the frontend module is enabled and `systemActorFrontends` names an unknown actor
- **THEN** generation fails with the ERROR message of `systemActorFrontendsValid`
