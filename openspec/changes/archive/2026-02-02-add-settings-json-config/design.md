## Context

JUDOSPEC uses a 3-hook architecture per subagent:
- **PreToolUse** (guards): Permission enforcement before tool execution
- **PostToolUse** (loggers): Activity logging after tool execution
- **SubagentStop** (decisions): Format agent completion as XML for orchestrator

Commands can define a `SubagentStop` hook that fires when any spawned subagent finishes. The hook receives `agent_type` identifying which agent stopped.

**Hook input (stdin)**:
```json
{
  "session_id": "abc-123-xyz",
  "cwd": "/Users/me/project",
  "hook_event_name": "SubagentStop",
  "agent_type": "judo-model-researcher"
}
```

**Session ID passing**: Hooks receive session ID via command-line argument:
```yaml
PostToolUse:
  - matcher: "*"
    hooks:
      - type: command
        command: "python3 .claude/hooks/logging/agent-logger.py --session-id ${CLAUDE_SESSION_ID}"
```

## Goals / Non-Goals

**Goals:**
- Define comprehensive `settings.json` structure
- Document the `SubagentStop` hook pattern for commands
- Move logging configuration from state.md to settings.json
- Use per-session log files with `${CLAUDE_SESSION_ID}`
- Create `xml-rules.md` documentation

**Non-Goals (this implementation):**
- Implement full hook logic (future work)
- Implement all agents (scope: documentation and settings structure)

## Decisions

### Decision 1: Settings file location

**Choice**: `.claude/settings.json`

### Decision 2: Settings structure (no version field)

```json
{
  "workflow": {
    "supervision_level": 1,
    "max_iterations": 20,
    "stop_on_critical_error": true
  },
  "agents": {
    "default_timeout": 300,
    "max_concurrent": 3
  },
  "logging": {
    "level": "info",
    "directory": "judospec/.logs"
  },
  "integration": {
    "version_control": {
      "auto_commit": true
    }
  }
}
```

**Rationale**: No version field needed - schema changes can be handled by checking for field existence.

### Decision 3: Settings sections explained

| Section | Key | Type | Default | Description |
|---------|-----|------|---------|-------------|
| `workflow` | `supervision_level` | int | 0 | 0=Auto, 1=Errors Only, 2=Phase boundaries, 3=Debug |
| `workflow` | `max_iterations` | int | 20 | Prevents infinite loops - critical safety |
| `workflow` | `stop_on_critical_error` | bool | true | Halt on non-retryable errors |
| `agents` | `default_timeout` | int | 300 | Seconds before agent times out |
| `agents` | `max_concurrent` | int | 3 | Max parallel agents (resource cap) |
| `logging` | `level` | string | "info" | Log level: debug, info, warn, error |
| `logging` | `directory` | string | "judospec/.logs" | Directory for log files |
| `integration` | `version_control.auto_commit` | bool | true | Auto-commit to prevent work loss |

### Decision 4: Supervision levels

| Level | Name | Behavior |
|-------|------|----------|
| **0** | Auto | Don't stop - fully automated workflow |
| **1** | Errors Only | Stop on critical errors only |
| **2** | Phase Boundaries | Stop at phase transitions (research → proposal → apply) |
| **3** | Debug | Pause at every agent completion |

### Decision 5: Per-session logging with ${CLAUDE_SESSION_ID}

**Choice**: Log files use session ID for per-session isolation.

**Log file pattern**: `judospec/.logs/<agent-name>-<session-id>.log`

**Example**: `judospec/.logs/judo-model-researcher-abc123.log`

**How session ID is passed**:
```yaml
# In agent frontmatter
PostToolUse:
  - matcher: "*"
    hooks:
      - type: command
        command: "python3 .claude/hooks/logging/agent-logger.py --session-id ${CLAUDE_SESSION_ID}"
```

**Rationale**:
- `${CLAUDE_SESSION_ID}` is a Claude Code built-in variable
- Passed as command-line argument, not via stdin
- Prevents log collisions across parallel sessions
- Enables audit trails per execution

### Decision 6: Logging in settings, not state.md

**Choice**: Move logging configuration to settings.json.

**Rationale**:
- Configuration belongs in configuration files
- state.md is for workflow state, not config
- Logging settings are static across sessions

### Decision 7: SubagentStop hook on commands

**Choice**: Commands define `SubagentStop` hooks (not individual agents with `Stop` hooks).

**Configuration in command frontmatter**:
```yaml
---
name: judospec:research
hooks:
  SubagentStop:
    - matcher: "judo-*-researcher"
      hooks:
        - type: command
          command: "python3 .claude/hooks/decisions/format-agent-decision.py"
---
```

**Rationale**:
- `agent_type` in hook input identifies which agent stopped
- Single hook handles multiple agents with routing logic
- Command has visibility into all subagent completions

### Decision 8: Document in xml-rules.md

**Choice**: Create `xml-rules.md` documenting:
- Settings file structure and all sections
- Supervision levels and their behavior
- SubagentStop hook pattern with `agent_type`
- XML schema for `<agent_result>`
- Session ID passing pattern

## Risks / Trade-offs

**[Risk] Settings file missing** → Use sensible defaults for all values.

**[Risk] max_iterations reached** → Log warning, pause for user decision.

**[Trade-off] Per-session logs** → More files but better isolation and debugging.

**[Trade-off] Documentation only** → Full implementation is future work.
