## 1. Generation checks first (failing)

- [ ] 1.1 Add a generation-check mechanism to `judo-esm-fullstack-project-template-test`. There are no unit tests today; use an invoker `verify.groovy` or a `maven-enforcer` `requireFilesExist`/`requireFilesDontExist` execution on `target/test-classes/esm/root`. It asserts: `application/model/pipeline.yaml` exists; `application/model/pom.xml` contains `judo-pipeline-maven-plugin` and not `judo-tatami-workflow-maven-plugin`; `sdk|internal|rest|app|frontend-react/<actor>|e2e/<actor>` poms contain no `<goal>generate</goal>`; `frontend-react/model/pom.xml` contains `copy-ui-model`. Run `mvn clean install` (Java 21) and confirm it fails.
- [ ] 1.2 Add a second, generation-only execution pair (root + application) with `usePipeline=false` to `target/test-classes/esm/root-workflow`. Add checks: no `pipeline.yaml`; `judo-tatami-workflow-maven-plugin` present. It passes today; it is the regression guard for the `{{ else }}` branches.
- [ ] 1.3 Snapshot the current `usePipeline=false` output (today's template) to compare against after the change. Record the method in the task note: a `diff -r` that ignores version values.

## 2. Helper flag

- [ ] 2.1 Add `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()` (default `true`) to `StoredVariableHelper`, following `shouldGenerateModelModule()`.
- [ ] 2.2 Add a commented `#usePipeline=true` line with a one-line explanation to the root `generator-parameter.properties.hbs`.

## 3. Version wiring

- [ ] 3.1 Add `<judo-tatami-pipeline-version>{{ judoTatamiPipelineVersion }}</judo-tatami-pipeline-version>` to `pom.xml.judo-properties-definition.fragment.hbs`. While there, fix the stray space in `<judo-tatami-version>{{ judoTatamiVersion }} </judo-tatami-version>`.
- [ ] 3.2 Add the `judo-tatami-pipeline-version` property to the template root `pom.xml`, pinned from `versions` develop (`1.1.0.20261128_044353_603b8be0_develop`). Check that the release version-update flow (`[Release] Updating versions`) picks the key up.
- [ ] 3.3 Pass `<judoTatamiPipelineVersion>${judo-tatami-pipeline-version}</judoTatamiPipelineVersion>` in both application generator executions of `judo-esm-fullstack-project-template-test/pom.xml`.
- [ ] 3.4 Verify that `judo.sh update` / `judo-version-updater-maven-plugin` writes `judo-tatami-pipeline-version` into a generated project's `judo-version.properties` and that regeneration passes it as `judoTatamiPipelineVersion`. If not, add the mapping.

## 4. pipeline.yaml template

- [ ] 4.1 Create `model/pipeline.yaml.hbs` (D3):
  - header comment;
  - `engine: ZETA`, `parallel: true`;
  - the 11 stages, with `asm2rdbms.dialects` from `sqlDialects`;
  - `validation` (`${pipeline.validateModels}`, `framework: zeta`);
  - the `properties` map of the eight `rdbms*` keys.
- [ ] 4.2 Add the PSM generators `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`. Copy `uris` and `templateParameters` from the current `generate` executions in `sdk|internal|rest|app/pom.xml.hbs`, and add the `classpath:` helper URIs for internal/app. Guard each with its `shouldGenerate*Module` flag. Set `validateChecksum: ${pipeline.validateChecksum}`.
- [ ] 4.3 Add the per-actor UI generators `ui-react-<actor>`, `ui-typescript-rest-<actor>` (frontend flag) and `ui-e2e-<actor>` (e2e flag), using `{{# each actorTypes }}`. Copy `uris`, `classpath`, `scanPackages`, `templateParameters` and `parameterFiles` from `frontend-react/actor/pom.xml.hbs` and `e2e/actor/pom.xml.hbs`. Each `targetDirectory` must equal the old destination.
- [ ] 4.4 Register `model/pipeline.yaml` in the application `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateModelModule() && #shouldUsePipeline()"`. This is a separate task, per project rules.

## 5. Pom templates (branch on shouldUsePipeline, else = current text)

- [ ] 5.1 `model/pom.xml.hbs`:
  - `judo-pipeline-maven-plugin:execute` with `<config>${project.basedir}/pipeline.yaml</config>`;
  - `pipeline.validateModels` / `pipeline.validateChecksum` alias properties;
  - `node-version` / `pnpm-version` / `node-install-dir` properties;
  - bundle resource filter `!*-ui.*`.
- [ ] 5.2 `frontend-react/model/pom.xml.hbs` and `e2e/model/pom.xml.hbs`: `maven-resources-plugin:copy-resources` (`copy-ui-model`) of `${model-name}-ui.model` / `-ui.json` from `application/model/target/generated-resources/model`, plus a `provided` dependency on `${project.groupId}:<artifactId>-application-model`.
- [ ] 5.3 `sdk`, `internal`, `rest`, `app` `pom.xml.hbs`: drop the `generate` execution in pipeline mode; keep the checksum, resetChecksum and synchronizeGitignore executions.
- [ ] 5.4 `frontend-react/actor/pom.xml.hbs` and `e2e/actor/pom.xml.hbs`: drop the `generate` executions and the generator-only plugin dependencies in pipeline mode; keep the checksum-related executions and the properties still read by other plugins.
- [ ] 5.5 Root `pom.xml.hbs`: m2e lifecycle mapping for `judo-pipeline-maven-plugin:execute` in pipeline mode; keep the two workflow-plugin mappings in the `else` branch.
- [ ] 5.6 Root `judo.sh.hbs`: in pipeline mode the frontend-only build runs `mvnd install -f ${APP_DIR}/model …` first. Escape any literal `{{` for Handlebars.

## 6. Override folders

- [ ] 6.1 Add copy templates `frontend-react/generator-overrides/ui-react/.gitkeep` and `frontend-react/generator-overrides/ui-typescript/.gitkeep`.
- [ ] 6.2 Register both in `fullstack-project.yaml`, conditional on `#shouldGenerateFrontendModule()`. This is a separate registration task.

## 7. Verify

- [ ] 7.1 `mvn clean install` (Java 21): the 1.1 checks pass, the Northwind invoker build succeeds on the pipeline layout, and the multi-actor output has one `ui-react-*` / `ui-typescript-rest-*` entry per actor.
- [ ] 7.2 The `usePipeline=false` output equals the 1.3 snapshot, apart from version values.
- [ ] 7.3 In the generated Northwind project, `-DvalidateModels=false` and `-DvalidateChecksum=false` reach the pipeline. Check the plugin log (validation skipped) and a forced checksum mismatch.
- [ ] 7.4 Generated sources in `app/src/main/java`, `sdk|internal|rest/target/generated-sources`, `frontend-react/<actor>` and `e2e/<actor>` match a workflow-mode build file for file, apart from documented ordering and version fields.

## 8. Docs and downstream

- [ ] 8.1 Update `doc/use_tatami_pipeline.md` to the shipped state (default `usePipeline`, generated `pipeline.yaml`, fallback). Remove the obsolete to-be sections.
- [ ] 8.2 Add a migration note to the template README / generated `AGENTS.md` guidance. Projects that protected the model or module poms in `.generator-ignore` remove those entries, delete their own `pipeline.yaml`, and regenerate; `usePipeline=false` opts out. Note that the pipeline has no UI validation.
- [ ] 8.3 Sync the delta specs and update the `template-application` and `template-resources` architecture notes and the directory `AGENTS.md` rows for the new and changed templates.
- [ ] 8.4 After release: open a RackInspect follow-up to drop its 10 `.generator-ignore` pom entries and its hand-written `application/model/pipeline.yaml`, and to regenerate.
