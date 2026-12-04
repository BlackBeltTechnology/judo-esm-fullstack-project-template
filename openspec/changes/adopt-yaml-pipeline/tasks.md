# Module tasks — judo-esm-fullstack-project-template (feature adopt-yaml-pipeline, branch feature/JNG-6460_AdoptYamlPipeline)

Source: template/judo-esm-fullstack-project-template/openspec/changes/adopt-yaml-pipeline/tasks.md (module change) + openspec/changes/adopt-yaml-pipeline/test-plan.md (fold, 2026-12-04).
Master change: openspec/changes/adopt-yaml-pipeline/ (proposal, design D1–D8, specs/model-build-pipeline).

## M1. Make verification real, then write the failing checks

- [ ] 1.0 Fix the template-test invoker (master D7):
  - set `projectsDirectory` (today `${generatedProjectDirectory}`, undefined) and `cloneProjectsTo` (today `${integrationTestDirectory}`, undefined) to defined paths under `target/`;
  - set `pomIncludes` = `pom.xml`, so the generated Northwind **root** is invoked, not `*/pom.xml` children.

  - state the invoker `goals` and skip properties explicitly (e.g. skip docker images and the e2e/playwright run), so the build is reproducible in CI; record which skips are used.

  - harness fixes found in the blocked run (master D7 corrections; already in WIP commit `9305b1a`): `projectPostfix=-application` on the application execution, `dependency:unpack` of the Northwind ESM into `root/model/northwind.model`, application `parameterFiles` = root `judo-version.properties`, invoker skips `skipDocker`, `skipSchemaDocker`, `karafOfflineZip=false`, `skipInstallE2E`;
  - feature versions (master D10): a `feature-versions` profile (activated by the existence of `src/test/resources/feature-versions.properties`) runs a `maven-antrun-plugin` `<propertyfile>` step in `initialize`, writing the file's keys over `target/test-classes/esm/root/judo-version.properties` after `update-judo-versions`.
- [ ] 1.0b Gate: start only when judo-tatami-pipeline (rank 10, runs first) is DONE. Create `src/test/resources/feature-versions.properties` with `judo-tatami-client-version` and `judo-tatami-pipeline-version` = the feature CI versions given in the agent prompt (from `./project.py -fv` on `feature/JNG-6460_AdoptYamlPipeline`). Then re-run 1.0's acceptance. The file stays until closeout 8.5.

  Run `mvn clean install` (Java 21) on the unchanged templates and confirm that `target/invoker-reports` holds one successful result for the generated root. If the workflow-mode Northwind build is red, stop and report before continuing. (Blocked 2026-12-04 on the esm2ui self-target / TS2552; resumes once judo-tatami-client (rank 8) and judo-tatami-pipeline (rank 10, runs first within the rank) are DONE.)
- [ ] 1.1 Generate the C2 baseline: Northwind with the **current develop template** (root + application) and commit it as a test resource (`src/test/resources/baseline-workflow/`), excluding `.generated-files*` and with version stamps normalised.
- [ ] 1.2 Add a generation pair (root and application executions) with `usePipeline=false` into `target/test-classes/esm/root-workflow`. Each execution sets explicit `parameterFiles` = the root `judo-version.properties` plus `src/test/resources/workflow-params/generator-parameter.properties` (holding `usePipeline=false`); no `parameterDirectory` (it would lose `judo-version.properties`). File properties override `templateParameters` (`EsmProjectGenerateMojo` precedence). The default executions do not use the workflow file. Add a check that excludes `.generated-files*`, normalises `[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+` to a constant and compares with `diff -r` against the 1.1 baseline (empty diff). It passes today; it guards every `{{ else }}` branch.
- [ ] 1.3 Add a JUnit test class to `judo-esm-fullstack-project-template-test` (new `src/test/java`, JUnit 5, `test` phase, after generation). It reads `target/test-classes/esm/root` and asserts:
  - `application/model/pipeline.yaml` exists and **parses** (SnakeYAML), with one `ui-react-<actorPath>` / `ui-typescript-rest-<actorPath>` entry per Northwind actor and `asm2rdbms.dialects` as maps whose `name`s equal the test's `sqlDialects`;
  - `application/model/pom.xml` has `judo-pipeline-maven-plugin` with `config`, `esm`, `modelVersion` and `destination` inside the `!skipModels` profile, and no `judo-tatami-workflow-maven-plugin`;
  - the `sdk|internal|rest|app|frontend-react/<actor>|e2e/<actor>` poms have no `<goal>generate</goal>`;
  - `frontend-react/model/pom.xml` has `copy-ui-model`;
  - the generated root pom's application `ignoredFiles` contains `model/pipeline.yaml` and `**/generator-parameter.properties`;
  - the override `gitkeep` files and the per-actor `generator-parameter.properties` exist.

  Confirm it fails.
