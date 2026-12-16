# Spec Delta

## ADDED Requirements

### Requirement: Application templates SHALL generate frontend-side per-actor artifacts for frontend actors only
The application templates SHALL generate `frontend-react/<actor>/*`, `e2e/<actor>/pom.xml` and the launcher
`Run And Open … Frontend.launch` for frontend actors only (see capability `actor-frontend-selection`). The per-actor Handlebars
loops of `frontend-react/pom.xml.hbs`, `frontend-react/README.adoc.hbs`, `e2e/pom.xml.hbs`, `karaf-features/pom.xml.hbs`,
`feature.xml.model-bundles.fragment.hbs` and `model/pipeline.yaml.hbs` SHALL iterate `(frontendActorTypes actorTypes)`.
The `build-frontend-react` and `build-e2e` module profiles of `pom.xml.hbs`, the frontend dependency and bundle
and the UI generators SHALL additionally require `(hasFrontendActors model)`. Output for models without SYSTEM actors
SHALL be byte-identical to the output before this change.

#### Scenario: SYSTEM actor in the aggregators
- **WHEN** the model has HUMAN actor `H` and SYSTEM actor `S`, `systemActorFrontends` unset
- **THEN** the aggregator poms, README, Karaf pom/feature and `pipeline.yaml` list `H` and not `S`

#### Scenario: No frontend actor
- **WHEN** the model has only SYSTEM actors
- **THEN** the application pom has no `build-frontend-react`/`build-e2e` profile and no UI generator is declared
