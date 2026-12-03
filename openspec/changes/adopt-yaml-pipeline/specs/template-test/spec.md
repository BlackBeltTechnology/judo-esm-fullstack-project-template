## ADDED Requirements

### Requirement: The Northwind project SHALL build through the YAML pipeline
The template-test generator executions SHALL pass `judoTatamiPipelineVersion` =
`${judo-tatami-pipeline-version}` and leave `usePipeline` unset (default `true`). The `generatorTest`
invoker build of the generated Northwind project SHALL run the model build through `judo-pipeline-maven-plugin`.

#### Scenario: Default generation builds on the pipeline
- **WHEN** `mvn clean install` runs the template-test module with the `generatorTest` profile
- **THEN** the generated `application/model/pipeline.yaml` exists
- **AND** the invoker build succeeds with the model module running `judo-pipeline-maven-plugin:execute`

### Requirement: The workflow fallback SHALL stay generatable
The template test SHALL include a generation check with `usePipeline=false`. The check SHALL assert that the
workflow layout is produced and that no `pipeline.yaml` is generated.

#### Scenario: Opt-out generation
- **WHEN** the template test generates Northwind with `usePipeline=false`
- **THEN** no `application/model/pipeline.yaml` exists
- **AND** `application/model/pom.xml` declares `judo-tatami-workflow-maven-plugin`
