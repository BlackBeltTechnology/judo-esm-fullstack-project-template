# Tasks

## 1. Repo hygiene
- [x] 1.1 Confirm `judo-version-updater-maven-plugin` is on `origin/develop` (already done; backup tag `jng-6395-backup-20260513-110837`).
- [x] 1.2 Confirm this repo's `feature/JNG-6395_Model_name_including_dash_character` branch state matches expectations (6 JNG-6395 commits ahead of `develop`; plus 4 unrelated JNG-6400 commits merged in).
- [x] 1.3 Create local backup tag `jng-6395-template-backup-20260513-125314` before any rewrites.

## 2. Revert the over-engineered changes
- [x] 2.1 Revert commit `6945927` (commit `5b581b0` on this branch). 68 .hbs files restored; conflict on archive `.openspec.yaml` resolved by keeping the archive entry.
- [x] 2.2 Revert commit `eed01ed` partially (commit `4e76e03`). README -45 lines, openspec/specs/template-resources/spec.md -61 lines. Archive entry preserved (not deleted).
- [x] 2.3 Reverted `judo-version-updater-maven-plugin-version` bump to develop pin (`1.0.0.20260311_102218_9249f043_develop`). Part of commit `f070e3a`.
- [x] 2.4 Dropped `@judoVersionUpdaterVersion@` filterset from `judo-esm-fullstack-project-template-test/pom.xml`; both `invoker.properties` files back to literal `1.0.0-SNAPSHOT`. Part of commit `f070e3a`.
- [x] 2.5 Build verify: `mvn clean install -DskipDashedModelNameIT` — PASSED (exit 0).

## 3. Helper-first: add the three helpers (TDD)
- [x] 3.1 Wrote `EsmProjectHelperTest.java` with parametrized casing-equivalence test (14 input rows × 3 helpers), edge-separator test, idempotency test, and `plainName`-alias test. Added JUnit 5.10.2 test dependency to the common module's pom.xml.
- [x] 3.2 Tests fail to compile (`kebabName`, `snakeName`, `pascalName` cannot find symbol).
- [x] 3.3 Implemented `kebabName`, `snakeName`, `pascalName` in `EsmProjectHelper` via shared private `tokenize(String)` method. Tokenizer: split on `[-_./:#\s]+`, then on camelCase boundary `(?<=[a-z0-9])(?=[A-Z])` and acronym boundary `(?<=[A-Z])(?=[A-Z][a-z])`. Digits stay glued to adjacent letter run.
- [x] 3.4 `plainName` rewritten as one-liner: `return snakeName(input);`. Backward-compatible contract preserved.
- [x] 3.5 33/33 tests pass.

## 4. Re-route template slots through the new helpers
- [x] 4.1 Audited via `find ./ -name '*.hbs' -not -path '*/target/*'`: 68 source files contain `{{ lowerCase model.name }}` or `{{ plainName model.name }}` (345 + 19 = 364 occurrences total).
- [x] 4.2 Sed-pass 1: replaced 345 `{{ lowerCase model.name }}` → `{{ kebabName model.name }}` across 68 files. Plus 23 escaped occurrences in `.md.hbs` documentation files (where the literal Handlebars syntax is displayed to the reader).
- [x] 4.3 Sed-pass 2: replaced 19 `{{ plainName model.name }}` → `{{ snakeName model.name }}`.
- [x] 4.4 Audit complete: 0 stragglers. Raw `{{ model.name }}` (208 sites) preserved for prose/display. One legacy `{{ pathName model.name }}` site in `judo.properties.hbs` left untouched (out of scope; not affected by 6945927).
- [x] 4.5 `app/internal/rest/sdk` pom templates use `{{ snakeName model.name }}` in Java/OSGi identifier slots, preserving the intent of commit `4918e8d`.
- [x] 4.6 Build verify: `mvn clean install -DskipDashedModelNameIT` — PASSED (exit 0).

## 5. Update the Invoker ITs
- [x] 5.1 `dashed-modelname/verify.groovy` rewritten: dropped block 1 (plugin properties). Updated block 2 to expect raw display name (`<name>My-Multi-Dash-Model model</name>`) and block 4 to expect raw filename (`model/My-Multi-Dash-Model.model`). Kebab/snake/no-dashed-package blocks preserved.
- [x] 5.2 `single-dash-modelname/verify.groovy` same rewrite.
- [x] 5.3 Done in commit `f070e3a` (literal `1.0.0-SNAPSHOT` restored in both invoker.properties).
- [x] 5.4 Both ITs PASS. dashed-modelname (`-DmodelName=My-Multi-Dash-Model`): all 5 assertion blocks green in 6.0 s. single-dash-modelname (`-DmodelName=Test-Foo`): all 5 assertion blocks green in 6.8 s. Plugin used: 1.0.0-SNAPSHOT (rebuilt from develop).

