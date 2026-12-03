## 1. Make verification real, then write the failing checks

- [ ] 1.0 Fix the template-test invoker (master D7). `projectsDirectory` is `${generatedProjectDirectory}`, which is defined nowhere. Point it at the generated Northwind root (`target/test-classes/esm/root`) through a defined property. Run `mvn clean install` (Java 21) on the unchanged templates and confirm that `target/invoker-reports` holds a successful result for the generated project. If the workflow-mode Northwind build is red today, stop and report before continuing.
- [ ] 1.1 Add generation checks to `judo-esm-fullstack-project-template-test`: invoker `verify.groovy` or `maven-enforcer` `requireFilesExist`/`requireFilesDontExist` on `target/test-classes/esm/root`. They assert:
  - `application/model/pipeline.yaml` exists;
  - `application/model/pom.xml` has `judo-pipeline-maven-plugin` and no `judo-tatami-workflow-maven-plugin`;
  - the `sdk|internal|rest|app|frontend-react/<actor>|e2e/<actor>` poms have no `<goal>generate</goal>`;
  - `frontend-react/model/pom.xml` has `copy-ui-model`;
  - one `ui-react-<actorPath>` / `ui-typescript-rest-<actorPath>` entry per Northwind actor;
  - the override `gitkeep` files and per-actor `generator-parameter.properties` exist.

  Confirm they fail.
- [ ] 1.2 Generate the C2 baseline: Northwind with the current develop template and `usePipeline=false` (a no-op today) into `target/test-classes/esm/baseline-workflow` (root + application executions). Keep it as a test resource or regenerate it from the pinned previous template release in the build.
- [ ] 1.3 Add a second generation pair with `usePipeline=false` into `target/test-classes/esm/root-workflow`, plus a check that normalises `[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+` to a constant and compares it with `diff -r` against the 1.2 baseline (empty diff). It passes today; it guards every `{{ else }}` branch.
- [ ] 1.4 Add a generation-only check with `generateModelModule=false`: no `pipeline.yaml`, and the module poms keep `generate`.

## 2. Helpers

- [ ] 2.1 `StoredVariableHelper`: `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()`. Default `true`; always `false` when `shouldGenerateModelModule()` is `false`.
- [ ] 2.2 Helper `dialects(String)`: split on `,`, trim, drop empties, keep order, default `["hsqldb"]`. Add unit tests (new `src/test` in `-common`, JUnit 5) covering the `template-helpers` delta scenarios.

## 3. Version wiring

- [ ] 3.1 `pom.xml.judo-properties-definition.fragment.hbs`: `{{# if shouldUsePipeline }}<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>{{/ if }}`. Do not touch the existing `judo-tatami-version` line (its stray space stays; separate ticket).
- [ ] 3.2 Template root `pom.xml`: `judo-tatami-pipeline-version` pinned from `versions` develop (`1.1.0.20261128_044353_603b8be0_develop`). Confirm that the `[Release] Updating versions` flow and `update-judo-versions` (template-test) maintain the key, as for the other `judo-*` keys.
- [ ] 3.3 `judo-esm-fullstack-project-template-test/pom.xml`: pass `<judoTatamiPipelineVersion>${judo-tatami-pipeline-version}</judoTatamiPipelineVersion>` in the plugin-level (root) configuration and in the `execute-esm-test-model-application` execution.
- [ ] 3.4 Prove the generated-project chain. In the generated Northwind project, `judo-version.properties` (written by `update-judo-versions` from `versions`) carries `judo-tatami-pipeline-version`, and regeneration renders it as `judoTatamiPipelineVersion` (camel-cased, like `judo-tatami-version` -> `judoTatamiVersion`). If the key does not reach the template, add the mapping where the other keys are mapped and record where in the task note.

## 4. pipeline.yaml template

