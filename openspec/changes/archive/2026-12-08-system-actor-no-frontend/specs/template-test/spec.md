# Spec Delta

## ADDED Requirements

### Requirement: SYSTEM-actor fixtures and variants SHALL be generated at build time
The `-test` module SHALL derive `target/fixtures/northwind-system.model` (`ExternalUser` SYSTEM) and
`northwind-systemonly.model` (all actors SYSTEM) from the Northwind ESM model in the `initialize` phase, in its own
directory, never in `esm/root/model`. Generation-only variants (application templates, `validateModels=false`,
launcher and e2e on) SHALL cover: `northwind-launcher`, `northwind-launcher-workflow`, `systemactor`,
`systemactor-optin`, `systemactor-workflow`, `systemactor-filtered`, `systemonly`, `systemonly-workflow`, `inert`, `upgrade`,
`upgrade-filtered`.

#### Scenario: Fixture rewrite
- **WHEN** the module is built
- **THEN** the build fails if `ExternalUser` is not SYSTEM in the first fixture or a HUMAN actor is left in the second

### Requirement: SystemActorFrontendTest SHALL assert the frontend selection on the generated trees
`SystemActorFrontendTest` SHALL assert, on the variants above: per-actor files, aggregators, UI generators (TP-8..TP-10),
opt-in equal to Northwind (TP-11), backend unchanged (TP-12), the workflow layout (TP-13), a SYSTEM-only model, in both layouts, with
every `<module>` existing (TP-14), the upgrade clean-up (TP-17), the actor-filtered run (TP-18) and the inert
parameter (TP-19).

#### Scenario: Opt-in
- **WHEN** `systemactor-optin` is compared with `northwind-launcher`
- **THEN** `frontend-react/`, `e2e/`, `launcher/`, `karaf-features/` and `model/pipeline.yaml` are byte-identical

### Requirement: The pipeline layout SHALL stay byte-identical for HUMAN-only models
`PipelineByteIdentityTest` SHALL compare `esm/root` (with `application/`) and `variants/northwind-launcher` with
`src/test/resources/baseline-pipeline`, captured from the template before this change (root `<revision>` and
version stamps normalised; `verify.groovy`, `model/*.model`, `judo-version.properties` excluded). The existing
`baseline-workflow` and `WorkflowByteIdentityTest` SHALL stay unchanged.

#### Scenario: HUMAN-only output unchanged
- **WHEN** the module is built from a clean tree
- **THEN** both comparisons pass
