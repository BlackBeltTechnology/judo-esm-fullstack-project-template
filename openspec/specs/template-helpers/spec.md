# template-helpers Specification

## Purpose
The `judo-esm-fullstack-project-template-common` module provides Java helper classes that are invoked from Handlebars templates during code generation. These helpers perform string transformations, name conversions, and context variable management needed to produce correct output filenames, package structures, and conditional content.

## Input contract

All helpers in this module operate on a `model.name` value that has been **canonicalized to PascalCase upstream** by the `create-judo-project` / `create-jsl-judo-karaf-project` Mojos in `judo-version-updater-maven-plugin` (see JNG-6395). Template authors MAY assume:

- `{{ model.name }}` is non-empty and is a Java-identifier-shaped string (letters and digits only, first character upper-case).
- All legal input casings of the same concept (`New_test_model`, `new-test-model`, `newTestModel`, `NEW_TEST_MODEL`, `NewTestModel`) reach the templates as the identical canonical form.
- `{{ lowerCase model.name }}` therefore produces a deterministic jammed-lowercase form (e.g. `newtestmodel`) suitable for Maven `artifactId` and similar identifier-restricted slots.

No helper in this module needs to defend against separator characters or mixed casings in `model.name`.

## Architecture
Two helper classes in `hu.blackbelt.judo.esm.fullstack.project.archetype`:

- **EsmProjectHelper** — Stateless string transformation methods (e.g., FQN to file path, FQN to package name, documentation link generation). Extends `StaticMethodValueResolver`, annotated with `@TemplateHelper`.
- **StoredVariableHelper** — ThreadLocal-based context accessor providing `shouldGenerate*()` boolean flags that control which modules are included in the generated project. Annotated with both `@TemplateHelper` and `@ContextAccessor`.

Both classes are packaged as an OSGi bundle via `maven-bundle-plugin`.

## Requirements

### Requirement: String transformation helpers SHALL convert fully-qualified names to various output formats

#### Scenario: Convert FQN to path-safe name
- **GIVEN** a fully-qualified name like `"com.example.MyEntity"`
- **WHEN** `pathName()` is called
- **THEN** the result is `"com__example__my_entity"` (separators replaced with `__`, camelCase split with `_`, lowercased)

#### Scenario: Convert FQN to file system path
- **GIVEN** a fully-qualified name like `"com::example::MyEntity"`
- **WHEN** `filePathName()` is called
- **THEN** the result is `"com/example/my/entity"` (separators replaced with `/`, camelCase split, lowercased)

#### Scenario: Convert string to plain name
- **GIVEN** a string with special characters like `"My-Entity.v2"`
- **WHEN** `plainName()` is called
- **THEN** non-alphanumeric characters (except `.` and `_`) are replaced with `_` and the result is lowercased

### Requirement: Package name extraction SHALL derive package from namespace tokens

#### Scenario: Extract package name from multi-segment namespace
- **GIVEN** a namespace string with 3+ `::` segments like `"Model::some_package::ClassName"`
- **WHEN** `packageName()` is called
- **THEN** the first and last segments are removed, and remaining segments are capitalized and joined (e.g., `"SomePackage"`)

#### Scenario: Namespace with fewer than 3 segments
- **GIVEN** a namespace string with fewer than 3 `::` segments
- **WHEN** `packageName()` is called
- **THEN** the result is `null`

### Requirement: Documentation link helpers SHALL generate context-aware links

#### Scenario: Generate standard markdown link in agent-docs mode
- **GIVEN** `currentSkill` is `null`, empty, or `"agent-docs"`
- **WHEN** `docLink(targetPath, linkText, currentSkill)` is called
- **THEN** a standard markdown link is returned: `[linkText](targetPath)`

#### Scenario: Generate cross-skill reference in skills mode
- **GIVEN** `currentSkill` is `"backend"` and `targetPath` starts with `"../frontend/README.md"`
- **WHEN** `docLink()` is called
- **THEN** the result is a text reference: `"linkText (see \`judo-frontend-docs\` skill)"`

#### Scenario: Transform README.md to SKILL.md for local references in skills mode
- **GIVEN** `currentSkill` is `"backend"` and `targetPath` is `"./README.md"`
- **WHEN** `docLink()` is called
- **THEN** the link uses `"./SKILL.md"` instead of `"./README.md"`

### Requirement: Module generation flags SHALL be controllable via ThreadLocal context

#### Scenario: Default module generation when no context variable is set
- **GIVEN** no value is set for `generateFrontendModule` in `ThreadLocalContextHolder`
- **WHEN** `shouldGenerateFrontendModule()` is called
- **THEN** the default value is returned (`true` for most modules, `false` for E2E, Keycloak theme, launcher, single-actor-application, and agent CLI)

#### Scenario: Override module generation via context variable
- **GIVEN** `generateDockerModule` is set to `"false"` in `ThreadLocalContextHolder`
- **WHEN** `shouldGenerateDockerModule()` is called
- **THEN** the result is `false`

#### Scenario: Mutual exclusion between single-actor and webroot modules
- **GIVEN** `generateSingleActorApplication` is `"true"`
- **WHEN** `shouldGenerateWebrootModule()` is called
- **THEN** the result is `false` (single-actor mode disables webroot)

### Requirement: All helper methods SHALL be public static

#### Scenario: Handlebars template invocation
- **WHEN** a Handlebars template calls `{{ plainName someValue }}`
- **THEN** the method is resolved via `StaticMethodValueResolver` because it is `public static`