- [ ] 1.4 Add a generation-only check with `generateModelModule=false`: no `pipeline.yaml`, and the module poms keep `generate` (an assertion in the 1.3 test class).
- [ ] 1.5 Add failing unit tests for the helpers in `-common` (new `src/test/java`, JUnit 5 test dependency):
  - `shouldUsePipeline()`: default, opt-out, no model module;
  - `dialects()`: comma list with spaces, null, `""`, `" , "`.

## M2. Helpers

- [ ] 2.1 `StoredVariableHelper`: `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()`. Default `true`; always `false` when `shouldGenerateModelModule()` is `false`. The 1.5 tests pass.
- [ ] 2.2 Helper `dialects(String)`: split on `,`, trim, drop empties, keep order, empty result -> `["hsqldb"]`. The 1.5 tests pass.

## M3. Version wiring

- [ ] 3.1 `pom.xml.judo-properties-definition.fragment.hbs`: add the `<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>` line between standalone `{{# if shouldUsePipeline }}` / `{{/ if }}` tag lines (master D2, no whitespace leak). Do not touch the existing `judo-tatami-version` line.
- [ ] 3.2 Template root `pom.xml`: `judo-tatami-pipeline-version` pinned from `versions` origin/develop (`1.1.0.20261203_133640_890915fa_develop` at planning time; re-read at implementation). Check that `update-judo-versions` in the template-test refreshes it like the other `judo-*` keys, and record how the `[Release] Updating versions` commits treat it.
- [ ] 3.3 `judo-esm-fullstack-project-template-test/pom.xml`: pass `<judoTatamiPipelineVersion>${judo-tatami-pipeline-version}</judoTatamiPipelineVersion>` in the plugin-level (root) configuration and in the `execute-esm-test-model-application` execution.
- [ ] 3.4 Re-prove the generated-project chain on Northwind: `judo-version.properties` carries `judo-tatami-pipeline-version`, and regeneration renders `judoTatamiPipelineVersion` (camel-cased like `judo-tatami-version` -> `judoTatamiVersion`). Planning evidence: RackInspect's `judo.sh update` wrote the key (develop `c7e8f227`).

## M4. pipeline.yaml template

- [ ] 4.1 `model/pipeline.yaml.hbs`:
  - header comment;
  - `engine: ZETA`, `parallel: true`;
  - the 11 stages, with `asm2rdbms.dialects` rendered as map entries `- name: {{ this }}` via `{{# each (dialects sqlDialects) }}` (`parseDialects` drops plain strings silently);
  - `validation` (`enabled: ${pipeline.validateModels}`, `framework: zeta`);
  - `properties` with the eight `rdbms*` keys.
- [ ] 4.2 PSM generators `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`, each guarded by its `shouldGenerate*Module` and each rendered from its own fragment `model/pipeline.yaml.generator-<name>.fragment.hbs`. Every entry carries:
  - `name`; `enabled: ${pipeline.generate.psm}`; `engine: psm`;
  - `type`, `uris` and `templateParameters` from today's `generate` execution in `sdk|internal|rest|app/pom.xml.hbs`;
  - `contextAccessor` and `scanPackages` where that execution has them (psm-rest);
  - `classpath`: the execution's plugin `<dependencies>` plus the implicit-realm helper URIs (`sdk-core-operation` for internal/app, `sdk-core-osgi` for app);
  - `targetDirectory` = old destination; `validateChecksum: ${pipeline.validateChecksum}`.
