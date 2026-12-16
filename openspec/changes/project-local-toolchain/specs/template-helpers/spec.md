# Spec Delta

## ADDED Requirements

### Requirement: StoredVariableHelper SHALL expose the shared toolchain defaults
`StoredVariableHelper` SHALL provide one accessor per toolchain value (`toolchainMavenVersion`, `toolchainMavenRepoUrl`, `toolchainNodeVersion`, `toolchainPnpmVersion`, `toolchainFrontendPluginVersion`, `toolchainSdkmanJava`, `toolchainSdkmanMvnd`). Each SHALL return the generator parameter when it is set and non-blank, otherwise the one default defined in the class. Templates, `pnpmw` and the ui-e2e parameters SHALL use the accessors instead of literals.

#### Scenario: Defaults
- **GIVEN** none of the parameters is set
- **WHEN** the accessors are called
- **THEN** they return `3.9.10`, `https://repo.maven.apache.org/maven2`, `24.13.1`, `10.15.0`, `1.12.1`, `21.0.7-zulu` and `1.0.2`

#### Scenario: Parameters win
- **GIVEN** `mavenVersion=3.9.11`, `mavenRepoUrl=https://nexus.example/maven2/`, `nodeVersion=22.14.0`, `pnpmVersion=9.15.9`, `sdkmanJava=21.0.8-tem`, `sdkmanMvnd=1.0.3`
- **WHEN** the accessors are called
- **THEN** they return those values, `mavenRepoUrl` without the trailing slash

### Requirement: The custom-frontend parameters SHALL be exposed through the web-root accessors
`customFrontendDir` (relative to `application/`, empty or unset = off) and `customFrontendDist` (relative to it, default `dist`, ignored while off) SHALL be exposed through `shouldUseCustomFrontend`, `customFrontendDirectory` and `customFrontendDistDirectory`. While a custom frontend is configured `shouldGenerateDefaultWebrootContent` SHALL be `false`.

#### Scenario: Custom frontend configured
- **GIVEN** `customFrontendDir=ui/app/` and `customFrontendDist=build`
- **WHEN** the accessors are called
- **THEN** `shouldUseCustomFrontend` is `true`, the directories are `ui/app` and `build`, and the default web-root content is off

#### Scenario: Off
- **GIVEN** `customFrontendDir` is unset or empty, with any `customFrontendDist`
- **WHEN** the accessors are called
- **THEN** `shouldUseCustomFrontend` is `false`, `customFrontendDist` is not validated and the default web-root content stays on

### Requirement: Every web-root accessor SHALL run one shared custom-frontend validation first
`shouldGenerateSingleActorApplication`, `shouldGenerateWebrootModule`, `shouldGenerateDefaultWebrootContent`, `shouldUseCustomFrontend`, `customFrontendDirectory` and `customFrontendDistDirectory` SHALL run the same validation before anything else, so concurrently rendered templates throw one message. The message SHALL name the offending parameters and SHALL be logged at ERROR before the `IllegalArgumentException` is thrown.

#### Scenario: Conflicting module settings
- **GIVEN** `customFrontendDir=frontend-custom` and `generateSingleActorApplication=true` (or `generateWebrootModule=false`, or `generateWebrootContent=true`)
- **WHEN** any of the accessors is called, repeatedly
- **THEN** each call throws with the same message naming `customFrontendDir` and the conflicting parameter

#### Scenario: Invalid paths
- **GIVEN** `customFrontendDir` is `../ui`, `frontend-react`, `web-root/src`, `.`, whitespace only, `C:\ui`, `a\b` or `/abs`, or `customFrontendDist` is `../out`
- **WHEN** an accessor is called
- **THEN** it throws naming the offending parameter

#### Scenario: Valid settings
- **GIVEN** `customFrontendDir` is `frontend-custom` or `ui/app`
- **WHEN** an accessor is called
- **THEN** it does not throw