- [ ] 4.1 `model/pipeline.yaml.hbs`:
  - header comment;
  - `engine: ZETA`, `parallel: true`;
  - the 11 stages, with `asm2rdbms.dialects` via `{{# each (dialects sqlDialects) }}- name: {{ this }}{{/ each }}`;
  - `validation` (`enabled: ${pipeline.validateModels}`, `framework: zeta`);
  - `properties` with the eight `rdbms*` keys.
- [ ] 4.2 PSM generators `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`, each guarded by its `shouldGenerate*Module`. Every entry carries:
  - `name`; `enabled: ${pipeline.generate.psm}`; `engine: psm`;
  - `type`, `uris` and `templateParameters` from today's `generate` execution in `sdk|internal|rest|app/pom.xml.hbs`;
  - `contextAccessor` and `scanPackages` where that execution has them (psm-rest);
  - `classpath`: the execution's plugin `<dependencies>` plus the implicit-realm helper URIs (`sdk-core-operation` for internal/app, `sdk-core-osgi` for app);
  - `targetDirectory` = old destination; `validateChecksum: ${pipeline.validateChecksum}`.
- [ ] 4.3 UI generators per actor (`{{# each actorTypes as |actorType| }}`): `ui-react-<actorPath>`, `ui-typescript-rest-<actorPath>` (frontend flag), `ui-e2e-<actorPath>` (e2e flag). Every entry carries:
  - `enabled` (the matching `pipeline.generate.ui*` alias); `engine: ui`;
  - `type`, `uris` (including the `generator-overrides/ui-react` and `ui-typescript` URIs), `scanPackages` and `applications` from today's actor-pom executions;
  - `classpath` from those executions' plugin `<dependencies>`;
  - `targetDirectory` = old destination;
  - `parameterFiles` = `../frontend-react/<actorPath>/generator-parameter.properties` for the two frontend generators, none for e2e;
  - `templateParameters` for ui-react: `uiMetaVersion`, `nodeInstallDir`, `appModelName`, `appVersion: 1.0.0`, `nodeVersion`, `pnpmVersion`, `muiLicensePlan: community`, `appScope` only `{{# if appScope }}`, then the `generator-template-parameters` fragment;
  - `validateChecksum: ${pipeline.validateChecksum}`.
- [ ] 4.4 Empty fragment files `model/pipeline.yaml.generator-template-parameters.fragment.hbs` and `model/pipeline.yaml.extra-generators.fragment.hbs`, included as in the pom fragment convention.
- [ ] 4.5 Verify on judo-tatami-pipeline develop that generator `enabled: ${…}` is expanded and parsed as a boolean (as `validation.enabled` is). If not, report: D8 then needs an upstream change or a different switch.
- [ ] 4.6 Register `model/pipeline.yaml` in the application `fullstack-project.yaml` (`#shouldUsePipeline()`). Separate registration task.

## 5. Pom and script templates (`{{# if shouldUsePipeline }} … {{ else }}<today's text verbatim>{{/ if }}`)

- [ ] 5.1 `model/pom.xml.hbs`, pipeline branch:
  - `judo-pipeline-maven-plugin:execute` with `<config>${project.basedir}/pipeline.yaml</config>`;
  - properties: `pipeline.validateModels`, `pipeline.validateChecksum`, `pipeline.generate.{psm,uiReact,uiServices,uiE2e}` (default `true`), `node-version`, `pnpm-version`, `node-install-dir`, the three UI template versions;
  - profiles activated by `skipGenerateFrontendReact`, `skipGenerateServices` and `skipGenerateE2E` that set the matching alias to `false`;
  - `maven-enforcer` `requireProperty judo-tatami-pipeline-version` (message: run judo.sh update);
  - bundle resource filter `!*-ui.*`.
