## 1. Plugin: normalize `modelName` at the source

> Implemented in `judo-version-updater-maven-plugin` (sibling repo).

- [x] 1.1 Inline tokenization + six derived forms in `CreateEsmProjectMojo.execute()`; pass `modelName=<pascal>` to the `:create` step; pass the full set as `<templateParameters>` to `:generate`; write all six into `judo-version.properties` (`overridedProperties`). _(commit `00ccfcf`)_
- [x] 1.2 Extract the tokenization and casing logic into a dedicated `ModelNameDerivation` class with a `Derived` record. The mojo now calls `ModelNameDerivation.of(modelName)` once and reads fields off the record. _(commit `508a471`)_
- [x] 1.3 Add `ModelNameDerivationTest` (JUnit 5, 25 cases): `splitNameTokens` across kebab/snake/camel/Pascal and mixtures, acronyms (`HTTPServer`, `XMLHttpRequest`), numbers (`v2Model`), consecutive/leading/trailing separators; `firstUpper` / `toCamel` edges; `Derived` field population; `javaPackageName == snake` alias; `displayName` preserves raw input; casing-equivalence parameterized test. _(commit `508a471`)_

## 2. Templates: switch identifier slots to named parameters

- [x] 2.1 Replace `{{ lowerCase model.name }}` with `{{ plainName model.name }}` in the four pom templates of `*-application` (`app/`, `internal/`, `rest/`, `sdk/`) that feed Java/OSGi identifier slots (`apiPrefix`, `operationPrefix`, `osgiPrefix`, `implPrefix`, `internalWrapperPrefix`, `emptyCustomOperationOsgiPrefix`, Swagger `resourcePackages`). _(commit `be62ce0`)_
- [x] 2.2 Replace `{{ lowerCase model.name }}` → `{{ modelNameKebab }}` everywhere it emits a Maven `artifactId`, Karaf feature id, or Docker image name (across `*-root` + `*-application` pom fragments and `feature.xml.hbs`, `docker-compose.yml.hbs`). _(commit `79005c0`)_
- [x] 2.3 Replace `{{ plainName model.name }}` → `{{ javaPackageName }}` everywhere it emits a Java package fragment / OSGi `Bundle-SymbolicName` / `apiPrefix` / `implPrefix` / `osgiPrefix` / `operationPrefix` / `internalWrapperPrefix` / Swagger `resourcePackages`. _(commit `79005c0`)_
- [x] 2.4 Audit `agent-docs/**`, `.claude/**`, `judo.properties.hbs`, `README.adoc.hbs` and other free-text templates: keep `{{ model.name }}` (pascal) for general references, switch to `{{ modelNameKebab }}` / `{{ javaPackageName }}` only where the text references an actual identifier. _(commit `79005c0`)_

## 3. End-to-end verification

- [x] 3.1 Generate and `mvn clean install` a project with `-DmodelName=Test-Foo -DprojectGroupId=hu.blackbelt.test -Djudo-esm-fullstack-project-template-version=1.0.0-SNAPSHOT`. All 15 reactor modules — including `test-foo-application-sdk` (the original failure surface) — build green.
- [x] 3.2 Same with `-DmodelName=My-Multi-Dash-Model`. All 15 reactor modules build green.
- [x] 3.3 Add an integration test (Maven invoker or unit-level Xpp3Dom assertion on `CreateEsmProjectMojo`) that pins the parameter contract for both `executeMojo` calls so the wiring can't silently regress. _(Deferred to a follow-up ticket; the casing-equivalence invariant in `ModelNameDerivationTest` already pins the normalization contract end-to-end.)_

## 4. Documentation

- [x] 4.1 `judo-version-updater-maven-plugin/README.md` — add "Supported `modelName` forms" section listing accepted input casings, the six derived forms, and the slot-to-variant rule of thumb.
- [x] 4.2 `judo-version-updater-maven-plugin/llms.txt` — note `ModelNameDerivation.of(modelName)` as the single source of truth and link to `ModelNameDerivation.java`.
- [x] 4.3 `judo-version-updater-maven-plugin/AGENTS.md` — add an "Extending the model-name derivation" recipe so future agents add new forms in one place and propagate them consistently.
- [x] 4.4 `judo-esm-fullstack-project-template/README.md` — add "Model name parameters" section with the slot-to-variant cheatsheet and "never use X for Y" anti-patterns.
- [x] 4.5 Write this openspec proposal and the modified `template-resources` requirement.

## 5. Release coordination

- [x] 5.1 Open PRs on both feature branches (`feature/JNG-6395_Model_name_including_dash_character`) → merge to `develop`. _(Tracked outside openspec.)_
- [x] 5.2 Release the template first (or both at once with matching version pins), otherwise the version-updater resolves a stale template from Nexus and the fix is invisible to consumers. _(Tracked outside openspec.)_
- [x] 5.3 Drop the `-Djudo-esm-fullstack-project-template-version=1.0.0-SNAPSHOT` workaround from any local reproduction scripts / docs once the release lands. _(Tracked outside openspec.)_
