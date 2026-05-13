# template-resources — Delta for 2026-05-13-jng-6395-helper-based-dash-support

## MODIFIED Requirements

### Requirement: Identifier-shaped template slots SHALL invoke the appropriate `EsmProjectHelper` helper rather than ad-hoc transforms

The archived change `2026-05-12-jng-6395-model-name-dash-support` required `.hbs` slots to consume `{{ modelNameKebab }}` / `{{ javaPackageName }}` template parameters supplied by `judo-version-updater-maven-plugin`. That plugin no longer emits those parameters. This requirement supersedes the archived one.

#### Scenario: Maven artifactId / Karaf feature id / Docker image / DB name / Keycloak realm slots
- **GIVEN** any `.hbs` template that embeds `model.name` into a Maven `<artifactId>`, Karaf `<feature id>`, Docker image name, frontend output directory, database name, Keycloak realm, or any other lowercase kebab-shaped slot
- **WHEN** the template renders
- **THEN** the slot SHALL be `{{ kebabName model.name }}`
- **AND** SHALL NOT be `{{ lowerCase model.name }}`, `{{ modelNameKebab }}`, or `{{ model.name }}`

#### Scenario: Java package fragment / OSGi Bundle-SymbolicName / OSGi prefix slots
- **GIVEN** any `.hbs` template that embeds `model.name` into a Java `package` declaration, OSGi `Bundle-SymbolicName`, OSGi `apiPrefix` / `operationPrefix` / `osgiPrefix` / `implPrefix` / `emptyCustomOperationOsgiPrefix`, or any other identifier slot that must be a legal Java identifier
- **WHEN** the template renders
- **THEN** the slot SHALL be `{{ snakeName model.name }}`
- **AND** SHALL NOT be `{{ plainName model.name }}`, `{{ javaPackageName }}`, `{{ lowerCase model.name }}`, or `{{ model.name }}`

#### Scenario: Human-facing prose and the XMI filename
- **GIVEN** a `.hbs` template that prints `model.name` for display (e.g. markdown prose, comments) or refers to the `.model` XMI filename
- **WHEN** the template renders
- **THEN** the slot MAY be `{{ model.name }}` (preserving the raw user input)

#### Scenario: Anti-pattern — `{{ lowerCase model.name }}` in identifier slot
- **GIVEN** a reviewer inspects a `.hbs` template
- **WHEN** they find `{{ lowerCase model.name }}` used as a Java package fragment or OSGi symbolic-name component
- **THEN** that usage SHALL be flagged as a defect — `lowerCase` does not separate camelCase tokens and produces invalid identifiers for inputs like `"TestFoo"` → `"testfoo"` (loses word boundary) or `"Test-Foo"` → `"test-foo"` (illegal dash in Java identifier)

#### Scenario: Anti-pattern — `{{ plainName model.name }}` in artifactId slot
- **GIVEN** a reviewer inspects a `.hbs` template
- **WHEN** they find `{{ plainName model.name }}` used as a Maven `<artifactId>`
- **THEN** that usage SHALL be flagged as legal-but-stylistically-wrong: artifactIds conventionally use kebab-case, not snake_case. Replace with `{{ kebabName model.name }}`.

### Requirement: Casing equivalence invariant SHALL be preserved at the template layer

Two `-DmodelName` inputs that differ only in casing or separator choice (e.g. `"TestFoo"` vs `"test-foo"` vs `"Test_Foo"`) SHALL produce byte-identical project files in every slot transformed via `kebabName`, `snakeName`, or `pascalName`. Slots transformed via raw `{{ model.name }}` (display strings, XMI filename) are exempt by design.

#### Scenario: Three inputs, identical generated artifactIds
- **GIVEN** three runs of `create-judo-project` with `-DmodelName` = `"TestFoo"`, `"test-foo"`, `"Test_Foo"` respectively
- **WHEN** each run completes
- **THEN** every Maven `<artifactId>` in the generated `pom.xml` files SHALL be the same kebab string (`"testfoo"` if the input was a single PascalCase token, `"test-foo"` if it was multi-word) across all three runs

## ADDED Requirements

### Requirement: Test coverage SHALL include the Invoker IT suite that probes dashed inputs end-to-end

The two existing Maven Invoker ITs under `judo-esm-fullstack-project-template-test/src/it-templates/` (`dashed-modelname`, `single-dash-modelname`) SHALL remain in the build and SHALL run by default. Opt-out via `-DskipDashedModelNameIT` is permitted for fast local builds.

#### Scenario: IT covers identifier-shaped slot inventory
- **GIVEN** a fresh project generated with `-DmodelName=My-Multi-Dash-Model`
- **WHEN** `verify.groovy` runs
- **THEN** it SHALL assert: (a) every Maven `<artifactId>` matches the expected `kebabName` form, (b) every OSGi `Bundle-SymbolicName` matches the expected `snakeName` form, (c) no Java `package` declaration in any `.java` file contains a `-` character

#### Scenario: IT covers single-dash regression vector
- **GIVEN** a fresh project generated with `-DmodelName=Test-Foo`
- **WHEN** `verify.groovy` runs
- **THEN** it SHALL assert the same invariants as above with the `Test-Foo` derived tuple (`test-foo` / `test_foo` / `TestFoo`)

### Requirement: Downstream PSM-generator slots are out of this repo's scope

Identifier-shaped slots produced *inside* downstream JUDO PSM generators (e.g. `judo-psm-generator-sdk-core`'s `JavaApiHelper.orderEnumPackage`, `judo-psm-generator-jaxrs`'s `apiDefaultPackageName`) read `model.name` from the XMI file and use it as a Java package fragment. Those code paths cannot be reached by any `<templateParameter>` passed from this repo's templates.

This requirement clarifies that the success criterion `mvn clean install` succeeding for dashed `-DmodelName` inputs depends on a coordinated multi-repo release (this repo + `judo-generator-commons` + `judo-psm-generator-sdk-core` + `judo-psm-generator-jaxrs`). This repo's responsibility is bounded to its own template slots; the sibling repos' responsibility is the downstream generators' helper-level normalization.

#### Scenario: End-to-end build verification gates the success criterion
- **GIVEN** all four JNG-6395 feature branches installed locally as `1.0.0-SNAPSHOT`
- **WHEN** the manual reproduction in this change's `design.md` migration plan is run for any `-DmodelName` value in the proposal's input set
- **THEN** `mvn clean install` in the generated project SHALL succeed for every reactor module
- **AND** no `.java` file produced anywhere in the generated tree SHALL contain a `package ...;` declaration with a `-` character

#### Scenario: This repo's PR is not mergeable in isolation
- **GIVEN** only this repo's `feature/JNG-6395_Model_name_including_dash_character` is released
- **WHEN** a user runs `create-judo-project -DmodelName=Test-Foo` against that release without the sibling repos
- **THEN** the SDK and REST compile steps SHALL still fail with the dashed-package error
- **AND** this is expected — the release ordering rule (see `tasks.md` Section 9.2) requires the sibling repos to land first
