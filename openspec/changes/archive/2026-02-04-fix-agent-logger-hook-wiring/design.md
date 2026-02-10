## Context

Claude Code hooks are registered in the **YAML frontmatter** of agent (`.claude/agents/*.md`) and command (`.claude/commands/**/*.md`) files. The hooks section follows this pattern:

```yaml
hooks:
  <HookType>:
    - matcher: <ToolName|"*">
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/<path>/<hook>.py"
```

**Current state:**
- Guard hooks (PreToolUse:Write) are correctly registered in researcher agents
- Mermaid hooks (Pre/PostToolUse:Bash) are registered in some agents
- Logging and decision hooks exist but are NOT registered in agent frontmatter
- `command-summary.py` exists but is incomplete (lacks file/finding tracking); commands use Step 11 instead

## Goals / Non-Goals

**Goals:**
- Wire `agent-logger.py` as PostToolUse hook for tool use logging in researcher agents
- Wire `format-agent-decision.py` as SubagentStop hook for researcher XML output

**Non-Goals:**
- Modifying hook scripts themselves (they're already complete)
- Adding hooks to settings.json (that's not how Claude Code works)
- Changing guard hook behavior (already working correctly)
- Wiring `command-summary.py` (incomplete; commands have accurate Step 11 summaries)

## Decisions

### Decision 1: Which agents get logging hooks?

**Choice:** Add `PostToolUse` logging to **researcher agents only** (model, backend, frontend).

**Rationale:**
- Researchers are spawned by commands and their activity should be tracked
- Developer/deployment agents are interactive and logging every tool use would be noisy
- Can extend to other agents later if needed

**Alternatives considered:**
- All agents: Too noisy, generates excessive logs
- No agents: Defeats the purpose of agent-logger.py

### Decision 2: SubagentStop for researcher XML output

**Choice:** Add `SubagentStop` hook for `format-agent-decision.py` to **researcher agents**.

**Rationale:**
- Researchers output `<agent_result>` XML that the orchestrator parses
- The hook standardizes the XML format
- Only researchers use this pattern currently

### Decision 3: Matcher pattern for logging

**Choice:** Use `matcher: "*"` to log all tool uses.

**Rationale:**
- We want comprehensive logging of researcher activity
- Filtering can be done by log level in settings.json

**Frontmatter pattern to add to each researcher agent:**
```yaml
hooks:
  PreToolUse:
    - matcher: Write
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/guards/<domain>-researcher-guard.py"
  PostToolUse:
    - matcher: "*"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/logging/agent-logger.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"
```

## Risks / Trade-offs

**Risk:** Logging all tool uses may slow down agent execution slightly.
→ **Mitigation:** The hook is non-blocking and logs asynchronously.

**Risk:** SubagentStop hook may interfere with existing agent output.
→ **Mitigation:** The hook writes to stderr, not stdout, so it doesn't affect agent results.

**Trade-off:** Only researchers get logging initially.
→ **Acceptable:** Can extend to other agents if monitoring is needed.
