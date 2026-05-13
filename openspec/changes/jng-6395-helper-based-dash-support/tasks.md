# Tasks

## 1. Repo hygiene
- [x] 1.1 Confirm `judo-version-updater-maven-plugin` is on `origin/develop` (already done; backup tag `jng-6395-backup-20260513-110837`).
- [x] 1.2 Confirm this repo's `feature/JNG-6395_Model_name_including_dash_character` branch state matches expectations (6 JNG-6395 commits ahead of `develop`; plus 4 unrelated JNG-6400 commits merged in).
- [x] 1.3 Create local backup tag `jng-6395-template-backup-20260513-125314` before any rewrites.

## 2. Revert the over-engineered changes
- [ ] 2.1 Revert commit `6945927` (mass replacement to `{{ modelNameKebab }}` / `{{ javaPackageName }}`) — restores `{{ lowerCase model.name }}` / `{{ plainName model.name }}` everywhere.
- [ ] 2.2 Revert commit `eed01ed` (README "Model name parameters" section + archived openspec change). Archive entry stays.
- [ ] 2.3 In `pom.xml`, revert the `judo-version-updater-maven-plugin-version` bump (drop back to the value on `develop`).
- [ ] 2.4 In `judo-esm-fullstack-project-template-test/pom.xml`, drop the `@judoVersionUpdaterVersion@` filterset; ITs use the unfiltered `1.0.0-SNAPSHOT` or whatever the develop pinned version is.
- [ ] 2.5 Build verify: `mvn clean install -DskipDashedModelNameIT`. Existing tests must pass.

## 3. Helper-first: add the three helpers (TDD)
- [ ] 3.1 In `judo-esm-fullstack-project-template-common/src/test/java/.../EsmProjectHelperTest.java`, write failing tests for:
  - `kebabName`: parity over inputs `"TestFoo"`, `"testFoo"`, `"test-foo"`, `"test_foo"`, `"Test-Foo"`, `"TEST_FOO"`, `"HTTPServer"`, `"v2Model"`, `"My-Multi-Dash-Model"` → expected kebab tuples.
  - `snakeName`: same inputs → snake tuples.
  - `pascalName`: same inputs → pascal tuples.
  - Edge cases: leading/trailing/consecutive separators (`"--A--B--"` → `"a-b"` / `"a_b"` / `"AB"`).
  - Idempotency: applying twice yields the same result.
- [ ] 3.2 Confirm tests fail (`mvn -pl judo-esm-fullstack-project-template-common test`).
- [ ] 3.3 Implement `kebabName`, `snakeName`, `pascalName` in `EsmProjectHelper` via a shared private tokenizer.
- [ ] 3.4 Re-mark `plainName` as a thin wrapper around `snakeName` (preserving its public contract for any external callers).
- [ ] 3.5 Confirm tests pass.

## 4. Re-route template slots through the new helpers
- [ ] 4.1 Generate a deterministic site list: `git show 6945927 -- '*.hbs' --name-only` from the archive branch → record canonical file list.
- [ ] 4.2 Sed-pass 1: in all `.hbs` files, replace `{{ lowerCase model.name }}` → `{{ kebabName model.name }}` in identifier-shaped slots. Diff-review every hit.
- [ ] 4.3 Sed-pass 2: in all `.hbs` files, replace `{{ plainName model.name }}` → `{{ snakeName model.name }}`. Diff-review every hit.
- [ ] 4.4 Manual audit: scan for remaining `{{ lowerCase model.name }}` / `{{ plainName model.name }}` and classify each remaining hit (kebab / snake / pascal / raw).
  - Slots that should stay raw (`{{ model.name }}`): human-facing prose, the `<psm>!model/${model-name}-psm.model</psm>` filename (governed by `${model-name}`, not `{{ model.name }}`).
- [ ] 4.5 Preserve `4918e8d`'s explicit fix in `app/internal/rest/sdk` pom templates (now expressed as `{{ snakeName model.name }}`).
- [ ] 4.6 Build verify: `mvn clean install -DskipDashedModelNameIT`.

## 5. Update the Invoker ITs
- [ ] 5.1 In `src/it-templates/dashed-modelname/verify.groovy`, remove the assertion block that checks for `modelName{Pascal,Camel,Kebab,Snake}` in `judo-version.properties`. Keep all other assertions.
- [ ] 5.2 In `src/it-templates/single-dash-modelname/verify.groovy`, same edit.
- [ ] 5.3 Confirm IT plugin version reference in `invoker.properties` no longer needs the token filter (revert to literal `1.0.0-SNAPSHOT` or `develop` pin).
- [ ] 5.4 Run both ITs: `mvn clean install` (profile `dashedModelNameIT` is active by default). Both must pass.

## 6. End-to-end manual verification
- [ ] 6.1 Install the reverted plugin + this template both as `1.0.0-SNAPSHOT`: `mvn -pl !*test clean install -DskipTests` in both repos.
- [ ] 6.2 In `/home/balazs/judo-models-test/projects`, run:
      `mvn hu.blackbelt.judo:judo-version-updater-maven-plugin:1.0.0-SNAPSHOT:create-judo-project -DmodelName=Test-Foo -DprojectGroupId=hu.blackbelt.test`
- [ ] 6.3 In the generated project, run `mvn clean install`. All 15 reactor modules must build (the original failure surface was `*-application-sdk` compile).
- [ ] 6.4 Repeat with `-DmodelName=My-Multi-Dash-Model` and `-DmodelName=Test` (single token, no dash, regression check).

## 7. Docs
- [ ] 7.1 Update `README.md`: replace "Model name parameters" section with "Model name in templates", documenting `kebabName` / `snakeName` / `pascalName` and the slot mapping.
- [ ] 7.2 In `AGENTS.md` (this repo), add a line under "Template Helper Usage in .hbs Files" describing the three new helpers.
- [ ] 7.3 No changes to the generated project's `AGENTS.md.hbs` are needed (helpers are an internal concern of this repo).

## 8. OpenSpec archive
- [ ] 8.1 After merge, archive this change to `openspec/changes/archive/2026-05-13-jng-6395-helper-based-dash-support/`.
- [ ] 8.2 Update `openspec/specs/template-helpers/spec.md` and `openspec/specs/template-resources/spec.md` with the deltas in this change's `specs/` directory.
- [ ] 8.3 Add a one-line note to the archived `2026-05-12-...` change's `proposal.md` head: "Superseded by 2026-05-13-jng-6395-helper-based-dash-support."
