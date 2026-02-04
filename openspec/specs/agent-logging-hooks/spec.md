## ADDED Requirements

### Requirement: PostToolUse hook registration
The `agent-logger.py` hook SHALL be registered as a PostToolUse hook for all JUDOSPEC agents.

#### Scenario: Hook is registered correctly
- **WHEN** any JUDOSPEC agent completes a tool call
- **THEN** the `agent-logger.py` hook SHALL be invoked after tool execution
- **THEN** the hook SHALL receive tool name, arguments, and result as input

### Requirement: Log file location
The hook SHALL write logs to a standardized location within the project.

#### Scenario: Logs written to correct directory
- **WHEN** the hook captures a tool use event
- **THEN** the log entry SHALL be written to `.claude/logs/` directory

### Requirement: Human-readable log file naming
The hook SHALL name log files based on the first user message of the session, making logs searchable.

#### Scenario: Log file named from first message
- **WHEN** an agent session starts with first user message "Add customer entity with validation"
- **THEN** the log file SHALL be named `.claude/logs/session-add-customer-entity-with-validation.md` (trimmed and slugified)
- **THEN** all tool uses within that session SHALL be appended to the same file

#### Scenario: Long first message is truncated
- **WHEN** the first user message exceeds 50 characters
- **THEN** the log filename SHALL be truncated to approximately 50 characters
- **THEN** truncation SHALL occur at word boundaries when possible

#### Scenario: Special characters removed from filename
- **WHEN** the first user message contains special characters or spaces
- **THEN** the hook SHALL convert to lowercase
- **THEN** the hook SHALL replace spaces with hyphens
- **THEN** the hook SHALL remove characters that are not alphanumeric or hyphens

### Requirement: Session file discovery
The hook SHALL discover the first user message from Claude Code's session storage.

#### Scenario: Find session from Claude Code storage
- **WHEN** the hook needs to determine the log filename
- **THEN** it SHALL look for session files in `~/.claude/projects/<mangled-project-path>/`
- **THEN** the mangled path converts `/path/to/project` to `-path-to-project`
- **THEN** session files matching `*.jsonl` pattern SHALL be discovered (not limited to `chat_*.jsonl`)

#### Scenario: Session file glob pattern
- **WHEN** the hook searches for session files
- **THEN** it SHALL use glob pattern `*.jsonl` instead of `chat_*.jsonl`
- **THEN** this ensures compatibility with Claude Code's evolving session file naming conventions
- **THEN** the most recently modified matching file SHALL be selected

#### Scenario: Parse first user message from session
- **WHEN** the hook reads the session JSONL file
- **THEN** it SHALL find the first line with `"role": "user"`
- **THEN** it SHALL extract the text content from that message
- **THEN** it SHALL use this text to generate the log filename

#### Scenario: Fallback when session not found
- **WHEN** the hook cannot find or parse the session file
- **THEN** it SHALL fallback to `session-unknown-<timestamp>.md`
- **THEN** logging SHALL continue without blocking the agent

### Requirement: Markdown log format
The hook SHALL write log entries in a human-readable markdown format following JUDOSPEC standards.

#### Scenario: Session header format
- **WHEN** a new session starts (first tool use logged)
- **THEN** the log file SHALL begin with a session header block:
```
================================================================================
SESSION: <session-uuid>
STARTED: <ISO-8601-timestamp>
================================================================================
PROMPT:
<full prompt content or first user message>
--------------------------------------------------------------------------------
```

#### Scenario: Tool call entry format
- **WHEN** a tool use is logged
- **THEN** the entry SHALL use this format:
```
[<ISO-8601-timestamp>] TOOL: <tool-name>
INPUT: <tool-arguments>
OUTPUT:
<tool-result>
--------------------------------------------------------------------------------
```
- **THEN** the timestamp SHALL be ISO 8601 format (e.g., `2026-01-22T14:32:16`)
- **THEN** each entry SHALL be separated by a line of dashes (`--------------------------------------------------------------------------------`)

#### Scenario: Session footer format
- **WHEN** a session ends (Stop event or session completion)
- **THEN** the log file SHALL end with a session footer block:
```
================================================================================
SESSION: <session-uuid>
ENDED: <ISO-8601-timestamp>
STATUS: <complete|error|interrupted>
================================================================================
```

