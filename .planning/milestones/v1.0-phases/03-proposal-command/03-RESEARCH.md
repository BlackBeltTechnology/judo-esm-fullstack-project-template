# Phase 3: Proposal Command - Research

**Researched:** 2026-02-10 (deep codebase analysis of all commands, hooks, agents, and registration patterns)
**Domain:** Claude Code command templates, orchestrator-subagent delegation, context injection hooks, template registration
**Confidence:** HIGH

## Summary

Phase 3 creates a single new command template (`proposal.md.hbs`) and verifies that the existing context injection hook (`inject-change-context.py`) correctly provides research artifacts to the proposal-writer subagent. The proposal-writer agent and its guard hook already exist from Phase 2. The command follows the exact same orchestrator pattern as the existing `/judospec:research` command: YAML frontmatter with `disallowedTools`, `disable-model-invocation: true`, hooks for context injection (PreToolUse on Task) and registry (Stop), and a markdown body with Task Management Protocol, usage documentation, and step-by-step orchestrator instructions.

This is a small, focused phase. The primary work is one new `.md.hbs` file (the command template) plus one new entry in `fullstack-project.yaml`. The context injection hook already injects the correct files (`research.md`, `research/model.md`, `research/backend.md`, `research/frontend.md`, `proposal.md`, `spec.md`) -- the proposal command needs no modifications to it. The `register_change.py` Stop hook already maps `judospec:proposal` to the `proposal` phase.

**Primary recommendation:** Clone the `/judospec:research` command structure exactly, simplify the workflow (no domain researcher spawning, no content detection -- just delegate to one subagent: `judo-proposal-writer`), and register in `fullstack-project.yaml` with the standard `conditionExpression`.

## Standard Stack

### Core
| Library/Tool | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Handlebars | 4.1.2 (via jknack) | Template engine for `.hbs` files | Maven dependency; all templates use this |
| Claude Code Command Frontmatter | N/A | YAML frontmatter defining command config | Native Claude Code feature |
| fullstack-project.yaml | N/A | Template registry for code generation | Project's template registration system |

### Supporting
| Tool | Purpose | When to Use |
|------|---------|-------------|
| `inject-change-context.py` | Auto-injects `@path` references into Task prompts | PreToolUse hook on Task tool -- already exists |
| `register_change.py` | Registers change session in registry with phase info | Stop hook -- already exists, already maps `judospec:proposal` |
| `judo-proposal-writer` agent | Subagent that reads research artifacts and produces proposal.md + tasks.md | Spawned via Task tool from this command |
| `@.claude/rules/xml-rule.md` | XML delegation rule | Referenced in command body for XML output guidance |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Single-agent delegation (proposal-writer) | Multi-agent parallel delegation (like research command) | Single agent is correct -- proposal writing is one coherent task, not parallelizable |
| Using existing inject-change-context.py as-is | Creating a proposal-specific context hook | Existing hook already discovers and injects all relevant context files; no modifications needed |

## Architecture Patterns

### File Layout for Phase 3

All templates live under:
```
judo-esm-fullstack-project-template-root/src/main/resources/
```

New file to create:
```
.claude/
  commands/judospec/
    proposal.md.hbs          # NEW - Plan 03-01
```

Modified file:
```
fullstack-project.yaml       # MODIFY - Plan 03-01 (add 1 template entry)
```

### Pattern 1: Command Template Structure (Orchestrator Sandbox)

**What:** The `/judospec:proposal` command must be an orchestrator sandbox that cannot read or write files directly. It delegates all work to the `judo-proposal-writer` subagent via the `Task` tool.

**When to use:** This is the only pattern for Phase 3.

**Source:** Direct analysis of `/judospec:research` command (the closest existing analogue).

**Exact frontmatter schema (from research.md.hbs):**

```yaml
---
description: Create a structured execution plan from research artifacts
argument-hint: "[change-id]"
disable-model-invocation: true
user-invocable: true
disallowedTools:
  - Read
  - Write
  - Edit
hooks:
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject-change-context.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
---
```

**Key frontmatter fields explained:**

