---
status: diagnosed
trigger: "Determine which settings.json settings actually work (are read and acted upon) in the JUDOSPEC template system"
created: 2026-02-24T00:00:00Z
updated: 2026-02-24T00:00:00Z
---

## Current Focus

hypothesis: Several settings.json sections are natively consumed by Claude Code (permissions, hooks) while others are custom-read by scripts. Some dead code exists.
test: Traced every key through all .hbs files in the template resources
expecting: Classification of each key as ALIVE / READ-ONLY / DEAD / PARTIAL
next_action: Return diagnosis

## Symptoms

expected: All settings in settings.json should have code that reads and uses them
actual: Unknown - audit needed
errors: N/A
reproduction: Read settings.json template, then trace each key through scripts/hooks/commands
started: Always - this is an audit of current state

## Settings Audit Summary

### settings.json Structure (47 lines)

```
settings.json
  permissions/
    allow[]          -- 3 entries
    deny[]           -- empty
  hooks/
    PostToolUse[]    -- 1 entry (track_files.py on Write|Edit)
  workflow/
    max_concurrent   -- 3
    auto_commit      -- true
  model_tiers/
    reasoning        -- "opus"
    implementation   -- "sonnet"
    utility          -- "haiku"
  agent_tiers/
    (13 agent-to-tier mappings)
```

### Classification Table

| Setting Key | Status | Read By | Behavior Controlled |
|---|---|---|---|
| `permissions.allow` | **ALIVE (NATIVE)** | Claude Code runtime | Auto-allows listed Bash patterns without user confirmation |
| `permissions.deny` | **ALIVE (NATIVE)** | Claude Code runtime | Blocks listed patterns (currently empty, but functional) |
| `hooks.PostToolUse` | **ALIVE (NATIVE)** | Claude Code runtime | Fires `track_files.py` after Write/Edit at top-level session |
| `workflow.max_concurrent` | **ALIVE** | `update_settings.py --read`, referenced by `apply.md.hbs`, `task-protocol.md.hbs` | Limits parallel agent dispatch count in `/judospec:apply` |
| `workflow.auto_commit` | **ALIVE** | `update_settings.py --read`, referenced by `apply.md.hbs`, `archive.md.hbs` | Controls whether git commit is auto-triggered after apply/archive |
| `model_tiers.reasoning` | **ALIVE** | `resolve_tier.py sync/show` | Maps "reasoning" tier to a model name; synced to agent frontmatter via `/judospec:config` |
| `model_tiers.implementation` | **ALIVE** | `resolve_tier.py sync/show` | Maps "implementation" tier to a model name; synced to agent frontmatter |
| `model_tiers.utility` | **ALIVE** | `resolve_tier.py sync/show` | Maps "utility" tier to a model name; synced to agent frontmatter |
| `agent_tiers.*` (13 entries) | **ALIVE** | `resolve_tier.py sync/show` | Maps each agent name to a tier; used to determine which model each agent gets |

### Detailed Analysis Per Section

#### 1. `permissions` -- ALIVE (NATIVE)

**Status: ALIVE** -- This is a Claude Code native section. Claude Code itself reads `permissions.allow` and `permissions.deny` to auto-approve or block Bash commands without user prompts.

The three allow entries are actively used:
- `Bash(source ./judo.sh)` -- sourcing the judo convenience script
- `Bash(*java -jar */judo-cli.jar *)` -- running the JUDO CLI jar
- `Bash(./judo.sh *)` -- running judo.sh with any arguments

These are confirmed in use throughout the codebase (agents, commands, guards all invoke `./judo.sh` and `judo-cli.jar`).

`deny[]` is empty but structurally valid -- could be populated to block specific patterns.

#### 2. `hooks` -- ALIVE (NATIVE)

**Status: ALIVE** -- This is a Claude Code native section. The PostToolUse hook fires `track_files.py` after every Write/Edit in the top-level session.

Note: This hook only fires for the **root session** (settings.json level). Subagents define their own hooks in their `.md` frontmatter (and indeed, all 8 writing agents duplicate the `track_files.py` hook in their own frontmatter YAML). The settings.json hook covers the orchestrator/top-level Claude session.

#### 3. `workflow.max_concurrent` -- ALIVE