#### Scenario: Verbose output includes agent name
- **WHEN** logging in verbose mode
- **THEN** the session header SHALL include the agent name
- **THEN** format: `AGENT: <agent-name>` line after SESSION line

### Requirement: Log size management
The hook SHALL handle log file size gracefully.

#### Scenario: Large results are truncated in logs
- **WHEN** a tool result exceeds 2000 characters
- **THEN** the logged OUTPUT SHALL be truncated with `... [truncated, 2000/N chars shown]` indicator
- **THEN** this prevents log bloat while preserving useful context

#### Scenario: Large inputs are truncated in logs
- **WHEN** a tool input exceeds 500 characters
- **THEN** the logged INPUT SHALL be truncated with `... [truncated]` indicator

### Requirement: Non-blocking execution
The hook SHALL not slow down agent execution.

#### Scenario: Logging failures are silent
- **WHEN** the hook fails to write to the log file (permissions, disk full)
- **THEN** the hook SHALL exit with status 0 to not block the agent
- **THEN** the failure SHALL be logged to stderr if possible

### Requirement: Filename caching in state.md
The hook SHALL cache the computed log filename in `judospec/state.md` to support session resumption and parallel sessions.

#### Scenario: Cache filename for session duration
- **WHEN** the hook computes the log filename on first invocation
- **THEN** it SHALL write the filename to `judospec/state.md` under a `## Active Log Sessions` section
- **THEN** the entry SHALL map session ID to log filename
- **THEN** subsequent invocations SHALL look up the cached filename by session ID
- **THEN** this minimizes overhead from repeated session file parsing

#### Scenario: Multiple parallel sessions
- **WHEN** multiple Claude Code sessions run concurrently in the same project
- **THEN** each session SHALL have its own entry in the `## Active Log Sessions` section
- **THEN** entries SHALL be keyed by the unique session UUID
- **THEN** each session SHALL write to its own log file without conflicts

#### Scenario: Session resumption after restart
- **WHEN** a Claude Code session is closed and later reopened
- **THEN** the hook SHALL read `judospec/state.md` to find the existing log filename for that session ID
- **THEN** new log entries SHALL be appended to the existing log file
- **THEN** no duplicate log files SHALL be created for resumed sessions

#### Scenario: state.md entry format
- **WHEN** the hook writes to `judospec/state.md`
- **THEN** entries SHALL use the format: `| <session-uuid> | <log-filename> | <first-message-preview> |`
- **THEN** the section SHALL be a markdown table for human readability
- **THEN** the first-message-preview SHALL be truncated to 30 characters

#### Scenario: Cleanup of stale sessions
- **WHEN** the hook reads `judospec/state.md` and finds entries older than 7 days
- **THEN** those entries MAY be removed to prevent unbounded growth
- **THEN** the associated log files SHALL NOT be deleted (only the state.md entries)

### Requirement: Verbose command summary output
Commands SHALL display a formatted summary at completion following JUDOSPEC standards.

#### Scenario: Command summary format on Stop event
- **WHEN** a JUDOSPEC command completes (Stop event)
- **THEN** it SHALL display a summary in this format:
```
============================================================
JudoSpec Command Summary
============================================================

What happened:
  <command-specific message>
  <output file locations>

Files changed:
  + <newly_created_file>
  ~ <modified_file>
  - <deleted_file>

Logs:
  <log-file-path>

Current state:
  Phase: <phase-name>
  Change: <change-id>

Next steps:
  <phase-aware guidance>
  <decision point with options>

Completed at <ISO-8601-timestamp>
============================================================
```

#### Scenario: File change notation
- **WHEN** displaying files changed
- **THEN** `+` prefix indicates newly created files
- **THEN** `~` prefix indicates modified files
- **THEN** `-` prefix indicates deleted files

#### Scenario: Logs section shows active session log
- **WHEN** displaying the summary
- **THEN** the Logs section SHALL show the path to the session's log file
- **THEN** this allows users to review detailed tool execution history

### Requirement: Phase-aware next step guidance
Each command SHALL provide context-aware guidance based on the current pipeline phase.

