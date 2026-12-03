## ADDED Requirements

### Requirement: The model module SHALL build every model with one YAML pipeline run
When `usePipeline` is true, the generated `application/model/pom.xml` SHALL run
`hu.blackbelt.judo.tatami:judo-pipeline-maven-plugin:execute` at `${judo-tatami-pipeline-version}` with
`config` = `${project.basedir}/pipeline.yaml`. It SHALL NOT declare `judo-tatami-workflow-maven-plugin`.
The generated `application/model/pipeline.yaml` SHALL set `engine: ZETA` and enable the stages
`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2query`, `asm2keycloak`, `asm2script`,
`script2operation`, `asm2rdbms`, `rdbms2liquibase` and `esm2ui`.

#### Scenario: Pipeline layout is the default
- **WHEN** a project is generated without a `usePipeline` parameter
- **THEN** `application/model/pipeline.yaml` exists
- **AND** `application/model/pom.xml` declares `judo-pipeline-maven-plugin` with goal `execute` and no `judo-tatami-workflow-maven-plugin`

#### Scenario: RDBMS dialects and naming follow the generation parameters
- **WHEN** a project is generated with `sqlDialects=postgresql,hsqldb`
- **THEN** the `asm2rdbms` stage in `pipeline.yaml` lists the dialects `postgresql` and `hsqldb`
- **AND** the pipeline `properties` map each `rdbms*` key to the same-named Maven property of `application/pom.xml`

#### Scenario: Model files keep their bundle layout
- **WHEN** the generated project builds `application/model`
- **THEN** the server-side models are packaged under `/model` in the model bundle as before
- **AND** the `<model>-ui.*` files are excluded from that bundle

### Requirement: Build switches SHALL reach the pipeline through alias properties
`pipeline.yaml` SHALL read model validation from `${pipeline.validateModels}` and generator checksum
validation from `${pipeline.validateChecksum}`. The model pom SHALL define these as
`<pipeline.validateModels>${validateModels}</pipeline.validateModels>` and
`<pipeline.validateChecksum>${validateChecksum}</pipeline.validateChecksum>`, so that `-D` overrides on the
command line apply. The plugin reads raw pom properties.

#### Scenario: Quick build skips model validation
- **WHEN** the generated project runs `mvn install -DvalidateModels=false`
- **THEN** the pipeline runs with validation disabled

#### Scenario: Reckless build skips checksum validation
- **WHEN** the generated project runs with `-DvalidateChecksum=false`
- **THEN** no pipeline generator fails on a checksum mismatch

### Requirement: Code generators SHALL run inside the pipeline at their former destinations
When `usePipeline` is true, `pipeline.yaml` SHALL declare one generator per former module `generate`
execution, for each enabled module. Each generator's `targetDirectory` SHALL be the destination the old
execution wrote to, so the module's `.generator-ignore` and `.generated-files-*` remain authoritative.

| generator | condition | targetDirectory |
|---|---|---|
| `psm-sdk` | sdk module | `../sdk/target/generated-sources` |
| `psm-internal` | internal module | `../internal/target/generated-sources` |
| `psm-rest` | rest module | `../rest/target/generated-sources` |
| `psm-app` | application module | `../app/src/main/java` |
| `ui-react-<actor>` | frontend module, per actor | `../frontend-react/<actorPath>` |
| `ui-typescript-rest-<actor>` | frontend module, per actor | `../frontend-react/<actorPath>/src/services` |
| `ui-e2e-<actor>` | e2e module, per actor | `../e2e/<actorPath>` |

#### Scenario: Module poms no longer generate
- **WHEN** a project is generated with `usePipeline` true
- **THEN** the `sdk`, `internal`, `rest`, `app`, `frontend-react/<actor>` and `e2e/<actor>` poms contain no `generate` goal execution
- **AND** they still contain the `checksum`, `resetChecksum` and `synchronizeGitignore` executions they had before

#### Scenario: One UI generator set per actor
- **WHEN** the ESM model has two actor types `A` and `B` and the frontend module is enabled
- **THEN** `pipeline.yaml` contains `ui-react` and `ui-typescript-rest` entries for `A` and for `B`, each with `applications` naming its actor and its own target directory

#### Scenario: Disabled modules get no generator
- **WHEN** a project is generated with `generateRestModule=false`
- **THEN** `pipeline.yaml` contains no `psm-rest` generator

#### Scenario: Override folders referenced by the pipeline always exist
- **WHEN** a project is generated with the frontend module enabled
- **THEN** `frontend-react/generator-overrides/ui-react/` and `frontend-react/generator-overrides/ui-typescript/` exist, each with a placeholder file
- **AND** every directory URI listed in a `pipeline.yaml` generator resolves, so the pipeline does not fail on an unresolved template URI

### Requirement: UI model consumers SHALL copy the pipeline output
When `usePipeline` is true, `frontend-react/model/pom.xml` and `e2e/model/pom.xml` SHALL NOT run
`judo-tatami-client-workflow-maven-plugin`. They SHALL copy `<model>-ui.model` and `<model>-ui.json` from
`application/model/target/generated-resources/model` with `maven-resources-plugin:copy-resources`. They
SHALL declare a `provided` dependency on the project's `-application-model` artifact so the reactor builds
the model module first.

#### Scenario: Frontend model follows the model module
- **WHEN** the generated project builds the full reactor
- **THEN** `application/model` completes before `frontend-react/model` and `e2e/model`
- **AND** both contain the `<model>-ui.model` and `<model>-ui.json` produced by the pipeline's `esm2ui` stage

#### Scenario: Frontend-only build produces the UI model
- **WHEN** `judo.sh` runs a frontend-only build
- **THEN** it installs `application/model` before building `frontend-react`

### Requirement: The workflow layout SHALL remain available behind usePipeline=false
When `usePipeline` is false, every template SHALL render exactly as it did before this change, and
`pipeline.yaml` SHALL NOT be generated.

#### Scenario: Opt out of the pipeline
- **WHEN** a project is generated with `usePipeline=false`
- **THEN** no `application/model/pipeline.yaml` is generated
- **AND** `application/model/pom.xml` runs `judo-tatami-workflow-maven-plugin:default-workflow`, the UI model poms run `judo-tatami-client-workflow-maven-plugin`, and every module pom keeps its `generate` execution
