# Phase 18: Enhance judospec archive with archiver subagent and changelog - Research

**Researched:** 2026-02-20
**Domain:** JUDOSPEC pipeline orchestration, agent subagent patterns, Python script architecture
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- Summary generated after verification passes (final step of apply), uses new `judo-summarizer` subagent (haiku tier)
- Summary subagent calls Python scripts to do the work, reads ALL artifacts: proposal.md + tasks.md + verification.md
- Summary output location: `judospec/summaries/<change-id>.md` (separate summaries folder)
- CHANGELOG.md at `judospec/CHANGELOG.md`, keep-a-changelog style, categories: Model/Frontend/Backend
- Entries grouped by date, each entry links to `judospec/summaries/<change-id>.md`
- Changelog written during archive (not apply) -- archiver writes the entry
- CHANGELOG.md bootstrap script creates template header on first run
- `judo-archiver` is a separate agent from `judo-summarizer` -- two distinct agents
- Archiver spawned by archive command, responsibilities: (1) merge change knowledge into global research files, (2) append changelog entry
- Global research merge: checks if global files exist; if not, creates them like `/judospec:research --global` does; if they exist, merges only relevant files
- Archiver blocks if summary.md doesn't exist -- warns user to re-run apply first
- Archiver tools: Read + Bash + Write
- Archiver guard: Read restricted to change `.md` files only; Write restricted to summary-related paths only
- Archiver returns `<agent_result>` XML with artifacts and status
- Archive reads `auto_commit` from settings via `update_settings.py` (same pattern as apply command)
- If `auto_commit` true: spawns git-manager after archiver returns; single commit for all archive artifacts
- If git-manager fails: use `defer_to_user` pattern (AskUserQuestion via XML response)
- State transitions use inline `judospec_registry.py update-phase` script calls (NEVER hooks)
- Remove `archive_change.py` Stop hook entirely
- `register_change.py` Stop hook kept for session metadata only
- Archive command preserves existing user confirmation before proceeding

### Claude's Discretion
- Exact Python script implementation details for summary extraction
- Guard hook implementation details for both agents
- Error message wording
- Summary.md section formatting within the structured template

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope.
</user_constraints>

## Summary

This phase transforms the current minimal `/judospec:archive` command (4-step registry update + folder move) into a rich orchestrator with two new subagents (`judo-summarizer` and `judo-archiver`), new Python scripts for summary extraction and changelog management, guard hooks for both agents, and git-manager integration for automated commits.

The scope splits into two distinct agent paths: (1) the summarizer runs at the end of `/judospec:apply` to generate `judospec/summaries/<change-id>.md` from change artifacts, and (2) the archiver runs during `/judospec:archive` to merge change knowledge into global research files and append a changelog entry. Both agents follow established patterns -- haiku/utility tier, `<agent_result>` XML, guard hooks, SubagentStop validator.

The implementation must delete the `archive_change.py` lifecycle hook (which was a debug artifact) and ensure all state transitions use inline `judospec_registry.py update-phase` calls. The archive command must also be upgraded from a simple Bash-only command to a Task-dispatching orchestrator (similar to how apply.md.hbs dispatches agents).

**Primary recommendation:** Break into 5-6 plans: (1) Python scripts for summary extraction and changelog management, (2) judo-summarizer agent + guard hook + YAML registration, (3) integrate summarizer into apply.md.hbs final step, (4) judo-archiver agent + guard hook + YAML registration, (5) rewrite archive.md.hbs as orchestrator with archiver dispatch + git-manager + state management, (6) delete archive_change.py hook + update AGENTS.md.hbs subagent table + ROADMAP.md.

## Standard Stack

### Core

This phase builds entirely on existing project infrastructure -- no external libraries.

| Component | Location | Purpose | Why Standard |
|-----------|----------|---------|--------------|
| Python scripts | `.claude/scripts/*.py.hbs` | Summary extraction, changelog append | All JUDOSPEC scripts follow this pattern (Phase 13 convention) |
| Agent templates | `.claude/agents/judo-*.md.hbs` | Subagent definition | 13 existing agents follow this pattern |
| Guard hooks | `.claude/hooks/judospec/guards/*.py.hbs` | Tool restriction | All agents have guards per Phase 12/13 |
| Validator hooks | `.claude/hooks/judospec/validators/*.py.hbs` | XML output validation | `format_agent_decision.py` via `--output-fields` |
| Registry | `.claude/scripts/judospec_registry.py.hbs` | State transitions | Phase 17 established inline script calls for all state management |
| YAML registry | `fullstack-project.yaml` | Template registration | All templates must be registered with `conditionExpression: "#shouldGenerateAgentCli()"` |