**Read by:**
- `update_settings.py --read` (line 97) -- extracts from `settings.workflow.max_concurrent`
- Referenced in `apply.md.hbs` (lines 49, 61, 386, 396, 511, 741) -- orchestrator reads it at Step 3 and uses it as the dispatch limit
- Referenced in `task-protocol.md.hbs` (line 26) -- documented as the concurrency cap rule
- Default value `3` in `judospec_registry.py` (line 38) -- but this `load_settings()` is **never called** (dead code in registry)

**Behavior:** Controls how many subagents the `/judospec:apply` orchestrator dispatches in parallel. Genuinely changes runtime behavior.

#### 4. `workflow.auto_commit` -- ALIVE

**Read by:**
- `update_settings.py --read` (line 98) -- extracts from `settings.workflow.auto_commit`
- Referenced in `apply.md.hbs` (lines 49, 81, 177, 786-797, 863) -- orchestrator reads it at Step 3, decides whether to spawn judo-git-manager
- Referenced in `archive.md.hbs` (lines 51, 61, 111, 117, 173) -- archive command reads it at Step 3, decides whether to commit

**Behavior:** When `false`, apply and archive commands skip git commit. When `true`, they spawn judo-git-manager. Genuinely changes runtime behavior.

#### 5. `model_tiers` -- ALIVE

**Read by:**
- `resolve_tier.py` (lines 39, 41, 91, 101) -- reads `settings.model_tiers` to map tier names to model names
- `update_settings.py --tier --model` (lines 118-122) -- writes to `settings.model_tiers` when user runs `/judospec:config tier <tier> <model>`

**Behavior:** The `resolve_tier.py sync` command rewrites the `model:` frontmatter line in every `.claude/agents/*.md` file. This directly controls which AI model each subagent uses. Called via `/judospec:config tier ...`.

#### 6. `agent_tiers` -- ALIVE

**Read by:**
- `resolve_tier.py` (lines 38, 40, 92, 96) -- reads `settings.agent_tiers` to look up which tier an agent belongs to

**Behavior:** Maps agent names to tier names (e.g., `judo-verifier` -> `reasoning` -> `opus`). Used by `resolve_tier.py` during sync to determine the correct model for each agent.

### Dead Code Found

1. **`judospec_registry.py` `load_settings()` function (lines 60-77)** -- This function is defined but **never called**. No CLI command in the registry module uses it, and no external script imports it (`from judospec_registry import load_settings` does not appear anywhere). The `DEFAULT_SETTINGS` dict (lines 36-41) is also dead. This was likely written for future use or is a leftover from a refactor.

2. **`judospec_registry.py` `_deep_merge()` function (lines 44-57)** -- Only called by the dead `load_settings()`. Also dead code.

### Documentation-Only References (Not Code)

These files reference settings but only as documentation/instructions for the orchestrator LLM:
- `AGENTS.md.hbs` (line 289) -- describes settings.json purpose
- `help.md.hbs` (lines 176, 213) -- describes auto_commit in help text
- `task-protocol.md.hbs` (lines 26-32) -- documents the settings read pattern

These are not "dead" -- they are the LLM instructions that tell the orchestrator HOW to read settings. They are the "code" in the sense that they drive LLM behavior.

## Evidence

- timestamp: 2026-02-24
  checked: settings.json.hbs structure
  found: 5 top-level sections with 6 distinct behavioral keys + 13 agent_tiers entries
  implication: Need to trace all keys

- timestamp: 2026-02-24
  checked: All .hbs files for each setting key
  found: Every key has active consumers (native or script-based)
  implication: No top-level settings are fully dead

- timestamp: 2026-02-24
  checked: judospec_registry.py for load_settings() callers
  found: load_settings() defined at line 60 but never called anywhere - no import, no internal call
  implication: Dead code in registry module (load_settings + _deep_merge + DEFAULT_SETTINGS)

## Resolution

root_cause: All settings.json keys are ALIVE -- no dead settings exist at the settings.json level. However, `judospec_registry.py` contains dead code (load_settings, _deep_merge, DEFAULT_SETTINGS) that was presumably intended to provide a centralized settings reader but is unused.

fix: N/A (diagnosis only)
verification: N/A
files_changed: []
