# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/model`

Handlebars templates for the generated `-model` Maven module and its `pipeline.yaml`: the generator entries, their extension points, and the model POM.

| File | Purpose |
| --- | --- |
| `pipeline.yaml.extra-generators.fragment.hbs` | Extension point for extra generators. Only a comment that says to add a file in generator-overrides. `pipeline.yaml.hbs` includes it last in `generators:`. |
| `pipeline.yaml.generator-psm-app.fragment.hbs` | Generator entry `psm-app` (engine psm, type psm-sdk-core), writing to `../app/src/main/java`, with the empty-custom-operation-osgi uri. Included only when `shouldGenerateApplicationModule` is set. |
| `pipeline.yaml.generator-psm-internal.fragment.hbs` | Generator entry `psm-internal`, writing to `../internal/target/generated-sources`. Adds the Guice and standalone guice-operation uris behind their flags. Validates checksum with `pipeline.validateChecksum`. |
| `pipeline.yaml.generator-psm-rest.fragment.hbs` | Generator entry `psm-rest` (type `psm-jaxrs`), writing to `../rest/target/generated-sources`. Adds OpenAPI template parameters only when `isGenerateOpenApiAnnotations` is set. |
| `pipeline.yaml.generator-psm-sdk.fragment.hbs` | Generator entry `psm-sdk` (type psm-sdk-core), writing to `../sdk/target/generated-sources`, with the api and operation prefixes. |
| `pipeline.yaml.generator-ui-e2e.fragment.hbs` | Generator entry `ui-e2e-<actor>` per frontend actor: Playwright e2e template, target `../e2e/<actor>`, Node and pnpm versions as template parameters. |
| `pipeline.yaml.generator-ui-react.fragment.hbs` | Generator entry `ui-react-<actor>` per frontend actor, target `../frontend-react/<actor>`. Defaults `appVersion` to 1.0.0 and the MUI license plan to `community`. |
| `pipeline.yaml.generator-ui-typescript-rest.fragment.hbs` | Generator entry `ui-typescript-rest-<actor>` per frontend actor. Writes services to `../frontend-react/<actor>/src/services`, with API, service and axios template uris. |
| `pipeline.yaml.hbs` | Generated `judo-pipeline-maven-plugin` config for the whole model. Enables all stages from `esm2psm` to `esm2ui`, sets validation with `framework: zeta`, passes the rdbms naming properties, and includes the generators selected by the `shouldGenerate` flags. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty extension point for extra `<plugins>` of the model POM. Only comments. Included only in pipeline mode. |
| `pom.xml.extra-profiles.fragment.hbs` | Empty extension point for extra `<profile>` entries. Only comments. Included at the end of the profiles in pipeline mode. |
| `pom.xml.extra-properties.fragment.hbs` | Empty extension point for `<properties>` of the model POM. Only comments. Included in pipeline mode. |
| `pom.xml.hbs` | Generated model POM (bundle packaging). In pipeline mode it sets the `pipeline.*` aliases and `pipeline.generate` switches and runs `judo-pipeline-maven-plugin` in profile `create-models`. The legacy branch runs `judo-tatami-workflow-maven-plugin`. The `pipeline-skip-*` profiles set the generate switches to false. |