### Supporting

| Component | Purpose | When to Use |
|-----------|---------|-------------|
| `update_settings.py --read` | Read `auto_commit` setting | Archive command step to determine git-manager dispatch |
| `add_spec.py` | Global research scaffold creation | Archiver calls this when global research files don't exist |
| `guard_common.py` | Shared guard utilities | Both new guard hooks import from this |
| `guard_model_read.py` | Universal .model protection | Both new agents need this as first PreToolUse hook |

## Architecture Patterns

### Recommended File Structure

```
.claude/agents/
  judo-summarizer.md.hbs          # NEW: summary generation agent (haiku tier)
  judo-archiver.md.hbs            # NEW: archive orchestration agent (haiku tier)

.claude/hooks/judospec/guards/
  summarizer_guard.py.hbs         # NEW: guard for judo-summarizer
  archiver_guard.py.hbs           # NEW: guard for judo-archiver

.claude/hooks/judospec/validators/
  (existing format_agent_decision.py handles both via --output-fields)

.claude/scripts/
  generate_summary.py.hbs         # NEW: extract summary from change artifacts
  manage_changelog.py.hbs         # NEW: append/bootstrap CHANGELOG.md

.claude/commands/judospec/
  archive.md.hbs                  # MODIFIED: rewritten as orchestrator
  apply.md.hbs                    # MODIFIED: add summarizer dispatch as final step

.claude/hooks/judospec/lifecycle/
  archive_change.py.hbs           # DELETED: removed per decision
  phase_complete.py.hbs           # DELETED: already removed in src

judospec/
  summaries/                      # NEW runtime directory: per-change summaries
    <change-id>.md
  CHANGELOG.md                    # NEW runtime file: keep-a-changelog format
```

### Pattern 1: Agent Template Structure (both new agents)

**What:** Agent frontmatter + body following the established 13-agent pattern.
**When to use:** All JUDOSPEC agents.
**Example (judo-summarizer):**

```yaml
---
name: judo-summarizer
description: Generates structured change summary from proposal, tasks, and verification artifacts
tools: Read, Bash, Write
model: haiku
permissionMode: dontAsk
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Read|Write|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/summarizer_guard.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format_agent_decision.py" --output-fields "agent,status,artifacts,reason"
---
```

**Key observations from existing agents:**
- `guard_model_read.py` is ALWAYS first PreToolUse hook (Phase 13 convention)
- Agent-specific guard is second, with matcher scoped to tools in agent's `tools:` list
- `format_agent_decision.py` with `--output-fields` is the SubagentStop validator
- `permissionMode: dontAsk` is standard for all restricted agents

### Pattern 2: Guard Hook Structure

**What:** Guard hooks follow fail-closed pattern, import from `guard_common.py`.
**Example (summarizer_guard.py):**

```python
#!/usr/bin/env python3
"""Summarizer Guard Hook"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from guard_common import (
    block_response, allow_response, parse_hook_input, validate_required_fields,
    check_model_file_access,
)

AGENT_NAME = "judo-summarizer"
ALLOWED_WRITE_SUFFIXES = ("summary.md",)  # or "summaries/" path check

def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)
    if tool_name == "Glob":
        allow_response()
    check_model_file_access(tool_name, tool_input)
    if tool_name in ("Read", "Grep"):
        # Summarizer: restrict to change .md files
        file_path = tool_input.get("file_path", "")
        if file_path.endswith(".md"):
            allow_response()
        block_response(f"Read blocked: {AGENT_NAME} can only read .md files")
    if tool_name == "Write":
        file_path = tool_input.get("file_path", "")
        if "summaries/" in file_path and file_path.endswith(".md"):
            allow_response()
        block_response(f"Write blocked: {AGENT_NAME} restricted to summaries/ .md files")
    # Bash: allow python3 script calls only
    if tool_name == "Bash":
        command = tool_input.get("command", "").strip()
        if command.startswith("python3"):
            allow_response()
        block_response(f"Bash blocked: {AGENT_NAME} only allows python3 script calls")
    block_response(f"Unexpected tool '{tool_name}' blocked for {AGENT_NAME}")
```

