# template-helpers Specification

## Purpose
The `judo-esm-fullstack-project-template-common` module provides Java helper classes that are invoked from Handlebars templates during code generation. These helpers perform string transformations, name conversions, and context variable management needed to produce correct output filenames, package structures, and conditional content.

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

### Requirement: `EsmProjectHelper` SHALL provide identifier-shape helpers that accept any legal casing of `model.name`

The three helpers are the single source of truth for converting `model.name` (raw user input from `-DmodelName`, which may include dashes, underscores, mixed casing, or PascalCase) into the identifier shapes consumed by `.hbs` templates. They are pure, idempotent over their own output, and equivalent across legal input casings of the same concept.

#### Scenario: kebabName produces lowercase dash-joined tokens
- **GIVEN** `model.name` is one of `"TestFoo"`, `"testFoo"`, `"test-foo"`, `"test_foo"`, `"Test-Foo"`, `"TEST_FOO"`
- **WHEN** `kebabName(model.name)` is called
- **THEN** the result is `"test-foo"` for every input above

#### Scenario: snakeName produces lowercase underscore-joined tokens
- **GIVEN** the same input set as above
- **WHEN** `snakeName(model.name)` is called
- **THEN** the result is `"test_foo"` for every input above

#### Scenario: pascalName produces capitalized concatenation
- **GIVEN** the same input set as above
- **WHEN** `pascalName(model.name)` is called
- **THEN** the result is `"TestFoo"` for every input above

#### Scenario: Acronym tokenization
- **GIVEN** `model.name` is `"HTTPServer"`
- **WHEN** the helpers are called
- **THEN** results are `"http-server"`, `"http_server"`, `"HttpServer"` respectively (acronym treated as one token)

#### Scenario: Digit/letter boundary tokenization
- **GIVEN** `model.name` is `"v2Model"`
- **WHEN** the helpers are called
- **THEN** results are `"v2-model"`, `"v2_model"`, `"V2Model"` (digits keep adjacency with their preceding letter token)

#### Scenario: Edge cases — leading/trailing/consecutive separators
- **GIVEN** `model.name` is `"--A--B--"` or `"__a__b__"`
- **WHEN** the helpers are called
- **THEN** results are `"a-b"`, `"a_b"`, `"AB"` (empty tokens are discarded)

#### Scenario: Idempotency
- **GIVEN** any string `s` that is already the output of one of the helpers
- **WHEN** that helper is applied again to `s`
- **THEN** the result equals `s` (e.g. `kebabName(kebabName(x)) == kebabName(x)`)

### Requirement: Legacy `plainName` SHALL remain available as a snake-form alias

`plainName(String)` is retained for backward compatibility with any external callers and with template fragments not in this repository. New template code SHALL prefer `snakeName`.

#### Scenario: plainName parity with snakeName for the canonical input set
- **GIVEN** any input from the canonical set above
- **WHEN** both `plainName(input)` and `snakeName(input)` are evaluated
- **THEN** they return identical strings
