# template-test Specification

## Purpose
The `judo-esm-fullstack-project-template-test` module validates the template system by running the full code generation pipeline against the Northwind reference ESM model. It has no Java source code — it is purely a Maven-driven integration test that exercises the generator plugin with both root and application templates.

## Architecture
- Uses `judo-esm-generator-maven-plugin` with the Northwind model (`hu.blackbelt.judo.meta.esm.model.northwind`)
- Runs two generator executions:
  1. **`execute-esm-test-model-root`** — Generates root-level project files using the root template bundle, outputs to `target/test-classes/esm/root/`
  2. **`execute-esm-test-model-application`** — Generates application-level files using common + application template bundles, outputs to `target/test-classes/esm/root/application/`
- Uses `judo-version-updater-maven-plugin` in the validate phase to populate `judo-version.properties`
- Has a `generatorTest` profile (active by default) that runs `maven-invoker-plugin` to verify the generated project can itself be built
- Depends on `judo-esm-fullstack-project-template-common` and `judo-esm-fullstack-project-template-application`

## Requirements

### Requirement: Root template generation SHALL succeed against the Northwind model
Root template generation SHALL succeed against the Northwind model.

#### Scenario: Successful root generation
- **GIVEN** the Northwind ESM model and standard template parameters (HSQLDB dialect, OpenAPI annotations enabled, interceptor and E2E modules enabled)
- **WHEN** `mvn generate-sources` runs the `execute-esm-test-model-root` execution
- **THEN** files are generated in `target/test-classes/esm/root/` without errors

### Requirement: Application template generation SHALL succeed against the Northwind model
Application template generation SHALL succeed against the Northwind model.

#### Scenario: Successful application generation
- **GIVEN** the Northwind ESM model, `StoredVariableHelper` as context accessor, and Keycloak theme generation enabled
- **WHEN** `mvn generate-sources` runs the `execute-esm-test-model-application` execution
- **THEN** files are generated in `target/test-classes/esm/root/application/` without errors

### Requirement: JUDO version properties SHALL be resolved before generation
JUDO version properties SHALL be resolved before generation.

#### Scenario: Version property resolution
- **GIVEN** the `judo-version-updater-maven-plugin` is configured in the validate phase
- **WHEN** the build runs
- **THEN** `target/test-classes/esm/root/judo-version.properties` is populated with resolved JUDO platform dependency versions

### Requirement: Generated project SHALL be buildable (integration test)
Generated project SHALL be buildable (integration test).

#### Scenario: Maven invoker integration test
- **GIVEN** the `generatorTest` profile is active (default unless `-DskipGeneratorTest=true`)
- **WHEN** `maven-invoker-plugin` runs against the generated project
- **THEN** the generated project builds successfully, validating that templates produce a coherent Maven project

### Requirement: The generated Northwind project SHALL actually be built
The `generatorTest` invoker execution SHALL point `projectsDirectory` and `cloneProjectsTo` at defined paths, with
`pomIncludes` = `pom.xml`, so that the generated Northwind root project is the one invoked. The build SHALL
produce a non-empty invoker report. Today `${generatedProjectDirectory}` and `${integrationTestDirectory}` are
undefined. The invoker's goals and skip properties SHALL be stated in the pom (for example skipping the
docker images and the e2e run), so that the build is reproducible in CI.

#### Scenario: Invoker builds the generated project
- **WHEN** `mvn clean install` runs the template-test module with the `generatorTest` profile
- **THEN** `target/invoker-reports` contains a result for the generated Northwind project, and it is successful

### Requirement: The Northwind project SHALL build through the YAML pipeline by default
The template-test generator configuration (root and application) SHALL pass
`judoTatamiPipelineVersion` = `${judo-tatami-pipeline-version}` and leave `usePipeline` unset.

#### Scenario: Default generation builds on the pipeline
- **WHEN** the invoker builds the generated Northwind project
- **THEN** its model module runs `judo-pipeline-maven-plugin:execute` and the build succeeds

