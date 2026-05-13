# template-helpers — Delta for 2026-05-13-jng-6395-helper-based-dash-support

## ADDED Requirements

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
