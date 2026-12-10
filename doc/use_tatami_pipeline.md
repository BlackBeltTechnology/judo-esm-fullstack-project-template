# Model build and code generation through judo-tatami-pipeline

Generated projects build every model and run every code generator in **one** `judo-pipeline-maven-plugin:execute`
run in `application/model`, configured by the generated `application/model/pipeline.yaml`. This is the default
(`usePipeline=true`). `usePipeline=false` keeps the previous workflow-plugin layout, byte for byte.

Change: `openspec/changes/adopt-yaml-pipeline` (JNG-6460; master change in the judo-ng superproject, decisions
D1–D10). Reference implementation: RackInspect develop (#259).

## Layout

| Module | Pipeline layout (`usePipeline=true`, default) | Workflow layout (`usePipeline=false`) |
|---|---|---|
| `application/model` | `judo-pipeline-maven-plugin:execute` (profile `create-models`, `!skipModels`) with `config`, `esm`, `modelVersion`, `destination`; stages `esm2psm` … `rdbms2liquibase`, `esm2ui`; all generators | `judo-tatami-workflow-maven-plugin:default-workflow` |
| `frontend-react/model`, `e2e/model` | `maven-resources-plugin` `copy-ui-model` of `<model>-ui.model` / `-ui.json` from `application/model/target/generated-resources/model`; `provided` dependency on `-application-model` (reactor order) | `judo-tatami-client-workflow-maven-plugin` (esm2ui again) |
| `sdk`, `internal`, `rest`, `app` | no `generate`; `checksum`, `resetChecksum`, `synchronizeGitignore` stay | `judo-psm-generator-maven-plugin:generate` |
| `frontend-react/<actor>`, `e2e/<actor>` | no `generate`, no generator-only plugin dependencies; checksum executions stay | `judo-ui-generator-maven-plugin:generate` |

Each generator keeps its former destination, so the module's `.generator-ignore` and `.generated-files-*` stay
authoritative:

| Generator | Condition | `targetDirectory` |
|---|---|---|
| `psm-sdk` | `generateSdkModule` | `../sdk/target/generated-sources` |
| `psm-internal` | `generateInternalModule` (Guice DAO modules: `generateGuiceModules`) | `../internal/target/generated-sources` |
| `psm-rest` | `generateRestModule` | `../rest/target/generated-sources` |
| `psm-app` | `generateApplicationModule` | `../app/src/main/java` |
| `ui-react-<actorPath>` | `generateFrontendModule`, per actor | `../frontend-react/<actorPath>` |
| `ui-typescript-rest-<actorPath>` | `generateFrontendModule`, per actor | `../frontend-react/<actorPath>/src/services` |
| `ui-e2e-<actorPath>` | `generateE2eModule`, per actor | `../e2e/<actorPath>` |

## The switch

`StoredVariableHelper.shouldUsePipeline()` (`{{# if shouldUsePipeline }}`, registry `#shouldUsePipeline()`):
`true` by default, the value of `usePipeline` when set, and always `false` without the model module
(`generateModelModule=false`). Opt out per project in `generator-parameter.properties`:

```properties
usePipeline=false
```

Every pipeline difference is a `{{# if shouldUsePipeline }} … {{ else }} … {{/ if }}` block whose `else` branch is
the previous template text; the template-test compares a `usePipeline=false` generation with a committed baseline
(`WorkflowByteIdentityTest`).

## Generated files (pipeline layout only)

- `application/model/pipeline.yaml` — rendered from `model/pipeline.yaml.hbs`:
  - `asm2rdbms.dialects` from `sqlDialects` (helper `dialects`: split on `,`, trimmed, default `hsqldb`);
  - `validation.enabled: ${pipeline.validateModels}`; `properties` = the eight `rdbms*` properties.
- `frontend-react/generator-overrides/ui-react/gitkeep`, `…/ui-typescript/gitkeep` — the override URIs listed in
  `pipeline.yaml` must resolve.
- `frontend-react/<actorPath>/generator-parameter.properties` — the pipeline requires every `parameterFiles` entry
  to exist. Rewritten on every generation with the UI generator keys set in the root `generator-parameter.properties`
  (`useTableRowHighlighting`, `useTableContextMenus`, `useInlineColumnFilters`, `customComponentAnnotationPrefix`,
  `debugPrint`); set them there, not in the actor file.
- `application/pom.xml` gets `judo-tatami-pipeline-version` (from `judo-version.properties`, written by
  `judo.sh update`).

The generated root pom keeps `model/pipeline.yaml` and `**/generator-parameter.properties` out of
`application/.gitignore`, so a fresh clone builds without regenerating.

## Customisation hooks

Override (replace) a fragment by putting a file with the same path into `application/generator-overrides/`:

| Fragment | Content |
|---|---|
| `model/pipeline.yaml.generator-psm-sdk.fragment.hbs`, `…-psm-internal…`, `…-psm-rest…`, `…-psm-app…` | one PSM generator entry |
| `model/pipeline.yaml.generator-ui-react.fragment.hbs`, `…-ui-typescript-rest…`, `…-ui-e2e…` | one UI generator entry, rendered per actor (`actorType` in context) |
| `model/pipeline.yaml.extra-generators.fragment.hbs` | additional generators (empty) |
| `model/pom.xml.extra-properties.fragment.hbs`, `…extra-plugins…`, `…extra-profiles…` | model-pom additions (empty) |

Example: an extra template URI on psm-internal is an override of
`model/pipeline.yaml.generator-psm-internal.fragment.hbs` that adds one `uris` line. (The Guice DAO modules that
RackInspect once added this way are generated by default since JNG-6467, switch `generateGuiceModules`.)

The pipeline resolves generator template variables from the **model module's** Maven properties first, then
`templateParameters`, then the parameter files. Variables that used to come from module-pom properties belong in the
generator fragment or in `model/pom.xml.extra-properties.fragment.hbs`. The frontend `overrideDirectory` parameter is
taken over only as a plain path relative to `frontend-react`; other values fall back to
`frontend-react/generator-overrides` (helper `pipelineOverrideDirectory`).

## Build switches

The plugin reads raw pom properties, so `-D` reaches `pipeline.yaml` only through aliases defined in the model pom:

| Alias in `pipeline.yaml` | Set by |
|---|---|
| `pipeline.validateModels` | `= ${validateModels}` (`-DvalidateModels=…`) |
| `pipeline.validateChecksum` | `= ${validateChecksum}` (`-DvalidateChecksum=false`, `judo.sh -i`, reckless) |
| `pipeline.generate.psm` = `false` | profile on `skipGeneratePsm` |
| `pipeline.generate.uiReact` = `false` | profiles on `skipGenerateFrontendReact`, `skipFrontendReact`, `skipReact`, `skipFrontendModel` |
| `pipeline.generate.uiServices` = `false` | profiles on `skipGenerateServices`, `skipFrontendReact`, `skipReact`, `skipFrontendModel` |
| `pipeline.generate.uiE2e` = `false` | profiles on `skipGenerateE2E`, `skipE2E` |

`esm2ui` itself always runs. `-DdialectList`, `-DuseCache` and `-Drdbms*` have no effect in the pipeline layout:
change `sqlDialects` / the `rdbms*` generation parameters and regenerate. In reckless mode the database judo.sh
starts must be one of the project's `sqlDialects`. The pipeline has no UI model validation.

## judo.sh

- Frontend-only build: installs `application/model` with `-DskipGeneratePsm` first (UI model and UI sources are
  regenerated, backend sources are not).
- `-a` (application module only): unchanged; a new custom operation needs a build that includes `application/model`.
- `-M` (`skipModels`): code generation is skipped together with the models (judo.sh prints a note); the build uses
  the sources of the last full build. After `judo.sh prune` or on a fresh clone, run one full build first.

## clean

The PSM generators write into `sdk|internal|rest/target/generated-sources` while `application/model` builds. Those
modules therefore keep `generated-sources/**` on `clean`; `application/model` deletes them in its own `clean`
(profile `create-models`, so `-DskipModels` keeps them).

## Known differences to the workflow layout

- RDBMS / Liquibase model files: table and foreign-key order differ; the schema incremental comparison of both
  modes' RDBMS models reports no change.
- `frontend-react/<actor>` (UI model built in memory): `export type <Class>Attributes = '';` for classes without
  attributes in `src/services/data-api/model`, one blank line in `DashboardPage/index.tsx`, the order of alternative
  applications; the matching `.generated-files-*` checksums. All other generated sources are equal.
- Plugin log noise: `Yaml file not defined …/ui-react/ui-react` (cosmetic).

## Verification (template-test)

`judo-esm-fullstack-project-template-test` generates Northwind in both modes and variants, asserts the content with
JUnit (`PipelineLayoutTest`, `WorkflowByteIdentityTest`, `FeatureVersionsTest`), builds the generated project with
the invoker and runs `src/test/resources/esm/root/verify.groovy` on the clone (skip switches, checksum switch, blank
plugin version, clean with `-DskipModels`, and a file-by-file comparison with a `usePipeline=false` build).
