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

#### Scenario: Successful root generation
- **GIVEN** the Northwind ESM model and standard template parameters (HSQLDB dialect, OpenAPI annotations enabled, interceptor and E2E modules enabled)
- **WHEN** `mvn generate-sources` runs the `execute-esm-test-model-root` execution
- **THEN** files are generated in `target/test-classes/esm/root/` without errors

### Requirement: Application template generation SHALL succeed against the Northwind model

#### Scenario: Successful application generation
- **GIVEN** the Northwind ESM model, `StoredVariableHelper` as context accessor, and Keycloak theme generation enabled
- **WHEN** `mvn generate-sources` runs the `execute-esm-test-model-application` execution
- **THEN** files are generated in `target/test-classes/esm/root/application/` without errors

### Requirement: JUDO version properties SHALL be resolved before generation

#### Scenario: Version property resolution
- **GIVEN** the `judo-version-updater-maven-plugin` is configured in the validate phase
- **WHEN** the build runs
- **THEN** `target/test-classes/esm/root/judo-version.properties` is populated with resolved JUDO platform dependency versions

### Requirement: Generated project SHALL be buildable (integration test)

#### Scenario: Maven invoker integration test
- **GIVEN** the `generatorTest` profile is active (default unless `-DskipGeneratorTest=true`)
- **WHEN** `maven-invoker-plugin` runs against the generated project
- **THEN** the generated project builds successfully, validating that templates produce a coherent Maven project
