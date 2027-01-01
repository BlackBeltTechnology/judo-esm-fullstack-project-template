# JUDO ESM Fullstack Project Template

[![GitHub license](https://img.shields.io/github/license/BlackBeltTechnology/judo-esm-fullstack-project-template)](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/blob/develop/LICENSE.txt)
[![GitHub release](https://img.shields.io/github/v/release/BlackBeltTechnology/judo-esm-fullstack-project-template)](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/releases)
[![GitHub issues](https://img.shields.io/github/issues/BlackBeltTechnology/judo-esm-fullstack-project-template)](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues)

## Overview

The **JUDO ESM Fullstack Project Template** is a Maven-based code generation archetype that creates complete, production-ready JUDO applications from ESM (Editor Specific Model) definitions. This repository contains the **template source code** used to generate fullstack projects -- it is not itself a consumer application.

### What This Template Generates

From a single ESM model, this template produces:

- **Backend (Java/OSGi)** -- RESTful services, data access layer, business logic framework
- **Frontend (React/TypeScript)** -- Complete UI with Material-UI components, routing, state management
- **Database Schema** -- Liquibase migration scripts for PostgreSQL and HSQLDB
- **REST API** -- JAX-RS endpoints with OpenAPI documentation
- **Authentication** -- Keycloak integration with JWT/OIDC
- **Build System** -- Maven multi-module setup with optimized profiles
- **Deployment** -- Docker containerization with Karaf runtime
- **Documentation** -- Comprehensive AI assistant guides (AGENTS.md, development docs)

### Template vs Generated Projects

> **Warning**
>
> This repository is the **template/archetype source**. It contains:
>
> - 92 Handlebars templates (`.hbs` files)
> - Template helper classes in Java
> - Configuration for code generation
>
> Generated projects (created by using this template) contain:
>
> - Runnable applications with backend + frontend
> - Model-specific business logic
> - Custom operation implementations
> - Deployment configurations

---

## Architecture

### Module Dependencies

The template is organized as a Maven multi-module project. The `common` module provides Java helper classes consumed by the `root` module (which holds all Handlebars templates). Both feed into `application`, and the `test` module validates the entire pipeline using a Northwind sample model.

```mermaid
graph TD
  common["common<br/><i>Java Helpers</i>"]
  root["root<br/><i>Handlebars Templates</i>"]
  application["application<br/><i>Application Templates</i>"]
  test["test<br/><i>Northwind Integration Tests</i>"]

  common --> root
  common --> application
  root --> test
  application --> test
```

### Code Generation Pipeline

When a consumer project invokes the `judo-esm-generator-maven-plugin`, the following pipeline executes:

```mermaid
flowchart LR
  ESM["ESM Model<br/><i>(.model file)</i>"]
  Plugin["judo-esm-generator-<br/>maven-plugin"]
  YAML["fullstack-project.yaml<br/><i>Template Registry</i>"]
  HBS[".hbs Templates<br/><i>92 files</i>"]
  Helpers["EsmProjectHelper<br/>StoredVariableHelper"]
  Output["Generated<br/>Fullstack Project"]

  ESM --> Plugin
  Plugin --> YAML
  YAML --> HBS
  HBS --> Helpers
  Helpers --> Output
```

### Build Lifecycle

The Maven build processes the template modules in order, with optional profiles for signing, releasing, and license management.

```mermaid
flowchart TD
  clean["mvn clean"]
  flatten["flatten-maven-plugin<br/><i>Resolve CI-friendly versions</i>"]
  compile["maven-compiler-plugin<br/><i>Java 21</i>"]
  bundle["maven-bundle-plugin<br/><i>OSGi bundle</i>"]
  delombok["lombok-maven-plugin<br/><i>Delombok sources</i>"]
  test["maven-surefire-plugin<br/><i>JaCoCo coverage</i>"]
  pkg["maven-install-plugin<br/><i>Install to local repo</i>"]

  sign{"sign-artifacts<br/><i>profile</i>"}
  release{"release-judong /<br/>release-central<br/><i>profile</i>"}

  clean --> flatten --> compile --> bundle --> delombok --> test --> pkg
  pkg -.-> sign -.-> release
```

### External Dependencies

The template helpers and build infrastructure rely on the following external libraries:

```mermaid
graph LR
  Template["JUDO ESM Fullstack<br/>Project Template"]

  ESM["judo-meta-esm<br/><i>EMF Metamodel</i>"]
  GenCommons["judo-generator-commons<br/><i>Generator Framework</i>"]
  HBS["Handlebars 4.1.2<br/><i>Template Engine</i>"]
  SpEL["Spring Expression 5.0<br/><i>Path Expressions</i>"]
  Lombok["Lombok 1.18.48<br/><i>Code Generation</i>"]
  OSGi["Apache Felix<br/><i>OSGi Bundles</i>"]
  SLF4J["SLF4J + Logback<br/><i>Logging</i>"]

  Template --> ESM
  Template --> GenCommons
  Template --> HBS
  Template --> SpEL
  Template --> Lombok
  Template --> OSGi
  Template --> SLF4J
```

---

## Quick Start

### For Template Users (Generating a Project)

To generate a new JUDO application from your ESM model, create a consumer POM:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.example</groupId>
    <artifactId>my-judo-app</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>My JUDO Application</name>
    <description>Generated JUDO application</description>

    <properties>
        <revision>1.0.0-SNAPSHOT</revision>
        <maven>3.9.4</maven>

        <!-- JUDO Platform Versions -->
        <judo-meta-esm-version>1.2.0.20251022_124939_5de9d1e9_develop</judo-meta-esm-version>
        <judo-tatami-version>1.1.0.20251022_140236_29c7b567_develop</judo-tatami-version>
        <judo-platform-version>2.0.1</judo-platform-version>

        <!-- Template Version -->
        <judo-esm-fullstack-project-template-version>2.0.0-SNAPSHOT</judo-esm-fullstack-project-template-version>

        <!-- Frontend Configuration -->
        <frontend-type>react</frontend-type>
        <node-version-defined>18.16.0</node-version-defined>
        <pnpm-version-defined>8.6.1</pnpm-version-defined>

        <!-- Application Configuration -->
        <appScope>@mycompany</appScope>
        <appVersion>1.0.0</appVersion>
        <defaultLanguage>en</defaultLanguage>
        <tablePageLimit>10</tablePageLimit>
        <generateOpenApiAnnotations>true</generateOpenApiAnnotations>
        <baseUrl>http://localhost:8181</baseUrl>
        <authenticationUrl>http://localhost:8080</authenticationUrl>
    </properties>

    <build>
        <plugins>
            <plugin>
                <groupId>hu.blackbelt.judo.meta</groupId>
                <artifactId>judo-esm-generator-maven-plugin</artifactId>
                <version>${judo-meta-esm-version}</version>
                <executions>
                    <execution>
                        <id>generate-fullstack-project</id>
                        <phase>generate-sources</phase>
                        <goals>
                            <goal>generate</goal>
                        </goals>
                        <configuration>
                            <uris>
                                <uri>mvn:hu.blackbelt.judo.template:judo-esm-fullstack-project-template:${judo-esm-fullstack-project-template-version}</uri>
                            </uris>
                            <helpers>
                                <helper>hu.blackbelt.judo.esm.fullstack.project.archetype.EsmProjectHelper</helper>
                            </helpers>
                            <type>fullstack-project</type>
                            <esm>
                                <!-- Your ESM model location -->
                                mvn:com.example:my-model:1.0.0-SNAPSHOT!model/my-model.model
                            </esm>
                            <destination>${basedir}/target/classes</destination>
                            <templateParameters>
                                <groupId>${project.groupId}</groupId>
                                <artifactId>${project.artifactId}</artifactId>
                                <version>${project.version}</version>

                                <modelGroupId>com.example</modelGroupId>
                                <modelArtifactId>my-model</modelArtifactId>
                                <modelVersion>1.0.0-SNAPSHOT</modelVersion>

                                <sqlDialects>postgresql</sqlDialects>
                                <validateModels>true</validateModels>

                                <frontendType>${frontend-type}</frontendType>
                                <appScope>${appScope}</appScope>
                                <appVersion>${appVersion}</appVersion>
                                <defaultLanguage>${defaultLanguage}</defaultLanguage>
                                <baseUrl>${baseUrl}</baseUrl>
                                <authenticationUrl>${authenticationUrl}</authenticationUrl>
                            </templateParameters>
                        </configuration>
                    </execution>
                </executions>
                <dependencies>
                    <dependency>
                        <groupId>hu.blackbelt.judo.template</groupId>
                        <artifactId>judo-esm-fullstack-project-template</artifactId>
                        <version>${judo-esm-fullstack-project-template-version}</version>
                    </dependency>
                </dependencies>
            </plugin>
        </plugins>
    </build>
</project>
```

Then run:

```bash
mvn generate-sources
```

This generates the complete project structure in `target/classes/`.

### For Template Developers (Working on This Repository)

```bash
# Clone repository
git clone https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template.git
cd judo-esm-fullstack-project-template

# Build all modules
mvn clean install

# Run tests
mvn clean test

# Build a specific module
cd judo-esm-fullstack-project-template-common
mvn clean install
```

---

## Prerequisites

### Required Tools

| Tool | Version | Purpose |
|------|---------|---------|
| Java | 21 | Building the template and helper classes |
| Maven | 3.9.4+ | Build system |
| Git | any | Version control |

### Optional Tools

| Tool | Purpose |
|------|---------|
| Docker | Testing generated projects with containers |
| IntelliJ IDEA / Eclipse | IDE with Maven support |

### Maven Configuration

Configure your `~/.m2/settings.xml` with repository credentials:

```xml
<servers>
    <server>
        <id>judong-nexus-distribution</id>
        <username>YOUR_USERNAME</username>
        <password>YOUR_PASSWORD</password>
    </server>
</servers>
```

---

## Project Structure

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/
│   ├── src/main/java/
│   │   └── hu/blackbelt/judo/esm/fullstack/project/archetype/
│   │       ├── EsmProjectHelper.java          # Template helper methods
│   │       └── StoredVariableHelper.java      # Variable storage utilities
│   └── pom.xml
│
├── judo-esm-fullstack-project-template-root/
│   ├── src/main/resources/
│   │   ├── fullstack-project.yaml             # Template registry
│   │   ├── *.hbs                              # Root templates
│   │   │   ├── backend/                       # Backend dev guides
│   │   │   ├── frontend/                      # Frontend dev guides
│   │   │   │   └── hooks/                     # Hook system docs
│   │   │   ├── model/                         # Model development
│   │   │   ├── deployment/                    # Build & deploy guides
│   │   │   ├── integration-testing/           # Testing guides
│   │   │   ├── domain/                        # Domain documentation
│   │   │   └── e2e-testing/                   # End-to-end testing
│   │   └── generator-overrides/               # Override mechanism
│   └── pom.xml
│
├── judo-esm-fullstack-project-template-application/
│   └── pom.xml                                # Application templates
│
├── judo-esm-fullstack-project-template-test/
│   └── pom.xml                                # Test infrastructure
│
├── pom.xml                                    # Root build configuration
├── README.md                                  # This file
├── AGENTS.md                                  # AI assistant guide (main)
├── CLAUDE.md                                  # Claude Code pointer to AGENTS.md
├── CONTRIBUTING.md                            # Contribution guidelines
└── .github/
    ├── CIFLOW.md                              # CI/CD documentation
    └── workflows/                             # GitHub Actions
```

### Module Descriptions

#### judo-esm-fullstack-project-template-common

Contains helper classes for template processing:

- **EsmProjectHelper** -- String transformation utilities (`pathName`, `plainName`, `packageName`, `modelName`, `fqClass`, and more)
- **StoredVariableHelper** -- ThreadLocal-based context variable management with ~20 `shouldGenerate*()` boolean methods that control which modules get generated
- Built as an OSGi bundle via `maven-bundle-plugin`
- Consumed by Handlebars templates during code generation

#### judo-esm-fullstack-project-template-root

Contains all Handlebars templates:

- **18 `.hbs` files** organized by domain
- **fullstack-project.yaml** -- Template registry with 100+ entries defining output files, path expressions, and generation options
- Templates for: `pom.xml`, `judo.sh`, configuration files, documentation, and more

#### judo-esm-fullstack-project-template-application

Application-level template definitions and configurations.

#### judo-esm-fullstack-project-template-test

Test infrastructure for validating template generation using a Northwind sample model.

---

## Template Parameters

When using this template with `judo-esm-generator-maven-plugin`, the following parameters are available.

### Required Parameters

| Parameter | Description | Example |
|-----------|-------------|---------|
| `groupId` | Maven group ID for generated project | `com.example` |
| `artifactId` | Maven artifact ID | `my-judo-app` |
| `version` | Project version | `1.0.0-SNAPSHOT` |
| `modelGroupId` | ESM model group ID | `com.example.model` |
| `modelArtifactId` | ESM model artifact ID | `my-model` |
| `modelVersion` | ESM model version | `1.0.0-SNAPSHOT` |
| `judoTatamiVersion` | JUDO Tatami framework version | `1.1.0.20251022_140236_29c7b567_develop` |
| `judoPlatformVersion` | JUDO Platform version | `2.0.1` |

### Optional Parameters

| Parameter | Description | Default |
|-----------|-------------|---------|
| `frontendType` | Frontend implementation (`react` or `runtime`) | `react` |
| `sqlDialects` | Database types (comma-separated: `postgresql`, `hsqldb`) | `postgresql` |
| `defaultLanguage` | Default UI language | `en` |
| `appScope` | NPM scope for frontend packages | `@example` |
| `tablePageLimit` | Not read by the UI generators: the table page size comes from the UI model (`rowsPerPage`, else `10`); not passed to the actor parameter files | - |
| `generateOpenApiAnnotations` | Include OpenAPI documentation | `true` |
| `baseUrl` | Backend base URL | `http://localhost:8181` |
| `authenticationUrl` | Keycloak authentication URL | `http://localhost:8080` |
| `muiLicensePlan` | Material-UI license plan | `community` |
| `validateModels` | Enable model validation during build | `true` |

#### Frontend Selection

A project has exactly one frontend implementation, chosen by `frontendType`:

- `react` generates the React frontend (`frontend-react`, Maven profile `build-frontend-react`).
- `runtime` builds the model-driven runtime frontend (`frontend-runtime`, Maven profile `build-frontend-runtime`).
- `react,runtime` fails generation: the runtime frontend cannot be combined with another implementation. Any other value also fails, listing the supported values.

Both implementations serve each actor at `/{model}/{actor}` (or the single-actor application path), so switching does not change URLs. The declared implementation is built by default; pass `-DskipFrontendReact` or `-DskipFrontendRuntime` to skip it in a single build.

### Toolchain and Custom Frontend Parameters

Every generated project carries its own toolchain (`mvnw`, `pnpmw`, `.sdkmanrc`); build with `./mvnw` and `./pnpmw`, never a global `mvn`/`pnpm`. `./judo.sh` builds with `mvnd` by default (it uses its own embedded Maven); `JUDO_MVN=mvnw` selects `./mvnw` instead, which is also the fallback, with a notice, when no `mvnd` is available. These generator parameters (also readable from `generator-parameter.properties` of the project) pin it. One default each, defined in `StoredVariableHelper`; a blank value counts as unset.

| Parameter | Default | Controls |
|-----------|---------|----------|
| `mavenVersion` | `3.9.10` | Apache Maven of `./mvnw` (`.mvn/wrapper/maven-wrapper.properties`; script-only wrapper, no jar) |
| `mavenRepoUrl` | `https://repo.maven.apache.org/maven2` | Repository (mirror) the wrapper downloads Maven from; a trailing slash is dropped |
| `sdkmanJava` | `21.0.7-zulu` | `java` pin of the generated `.sdkmanrc` |
| `sdkmanMvnd` | `1.0.2` | `mvnd` pin of `.sdkmanrc`, the default Maven of `./judo.sh` (Maven itself is never pinned there: that is `./mvnw`) |
| `nodeVersion` | `24.13.1` | Node of `./pnpmw`, of the frontend modules and of the e2e module (installed into `.nodejs/`) |
| `pnpmVersion` | `10.15.0` | pnpm of `./pnpmw` and the same modules |
| `customFrontendDir` | *(empty = off)* | Directory, relative to `application/`, of your own frontend that `web-root` builds and packages instead of the default web-root content |
| `customFrontendDist` | `dist` | Build output directory, relative to `customFrontendDir`; ignored while the custom frontend is off |

#### Custom frontend

With `customFrontendDir` set (for example `frontend-custom`), the `web-root` module builds that directory with the project's pinned Node and pnpm (installed into `.nodejs/web-root`) and packages `<customFrontendDir>/<customFrontendDist>` at `/`. The default web-root content is not generated; `customFrontendDir` conflicts with `generateSingleActorApplication=true`, `generateWebrootModule=false` and `generateWebrootContent=true`, and it must be a plain relative path that is none of the generated module directories (no `..`, no absolute or Windows path). The directory needs a `pnpm-lock.yaml` (the build runs `pnpm install --frozen-lockfile`) and a `package.json` with these scripts:

| Script | Run by | Required |
|--------|--------|----------|
| `build` | `process-resources`; must write the output directory `customFrontendDist` | yes |
| `test` | `test` phase (skipped by `-DskipTests` and `-Dmaven.test.skip=true`) | yes |
| `lint` | `verify` phase | yes |
| `test:e2e` | `verify`, only with `-Pcustom-frontend-e2e` | optional |

A missing required script fails the build. `-DskipCustomFrontend` (`./judo.sh build -F`) skips every pnpm step; when the output directory is then missing, a placeholder page is copied into `<customFrontendDir>/<customFrontendDist>`. That directory therefore lies inside your frontend source tree: **add the output directory to the frontend's `.gitignore`** so the placeholder (or a build result) is never committed.

### Module Generation Flags

These boolean parameters (managed by `StoredVariableHelper`) control which modules appear in the generated project:

| Parameter | Default | Controls |
|-----------|---------|----------|
| `generateModelModule` | `true` | ESM model module |
| `generateSdkModule` | `true` | SDK module |
| `generateApplicationModule` | `true` | Application module |
| `generateRestModule` | `true` | REST API module |
| `generateInternalModule` | `true` | Internal module |
| `generateGuiceModules` | `true` | Guice DAO modules (`<groupId>.<model>.guice.<Model>DaoModules`) in the internal module: `judo-psm-generator-sdk-core-guice` template + `guicePrefix` on the internal SDK generation, `guice` (`provided`) dependency; always `false` without the internal module |
| `generateFrontendModule` | `true` | React frontend module |
| `generateE2eModule` | `false` | End-to-end test module |
| `generateIntegrationTestModule` | `true` | Integration test module |
| `generateDockerModule` | `true` | Docker module |
| `generateInterceptorModule` | `true` | Interceptor module |
| `generateSchemaModule` | `true` | Database schema module |
| `generateKeycloakTheme` | `false` | Keycloak theme |
| `generateKarafModule` | `true` | Karaf runtime module (ignored with `targetPlatform=guice`) |
| `targetPlatform` | `karaf` | What runs the application: `karaf`, or `guice` for one Java process without Karaf. `guice` generates the `standalone` module instead of `karaf-features` and `karaf-offline`, and `docker` and `judo.sh` use it. Needs `judo-platform` with `judo-platform-standalone`. |
| `generateLauncherModule` | `false` | Launcher module |
| `generateSingleActorApplication` | `false` | Single-actor application mode |
| `generateWebrootModule` | `true` | Webroot module (disabled when single-actor is on) |
| `generateWebrootContent` | `true` | Default webroot content |
| `generateAgentCli` | `false` | Download `judo-cli.jar` (model CLI) into `target/` on `generate-root` |
| `usePipeline` | `true` | Build models and run all code generators in one `judo-pipeline-maven-plugin` run (`application/model/pipeline.yaml`); always `false` when `generateModelModule=false`. See [doc/use_tatami_pipeline.md](doc/use_tatami_pipeline.md) |
| `systemActorFrontends` | *(empty)* | Comma-separated fully qualified names of the `SYSTEM` actors that get a frontend (React, e2e, launcher, Karaf bundle, UI generators). `HUMAN` actors always do. Checked against the model when a frontend-side module is generated. See [doc/system_actor_frontends.md](doc/system_actor_frontends.md) |

### Migrating a Project to the Pipeline Layout

Regenerating with this template switches a project to the pipeline layout (`usePipeline=true`). Details:
[doc/use_tatami_pipeline.md](doc/use_tatami_pipeline.md).

1. Run `judo.sh update`: it bumps the template version and writes `judo-tatami-pipeline-version` into
   `judo-version.properties`. A build that fails at plugin resolution with Maven naming
   `judo-pipeline-maven-plugin` and an empty version means this key is missing: run `judo.sh update`.
2. These poms move together; remove **all** of them from `.generator-ignore` / `application/.generator-ignore`, or
   none (a partially protected set is half-migrated, e.g. a workflow-mode model pom with regenerated module poms
   generates nothing): root `pom.xml`; `application/model/pom.xml`, `frontend-react/model/pom.xml`,
   `e2e/model/pom.xml`; `sdk|internal|rest|app/pom.xml`; `frontend-react/<actor>/pom.xml` and `e2e/<actor>/pom.xml`
   for every actor.
3. A protected `judo.sh` is merged by hand: frontend-only build installs `application/model` with
   `-DskipGeneratePsm` first; `-M` prints that generation is skipped.
4. Move the keys of a hand-written `frontend-react/<actor>/generator-parameter.properties` (`useTableRowHighlighting`,
   `useTableContextMenus`, `useInlineColumnFilters`, `customComponentAnnotationPrefix`, `debugPrint`) to the root
   `generator-parameter.properties`; the template rewrites the actor file from them on every generation (the pipeline
   requires the file). Remove the file from the actor's `.generator-ignore` if it is listed there.
5. Delete a hand-written `application/model/pipeline.yaml`, regenerate and diff.
6. Re-apply customisations through fragments in `application/generator-overrides/`:
   `model/pom.xml.extra-{properties,plugins,profiles}.fragment.hbs` and
   `model/pipeline.yaml.generator-<name>.fragment.hbs` / `model/pipeline.yaml.extra-generators.fragment.hbs`.
   Module-pom properties that generators read as template variables move into the generator fragment or
   `model/pom.xml.extra-properties.fragment.hbs`. A frontend `overrideDirectory` set to a Maven expression is not
   taken over (only plain paths relative to `frontend-react`).

Behaviour changes:
- `-M` / `-DskipModels` skips code generation too; after `judo.sh prune` or on a fresh clone run one full build
  first.
- A new custom operation needs a build that includes `application/model` (not `judo.sh -a`).
- `-DdialectList`, `-DuseCache` and `-Drdbms*` have no effect (change `sqlDialects` / `rdbms*` and regenerate);
  reckless mode's database must be one of `sqlDialects`. There is no UI model validation.

Opt out / rollback: `usePipeline=false` in `generator-parameter.properties` (or pin the previous template version).
Customisations held only in the pipeline fragments are not rendered in the workflow layout and must be re-applied
to the workflow-mode poms. The database is not touched; generated RDBMS / Liquibase files and their
`.generated-files-*` checksums can change order between the layouts.

---

## Development Workflow

### Modifying Templates

1. Navigate to the template directory: `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Edit the `.hbs` file using Handlebars syntax
3. If adding a new template, register it in `fullstack-project.yaml`
4. Build: `mvn clean install`
5. Test with a consumer project

Example template registration in `fullstack-project.yaml`:

```yaml
templates:
  - name: my-template
    pathExpression: "'path/to/output.txt'"
    templateName: path/to/template.hbs
    actorTypeBased: false
    copy: false  # Set true for static files
```

### Adding Helper Methods

Helper methods are available in templates for string transformations.

1. Edit `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
2. Add a `public static` method (the class must keep the `@TemplateHelper` annotation)
3. Build the common module: `cd judo-esm-fullstack-project-template-common && mvn clean install`
4. Use in templates: `{{ helperMethod parameter }}`

### Available Helpers

| Helper | Description | Example Input | Example Output |
|--------|-------------|---------------|----------------|
| `plainName` | Lowercase with underscores | `My-Entity.Name` | `my_entity_name` |
| `pathName` | FQN to path-safe name | `my::package::Class` | `my__package__class` |
| `filePathName` | FQN to file path | `my::package::Class` | `my/package/class` |
| `packageName` | Extract package from namespace | `Model::Pkg::Entity` | `Pkg` |
| `modelName` | Extract and capitalize model name | `myModel::Pkg::Entity` | `MyModel` |
| `fqClass` | Fully qualified class name | `my::pkg::Entity` | `MyPkgEntity` |
| `fqClassWithoutModel` | FQ class name, skip first segment | `Model::Pkg::Entity` | `PkgEntity` |
| `capitalizeEL` | Capitalize first letter | `hello` | `Hello` |

### Template Syntax

```handlebars
{{! Comments }}

{{! Variables }}
{{ model.name }}
{{ lowerCase model.name }}

{{! Conditionals }}
{{#if frontendType}}
  Frontend type: {{frontendType}}
{{/if}}

{{! Loops }}
{{#each actors}}
  Actor: {{this.name}}
{{/each}}

{{! Helpers }}
{{ pathName "com::example::Entity" }}
```

### Versions of JUDO Artifacts

Never write the version of a JUDO artifact into a template. Every key of `judo-version.properties` is available as a
template variable: the generator removes the separators and continues with an upper-case letter.

| Key in `judo-version.properties` | Template variable |
|---|---|
| `judo-runtime-core-version` | `{{ judoRuntimeCoreVersion }}` |
| `osgi-i18n-version` | `{{ osgiI18nVersion }}` |

Define the version once as a Maven property in `pom.xml.judo-properties-definition.fragment.hbs` and use the property in the
modules (`${osgi-i18n-version}`). An unknown variable is not an error: it renders as an empty string.

### Testing Changes

1. Build the template: `mvn clean install`
2. Note the SNAPSHOT version from build output
3. Create a test project using the template
4. Point `judo-esm-generator-maven-plugin` to your SNAPSHOT version
5. Generate: `mvn generate-sources`
6. Verify output in `target/classes/`

---

## Build System

### Build Commands

```bash
# Full build with tests
mvn clean install

# Skip tests
mvn clean install -DskipTests

# Skip module builds (parent POM only)
mvn clean install -DskipModules=true

# Build with a specific profile
mvn clean install -Prelease-dummy

# Sign and deploy
mvn clean deploy -Psign-artifacts,release-judong

# Update license headers
mvn clean process-sources -Pupdate-source-code-license

# Generate test coverage (reports in target/site/jacoco/)
mvn clean test
```

### Maven Profiles

#### Active by Default

| Profile | Description |
|---------|-------------|
| `modules` | Builds all sub-modules (disabled with `-DskipModules=true`) |

#### Optional Profiles

| Profile | Description |
|---------|-------------|
| `sign-artifacts` | Sign artifacts with GPG for release |
| `release-dummy` | Deploy to local file system (`/tmp/...`) for testing |
| `release-judong` | Deploy to JUDO Nexus repository |
| `release-central` | Deploy to Maven Central via Sonatype OSSRH |
| `generate-github-asciidoc-diagrams` | Generate diagrams from AsciiDoc files |
| `update-source-code-license` | Update EPL-2.0 license headers in source files |

### CI/CD Integration

This project uses GitHub Actions for continuous integration:

| Workflow | Purpose |
|----------|---------|
| `build.yml` | Build and test on push/PR |
| `release.yml` | Create releases (manual trigger) |
| `merge-pr-tagged.yml` | Automatic PR merging based on tags |
| `create-release-on-master.yml` | Create GitHub releases |

For detailed CI/CD workflow, see [CIFLOW.md](.github/CIFLOW.md).

---

## Version Management

This project uses **CI-friendly versioning** with the `flatten-maven-plugin`:

- Version defined in root POM: `<revision>2.0.0-SNAPSHOT</revision>`
- Child POMs reference: `<version>${revision}</version>`
- Flattened POMs are generated during build to resolve the placeholder

### Semantic Versioning

Version format: `MAJOR.MINOR.PATCH.YYYYMMDD_HHMMSS_COMMITID_BRANCH`

| Segment | Meaning |
|---------|---------|
| **MAJOR** | Breaking changes |
| **MINOR** | New features (backward compatible) |
| **PATCH** | Bug fixes |
| **SNAPSHOT** | Development versions |

---

## Git Workflow

This project follows **GitFlow**:

| Branch Pattern | Purpose |
|----------------|---------|
| `develop` | Main development branch (active development) |
| `master` | Latest stable release |
| `feature/JNG-XXX_description` | Feature branches (from develop) |
| `release/X.Y` | Release preparation branches |
| `bugfix/JNG-XXX_description` | Bug fixes for releases |
| `hotfix/JNG-XXX_description` | Critical fixes for production |

> **Important**
>
> All commits must reference a JIRA ticket: `JNG-XXX` must appear in commit messages.

---

## Troubleshooting

### Build Issues

**Problem:** `Cannot resolve ${revision}`

```bash
# Solution: Run from the root directory
mvn clean install
```

**Problem:** `Class not found: EsmProjectHelper`

```bash
# Solution: Build the common module first
cd judo-esm-fullstack-project-template-common
mvn clean install
cd ..
mvn clean install
```

**Problem:** `Template not found`

- Check the template path in `fullstack-project.yaml`
- Verify the `.hbs` file exists in `src/main/resources/`
- Ensure `templateName` matches the actual file path

### Generation Issues

**Problem:** Generated code has syntax errors

- Check template helper usage
- Verify the model is in valid ESM format
- Review template variables with `{{ model.name }}`, etc.

**Problem:** Files not generated

- Check `fullstack-project.yaml` registration
- Verify `pathExpression` is correct
- Check for conflicting template names

---

## Contributing

We welcome contributions! Please read [CONTRIBUTING.md](CONTRIBUTING.md) for:

- Development environment setup
- Code structure guidelines
- Submission guidelines
- Issue reporting

### Quick Contribution Guide

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/JNG-XXX_short_description`
3. Make changes and commit: `git commit -m "JNG-XXX: Description"`
4. Push to your fork: `git push origin feature/JNG-XXX_short_description`
5. Create a Pull Request targeting the `develop` branch

---

## Documentation

### For Template Developers

- [AGENTS.md](AGENTS.md) -- AI assistant guidance for template development
- [CLAUDE.md](CLAUDE.md) -- Quick reference (points to AGENTS.md)
- [CONTRIBUTING.md](CONTRIBUTING.md) -- Contribution guidelines
- [CIFLOW.md](.github/CIFLOW.md) -- CI/CD workflows and release process

### For Template Users

Generated projects include comprehensive documentation:

- **AGENTS.md** -- Minimal, harness-agnostic AI assistant guide (generated once, then yours)
- JUDO development guides (backend, frontend, model, deployment, testing) are in [judo-blueprint](https://github.com/BlackBeltTechnology/judo-blueprint).

---

## Related Projects

- [judo-meta-esm](https://github.com/BlackBeltTechnology/judo-meta-esm) -- ESM metamodel and generator plugin
- [judo-tatami-base](https://github.com/BlackBeltTechnology/judo-tatami-base) -- JUDO Tatami framework
- [judo-runtime-core](https://github.com/BlackBeltTechnology/judo-runtime-core) -- JUDO platform runtime
- [judo-community](https://github.com/BlackBeltTechnology/judo-community) -- JUDO community hub

---

## Support

- **Issues:** https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues
- **JIRA:** https://blackbelt.atlassian.net/jira/dashboards
- **Documentation:** https://internal-documentation.judo.technology

---

## License

This project is licensed under the **Eclipse Public License 2.0** (EPL-2.0).

See [LICENSE.txt](LICENSE.txt) for the full license text.

---

## Authors

- **Csakany Robert** -- [@robertcsakany](https://github.com/robertcsakany)
- **Herczeg Norbert** -- [@noherczeg](https://github.com/noherczeg)

Developed by [BlackBelt Technology](https://www.blackbelt.hu) as part of the JUDO platform ecosystem.
