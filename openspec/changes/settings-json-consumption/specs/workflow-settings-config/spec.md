## MODIFIED Requirements

### Requirement: Agents section (MODIFIED)

The `agents` section SHALL document that `default_timeout` is aspirational and not hook-enforced.

#### Scenario: Agent timeout is aspirational
- **WHEN** `agents.default_timeout` is set in settings.json
- **THEN** the value SHALL be ignored by hooks (no enforcement mechanism exists in Claude Code hook API)
- **AND** the spec SHALL document this field as aspirational for future use

#### Scenario: Max concurrent agents (unchanged)
- **WHEN** `agents.max_concurrent` is set (e.g., `3`)
- **THEN** command templates SHALL reference this value in their Task Management Protocol sections
- **AND** enforcement is advisory (prompt-based, not hook-enforced)

### Requirement: Hooks SHALL consume settings (ADDED)

All JUDOSPEC hooks SHALL read settings from `.claude/settings.json` using the shared `load_settings()` utility.

#### Scenario: Hook reads settings at startup
- **WHEN** any JUDOSPEC hook starts executing
- **THEN** it SHALL call `load_settings()` to get current configuration
- **AND** SHALL use the returned values to configure its behavior

#### Scenario: Hook gracefully handles missing settings
- **WHEN** a hook calls `load_settings()` and the file is missing or malformed
- **THEN** the hook SHALL use default values
- **AND** SHALL NOT fail or block the workflow
