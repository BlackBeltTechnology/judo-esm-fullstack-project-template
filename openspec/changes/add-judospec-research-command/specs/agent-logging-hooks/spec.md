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
- **THEN** the log file name SHALL include the session ID for grouping

### Requirement: Session ID grouping
The hook SHALL group log entries by session ID for correlation.

#### Scenario: Session ID included in log path
- **WHEN** an agent session is active with session ID `abc123`
- **THEN** the log file SHALL be named `.claude/logs/session-abc123.jsonl`
- **THEN** all tool uses within that session SHALL be appended to the same file

### Requirement: Structured log format
The hook SHALL write log entries in a machine-readable format.

#### Scenario: Log entry format is JSON Lines
- **WHEN** a tool use is logged
- **THEN** each entry SHALL be a single JSON object on one line (JSONL format)
- **THEN** the entry SHALL include: timestamp, agent_name, tool_name, tool_args, tool_result_summary

### Requirement: Log rotation considerations
The hook SHALL handle log file size gracefully.

#### Scenario: Large results are truncated in logs
- **WHEN** a tool result exceeds 1000 characters
- **THEN** the logged result_summary SHALL be truncated with "..." indicator
- **THEN** the full result SHALL NOT be logged to prevent log bloat

### Requirement: Non-blocking execution
The hook SHALL not slow down agent execution.

#### Scenario: Logging failures are silent
- **WHEN** the hook fails to write to the log file (permissions, disk full)
- **THEN** the hook SHALL exit with status 0 to not block the agent
- **THEN** the failure SHALL be logged to stderr if possible
