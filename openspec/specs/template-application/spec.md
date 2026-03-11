# template-application Specification

## Purpose
The `judo-esm-fullstack-project-template-application` module contains application-level template definitions that generate per-application output files in JUDO fullstack projects. While the root module generates project-wide files, this module focuses on application-specific artifacts.

## Architecture
- Packaged as an OSGi bundle
- Consumed alongside the common and root modules by the `judo-esm-generator-maven-plugin`
- In the test module, this template is invoked in a separate generator execution (`execute-esm-test-model-application`) that outputs to `target/test-classes/esm/root/application/`

## Requirements

### Requirement: Application templates SHALL generate per-application artifacts

#### Scenario: Application template execution
- **GIVEN** an ESM model with defined actor types and application configuration
- **WHEN** the application templates are processed by `judo-esm-generator-maven-plugin`
- **THEN** application-specific files (module POMs, configuration, source scaffolding) are generated in the application subdirectory

### Requirement: Application module SHALL depend on common helpers

#### Scenario: Helper availability during generation
- **GIVEN** the application module is used alongside the common module in generator URI list
- **WHEN** templates reference helpers like `{{ pathName }}` or `{{ shouldGenerateInterceptorModule }}`
- **THEN** the helpers resolve correctly because `StoredVariableHelper` is registered as `contextAccessor` and `EsmProjectHelper` methods are available

### Requirement: Application templates SHALL be independently packageable as an OSGi bundle

#### Scenario: OSGi bundle packaging
- **GIVEN** the application module's `pom.xml` with `<packaging>bundle</packaging>`
- **WHEN** `mvn clean install` is run
- **THEN** the module produces a valid OSGi bundle JAR with correct manifest headers