| Field | Value | Why |
|-------|-------|-----|
| `description` | Short one-liner | Appears in `/help` and command discovery |
| `argument-hint` | `"[change-id]"` | Shows optional argument pattern |
| `disable-model-invocation: true` | Prevents Claude from auto-invoking | Command is user-invocable only |
| `user-invocable: true` | Appears in slash command list | User-facing command |
| `disallowedTools` | Read, Write, Edit | Orchestrator sandbox -- cannot touch files directly |
| `hooks.PreToolUse` | matcher: Task | Context injection when spawning subagents |
| `hooks.Stop` | register_change.py | Updates registry with phase=proposal when command completes |

**Comparison with research.md.hbs:**

The proposal command differs from the research command in these ways:
1. **No `disable-model-invocation`?** -- Both have it. Keep it.
2. **Simpler argument** -- research takes `[flags] <topic>`, proposal takes `[change-id]` (optional if active change exists)
3. **Simpler workflow** -- research spawns 3+ domain researchers in parallel, then a summarizer. Proposal spawns exactly 1 agent: `judo-proposal-writer`
4. **No content detection step** -- research detects model/backend/frontend content. Proposal just reads research artifacts (already in change directory)
5. **Same hooks** -- PreToolUse context injection on Task + Stop register_change

### Pattern 2: Context Injection Hook Behavior (Already Working)

**What:** The `inject-change-context.py` hook fires on every `Task` tool call from the orchestrator. It finds the active change ID, discovers existing context files in that change directory, and prepends `@path` references to the Task prompt.

**Source:** Direct analysis of `inject-change-context.py.hbs` (lines 25-33, 99-111).

**Context files injected (in order):**
```python
CONTEXT_FILES = [
    "description.md",
    "research.md",
    "research/model.md",
    "research/backend.md",
    "research/frontend.md",
    "proposal.md",
    "spec.md",
]
```

**Discovery mechanism:**
1. Reads `judospec/state.md` for `change_id:` line
2. Falls back to scanning `judospec/changes/*/meta.json` for most recent non-archived change
3. Checks each file in CONTEXT_FILES list for existence and non-empty size
4. Builds `@path` references for existing files
5. Prepends injection header with marker to prevent double-injection

**What this means for the proposal command:**
- When the orchestrator calls `Task` to spawn `judo-proposal-writer`, the hook automatically injects `@judospec/changes/<id>/research.md`, `@judospec/changes/<id>/research/model.md`, etc. into the prompt
- The proposal-writer agent receives these `@` references and can Read the files
- No additional context injection code is needed in the command template
- The command just needs to ensure the active change is set (via `judospec/state.md` or argument)

**Edge case -- proposal.md already exists:** The hook injects `proposal.md` if it exists. On a re-run of `/judospec:proposal`, the proposal-writer would receive the previous proposal as context. This is correct behavior -- it allows overwrite/revision of an existing proposal.

### Pattern 3: Registry Phase Mapping (Already Working)

**What:** The `register_change.py` Stop hook derives the workflow phase from the command pattern. It already maps `judospec:proposal` to the `proposal` phase.

**Source:** Direct analysis of `register_change.py.hbs` (lines 51-57).

```python
COMMAND_PHASE_MAP = {
    r"judospec:proposal": "proposal",
    r"judospec:apply": "apply",
    r"judospec:research": "research",
    r"judospec:verify": "verify",
    r"judospec:archive": "archived",
}
```

**What this means:** When `/judospec:proposal` completes, the Stop hook:
1. Extracts the change ID from `judospec/state.md` or the working directory
2. Maps the command to `phase: "proposal"`
3. Upserts the registry entry with `active_phase: "proposal"`
4. Writes `meta.json` in the change directory

No modifications to `register_change.py` are needed.

### Pattern 4: Task Management Protocol in Command Body

**What:** All orchestrator commands include a "Task Management Protocol" section that instructs the orchestrator to create TaskCreate entries for its workflow steps, use TaskUpdate for state transitions, and not stop until all tasks are completed.

**Source:** Direct analysis of research.md.hbs (lines 31-93) and resume.md.hbs (lines 28-82).

**Key structure elements:**
1. Task list defined upfront with `TaskCreate` calls
2. State Management Rules (starting/completing/blocked)
3. Settings-Driven Limits (max_iterations, max_concurrent from settings.json)
4. Completion Requirement ("DO NOT STOP until ALL tasks are completed")

