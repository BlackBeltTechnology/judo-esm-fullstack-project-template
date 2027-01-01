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

- **EsmProjectHelper** — Stateless string transformation methods (e.g., FQN to file path, FQN to package name). Extends `StaticMethodValueResolver`, annotated with `@TemplateHelper`.
- **StoredVariableHelper** — ThreadLocal-based context accessor providing `shouldGenerate*()` boolean flags that control which modules are included in the generated project. Annotated with both `@TemplateHelper` and `@ContextAccessor`.

Both classes are packaged as an OSGi bundle via `maven-bundle-plugin`.

## Requirements

### Requirement: String transformation helpers SHALL convert fully-qualified names to various output formats
String transformation helpers SHALL convert fully-qualified names to various output formats.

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
Package name extraction SHALL derive package from namespace tokens.

#### Scenario: Extract package name from multi-segment namespace
- **GIVEN** a namespace string with 3+ `::` segments like `"Model::some_package::ClassName"`
- **WHEN** `packageName()` is called
- **THEN** the first and last segments are removed, and remaining segments are capitalized and joined (e.g., `"SomePackage"`)

#### Scenario: Namespace with fewer than 3 segments
- **GIVEN** a namespace string with fewer than 3 `::` segments
- **WHEN** `packageName()` is called
- **THEN** the result is `null`

### Requirement: Module generation flags SHALL be controllable via ThreadLocal context

Each `shouldGenerate*()` flag SHALL return its documented default when no context variable is set, and SHALL return the context value when one is set. The agent CLI flag SHALL control only the root `judo-cli.jar` download.

#### Scenario: Default module generation when no context variable is set
- **GIVEN** no value is set for `generateFrontendModule` in `ThreadLocalContextHolder`
- **WHEN** `shouldGenerateFrontendModule()` is called
- **THEN** the default value is returned (`true` for most modules, `false` for E2E, Keycloak theme, launcher, single-actor-application, and agent CLI)

#### Scenario: Override module generation via context variable
- **GIVEN** `generateDockerModule` is set to `"false"` in `ThreadLocalContextHolder`
- **WHEN** `shouldGenerateDockerModule()` is called
- **THEN** the result is `false`

#### Scenario: Application without Karaf
- **GIVEN** `targetPlatform` is `"guice"`
- **WHEN** a project is generated
- **THEN** it has a `standalone` module and no Karaf modules, whatever `generateKarafModule` says
- **AND** `docker` and `judo.sh` use the standalone application

#### Scenario: Default target platform
- **GIVEN** `targetPlatform` is not set or is `"karaf"`
- **WHEN** a project is generated
- **THEN** the output is the same as without this parameter

#### Scenario: Invalid target platform
- **GIVEN** `targetPlatform` has another value, or is `"guice"` while `generateGuiceModules` is `"false"`
- **WHEN** a project is generated
- **THEN** the generation fails, and the message names the parameter

#### Scenario: Mutual exclusion between single-actor and webroot modules
- **GIVEN** `generateSingleActorApplication` is `"true"`
- **WHEN** `shouldGenerateWebrootModule()` is called
- **THEN** the result is `false` (single-actor mode disables webroot)

#### Scenario: Agent CLI flag gates only the CLI jar download
- **GIVEN** `generateAgentCli` is `"true"`
- **WHEN** a project is generated
- **THEN** the only effect is the root `pom.xml` profile that downloads `judo-cli.jar` into `target/`
- **AND** no agent-harness files are generated whatever the flag's value

### Requirement: All helper methods SHALL be public static
All helper methods SHALL be public static.

#### Scenario: Handlebars template invocation
- **WHEN** a Handlebars template calls `{{ plainName someValue }}`
- **THEN** the method is resolved via `StaticMethodValueResolver` because it is `public static`

### Requirement: The usePipeline flag SHALL default to true and require the model module
`StoredVariableHelper` SHALL expose `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()`. The method SHALL
return `false` whenever `shouldGenerateModelModule()` is `false`. Otherwise it SHALL return `true` when no
context variable is set, and the parsed boolean when one is set. Templates SHALL test it as
`{{# if shouldUsePipeline }}` and the registry as `#shouldUsePipeline()`.

#### Scenario: Default when unset
- **WHEN** neither `usePipeline` nor `generateModelModule` is set in `ThreadLocalContextHolder`
- **THEN** `shouldUsePipeline()` returns `true`

#### Scenario: Explicit opt-out
- **WHEN** `usePipeline` is set to `"false"`
- **THEN** `shouldUsePipeline()` returns `false`

#### Scenario: No model module means no pipeline
- **WHEN** `usePipeline` is unset and `generateModelModule` is `"false"`
- **THEN** `shouldUsePipeline()` returns `false`