### Requirement: Generated content SHALL be asserted by a test
The template-test module SHALL contain a JUnit test, run in the `test` phase, that reads the generated trees and
asserts the content-level scenarios of the `model-build-pipeline` capability: no `generate` goal in module poms,
one UI generator set per actor, model inputs set, `ignoredFiles` extended, placeholders present.

#### Scenario: Content assertion fails on a regression
- **WHEN** a module pom in pipeline mode still contains `<goal>generate</goal>`
- **THEN** the template-test build fails naming that pom

### Requirement: The workflow fallback SHALL stay byte-identical
The template test SHALL generate Northwind a second time with `usePipeline=false` into a separate directory,
through both a root and an application execution. Each execution SHALL set explicit `parameterFiles`: the root
`judo-version.properties` plus a test-resource `generator-parameter.properties` holding `usePipeline=false`, the
channel projects use. It SHALL NOT use a `parameterDirectory`, which would lose `judo-version.properties`. The
default-mode executions SHALL NOT use that file. That output SHALL equal the baseline generated by the current develop template (committed as a test
resource), after excluding the derived `.generated-files*` files and replacing every
`[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+` version stamp with a constant.

#### Scenario: Opt-out generation
- **WHEN** the template test generates Northwind with `usePipeline=false`
- **THEN** no `application/model/pipeline.yaml` exists and the normalised `diff -r` against the baseline is empty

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

### Requirement: The template test SHALL assert the back-ported generic fixes

The `-test` module SHALL assert, on the generated trees:

- the actor `generator-parameter.properties` content for a variant that sets UI keys and for the default variant;
- the Guice entries of `psm-internal` (pipeline and workflow layout) and of `internal/pom.xml`, and their absence in a
  variant with `generateGuiceModules=false`;
- the generated root `.gitignore` dump pattern;
- the generated `judo.sh` `SCHEMA_DIR` default and the four Docker existence checks (exact-name filter, no `grep`).

The TP-18 fragment override fixture SHALL add a URI that is not part of the default `psm-internal` generator.
`baseline-pipeline` and `baseline-workflow` SHALL NOT be regenerated; they SHALL be patched with exactly the intended
deltas of this change, so the byte-identity tests keep proving that nothing else changed.

#### Scenario: Guice off variant

- **WHEN** the test module generates the `noguice` variant
- **THEN** the test finds no Guice URI, `guicePrefix` or Guice dependency in it

#### Scenario: Exact-name Docker filter

- **WHEN** the test reads the generated `judo.sh`
- **THEN** each of the four checks lists quietly (`-q`) with `--filter "name=^${...}\$"` and pipes into no `grep`

### Requirement: The judo.sh Docker checks SHALL be verified against a real Docker engine when available

The `-test` module SHALL contain a JUnit test that runs the four Docker check functions of the generated `judo.sh`
through `bash` against a real Docker engine, using resources with a unique prefix, and removes every resource it
created. The test SHALL be skipped (not failed) when no Docker engine is reachable or the container image it needs is
neither present nor pullable.

#### Scenario: Only a longer-named resource exists

- **GIVEN** only a network, a volume and a running container named `<p>-e2e` exist
- **WHEN** each check is run for `<p>`
- **THEN** every check reports `<p>` as absent (this fails with a substring match)

#### Scenario: Exact-name resources exist

- **GIVEN** a network, a volume and a running container named `<p>` exist
- **WHEN** each check is run for `<p>`
- **THEN** every check reports `<p>` as present

#### Scenario: Stopped container

- **GIVEN** a stopped container named `<p>-stopped` exists
- **WHEN** both container checks are run for `<p>-stopped`
- **THEN** the exists check reports present and the running check reports absent

#### Scenario: Docker not available

- **WHEN** `docker info` fails
- **THEN** the test is reported as skipped and no resource is created