**Proposal command tasks will be simpler than research:**
```
TaskCreate calls (execute sequentially):
1. "Parse command arguments" -- Extract change-id from user command
2. "Validate research exists" -- Check that research artifacts exist for the change
3. "Spawn proposal writer" -- Delegate to judo-proposal-writer via Task with @ references
4. "Display completion summary" -- Output formatted summary with file paths and next steps
```

### Pattern 5: fullstack-project.yaml Registration for Commands

**What:** Each judospec command needs a YAML entry in `fullstack-project.yaml` to be generated into consumer projects.

**Source:** Direct analysis of `fullstack-project.yaml` (lines 982-993).

**Existing command registration pattern:**
```yaml
  # JUDOSPEC - Research Command (only when enableAgentCli=true)
  - name: .claude/commands/judospec/research.md
    pathExpression: "'.claude/commands/judospec/research.md'"
    templateName: .claude/commands/judospec/research.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

**New entry for proposal command:**
```yaml
  # JUDOSPEC - Proposal Command (only when enableAgentCli=true)
  - name: .claude/commands/judospec/proposal.md
    pathExpression: "'.claude/commands/judospec/proposal.md'"
    templateName: .claude/commands/judospec/proposal.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

**Key conventions:**
- `actorTypeBased: false` on all command templates
- `conditionExpression: "#shouldGenerateAgentCli()"` on all JUDOSPEC-specific templates
- No `permission` field needed (markdown files, not executables)
- `pathExpression` uses single-quoted string literal for the output path
- Commands do NOT have `copy: true` (they are processed through Handlebars)

### Pattern 6: Orchestrator-to-Subagent Delegation via Task Tool

**What:** The orchestrator uses the `Task` tool to spawn the `judo-proposal-writer` as a subagent. The Task prompt includes the output destination and any `@` file references not automatically injected by the context hook.

**Source:** Direct analysis of research.md.hbs (lines 199-276) showing how researchers are spawned.

**Task tool invocation pattern for proposal-writer:**
```
Task tool prompt:

## Change Context (auto-injected)
@judospec/changes/<change-id>/research.md
@judospec/changes/<change-id>/research/model.md
@judospec/changes/<change-id>/research/backend.md
@judospec/changes/<change-id>/research/frontend.md
---

Output destination: judospec/changes/<change-id>/

Research topic: <extracted from research.md or description.md>

Create a proposal and execution plan for this change.

Write your outputs to:
- <destination>/proposal.md
- <destination>/tasks.md

When complete, output an <agent_result> XML element with status and artifacts.
```

Note: The "Change Context (auto-injected)" header and `@` references are prepended automatically by `inject-change-context.py`. The orchestrator only needs to provide the output destination and instructions.

**Critical detail:** The orchestrator must NOT include the injection marker (`## Change Context (auto-injected)`) in its own prompt -- the hook checks for this marker to prevent double-injection (inject-change-context.py line 36, line 131).

### Pattern 7: Change ID Resolution

**What:** The proposal command needs to determine the active change ID. This follows the same resolution logic used throughout the JUDOSPEC system.

**Source:** Direct analysis of research.md.hbs (lines 140-152) and inject-change-context.py (lines 57-96).

**Resolution order:**
1. If `--change <id>` argument provided -> use that change ID
2. If no argument, read `judospec/state.md`:
   - Parse `change_id:` line from `## Current Change` section
   - If found and not "none" -> use that change ID
3. If no active change found -> prompt user with AskUserQuestion

**State file parsing pattern (from inject-change-context.py):**
```python
state_file = project_dir / "judospec" / "state.md"
if state_file.exists():
    content = state_file.read_text()
    for line in content.splitlines():
        line = line.strip()
        if line.startswith("change_id:"):
            change_id = line.split(":", 1)[1].strip()
            if change_id:
                return change_id
```

Note: The context injection hook uses `change_id:` but the state.md template has `ID:` format. The orchestrator should look for both patterns, or follow whichever the research command uses.

**State.md parsing vs meta.json:** The orchestrator can also use Bash to scan meta.json files as a fallback:
```bash
python3 -c "
import json, os
from pathlib import Path
changes_dir = Path('judospec/changes')
if changes_dir.exists():
    for meta in sorted(changes_dir.glob('*/meta.json'), key=os.path.getmtime, reverse=True):
        data = json.load(open(meta))
        if data.get('phase') != 'archived':
            print(data.get('change_id', meta.parent.name))
            break
"
```

