# Spec Delta

## ADDED Requirements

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
