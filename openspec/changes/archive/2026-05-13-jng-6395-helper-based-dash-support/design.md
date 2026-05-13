## Context

JNG-6395 ("Model name including dash character") originally failed because the JUDO build chain assumed `-DmodelName` was a single-word identifier. Once a dash appeared (`-DmodelName=Test-Foo`), the SDK module's generated code contained `package hu.blackbelt.test.test-foo...;` declarations that `javac` rejected with `Syntax error on token "-", . expected`.

A first attempt (commits `4918e8d` → `b7f517a`, archived under `openspec/changes/archive/2026-05-12-jng-6395-model-name-dash-support/`) split the work across two repositories:

- **`judo-version-updater-maven-plugin`** gained a `ModelNameDerivation` helper that parsed `-DmodelName` and emitted six derived template parameters (`modelNamePascal`, `modelNameCamel`, `modelNameKebab`, `modelNameSnake`, `javaPackageName`, `modelDisplayName`).
- **`judo-esm-fullstack-project-template`** rewrote 388 `.hbs` slots to consume those external parameters instead of the existing `{{ lowerCase model.name }}` / `{{ plainName model.name }}` invocations.

The plugin change has since been reverted (`origin/develop`, `HEAD = 9249f04`; the four JNG-6395 commits are preserved on tag `jng-6395-backup-20260513-110837` for reference). The template repo still carries six JNG-6395 commits on `feature/JNG-6395_Model_name_including_dash_character`: `4918e8d`, `6945927`, `eed01ed`, `553e574`, `1784584`, `b7f517a`.

