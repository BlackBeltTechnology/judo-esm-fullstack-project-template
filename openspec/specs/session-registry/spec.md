## ADDED Requirements

### Requirement: Registry database location
The registry database SHALL be stored at `~/.claude/judospec/state/registry.db`.

#### Scenario: First access creates directory structure
- **WHEN** any script accesses the registry for the first time
- **THEN** the directory `~/.claude/judospec/state/` is created if it doesn't exist
- **AND** the `registry.db` SQLite database is initialized

### Requirement: Registry schema
The registry SHALL store change records with the following columns:
- `change_id` (TEXT, PRIMARY KEY): Human-readable identifier (e.g., "feature-login")
- `session_uuid` (TEXT, NOT NULL): Claude Code session UUID
- `native_log_dir` (TEXT): Path to Claude Code's native log directory
- `files_touched` (TEXT, DEFAULT '[]'): JSON array of modified file paths
- `active_phase` (TEXT, DEFAULT 'idle'): Current workflow phase
- `last_command` (TEXT): Full command string that was running
- `status` (TEXT, DEFAULT 'active'): Change lifecycle status
- `visual_changelog_path` (TEXT): Path to VISUAL_CHANGELOG.md file
- `phase_summary_path` (TEXT): Path to PHASE_SUMMARY.md file
- `last_updated` (DATETIME): Timestamp of last modification

#### Scenario: Schema creation on first access
- **WHEN** the registry database is initialized
- **THEN** the `changes` table is created with all required columns
- **AND** the operation is idempotent (safe to run multiple times)

#### Scenario: Schema migration for new columns
- **WHEN** an existing registry.db lacks new columns (visual_changelog_path, phase_summary_path)
- **THEN** the script adds the missing columns via ALTER TABLE
- **AND** existing data is preserved

### Requirement: Self-healing initialization
All scripts accessing the registry SHALL include self-healing initialization that creates the database and schema if they don't exist.

#### Scenario: Missing database file
- **WHEN** a script attempts to access `registry.db` and the file doesn't exist
- **THEN** the script creates the file and initializes the schema
- **AND** continues with the intended operation

#### Scenario: Missing parent directory
- **WHEN** `~/.claude/judospec/state/` doesn't exist
- **THEN** the script creates the full directory path
- **AND** then creates the database file

### Requirement: Concurrent write handling
The registry SHALL handle concurrent write attempts from parallel subagents gracefully.

#### Scenario: Concurrent write attempts
- **WHEN** a script encounters `sqlite3.OperationalError: database is locked`
- **THEN** it performs an exponential backoff retry loop (up to 5 attempts)
- **AND** only fails if the database remains locked after all retries

#### Scenario: Retry timing
- **WHEN** a database lock retry is needed
- **THEN** the script waits 50ms, 100ms, 200ms, 400ms, 800ms between attempts
- **AND** logs each retry attempt for debugging

#### Scenario: Final retry failure
- **WHEN** all 5 retry attempts fail due to database lock
- **THEN** the script logs an error with context
- **AND** exits gracefully without crashing the parent process

### Requirement: Unique change IDs
The registry SHALL enforce unique change IDs across all records.

#### Scenario: Duplicate change ID rejected
- **WHEN** an insert attempts to use an existing change_id
- **THEN** the operation fails with a constraint violation
- **AND** existing data is not modified

#### Scenario: Update existing change
- **WHEN** a change needs to be updated (same change_id, new session)
- **THEN** the record is updated via INSERT OR REPLACE
- **AND** the `last_updated` timestamp is refreshed

## MODIFIED Requirements

### Requirement: Change status lifecycle
The registry SHALL support the following status values: `active`, `archived`. The registry-indexer hook SHALL automatically set `status='archived'` for the archive command.

#### Scenario: New change defaults to active
- **WHEN** a new change record is inserted
- **THEN** its status defaults to `active`

#### Scenario: Archive command updates status via registry-indexer
- **WHEN** the `/judospec:archive` command completes
- **THEN** the registry-indexer hook detects the command pattern
- **AND** the hook sets `status='archived'` in addition to `active_phase='archived'`
- **AND** the `last_updated` timestamp is refreshed

#### Scenario: Archive command has Stop hook
- **WHEN** the `/judospec:archive` command is defined
- **THEN** it SHALL have a Stop hook that calls `archive-change.py`
- **AND** the hook updates `status='archived'` in the registry
- **AND** the command file has NO body content (frontmatter only)

### Requirement: Archive command is frontmatter-only
The `/judospec:archive` command SHALL consist entirely of frontmatter with a Stop hook. No body content.

#### Scenario: Archive command structure
- **WHEN** the archive.md.hbs file is generated
- **THEN** it SHALL contain ONLY YAML frontmatter
- **AND** the frontmatter SHALL include a Stop hook
- **AND** there SHALL be no orchestrator instructions or body content

#### Scenario: Archive hook implementation
- **WHEN** the archive Stop hook fires
- **THEN** it SHALL call `archive-change.py`
- **AND** the script SHALL update registry with `status='archived'`, `active_phase='archived'`

### Requirement: Apply command is frontmatter-only
The `/judospec:apply` command SHALL consist entirely of frontmatter with a Stop hook. No body content.

#### Scenario: Apply command structure
- **WHEN** the apply.md.hbs file is generated
- **THEN** it SHALL contain ONLY YAML frontmatter
- **AND** the frontmatter SHALL include a Stop hook
- **AND** there SHALL be no orchestrator instructions or body content

#### Scenario: Apply hook implementation
- **WHEN** the apply Stop hook fires
- **THEN** it SHALL call `phase-complete.py`
- **AND** the script SHALL update registry `active_phase` to 'apply-complete'