### Anti-Patterns to Avoid

- **Reading files directly in the orchestrator:** The command has `disallowedTools: [Read, Write, Edit]`. All file reading is done by the subagent. The orchestrator uses `@path` references in Task prompts, and the context injection hook handles auto-injection.
- **Manually building context injection in the prompt:** The `inject-change-context.py` hook automatically prepends `@path` references. The orchestrator should NOT duplicate this. It should trust the hook.
- **Spawning multiple agents for proposal:** Unlike research (3 domain researchers + summarizer), proposal is a single coherent task. Spawn exactly one `judo-proposal-writer`.
- **Skipping the "validate research exists" step:** The orchestrator should verify that research files exist before spawning the proposal writer. If no research exists, tell the user to run `/judospec:research` first.
- **Forgetting to update `judospec/state.md`:** The orchestrator should update the state file to reflect the proposal phase. However, the `register_change.py` Stop hook handles this via meta.json. The state.md update may need to be done by the orchestrator via Bash (since it cannot Write directly). Alternatively, the orchestrator can delegate this to a Bash command -- but Bash is not in its disallowedTools list (only Read, Write, Edit are). Check: the research command does NOT disallow Bash. So the proposal command can use Bash for state file updates.

**Important correction:** The research command disallowedTools are `[Read, Write, Edit]`. Bash is NOT disallowed. This means the orchestrator CAN run Bash commands (e.g., `python3` scripts to update state). Looking at the research command more carefully, it uses `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/add-spec.py"` via Bash in Step 4. So the proposal command can similarly use Bash for setup/validation steps.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Context injection | Custom `@path` references in orchestrator prompt | `inject-change-context.py` PreToolUse hook | Already auto-discovers and injects all context files |
| Registry update | Manual phase tracking in command body | `register_change.py` Stop hook | Already maps `judospec:proposal` to `proposal` phase |
| File tracking | Custom tracking for proposal artifacts | `track_files.py` PostToolUse hook (on proposal-writer agent) | Already wired on proposal-writer from Phase 2 |
| Agent result formatting | Inline XML generation | `format-agent-decision.py` SubagentStop hook (on proposal-writer agent) | Already wired on proposal-writer from Phase 2 |
| Settings loading | Manual JSON parsing | Delegate to scripts or hooks that already import `load_settings()` | Single source of truth |
| Research validation | Complex file existence checking | Simple `test -f` or `ls` via Bash | Orchestrator has Bash access |

**Key insight:** Phase 2 already wired all the hooks on the `judo-proposal-writer` agent. The command template just needs to spawn it via Task. The infrastructure (context injection, file tracking, decision formatting, registry) is all in place.

## Common Pitfalls

### Pitfall 1: Disallowing Bash in the Orchestrator
**What goes wrong:** If Bash is added to `disallowedTools`, the orchestrator cannot run validation scripts or update state.
**Why it happens:** Copying from other sandbox patterns that block more tools.
**How to avoid:** Follow the research.md.hbs pattern exactly: `disallowedTools: [Read, Write, Edit]`. Bash is intentionally allowed so the orchestrator can run scripts and validation commands.
**Warning signs:** Orchestrator cannot validate research existence or run setup scripts.

### Pitfall 2: Double Context Injection
**What goes wrong:** The orchestrator manually adds `@path` references to the Task prompt, AND the `inject-change-context.py` hook also adds them. The proposal-writer receives duplicate references.
**Why it happens:** Not trusting the hook, or not knowing it exists.
**How to avoid:** The orchestrator should NOT include the `## Change Context (auto-injected)` marker or any `@judospec/changes/...` references in its Task prompt. The hook handles this. The orchestrator only provides the output destination and instructions.
**Warning signs:** Proposal-writer sees duplicate context headers.

### Pitfall 3: Missing Research Validation
**What goes wrong:** The proposal command spawns the proposal-writer even though no research exists for the change. The writer has nothing to work with and produces a generic/empty proposal.
**Why it happens:** No validation step before spawning the agent.
**How to avoid:** Add a "Validate research exists" step that checks for `judospec/changes/<id>/research.md` before spawning. If missing, inform user to run `/judospec:research` first.
**Warning signs:** Empty or placeholder proposals generated without research basis.