### Requirement: The dialects helper SHALL turn the dialect parameter into a list
`dialects(String sqlDialects)` SHALL split the value on `,`, trim each entry, drop empty entries and keep
the order. When the result is empty (null, empty, or only separators and whitespace) it SHALL yield
`["hsqldb"]`, the current `dialectList` default.

#### Scenario: Comma list with spaces
- **WHEN** `dialects("postgresql, hsqldb")` is called
- **THEN** it returns `["postgresql", "hsqldb"]`

#### Scenario: Unset or blank
- **WHEN** `dialects(null)`, `dialects("")` or `dialects(" , ")` is called
- **THEN** it returns `["hsqldb"]`

### Requirement: The systemActorFrontends parameter SHALL be parsed into a list
`StoredVariableHelper` SHALL expose the constant `SYSTEM_ACTOR_FRONTENDS = "systemActorFrontends"`, the pure
`parseSystemActorFrontends(String)` and the no-argument `systemActorFrontends()` reading the generation parameter.
The list SHALL be split on `,`, trimmed, without empty entries and without duplicates, in first-seen order; unset
gives an empty list.

#### Scenario: Parse the list
- **WHEN** the value is unset, `""`, `" , "` or `" a::S , ,b::T,a::S "`
- **THEN** the list is `[]`, `[]`, `[]` and `[a::S, b::T]`

### Requirement: Frontend-actor selection helpers SHALL be pure
`isFrontendActor(ActorType)`, `frontendActorTypes(Collection)` and `hasFrontendActors(Model)` SHALL never throw,
whatever the `systemActorFrontends` value, because the generator engine renders every Handlebars template even
when its entry's condition is false. An actor is a frontend actor when its `kind` is not `SYSTEM` or its
`fQName` is listed. `frontendActorTypes` SHALL keep the input order. `hasFrontendActors` SHALL decide on all
`ActorType`s of the model's ResourceSet and return `false` only when the model has a `SYSTEM` actor and no frontend
actor (a model without any actor returns `true`). No result SHALL be cached.

#### Scenario: Decision table and order
- **WHEN** the actors `[H1, S, H2]` (HUMAN, SYSTEM unlisted, HUMAN) are filtered
- **THEN** `[H1, H2]` is returned; `S` listed in `systemActorFrontends` is kept

#### Scenario: Model level
- **WHEN** the model has only SYSTEM actors, none listed, and the template's `actorTypes` is `[S]`
- **THEN** `hasFrontendActors(model)` is `false`; with one actor listed, a HUMAN actor, or no actor at all it is `true`

### Requirement: systemActorFrontendsValid SHALL validate the list against the model
`systemActorFrontendsValid(Model)` SHALL return `true` when every entry is the `fQName` of a `SYSTEM` actor among
all actor types of the model's ResourceSet (not of the `actors`-filtered subset). Otherwise it SHALL log at ERROR and
throw `IllegalArgumentException` with a message naming each invalid entry and listing the model's SYSTEM actors'
`fQName`s. It SHALL be called only from SpEL `conditionExpression`s, after the module flag.

#### Scenario: Unknown or HUMAN entry
- **WHEN** the list is `m::NoSuch` (or the `fQName` of a HUMAN actor) and the model's SYSTEM actors are `m::S1`, `m::S2`
- **THEN** `IllegalArgumentException` naming `m::NoSuch`, `m::S1`, `m::S2`, logged once at ERROR; the pure helpers do not throw

#### Scenario: Entry filtered out of the run
- **WHEN** the list names SYSTEM actor `S` that exists in the ResourceSet but is not in the passed collection `[H]`
- **THEN** no exception; `frontendActorTypes([H])` is `[H]`

### Requirement: StoredVariableHelper SHALL expose the Guice generation flag

`StoredVariableHelper` SHALL expose `GENERATE_GUICE_MODULES = "generateGuiceModules"` and `shouldGenerateGuiceModules()`.
The method SHALL return `false` whenever `shouldGenerateInternalModule()` is `false`; otherwise it SHALL return `true`
when no value is set and the parsed boolean of the context value when one is set.

#### Scenario: Default

- **GIVEN** no value is set for `generateGuiceModules` and the internal module is generated
- **WHEN** `shouldGenerateGuiceModules()` is called
- **THEN** the result is `true`

#### Scenario: Explicitly off

- **GIVEN** `generateGuiceModules` is `"false"`
- **WHEN** `shouldGenerateGuiceModules()` is called
- **THEN** the result is `false`

#### Scenario: No internal module

- **GIVEN** `generateInternalModule` is `"false"` and `generateGuiceModules` is `"true"`
- **WHEN** `shouldGenerateGuiceModules()` is called
- **THEN** the result is `false`