### Pattern 3: Command as Orchestrator (archive rewrite)

**What:** The archive command must be rewritten from a simple 4-step Bash command to a Task-dispatching orchestrator like apply.md.hbs.
**Key changes to archive.md.hbs frontmatter:**

```yaml
---
description: Archive a completed JUDOSPEC change
argument-hint: "<change-id>"
disable-model-invocation: true
user-invocable: true
allowed-tools:
  - Task(judo-archiver, judo-git-manager)
  - Bash
  - AskUserQuestion
hooks:
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject_change_context.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
---
```

**Key differences from current archive:**
- `disable-model-invocation: true` (orchestrator pattern)
- `allowed-tools` includes `Task(judo-archiver, judo-git-manager)` instead of just Bash
- PreToolUse:Task hook for context injection (same as apply/research)
- Stop hook kept as `register_change.py` for session metadata (NOT `archive_change.py`)

### Pattern 4: Summarizer Integration into Apply Command

**What:** The apply command gets a new final step (after Step 9 completion summary) that dispatches judo-summarizer.
**When:** After apply completes successfully (all tasks done, verification passed or skipped).
**Integration point in apply.md.hbs:**

After Step 9 (Display Completion Summary), add:

```markdown
### Step 10: Generate Change Summary (Conditional)

If apply completed successfully (not all tasks failed):

Spawn `judo-summarizer` via Task:
  "Generate summary for change: <change-id>
   Agent: judo-summarizer
   Output: judospec/summaries/<change-id>.md"

The summarizer reads proposal.md, tasks.md, verification.md (via inject_change_context.py)
and calls generate_summary.py to extract structured content.

If summarizer fails: warn user but don't block. Summary can be regenerated.
```

### Pattern 5: Python Script for Summary Extraction

**What:** `generate_summary.py` reads change artifacts and outputs structured markdown summary.
**Input:** `--change-id <id>` argument.
**Process:**
1. Read `judospec/changes/<id>/proposal.md` -- extract what changed, why, acceptance criteria
2. Read `judospec/changes/<id>/tasks.md` -- extract task list with statuses
3. Read `judospec/changes/<id>/verification.md` (if exists) -- extract pass/fail, results
4. Compose structured summary markdown
5. Write to `judospec/summaries/<id>.md`

**Output structure:**
```markdown
# Change Summary: <change-id>

**Date:** <timestamp>
**Status:** <applied/verified>

## What Changed
[extracted from proposal.md approach section]

## Why
[extracted from proposal.md motivation/context]

## Tasks Completed
| Task | Agent | Status |
|------|-------|--------|
| ... | ... | ... |

## Files Modified
[aggregated from task results]

## Verification
[extracted from verification.md]

## Affected Models
[extracted from model-designer task results if any]
```

### Pattern 6: Python Script for Changelog Management

**What:** `manage_changelog.py` handles CHANGELOG.md bootstrap and entry appending.
**Subcommands:**
- `--bootstrap` -- create CHANGELOG.md with template header if it doesn't exist
- `--append --change-id <id> --date <YYYY-MM-DD> --categories <json>` -- append entry

**Keep-a-changelog style format:**
```markdown
# Changelog

All notable changes to this project are documented here.

## 2026-02-20

### <change-id>

#### Model
- Added Customer entity with address relation

#### Frontend
- Created customer list page

[Full details](judospec/summaries/<change-id>.md)

---

## 2026-02-19
...
```

### Anti-Patterns to Avoid

