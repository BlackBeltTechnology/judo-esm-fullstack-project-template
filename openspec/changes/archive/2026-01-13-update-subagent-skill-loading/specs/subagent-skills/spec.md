## ADDED Requirements

### Requirement: Subagent Skill Auto-Loading via Metadata

Subagents SHALL use the `skills:` metadata header to declare which skills to auto-load when the subagent starts.

#### Scenario: Model development subagent loads model skill
- **WHEN** `judo-model-development` subagent is invoked
- **THEN** its metadata header contains `skills: judo-model`
- **AND** the skill is automatically loaded
- **AND** the subagent body contains only the system prompt, not inline documentation

#### Scenario: Backend development subagent loads backend and model skills
- **WHEN** `judo-backend-development` subagent is invoked
- **THEN** its metadata header contains `skills: judo-backend, judo-model`
- **AND** these skills are automatically loaded

#### Scenario: Integration testing subagent loads testing and model skills
- **WHEN** `judo-integration-testing` subagent is invoked
- **THEN** its metadata header contains `skills: judo-integration-testing, judo-model`
- **AND** these skills are automatically loaded

#### Scenario: Frontend development subagent loads frontend skill
- **WHEN** `judo-frontend-development` subagent is invoked
- **THEN** its metadata header contains `skills: judo-frontend`
- **AND** the skill is automatically loaded

#### Scenario: E2E testing subagent loads e2e-testing skill
- **WHEN** `judo-e2e-testing` subagent is invoked
- **THEN** its metadata header contains `skills: judo-e2e-testing`
- **AND** the skill is automatically loaded

#### Scenario: Deployment subagent loads deployment skill
- **WHEN** `judo-deployment` subagent is invoked
- **THEN** its metadata header contains `skills: judo-deployment`
- **AND** the skill is automatically loaded

### Requirement: Lightweight Subagent Bodies

Subagent templates SHALL contain only metadata headers and system prompts, not inline documentation.

#### Scenario: Subagent structure is minimal
- **WHEN** any subagent template is inspected
- **THEN** it contains a YAML metadata header with: name, description, tools, model, skills
- **AND** it contains a system prompt describing the subagent's role
- **AND** it does NOT contain inline documentation that duplicates skill content

### Requirement: CLI Agent Bash Restrictions

The CLI-operator subagent SHALL be restricted to only CLI-specific Bash commands via permission rules.

#### Scenario: CLI agent has restricted Bash permissions
- **WHEN** `.claude/settings.local.json` is generated
- **THEN** it contains permission rules for CLI commands
- **AND** allowed patterns include: `Bash(source ./judo.sh)`, `Bash(java -jar */judo-model-cli-*.jar *)`, `Bash(./judo.sh *)`

#### Scenario: CLI agent cannot run arbitrary Bash commands
- **WHEN** `judo-model-cli-operator` subagent is configured
- **THEN** its tool list includes `Bash`
- **AND** the Bash tool is constrained by permission rules to CLI-only commands

### Requirement: CLI-Only Model Tooling (Unconditional)

The template SHALL generate CLI-based model tooling unconditionally. No configuration flag controls CLI generation.

#### Scenario: CLI skills always generated
- **WHEN** a project is generated from the template
- **THEN** CLI skills are present: cli-querying, cli-mutations, cli-tracing
- **AND** no `enableModelCli` configuration was required

#### Scenario: No enableModelCli in configuration
- **WHEN** `generator-parameter.properties` is generated
- **THEN** it does NOT contain `enableModelCli` property

### Requirement: No Conditional Model Tooling Blocks

Template files SHALL NOT contain conditional blocks for switching between model tooling options.

#### Scenario: Templates have no enableModelCli conditionals
- **WHEN** any template file is inspected
- **THEN** it contains no `{{#if enableModelCli}}` blocks
- **AND** it contains no `{{else}}` blocks related to model tooling

## REMOVED Requirements

### Requirement: enableModelCli Configuration Flag

**Reason**: With model interrogator removed, CLI is the only option. The flag serves no purpose.

**Migration**: Remove all references to `enableModelCli`. CLI generates unconditionally.

#### Scenario: No enableModelCli in helper class
- **WHEN** `EsmProjectHelper.java` is inspected
- **THEN** no `shouldEnableModelCli()` method exists

#### Scenario: No conditional CLI entries in registry
- **WHEN** `fullstack-project.yaml` is inspected
- **THEN** no entries have `conditionExpression: "#shouldEnableModelCli()"`

### Requirement: Inline Documentation in Subagents

**Reason**: Documentation lives in skills that are auto-loaded via `skills:` metadata.

**Migration**: Move inline documentation to appropriate skills. Subagents reference skills instead.

#### Scenario: No inline docs in subagents
- **WHEN** subagent templates are inspected
- **THEN** they do not contain CLI command examples inline
- **AND** they do not contain query syntax documentation inline
- **AND** they reference skills for detailed documentation