#### Scenario: Research command next steps
- **WHEN** `/judospec:research` completes successfully
- **THEN** the summary SHALL include:
```
What happened:
  Explored codebase and gathered context for change '<id>'.
  Research findings are in judospec/changes/<id>/research.md

Next steps:
  1. Read: judospec/changes/<id>/research.md
  2. Decision: Are you satisfied with the research?
     → Yes: Run /judospec:proposal to create a frozen proposal
     → No:  Run /judospec:research '<missing topic>' to explore more
```

#### Scenario: Proposal command next steps
- **WHEN** `/judospec:proposal` completes successfully
- **THEN** the summary SHALL include:
```
What happened:
  Created frozen proposal with tasks for change '<id>'.
  Proposal is in judospec/changes/<id>/proposal.md

Next steps:
  1. Read: judospec/changes/<id>/proposal.md
  2. Decision: Is the proposal acceptable?
     → Yes: Run /judospec:apply to execute the tasks
     → No:  Run /judospec:research, then /judospec:proposal again
```

#### Scenario: Apply command next steps
- **WHEN** `/judospec:apply` completes successfully
- **THEN** the summary SHALL include:
```
What happened:
  Executed tasks from proposal for change '<id>'.
  Verification results are in judospec/changes/<id>/verification.md

Next steps:
  1. Read: judospec/changes/<id>/verification.md
  2. Decision: Did verification pass?
     → Yes: Run /judospec:archive to complete the change
     → No:  Wait for backpropagation or fix manually
```

#### Scenario: Archive command next steps with git guidance
- **WHEN** `/judospec:archive` completes successfully
- **THEN** the summary SHALL include git commit suggestions:
```
What happened:
  Archived completed change '<id>'.
  Specs merged to docs/JUDO-SPEC.md (if model changed).

Files to stage:
  model/<affected-model>.model
  docs/JUDO-SPEC.md

Recommended commands:
  git add <files>
  git commit -m "<ticket-id> <change-description>"

Next steps:
  Change complete! You can now:
  → Start a new change with /judospec:research '<new topic>'
  → Check status with /judospec:status
```

### Requirement: Status command lifecycle guidance
The `/judospec:status` command SHALL provide phase-specific guidance.

#### Scenario: Status output by phase
- **WHEN** `/judospec:status` is run
- **THEN** it SHALL display phase-specific next step guidance:

| Phase | Next Step Message |
|-------|-------------------|
| idle | "No active change. Run /judospec:research '<topic>' to start." |
| research | "Read research.md, then run /judospec:proposal" |
| proposal | "Read proposal.md, then run /judospec:apply" |
| apply | "Wait for execution or check verification.md" |
| verified | "Run /judospec:archive to complete the change" |

### Requirement: Error recovery guidance
Commands SHALL provide clear recovery steps when errors occur.

#### Scenario: Non-retryable error guidance
- **WHEN** a command fails with a non-retryable error
- **THEN** the summary SHALL include:
```
⚠️ Error: <error-description>

Recovery steps:
  1. Read: judospec/state.md for error details
  2. Fix the issue manually
  3. Run /judospec:apply to continue
```

#### Scenario: Build failure guidance
- **WHEN** `/judospec:apply` encounters a build failure
- **THEN** the summary SHALL include:
```
⚠️ Build failed

Recovery steps:
  1. Check build output above for errors
  2. Wait for backpropagation (system will attempt fix)
  3. Or fix manually and run /judospec:apply again
```

#### Scenario: Verification gap guidance
- **WHEN** verification detects gaps
- **THEN** the summary SHALL include:
```
⚠️ Verification found gaps

What happens next:
  System will attempt to fix gaps and re-run verification.
  If issues persist, manual intervention may be needed.
```

### Requirement: User question formatting
When commands need user input, they SHALL use a clear question format.

#### Scenario: Multiple choice question format
- **WHEN** an agent needs user input during execution
- **THEN** questions SHALL use this format:
```
Question 1 of N: <question-title>
══════════════════════════════════════════
<context if needed>

Options:
  [1] <option-1-description>
  [2] <option-2-description>
  [3] Need more research

Your choice: _
```
- **THEN** if user chooses "Need more research", guidance SHALL be: "Go back to /judospec:research '<relevant topic>'"