- **Hook-based state transitions:** NEVER use hooks for registry phase changes. The `archive_change.py` hook was explicitly identified as a debug artifact that doesn't work reliably. All state management must be inline `judospec_registry.py update-phase` calls in the command template.
- **Inline Python in command templates:** All Python logic must be in `.claude/scripts/` per Phase 13 zero-inline-Python convention. Commands call scripts via `python3 .claude/scripts/...`.
- **Shared agent responsibilities:** The summarizer and archiver are explicitly separate agents with distinct concerns. Don't merge them.
- **Dead-code guard matchers:** Guard hook matchers must match ONLY tools in the agent's `tools:` list (Phase 12 convention).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Global research file creation | Custom scaffolding in archiver | Call `add_spec.py --global --topic "..." --mode replace` | Reuses exact same scripts as `/judospec:research --global` per CONTEXT.md decision |
| Settings reading | Custom JSON parsing | `update_settings.py --read` | Same pattern as apply command per CONTEXT.md decision |
| Registry state transitions | Custom SQL or hook-based | `judospec_registry.py update-phase --change-id <id> --phase archived --status archived` | Phase 17 established this as the only state transition pattern |
| XML output validation | Custom validator | `format_agent_decision.py --output-fields "..."` | All 13 existing agents use this |
| Model file protection | Custom path checks | `guard_model_read.py` as first PreToolUse hook | Phase 13 universal convention |

**Key insight:** This phase adds new agents and scripts but should NOT invent new patterns. Every component has an existing equivalent to follow.

## Common Pitfalls

### Pitfall 1: Forgetting to Register Templates in fullstack-project.yaml
**What goes wrong:** New .hbs files exist but are never generated to the consumer project.
**Why it happens:** Template creation and YAML registration are separate steps.
**How to avoid:** Every new .hbs file needs a corresponding entry in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`.
**Warning signs:** Build succeeds but new files don't appear in consumer's `.claude/` directory.

### Pitfall 2: Orphaned archive_change.py References
**What goes wrong:** The deleted `archive_change.py` is still referenced somewhere.
**Why it happens:** Multiple files reference hooks -- fullstack-project.yaml, command frontmatter, possibly AGENTS.md.
**How to avoid:** After deleting the hook template, grep for ALL references to `archive_change` in both YAML and .hbs files. Remove the YAML registration entry AND the hook reference in the old archive.md.hbs frontmatter. The current archive.md.hbs does NOT reference archive_change.py (it was already removed from src), but the target/classes version still has it.
**Warning signs:** Build errors or hook-not-found runtime errors.

### Pitfall 3: Guard Matcher Scope Mismatch
**What goes wrong:** Guard hook fires for tools not in the agent's `tools:` list, creating dead code paths.
**Why it happens:** Copy-pasting guard from an agent with different tools.
**How to avoid:** Match guard's PreToolUse matcher exactly to the agent's `tools:` declaration. For summarizer (tools: Read, Bash, Write), matcher should be `"Read|Bash|Write"`. For archiver (tools: Read, Bash, Write), same pattern.
**Warning signs:** Guard code paths that can never execute.

### Pitfall 4: Summary.md Dependency Ordering
**What goes wrong:** Archive command tries to read summary.md but it doesn't exist because apply didn't generate it.
**Why it happens:** Summary generation is a new step in apply -- older changes won't have summaries.
**How to avoid:** Archiver MUST check for summary.md existence before proceeding. If missing, display a clear message: "Summary not found. Re-run `/judospec:apply <change-id>` to generate it." and exit with an error `<agent_result>`.
**Warning signs:** Archiver attempting to process non-existent files.

### Pitfall 5: CHANGELOG.md Date Grouping Race Condition
**What goes wrong:** Multiple changes archived on the same day create duplicate date headings.
**Why it happens:** Script appends entries without checking if a date heading already exists.
**How to avoid:** `manage_changelog.py` must check if a `## YYYY-MM-DD` heading already exists before creating a new one. If it exists, append the entry under the existing heading.
**Warning signs:** CHANGELOG.md has duplicate date sections.

### Pitfall 6: Git-Manager Failure in Archive
**What goes wrong:** git-manager fails to commit but archive state has already been set to `archived`.
**Why it happens:** State transition happens before git commit.
**How to avoid:** Per CONTEXT.md, use the `defer_to_user` pattern. If git-manager fails, use AskUserQuestion: let user choose between keeping archived status + manual commit, or reverting to applied state. The archive state transition should happen BEFORE git-manager dispatch (since the change IS archived regardless of commit), but recovery must be offered.
**Warning signs:** Change marked as archived but artifacts not committed.