- [ ] 5.2 `frontend-react/model/pom.xml.hbs` and `e2e/model/pom.xml.hbs`, pipeline branch: `maven-resources-plugin:copy-resources` (`copy-ui-model`) of `${model-name}-ui.model` / `-ui.json` from `application/model/target/generated-resources/model`, plus a `provided` dependency on `${project.groupId}:<artifactId>-application-model`.
- [ ] 5.3 `sdk`, `internal`, `rest`, `app` `pom.xml.hbs`, pipeline branch: no `generate` execution. Keep the checksum, resetChecksum and synchronizeGitignore executions, and add a comment pointing to `application/model/pipeline.yaml`.
- [ ] 5.4 `frontend-react/actor/pom.xml.hbs` and `e2e/actor/pom.xml.hbs`, pipeline branch: no `generate` executions and no generator-only plugin dependencies. Keep the checksum-related executions and the properties other plugins read. Add the same comment.
- [ ] 5.5 Root `pom.xml.hbs`: m2e mapping for `judo-pipeline-maven-plugin:execute` in the pipeline branch; today's two workflow mappings in the `else` branch.
- [ ] 5.6 Root `judo.sh.hbs`, pipeline branch (master D8):
  - frontend-only build installs `application/model` with `-Dpipeline.generate.psm=false` first;
  - `-a` adds `model` to `-pl`;
  - `-M` prints that generation is skipped too;
  - escape any literal `{{` for Handlebars.

## 6. Pipeline-only placeholder files

- [ ] 6.1 Copy templates `frontend-react/generator-overrides/ui-react/gitkeep`, `frontend-react/generator-overrides/ui-typescript/gitkeep` (template convention: no leading dot), and an actor template `frontend-react/actor/generator-parameter.properties` (comment header, no keys).
- [ ] 6.2 Register them in `fullstack-project.yaml` with `#shouldUsePipeline() && #shouldGenerateFrontendModule()`; the parameter file is `actorTypeBased: true`. Separate registration task.

## 7. Verify

- [ ] 7.1 `mvn clean install` (Java 21): the 1.1 checks pass and the invoker builds generated Northwind on the pipeline layout (report present and green).
- [ ] 7.2 The 1.3 normalised diff against the baseline is empty, and the 1.4 no-model-module check passes.
- [ ] 7.3 In the generated Northwind project:
  - `-DvalidateModels=false` disables pipeline validation (plugin log);
  - a forced checksum mismatch passes with `-DvalidateChecksum=false`;
  - `-DskipGenerateFrontendReact` runs no `ui-react-*` generator.
- [ ] 7.4 Generated sources in `app/src/main/java`, `sdk|internal|rest/target/generated-sources`, `frontend-react/<actor>` and `e2e/<actor>` equal a `usePipeline=false` build file for file, apart from documented ordering and version fields.
- [ ] 7.5 `judo.sh` modes in the generated project:
  - frontend-only build runs no PSM generator;
  - `-a` regenerates a newly added custom-operation stub;
  - a fresh `git clone` of the generated project builds (override `gitkeep` and parameter files tracked).
- [ ] 7.6 Generate with `generateSingleActorApplication=true`: the UI generator targets are unchanged.

## 8. Docs and downstream

- [ ] 8.1 Update `doc/use_tatami_pipeline.md` to the shipped state: default `usePipeline`, generated `pipeline.yaml`, fragment hooks, skip aliases, fallback. Remove the obsolete to-be sections (closes the doc part of JNG-6453).
- [ ] 8.2 README migration note:
  - the 10 poms leave `.generator-ignore` together;
  - partial protection is a hazard;
  - delete a hand-written `pipeline.yaml` and regenerate; customise through fragments;
  - `-DdialectList` / `-DuseCache` have no effect in pipeline mode; there is no UI validation;
  - `usePipeline=false` opts out.
- [ ] 8.3 Update the directory `AGENTS.md` rows for the new and changed templates and helpers.
- [ ] 8.4 After release: open a RackInspect follow-up to drop its pipeline-pom `.generator-ignore` entries and its hand-written `application/model/pipeline.yaml`, regenerate, and move the model-pom CLI profile into a fragment.