### Pitfall 4: Not Handling Missing Active Change
**What goes wrong:** User runs `/judospec:proposal` without an active change and without specifying a change ID. Command fails with cryptic error.
**Why it happens:** No fallback resolution logic.
**How to avoid:** Implement the same resolution chain as the research command: argument -> state.md -> prompt user. Use AskUserQuestion if no change can be resolved.
**Warning signs:** Command crashes when state.md has `ID: none`.

### Pitfall 5: Forgetting conditionExpression in YAML Registration
**What goes wrong:** Template generates into ALL consumer projects, even those without `enableAgentCli=true`.
**Why it happens:** Omitting `conditionExpression: "#shouldGenerateAgentCli()"` from the YAML entry.
**How to avoid:** Copy exactly from existing judospec command entries in `fullstack-project.yaml`.
**Warning signs:** Consumer projects without agent CLI get unexpected `/judospec:proposal` command.

### Pitfall 6: Not Parsing agent_result XML from Subagent
**What goes wrong:** Orchestrator spawns proposal-writer but doesn't parse the `<agent_result>` XML output to detect success/failure. It displays a generic success message even when the agent errored.
**Why it happens:** Forgetting to include parsing logic in the command body.
**How to avoid:** Include explicit instructions to "Parse each `<agent_result>` XML to track completions and failures" in the command body, matching the research command pattern.
**Warning signs:** Command reports success when proposal-writer actually failed.

## Code Examples

Verified patterns from existing codebase source files.

### Example 1: Complete Proposal Command Frontmatter

```yaml
---
description: Create a structured execution plan from research artifacts
argument-hint: "[change-id]"
disable-model-invocation: true
user-invocable: true
disallowedTools:
  - Read
  - Write
  - Edit
hooks:
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject-change-context.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
---
```

Source: Modeled after research.md.hbs frontmatter (verified from file).

### Example 2: fullstack-project.yaml Registration Entry

```yaml
  # JUDOSPEC - Proposal Command (only when enableAgentCli=true)
  - name: .claude/commands/judospec/proposal.md
    pathExpression: "'.claude/commands/judospec/proposal.md'"
    templateName: .claude/commands/judospec/proposal.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

Source: Modeled after research command entry in fullstack-project.yaml (lines 982-987).

### Example 3: Task Management Protocol (Proposal-Specific Tasks)

```markdown
## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR. You must use task management tools to track workflow progress.**

### Initialization Requirement

**Before executing ANY step**, you MUST call `TaskCreate` to map out the entire workflow.

When this skill is invoked, your **FIRST ACTION** must be to create the following tasks:

TaskCreate calls (execute sequentially):
1. subject: "Parse command arguments"
   description: "Extract optional change-id from user command. If not provided, resolve from state.md or prompt user."
   activeForm: "Parsing arguments"

2. subject: "Resolve active change"
   description: "Determine change ID: argument > state.md > prompt user. Validate change directory exists."
   activeForm: "Resolving change"

3. subject: "Validate research artifacts"
   description: "Check that research.md exists in the change directory. If missing, inform user to run /judospec:research first."
   activeForm: "Validating research"

4. subject: "Spawn proposal writer"
   description: "Spawn judo-proposal-writer via Task tool with output destination. Do NOT read files directly."
   activeForm: "Spawning proposal writer"

5. subject: "Display completion summary"
   description: "Output formatted summary showing proposal and tasks files created, and next steps."
   activeForm: "Displaying summary"
```

Source: Modeled after research.md.hbs Task Management Protocol (lines 31-71), simplified for single-agent delegation.

### Example 4: Context Injection in Action (Auto by Hook)

When the orchestrator calls:
```
Task: "Create proposal for change add-customer-feature..."
```

The inject-change-context.py hook intercepts and transforms to:
```
Task: "## Change Context (auto-injected)
@judospec/changes/add-customer-feature/description.md
@judospec/changes/add-customer-feature/research.md
@judospec/changes/add-customer-feature/research/model.md
@judospec/changes/add-customer-feature/research/backend.md
@judospec/changes/add-customer-feature/research/frontend.md
---