## Code Examples

### Example 1: Archive Command Orchestrator Flow (archive.md.hbs)

```markdown
### Step 1: Resolve Change ID
(Same 3-step resolution as apply: argument > registry get-active > prompt user)

### Step 2: Validate Prerequisites
- Check change directory exists: judospec/changes/<CHANGE_ID>/
- Check summary exists: judospec/summaries/<CHANGE_ID>.md
  If missing: "Summary not found. Run /judospec:apply first." STOP.

### Step 3: Read Settings
SETTINGS=$(python3 .claude/scripts/update_settings.py --read)
Extract auto_commit.

### Step 4: Confirm with User
AskUserQuestion: "Archive change '<CHANGE_ID>'? This will:
  1. Merge knowledge into global research files
  2. Append CHANGELOG.md entry
  3. Move change to archived-changes/
  4. [Commit changes (auto_commit=true) | Skip commit (auto_commit=false)]
Proceed?"

### Step 5: Update Registry Phase
python3 .claude/scripts/judospec_registry.py update-phase --change-id "<CHANGE_ID>" --phase archived --status archived

### Step 6: Spawn Archiver Agent
Task: "Archive change: <CHANGE_ID>
  Agent: judo-archiver
  Change ID: <CHANGE_ID>"

Parse <agent_result>. On failure, escalate to user.

### Step 7: Move Change Directory
mkdir -p judospec/archived-changes
mv judospec/changes/<CHANGE_ID> judospec/archived-changes/<CHANGE_ID>

### Step 8: Git Commit (Conditional)
If auto_commit is true:
  Spawn judo-git-manager with file list.
  On failure: defer_to_user pattern.

### Step 9: Display Summary
```

### Example 2: Summarizer Dispatch in Apply (apply.md.hbs addition)

```markdown
### Step 10: Generate Change Summary

If apply completed successfully (at least some tasks completed):

1. Ensure summaries directory exists:
   mkdir -p judospec/summaries

2. Spawn judo-summarizer via Task:
   "Generate summary for change: <change-id>
    Agent: judo-summarizer
    Output: judospec/summaries/<change-id>.md

    Read the change artifacts and generate a structured summary."

3. Parse <agent_result>:
   - If status is "complete": display summary path
   - If status is "error": warn but don't block. Display:
     "Summary generation failed: <reason>. You can regenerate later."
```

### Example 3: Archiver Agent Output Schema

```xml
<agent_result>
  <agent>judo-archiver</agent>
  <status>complete</status>
  <artifacts>
    judospec/CHANGELOG.md
    judospec/research/model.md
    judospec/research/backend.md
  </artifacts>
  <reason>Archived change-id: merged 2 research files, appended changelog entry</reason>
</agent_result>
```

### Example 4: generate_summary.py CLI Usage

```bash
python3 .claude/scripts/generate_summary.py --change-id "customer-feature"
# Reads: judospec/changes/customer-feature/proposal.md
#         judospec/changes/customer-feature/tasks.md
#         judospec/changes/customer-feature/verification.md
# Writes: judospec/summaries/customer-feature.md
# Stdout: "Summary generated: judospec/summaries/customer-feature.md"
```

### Example 5: manage_changelog.py CLI Usage

