## ADDED Requirements

### Requirement: The registry SHALL declare the pipeline-only templates conditionally
The application `fullstack-project.yaml` SHALL register, each with `conditionExpression` containing
`#shouldUsePipeline()`:
- `model/pipeline.yaml` from `model/pipeline.yaml.hbs`, not actor-based;
- `frontend-react/generator-overrides/ui-react/gitkeep` and `frontend-react/generator-overrides/ui-typescript/gitkeep`
  (copy, not actor-based, also `#shouldGenerateFrontendModule()`);
- `frontend-react/<actorPath>/generator-parameter.properties` (actor-based, also `#shouldGenerateFrontendModule()`).

#### Scenario: Registered and rendered by default
- **WHEN** the application templates are generated with defaults
- **THEN** `application/model/pipeline.yaml`, both override `gitkeep` files and one `generator-parameter.properties` per frontend actor are produced

#### Scenario: Not rendered in workflow mode
- **WHEN** the application templates are generated with `usePipeline=false`, or with `generateModelModule=false`
- **THEN** none of these files is produced

### Requirement: Generated poms SHALL carry the pipeline plugin version in pipeline mode
In pipeline mode, `pom.xml.judo-properties-definition.fragment.hbs` SHALL emit
`<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>`, supplied by the
`judoTatamiPipelineVersion` template parameter. In workflow mode it SHALL emit nothing new.

#### Scenario: Version reaches the model module
- **WHEN** a project is generated with `judoTatamiPipelineVersion=1.1.0.X`
- **THEN** `application/pom.xml` defines `judo-tatami-pipeline-version` = `1.1.0.X`
- **AND** `application/model/pom.xml` uses `${judo-tatami-pipeline-version}` without redefining it

### Requirement: The root pom SHALL map the pipeline plugin for m2e
In pipeline mode the root `pom.xml.hbs` lifecycle-mapping SHALL ignore `judo-pipeline-maven-plugin:execute`
instead of the `judo-tatami-workflow-maven-plugin` and `judo-tatami-client-workflow-maven-plugin`
`default-workflow` goals. Workflow mode keeps today's mapping.

#### Scenario: m2e mapping in pipeline mode
- **WHEN** the root templates are generated with defaults
- **THEN** the root `pom.xml` lifecycle-mapping has a `pluginExecutionFilter` for `judo-pipeline-maven-plugin` goal `execute`, and none for the two workflow plugins

### Requirement: pipeline.yaml SHALL expose one fragment per generator
`model/pipeline.yaml.hbs` SHALL render each generator entry from its own fragment, overridable (replaced)
through `generator-overrides`:
- `model/pipeline.yaml.generator-psm-sdk.fragment.hbs`, `…generator-psm-internal…`, `…generator-psm-rest…`,
  `…generator-psm-app…`;
- `…generator-ui-react…`, `…generator-ui-typescript-rest…`, `…generator-ui-e2e…` (rendered per actor with the
  actor in context).

It SHALL also include `model/pipeline.yaml.extra-generators.fragment.hbs` (empty) at the end of `generators`.

#### Scenario: Default fragments render the template generators only
- **WHEN** the templates are generated with no overrides
- **THEN** `pipeline.yaml` contains exactly the template-defined generators

#### Scenario: Overriding one generator
- **WHEN** a project overrides `model/pipeline.yaml.generator-psm-internal.fragment.hbs` to add a URI
- **THEN** only the psm-internal entry changes in the regenerated `pipeline.yaml`

### Requirement: Pipeline-mode generated files SHALL stay tracked
In pipeline mode, the `ignoredFiles` of the generated root pom's `synchronize-application-gitignore` SHALL
also list `model/pipeline.yaml` and `**/generator-parameter.properties`, so they are never written to
`application/.gitignore`. Workflow mode keeps today's list.

#### Scenario: Pipeline config is committable
- **WHEN** a generated project in pipeline mode runs `synchronizeGitignore`
- **THEN** `application/.gitignore` lists neither `model/pipeline.yaml` nor any `generator-parameter.properties`

### Requirement: The model pom SHALL expose fragment hooks in pipeline mode
The pipeline branch of `model/pom.xml.hbs` SHALL include `model/pom.xml.extra-properties.fragment.hbs`,
`model/pom.xml.extra-plugins.fragment.hbs` and `model/pom.xml.extra-profiles.fragment.hbs`. All three are
empty by default and overridable through `generator-overrides`.

#### Scenario: Project-specific model-pom profile without .generator-ignore
- **WHEN** a project puts a profile into `generator-overrides/model/pom.xml.extra-profiles.fragment.hbs` and regenerates
- **THEN** the generated `application/model/pom.xml` contains that profile and stays generator-owned
