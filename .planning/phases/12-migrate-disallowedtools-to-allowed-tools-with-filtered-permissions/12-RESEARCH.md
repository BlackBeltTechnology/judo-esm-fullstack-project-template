# Phase 12: Migrate disallowedTools to allowed-tools with filtered permissions - Research

**Researched:** 2026-02-17
**Domain:** Claude Code frontmatter permission model, agent security architecture, template generation
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Two-layer security architecture
- **Guard hooks (PreToolUse) = primary enforcement** -- bypass-proof, per-agent fine-grained filtering (Bash command whitelists, path restrictions)
- **`tools:` + `permissionMode: dontAsk` = secondary defense-in-depth** -- coarse-grained tool availability control
- Built-in Claude Code permission filtering is bypassable (GitHub issue #13371 -- command chaining `&&` and option insertion `git -C /path commit` bypass `startsWith()` matching)
- Guard hooks cannot be bypassed because they run externally, see the full command string, and validate shell structure

#### Command allowed-tools format
- Commands get a **full explicit list** of every allowed tool -- maximum clarity, no ambiguity
- Per-command Task filters: each command specifies exactly which agents it can spawn (e.g., `Task(judo-backend-developer, judo-frontend-developer, ...)`) -- this IS supported in frontmatter
- Commands get `AskUserQuestion` for user interaction (orchestrators interact with the user)
- Commands get `TaskCreate, TaskUpdate, TaskList` explicitly listed
- Format: `allowed-tools:` as YAML list (same as GSD commands use today)

#### Agent tools: format
- `tools:` is a **plain tool name allowlist** -- only tool names, no filtered expressions
- **Filtered expressions like `Bash(mvn *)` or `Read(application/app/**)` do NOT work in frontmatter** -- they are recognized but not enforced (GitHub issue #14956)
- Only `Task(agent-name)` filtering works reliably in frontmatter (documented and tested)
- Fine-grained per-agent filtering (which Bash commands, which file paths) stays in **guard hooks**
- `permissionMode: dontAsk` on every agent -- auto-deny tools not in the `tools:` list without prompting
- Drop `disallowedTools` entirely from all agents -- `tools:` + `dontAsk` replaces it

#### Agent tools: list per role
- **backend-dev**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **frontend-dev**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **model-designer**: `tools: Read, Grep, Glob, Bash, AskUserQuestion`
- **researchers** (backend/frontend/model): `tools: Read, Write, Grep, Glob, Bash, AskUserQuestion`
- **verifier**: `tools: Read, Write, Grep, Glob, Bash, AskUserQuestion`
- **git-manager**: `tools: Bash, AskUserQuestion`
- **integration-testing**: `tools: Read, Grep, Glob, Bash, AskUserQuestion`
- **e2e-testing**: `tools: Read, Grep, Glob, Bash, AskUserQuestion`
- **backpropagator**: `tools: Read, Write, Grep, Glob, AskUserQuestion`
- **proposal-writer**: `tools: Read, Write, Grep, Glob, AskUserQuestion`
- **research-summarizer**: `tools: Read, Write, Grep, Glob, AskUserQuestion`

#### AskUserQuestion access
- **ALL agents get AskUserQuestion** -- required for the supervision system in guard_common.py
- Supervision (level >= 2) redirects agents to use AskUserQuestion for approval before retrying
- If an agent doesn't have AskUserQuestion, supervision cannot function -- so it must be in every agent's tools: list

#### Guard hook simplification
- **Remove redundant checks** -- if a tool isn't in the agent's `tools:` list, remove the guard check for it
- **Keep fine-grained validation** -- Bash command whitelists, file path restrictions, .model file protection
- **Audit all redirect messages** -- every guard error message that tells the agent "use X instead" must verify X is in the agent's `tools:` list
- Guards remain as the primary bypass-proof enforcement layer
- **AskUserQuestion does NOT need guard allow-through** -- PreToolUse matchers only include tools that need guard validation (e.g., `"Read|Write|Bash|Grep"`). AskUserQuestion is never in any matcher, so it never reaches the guard. Do NOT add dead `if tool_name == "AskUserQuestion": allow_response()` code to guards.
- **PostToolUse cleanup must be per-entry, not per-section** -- only remove specific dead PostToolUse matcher entries (e.g., `"Write|Edit"` when those tools are removed), not the entire PostToolUse block if it contains other live matchers (e.g., `"Bash"` for mermaid/strip.py)

#### Skills as separate field
- `skills:` stays as a separate field for preloading knowledge/documentation -- it's a context injection mechanism, not a tool permission
- `tools:` only governs which tools the agent can call

#### Docwriter templates
- command-template.md: show `allowed-tools:` with **generic examples** (not JUDOSPEC-specific) -- keeps template reusable
- agent-template.md: show `tools:` with plain names + `permissionMode: dontAsk`, **drop disallowedTools entirely** -- no mention since deprecated
- Remove "DO NOT use tools listed in disallowedTools" from Constraints section -- frontmatter enforces permissions, agent body doesn't duplicate

### Claude's Discretion
- Exact tools: list per agent (audit agent body text + guard hooks to determine precise needs)
- Which guard checks are truly redundant vs which should stay for defense-in-depth
- Whether any agent's guard needs additional redirect message updates

### Deferred Ideas (OUT OF SCOPE)
- OpenSpec specs are no longer maintained -- no updates needed (user has moved away from OpenSpec)
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| PERM-01 | All 6 JUDOSPEC commands use `allowed-tools:` with filtered tool expressions instead of `disallowedTools` | Complete inventory of all 7 JUDOSPEC commands; 5 need migration, 2 already in new format; exact `allowed-tools` lists derived per command |
| PERM-02 | All 8+ JUDOSPEC agents use granular `tools:` declarations and remove `disallowedTools` | All 14 agents inventoried with current vs target frontmatter; `permissionMode: dontAsk` replaces blocklist; AskUserQuestion added to all |
| PERM-03 | Docwriter skill templates teach the new `allowed-tools` / filtered `tools:` format | Both docwriter templates analyzed; specific line-level changes identified |
| CLEAN-01 | Dead `judo-deployment` agent removed -- template, registration, and docs skill deleted | Full inventory: 1 agent template, 7 skill doc templates, ~14 YAML entries, 1 AGENTS.md.hbs row, agent-docs output entries |
| CLEAN-02 | Settings consumption audit -- hooks that should read settings.json actually do | Audit complete: guard_common.py reads supervision_level, lifecycle hooks use load_settings for logging; 3 dead settings identified |
| CLEAN-03 | Lifecycle hooks standardized for git-manager delegation pattern | Both lifecycle hooks already contain git-manager delegation comments and are compliant; no changes needed |
</phase_requirements>

## Summary

This phase migrates all JUDOSPEC commands and agents from the deprecated `disallowedTools` blocklist to the modern `allowed-tools:` (commands) / `tools:` + `permissionMode: dontAsk` (agents) allowlist format. The migration touches 5 command templates, 13 agent templates (plus removes 1 dead agent), up to 8 guard hook files, and 2 docwriter skill templates.

The codebase is already partially migrated: `judospec:help` and `judospec:config` already use the new format, and the two legacy commands (`judo-implement-feature`, `judo-model-documentation`) also use `allowed-tools`. The remaining 5 pipeline commands (`research`, `proposal`, `apply`, `archive`, `resume`) and all 13 active agents need conversion. Guard hooks need simplification to remove checks for tools now auto-denied by `dontAsk`, and PostToolUse hooks need dead matcher entries removed for agents that lose tools.

Three cleanup requirements (CLEAN-01/02/03) are additive: CLEAN-01 removes the dead `judo-deployment` agent across ~10 registration points, CLEAN-02 is an audit that found 3 dead settings, and CLEAN-03 is already satisfied (lifecycle hooks already use git-manager delegation pattern).

**Primary recommendation:** Execute as a systematic migration in four waves: (1) agent frontmatter migration + permissionMode, (2) command frontmatter migration, (3) guard hook simplification + PostToolUse cleanup, (4) cleanup tasks (deployment removal, docwriter updates, settings audit, AGENTS.md.hbs update).

## Standard Stack

Not applicable -- this phase modifies Markdown/YAML frontmatter in `.md.hbs` template files and Python guard hooks. No new libraries or dependencies are involved.

### Existing Reference Implementations

| File | Pattern | Use As Reference |
|------|---------|------------------|
| `.claude/commands/gsd/execute-phase.md` | `allowed-tools:` YAML list for commands | Target format for JUDOSPEC commands |
| `.claude/commands/gsd/plan-phase.md` | `allowed-tools:` with `Task` and MCP tools | Command allowed-tools with agent spawning |
| `.claude/commands/judospec/help.md.hbs` | `allowed-tools: Read, Glob, Grep` + `model: sonnet` | JUDOSPEC command already in new format |
| `.claude/commands/judospec/config.md.hbs` | No `disallowedTools` (clean, bare frontmatter) | JUDOSPEC command already in new format |

## Architecture Patterns

### Pattern 1: Command Frontmatter Migration (disallowedTools -> allowed-tools)

**What:** Replace the `disallowedTools` blocklist in command frontmatter with an explicit `allowed-tools:` allowlist.

**Current state** (5 commands: apply, research, proposal, resume, archive):
```yaml
---
disallowedTools:
  - Read
  - Write
  - Edit
---
```

**Target state** (per user decision -- full explicit list):
```yaml
---
allowed-tools:
  - Bash
  - Glob
  - Grep
  - Task(judo-backend-developer, judo-frontend-developer, ...)
  - TaskCreate
  - TaskUpdate
  - TaskList
  - TaskGet
  - AskUserQuestion
---
```

**Notes:**
- The specific `Task(agent1, agent2, ...)` list varies per command (research only spawns researchers + summarizer, proposal only spawns proposal-writer)
- Commands that currently block Read/Write/Edit are orchestrators that delegate file I/O to agents
- `help.md.hbs` and `config.md.hbs` are already in the new format and do not need migration

### Pattern 2: Agent Frontmatter Migration (disallowedTools -> tools: + dontAsk)

**What:** Remove `disallowedTools` from agent frontmatter, ensure `tools:` is correct, and change `permissionMode: default` to `permissionMode: dontAsk`.

**Current state** (example -- judo-verifier):
```yaml
---
tools: Read, Write, Glob, Grep, Bash
permissionMode: default
disallowedTools:
  - Edit
  - Task
---
```

**Target state:**
```yaml
---
tools: Read, Write, Grep, Glob, Bash, AskUserQuestion
permissionMode: dontAsk
---
```

### Pattern 3: Guard Hook Simplification Rule

When a tool is NOT in `tools:` and `permissionMode: dontAsk` is set, the tool is auto-denied before the guard hook fires. Therefore:

| Guard Check | Tool in tools:? | Action |
|-------------|----------------|--------|
| Fine-grained validation (Bash whitelist, Write path) | YES | **KEEP** -- guard provides path/command-level restriction |
| Blanket block ("Edit not allowed") | NO | **REMOVE** -- dontAsk already blocks it |
| .model file protection | YES (for Read/Grep) | **KEEP** -- content-level restriction |
| Supervision gating | ALL | **KEEP** -- cross-cutting concern |

**Critical user decision:** AskUserQuestion does NOT need guard allow-through. PreToolUse matchers only include tools that need guard validation. AskUserQuestion is never in any matcher, so it never reaches the guard. Do NOT add dead `if tool_name == "AskUserQuestion": allow_response()` code.

### Pattern 4: PostToolUse Cleanup (Per-Entry, Not Per-Section)

**What:** When removing a tool from an agent's `tools:` list, remove only the specific PostToolUse matcher entry that references it, not the entire PostToolUse block.

**Example:** If an agent has:
```yaml
PostToolUse:
  - matcher: "Write|Edit"
    hooks: [track_files.py]
  - matcher: "Bash"
    hooks: [strip.py]
```
And Write+Edit are removed from `tools:`, remove the first entry entirely. The `"Bash"` entry stays because Bash is still in `tools:`.

### Anti-Patterns to Avoid

- **Adding `if tool_name == "AskUserQuestion": allow_response()` to guards**: AskUserQuestion is never in any guard's PreToolUse matcher pattern, so it never reaches the guard. Adding this check is dead code. (Locked decision from CONTEXT.md.)
- **Using filtered expressions in agent `tools:`**: `Bash(mvn *)` or `Read(application/*)` are recognized but NOT enforced in frontmatter (GitHub #14956).
- **Removing entire PostToolUse blocks**: Some PostToolUse blocks have multiple matchers. Only remove the specific matcher entries for removed tools, not the whole block.
- **Changing guard behavior for kept tools**: Guards that validate Bash commands, Write paths, or .model file access must remain even after the frontmatter migration.

## Current State Inventory

### Commands with `disallowedTools` (5 to migrate)

| Command | File | Current `disallowedTools` | Hooks |
|---------|------|--------------------------|-------|
| `research` | `commands/judospec/research.md.hbs` | `Read, Write, Edit` | PreToolUse(Task): inject-change-context; Stop: register_change, phase-complete |
| `proposal` | `commands/judospec/proposal.md.hbs` | `Read, Write, Edit` | PreToolUse(Task): inject-change-context; Stop: register_change, phase-complete |
| `apply` | `commands/judospec/apply.md.hbs` | `Read, Write, Edit` | PreToolUse(Task): inject-change-context; Stop: register_change, phase-complete |
| `archive` | `commands/judospec/archive.md.hbs` | `Read, Write, Edit` | Stop: register_change, archive-change |
| `resume` | `commands/judospec/resume.md.hbs` | `Read, Write, Edit, NotebookEdit, WebFetch, WebSearch, Skill` | Stop: register_change |

### Commands already migrated (no changes needed)

| Command | File | Current Format |
|---------|------|---------------|
| `help` | `commands/judospec/help.md.hbs` | `allowed-tools: Read, Glob, Grep` + `model: sonnet` |
| `config` | `commands/judospec/config.md.hbs` | No tool restrictions (bare frontmatter) |

**Config note:** Per locked decisions, all commands should have explicit `allowed-tools`. Config needs `allowed-tools: Bash` at minimum (it runs python3 scripts).

### Target Command allowed-tools Lists

| Command | Target `allowed-tools` |
|---------|----------------------|
| `research` | `Task(judo-model-researcher, judo-backend-researcher, judo-frontend-researcher, judo-research-summarizer)`, Bash, Glob, AskUserQuestion, TaskCreate, TaskUpdate, TaskList |
| `proposal` | `Task(judo-proposal-writer)`, Bash, AskUserQuestion, TaskCreate, TaskUpdate, TaskList |
| `apply` | `Task(judo-model-designer, judo-backend-developer, judo-frontend-developer, judo-integration-testing, judo-e2e-testing, judo-verifier, judo-change-backpropagator, judo-git-manager)`, Bash, Glob, Grep, AskUserQuestion, TaskCreate, TaskUpdate, TaskList, TaskGet |
| `archive` | Bash, AskUserQuestion |
| `resume` | Bash, AskUserQuestion, TaskCreate, TaskUpdate, TaskList |
| `config` | Bash |

**Rationale for each:**
- `research` uses Glob to detect project content (Step 5), Bash for scripts, Task to spawn researchers
- `proposal` uses Bash for file existence checks, Task to spawn proposal-writer
- `apply` uses Bash for scripts/inline python, Glob/Grep for change detection, Task for all agents, TaskGet for wave loop
- `archive` uses Bash for state update script
- `resume` uses Bash for registry queries/get_tasks.py, Task tools for hydration
- `config` uses Bash for python3 tier scripts

### Agents: Complete Inventory (14 total)

| Agent | Current `tools:` | Current `disallowedTools` | Target `tools:` | Guard Hook | Action |
|-------|-----------------|--------------------------|-----------------|------------|--------|
| `judo-backend-developer` | Read, Write, Edit, Grep, Glob, Bash | (none) | Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion | None | Add AskUserQuestion, set dontAsk |
| `judo-frontend-developer` | Read, Write, Edit, Grep, Glob, Bash | (none) | Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion | None | Add AskUserQuestion, set dontAsk |
| `judo-model-designer` | Read, Grep, Glob, Bash | (none) | Read, Grep, Glob, Bash, AskUserQuestion | model-designer-guard | Add AskUserQuestion, set dontAsk, simplify guard |
| `judo-backend-researcher` | Read, Grep, Glob, Bash, Write | Edit | Read, Write, Grep, Glob, Bash, AskUserQuestion | backend-researcher-guard | Drop disallowed, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-frontend-researcher` | Read, Grep, Glob, Bash, Write | Edit | Read, Write, Grep, Glob, Bash, AskUserQuestion | frontend-researcher-guard | Drop disallowed, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-model-researcher` | Read, Grep, Glob, Bash, Write | Edit | Read, Write, Grep, Glob, Bash, AskUserQuestion | model-researcher-guard | Drop disallowed, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-verifier` | Read, Write, Glob, Grep, Bash | Edit, Task | Read, Write, Grep, Glob, Bash, AskUserQuestion | verifier-guard | Drop disallowed, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-git-manager` | Bash, AskUserQuestion | Read, Write, Edit, Grep, Glob, Task | Bash, AskUserQuestion | git-manager-guard | Drop disallowed, set dontAsk (tools unchanged) |
| `judo-integration-testing` | Read, Write, Edit, Grep, Glob, Bash | (none) | Read, Grep, Glob, Bash, AskUserQuestion | None | **Remove Write, Edit; add AskUserQuestion, set dontAsk; remove dead PostToolUse** |
| `judo-e2e-testing` | Read, Write, Edit, Grep, Glob, Bash | (none) | Read, Grep, Glob, Bash, AskUserQuestion | None | **Remove Write, Edit; add AskUserQuestion, set dontAsk; remove dead PostToolUse** |
| `judo-change-backpropagator` | Read, Write, Glob | Edit, Task, Bash | Read, Write, Grep, Glob, AskUserQuestion | backpropagator-guard | Drop disallowed, **add Grep**, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-proposal-writer` | Read, Write, Glob | Edit, Task, Bash | Read, Write, Grep, Glob, AskUserQuestion | proposal-writer-guard | Drop disallowed, **add Grep**, add AskUserQuestion, set dontAsk, simplify guard |
| `judo-research-summarizer` | Read, Write, Glob | Edit, Task | Read, Write, Grep, Glob, AskUserQuestion | None | Drop disallowed, **add Grep**, add AskUserQuestion, set dontAsk |
| `judo-deployment` | Read, Grep, Glob, Bash | (none) | **DELETE** | None | CLEAN-01 |

## Guard Hook Redundancy Audit

### backpropagator-guard.py.hbs

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| Block Edit always (line 56-59) | Edit: NO | **REMOVE** -- dontAsk blocks Edit |
| Block Bash always (line 62-64) | Bash: NO | **REMOVE** -- dontAsk blocks Bash |
| Block Task always (line 67-70) | Task: NO | **REMOVE** -- dontAsk blocks Task |
| Write path validation (proposal.md, tasks.md) | Write: YES | **KEEP** |
| .model file protection | Read: YES, Grep: YES | **KEEP** |
| Supervision gating | All tools | **KEEP** |
| **PreToolUse matcher** | `"Read\|Write\|Edit\|Bash\|Task\|Grep"` | **UPDATE** to `"Read\|Write\|Grep"` |
| **Catch-all block_response** | Blocks unknown tools | **KEEP** (defense-in-depth) |

### proposal-writer-guard.py.hbs

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| Block Edit always (line 56-59, "defense in depth - also in disallowedTools") | Edit: NO | **REMOVE** |
| Block Bash always (line 62-64, "defense in depth - also in disallowedTools") | Bash: NO | **REMOVE** |
| Block Task always (line 67-70, "defense in depth - also in disallowedTools") | Task: NO | **REMOVE** |
| Write path validation (proposal.md, tasks.md, spec.md) | Write: YES | **KEEP** |
| .model file protection | Read: YES, Grep: YES | **KEEP** |
| Supervision gating | All tools | **KEEP** |
| **PreToolUse matcher** | `"Read\|Write\|Edit\|Bash\|Task\|Grep"` | **UPDATE** to `"Read\|Write\|Grep"` |
| **Comments** | "(defense in depth - also in disallowedTools)" | **Remove** these comments with the dead code |

### model-designer-guard.py.hbs

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| Block Write/Edit always (line 67-71) | Write: NO, Edit: NO | **REMOVE** |
| .model file protection (Read, Grep) | Read: YES, Grep: YES | **KEEP** |
| Bash validation (judo-cli.jar, metacharacter rejection, .model) | Bash: YES | **KEEP** |
| Glob passthrough | Glob: YES | **KEEP** |
| Supervision gating | All tools | **KEEP** |
| **PreToolUse matcher** | `"Read\|Write\|Edit\|Grep\|Bash"` | **UPDATE** to `"Read\|Grep\|Bash"` |

### verifier-guard.py.hbs

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| Block Edit always (line 114-116) | Edit: NO | **REMOVE** |
| Write path validation (verification.md) | Write: YES | **KEEP** |
| Bash whitelist (mvn, judo_cli, ./judo.sh) | Bash: YES | **KEEP** |
| .model file protection | Read: YES, Grep: YES | **KEEP** |
| Supervision gating | All tools | **KEEP** |
| **Catch-all block_response** | Blocks unknown tools | **KEEP** |
| **PreToolUse matcher** | `"Read\|Bash\|Write\|Edit\|Grep"` | **UPDATE** to `"Read\|Bash\|Write\|Grep"` |

### backend/frontend/model-researcher-guard.py.hbs (3 guards, identical structure)

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| Block Edit always | Edit: NO | **REMOVE** |
| Write path validation (research/domain.md) | Write: YES | **KEEP** |
| Bash whitelist + .model protection | Bash: YES | **KEEP** |
| .model file protection (Read, Grep) | Read: YES, Grep: YES | **KEEP** |
| Supervision gating | All tools | **KEEP** |
| **Default allow_response()** at end | N/A | **KEEP** (no catch-all block) |
| **PreToolUse matcher** | `"Read\|Bash\|Write\|Edit\|Grep"` | **UPDATE** to `"Read\|Bash\|Write\|Grep"` |

### git-manager-guard.py.hbs

| Current Check | Tool in New tools:? | Action |
|---------------|---------------------|--------|
| AskUserQuestion passthrough | AskUserQuestion: YES | **KEEP** |
| Bash git add/commit validation | Bash: YES | **KEEP** |
| Block everything else | N/A | **KEEP** (defense-in-depth catch-all) |
| Supervision gating | All tools | **KEEP** |

**No changes needed** -- all checks are fine-grained Bash validation. The catch-all is already correct.

### Guard Redirect Message Audit

| Guard | Error Message | References Tool | Tool in agent's tools:? | Status |
|-------|-------------|----------------|--------------------------|--------|
| model-designer | "Use Bash with judo_cli commands instead" (Write/Edit block) | Bash | YES | OK (but block being removed -- message goes away) |
| backpropagator | "Use Write for append-only updates" (Edit block) | Write | YES | OK (but block being removed) |
| proposal-writer | Same Edit->Write redirect | Write | YES | OK (but block being removed) |
| guard_common (supervision) | "Use AskUserQuestion to describe..." | AskUserQuestion | Must be YES everywhere | OK after migration (all agents get AskUserQuestion) |

## PostToolUse Hook Impact Analysis

| Agent | PostToolUse Matcher | Tools in New `tools:`? | Action |
|-------|---------------------|----------------------|--------|
| `judo-backend-developer` | `"Write\|Edit"` (track_files), `"Bash"` (strip.py) | Write: YES, Edit: YES, Bash: YES | No change needed |
| `judo-frontend-developer` | `"Write\|Edit"` (track_files) | Write: YES, Edit: YES | No change needed |
| `judo-integration-testing` | `"Write\|Edit"` (track_files), `"Bash"` (strip.py) | Write: NO, Edit: NO, Bash: YES | **REMOVE** `"Write\|Edit"` entry. **KEEP** `"Bash"` entry. |
| `judo-e2e-testing` | `"Write\|Edit"` (track_files) | Write: NO, Edit: NO | **REMOVE** `"Write\|Edit"` entry entirely. No other PostToolUse entries remain. |
| `judo-verifier` | `"Write"` (track_files + validator), `"Bash"` (strip.py) | Write: YES, Bash: YES | No change needed |
| `judo-backend-researcher` | `"Write"` (researcher-validator), `"Bash"` (strip.py) | Write: YES, Bash: YES | No change needed |
| `judo-frontend-researcher` | `"Write"` (researcher-validator), `"Bash"` (strip.py) | Write: YES, Bash: YES | No change needed |
| `judo-model-researcher` | `"Write"` (researcher-validator), `"Bash"` (strip.py) | Write: YES, Bash: YES | No change needed |
| `judo-backpropagator` | `"Write"` (track_files + backpropagator-validator) | Write: YES | No change needed |
| `judo-proposal-writer` | `"Write"` (track_files + proposal-writer-validator) | Write: YES | No change needed |
| `judo-research-summarizer` | `"Write"` (track_files + summarizer-validator) | Write: YES | No change needed |
| `judo-git-manager` | None | N/A | No change needed |
| `judo-model-designer` | `"Bash"` (strip.py) | Bash: YES | No change needed |

## CLEAN-01: Remove judo-deployment Agent

The `judo-deployment` agent is dead code:
- Never dispatched by any JUDOSPEC command (grep of all commands confirmed)
- Not in `settings.json.hbs` `agent_tiers` map (already absent)
- Not referenced by `resolve_tier.py.hbs`
- Has no guard hook
- Generated unconditionally (no `conditionExpression` on its agent YAML entry)

**Files to DELETE (8 template files):**

1. `.claude/agents/judo-deployment.md.hbs` -- agent template
2. `agent-docs/deployment/README.md.hbs` -- skill SKILL.md template
3. `agent-docs/deployment/application-config.md.hbs`
4. `agent-docs/deployment/build-process.md.hbs`
5. `agent-docs/deployment/local-development.md.hbs`
6. `agent-docs/deployment/production.md.hbs`
7. `agent-docs/deployment/schema-evolution.md.hbs`
8. `agent-docs/deployment/tooling-guide.md.hbs`

**Files to EDIT:**

9. `fullstack-project.yaml` -- remove 15 registration entries:
   - Agent: `.claude/agents/judo-deployment.md` (lines ~144-147)
   - Skill SKILL.md: `.claude/skills/judo-deployment-docs/SKILL.md` (lines ~256-260)
   - 6 skill siblings: application-config, build-process, local-development, production, schema-evolution, tooling-guide (lines ~360-395)
   - 7 agent-docs output entries: agent-docs/deployment/* (lines ~717-751)
10. `AGENTS.md.hbs` -- remove `judo-deployment` row from subagent table (line ~285)

## CLEAN-02: Settings Consumption Audit

| Setting Path | Consumed By | Status |
|-------------|-------------|--------|
| `workflow.supervision_level` | `guard_common.py.hbs` (`check_supervision`), `apply.md.hbs` (Step 3) | **Active** |
| `workflow.max_iterations` | `apply.md.hbs`, `research.md.hbs`, `proposal.md.hbs`, `resume.md.hbs` (body text) | **Active** |
| `workflow.stop_on_critical_error` | No consumer found in any hook, command, or script | **Dead** |
| `agents.default_timeout` | No consumer found | **Dead** |
| `agents.max_concurrent` | `apply.md.hbs` (Step 3) | **Active** |
| `logging.level` | `phase-complete.py.hbs`, `archive-change.py.hbs`, `register_change.py.hbs` (via load_settings) | **Active** |
| `logging.directory` | No consumer found | **Dead** |
| `integration.version_control.auto_commit` | `apply.md.hbs` (Step 9) | **Active** |
| `model_tiers.*` | `resolve_tier.py.hbs` (config command) | **Active** |
| `agent_tiers.*` | `resolve_tier.py.hbs` (config command) | **Active** |

**Dead settings:** `stop_on_critical_error`, `default_timeout`, `logging.directory` are defined but never consumed. Recommendation: remove them or add "reserved for future use" comments.

## CLEAN-03: Lifecycle Hooks Git-Manager Delegation

Both `phase-complete.py.hbs` and `archive-change.py.hbs` already contain:
```python
# Git delegation handled by orchestrator command body (judo-git-manager agent)
# Auto-commit removed per WIP #14 -- hooks only update registry
```

The `/judospec:apply` command's Step 9 already delegates to `judo-git-manager` via Task. Research, proposal, and archive commands do not delegate to git-manager because:
- Research/proposal produce artifacts the user reviews before committing
- Archive is metadata-only (registry + state reset)

**Conclusion:** CLEAN-03 is already satisfied. No lifecycle hook changes needed. Mark as verified with audit note.

## Docwriter Template Changes

### command-template.md (`.claude/skills/docwriter/command-template.md`)

**Current state:** No `disallowedTools` or `allowed-tools` in frontmatter example. Only shows `name`, `description`, `argument-hint`, `disable-model-invocation`, `user-invocable`, `hooks`.

**Changes needed:**
1. Add `allowed-tools:` to the frontmatter example with generic tool names
2. Add `allowed-tools` to Optional Fields table with explanation
3. Mention `Task(agent-name)` filtering for commands that spawn agents
4. Keep examples generic (not JUDOSPEC-specific) per user decision

### agent-template.md (`.claude/skills/docwriter/agent-template.md`)

**Current state:**
- Line 22: `tools: [Read, Glob, Grep, Bash, Write]`
- Line 24: `permissionMode: default`
- Line 26: `disallowedTools: [Task, Edit]`
- Line 60: `| disallowedTools | Tools explicitly denied to this agent |` in Optional Fields table
- Line 179: `- DO NOT use tools listed in \`disallowedTools\`` in Constraints section
- Line 190: `- The \`disallowedTools\` in frontmatter and Constraints section should align` in Notes

**Changes needed:**
1. Add `AskUserQuestion` to example `tools:` list (line 22)
2. Change `permissionMode: default` to `permissionMode: dontAsk` (line 24)
3. Remove `disallowedTools: [Task, Edit]` line (line 26)
4. Remove `disallowedTools` row from Optional Fields table (line 60)
5. Remove "DO NOT use tools listed in disallowedTools" from Constraints (line 179)
6. Remove "disallowedTools in frontmatter and Constraints section should align" from Notes (line 190)
7. Add note explaining `tools:` + `permissionMode: dontAsk` as the standard pattern

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Fine-grained Bash filtering | `Bash(mvn *)` in frontmatter | Guard hooks with command whitelists | Filtered expressions don't work (GH #14956) |
| File path restrictions | `Write(path/*)` in frontmatter | Guard hooks with path suffix validation | Same GH #14956 |
| Command chaining bypass | Trust built-in permission matching | `reject_shell_metacharacters()` in guard hooks | GH #13371 bypass |
| Tool enforcement in body text | "DO NOT use X" instructions | `tools:` + `permissionMode: dontAsk` | Body text instructions can be ignored |

**Key insight:** Claude Code's frontmatter is coarse-grained by design. Fine-grained enforcement MUST stay in guard hooks. `tools:` + `dontAsk` handles the "which tools exist" question; guards handle "how can those tools be used."

## Common Pitfalls

### Pitfall 1: Missing AskUserQuestion in agent tools:
**What goes wrong:** Supervision (level >= 2) tells agent to use AskUserQuestion, but dontAsk blocks it.
**Why it happens:** AskUserQuestion seems unnecessary for agents that "don't interact with users."
**How to avoid:** ALL agents MUST have AskUserQuestion per locked decision.
**Warning signs:** Agent enters infinite block loop under supervision.

### Pitfall 2: Guard hook matcher includes removed tools
**What goes wrong:** Matcher regex `"Read|Write|Edit|Bash|Grep"` still fires for Edit, but dontAsk already blocked it. Guard check is dead code.
**Why it happens:** Matcher not updated when frontmatter changes.
**How to avoid:** Update PreToolUse matcher to only include tools in the agent's `tools:` list.
**Warning signs:** Guard has branches for tools it can never see.

### Pitfall 3: PostToolUse hooks for removed tools become dead
**What goes wrong:** Agent's PostToolUse `"Write|Edit"` matcher never fires because Write/Edit removed from tools:.
**Why it happens:** Hook matchers not updated with frontmatter.
**How to avoid:** Audit all PostToolUse matchers against new tools: lists. Remove dead entries per-entry, not per-section.
**Warning signs:** PostToolUse hooks never fire for certain agents.

### Pitfall 4: YAML damage in fullstack-project.yaml
**What goes wrong:** Removing judo-deployment entries damages adjacent YAML entries.
**Why it happens:** YAML is indentation-sensitive; multi-line deletions are error-prone.
**How to avoid:** Build template after editing: `mvn clean install` to validate.
**Warning signs:** Build fails after yaml edits.

### Pitfall 5: Stale disallowedTools references in comments
**What goes wrong:** Guard hook comments say "defense in depth - also in disallowedTools" but disallowedTools no longer exists.
**Why it happens:** Only code updated, comments forgotten.
**How to avoid:** Remove dead code AND its comments together.
**Warning signs:** Code comments describe a mechanism that no longer exists.

### Pitfall 6: Adding AskUserQuestion guard allow-through (dead code)
**What goes wrong:** Developer adds `if tool_name == "AskUserQuestion": allow_response()` to guards, creating dead code that never executes.
**Why it happens:** Seems like a safety measure when adding AskUserQuestion to tools:.
**How to avoid:** Understand that PreToolUse matchers filter which tools reach the guard. AskUserQuestion is never in any matcher. Locked decision from CONTEXT.md.
**Warning signs:** Guard contains a check that can never be reached by any tool call.

## Code Examples

### Example 1: Complete Command Migration (apply.md.hbs)

**Before:**
```yaml
---
description: Apply a JUDOSPEC change
argument-hint: "<change-id>"
disable-model-invocation: true
user-invocable: true
disallowedTools:
  - Read
  - Write
  - Edit
hooks:
  PreToolUse: [...]
  Stop: [...]
---
```

**After:**
```yaml
---
description: Apply a JUDOSPEC change
argument-hint: "<change-id>"
disable-model-invocation: true
user-invocable: true
allowed-tools:
  - Task(judo-model-designer, judo-backend-developer, judo-frontend-developer, judo-integration-testing, judo-e2e-testing, judo-verifier, judo-change-backpropagator, judo-git-manager)
  - Bash
  - Glob
  - Grep
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList
  - TaskGet
hooks:
  PreToolUse: [...]
  Stop: [...]
---
```

### Example 2: Complete Agent Migration (judo-change-backpropagator)

**Before:**
```yaml
---
name: judo-change-backpropagator
tools: Read, Write, Glob
model: sonnet
permissionMode: default
disallowedTools:
  - Edit
  - Task
  - Bash
hooks:
  PreToolUse:
    - matcher: "Read|Write|Edit|Bash|Task|Grep"
      hooks:
        - type: command
          command: python3 "...backpropagator-guard.py"
  PostToolUse:
    - matcher: "Write"
      hooks: [...]
---
```

**After:**
```yaml
---
name: judo-change-backpropagator
tools: Read, Write, Grep, Glob, AskUserQuestion
model: sonnet
permissionMode: dontAsk
hooks:
  PreToolUse:
    - matcher: "Read|Write|Grep"
      hooks:
        - type: command
          command: python3 "...backpropagator-guard.py"
  PostToolUse:
    - matcher: "Write"
      hooks: [...]
---
```

### Example 3: Guard Simplification (backpropagator-guard.py.hbs)

**Before:**
```python
def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)
    check_supervision(tool_name, AGENT_NAME)
    if tool_name == "Glob":
        allow_response()
    check_model_file_access(tool_name, tool_input)
    if tool_name in ("Read", "Grep"):
        allow_response()
    if tool_name == "Edit":
        block_response(f"Edit not allowed for {AGENT_NAME}. ...")
    if tool_name == "Bash":
        block_response(f"Bash not allowed for {AGENT_NAME}. ...")
    if tool_name == "Task":
        block_response(f"Task not allowed for {AGENT_NAME}. ...")
    if tool_name == "Write":
        # path validation...
    block_response(f"Unknown tool...")
```

**After:**
```python
def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)
    check_supervision(tool_name, AGENT_NAME)
    if tool_name == "Glob":
        allow_response()
    check_model_file_access(tool_name, tool_input)
    if tool_name in ("Read", "Grep"):
        allow_response()
    if tool_name == "Write":
        # path validation (proposal.md, tasks.md only)...
    block_response(f"Unknown tool '{tool_name}' not allowed for {AGENT_NAME}. ...")
```

## State of the Art

| Old Approach | Current Approach | Impact |
|--------------|------------------|--------|
| `disallowedTools:` blocklist | `tools:` + `permissionMode: dontAsk` allowlist | Allowlist is more secure (deny-by-default) |
| `permissionMode: default` | `permissionMode: dontAsk` | Auto-deny instead of prompting |
| Trust frontmatter filtering | Guard hooks for fine-grained enforcement | Frontmatter filtering has known bypasses |

**Deprecated:**
- `disallowedTools:` -- replaced by `tools:` + `permissionMode: dontAsk`
- `permissionMode: default` for restricted agents -- `dontAsk` is the strict mode
- Filtered expressions in `tools:` except `Task(agent-name)` -- recognized but NOT enforced (GH #14956)

## Open Questions

1. **TaskCreate/TaskUpdate/TaskList availability in commands**
   - What we know: `judospec:help` uses `allowed-tools: Read, Glob, Grep` and calls TaskCreate/TaskUpdate in its body. It works.
   - What's unclear: Are task tools implicitly available, or does help work by accident?
   - Recommendation: Follow user decision -- explicitly list TaskCreate, TaskUpdate, TaskList in command allowed-tools. No harm if redundant.

2. **integration-testing and e2e-testing Write/Edit removal**
   - What we know: User decision removes Write/Edit. Currently these agents have PostToolUse `Write|Edit` tracking hooks.
   - What's unclear: Do these agents ever need to write test files in the current workflow?
   - Recommendation: Remove Write/Edit per decision. Testing agents run tests via Bash and read results. Remove dead PostToolUse entries. If test creation is needed, it would be done by developer agents, not testers.

3. **config command allowed-tools**
   - What we know: Config command currently has bare frontmatter (no tool restrictions). It runs Bash for python3 scripts.
   - What's unclear: Should it get `allowed-tools: Bash` to match the explicit allowlist pattern?
   - Recommendation: Add `allowed-tools: Bash` for consistency. The command only needs Bash to run python3 scripts.

## Sources

### Primary (HIGH confidence)
- Direct codebase analysis: all 9 command `.md.hbs` files read in full
- Direct codebase analysis: all 14 agent `.md.hbs` files read (frontmatter + body text)
- Direct codebase analysis: all 8 guard hook `.py.hbs` files read in full
- Direct codebase analysis: `guard_common.py.hbs` read in full (298 lines)
- Direct codebase analysis: `fullstack-project.yaml` template registry (relevant sections)
- Direct codebase analysis: `settings.json.hbs` template
- Direct codebase analysis: 2 docwriter skill templates (`command-template.md`, `agent-template.md`)
- Direct codebase analysis: 2 lifecycle hooks (`phase-complete.py.hbs`, `archive-change.py.hbs`)
- Direct codebase analysis: GSD command references (`execute-phase.md`, `plan-phase.md`)
- Grep searches for `disallowedTools`, `judo-deployment`, `settings.json`, `permissionMode` across template resources
- REQUIREMENTS.md and STATE.md for requirement tracking

### Secondary (MEDIUM confidence)
- GitHub issue #13371 (permission bypass) -- referenced in user decisions, not independently verified
- GitHub issue #14956 (filtered expressions) -- referenced in user decisions, not independently verified

## Metadata

**Confidence breakdown:**
- Current state audit: HIGH -- every file read and catalogued line-by-line
- Migration targets: HIGH -- user decisions are specific and verified against actual file contents
- Guard hook analysis: HIGH -- line-by-line audit with tool-by-tool mapping against new tools: lists
- PostToolUse analysis: HIGH -- every agent's PostToolUse matched against target tools: list
- CLEAN requirements: HIGH -- grep-confirmed dead code (CLEAN-01), full settings audit (CLEAN-02), existing compliance (CLEAN-03)
- Open questions: MEDIUM -- task tool implicit availability is uncertain but safe to handle with explicit listing

**Research date:** 2026-02-17
**Valid until:** 2026-03-17 (stable domain -- internal project templates, no external dependency churn)
