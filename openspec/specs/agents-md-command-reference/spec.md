# agents-md-command-reference Specification

## Purpose

Defines AGENTS.md.hbs as the canonical command documentation for generated JUDO projects. Ensures consistent command documentation structure and update requirements.

## Requirements

### Requirement: AGENTS.md.hbs is the canonical command reference

The `AGENTS.md.hbs` template SHALL be the single source of truth for command documentation in generated JUDO projects.

#### Scenario: All commands documented in AGENTS.md
- **WHEN** a JUDO project is generated
- **THEN** `AGENTS.md` SHALL contain documentation for all available commands
- **THEN** the documentation SHALL be complete enough for users to understand command purpose and usage

#### Scenario: Command documentation location
- **WHEN** an AI assistant needs to understand available commands
- **THEN** it SHALL read `AGENTS.md` as the primary reference
- **THEN** individual command files in `.claude/commands/` provide detailed implementation

### Requirement: Available Commands table

The `AGENTS.md.hbs` template SHALL include an "Available Commands" table listing all commands.

#### Scenario: Command table structure
- **WHEN** AGENTS.md is rendered
- **THEN** it SHALL contain a table with columns: Command, Purpose, Delegates To
- **THEN** every registered command SHALL have an entry in this table

#### Scenario: Command table accuracy
- **WHEN** a new command is added to `.claude/commands/`
- **THEN** the Available Commands table SHALL be updated to include it
- **THEN** deprecated commands SHALL be moved to the Deprecated Commands section

### Requirement: Command Patterns by category

The `AGENTS.md.hbs` template SHALL group commands by functional category with usage examples.

#### Scenario: Category groupings
- **WHEN** AGENTS.md is rendered
- **THEN** commands SHALL be grouped under categories: Lifecycle, Model, Development, Testing, Orchestrator
- **THEN** each category SHALL include example usage patterns

#### Scenario: Usage examples
- **WHEN** a user reads the Command Patterns section
- **THEN** they SHALL find concrete examples of how to invoke each command
- **THEN** examples SHALL show common argument patterns

### Requirement: Deprecated Commands documentation

The `AGENTS.md.hbs` template SHALL document deprecated commands with migration paths.

#### Scenario: Deprecated commands listed
- **WHEN** a command is deprecated
- **THEN** it SHALL be listed in the "Deprecated Commands" section
- **THEN** the migration path to the replacement command SHALL be documented

#### Scenario: Deprecated commands not in main table
- **WHEN** AGENTS.md is rendered
- **THEN** deprecated commands SHALL NOT appear in the Available Commands table
- **THEN** they SHALL only appear in the Deprecated Commands section

### Requirement: Command Structure reference

The `AGENTS.md.hbs` template SHALL document the standard command YAML structure.

#### Scenario: YAML structure documented
- **WHEN** AGENTS.md is rendered
- **THEN** it SHALL include an example of the command YAML frontmatter format
- **THEN** the example SHALL show: name, description, argument-hint, user-invocable, agent fields
