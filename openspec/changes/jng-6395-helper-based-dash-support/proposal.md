## Success Criterion

For every `X` in the set `{ Test, TestFoo, testFoo, test-foo, test_foo, Test-Foo, TEST_FOO, test-name-with-dash, test_name_with_underscore, My-Multi-Dash-Model, HTTPServer, v2Model }`:

1. `mvn hu.blackbelt.judo:judo-version-updater-maven-plugin:1.0.0-SNAPSHOT:create-judo-project -DmodelName=X -DprojectGroupId=hu.blackbelt.test` (run in an empty directory under `/home/balazs/judo-models-test/projects/`) SHALL succeed.
2. `cd X && mvn clean install` in the generated project SHALL succeed for all 15 reactor modules — including `*-application-sdk` (the original JNG-6395 failure surface, where dashed `-DmodelName` produced `package hu.blackbelt.test.test-foo...;` declarations rejected by `javac`).
3. Two inputs from the set that differ only in casing or separator (e.g. `TestFoo` vs `test-foo` vs `Test_Foo`) SHALL produce byte-identical Maven `<artifactId>` values, OSGi `Bundle-SymbolicName` values, and Java `package` declarations in the generated project.

Everything else in this proposal is in service of this criterion.

## Dependency repos (coordinated 4-repo release)

During implementation we proved empirically (Section 6 of `tasks.md`) that the
success criterion cannot be met by template helpers alone. The dashed Java
package declarations that fail `javac` are produced by two **downstream** PSM
generators reading `model.name` from the XMI and using it verbatim as a package
fragment — outside this repo's control. The root cause therefore lives in three
sibling repos, each on its own `feature/JNG-6395_Model_name_including_dash_character`
branch:

| Repo | Branch state | Change shape | Role |
|---|---|---|---|
| `runtime/judo-generator-commons` | 2 commits ahead of develop | New `NameSanitizer` utility (222 LOC + 252 LOC tests) for cross-module name normalization | Canonical helper |
| `template/judo-psm-generator-sdk-core` | 1 commit ahead | 6-line regex in `JavaNamespaceHelper.safeName` (`[^A-Za-z0-9_$.]` → `_`) | SDK generator fix |
| `template/judo-psm-generator-jaxrs` | 1 commit ahead | Same `safeName` regex + 2 lines in `apiDefaultPackageName`/`apiDefaultPathName` to route through `safeName` | REST generator fix |

Those three fixes are **defensive, single-purpose, and at the right repo**.
They are not in the same "wrong yesterday's progress" category as the version-
updater plugin / template-mass-replace work that we explicitly reverted; in
fact they were authored on the same day by the same author as part of the
same ticket but were the *correct* part of the rollout.

This change (in this template repo) is the fourth and final piece. Together
the four commits make the success criterion true for every input in the set.

## Why

JNG-6395's original goal was to make `-DmodelName` accept dashes (and arbitrary casing) without breaking the generated project's Java compile step. The previous attempt (now archived under `openspec/changes/archive/2026-05-12-jng-6395-model-name-dash-support/`) solved it by pushing the casing concern into `judo-version-updater-maven-plugin`: a new `ModelNameDerivation` class precomputed `modelNamePascal`, `modelNameCamel`, `modelNameKebab`, `modelNameSnake`, `javaPackageName`, `modelDisplayName` and injected them as `<templateParameters>`. Every Handlebars template was then rewritten to consume those external variables.

That approach has three problems:

1. **Wrong responsibility boundary.** `judo-version-updater-maven-plugin` is a small launcher whose job is to resolve versions and invoke `judo-esm-generator-maven-plugin`. Pushing string normalization into it couples this template's correctness to a specific plugin build (the previous change had to bump `judo-version-updater-maven-plugin-version` to a feature build and add an IT-time `@judoVersionUpdaterVersion@` token filter so test resolution stayed in sync).
2. **Loss of single source of truth.** The previous helpers (`plainName`, `lowerCase`, …) in `EsmProjectHelper` continued to exist. Templates now had two parallel mechanisms — helpers vs plugin-supplied parameters — for the same concern. Any future template author has to guess which to use.
3. **Class-loader cost without benefit.** The plugin-side rationale ("survives plugin-helper class-loader boundaries and is visible at `:create` time") is moot: the `:create` template (`*-root`) is rendered against `{{ model.name }}` plus a handful of mojo-supplied parameters and has access to `EsmProjectHelper`. There is no slot in `*-root` that needs values unreachable from helpers.

The right place for this is the template helper layer: a few well-named, well-tested static helpers in `EsmProjectHelper.java` that take `model.name` (raw, possibly dashed, any casing) and return identifier-safe variants.

## What Changes

This change supersedes archive entry `2026-05-12-jng-6395-model-name-dash-support`. The version-updater plugin has already been reset to `develop` (no longer emits `modelName*` template parameters).

### In `judo-esm-fullstack-project-template-common` (template-helpers capability)

Add three new static helpers to `EsmProjectHelper`, each pure, idempotent for legal input forms, with parity tests:

