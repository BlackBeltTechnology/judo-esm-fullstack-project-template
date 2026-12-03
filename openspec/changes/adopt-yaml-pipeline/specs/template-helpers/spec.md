## ADDED Requirements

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
