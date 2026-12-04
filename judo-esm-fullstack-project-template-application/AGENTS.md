# judo-esm-fullstack-project-template-application — template records

Rows for `src/main/resources/` (kept here, not in the resources tree, so they are not packaged into the template jar).

| File | Purpose |
|---|---|
| `src/main/resources/fullstack-project.yaml` | Template registry. Pipeline-only (`#shouldUsePipeline()`): `model/pipeline.yaml`; with `#shouldGenerateFrontendModule()` the two override `gitkeep` copies and actor-based `frontend-react/<actorPath>/generator-parameter.properties`. Fragments (`{{> }}` partials) are not registered. See change: adopt-yaml-pipeline. |
| `src/main/resources/model/pipeline.yaml.hbs` | `application/model/pipeline.yaml`: ZETA, 11 stages, `asm2rdbms.dialects` via `dialects sqlDialects`, validation alias, 8 `rdbms*` properties, generators from one partial each + `extra-generators`. |
| `src/main/resources/model/pipeline.yaml.generator-*.fragment.hbs` | One generator entry each (`psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`; per actor `ui-react`, `ui-typescript-rest`, `ui-e2e` with partial hash `actorType=actorType`); values = former module/actor `generate` executions; `enabled`/`validateChecksum` = `pipeline.*` aliases. Overridable via `generator-overrides`. |
| `src/main/resources/model/pipeline.yaml.extra-generators.fragment.hbs` | Empty hook for extra generators. |
| `src/main/resources/model/pom.xml.hbs` | Pipeline branch: `pipeline.*` aliases, node/pnpm/UI template version properties, `judo-pipeline-maven-plugin:execute` + clean filesets in `create-models`, bundle filter `!*-ui.*`, `pipeline-skip-*` profiles, `extra-*` fragment hooks. `else` = workflow text verbatim. |
| `src/main/resources/model/pom.xml.extra-{properties,plugins,profiles}.fragment.hbs` | Empty model-pom hooks (pipeline layout only). |
| `src/main/resources/frontend-react/model/pom.xml.hbs`, `e2e/model/pom.xml.hbs` | Pipeline branch: `copy-ui-model` from `../../model/target/generated-resources/model` + `provided` dep on `-model`. |
| `src/main/resources/{sdk,internal,rest,app}/pom.xml.hbs` | Pipeline branch: no `generate` (comment to `pipeline.yaml`); sdk/internal/rest `default-clean` excludes `generated-sources/**`. |
| `src/main/resources/{frontend-react,e2e}/actor/pom.xml.hbs` | Pipeline branch: no `generate`, no generator plugin `<dependencies>`; checksum executions kept. |
| `src/main/resources/frontend-react/actor/generator-parameter.properties` | Copy: comment-only actor parameter file (pipeline `parameterFiles`). |
| `src/main/resources/frontend-react/generator-overrides/{ui-react,ui-typescript}/gitkeep` | Copy: keeps the override URIs resolvable. |
| `src/main/resources/pom.xml.judo-properties-definition.fragment.hbs` | `judo-tatami-pipeline-version` line inside standalone `{{# if shouldUsePipeline }}` tags. |
