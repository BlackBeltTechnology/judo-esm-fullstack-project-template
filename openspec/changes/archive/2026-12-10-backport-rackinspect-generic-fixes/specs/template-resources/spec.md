# Spec Delta

## ADDED Requirements

### Requirement: The actor parameter file SHALL carry the root UI generator keys

In pipeline mode, `frontend-react/<actorPath>/generator-parameter.properties` SHALL be rendered (not copied) on every
generation. For each of `useTableRowHighlighting`, `useTableContextMenus`, `useInlineColumnFilters`,
`customComponentAnnotationPrefix` and `debugPrint` that is set in the generation parameters, the file SHALL contain one
`<key>=<value>` line with that value; keys that are not set SHALL NOT appear. The file SHALL state that it is generated
and that these keys are set in the root `generator-parameter.properties`. Its registration conditions stay unchanged.

#### Scenario: Root sets a UI key

- **WHEN** the project is generated with `useTableRowHighlighting=true` in the generation parameters
- **THEN** every frontend actor's `generator-parameter.properties` contains `useTableRowHighlighting=true`

#### Scenario: No UI key set

- **WHEN** none of the five keys is set
- **THEN** every frontend actor's `generator-parameter.properties` contains no `key=value` line

#### Scenario: Keys that the UI generators do not read

- **WHEN** the generation parameters set `tablePageLimit`
- **THEN** no actor `generator-parameter.properties` contains `tablePageLimit`

### Requirement: The root .gitignore SHALL ignore judo.sh database dumps

The generated root `.gitignore` SHALL contain the pattern `*_dump_*.tar.gz`, matching the archives `./judo.sh dump`
writes in the current directory.

#### Scenario: Dump in the project root

- **WHEN** `./judo.sh dump` writes `<schema_name>_dump_<timestamp>.tar.gz` in the project root
- **THEN** `git status` does not list the archive

### Requirement: The internal SDK generation SHALL include Guice modules when enabled

When `generateGuiceModules` is on (default), the `psm-internal` generation SHALL use, in addition to its other template
URIs, `judo-psm-generator-sdk-core-guice` at `${judo-psm-generator-sdk-core-version}`, and SHALL pass the template
parameter `guicePrefix` = `${project.groupId}.<lowercase model name>.guice`. This SHALL hold for the pipeline generator
`psm-internal` in `model/pipeline.yaml` and for the workflow execution `execute-psm-internal-generation` in
`internal/pom.xml` alike. The generated `internal/pom.xml` SHALL then depend on
`hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-guice` and on `com.google.inject:guice` with scope `provided`.
When `generateGuiceModules` is off, none of these entries SHALL be generated.

#### Scenario: Default generation

- **WHEN** a project is generated without `generateGuiceModules`
- **THEN** `psm-internal` lists the guice URI and `guicePrefix`, `internal/pom.xml` has both dependencies, and the
  built `internal` module contains `<groupId>.<model>.guice.<Model>DaoModules`

#### Scenario: Guice generation off

- **WHEN** a project is generated with `generateGuiceModules=false`
- **THEN** neither `model/pipeline.yaml` nor `internal/pom.xml` mentions `judo-psm-generator-sdk-core-guice`,
  `guicePrefix` or `com.google.inject:guice`

#### Scenario: Workflow layout

- **WHEN** a project is generated with `usePipeline=false`
- **THEN** `execute-psm-internal-generation` lists the same URIs and template parameters as the pipeline
  `psm-internal` generator would, including the guice URI and `guicePrefix`