- **`kebabName(String)`** — tokenize on `[-_./:#\s]` and camelCase boundaries (`HTTPServer` → `http|server`, `v2Model` → `v2|model`), join with `-`, lowercase. Used in: Maven `artifactId` parts, Karaf `<feature id>`, Docker image names, OSGi `judo.model.name` property values, Keycloak realm/client names, database names, frontend output directories, human-readable file names (`*-esm.model`).
- **`snakeName(String)`** — same tokenization, joined with `_`, lowercased. Java-package-fragment / OSGi `Bundle-SymbolicName` safe. Effectively `plainName` with stricter tokenization rules.
- **`pascalName(String)`** — same tokenization, each token capitalized, joined with no separator. Reserved for Java class names; not used by any current `.hbs` slot in this audit but added for symmetry and future class-name slots (e.g. SDK builder names).

The existing `plainName(String)` is kept and marked as a thin wrapper: it now delegates to `snakeName` for new code paths. Callers using `plainName` for legacy slots continue to work.

### In `judo-esm-fullstack-project-template-{root,application}` (template-resources capability)

- Re-route every `.hbs` slot that consumed the deleted plugin variables back through helpers:
  - `{{ modelNameKebab }}` → `{{ kebabName model.name }}` (368 sites)
  - `{{ javaPackageName }}` → `{{ snakeName model.name }}` (20 sites)
- Preserve `4918e8d`'s targeted fix in `app/internal/rest/sdk` pom templates: those Java/OSGi identifier slots stay on snake form (now via `snakeName`).
- Slots where the raw input must be preserved (human-facing strings, the `.model` filename produced by `:create`) keep `{{ model.name }}` unchanged.

### In `judo-esm-fullstack-project-template-test` (template-test capability)

- Keep both Maven Invoker IT cases (`dashed-modelname` with `-DmodelName=My-Multi-Dash-Model`, `single-dash-modelname` with `-DmodelName=Test-Foo`). They are the regression net.
- Roll back the `@judoVersionUpdaterVersion@` token filter and the `pom.xml` bump of `judo-version-updater-maven-plugin-version`: ITs use whichever plugin version `develop` pins, since no plugin-side change is needed.
- Update `verify.groovy` in both ITs:
  - Drop assertions that check for `modelName{Pascal,Camel,Kebab,Snake}=…` in `judo-version.properties` (the plugin no longer writes these).
  - Keep assertions that check generated artifact ids, OSGi `Bundle-SymbolicName`, Java `package` declarations, frontend output directories, and the `*.model` filename.

### In root (documentation)

- `README.md`: replace the "Model name parameters" section (which described the plugin-supplied variables) with a "Model name in templates" section that lists the three helpers, an input/output cheatsheet, and the slot-to-helper mapping.

## Capabilities

### Modified Capabilities

- **`template-helpers`**: gains a new requirement family covering the three name-derivation helpers — pure functions, idempotent, parity-tested across all legal input casings.
- **`template-resources`**: replaces the previous requirement that templates must consume `{{ modelNameKebab }}` / `{{ javaPackageName }}` with a requirement that they consume `{{ kebabName model.name }}` / `{{ snakeName model.name }}` / `{{ pascalName model.name }}` and never `{{ lowerCase model.name }}` or `{{ plainName model.name }}` in identifier slots.
- **`template-test`**: the existing Invoker ITs remain mandatory; their assertion set is tightened to remove now-irrelevant plugin-property checks.

## Impact

- **No changes to `judo-version-updater-maven-plugin`.** It stays on `develop`.
- **No changes to `fullstack-project.yaml`** (no new templates, no path/permission edits).
- **`EsmProjectHelper.java`** gains three public static methods + a tokenizer. Lombok-free, no new dependencies.
- **388 `.hbs` slot edits** (mechanical replace, identical surface to the archived 6945927 commit but flipped: `{{ modelNameKebab }}` → `{{ kebabName model.name }}`, `{{ javaPackageName }}` → `{{ snakeName model.name }}`). Spread across pom fragments under `*-root` and `*-application`, plus `agent-docs/**`, `.claude/**`, `judo.properties.hbs`, `docker-compose.yml.hbs`, `feature.xml.hbs`, frontend pom.xml.hbs, e2e pom.xml.hbs, keycloak-theme/*, schema/*, integration-test/*, etc.
- **Release ordering**: no cross-repo ordering constraint. This template can be released independently.
- **Verification** (gating CI): both Invoker ITs must pass against the locally-built template. Manual reproduction via `mvn hu.blackbelt.judo:judo-version-updater-maven-plugin:1.0.0-SNAPSHOT:create-judo-project -DmodelName=Test-Foo -DprojectGroupId=hu.blackbelt.test` in `/home/balazs/judo-models-test/projects` must produce a project where `mvn clean install` succeeds for all 15 reactor modules.

## Out of Scope

- JSL project templates (`judo-jsl-fullstack-karaf-project-template`) are not touched. If they have the same surface, follow up in a separate ticket.
- No new Handlebars helpers in `judo-generator-commons`. The three new methods live in this repo's `EsmProjectHelper` and are exposed via `@TemplateHelper` like the existing ones.
- The archived change `2026-05-12-jng-6395-model-name-dash-support` is left in place as historical record; it is superseded, not deleted.