```bash
# Bootstrap (creates CHANGELOG.md with header if it doesn't exist)
python3 .claude/scripts/manage_changelog.py --bootstrap

# Append entry (reads summary, formats changelog entry)
python3 .claude/scripts/manage_changelog.py --append \
  --change-id "customer-feature" \
  --date "2026-02-20"
# Reads: judospec/summaries/customer-feature.md
# Appends to: judospec/CHANGELOG.md
# Stdout: "Changelog entry appended for: customer-feature"
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `archive_change.py` Stop hook for state transition | Inline `judospec_registry.py update-phase` calls | Phase 17 (2026-02-19) | Hook deleted, command owns state |
| Simple Bash-only archive command | Task-dispatching orchestrator with agents | Phase 18 (this phase) | Archive becomes a rich pipeline step |
| No change summaries | `judospec/summaries/<id>.md` via judo-summarizer | Phase 18 (this phase) | Apply produces a summary artifact |
| No changelog | `judospec/CHANGELOG.md` via judo-archiver | Phase 18 (this phase) | Archival produces a project-level changelog |

**Deprecated/outdated:**
- `archive_change.py` Stop hook: Debug artifact, explicitly rejected. Will be deleted (template already removed from `src/`, only in `target/`).
- `phase_complete.py` Stop hook: Already deleted from `src/main/resources/` in earlier phases.
- Hook-based state transitions: Universally rejected per Phase 17 decisions.

## Open Questions

1. **Summarizer Read scope -- how restrictive?**
   - What we know: CONTEXT.md says "Read restricted to change `.md` files only"
   - What's unclear: The summarizer needs to read `judospec/changes/<id>/proposal.md`, `tasks.md`, `verification.md`. Should the guard enforce that the read path contains `judospec/changes/` AND ends with `.md`? Or just `.md`?
   - Recommendation: Guard should check that the path contains `judospec/` AND ends with `.md`. This covers both change artifacts and any future artifacts while blocking reads outside the judospec directory.

2. **Archiver Write scope -- summary-related paths**
   - What we know: CONTEXT.md says "Write restricted to summary-related paths only"
   - What's unclear: The archiver writes to `judospec/CHANGELOG.md` and `judospec/research/*.md` (global research merge). These aren't strictly "summary-related."
   - Recommendation: Guard should allow writes to paths matching: `judospec/CHANGELOG.md`, `judospec/research/*.md`, and `judospec/summaries/*.md`. Use path prefix checking rather than suffix-only.

3. **Global research merge strategy**
   - What we know: Archiver checks if global research files exist. If not, creates them. If they exist, "merges only relevant files."
   - What's unclear: How does the archiver determine which global research files are "relevant" to a given change? Does it read the change's research files and match by domain (model/backend/frontend)?
   - Recommendation: The archiver reads the change's `research/` directory. For each domain file that exists in the change (model.md, backend.md, frontend.md), it merges content into the corresponding global file at `judospec/research/`. If a global file doesn't exist, it calls `add_spec.py --global --topic "<change-id>" --mode replace` to bootstrap it first. The merge itself is the archiver agent's LLM work (not a script) since it requires understanding content to integrate intelligently.

4. **Summaries directory -- created by whom?**
   - What we know: Summaries go to `judospec/summaries/<change-id>.md`.
   - What's unclear: Should the directory be created by the summarizer agent, the generate_summary.py script, or the apply command?
   - Recommendation: `generate_summary.py` should create the directory with `mkdir -p` if it doesn't exist, consistent with how `add_spec.py` creates research directories.

## Sources

### Primary (HIGH confidence)
- Existing archive.md.hbs: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs` -- current 4-step archive implementation
- Existing apply.md.hbs: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` -- orchestrator pattern, git-manager dispatch, settings reading
- Existing agent templates: 13 agents in `.claude/agents/judo-*.md.hbs` -- frontmatter structure, hook wiring, Output Schema pattern
- Guard common module: `.claude/hooks/judospec/guards/guard_common.py.hbs` -- shared guard utilities
- Registry script: `.claude/scripts/judospec_registry.py.hbs` -- `update-phase` subcommand, `archive_change()` function
- YAML registry: `fullstack-project.yaml` -- template registration pattern with `conditionExpression`
- Research script: `.claude/scripts/add_spec.py.hbs` -- global research scaffolding
- Settings script: `.claude/scripts/update_settings.py.hbs` -- `--read` mode for workflow settings

### Secondary (MEDIUM confidence)
- 18-CONTEXT.md user decisions -- locked implementation choices
- STATE.md accumulated decisions -- Phase 12 (guard conventions), Phase 13 (zero inline Python), Phase 17 (inline state transitions)
- REQUIREMENTS.md -- traceability structure (no explicit Phase 18 requirements yet)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all components are existing patterns in this project
- Architecture: HIGH -- every artifact type (agent, guard, script, command) has 5+ existing examples to follow
- Pitfalls: HIGH -- based on documented project decisions and lessons learned from Phases 12-17

**Research date:** 2026-02-20
**Valid until:** 2026-03-20 (stable -- internal project patterns, not external dependencies)
