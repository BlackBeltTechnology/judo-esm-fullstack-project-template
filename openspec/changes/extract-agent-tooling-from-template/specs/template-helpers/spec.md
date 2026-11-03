## MODIFIED Requirements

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

#### Scenario: Mutual exclusion between single-actor and webroot modules
- **GIVEN** `generateSingleActorApplication` is `"true"`
- **WHEN** `shouldGenerateWebrootModule()` is called
- **THEN** the result is `false` (single-actor mode disables webroot)

#### Scenario: Agent CLI flag gates only the CLI jar download
- **GIVEN** `generateAgentCli` is `"true"`
- **WHEN** a project is generated
- **THEN** the only effect is the root `pom.xml` profile that downloads `judo-cli.jar` into `target/`
- **AND** no agent-harness files are generated whatever the flag's value

## REMOVED Requirements

### Requirement: Documentation link helpers SHALL generate context-aware links
**Reason**: The only callers were the `agent-docs/**` templates, which are no longer generated. `docLink` and `localHubLink` are deleted from `EsmProjectHelper`.
**Migration**: None for generated projects. The docs live in `judo-blueprint` as plain markdown with ordinary relative links.