The current task: redo JNG-6395 with **all** dash/casing normalization performed inside `EsmProjectHelper` (this repo's helper class), so the version-updater plugin stays a dumb launcher and templates have a single, in-repo source of truth.

Constraints:
- `EsmProjectHelper` is invoked via `StaticMethodValueResolver` (Handlebars). Methods must be `public static` and side-effect free.
- The reverted plugin passes only `{{ model.name }}` (raw user input) and `{{ artifactId }}` (= `modelName.toLowerCase()`) into the template context. Nothing else casing-related.
- The casing-equivalence invariant from the proposal (`TestFoo` ≡ `test-foo` ≡ `Test_Foo` for identifier slots) must hold.
- Two existing Maven Invoker ITs (`dashed-modelname`, `single-dash-modelname`) gate this in CI. They must keep passing after the rewrite.

## Goals / Non-Goals

**Goals:**

- Three new `public static` helpers on `EsmProjectHelper`: `kebabName`, `snakeName`, `pascalName`. Each accepts any legal `-DmodelName` casing and returns an identifier-safe string.
- A single shared private tokenizer that splits on `[-_./:#\s]` and camelCase / acronym / digit boundaries, then re-emits in the requested style.
- Idempotency: `f(f(x)) == f(x)` for each helper.
- Casing-equivalence: every input in `{Test, TestFoo, testFoo, test-foo, test_foo, Test-Foo, TEST_FOO, test-name-with-dash, test_name_with_underscore, My-Multi-Dash-Model, HTTPServer, v2Model}` produces a kebab/snake/pascal output that is byte-identical to every other input that names the same concept (i.e. `TestFoo` ≡ `test-foo` ≡ `Test_Foo` all map to `("test-foo", "test_foo", "TestFoo")`).
- Routing 368 `{{ lowerCase model.name }}` and 20 `{{ plainName model.name }}` sites (the exact inventory commit `6945927` touched) to the new helpers.
- `plainName` preserved as a thin alias of `snakeName` for any external callers.
- Invoker ITs adjusted: drop the assertions that probe plugin-emitted properties (no longer emitted), keep the assertions that probe generated artifact identity.

**Non-Goals:**

- No changes to `judo-version-updater-maven-plugin`. It is already on `develop` and stays there.
- No changes to JSL templates (`judo-jsl-fullstack-karaf-project-template`).
- No new template parameters injected into the Handlebars context. Helpers only.
- No new dependencies in `judo-esm-fullstack-project-template-common`. Plain Java; existing JUnit for tests.
- No reformat of files unrelated to this change. The diff is strictly additive (helpers + tests) plus the mechanical `.hbs` re-routing.

## Decisions

### D1. Helpers live in `EsmProjectHelper`, not in `judo-generator-commons`

`judo-generator-commons` provides cross-template utilities. Adding three name-derivation helpers there would benefit other templates (JSL, etc.) but introduces a release-ordering coupling: the template's behavior would depend on the commons version pinned by every consumer.

**Chose:** local helpers in this repo's `EsmProjectHelper`.

**Rationale:** the failure surface is this template. Local helpers ship and version with the templates that use them. JSL can copy the pattern (it has its own helper class) in a follow-up; cross-template DRY is not worth the coupling.

### D2. Single tokenizer, three style emitters

Options considered:
- (a) Three independent implementations (one per style). DRY violation; high risk of behavioral drift.
- (b) Shared tokenizer + style-specific join. Less code, single source of truth for boundary rules.

**Chose:** (b).

**Tokenizer rules** (in this order):
1. Split on any character in `[-_./:#\s]+` (regex `[\\-_./:#\\s]+`). Empty tokens discarded.
2. For each resulting fragment, further split on camelCase / acronym / digit boundaries via the regex pair `(?<=[a-z0-9])(?=[A-Z])` and `(?<=[A-Z])(?=[A-Z][a-z])`. This treats `HTTPServer` as `HTTP|Server` (acronym preserved as one token until next capital-followed-by-lower) and `v2Model` as `v2|Model`.
3. Lowercase each resulting token internally.
4. Discard any empty token (handles consecutive / leading / trailing separators).

**Emitters:**
- `kebabName`: `String.join("-", tokens)`
- `snakeName`: `String.join("_", tokens)`
- `pascalName`: `tokens.stream().map(StringUtils::capitalize).collect(joining())`

### D3. `plainName` becomes an alias, not a deprecation

Removing `plainName` would break any out-of-tree templates (downstream consumers, JSL helpers that import from here, etc.) that import it via `StaticMethodValueResolver`.

**Chose:** keep `plainName` as a one-liner that delegates to `snakeName`.

**Rationale:** zero breakage cost. The cost of "two names for the same thing" is paid by a single Javadoc note ("Prefer `snakeName` in new code.").

### D4. Use proper revert commits, not `git reset --hard`

The branch is `feature/JNG-6395_…` with six commits past `develop`. Two paths to undo `6945927` + `eed01ed`:

- (a) `git reset --hard <pre-6945927>` then re-cherry-pick `553e574` + `1784584` + the keep-parts of `b7f517a`. Cleaner history but loses authorship metadata on the kept commits, and rewriting a feature branch that may already be in PR review is rude to reviewers.
- (b) `git revert 6945927 eed01ed` plus a follow-up commit that adjusts `pom.xml` and `judo-esm-fullstack-project-template-test/pom.xml` back to develop's values. History grows but each step is auditable.

**Chose:** (b).

### D5. ITs keep their broad assertion set; only drop plugin-property checks

The two Invoker ITs currently assert (a) plugin-emitted properties in `judo-version.properties`, (b) artifactIds in root + application + sdk poms, (c) snake_case in Java/OSGi identifier slots, (d) Pascal `.model` filename, (e) recursive grep against `package …;` containing a dash.

The plugin no longer writes properties (a). All other assertions stay. **`verify.groovy`** loses block (a) but keeps b–e.

### D6. `.model` XMI filename stays as raw `model.name`

The archived change made the `:create` mojo pass `modelName=<pascal>` so the `.model` file was always Java-safe. The reverted mojo passes `modelName=<raw>`. So for `-DmodelName=Test-Foo` the file is `Test-Foo.model` on disk.

This is **fine**: the `.model` filename is referenced from `pom.xml` templates via `${model-name}` (a property set in `judo.properties`), not via `{{ model.name }}`. We do not need to PascalCase the filename.

## Risks / Trade-offs

| Risk | Mitigation |
|---|---|
| The tokenizer mis-handles an exotic input we didn't enumerate (e.g. Unicode, leading digit) | Tests cover the canonical set from the proposal's success criterion. Add a fuzz-style test that asserts idempotency for 100 random ASCII inputs. Unicode is explicitly out of scope (the existing `plainName` already restricts to ASCII identifier chars). |
| `pascalName` ships without a slot consumer in this round | Acceptable. It is small (5 LOC), tested, and exists so future class-name slots have an obvious home. Avoids re-opening this work later. |
| Mass `.hbs` re-routing introduces a typo in a slot we miss | Two safeguards: (1) the diff is generated by sed and reviewed in one pass; (2) both Invoker ITs grep recursively for `package …` declarations containing `-` and for `<artifactId>` values containing `_`. |
| A downstream template (outside this repo) calls `plainName` and breaks | `plainName` is preserved as an alias of `snakeName`; output is identical for the input set we currently support. The only behavioral diff is on inputs `plainName` already mis-handled (e.g. acronyms), which by definition were already broken. |
| Local plugin `1.0.0-SNAPSHOT` is not present in the user's `~/.m2`, so the manual verification command fails | Document in the success-criterion runbook: `cd /home/balazs/judo-ng/tools/judo-version-updater-maven-plugin && mvn -DskipTests clean install` first. |

## Migration Plan

1. **Backup**. Create local tag `jng-6395-template-backup-YYYYMMDD-HHMMSS` on this repo's HEAD before any rewrite.
2. **Revert** `6945927` and `eed01ed` via `git revert --no-edit`. Resolve conflicts only if the openspec proposal files we just added conflict — they should not (different paths).
3. **Roll back `pom.xml`** (`judo-version-updater-maven-plugin-version` → develop value) and **`judo-esm-fullstack-project-template-test/pom.xml`** (drop the `@judoVersionUpdaterVersion@` filterset). One follow-up commit on top of the reverts.
4. **TDD helpers**: write `EsmProjectHelperTest` cases first, observe failure, then implement `kebabName` / `snakeName` / `pascalName` + tokenizer.
5. **Re-route templates** in one mechanical sed-driven commit:
   - `{{ lowerCase model.name }}` → `{{ kebabName model.name }}` (368 sites)
   - `{{ plainName model.name }}` → `{{ snakeName model.name }}` (20 sites)
   - Diff-review every hit before commit.
6. **Adjust IT `verify.groovy`**: drop plugin-property assertions in both IT cases.
7. **CI verify**: `mvn clean install` with `dashedModelNameIT` profile active (default).
8. **Manual e2e** per success criterion: install plugin + template locally, run the four representative `-DmodelName` values, run `mvn clean install` in each generated project.
9. **Archive on merge**: move this change to `openspec/changes/archive/`. Sync `openspec/specs/template-helpers/spec.md` and `openspec/specs/template-resources/spec.md` with the deltas from `specs/`. Add a "Superseded by …" line to the head of the 2026-05-12 archived proposal.

**Rollback strategy** if step 7 or 8 fails: `git reset --hard <backup-tag>`. Plugin needs no rollback (already on develop).

### D7. Scope boundary — this repo handles template slots, sibling repos handle downstream generators

We proved during Section-6 execution that the dashed Java packages reported in
JNG-6395 originate in **two different code paths**:

- **In our templates** (e.g. `<apiPrefix>${groupId}.{{ model.name }}.api</apiPrefix>` in `sdk/pom.xml.hbs`). Slots we own; we fix these by routing through `kebabName` / `snakeName` / `pascalName`.
- **In downstream PSM generators** (e.g. `JavaApiHelper.orderEnumPackage(namespace)` in `judo-psm-generator-sdk-core`, which composes paths from `namespace.getName()` *after* the XMI is written, with no template parameter we can override). Slots we don't own; they are fixed by `safeName` regex normalization in those generators' helpers, or by routing through `NameSanitizer` (judo-generator-commons).

**Chose:** explicit scope boundary. This repo's helpers cover only the template-side slots. The sibling repos' fixes cover the rest.

**Rationale:** there is no plumbing in this repo that intercepts what downstream generators do with `model.name` once it is in the XMI. Attempting to fake it (e.g. by passing the modelName as PascalCase via the version-updater plugin so the XMI ends up Java-safe) is a workaround at the wrong layer — it papers over a bug in the downstream generator and loses the user's raw input in display strings. The downstream generators' own helpers are the correct location.

**Alternative considered:** keep yesterday's plugin-side PascalCase normalization (~15 lines in `judo-version-updater-maven-plugin`). Rejected because: (a) the bug in `JavaApiHelper.orderEnumPackage` would still exist for users who construct a project via any path that doesn't go through that plugin (JSL projects, direct `judo-esm-generator:create` invocations, programmatic uses), and (b) it papers over instead of fixes.

**Result:** JNG-6395 ships as a coordinated 4-repo change. This repo's PR depends on (and should be merged after) the three sibling PRs.

## Open Questions

- **Q1.** Are there `.hbs` slots that *should* preserve `model.name` raw (display strings, prose) that the 388-site count incorrectly includes? Resolution: diff-review in step 5 will catch these. None expected based on the archived `6945927` diff (it only touched `lowerCase` and `plainName` invocations).
- **Q2.** Does `{{ artifactId }}` (= `modelName.toLowerCase()` from the mojo) need replacing too? It is set by the mojo, not by templates. For `-DmodelName=TestFoo` it becomes `testfoo` (no dash separator), which produces an artifactId that lacks word boundaries but is still legal. Out of scope for this change; if a follow-up wants stricter behavior, the mojo would need to compute `kebabName` itself — or templates would have to ignore the mojo's `artifactId` and recompute from `model.name`. Either route is a separate ticket.
- **Q3.** Should we add a `camelName` helper for symmetry? No slot needs it right now. Defer until a slot does.