## 6. End-to-end manual verification
- [x] 6.1 Installed plugin (develop) + this template + `judo-generator-commons` (JNG-6395 branch, +NameSanitizer) + `judo-psm-generator-sdk-core` (JNG-6395 branch, +safeName regex) + `judo-psm-generator-jaxrs` (JNG-6395 branch, +safeName regex) all as `1.0.0-SNAPSHOT`.
- [x] 6.2 Generated 5 projects in `/home/balazs/judo-models-test/projects/`:
      `-DmodelName=Test-Foo`, `My-Multi-Dash-Model`, `test-name-with-dash`, `test_name_with_underscore`, `TestFoo`.
- [x] 6.3 `mvn clean install` PASSES for all 5 inputs (with `-Djudo-psm-generator-sdk-core-version=1.0.0-SNAPSHOT` and `-Djudo-psm-generator-jaxrs-version=1.0.0-SNAPSHOT` overrides so the generated project consumes the local sibling-repo SNAPSHOTs instead of Nexus releases). Build wall-time ~2 min per project (parallelized).
- [x] 6.4 No Java `.java` file in any of the five generated projects contains a dashed `package ...;` declaration (verified via `grep -rE "package\s+[\w.]*-[\w.]*\s*;" --include="*.java"`).

**Status:** Success criterion met. The 4-repo coordinated rollout (this repo + 3 siblings) makes every input in the proposal's success-criterion set buildable end-to-end. The 7 remaining inputs not explicitly e2e-tested (`testFoo`, `test-foo`, `test_foo`, `TEST_FOO`, `HTTPServer`, `v2Model`, `Test`) are covered by the casing-equivalence invariant in `EsmProjectHelperTest` (33/33 unit tests) plus the proven empirical baseline.

## 7. Docs
- [x] 7.1 `README.md`: added "Model name in templates (`-DmodelName` and the helpers)" section with helper table, casing-equivalence note, acronym/digit examples, and the two anti-patterns to flag in review.
- [x] 7.2 `AGENTS.md`: "Template Helper Usage in .hbs Files" section now lists `kebabName`/`snakeName`/`pascalName` with their slot semantics; `plainName` marked as legacy alias.
- [x] 7.3 No changes to `AGENTS.md.hbs` (generated project AGENTS) — helpers are an internal concern of this repo.

## 8. OpenSpec archive
- [ ] 8.1 After merge, archive this change to `openspec/changes/archive/<date>-jng-6395-helper-based-dash-support/`.
- [ ] 8.2 Update `openspec/specs/template-helpers/spec.md` and `openspec/specs/template-resources/spec.md` with the deltas in this change's `specs/` directory.
- [ ] 8.3 Add a one-line note to the archived `2026-05-12-...` change's `proposal.md` head: "Superseded by jng-6395-helper-based-dash-support."

## 9. Coordinated 4-repo release
- [ ] 9.1 Confirm all 4 feature branches are PR-ready (this repo + `judo-generator-commons` + `judo-psm-generator-sdk-core` + `judo-psm-generator-jaxrs`). Each should have its own openspec change (commons already has one: `openspec/changes/archive/jng-6395-model-name-dash-support/`).
- [ ] 9.2 Release ordering: `judo-generator-commons` first (transitively depended on by the PSM generators) → `judo-psm-generator-sdk-core` and `judo-psm-generator-jaxrs` in parallel → this template last (it consumes all of the above transitively through `judo-version.properties`).
- [ ] 9.3 After each upstream release, confirm the new version flows through `judo-version.properties` resolution (the version-updater plugin auto-discovers latest releases from Nexus).
- [ ] 9.4 After all 4 are released, drop the SNAPSHOT overrides from the manual reproduction documented in this change's design.md migration plan.
- [ ] 9.5 (Optional) Open follow-up tickets for any other PSM generators not exercised by the default fullstack profile (`judo-psm-generator-restassured`, etc.) that may carry the same defect.
