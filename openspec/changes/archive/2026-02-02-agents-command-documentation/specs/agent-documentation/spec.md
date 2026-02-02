## ADDED Requirements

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
