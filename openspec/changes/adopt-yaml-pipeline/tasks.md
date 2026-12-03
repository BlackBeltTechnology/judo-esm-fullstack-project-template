## 1. Make verification real, then write the failing checks

- [ ] 1.0 Fix the template-test invoker (master D7):
  - set `projectsDirectory` (today `${generatedProjectDirectory}`, undefined) and `cloneProjectsTo` (today `${integrationTestDirectory}`, undefined) to defined paths under `target/`;
  - set `pomIncludes` = `pom.xml`, so the generated Northwind **root** is invoked, not `*/pom.xml` children.

  - state the invoker `goals` and skip properties explicitly (e.g. skip docker images and the e2e/playwright run), so the build is reproducible in CI; record which skips are used.

  Run `mvn clean install` (Java 21) on the unchanged templates and confirm that `target/invoker-reports` holds one successful result for the generated root. If the workflow-mode Northwind build is red today, stop and report before continuing.
- [ ] 1.1 Generate the C2 baseline: Northwind with the **current develop template** (root + application) and commit it as a test resource (`src/test/resources/baseline-workflow/`), excluding `.generated-files*` and with version stamps normalised.
- [ ] 1.2 Add a generation pair (root and application executions) with `usePipeline=false` into `target/test-classes/esm/root-workflow`. Each execution's `parameterDirectory` points at `src/test/resources/workflow-params/`, which holds a `generator-parameter.properties` with `usePipeline=false`; the default executions do not use it. Add a check that excludes `.generated-files*`, normalises `[0-9]{8}_[0-9]{6}_[0-9a-f]{8}_[A-Za-z0-9_]+` to a constant and compares with `diff -r` against the 1.1 baseline (empty diff). It passes today; it guards every `{{ else }}` branch.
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

## 2. Helpers

- [ ] 2.1 `StoredVariableHelper`: `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()`. Default `true`; always `false` when `shouldGenerateModelModule()` is `false`. The 1.5 tests pass.
- [ ] 2.2 Helper `dialects(String)`: split on `,`, trim, drop empties, keep order, empty result -> `["hsqldb"]`. The 1.5 tests pass.

## 3. Version wiring

- [ ] 3.1 `pom.xml.judo-properties-definition.fragment.hbs`: add the `<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>` line between standalone `{{# if shouldUsePipeline }}` / `{{/ if }}` tag lines (master D2, no whitespace leak). Do not touch the existing `judo-tatami-version` line.
- [ ] 3.2 Template root `pom.xml`: `judo-tatami-pipeline-version` pinned from `versions` origin/develop (`1.1.0.20261203_133640_890915fa_develop` at planning time; re-read at implementation). Check that `update-judo-versions` in the template-test refreshes it like the other `judo-*` keys, and record how the `[Release] Updating versions` commits treat it.
- [ ] 3.3 `judo-esm-fullstack-project-template-test/pom.xml`: pass `<judoTatamiPipelineVersion>${judo-tatami-pipeline-version}</judoTatamiPipelineVersion>` in the plugin-level (root) configuration and in the `execute-esm-test-model-application` execution.
- [ ] 3.4 Re-prove the generated-project chain on Northwind: `judo-version.properties` carries `judo-tatami-pipeline-version`, and regeneration renders `judoTatamiPipelineVersion` (camel-cased like `judo-tatami-version` -> `judoTatamiVersion`). Planning evidence: RackInspect's `judo.sh update` wrote the key (develop `c7e8f227`).

## 4. pipeline.yaml template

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

## 5. Pom and script templates (standalone branch-tag lines; `else` = today's text verbatim)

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

## 6. Pipeline-only placeholder files

- [ ] 6.1 Copy templates `frontend-react/generator-overrides/ui-react/gitkeep`, `frontend-react/generator-overrides/ui-typescript/gitkeep` (template convention: no leading dot), and an actor template `frontend-react/actor/generator-parameter.properties` (comment header, no keys).
- [ ] 6.2 Register them in `fullstack-project.yaml` with `#shouldUsePipeline() && #shouldGenerateFrontendModule()`; the parameter file is `actorTypeBased: true`. Also register the new model-pom and pipeline fragment files the way existing fragments are registered. Separate registration task.

## 7. Verify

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

## 8. Docs and downstream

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
- [ ] 8.4 After release: open a RackInspect follow-up to:
  - drop its pipeline-pom `.generator-ignore` entries and its hand-written `application/model/pipeline.yaml`;
  - protect its `generator-parameter.properties`;
  - move the model-pom CLI profile into `model/pom.xml.extra-profiles.fragment.hbs`;
  - move its guice generation (psm-internal) into an overridden `model/pipeline.yaml.generator-psm-internal.fragment.hbs`;
  - merge the `judo.sh` pipeline branch;
  - regenerate.
