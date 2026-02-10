## ADDED Requirements

### Requirement: Hook event binding
The file tracker hook SHALL be triggered on `PostToolUse` events for Write and Edit tools.

#### Scenario: Write tool triggers hook
- **WHEN** a Write tool call completes successfully
- **THEN** the track_files.py hook is invoked
- **AND** receives the file_path from the tool result

#### Scenario: Edit tool triggers hook
- **WHEN** an Edit tool call completes successfully
- **THEN** the track_files.py hook is invoked
- **AND** receives the file_path from the tool result

### Requirement: File path extraction
The hook SHALL extract the modified file path from the tool result.

#### Scenario: Absolute path provided
- **WHEN** the tool result contains an absolute file path
- **THEN** the hook uses the path as-is

#### Scenario: Relative path provided
- **WHEN** the tool result contains a relative file path
- **THEN** the hook resolves it to an absolute path using the working directory

### Requirement: Registry update
The hook SHALL append the file path to the files_touched array in the registry.

#### Scenario: First file modification
- **WHEN** a file is modified and files_touched is empty
- **THEN** the hook sets files_touched to `["<path>"]`

#### Scenario: Subsequent file modification
- **WHEN** a file is modified and files_touched already contains paths
- **THEN** the hook appends the new path to the JSON array

#### Scenario: Duplicate file path
- **WHEN** the same file is modified multiple times
- **THEN** the hook does not add duplicate entries
- **AND** the array contains each path only once

### Requirement: Current session matching
The hook SHALL only update records matching the current session UUID.

#### Scenario: Matching session
- **WHEN** the current session_uuid matches a registry record
- **THEN** the hook updates that record's files_touched

#### Scenario: No matching session
- **WHEN** no registry record matches the current session_uuid
- **THEN** the hook does nothing
- **AND** does not create a new record

### Requirement: Atomic updates
The hook SHALL perform atomic updates to prevent data corruption.

#### Scenario: Concurrent modifications
- **WHEN** multiple Write/Edit operations occur rapidly
- **THEN** each hook invocation reads the current state
- **AND** performs a single atomic update
- **AND** no file paths are lost

### Requirement: Performance constraints
The hook SHALL complete quickly to avoid blocking tool execution.

#### Scenario: Normal operation
- **WHEN** the hook processes a file modification
- **THEN** the operation completes in under 100ms
- **AND** does not delay the tool response to the user
