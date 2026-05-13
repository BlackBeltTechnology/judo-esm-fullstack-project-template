> **Superseded by `2026-05-13-jng-6395-helper-based-dash-support`.** The plugin-supplied template-parameter approach described below was reverted in favour of three pure helpers in `EsmProjectHelper` (`kebabName` / `snakeName` / `pascalName`).

## Why

The JUDO build chain previously assumed `-DmodelName` was a single-word PascalCase or kebab-case identifier. The instant a dash (or any non identifier-safe character) appeared, the toolchain failed downstream — most visibly in the SDK compile step, where a generated `package hu.blackbelt.test.test-foo...;` declaration is rejected by `javac` with `Syntax error on token "-", . expected`.

The root cause was distributed: every `.hbs` template embedded its own one-off transform of `model.name` (mostly `{{ lowerCase model.name }}` for Maven artifactIds and `{{ plainName model.name }}` for Java package fragments). Both behaved correctly for some forms and incorrectly for others, with no central authority. There was also no normalization of the user input, so `Test-Foo`, `test_foo`, `testFoo`, `TestFoo` would each take different paths through the templates and could yield different generated projects.

We need a single normalization pass with explicit, named template parameters for every identifier shape, and templates that consume the right one for each slot.

## What Changes

- **`judo-version-updater-maven-plugin`** parses `-DmodelName` once via a new `ModelNameDerivation.of(modelName)` helper into six named forms: `modelNamePascal` (Java classes / XMI name), `modelNameCamel` (Java fields), `modelNameKebab` (Maven artifactIds, Karaf feature ids, Docker image names), `modelNameSnake` and its alias `javaPackageName` (Java package fragments, OSGi `Bundle-SymbolicName`), and `modelDisplayName` (raw input, for human-facing strings).
- Tokenization is identifier-aware: acronyms (`HTTPServer` → `http|server`), digit/letter transitions (`v2Model` → `v2|model`), and mixed/consecutive/leading/trailing separators are handled.
- All six derived forms are written into the generated `judo-version.properties` **and** passed as `<templateParameters>` to `judo-esm-generator-maven-plugin:generate`, so both the `*-root` template (rendered during `:create`) and the `*-application` template (rendered during `:generate`) see consistent values.
- The `:create` invocation receives `modelName=<pascal>` so the `.model` XMI `name` attribute and the `.model` filename are always Java-identifier-safe.
- **Templates** in this repository stop using `{{ lowerCase model.name }}` / `{{ plainName model.name }}` for identifier slots. Every slot now consumes one of the named parameters — `{{ modelNameKebab }}` for Maven artifactIds / Karaf features / Docker images, `{{ javaPackageName }}` for Java packages / OSGi prefixes, `{{ modelNamePascal }}` (or the equivalent `{{ model.name }}`) for class names, `{{ modelDisplayName }}` for human-facing strings that should preserve the raw input.
- A unit test suite (`ModelNameDerivationTest`, 25 cases) pins the casing-equivalence invariant: any of the four legal input forms of the same concept yields the same `(pascal, camel, kebab, snake)` tuple.
- The `README.md` in this repository gains a "Model name parameters" section with a slot-to-variant cheatsheet so future template edits don't regress.

## Capabilities

### Modified Capabilities

- **`template-resources`**: The template registry already declares what files are emitted; this change adds a normative rule for *which* model-name template parameter each output slot must consume. Pinning this prevents the silent regressions that occur when an `{{ lowerCase model.name }}` (or similar) is reintroduced into an identifier slot.

## Impact

- **Plugin (`judo-version-updater-maven-plugin`)**:
  - New class `ModelNameDerivation` with `Derived` record (six fields).
  - `CreateEsmProjectMojo.execute()` switches from inline tokenization to `ModelNameDerivation.of(...)`, writes derived properties into `judo-version.properties`, and passes the full set as `<templateParameters>` to the `generate` step.
  - New unit test class `ModelNameDerivationTest`, JUnit 5, 25 cases. Added `junit-jupiter 5.10.2` as test-scope dependency.
- **Template (this repository)**:
  - 69 `.hbs` files updated (pom fragments under `*-root` and `*-application`, plus `agent-docs/**`, `.claude/**`, `judo.properties.hbs`, `docker-compose.yml.hbs`, `feature.xml.hbs`, …).
  - No new templates added; no changes to `fullstack-project.yaml`.
  - `README.md` gains the "Model name parameters" cheatsheet section.
- **Release ordering**: the template must be released first (or both at once with matching version pins). Without that, `judo-version-updater-maven-plugin` resolves the latest published template from Nexus and the new `{{ modelNameKebab }}` / `{{ javaPackageName }}` placeholders are absent from the rendered files. During development this is bypassed with `-Djudo-esm-fullstack-project-template-version=1.0.0-SNAPSHOT`.
- **Verification**: end-to-end `mvn clean install` succeeds for both single-dash (`Test-Foo`) and multi-dash (`My-Multi-Dash-Model`) model names. All 15 reactor modules of each generated project — including `*-application-sdk` (the original failure surface), `*-application-rest`, `*-application-karaf-offline`, and the Docker image module — build cleanly.

## Out of Scope

- JSL projects (`judo-jsl-fullstack-karaf-project-template` and `CreateJslProjectMojo`) are not touched in this change. The same pattern should be applied there in a follow-up if the JSL pipeline has equivalent dash-related failures.
- No new Handlebars helpers are added to `judo-generator-commons`. Adding a `camelCaseToKebabCase` helper was considered but rejected: explicit named template parameters are preferable to template-side derivation because they survive plugin-helper class-loader boundaries and are visible at `:create` time, where helpers from downstream modules are not.
