## Why

Generated projects still build their models with the per-module `judo-tatami-workflow` /
`judo-tatami-client-workflow` plugins and run each code generator as a separate `generate` execution in
its module pom. RackInspect (develop `c7e8f227`, "Zeta update", #259) moved all of this into a single
`judo-pipeline-maven-plugin:execute` run driven by `application/model/pipeline.yaml`. Its full build
dropped from about 2:20 to about 1:47. To get there it hand-edited 10 template-generated poms and listed
them in `.generator-ignore`. Every other project would have to repeat that by hand, and RackInspect's
copies will drift from the template.

The upstream blockers are fixed on judo-ng develop:
- JNG-6445: models saved, PSM false positive fixed.
- JNG-6450 / JNG-6451: the UI model is saved and the model version placeholder replaced.
- JNG-6452: generators run inside the pipeline.
- JNG-6454: build performance.
- JNG-6446: the Karaf startup schema check runs without Epsilon.

`versions` develop pins `judo-tatami-pipeline-version` `603b8be0` and `judo-zeta-version` `19e56314`. The
template can now emit the pipeline layout itself.

## What Changes

- New generation flag `usePipeline`, **default `true`**. `false` emits the current workflow-plugin layout
  unchanged, as an escape hatch.
- New template `model/pipeline.yaml.hbs`:
  - all transformation stages on engine `ZETA`, with `asm2rdbms` dialects taken from `dialectList` and the
    `rdbms*` properties;
  - validation bound to `validateModels`;
  - one generator entry per former `generate` execution: `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`,
    and per actor `ui-react`, `ui-typescript-rest`, `ui-e2e`;
  - each generator keeps its old target directory, so the existing `.generator-ignore` and
    `.generated-files-*` stay valid.
- `model/pom.xml.hbs`, when `usePipeline`:
  - `judo-pipeline-maven-plugin:execute` with `config` = `pipeline.yaml` replaces
    `judo-tatami-workflow-maven-plugin:default-workflow`;
  - `pipeline.validateModels` / `pipeline.validateChecksum` alias properties, so `-DvalidateModels=false` and
    `-DvalidateChecksum=false` still reach the plugin;
  - the node and pnpm properties the UI generators need;
  - the backend model bundle excludes `*-ui.*`.
- `frontend-react/model/pom.xml.hbs` and `e2e/model/pom.xml.hbs`, when `usePipeline`:
  - `judo-tatami-client-workflow` is removed;
  - `maven-resources-plugin:copy-resources` copies `<model>-ui.model` / `<model>-ui.json` from the model
    module's output;
  - a `provided` dependency on `<artifactId>-application-model` orders the reactor.
- `sdk`, `internal`, `rest`, `app`, `frontend-react/actor` and `e2e/actor` pom templates, when `usePipeline`:
  - the `generate` executions and their generator-only plugin dependencies are not emitted;
  - `checksum`, `resetChecksum` and `synchronizeGitignore` stay.
- Root `pom.xml.hbs`: the m2e lifecycle mapping for `judo-pipeline-maven-plugin:execute` replaces the two
  workflow-plugin mappings when `usePipeline`.
- `judo.sh.hbs`: the frontend-only build installs `application/model` first, because the UI model now comes
  from there.
- Version wiring:
  - new `judoTatamiPipelineVersion` template parameter;
  - a `<judo-tatami-pipeline-version>` line in `pom.xml.judo-properties-definition.fragment.hbs`;
  - a pin in the template's own pom and the template-test generator configuration.
- Override folders: the template always emits `frontend-react/generator-overrides/ui-react/` and
  `ui-typescript/` with a placeholder file, so every override URI in `pipeline.yaml` resolves. The pipeline
  fails on a missing template URI; the old plugin only warned.
- **BREAKING** for existing generated projects that hand-edited any of the poms above or protected them in
  `.generator-ignore`. Their regenerate output changes shape. Migration: drop those entries from
  `.generator-ignore` and regenerate. `usePipeline=false` keeps the old layout.

Out of scope, stays project-specific: RackInspect's scheduler `osgi-liquibase` swap, its test-pom query-model
settings, the removal of its ai_service frontend module, and its Karaf `epsilon-runtime` fragment.

## Capabilities

### New Capabilities
- `model-build-pipeline`: How a generated project builds its models and runs its code generators. One YAML
  pipeline run in the model module, its generator targets, the UI model hand-off to frontend-react and e2e,
  and the `usePipeline=false` fallback.

### Modified Capabilities
- `template-helpers`: a new `usePipeline` generation flag whose default is `true`, unlike the other optional
  flags.
- `template-resources`: the registry declares `model/pipeline.yaml`, conditional on `usePipeline`; the root
  pom carries the pipeline m2e mapping and `judo-tatami-pipeline-version`.
- `template-test`: the Northwind generated-project build runs through the YAML pipeline by default, and the
  `usePipeline=false` layout still generates.

## Impact

- **Templates** (`judo-esm-fullstack-project-template-application`):
  - `model/pom.xml.hbs`, new `model/pipeline.yaml.hbs`;
  - `frontend-react/model/pom.xml.hbs`, `e2e/model/pom.xml.hbs`;
  - `sdk`, `internal`, `rest`, `app` `pom.xml.hbs`;
  - `frontend-react/actor/pom.xml.hbs`, `e2e/actor/pom.xml.hbs`;
  - `pom.xml.judo-properties-definition.fragment.hbs`;
  - `fullstack-project.yaml` registration.
- **Templates** (`-root`): `pom.xml.hbs` (m2e mapping, version property), `judo.sh.hbs`.
- **Helpers** (`-common`): `StoredVariableHelper.USE_PIPELINE` and `shouldUsePipeline()`.
- **Build**: the template pom and `judo-esm-fullstack-project-template-test/pom.xml` get a
  `judo-tatami-pipeline-version` pin and a `judoTatamiPipelineVersion` parameter. The generated project gains
  a dependency on `hu.blackbelt.judo.tatami:judo-pipeline-maven-plugin`.
- **Downstream**:
  - RackInspect can delete its hand-maintained `pipeline.yaml` and 10 `.generator-ignore` pom entries once it
    regenerates on the released template.
  - Other projects pick up the pipeline on their next template bump.
- **Rollback**: set `usePipeline=false` in `generator-parameter.properties` (per project) or revert the
  template version. No runtime or database impact: the model files produced are equal to the workflow
  plugins' output, as RackInspect's old-vs-new comparison showed (DB files equal up to table and foreign-key
  order, UI model equal except the version field).
