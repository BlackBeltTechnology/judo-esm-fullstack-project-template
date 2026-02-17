## Why

The hook infrastructure has been built (hook scripts exist) but the hooks are not registered in agent/command **frontmatter**. In Claude Code, hooks are registered in the YAML frontmatter of `.md` files, NOT in settings.json.

Current state:
1. **Guard hooks ARE correctly wired** - researchers have `PreToolUse:Write` hooks in their frontmatter
2. **Mermaid hooks ARE wired** - some agents have `Pre/PostToolUse:Bash` for diagram rendering
3. **agent-logger.py NOT wired** - exists but no agent registers it as `PostToolUse`
4. **format-agent-decision.py NOT wired** - exists but no agent registers it as `SubagentStop`
5. **command-summary.py** - exists but is incomplete (cannot track files/findings); commands use Step 11 instead which has accurate context

## What Changes

Add hook registrations to agent frontmatter:

- **Add `PostToolUse` hook** for `agent-logger.py` to researcher agents for tool use logging
- **Add `SubagentStop` hook** for `format-agent-decision.py` to researcher agents (so their completion is formatted as XML)

**Out of scope:**
- `command-summary.py` Stop hook - the hook is incomplete and commands already have accurate Step 11 summaries

## Capabilities

### New Capabilities

_None - this change wires existing capabilities together._

### Modified Capabilities

- `agent-logging-hooks`: The hook script exists but needs to be registered in agent frontmatter
- `agent-decision-hooks`: The hook script exists but needs to be registered in agent frontmatter

## Impact

**Files affected:**
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs`

**No breaking changes** - This adds missing frontmatter configuration.

**Dependencies:** None - uses existing hook scripts.
