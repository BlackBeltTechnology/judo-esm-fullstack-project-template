## ADDED Requirements

### Requirement: Hook event binding
The registry indexer hook SHALL be triggered on the `SubagentStop` event.

#### Scenario: SubagentStop fires after architect
- **WHEN** a subagent with type "judo-architect" or tool "TaskCreate" completes
- **THEN** the register_change.py hook is invoked
- **AND** receives the session context in the hook payload

### Requirement: Session metadata capture
The hook SHALL capture and store session metadata in the registry.

#### Scenario: New change registration
- **WHEN** the hook fires for a new change_id
- **THEN** it extracts session_uuid from the current session
- **AND** derives native_log_dir from the transcript path
- **AND** inserts a new record into registry.db

#### Scenario: Existing change update
- **WHEN** the hook fires for an existing change_id
- **THEN** it updates the session_uuid to the current session
- **AND** refreshes the last_updated timestamp
- **AND** preserves existing files_touched data

### Requirement: Change ID extraction
The hook SHALL extract the change_id from the running command context.

#### Scenario: Command with change argument
- **WHEN** the command includes a change identifier (e.g., `/judospec:proposal feature-login`)
- **THEN** the hook extracts "feature-login" as the change_id

#### Scenario: No change identifier found
- **WHEN** the command context doesn't contain a recognizable change_id
- **THEN** the hook logs a warning
- **AND** does not create a registry entry

### Requirement: Phase derivation
The hook SHALL derive the active_phase from the command pattern.

#### Scenario: Proposal command
- **WHEN** the command matches `judospec:proposal`
- **THEN** active_phase is set to `proposal`

#### Scenario: Apply command
- **WHEN** the command matches `judospec:apply`
- **THEN** active_phase is set to `apply`

#### Scenario: Research command
- **WHEN** the command matches `judospec:research`
- **THEN** active_phase is set to `research`

#### Scenario: Archive command
- **WHEN** the command matches `judospec:archive`
- **THEN** active_phase is set to `archived`

#### Scenario: Unrecognized command
- **WHEN** the command doesn't match any known phase pattern
- **THEN** active_phase defaults to `idle`

### Requirement: Last command storage
The hook SHALL store the full command string for context restoration.

#### Scenario: Full command captured
- **WHEN** the hook processes a command
- **THEN** it stores the complete command string in last_command
- **AND** includes any arguments (e.g., `/judospec:proposal feature-login --verbose`)

### Requirement: Meta.json anchor file
The hook SHALL write a portable anchor file in the change directory.

#### Scenario: Anchor file creation
- **WHEN** a change is registered or updated
- **THEN** the hook writes `judospec/changes/<change_id>/meta.json`
- **AND** the file contains `session_uuid` and `native_log_dir` pointers

#### Scenario: Anchor file format
- **WHEN** meta.json is written
- **THEN** it contains valid JSON with keys: `session_uuid`, `native_log_dir`, `registered_at`
