## Why

Currently, JUDOSPEC workflows lack runtime configuration. Users cannot control supervision level, iteration limits, logging, or parallel execution. Logging configuration is incorrectly placed in state.md instead of a proper configuration file. There's no safety mechanism for infinite loops or resource capping.

## What Changes

- Add comprehensive `settings.json` configuration file with structured sections:
  - `workflow`: supervision_level, max_iterations, stop_on_critical_error
  - `agents`: default_timeout, max_concurrent
  - `logging`: level, directory (moved from state.md)
  - `integration`: version_control.auto_commit
- Use per-session log files: `judospec/.logs/<agent-name>-<session-id>.log`
- Pass session ID via `--session-id ${CLAUDE_SESSION_ID}` command-line argument
- Document the `SubagentStop` hook pattern for commands
- Document settings schema and behavior in `xml-rules.md`

## Capabilities

### New Capabilities

- `workflow-settings-config`: Comprehensive configuration file (`.claude/settings.json`). Controls workflow behavior (supervision levels 0-3, iteration limits), agent resources (timeouts, concurrency), logging (level, directory with per-session files using `${CLAUDE_SESSION_ID}`), and integration (auto-commit). SubagentStop hooks read this file to determine behavior. Includes safety mechanisms like max_iterations to prevent infinite loops.

### Modified Capabilities

(None - this change documents the pattern and creates the settings structure)

## Impact

- **New file**: `.claude/settings.json` with structured configuration
- **Moved config**: Logging settings move from state.md to settings.json
- **Log files**: Per-session naming `judospec/.logs/<agent>-<session-id>.log`
- **Session ID**: Passed via `--session-id ${CLAUDE_SESSION_ID}` to hooks
- **Hook pattern**: Commands use `SubagentStop` hook with `agent_type` routing
- **Safety**: max_iterations prevents infinite loops, default_timeout prevents hung agents
- **Documentation**: `xml-rules.md` documents complete schema
- **Scope**: This implementation creates settings structure and documentation; full hook implementation is future work
