## ADDED Requirements

### Requirement: The generated Northwind project SHALL actually be built
The `generatorTest` invoker execution SHALL point at the generated Northwind project directory through a defined
property, and the build SHALL produce a non-empty invoker report. Today `${generatedProjectDirectory}` is
undefined.

#### Scenario: Invoker builds the generated project
- **WHEN** `mvn clean install` runs the template-test module with the `generatorTest` profile
- **THEN** `target/invoker-reports` contains a result for the generated Northwind project, and it is successful

### Requirement: The Northwind project SHALL build through the YAML pipeline by default
The template-test generator configuration (root and application) SHALL pass
`judoTatamiPipelineVersion` = `${judo-tatami-pipeline-version}` and leave `usePipeline` unset.

#### Scenario: Default generation builds on the pipeline
- **WHEN** the invoker builds the generated Northwind project
- **THEN** its model module runs `judo-pipeline-maven-plugin:execute` and the build succeeds

### Requirement: The workflow fallback SHALL stay byte-identical
The template test SHALL generate Northwind a second time with `usePipeline=false` into a separate directory.
That output SHALL equal the baseline produced by the current develop template, after replacing every
`[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+` version stamp with a constant.

#### Scenario: Opt-out generation
- **WHEN** the template test generates Northwind with `usePipeline=false`
- **THEN** no `application/model/pipeline.yaml` exists and the normalised `diff -r` against the baseline is empty