Create proposal for change add-customer-feature..."
```

Source: inject-change-context.py.hbs (lines 146-156).

### Example 5: Proposal Writer Task Prompt (What the Orchestrator Sends)

```
Output destination: judospec/changes/<change-id>/

Create a structured execution plan (proposal.md and tasks.md) for this change.

Write your outputs to:
- judospec/changes/<change-id>/proposal.md
- judospec/changes/<change-id>/tasks.md

Research context has been auto-injected via @ references above.

Follow your agent instructions for proposal format and tasks.md YAML schema.

When complete, output an <agent_result> XML element with status and artifacts.
```

Source: Modeled after research.md.hbs Task prompts (lines 210-245).

### Example 6: Completion Summary Format

```
============================================================
JudoSpec Proposal Complete
============================================================

Change ID: <change-id>
Destination: judospec/changes/<change-id>/

Output Files:
  + judospec/changes/<change-id>/proposal.md
  + judospec/changes/<change-id>/tasks.md

Proposal Summary:
  Approach: [brief summary from agent_result]
  Tasks: [count from agent_result]

Next Steps:
  1. Review: judospec/changes/<change-id>/proposal.md
  2. Decision: Approve the proposal?
     -> Yes: Run /judospec:apply <change-id> to execute the plan
     -> No:  Run /judospec:research '<missing topic>' to gather more context
     -> Edit: Manually adjust proposal.md or tasks.md before applying

