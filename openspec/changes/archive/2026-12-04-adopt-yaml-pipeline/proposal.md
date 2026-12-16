## Why

Module change for feature `adopt-yaml-pipeline` (JNG-6460, branch `feature/JNG-6460_AdoptYamlPipeline`).
The motivation, scope, product-level capability (`model-build-pipeline`) and design live in the master
change at the judo-ng superproject: `openspec/changes/adopt-yaml-pipeline/` (`proposal.md`, `design.md`,
`specs/model-build-pipeline/spec.md`).

In short: generated projects should build all models and run all code generators in one
`judo-pipeline-maven-plugin:execute` run driven by a generated `application/model/pipeline.yaml`, as
RackInspect does by hand since develop `c7e8f227`. This is the default (`usePipeline=true`); `usePipeline=false`
keeps today's workflow-plugin layout byte for byte.

## What Changes

This module implements the master change. Template-local changes:
- `StoredVariableHelper`:
  - new `usePipeline` flag, `shouldUsePipeline()` (default `true`, always `false` without the model module);
  - new `dialects(sqlDialects)` helper.
- New template `model/pipeline.yaml.hbs`, with one overridable fragment per generator plus
  `extra-generators`; model-pom fragments (properties, plugins, profiles).
- Pipeline branches in:
  - `model/pom.xml.hbs`, `frontend-react/model/pom.xml.hbs`, `e2e/model/pom.xml.hbs`;
  - `sdk|internal|rest|app/pom.xml.hbs`, `frontend-react/actor/pom.xml.hbs`, `e2e/actor/pom.xml.hbs`;
  - root `pom.xml.hbs` (m2e mapping) and `judo.sh.hbs`;
  - `pom.xml.judo-properties-definition.fragment.hbs` (`judo-tatami-pipeline-version`).
- New pipeline-only copy templates:
  - `frontend-react/generator-overrides/ui-react/gitkeep` and `…/ui-typescript/gitkeep`;
  - per-actor `frontend-react/<actor>/generator-parameter.properties`.
- `fullstack-project.yaml` registrations for the new templates, under `#shouldUsePipeline()`.
- Template root pom and template-test: `judo-tatami-pipeline-version` pin and `judoTatamiPipelineVersion`
  parameter. Fix the template-test invoker so the generated Northwind project is actually built.

## Capabilities

### New Capabilities
None in this module (the product capability `model-build-pipeline` is in the master change).

### Modified Capabilities
- `template-helpers`: new `usePipeline` flag (default `true`, gated on the model module) and `dialects` helper.
- `template-resources`: the registry declares the pipeline-only templates; the generated poms carry
  `judo-tatami-pipeline-version` in pipeline mode; the root pom maps the pipeline plugin for m2e.
- `template-test`: the generated Northwind project is actually built (invoker fixed), through the pipeline by
  default. The `usePipeline=false` output is regression-checked against the current template.

## Impact

- `judo-esm-fullstack-project-template-common`: `StoredVariableHelper`.
- `judo-esm-fullstack-project-template-application`: the templates listed above, plus `fullstack-project.yaml`.
- `judo-esm-fullstack-project-template-root`: `pom.xml.hbs`, `judo.sh.hbs`.
- `judo-esm-fullstack-project-template-test/pom.xml`, root `pom.xml`.
- `doc/use_tatami_pipeline.md` (JNG-6453 doc part) and README migration note.
