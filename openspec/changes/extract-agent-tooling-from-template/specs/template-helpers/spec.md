## MODIFIED Requirements

### Requirement: Documentation link helpers SHALL generate context-aware links

Documentation link helpers SHALL always render a standard relative markdown link. They SHALL NOT have a skills output mode: no rewriting of `README.md` to `SKILL.md`, and no replacement of cross-directory links with skill-name text. A context argument, if templates still pass one, SHALL be accepted and ignored for backward compatibility.

#### Scenario: Generate standard markdown link in agent-docs mode
- **WHEN** `docLink(targetPath, linkText, context)` is called with context `null`, empty or `"agent-docs"`
- **THEN** the result is `[linkText](targetPath)`

#### Scenario: Generate cross-skill reference in skills mode
- **GIVEN** `targetPath` is `"../frontend/README.md"`
- **WHEN** `docLink()` is called with context `"backend"`
- **THEN** the result is `[linkText](../frontend/README.md)`, a plain link, not a skill-name text reference (skills mode no longer exists)

#### Scenario: Transform README.md to SKILL.md for local references in skills mode
- **GIVEN** `targetPath` is `"./README.md"`
- **WHEN** `docLink()` is called with context `"backend"`
- **THEN** the link keeps `./README.md`; it is never rewritten to `./SKILL.md`

#### Scenario: Local hub link points at README.md
- **WHEN** the local hub link helper is called with any context value
- **THEN** it links to `./README.md`, never `./SKILL.md`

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