============================================================
```

Source: Modeled after research.md.hbs completion summary (lines 291-315).

## Existing Infrastructure Verification

| Component | Status | Location | Phase 3 Action |
|-----------|--------|----------|----------------|
| `judo-proposal-writer` agent | EXISTS (Phase 2) | `.claude/agents/judo-proposal-writer.md.hbs` | Use as-is (spawn via Task) |
| `proposal-writer-guard.py` | EXISTS (Phase 2) | `.claude/hooks/judospec/guards/proposal-writer-guard.py.hbs` | No changes needed |
| `inject-change-context.py` | EXISTS | `.claude/hooks/judospec/context/inject-change-context.py.hbs` | No changes needed |
| `register_change.py` | EXISTS | `.claude/hooks/judospec/registry/register_change.py.hbs` | No changes needed (already maps `judospec:proposal`) |
| `format-agent-decision.py` | EXISTS (Phase 2 updated) | `.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` | No changes needed (already has `judo-proposal-writer` entry) |
| `track_files.py` | EXISTS | `.claude/hooks/judospec/registry/track_files.py.hbs` | No changes needed (already wired on proposal-writer) |
| `proposal.md.hbs` command | DOES NOT EXIST | `.claude/commands/judospec/proposal.md.hbs` | **CREATE** |
| `fullstack-project.yaml` entry | DOES NOT EXIST for proposal command | `fullstack-project.yaml` | **ADD ENTRY** |

## Scope Analysis

### What Must Be Created (New Files)

1. **`.claude/commands/judospec/proposal.md.hbs`** -- The proposal command template
   - Frontmatter: orchestrator sandbox with context injection + registry hooks
   - Body: Task management protocol, usage docs, step-by-step orchestrator instructions

### What Must Be Modified (Existing Files)

2. **`fullstack-project.yaml`** -- Add one template registration entry for the proposal command

### What Already Works (No Changes Needed)

- `inject-change-context.py` -- Context injection hook (PreToolUse on Task)
- `register_change.py` -- Registry hook (Stop) with `judospec:proposal` mapping
- `judo-proposal-writer.md.hbs` -- Subagent template
- `proposal-writer-guard.py.hbs` -- Guard hook for subagent
- `format-agent-decision.py` -- Decision hook with `judo-proposal-writer` entry
- `track_files.py` -- File tracking hook wired on proposal-writer

## Open Questions

1. **State.md update mechanism**
   - What we know: The `register_change.py` Stop hook updates `meta.json` in the change directory and the SQLite registry. But `judospec/state.md` is a separate file.
   - What's unclear: Does the research command update `state.md` when it sets the active change? Or does `state.md` only get updated by hooks? Looking at the research command body, Step 4 runs `add-spec.py` which creates directories but does NOT update `state.md`. The `register_change.py` hook also does not update `state.md` -- it updates `meta.json` and the SQLite registry.
   - Recommendation: The proposal command does NOT need to update `state.md` directly. The `inject-change-context.py` hook's fallback strategy (scanning `meta.json` files for most recent non-archived change) handles discovery. Follow the same pattern as research: rely on meta.json/registry for state, not state.md.

2. **Error handling when research is incomplete**
   - What we know: The proposal-writer expects research artifacts to exist
   - What's unclear: What happens if only model research exists but backend/frontend are missing?
   - Recommendation: The context injection hook only injects files that exist and are non-empty. The proposal-writer should handle partial research gracefully (produce a proposal based on whatever research is available). The orchestrator should check for at least `research.md` (the aggregated summary) before proceeding.

## Sources

### Primary (HIGH confidence)
- `.claude/commands/judospec/research.md.hbs` -- Canonical orchestrator command pattern (frontmatter, Task Management Protocol, Step-by-step instructions, completion summary)
- `.claude/commands/judospec/apply.md.hbs` -- Confirms orchestrator frontmatter pattern (disallowedTools, hooks)
- `.claude/commands/judospec/archive.md.hbs` -- Confirms orchestrator frontmatter pattern (disallowedTools, hooks)
- `.claude/commands/judospec/resume.md.hbs` -- Confirms Task Management Protocol pattern, settings-driven limits, AskUserQuestion usage
- `.claude/agents/judo-proposal-writer.md.hbs` -- Subagent configuration (tools, model, hooks, body structure)
- `.claude/hooks/judospec/context/inject-change-context.py.hbs` -- Context injection mechanism (CONTEXT_FILES list, discovery logic, @path injection, double-injection prevention)
- `.claude/hooks/judospec/registry/register_change.py.hbs` -- Registry hook (COMMAND_PHASE_MAP including `judospec:proposal`, phase derivation, meta.json writing)
- `.claude/hooks/judospec/guards/proposal-writer-guard.py.hbs` -- Guard hook already exists with correct ALLOWED_SUFFIXES
- `.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` -- AGENT_ARTIFACTS already includes `judo-proposal-writer: proposal.md`
- `fullstack-project.yaml` -- Template registration patterns (1229 lines analyzed), existing judospec command entries verified
- `judospec/state.md.hbs` -- State file structure, phase definitions, change ID format
- `.claude/settings.json.hbs` -- Settings structure (max_iterations, max_concurrent)
- `.claude/docs/hook-conventions.md.hbs` -- Hook classification (guard/tracking/utility)
- `.claude/rules/xml-rule.md.hbs` -- XML delegation protocol for agent_result format
- `.planning/ROADMAP.md` -- Phase 3 requirements (PROP-01, PROP-06, TMPL-03) and success criteria
- `.planning/REQUIREMENTS.md` -- Full requirement specifications
- `.planning/phases/02-agent-creation/02-01-PLAN.md` -- Proposal-writer creation plan (Phase 2)
- `.planning/phases/02-agent-creation/02-RESEARCH.md` -- Phase 2 research with agent configuration tables

### Secondary (MEDIUM confidence)
- `.planning/STATE.md` -- Current project state, accumulated decisions
- `.claude/commands/judo-model-documentation.md.hbs` -- Alternative command pattern (non-judospec, uses allowed-tools)
- `.claude/commands/judo-help.md.hbs` -- Simple command pattern (no hooks, model: sonnet)
- `.claude/commands/judo-implement-feature.md.hbs` -- Complex orchestrator pattern (openspec reference)

## Metadata

**Confidence breakdown:**
- Command template structure: HIGH -- Directly modeled from existing `/judospec:research` command with identical frontmatter pattern
- Context injection behavior: HIGH -- Full source code analysis of inject-change-context.py, verified CONTEXT_FILES list and discovery logic
- Registry integration: HIGH -- Verified COMMAND_PHASE_MAP includes `judospec:proposal` in register_change.py
- Template registration: HIGH -- Verified pattern from 6+ existing judospec command entries in fullstack-project.yaml
- Subagent delegation: HIGH -- Verified judo-proposal-writer agent exists with correct configuration from Phase 2
- State.md update mechanism: MEDIUM -- Not fully clear how state.md is updated vs meta.json; recommended approach avoids the ambiguity

**Research date:** 2026-02-10
**Valid until:** 2026-03-10 (stable domain -- Handlebars templates and Python hooks, no external API dependencies)
