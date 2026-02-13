## Why

The current hook implementation doesn't align with the **Infinite Orchestrator Loop** goal documented in `@/home/botond/Desktop/judospec/judospec/README.md#goal-infinite-orchestrator-loop`. The orchestrator cannot parse agent results because:

1. `format-agent-decision.py` outputs XML to **stderr** instead of stdout - orchestrators can't capture it
2. `agent-logger.py` uses wrong session file pattern (`chat_*.jsonl` vs `*.jsonl`) - creates new log per tool use
3. Agents output text summaries instead of `<agent_result>` XML - contradicts xml-rule.md

These issues break the minimal orchestrator pattern where orchestrators should only parse structured XML and delegate via `@file.md` references.

## What Changes

- **Fix `format-agent-decision.py`**: Output XML to **stdout** instead of stderr so orchestrators can capture and parse it
- **Fix `agent-logger.py`**: Correct session file glob pattern from `chat_*.jsonl` to `*.jsonl` to match Claude Code's actual naming
- **Clarify agent XML output responsibility**: Agents themselves should output `<agent_result>` XML (not rely solely on hooks) - update researcher agent instructions to include XML output requirement

## Capabilities

### New Capabilities

_None - this change fixes existing capabilities to work correctly._

### Modified Capabilities

- `agent-decision-hooks`: Change output from stderr to stdout for orchestrator parsing
- `agent-logging-hooks`: Fix session file discovery pattern to match Claude Code naming convention
- `xml-delegation-rule`: Clarify that agents MUST output XML themselves, hooks are supplementary

## Impact

**Files affected:**
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/decisions/format-agent-decision.py.hbs` - Change `file=sys.stderr` to `file=sys.stdout`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/logging/agent-logger.py.hbs` - Fix glob pattern
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-*-researcher.md.hbs` - Reinforce XML output requirement in agent instructions
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs` - Clarify agent responsibility

**Behavioral changes:**
- Orchestrators will now be able to capture `<agent_result>` XML from agent stdout
- Log files will properly append to session-based files instead of creating new files per tool use

**No breaking changes** - These are bug fixes that make the system work as documented.
