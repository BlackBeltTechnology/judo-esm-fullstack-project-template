# Spec Delta

## MODIFIED Requirements

### Requirement: Application templates SHALL be independently packageable as an OSGi bundle
The application templates SHALL be packageable and deployable as an independent OSGi bundle.

#### Scenario: OSGi bundle packaging
- **GIVEN** the application module's `pom.xml` with `<packaging>bundle</packaging>`
- **WHEN** `./mvnw clean install` is run (the project's Maven wrapper)
- **THEN** the module produces a valid OSGi bundle JAR with correct manifest headers

### Requirement: Generated application submodules MUST NOT carry their own judo-cli.jar

After a generated project has been built with any combination of standard developer commands (`./mvnw install`, `./judo.sh build`, `./judo.sh generate-root`, `./judo.sh update`), the only `judo-cli.jar` present on disk SHALL be at the reactor root's `target/judo-cli.jar`. No submodule of `application/` SHALL contain its own `target/judo-cli.jar`.

#### Scenario: Plain build does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `./mvnw install` from the project root without `-DgenerateRoot`
- **THEN** `find application -name judo-cli.jar` reports no results

#### Scenario: Generate-root does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `./mvnw ... -DgenerateRoot` (or `./judo.sh generate-root`) from the project root
- **THEN** `find application -name judo-cli.jar` reports no results, while `<projectRoot>/target/judo-cli.jar` is present

## ADDED Requirements

### Requirement: Module pom node/pnpm/plugin versions SHALL come from one shared default
The `frontend-react`, `e2e` and `model` poms SHALL render `node-version`, `pnpm-version` and `frontend-maven-plugin-version` from the generator parameters with one default defined in `-common`, instead of literals. The properties and the model pom's `node-install-dir` SHALL stay in the poms. The ui-e2e generator SHALL receive `nodeVersion` and `pnpmVersion` parameters in both layouts.

#### Scenario: Parameters reach every pin
- **WHEN** a project is generated with `nodeVersion=22.14.0` and `pnpmVersion=9.15.9`
- **THEN** the three module poms carry exactly these versions
- **AND** the ui-e2e generator parameters (`pipeline.yaml` and the workflow e2e actor poms) reference them

#### Scenario: Defaults unchanged
- **WHEN** a project is generated without the parameters
- **THEN** the pins are `24.13.1`, `10.15.0` and `1.12.1` in every file, as before the change

### Requirement: The web-root module SHALL offer an opt-in custom-frontend lifecycle
With `customFrontendDir` set, the `web-root` pom SHALL build that directory (relative to `application/`) with its own toolchain directory `.nodejs/web-root`, run the frontend's `build`, `test`, `lint` (and, only in profile `custom-frontend-e2e`, `test:e2e`) scripts in the Maven lifecycle, and package `customFrontendDist`. Without it the module SHALL be generated as before.

#### Scenario: Custom frontend bindings
- **WHEN** a project is generated with `customFrontendDir=frontend-custom`
- **THEN** the pom runs `install --frozen-lockfile` (`generate-resources`), `run build` (`process-resources`), `run test` (`test`) and `run lint` (`verify`) in `application/frontend-custom`
- **AND** `run test:e2e` (`verify`) exists only in profile `custom-frontend-e2e`, every pnpm execution sets `npm_config_manage_package_manager_versions=false`, `node-install-dir` is `.nodejs/web-root`, and `Include-Resource` is `frontend-custom/dist`
- **AND** none of the default web-root files is generated

#### Scenario: Default web-root unchanged
- **WHEN** a project is generated with `customFrontendDir` unset, or empty with any `customFrontendDist`
- **THEN** the `web-root` module equals the reviewed baseline

### Requirement: The custom-frontend build SHALL honour the skip switches
`-DskipCustomFrontend` SHALL skip every pnpm step and the toolchain installation, `-DskipPrepareNodeJS` the installation, and `-DskipTests` or `-Dmaven.test.skip=true` the `test` and `test:e2e` scripts. `-DskipTests=false` SHALL NOT skip.

#### Scenario: Skip without output
- **WHEN** `-DskipCustomFrontend` builds a checkout without the frontend output
- **THEN** the build succeeds, warns naming the directory and `./pnpmw -C application/<customFrontendDir> run build`, and the bundle holds only the placeholder page `src/main/placeholder/index.html`

### Requirement: Generated module documentation and helper scripts SHALL use the project's wrappers
The application, frontend-react, schema and keycloak-theme READMEs SHALL show Maven commands as `../../mvnw` (or `./mvnw` at the project root). `keycloak-theme/test-theme-with-compose.sh` SHALL evaluate the project version through the closest `mvnw` above the module.

#### Scenario: No bare Maven command
- **WHEN** a project is generated
- **THEN** these files contain no bare `mvn` command
