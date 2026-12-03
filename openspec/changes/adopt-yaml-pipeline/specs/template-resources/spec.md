## ADDED Requirements

### Requirement: The registry SHALL declare the pipeline configuration conditionally
The application `fullstack-project.yaml` SHALL register `model/pipeline.yaml` from `model/pipeline.yaml.hbs`
with `actorTypeBased: false` and `conditionExpression: "#shouldGenerateModelModule() && #shouldUsePipeline()"`.

#### Scenario: Registered and rendered
- **WHEN** the application templates are generated with defaults
- **THEN** `application/model/pipeline.yaml` is produced by rendering `model/pipeline.yaml.hbs`

#### Scenario: Not rendered without the model module
- **WHEN** `generateModelModule=false`
- **THEN** no `application/model/pipeline.yaml` is produced

### Requirement: Generated poms SHALL carry the pipeline plugin version
`pom.xml.judo-properties-definition.fragment.hbs` SHALL emit
`<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>`, so
`application/pom.xml` defines the property for the model module. The value SHALL be supplied by the
`judoTatamiPipelineVersion` template parameter.

#### Scenario: Version reaches the model module
- **WHEN** a project is generated with `judoTatamiPipelineVersion=1.1.0.X`
- **THEN** `application/pom.xml` defines `judo-tatami-pipeline-version` = `1.1.0.X`
- **AND** `application/model/pom.xml` uses `${judo-tatami-pipeline-version}` without redefining it

### Requirement: The root pom SHALL map the pipeline plugin for m2e
When `usePipeline` is true, the root `pom.xml.hbs` lifecycle-mapping SHALL ignore
`judo-pipeline-maven-plugin:execute` instead of the `judo-tatami-workflow-maven-plugin` and
`judo-tatami-client-workflow-maven-plugin` `default-workflow` goals.

#### Scenario: m2e mapping in pipeline mode
- **WHEN** the root templates are generated with defaults
- **THEN** the root `pom.xml` lifecycle-mapping has a `pluginExecutionFilter` for `judo-pipeline-maven-plugin` goal `execute`
- **AND** none for the two workflow plugins
