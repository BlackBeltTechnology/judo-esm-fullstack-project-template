## ADDED Requirements

### Requirement: Identifier slots in templates SHALL consume the named model-name parameters provided by the parent plugin

Handlebars templates in this repository SHALL consume the six named model-name template parameters produced by `judo-version-updater-maven-plugin` (`ModelNameDerivation.of(...)`): `modelNamePascal`, `modelNameCamel`, `modelNameKebab`, `modelNameSnake`, `javaPackageName` (alias of snake), and `modelDisplayName`. All six are propagated through `judo-version.properties` and through `<templateParameters>`, so they MUST be available in both the `:create` (`*-root` rendering) and `:generate` (`*-application` rendering) phases. Templates MUST NOT derive identifier-shaped values from `model.name` via ad-hoc helpers (`{{ lowerCase model.name }}`, `{{ plainName model.name }}`, etc.); they SHALL pick the named parameter that matches the slot type.

#### Scenario: Maven artifactId slot

- **GIVEN** a `pom.xml.hbs` template that emits a Maven `<artifactId>`, `<modelArtifactId>`, Karaf `feature` name, or Docker image name
- **WHEN** the template is rendered for `-DmodelName=My-Multi-Dash-Model`
- **THEN** the template SHALL reference `{{ modelNameKebab }}` so the output is `my-multi-dash-model` (kebab-case is the canonical Maven artifactId / OCI image name shape)

#### Scenario: Java package / OSGi symbolic name slot

- **GIVEN** a template that emits a Java package fragment (e.g. inside `apiPrefix`, `implPrefix`, `operationPrefix`, `internalWrapperPrefix`, `osgiPrefix`, `Bundle-SymbolicName`, Swagger `resourcePackages`)
- **WHEN** the template is rendered for `-DmodelName=My-Multi-Dash-Model`
- **THEN** the template SHALL reference `{{ javaPackageName }}` so the output is `my_multi_dash_model` (a legal Java package fragment that contains no `-`)

#### Scenario: Java class name / `.model` XMI name slot

- **GIVEN** a template that emits a Java class name or refers to the `.model` filename
- **WHEN** the template is rendered for any `-DmodelName`
- **THEN** the template SHALL reference `{{ modelNamePascal }}` (or `{{ model.name }}`, which already equals the Pascal form because the parent plugin passes `modelName=<pascal>` to the `:create` invocation)

#### Scenario: Human-facing string slot

- **GIVEN** a template that emits a string for human consumption — Maven `<name>`, README heading, doc string, log message
- **WHEN** the template is rendered for `-DmodelName=My-Multi-Dash-Model`
- **THEN** the template SHALL reference either `{{ model.name }}` (Pascal, always Java-identifier-safe) or `{{ modelDisplayName }}` (preserves the raw user input verbatim), whichever matches the desired UX

#### Scenario: Anti-pattern — `{{ lowerCase model.name }}` in an identifier slot

- **GIVEN** any `.hbs` template emitting an `<artifactId>`, OSGi symbolic name, or Java package fragment
- **WHEN** a maintainer attempts to use `{{ lowerCase model.name }}` for that slot
- **THEN** the resulting generated project SHALL fail to build for any `modelName` containing dashes (or any other non identifier-safe character preserved by `lowerCase`)
- **AND** the template SHALL use `{{ modelNameKebab }}` (for Maven artifactIds) or `{{ javaPackageName }}` (for Java packages / OSGi names) instead

#### Scenario: Anti-pattern — `{{ plainName model.name }}` in a Maven artifactId slot

- **GIVEN** a `pom.xml.hbs` template emitting a Maven `<artifactId>`
- **WHEN** a maintainer uses `{{ plainName model.name }}` (which strips dashes)
- **THEN** the resulting `artifactId` collapses dashed names into a single token (e.g. `my-multi-dash-model` → `mymultidashmodel`), violating the documented kebab-case convention
- **AND** the template SHALL use `{{ modelNameKebab }}` instead

### Requirement: Casing-equivalence invariant SHALL hold across all legal `-DmodelName` input forms

The parent plugin SHALL normalize `-DmodelName` such that the four primary derived forms — `modelNamePascal`, `modelNameCamel`, `modelNameKebab`, `modelNameSnake` — are identical for every casing of the same concept. Templates rely on this so the generated project structure does not change based on whether the user typed `My-Multi-Dash-Model`, `my_multi_dash_model`, `myMultiDashModel`, `MyMultiDashModel`, or `my-multi-dash-model`.

#### Scenario: All four casings of a multi-token concept produce the same derived tuple

- **GIVEN** the input set `{ My-Multi-Dash-Model, my_multi_dash_model, myMultiDashModel, MyMultiDashModel, my-multi-dash-model }`
- **WHEN** `ModelNameDerivation.of(input)` is called for each
- **THEN** all calls SHALL return the same `(pascal=MyMultiDashModel, camel=myMultiDashModel, kebab=my-multi-dash-model, snake=my_multi_dash_model, javaPackageName=my_multi_dash_model)` tuple
- **AND** only `displayName` SHALL differ (it preserves the raw input verbatim)

#### Scenario: Acronyms are tokenized as single tokens

- **GIVEN** the input `HTTPServer`
- **WHEN** `ModelNameDerivation.of("HTTPServer")` is called
- **THEN** tokenization SHALL yield `[http, server]`
- **AND** the derived forms SHALL be `pascal=HttpServer`, `camel=httpServer`, `kebab=http-server`, `snake=http_server`

#### Scenario: Digit/letter transitions split tokens

- **GIVEN** the input `v2Model`
- **WHEN** `ModelNameDerivation.of("v2Model")` is called
- **THEN** tokenization SHALL yield `[v2, model]`

#### Scenario: Repeated and edge separators are absorbed

- **GIVEN** an input with leading/trailing or repeated separators such as `--my--foo--`
- **WHEN** `ModelNameDerivation.of(...)` is called
- **THEN** tokenization SHALL yield `[my, foo]` (empty token segments are dropped)
