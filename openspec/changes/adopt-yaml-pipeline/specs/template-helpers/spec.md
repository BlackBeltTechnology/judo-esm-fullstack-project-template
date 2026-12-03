## ADDED Requirements

### Requirement: The usePipeline flag SHALL default to true
`StoredVariableHelper` SHALL expose `USE_PIPELINE = "usePipeline"` and `shouldUsePipeline()`. The method SHALL
return `true` when no context variable is set, and the parsed boolean otherwise. Templates SHALL test it as
`{{# if shouldUsePipeline }}`, the same way they test the `shouldGenerate*` flags.

#### Scenario: Default when unset
- **WHEN** no `usePipeline` value is set in `ThreadLocalContextHolder`
- **THEN** `shouldUsePipeline()` returns `true`

#### Scenario: Explicit opt-out
- **WHEN** `usePipeline` is set to `"false"`
- **THEN** `shouldUsePipeline()` returns `false`