- [ ] 4.3 UI generators per actor (`{{# each actorTypes as |actorType| }}`): `ui-react-<actorPath>`, `ui-typescript-rest-<actorPath>` (frontend flag), `ui-e2e-<actorPath>` (e2e flag), each rendered from its own fragment `model/pipeline.yaml.generator-ui-<kind>.fragment.hbs` with the actor in context. Every entry carries:
  - `enabled` (the matching alias); `engine: ui`;
  - `type`, `uris`, `scanPackages` and `applications` from today's actor-pom executions;
  - override URIs from the `overrideDirectory` parameter when it is a plain relative path, else today's default (master D3);
  - `classpath`: the reference subset (ui-react, ui-typescript-rest: `judo-ui-typescript-rest-commons`; ui-e2e: `judo-ui-react`, `judo-ui-typescript-rest-commons`);
  - `targetDirectory` = old destination; the e2e target follows today's `generation-target` default;
  - `parameterFiles` = `../frontend-react/<actorPath>/generator-parameter.properties` for the two frontend generators, none for e2e;
  - `templateParameters` for ui-react from the **same parameters and defaults** as `frontend-react/actor/pom.xml.properties-definition.fragment.hbs` (`appVersion`, `muiLicensePlan`, `appScope` only when set), plus `uiMetaVersion`, `nodeInstallDir`, `appModelName`, `nodeVersion`, `pnpmVersion`;
  - `validateChecksum: ${pipeline.validateChecksum}`.
- [ ] 4.4 The seven generator fragment files (4.2/4.3) and an empty `model/pipeline.yaml.extra-generators.fragment.hbs`, included as in the pom fragment convention. Add a test that an override of one generator fragment changes only that entry.
- [ ] 4.5 Verify on judo-tatami-pipeline develop that generator `enabled: ${…}` is expanded and parsed as a boolean (as `validation.enabled` is). If not, stop and report: D8 then needs an upstream change.
- [ ] 4.6 Register `model/pipeline.yaml` in the application `fullstack-project.yaml` (`#shouldUsePipeline()`). Separate registration task.

## M5. Pom and script templates (standalone branch-tag lines; `else` = today's text verbatim)

- [ ] 5.1 `model/pom.xml.hbs`, pipeline branch:
  - inside the existing `create-models` (`!skipModels`) profile: `judo-pipeline-maven-plugin:execute` with `config`, `esm` (honouring the `esmModel` override as today), `modelVersion` (`${model-version}`) and `destination` (`target/generated-resources/model`);
  - properties: `pipeline.validateModels`, `pipeline.validateChecksum`, `pipeline.generate.{psm,uiReact,uiServices,uiE2e}` (default `true`), `node-version`, `pnpm-version`, `node-install-dir`, the three UI template versions;
  - profiles that set the aliases to `false` (master D8 table: `skipGeneratePsm`, `skipGenerateFrontendReact|skipFrontendReact|skipReact`, `skipGenerateServices|skipFrontendReact|skipReact`, `skipGenerateE2E|skipE2E`);
  - inside the same `!skipModels` profile: `maven-clean-plugin` filesets deleting `../sdk|internal|rest/target/generated-sources`;
  - bundle resource filter `!*-ui.*`;
  - fragment includes `model/pom.xml.extra-{properties,plugins,profiles}.fragment.hbs`, with the empty fragment files added.
- [ ] 5.2 `frontend-react/model/pom.xml.hbs` and `e2e/model/pom.xml.hbs`, pipeline branch: `maven-resources-plugin:copy-resources` (`copy-ui-model`) of `${model-name}-ui.model` / `-ui.json` from `application/model/target/generated-resources/model`, plus a `provided` dependency on `${project.groupId}:<artifactId>-application-model`.
- [ ] 5.3 `sdk`, `internal`, `rest`, `app` `pom.xml.hbs`, pipeline branch:
  - no `generate` execution; keep the checksum, resetChecksum and synchronizeGitignore executions; add a comment pointing to `application/model/pipeline.yaml`;
  - `sdk|internal|rest`: the `maven-clean-plugin` default execution excludes `generated-sources/**`.
