## ADDED Requirements

### Requirement: Shared settings loader utility

A `load_settings()` function SHALL be available in `judospec_registry.py` for all hooks to import.

#### Scenario: Settings file exists and is valid
- **WHEN** `.claude/settings.json` exists and contains valid JSON
- **THEN** `load_settings()` SHALL return the parsed settings as a dict

#### Scenario: Settings file does not exist
- **WHEN** `.claude/settings.json` does not exist
- **THEN** `load_settings()` SHALL return a dict with all default values
- **AND** no error SHALL be raised

#### Scenario: Settings file is malformed
- **WHEN** `.claude/settings.json` contains invalid JSON
- **THEN** `load_settings()` SHALL log a warning to stderr
- **AND** SHALL return a dict with all default values

#### Scenario: Settings file is partially filled
- **WHEN** `.claude/settings.json` exists but omits some sections or keys
- **THEN** `load_settings()` SHALL merge file values over defaults
- **AND** missing keys SHALL use default values

#### Scenario: Default values
- **WHEN** no settings file exists or a key is missing
- **THEN** defaults SHALL be:
  - `workflow.supervision_level`: `0`
  - `workflow.max_iterations`: `20`
  - `workflow.stop_on_critical_error`: `true`
  - `agents.default_timeout`: `300`
  - `agents.max_concurrent`: `3`
  - `logging.level`: `"info"`
  - `logging.directory`: `"judospec/.logs"`
  - `integration.version_control.auto_commit`: `true`

### Requirement: Agent decision hook reads supervision settings

The `format-agent-decision.py` hook SHALL read `workflow.supervision_level` and `workflow.stop_on_critical_error` from settings and include them in XML output.

#### Scenario: Supervision element in XML output
- **WHEN** the hook formats an `<agent_result>` XML element
- **THEN** it SHALL append a `<supervision>` element with `level` and `stop_on_error` attributes
- **AND** the element format SHALL be: `<supervision level="N" stop_on_error="true|false"/>`

#### Scenario: Settings unavailable during decision hook
- **WHEN** `load_settings()` returns defaults (file missing or malformed)
- **THEN** the `<supervision>` element SHALL use default values (`level="0"`, `stop_on_error="true"`)

### Requirement: Register change hook reads supervision level

The `register_change.py` hook SHALL read `workflow.supervision_level` and emit a pause signal at phase boundaries.

#### Scenario: Supervision level >= 2 at phase boundary
- **WHEN** `workflow.supervision_level` is 2 or higher
- **AND** the hook detects a phase change (new phase differs from previous)
- **THEN** the hook SHALL output `[JUDOSPEC] Phase boundary — review before continuing` to stderr

#### Scenario: Supervision level < 2
- **WHEN** `workflow.supervision_level` is 0 or 1
- **THEN** no phase boundary pause signal SHALL be emitted

### Requirement: Phase-complete hook reads auto_commit

The `phase-complete.py` hook SHALL read `integration.version_control.auto_commit` and perform a git commit when enabled.

#### Scenario: Auto-commit enabled on phase completion
- **WHEN** `integration.version_control.auto_commit` is `true`
- **THEN** the hook SHALL execute `git add -A && git commit -m "judospec: phase complete — <change_id> (<phase>)"`

#### Scenario: Auto-commit disabled
- **WHEN** `integration.version_control.auto_commit` is `false`
- **THEN** no git operations SHALL be performed

#### Scenario: Git commit fails
- **WHEN** auto-commit is enabled but `git commit` fails (not a repo, nothing to commit, etc.)
- **THEN** the hook SHALL log a warning to stderr
- **AND** SHALL NOT block the workflow (exit 0)

### Requirement: Archive hook reads auto_commit

The `archive-change.py` hook SHALL read `integration.version_control.auto_commit` and perform a git commit when enabled.

#### Scenario: Auto-commit enabled on archive
- **WHEN** `integration.version_control.auto_commit` is `true`
- **THEN** the hook SHALL execute `git add -A && git commit -m "judospec: archived — <change_id>"`

#### Scenario: Git commit fails on archive
- **WHEN** auto-commit is enabled but `git commit` fails
- **THEN** the hook SHALL log a warning to stderr
- **AND** SHALL NOT block the workflow (exit 0)

### Requirement: All hooks configure logging from settings

Every JUDOSPEC hook SHALL read `logging.level` from settings and configure the Python root logger accordingly.

#### Scenario: Logging level from settings
- **WHEN** `logging.level` is set to `"debug"`, `"info"`, `"warn"`, or `"error"`
- **THEN** the Python root logger SHALL be configured to that level

#### Scenario: Invalid logging level
- **WHEN** `logging.level` contains an unrecognized value
- **THEN** the logger SHALL default to `INFO`

### Requirement: Command templates reference settings values

Command templates that spawn agents SHALL reference `max_iterations` and `max_concurrent` from settings in their Task Management Protocol sections.

#### Scenario: Research command references settings
- **WHEN** `research.md.hbs` contains a Task Management Protocol section
- **THEN** it SHALL reference `.claude/settings.json` for `max_iterations` and `max_concurrent` values
- **AND** SHALL state the defaults (20 and 3 respectively)

#### Scenario: Resume command references settings
- **WHEN** `resume.md.hbs` contains a Task Management Protocol section
- **THEN** it SHALL reference `.claude/settings.json` for the same values
