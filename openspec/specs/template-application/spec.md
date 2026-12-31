# template-application Specification

## Purpose
The `judo-esm-fullstack-project-template-application` module contains application-level template definitions that generate per-application output files in JUDO fullstack projects. While the root module generates project-wide files, this module focuses on application-specific artifacts.

## Architecture
- Packaged as an OSGi bundle
- Consumed alongside the common and root modules by the `judo-esm-generator-maven-plugin`
- In the test module, this template is invoked in a separate generator execution (`execute-esm-test-model-application`) that outputs to `target/test-classes/esm/root/application/`

## Requirements

### Requirement: Application templates SHALL generate per-application artifacts
The application templates SHALL generate the per-application (per actor type) artifacts of the generated project's application layer.

#### Scenario: Application template execution
- **GIVEN** an ESM model with defined actor types and application configuration
- **WHEN** the application templates are processed by `judo-esm-generator-maven-plugin`
- **THEN** application-specific files (module POMs, configuration, source scaffolding) are generated in the application subdirectory

### Requirement: Application module SHALL depend on common helpers
The application template module SHALL depend on the common helper module (`-common`) for its template helpers.

#### Scenario: Helper availability during generation
- **GIVEN** the application module is used alongside the common module in generator URI list
- **WHEN** templates reference helpers like `{{ pathName }}` or `{{ shouldGenerateInterceptorModule }}`
- **THEN** the helpers resolve correctly because `StoredVariableHelper` is registered as `contextAccessor` and `EsmProjectHelper` methods are available

### Requirement: Application templates SHALL be independently packageable as an OSGi bundle
The application templates SHALL be packageable and deployable as an independent OSGi bundle.

#### Scenario: OSGi bundle packaging
- **GIVEN** the application module's `pom.xml` with `<packaging>bundle</packaging>`
- **WHEN** `mvn clean install` is run
- **THEN** the module produces a valid OSGi bundle JAR with correct manifest headers

### Requirement: Application module templates MUST NOT declare a judo-model-cli download

No `.hbs` file under `judo-esm-fullstack-project-template-application/src/main/resources/` SHALL contain a Maven profile, plugin, or execution that downloads `hu.blackbelt.judo.runtime:judo-model-cli`. The application reactor and every submodule it generates SHALL leave the responsibility for materialising `judo-cli.jar` to the reactor root POM (see `template-resources` spec).

#### Scenario: Template sources are free of submodule CLI downloads
- **GIVEN** the application template tree at `judo-esm-fullstack-project-template-application/src/main/resources/`
- **WHEN** a maintainer searches for `judo-model-cli` in any `pom.xml.hbs` under that directory
- **THEN** no match references the artifact as a download target (`<groupId>hu.blackbelt.judo.runtime</groupId>` paired with `<artifactId>judo-model-cli</artifactId>`)

#### Scenario: Model submodule pom is free of the legacy profile
- **GIVEN** `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`
- **WHEN** the file is inspected
- **THEN** it contains no profile with id `download-model-cli` and no `{{#if (shouldGenerateAgentCli)}} ... {{/if}}` block guarding such a profile

### Requirement: Generated application submodules MUST NOT carry their own judo-cli.jar

After a generated project has been built with any combination of standard developer commands (`mvn install`, `./judo.sh build`, `./judo.sh generate-root`, `./judo.sh update`), the only `judo-cli.jar` present on disk SHALL be at the reactor root's `target/judo-cli.jar`. No submodule of `application/` SHALL contain its own `target/judo-cli.jar`.

#### Scenario: Plain build does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `mvn install` from the project root without `-DgenerateRoot`
- **THEN** `find application -name judo-cli.jar` reports no results

#### Scenario: Generate-root does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `mvn ... -DgenerateRoot` (or `./judo.sh generate-root`) from the project root
- **THEN** `find application -name judo-cli.jar` reports no results, while `<projectRoot>/target/judo-cli.jar` is present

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

### Requirement: Karaf 4.5 runtime
The generated application SHALL use Karaf 4.5. The Spring 5.3 features SHALL come from the feature file of `judo-platform-karaf-features` with the classifier `features-spring-legacy`, because Karaf 4.5 does not contain them.

#### Scenario: Offline distribution
- **WHEN** the generated `karaf-offline` module is built
- **THEN** the distribution SHALL be based on the Karaf version of the property `karaf-version`
- **AND** the module SHALL NOT depend on `org.apache.karaf.features:spring-legacy`

#### Scenario: Library with the old JAXB
- **WHEN** the generated `karaf-offline` module is built
- **THEN** `etc/jre.properties` of the distribution SHALL NOT list `javax.xml.bind` packages

### Requirement: Jakarta REST module
The generated `rest/` module SHALL use `jakarta.ws.rs`, and SHALL provide the capability for services of the type `jakarta.ws.rs.ext.ExceptionMapper`. No generated module SHALL use `javax.ws.rs`, `javax.servlet` or `javax.xml.bind`, with `targetPlatform` `karaf` and `guice`.

#### Scenario: OpenAPI generation
- **GIVEN** `generateOpenApiAnnotations` is `"true"`
- **WHEN** the REST module template is processed
- **THEN** the module SHALL use the Jakarta variants `swagger-jaxrs2-jakarta` and `swagger-maven-plugin-jakarta`

### Requirement: Old JAXB in the standalone application
The generated `standalone/` module SHALL NOT add an implementation of `javax.xml.bind`, because no generated module needs it. The generated README SHALL tell how an application with such a library, for example docx4j 8, adds `com.sun.xml.bind:jaxb-impl`.

#### Scenario: Generated standalone project
- **GIVEN** `targetPlatform` is `"guice"`
- **WHEN** a project is generated
- **THEN** `standalone/pom.xml` has no dependency on `jaxb-impl` and accepts no conflicts
- **AND** the README names the artifact and the two fragments to change
