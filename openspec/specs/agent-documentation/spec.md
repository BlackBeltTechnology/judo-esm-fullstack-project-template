# agent-documentation Specification

## Purpose
TBD - created by archiving change update-template-docs-for-skills-architecture. Update Purpose after archive.
## Requirements
### Requirement: Model files must never be edited directly

The generated documentation MUST prominently warn AI assistants to NEVER directly edit `.model` XML files. All model changes MUST be performed exclusively through the JUDO Model CLI (`judo_cli`).

#### Scenario: AGENTS.md contains prominent model editing warning
- Given: A project is generated
- When: An AI assistant reads AGENTS.md
- Then: A prominent callout box warns against direct `.model` file editing
- And: The warning directs to use ONLY `judo_cli` for model changes

#### Scenario: Model Changes section enforces CLI-only approach
- Given: AGENTS.md.hbs template is processed
- When: The "Model Changes" critical rule is rendered
- Then: It explicitly states to use `judo_cli` for ALL model modifications
- And: It does NOT suggest any alternative editing methods for AI agents

### Requirement: Skills use `-docs` suffix naming convention

Generated skills derived from `agent-docs/` folders MUST use the naming convention `judo-<folder>-docs` to distinguish documentation skills from functional skills.

#### Scenario: Backend documentation skill naming
- Given: The `agent-docs/backend/` folder exists
- When: Skills are generated with `enableAgentCli=true`
- Then: A skill named `judo-backend-docs` is created at `.claude/skills/judo-backend-docs/`

#### Scenario: Model documentation skill naming
- Given: The `agent-docs/model/` folder exists
- When: Skills are generated with `enableAgentCli=true`
- Then: A skill named `judo-model-docs` is created at `.claude/skills/judo-model-docs/`

### Requirement: AGENTS.md references correct skill names

The generated `AGENTS.md` file MUST reference skills using their actual names with the `-docs` suffix.

#### Scenario: Skill table shows correct names
- Given: A project is generated
- When: An AI assistant reads AGENTS.md
- Then: The skill table lists `judo-backend-docs`, `judo-frontend-docs`, `judo-model-docs`, etc.

### Requirement: CLAUDE.md references agent-docs directory

The generated `CLAUDE.md` file MUST reference documentation in `agent-docs/` as the primary documentation location.

#### Scenario: Documentation paths use agent-docs prefix
- Given: A project is generated
- When: An AI assistant reads CLAUDE.md
- Then: Documentation paths reference `agent-docs/backend/README.md`, `agent-docs/frontend/README.md`, etc.

### Requirement: Documentation references are consistent across templates

All documentation references in AGENTS.md.hbs and CLAUDE.md.hbs MUST consistently point to `agent-docs/` as the primary location.

#### Scenario: Model documentation reference
- Given: AGENTS.md.hbs template is processed
- When: The "Model Tasks" section is rendered
- Then: It references `agent-docs/model/` instead of `.claude/skills/judo-model/`

### Requirement: AGENTS.md.hbs MUST be updated when commands change

When any OpenSpec change adds, modifies, or removes commands, the change MUST include tasks to update `AGENTS.md.hbs` accordingly.

#### Scenario: New command requires AGENTS.md update
- **WHEN** a change adds a new command to `.claude/commands/`
- **THEN** the change's tasks SHALL include updating the Available Commands table
- **THEN** the change's tasks SHALL include adding the command to the appropriate Command Patterns category

#### Scenario: Modified command requires AGENTS.md update
- **WHEN** a change modifies an existing command's purpose, name, or delegation target
- **THEN** the change's tasks SHALL include updating the command's entry in AGENTS.md

#### Scenario: Removed command requires AGENTS.md update
- **WHEN** a change removes or deprecates a command
- **THEN** the change's tasks SHALL include removing it from the Available Commands table
- **THEN** the change's tasks SHALL include adding it to the Deprecated Commands section with migration path

#### Scenario: OpenSpec workflow surfaces requirement
- **WHEN** an AI assistant creates tasks for a command-related change via `/opsx:apply`
- **THEN** the agent-documentation spec requirement SHALL inform task creation
- **THEN** AGENTS.md.hbs update tasks SHALL be included
