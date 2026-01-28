## ADDED Requirements

### Requirement: Agent CLI Feature Flag
The template generator SHALL provide an opt-in configuration flag `enableAgentCli` that controls the generation of CLI-related features.

#### Scenario: Default behavior (flag not set)
- **WHEN** a project is generated without `enableAgentCli` parameter
- **THEN** the flag SHALL default to `false`
- **AND** CLI-related features SHALL NOT be generated

#### Scenario: Explicit enablement
- **WHEN** a project is generated with `enableAgentCli=true`
- **THEN** all CLI-related features SHALL be generated

### Requirement: Agent Documentation Generation
The template generator SHALL always generate the `agent-docs/` directory containing human-readable documentation regardless of the `enableAgentCli` flag.

#### Scenario: Agent-docs generated without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** `agent-docs/` directory SHALL be generated with all documentation files
- **AND** cross-references SHALL be standard markdown links

#### Scenario: Agent-docs generated with CLI
- **WHEN** `enableAgentCli=true`
- **THEN** `agent-docs/` directory SHALL be generated with all documentation files
- **AND** cross-references SHALL be standard markdown links

### Requirement: Skills Generation
The template generator SHALL conditionally generate the `.claude/skills/` directory based on the `enableAgentCli` flag.

#### Scenario: Skills not generated without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** `.claude/skills/` directory SHALL NOT be generated
- **AND** no skill files SHALL exist in the output

#### Scenario: Skills generated with CLI
- **WHEN** `enableAgentCli=true`
- **THEN** `.claude/skills/` directory SHALL be generated
- **AND** `judo-*-docs/` skills SHALL be generated from agent-docs templates
- **AND** `judo-model-cli/` skill SHALL be generated
- **AND** `agent-delegation/` skill SHALL be generated
- **AND** `cross-cutting-tasks/` skill SHALL be generated
- **AND** `judo-agent-documenter/` skill SHALL be generated

### Requirement: Skills Directory Structure
The generated skills SHALL mirror the agent-docs structure with specific naming transformations.

#### Scenario: Top-level README becomes SKILL.md
- **WHEN** generating a skill from `agent-docs/{category}/README.md`
- **THEN** the output SHALL be `.claude/skills/judo-{category}-docs/SKILL.md`

#### Scenario: Subdirectory README stays as README
- **WHEN** generating a skill from `agent-docs/{category}/{subdir}/README.md`
- **THEN** the output SHALL be `.claude/skills/judo-{category}-docs/{subdir}/README.md`

#### Scenario: Other markdown files keep their names
- **WHEN** generating a skill from `agent-docs/{category}/{file}.md` where file is not README
- **THEN** the output SHALL be `.claude/skills/judo-{category}-docs/{file}.md`

### Requirement: Cross-Reference Transformation
The template generator SHALL provide a `docLink` Handlebars helper that transforms documentation cross-references based on the output context.

#### Scenario: Agent-docs local reference
- **WHEN** generating to `agent-docs/` with a local reference `./file.md`
- **THEN** `{{docLink "./file.md" "Title"}}` SHALL output `[Title](./file.md)`

#### Scenario: Agent-docs cross-directory reference
- **WHEN** generating to `agent-docs/` with a cross-directory reference `../other/file.md`
- **THEN** `{{docLink "../other/file.md" "Title"}}` SHALL output `[Title](../other/file.md)`

#### Scenario: Skills local reference
- **WHEN** generating to `.claude/skills/` with a local reference `./file.md`
- **THEN** `{{docLink "./file.md" "Title"}}` SHALL output `[Title](./file.md)`

#### Scenario: Skills cross-skill reference
- **WHEN** generating to `.claude/skills/judo-backend-docs/` with a cross-skill reference `../frontend/README.md`
- **THEN** `{{docLink "../frontend/README.md" "Title"}}` SHALL output `Title (see \`judo-frontend-docs\` skill)`

### Requirement: Agent Template Variants
The template generator SHALL provide two variants of agent definition templates based on the `enableAgentCli` flag.

#### Scenario: Base agent without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** agent templates SHALL NOT include `skills:` metadata
- **AND** agent templates SHALL reference `agent-docs/` directly in their instructions

#### Scenario: CLI agent with skills
- **WHEN** `enableAgentCli=true`
- **THEN** agent templates SHALL include `skills:` metadata referencing appropriate skills
- **AND** agent templates SHALL rely on skill auto-loading for documentation

### Requirement: CLI Operator Agent
The template generator SHALL conditionally generate the `judo-model-cli-operator.md` agent based on the `enableAgentCli` flag.

#### Scenario: CLI operator not generated without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** `judo-model-cli-operator.md` SHALL NOT be generated

#### Scenario: CLI operator generated with CLI
- **WHEN** `enableAgentCli=true`
- **THEN** `judo-model-cli-operator.md` SHALL be generated in `.claude/agents/`

### Requirement: Command Template Variants
The template generator SHALL provide two variants of command templates that reference documentation based on the `enableAgentCli` flag.

#### Scenario: Base command without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** command templates SHALL reference `agent-docs/` directly

#### Scenario: CLI command with skills
- **WHEN** `enableAgentCli=true`
- **THEN** command templates SHALL reference appropriate skills

### Requirement: CLI JAR Download
The template generator SHALL conditionally configure the JUDO CLI JAR download based on the `enableAgentCli` flag.

#### Scenario: CLI JAR not downloaded without CLI
- **WHEN** `enableAgentCli=false`
- **THEN** the Maven profile for CLI JAR download SHALL NOT activate

#### Scenario: CLI JAR downloaded with CLI
- **WHEN** `enableAgentCli=true`
- **THEN** the Maven profile for CLI JAR download SHALL activate
- **AND** `judo-cli.jar` SHALL be downloaded to the model target directory