- [ ] 5.4 `frontend-react/actor/pom.xml.hbs` and `e2e/actor/pom.xml.hbs`, pipeline branch: no `generate` executions and no generator-only plugin dependencies. Keep the checksum-related executions and the properties other plugins read. Add the same comment.
- [ ] 5.5 Root `pom.xml.hbs`:
  - m2e mapping for `judo-pipeline-maven-plugin:execute` in the pipeline branch, today's two workflow mappings in the `else` branch;
  - the application `ignoredFiles` gains `model/pipeline.yaml,**/generator-parameter.properties` in pipeline mode.
- [ ] 5.6 Root `judo.sh.hbs`, pipeline branch (master D8):
  - frontend-only build installs `application/model` with `-DskipGeneratePsm` first;
  - `-a` unchanged;
  - `-M` prints that generation is skipped too;
  - escape any literal `{{` for Handlebars.

## M6. Pipeline-only placeholder files

- [ ] 6.1 Copy templates `frontend-react/generator-overrides/ui-react/gitkeep`, `frontend-react/generator-overrides/ui-typescript/gitkeep` (template convention: no leading dot), and an actor template `frontend-react/actor/generator-parameter.properties` (comment header, no keys).
- [ ] 6.2 Register them in `fullstack-project.yaml` with `#shouldUsePipeline() && #shouldGenerateFrontendModule()`; the parameter file is `actorTypeBased: true`. Separate registration task. Fragment files (model-pom and pipeline fragments) are `{{> }}` partials and are NOT registered (master D7 corrections).

## M7. Verify

- [ ] 7.1 `mvn clean install` (Java 21):
  - the 1.3/1.4/1.5 tests pass;
  - the invoker builds generated Northwind on the pipeline layout (report present and green) with `clean install`, which also proves master D4b.
- [ ] 7.2 The 1.2 normalised diff against the baseline is empty.
- [ ] 7.3 In the generated Northwind project:
  - `-DvalidateModels=false` disables pipeline validation (plugin log);
  - a forced checksum mismatch passes with `-DvalidateChecksum=false`;
  - `-DskipGenerateFrontendReact` runs no `ui-react-*` generator;
  - `judo.sh build -F` runs no `ui-react-*` / `ui-typescript-rest-*` generator;
  - after a full build, `mvn clean install -DskipModels` and `judo.sh build -M` succeed on the kept sources;
  - a blank `judo-tatami-pipeline-version` fails at plugin resolution (README maps it to `judo.sh update`).
- [ ] 7.4 Generated sources in `app/src/main/java`, `sdk|internal|rest/target/generated-sources`, `frontend-react/<actor>` and `e2e/<actor>`, and the `.generated-files-*` written there, equal a `usePipeline=false` build file for file. Record every remaining difference per file (ordering, version fields) in the task note; that list feeds the README rollback note.
- [ ] 7.7 Schema safety of a mode switch: run the schema module's incremental comparison (judo-rdbms-schema) between the RDBMS models of both modes for Northwind. It must report no change. If it reports any, stop: this blocks the `usePipeline=true` default (master Migration Plan).
- [ ] 7.5 `judo.sh` modes in the generated project:
  - frontend-only build runs no PSM generator;
  - `-M` prints the generation note;
  - a fresh `git clone` of the generated project builds without regenerating (pipeline.yaml, `gitkeep` and parameter files tracked).
- [ ] 7.6 Generate with `generateSingleActorApplication=true`: the UI generator targets are unchanged.

## M8. Docs and downstream

- [ ] 8.1 Update `doc/use_tatami_pipeline.md` to the shipped state: default `usePipeline`, generated `pipeline.yaml`, fragment hooks, skip aliases, fallback. Remove the obsolete to-be sections (closes the doc part of JNG-6453).
- [ ] 8.2 README migration note (master Migration Plan):
  - the 8 + 2-per-actor poms leave `.generator-ignore` together; partial protection is a hazard;
  - merge `judo.sh` by hand when it is protected;
  - protect a hand-written `generator-parameter.properties` before regenerating;
  - customise through the model-pom and pipeline fragments;
  - `usePipeline=false` in `generator-parameter.properties` opts out; on rollback, customisations held in pipeline-only fragments must be re-applied to the workflow-mode poms;
  - module-pom properties used as template variables move to the generator fragment or `model/pom.xml.extra-properties.fragment.hbs`;
  - a blank `judo-tatami-pipeline-version` plugin-resolution error means: run `judo.sh update`;
  - `-M` after `prune` or a fresh clone needs one full build first;
  - `-DdialectList` / `-DuseCache` / `-Drdbms*` have no effect in pipeline mode; there is no UI validation;
  - a new custom operation needs a build that includes `application/model` (not `-a`).
