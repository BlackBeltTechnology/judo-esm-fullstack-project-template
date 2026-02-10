## ADDED Requirements

### Requirement: Script location and invocation
The task fetcher script SHALL be located at `.claude/scripts/get_tasks.py` and invoked via command line.

#### Scenario: Script invocation
- **WHEN** the script is invoked with `python get_tasks.py --change <change_id>`
- **THEN** the script looks up the session_uuid in the registry
- **AND** fetches tasks from native Claude storage

### Requirement: Session UUID lookup
The script SHALL look up the session UUID from the registry using the change_id.

#### Scenario: Change found in registry
- **WHEN** the change_id exists in registry.db
- **THEN** the script retrieves the session_uuid
- **AND** proceeds to fetch tasks

#### Scenario: Change not found in registry
- **WHEN** the change_id doesn't exist in registry.db
- **THEN** the script outputs `{"error": "change_not_found", "change_id": "<id>"}`
- **AND** exits with code 1

### Requirement: Native task storage parsing
The script SHALL parse Claude Code's native task storage at `~/.claude/tasks/<session_uuid>/`.

#### Scenario: Tasks found
- **WHEN** the session directory exists and contains task JSON files
- **THEN** the script parses each `*.json` file
- **AND** extracts: id, subject, description, status, blockedBy

#### Scenario: Session directory missing
- **WHEN** the session directory doesn't exist
- **THEN** the script outputs `{"error": "session_not_found", "change_id": "<id>", "action": "offer_cleanup"}`
- **AND** exits with code 1

### Requirement: Output format
The script SHALL output a standardized JSON array of tasks.

#### Scenario: Successful fetch
- **WHEN** tasks are successfully parsed
- **THEN** the script outputs a JSON object with `tasks` array
- **AND** each task contains: `id`, `subject`, `description`, `status`, `blockedBy`

#### Scenario: Output structure
- **WHEN** the script completes successfully
- **THEN** the output is valid JSON matching:
```json
{
  "tasks": [
    {
      "id": "string",
      "subject": "string",
      "description": "string",
      "status": "pending|in_progress|completed",
      "blockedBy": ["string"]
    }
  ],
  "metadata": {
    "session_uuid": "string",
    "task_count": number,
    "fetched_at": "ISO8601 timestamp"
  }
}
```

### Requirement: Defensive parsing
The script SHALL handle variations in native storage format gracefully.

#### Scenario: Missing optional fields
- **WHEN** a task JSON is missing optional fields (description, blockedBy)
- **THEN** the script uses default values (empty string, empty array)
- **AND** continues processing

#### Scenario: Malformed JSON file
- **WHEN** a task file contains invalid JSON
- **THEN** the script logs a warning
- **AND** skips that file
- **AND** continues processing other files

### Requirement: Task ordering
The script SHALL preserve task creation order for proper hydration.

#### Scenario: Tasks sorted by creation
- **WHEN** multiple tasks are fetched
- **THEN** the output array is sorted by original creation order
- **AND** parent tasks appear before dependent tasks

### Requirement: Error reporting
The script SHALL provide actionable error messages.

#### Scenario: Registry connection failure
- **WHEN** the script cannot connect to registry.db
- **THEN** the script outputs `{"error": "registry_unavailable", "message": "<details>"}`

#### Scenario: Permission denied
- **WHEN** the script cannot read native task storage
- **THEN** the script outputs `{"error": "permission_denied", "path": "<path>"}`
