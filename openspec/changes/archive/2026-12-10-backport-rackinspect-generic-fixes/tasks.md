# Tasks

## 1. Guice flag helper

- [x] 1.1 Add tests for `shouldGenerateGuiceModules()` (default `true`, `"false"` → `false`, internal module off →
  `false`) in the common module and verify they fail (`mvn -pl judo-esm-fullstack-project-template-common test`)
- [x] 1.2 Add `GENERATE_GUICE_MODULES` and `shouldGenerateGuiceModules()` to `StoredVariableHelper`; verify 1.1 passes
- [x] 1.3 Update the common module's directory `AGENTS.md` row for `StoredVariableHelper` (See change:
  backport-rackinspect-generic-fixes)

## 2. Guice generation in psm-internal and internal/pom.xml

- [x] 2.1 Add the `noguice` application variant (`generateGuiceModules=false`) to the test `pom.xml`; add
  `PipelineLayoutTest` assertions: default `psm-internal` has the guice URI + `guicePrefix`, workflow
  `execute-psm-internal-generation` matches it, `internal/pom.xml` has both dependencies (`guice` `provided` `5.1.0`),
  `noguice` has none of them; verify they fail
- [x] 2.2 Rewrite the TP-18 override fixture (`src/test/resources/overrides/model/pipeline.yaml.generator-psm-internal.fragment.hbs`)
  as the new default fragment (guice URI + `guicePrefix`) plus `judo-psm-generator-sdk-core-spring`, and change the
  TP-18 assertion to expect exactly the spring URI added; verify TP-18 fails until 2.3 lands (default lacks `guicePrefix`)
- [x] 2.3 Update `model/pipeline.yaml.generator-psm-internal.fragment.hbs` (`{{# if shouldGenerateGuiceModules }}` URI +
  `guicePrefix`); no `fullstack-project.yaml` change (fragment is included, not registered)
- [x] 2.4 Update `internal/pom.xml.hbs`: workflow execution URI + `guicePrefix`, and the two dependencies, all under the flag;
  `internal/pom.xml` registration in `fullstack-project.yaml` stays unchanged
- [x] 2.5 Add `generateGuiceModules=true` to the root `generator-parameter.properties.hbs` (registration in the root
  `fullstack-project.yaml` unchanged), a README parameter-table row and the Guice note in `doc/use_tatami_pipeline.md`;
  verify 2.1/2.2 pass
- [x] 2.6 Update directory `AGENTS.md` rows (application, root, test resources)

## 3. Actor UI parameter file

- [x] 3.1 Add the `uikeys` application variant (`useTableRowHighlighting=true`, `tablePageLimit=25`) and assertions: actor
  files contain `useTableRowHighlighting=true` and no `tablePageLimit`; default variant has no `key=value` line; verify fail
- [x] 3.2 Rename `frontend-react/actor/generator-parameter.properties` to `.hbs` with the five conditional keys
  (`key={{{ key }}}`, triple braces against HTML escaping), the new comment, and the actor-`.generator-ignore` migration
  hint
- [x] 3.3 Registration task: in the application `fullstack-project.yaml` point the entry at the `.hbs` and drop `copy: true`,
  conditions unchanged; verify 3.1 passes
- [x] 3.4 Correct the README `tablePageLimit` row and the actor-file description in `doc/use_tatami_pipeline.md`; update the
  application `AGENTS.md` row

## 4. judo.sh and root .gitignore

- [x] 4.1 Add L1 assertions on the generated root (`esm/root`): `judo.sh` assigns `SCHEMA_DIR` from
  `${schema_dir:-$APP_DIR}`, the four checks use `-q --filter "name=^...\$"` (no `grep`), `.gitignore`
  has an uncommented `*_dump_*.tar.gz` line; verify they fail
- [x] 4.2 Add `JudoShDockerChecksTest` (L3: decoy-only, exact and stopped-container phases, unique prefix, `@AfterAll`
  cleanup, skipped without Docker or `busybox`); verify the decoy-only phase fails against today's `judo.sh` on this machine
- [x] 4.3 Change the `SCHEMA_DIR` assignment in `judo.sh.hbs` (line 999, both `$MODEL_DIR` on that line → `$APP_DIR`);
  registration in the root `fullstack-project.yaml` unchanged
- [x] 4.4 Change the four checks in `judo.sh.hbs` to `-q --filter "name=^...\$"` (no Handlebars escape; design D3;
  registration unchanged); verify 4.1 and 4.2 pass
- [x] 4.5 Add a `*_dump_*.tar.gz` line, preceded by a `# ./judo.sh dump / restore archives` comment line, to root
  `gitignore` (copied, registration unchanged); verify 4.1 passes
- [x] 4.6 Update the root `AGENTS.md` rows for `judo.sh.hbs` and `gitignore`, and the test-module `AGENTS.md` row for the
  new test

## 5. Baselines and full verification

- [x] 5.1 Patch (never regenerate) `baseline-pipeline` and `baseline-workflow` with exactly the intended deltas (judo.sh,
  `_.gitignore`, root and actor `generator-parameter.properties`, `model/pipeline.yaml`, `internal/pom.xml`); verify
  `PipelineByteIdentityTest` and `WorkflowByteIdentityTest` pass; update the baseline rows in
  `src/test/resources/AGENTS.md` with the patch note (See change: backport-rackinspect-generic-fixes)
- [x] 5.2 `mvn clean install` (Java 21) from the template root: generates and builds Northwind; verify the built
  `internal` module contains `<groupId>.northwind.guice.NorthwindDaoModules` and the Northwind `karaf-features`
  dependency tree reaches `com.google.inject:guice:5.1.0` through `judo-platform-karaf-features`
- [x] 5.3 `openspec validate backport-rackinspect-generic-fixes` passes

## Workflow follow-up

- Update JNG-6467 to note the widened Docker-check scope and the `tablePageLimit` finding (only after approval of the text).
- Propose a judo-ui-react-template ticket: `calculateTablePageLimit` ignores the `tablePageLimit` parameter its spec
  (`data-tables/spec.md`, Pagination) promises (only after approval of the text).
- Commit / PR only when explicitly asked.