- [ ] 8.3 Update the directory `AGENTS.md` rows for the new and changed templates and helpers.
- [ ] 8.5 Merge handoff, after the judo-tatami-client and judo-tatami-pipeline PRs are merged and their develop versions are in the judo-versions channel: delete `src/test/resources/feature-versions.properties` in a last commit and confirm that the template-test builds green on the channel (the absent arm of TP-34). Printed in feature-ship's merge sequence; never earlier.
- [ ] 8.4 After release: open a RackInspect follow-up to:
  - drop its pipeline-pom `.generator-ignore` entries and its hand-written `application/model/pipeline.yaml`;
  - protect its `generator-parameter.properties`;
  - move the model-pom CLI profile into `model/pom.xml.extra-profiles.fragment.hbs`;
  - move its guice generation (psm-internal) into an overridden `model/pipeline.yaml.generator-psm-internal.fragment.hbs`;
  - merge the `judo.sh` pipeline branch;
  - regenerate.

## F. Folded test tasks (test-plan.md, automated rows)

- [ ] Add unit test: DT flag — in judo-esm-fullstack-project-template-common/src/test/java; copy harness glue from
      template/judo-psm-generator-sdk-core/judo-psm-generator-sdk-core-api/src/test/java/hu/blackbelt/judo/psm/generator/sdk/core/api/StaticNavigationHelperTest.java; Triple: context {unset, `usePipeline=false`, `usePipeline=true`} × `generateModelModule` {unset, `false`} / `StoredVariableHelper.shouldUsePipeline()` / `true` only for (unset or true) with model module unset; `false` in the other four cells
      (test-plan #TP-1)
- [ ] Add unit test: BVA dialects — in judo-esm-fullstack-project-template-common/src/test/java; copy harness glue from
      template/judo-psm-generator-sdk-core/judo-psm-generator-sdk-core-api/src/test/java/hu/blackbelt/judo/psm/generator/sdk/core/api/StaticNavigationHelperTest.java; Triple: `dialects("postgresql, hsqldb")`, `dialects("hsqldb")`, `dialects(null)`, `dialects("")`, `dialects(" , ")`, `dialects("postgresql,,hsqldb ")` / call / `[postgresql, hsqldb]`, `[hsqldb]`, `[hsqldb]`, `[hsqldb]`, `[hsqldb]`, `[postgresql, hsqldb]`
      (test-plan #TP-2)
- [ ] Add unit test: EP default layout — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: Northwind generated with defaults / read `application/model/pom.xml` / `judo-pipeline-maven-plugin` execution with `config`, `esm`, `modelVersion` = `${model-version}`, `destination` = `${project.basedir}/target/generated-resources/model`, inside the `!skipModels` profile; no `judo-tatami-workflow-maven-plugin`
      (test-plan #TP-3)
- [ ] Add unit test: EP pipeline.yaml — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: same / parse `application/model/pipeline.yaml` with SnakeYAML / `engine: ZETA`; the 11 stage keys enabled; `validation.enabled` = `${pipeline.validateModels}`; `asm2rdbms.dialects` maps whose `name`s equal the test's `sqlDialects` in order; 8 `rdbms*` properties
      (test-plan #TP-4)
- [ ] Add unit test: EP per-actor generators — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: Northwind actor types A1..An / parse `pipeline.yaml` / for each actor exactly one `ui-react-<pathName>` and one `ui-typescript-rest-<pathName>` with `applications: [<actor>]`, `targetDirectory` `../frontend-react/<pathName>` resp. `…/src/services`, `parameterFiles` `../frontend-react/<pathName>/generator-parameter.properties`; one `ui-e2e-<pathName>` per actor when e2e is on; generator names unique
      (test-plan #TP-5)
- [ ] Add unit test: EP PSM generators — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: same / parse / `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app` present with `engine: psm`, `type`, `uris` and `templateParameters` equal to today's `generate` executions; psm-rest has `contextAccessor` and `scanPackages`; psm-internal and psm-app list the helper `classpath` URIs; `targetDirectory` = `../sdk|internal|rest/target/generated-sources`, `../app/src/main/java`; every generator has `validateChecksum: ${pipeline.validateChecksum}`
      (test-plan #TP-6)
- [ ] Add unit test: DT module flags — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: generation with `generateRestModule=false`, and separately `generateFrontendModule=false` / parse `pipeline.yaml` / no `psm-rest`; resp. no `ui-react-*` / `ui-typescript-rest-*`, no override `gitkeep`, no actor parameter file
      (test-plan #TP-7)
- [ ] Add unit test: EP module poms — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read `sdk`, `internal`, `rest`, `app`, every `frontend-react/<actor>` and `e2e/<actor>` pom / no `<goal>generate</goal>`; `checksum`, `resetChecksum`, `synchronizeGitignore` executions still present; a comment points to `application/model/pipeline.yaml`
      (test-plan #TP-8)
- [ ] Add unit test: EP UI model hand-off — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read `frontend-react/model/pom.xml` and `e2e/model/pom.xml` / no `judo-tatami-client-workflow-maven-plugin`; a `copy-ui-model` `copy-resources` of `${model-name}-ui.model` and `-ui.json` from `application/model/target/generated-resources/model`; a `provided` dependency on `<artifactId>-application-model`
      (test-plan #TP-9)
- [ ] Add unit test: EP model-module properties — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read the model pom properties / defines `pipeline.validateModels`, `pipeline.validateChecksum`, `pipeline.generate.{psm,uiReact,uiServices,uiE2e}` = `true`, `node-version`, `pnpm-version`, `node-install-dir` and the three UI template versions; every `${…}` key used in `pipeline.yaml` resolves to a property defined in `application/pom.xml` or the model pom
      (test-plan #TP-10)
- [ ] Add unit test: DT skip profiles — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read the model pom profiles / `skipGeneratePsm` → `psm=false`; `skipGenerateFrontendReact`, `skipFrontendReact`, `skipReact`, `skipFrontendModel` → `uiReact=false`; `skipGenerateServices`, `skipFrontendReact`, `skipReact`, `skipFrontendModel` → `uiServices=false`; `skipGenerateE2E`, `skipE2E` → `uiE2e=false`
      (test-plan #TP-11)
- [ ] Add unit test: EP clean — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read the `sdk|internal|rest` and model poms / `sdk|internal|rest` `maven-clean-plugin` default execution excludes `generated-sources/**`; the model pom's `!skipModels` profile deletes `../sdk|internal|rest/target/generated-sources`
      (test-plan #TP-12)
- [ ] Add unit test: EP tracked files — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation / read the generated root pom `synchronize-application-gitignore` / `ignoredFiles` contains `model/pipeline.yaml` and `**/generator-parameter.properties`; override `gitkeep` files and per-actor `generator-parameter.properties` exist
      (test-plan #TP-13)
- [ ] Add unit test: EP root pom / version — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: default generation with `judoTatamiPipelineVersion=V` / read root pom and `application/pom.xml` / root lifecycle-mapping has `judo-pipeline-maven-plugin` `execute` and no workflow plugin filters; `application/pom.xml` defines `judo-tatami-pipeline-version` = V; the model pom does not redefine it
      (test-plan #TP-14)
- [ ] Add unit test: REG workflow byte-identity — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: Northwind generated with `usePipeline=false` through `workflow-params/generator-parameter.properties` (root + application executions) / exclude `.generated-files*`, normalise `[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+`, `diff -r` against `baseline-workflow/` / empty diff; no `pipeline.yaml`, no override `gitkeep`, no actor parameter file
      (test-plan #TP-15)
- [ ] Add unit test: EP no model module — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: generation with `generateModelModule=false` (`usePipeline` unset) / read module poms / no `pipeline.yaml`; `sdk|internal|rest|app` and actor poms keep their `generate` executions
      (test-plan #TP-16)
- [ ] Add unit test: EP single actor — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: generation with `generateSingleActorApplication=true` / parse `pipeline.yaml` / UI generator `targetDirectory` values equal the multi-actor ones for that actor
      (test-plan #TP-17)
- [ ] Add unit test: EP fragment override — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: generation with a `generator-overrides/model/pipeline.yaml.generator-psm-internal.fragment.hbs` that adds one URI, and with an empty override dir / parse both `pipeline.yaml` / only the psm-internal entry differs, by exactly that URI; without overrides only template generators exist
      (test-plan #TP-18)
- [ ] Add unit test: EP model-pom fragment — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (YAML/config assertions; parse with SnakeYAML like ConfigTranslatorTest.java); Triple: generation with `generator-overrides/model/pom.xml.extra-profiles.fragment.hbs` holding one profile / read the model pom / the profile appears once; in `usePipeline=false` generation it does not appear
      (test-plan #TP-19)
- [ ] Add itest test: EP generated build — in judo-esm-fullstack-project-template-test generatorTest invoker build (verify.groovy / build-log checks); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (inline plugin executions + checks) and this module's judo-esm-fullstack-project-template-test/pom.xml generatorTest profile; Triple: the default-generated Northwind project / invoker `clean install` with the stated goals and skips / invoker report exists and is successful; the model module log shows `judo-pipeline-maven-plugin:…:execute`; sdk/internal/rest compile the generated sources (proves the D4b clean handling)
      (test-plan #TP-20)
- [ ] Add itest test: REG generated sources equal — in judo-esm-fullstack-project-template-test generatorTest invoker build (verify.groovy / build-log checks); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (inline plugin executions + checks) and this module's judo-esm-fullstack-project-template-test/pom.xml generatorTest profile; Triple: Northwind built in pipeline mode and in `usePipeline=false` mode / compare `app/src/main/java`, `sdk|internal|rest/target/generated-sources`, `frontend-react/<actor>`, `e2e/<actor>` and their `.generated-files-*` / equal file for file except the differences recorded in task 7.4 (ordering, version fields)
      (test-plan #TP-21)
- [ ] Add itest test: ERR blank version — in judo-esm-fullstack-project-template-test generatorTest invoker build (verify.groovy / build-log checks); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (inline plugin executions + checks) and this module's judo-esm-fullstack-project-template-test/pom.xml generatorTest profile; Triple: generated Northwind with `judo-tatami-pipeline-version` rendered blank / build the model module / the build fails before any pipeline work with Maven naming `judo-pipeline-maven-plugin`; no generated sources written
      (test-plan #TP-22)
- [ ] Add itest test: DT build switches — in judo-esm-fullstack-project-template-test generatorTest invoker build (verify.groovy / build-log checks); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (inline plugin executions + checks) and this module's judo-esm-fullstack-project-template-test/pom.xml generatorTest profile; Triple: generated Northwind after one full build / run with (a) `-DvalidateModels=false`, (b) `-DvalidateChecksum=false` and one generated file edited, (c) `-DskipGenerateFrontendReact`, (d) `-DskipModels` after `clean` / (a) plugin log shows validation disabled; (b) build succeeds despite the edit; (c) log shows no `ui-react-*` generator run, others run; (d) build succeeds on the kept sources
      (test-plan #TP-23)
- [ ] Add itest test: ERR generator enabled expansion — in judo-esm-fullstack-project-template-test generatorTest invoker build (verify.groovy / build-log checks); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (inline plugin executions + checks) and this module's judo-esm-fullstack-project-template-test/pom.xml generatorTest profile; Triple: pipeline-mode Northwind with `-DskipGeneratePsm` / build the model module / no `psm-*` generator runs and the UI generators do; if `enabled: ${…}` is not expanded, the run fails → stop-gate (task 4.5)
      (test-plan #TP-24)
- [ ] Add unit test: EP feature versions reach generation — in judo-esm-fullstack-project-template-test/src/test/java (JUnit, after generation); copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-api/src/test/java/hu/blackbelt/judo/pipeline/DialectConfigTest.java (properties/config assertions); Triple: template-test on the feature branch with `src/test/resources/feature-versions.properties` present / `update-judo-versions` then the profile's `<propertyfile>` merge / the merged keys reach `judo-version.properties` and the generated `application/pom.xml` (the test skips via Assume when the file is absent; the absent arm is closeout 8.5)
      (test-plan #TP-34)
