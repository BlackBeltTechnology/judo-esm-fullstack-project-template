## ADDED Requirements

### Requirement: Resume command definition
The system SHALL provide a `/judospec:resume` skill command that restores session state via Clone & Hydrate pattern.

#### Scenario: Command invocation
- **WHEN** user runs `/judospec:resume`
- **THEN** the system displays a menu of active changes from the registry
- **AND** waits for user selection

### Requirement: Change selection menu
The resume command SHALL display a selection menu showing all active changes with metadata.

#### Scenario: Multiple active changes
- **WHEN** the registry contains multiple changes with status='active'
- **THEN** the menu lists each change with: change_id, files_touched count, last_updated
- **AND** changes are sorted by last_updated descending (most recent first)

#### Scenario: No active changes
- **WHEN** the registry contains no changes with status='active'
- **THEN** the system displays "No active changes to resume"
- **AND** does not proceed with hydration

### Requirement: Task hydration via Clone & Hydrate
The resume command SHALL restore tasks by reading old session state and replaying via TaskCreate/TaskUpdate.

#### Scenario: Successful task hydration
- **WHEN** user selects a change to resume
- **THEN** the system fetches tasks from the old session via get_tasks.py
- **AND** creates new tasks using TaskCreate for each fetched task
- **AND** preserves task status (pending, in_progress, completed)

#### Scenario: Large task list optimization
- **WHEN** the fetched task list exceeds 15 items
- **THEN** the system hydrates only `pending` and `in_progress` tasks individually
- **AND** collapses all `completed` tasks into a single summary task
- **AND** the summary task subject is "Restored N completed tasks from previous session"
- **AND** the summary task description lists the original task subjects

#### Scenario: Task list within threshold
- **WHEN** the fetched task list contains 15 or fewer items
- **THEN** all tasks are hydrated individually regardless of status

### Requirement: Task ID remapping
The resume command SHALL maintain an ID mapping table to translate old task IDs to new task IDs.

#### Scenario: Dependency translation
- **WHEN** an old task has blockedBy dependencies
- **THEN** the system translates old IDs to new IDs using the mapping table
- **AND** calls TaskUpdate with addBlockedBy using the new IDs

#### Scenario: Missing dependency in mapping
- **WHEN** a blockedBy reference points to an ID not in the mapping table
- **THEN** the system logs a warning
- **AND** skips that dependency (does not fail the entire hydration)

### Requirement: Phase context restoration
The resume command SHALL restore workflow context by injecting phase information and visual context into the session.

#### Scenario: Phase context injection
- **WHEN** task hydration completes
- **THEN** the system injects a context message describing the active_phase
- **AND** includes the last_command that was running
- **AND** includes paths to VISUAL_CHANGELOG.md and PHASE_SUMMARY.md if they exist
- **AND** instructs the AI to resume as if the command was just issued

#### Scenario: Visual changelog path injection
- **WHEN** the registry contains a non-null `visual_changelog_path` for the change
- **THEN** the context message includes the path to the visual changelog
- **AND** suggests reviewing the changelog for context on previous CLI queries

#### Scenario: Phase summary path injection
- **WHEN** the registry contains a non-null `phase_summary_path` for the change
- **THEN** the context message includes the path to the phase summary
- **AND** notes this shows the model state at last phase completion

#### Scenario: No visual artifacts exist
- **WHEN** both `visual_changelog_path` and `phase_summary_path` are null
- **THEN** the context injection proceeds without visual artifact references
- **AND** only task and phase information is injected

### Requirement: Visual artifact summary in resume
The resume command SHALL include a summary section for available visual artifacts.

#### Scenario: Both artifacts available
- **WHEN** both visual_changelog_path and phase_summary_path are populated
- **THEN** the resume context includes a "Visual Context Available" section listing both paths
- **AND** provides brief descriptions of what each file contains

#### Scenario: Only changelog available
- **WHEN** only visual_changelog_path is populated
- **THEN** the section lists only the changelog path
- **AND** notes that no phase summary exists yet

#### Scenario: Only summary available
- **WHEN** only phase_summary_path is populated
- **THEN** the section lists only the summary path
- **AND** notes that no visual changelog exists yet

### Requirement: Artifact existence verification
The resume command SHALL verify that referenced artifact files exist on disk.

#### Scenario: File exists
- **WHEN** the registry path points to an existing file
- **THEN** the path is included in the resume context

#### Scenario: File missing but path set
- **WHEN** the registry path is non-null but the file does not exist
- **THEN** the path is omitted from resume context
- **AND** no error is raised (silent skip)

### Requirement: Strict sandbox constraints
The resume command SHALL operate under strict tool constraints to prevent accidental modifications.

#### Scenario: Allowed tools
- **WHEN** the resume command executes
- **THEN** only TaskCreate, TaskUpdate, and Bash (for get_tasks.py only) are permitted

#### Scenario: Blocked tools
- **WHEN** the resume command attempts to use Write, Edit, Read, or Task (subagents)
- **THEN** the operation is blocked
- **AND** an error message is displayed

### Requirement: Orphaned session handling
The resume command SHALL handle orphaned registry entries gracefully.

#### Scenario: Session data not found
- **WHEN** get_tasks.py returns session_not_found error
- **THEN** the system displays "Session data no longer available"
- **AND** offers to remove the orphaned entry from the registry

#### Scenario: User confirms orphan cleanup
- **WHEN** user confirms removal of orphaned entry
- **THEN** the registry record is deleted
- **AND** the change is removed from future resume menus
