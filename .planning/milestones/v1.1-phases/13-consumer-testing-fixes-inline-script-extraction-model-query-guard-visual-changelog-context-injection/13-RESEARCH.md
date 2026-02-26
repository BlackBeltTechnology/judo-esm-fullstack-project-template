# Phase 13: Consumer Testing Fixes - Research

**Researched:** 2026-02-17
**Domain:** Template Python scripts, guard hooks, mermaid pipeline, orchestrator commands
**Confidence:** HIGH

## Summary

Phase 13 addresses four concrete issues found during consumer project testing in ~/webshop. All four areas involve existing template files (`.hbs`) in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`. The changes are localized to command templates, guard hook scripts, mermaid hook scripts, and the apply.md orchestrator. No new external dependencies are needed -- all work uses Python 3 stdlib, argparse, and the existing `judospec_registry.py` module.

The codebase already has 6 scripts in `.claude/scripts/` and 9 guard hooks in `.claude/hooks/judospec/guards/`. The phase extracts 9 inline Python snippets from 4 command templates into new scripts, adds 2 new guard hooks, refactors 2 existing guards, fixes a confirmed bug in `whole-model.py`, improves `strip.py` filtering, and adds a one-line context injection to `apply.md`.

**Primary recommendation:** Sequence work as: (1) script extraction (most files touched, enables cleanup), (2) model query guards (new scripts + refactor), (3) visual changelog fixes (2 targeted file changes), (4) backpropagator context injection (single command template change). Each is independently testable.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Inline Script Extraction
- Extract ALL 9 inline Python scripts from 4 command templates (apply, resume, proposal, config) to scripts/ directory
- **Zero inline Python in commands** -- every Python execution must call a pre-written script from scripts/
- Shared scripts: proposal + apply share identical "scan for active change" logic -- use a single shared script
- Consolidate: apply's two tasks.md update scripts (task completion + T-FINALIZE) into one `update_task_status.py` with `--change-id` and `--task-id` args
- Consolidate: resume's two registry scripts (list active changes + delete orphan) into one script with subcommands (`--list-active` / `--delete <id>`)
- **Eliminate settings.json reader from apply** -- commands and agents must NEVER know about settings. Settings are consumed only by hooks and scripts that inject their behavior. No command/agent needs a Python script that prints settings.json.
- Config command's settings writer also gets extracted to a script (no exemptions)
- Scripts that use the registry import `judospec_registry.py` as a direct Python import (not subprocess)
- All scripts use **argparse** for typed CLI arguments
- **snake_case naming convention** for ALL scripts -- also rename existing `add-spec.py` to `add_spec.py`

#### Model Query Guard
- **Allowlist approach**: only the base model path `model/<name>.model` is queryable via judo-cli. Everything else blocked.
- No agent should EVER query `-psm.model`, `-esm.model`, `-rdbms.model`, `-liquibase.model`, or any other suffixed model file
- **Two separate guard scripts**:
  1. `guard_model_read.py` -- universal .model file protection (Read/Grep/Write/Edit/Bash) using existing `guard_common.py` functions. Single broad matcher: `"Read|Grep|Write|Edit|Bash"`. Applied to ALL agents.
  2. `guard_model_query.py` -- judo-cli `-m` path allowlist. Only allows `model/<name>.model` as the `-m` argument. Applied only to agents with `judo-model-cli` skill preloaded.
- **Hooks live in agent/command frontmatter ONLY** -- NEVER in settings.json or global config
- Error message for blocked queries: "Blocked: only the base model file is queryable. Use `model/<name>.model`" + explain that derived models (psm, esm, rdbms, etc.) are queried via GraphQL namespaces (`{ psm { ... } }`, `{ esm { ... } }`, `{ asm { ... } }`, `{ rdbms { ... } }`, `{ ui { ... } }`) on the base model
- **Remove ui.model reference from frontend developer agent** -- no agent reads .model files
- **Consolidate existing model guards**: model-designer-guard.py and model-researcher-guard.py refactored to call `guard_model_read.py` first, then add agent-specific checks (Write path restrictions, etc.) on top

#### Visual Changelog Fixes
- **whole_model.py bug fix**: Remove `-q` flag from line 171 -- tested and confirmed: `-q` suppresses the `[INFO] Mermaid diagram:` marker that the hook relies on for parsing (tested in ~/webshop, fix works)
- **No stderr redirect stripping needed** -- testing proved `--mermaid` output goes to stdout, not stderr. `2>/dev/null` doesn't affect mermaid capture.
- **Hook error logging**: Log failures to `judospec/.logs/` (existing log directory) instead of silent exit 0
- **Entry cap**: 100 entries maximum, keep most recent, old entries discarded (not archived)
- **Skip null + empty entries**: strip.py must NOT log entries where JSON data is null OR mermaid diagram is just `%% No elements found` / `%% Error:`
- **Skip errors entirely**: only log entries with successful, useful mermaid diagrams -- VISUAL_CHANGELOG is a pure visual reference for users
- **Sanitize mermaid content**: strip.py removes lines starting with `[INFO]`, `[ERROR]`, `[WARN]`, or `{` from mermaid blocks before writing (prevents corrupted mermaid blocks)
- **Consistent format**: error entries are never written (skipped), so no format inconsistency to resolve

#### Backpropagator Context Injection
- Fix is in **apply.md orchestrator**, NOT in inject-change-context.py (no script changes)
- When dispatching backpropagator, apply.md adds `@judospec/changes/<change_id>/verification.md` to the Task prompt
- Include simple gap count summary: "Verifier found N gaps - see @verification.md for details"
- **Only dispatch backpropagator when verifier reports gaps** -- skip dispatch on clean verification (saves tokens)

### Claude's Discretion
- Exact script file names beyond the conventions discussed (snake_case, argparse, shared where noted)
- Internal structure of extracted scripts (error handling, logging patterns)
- How guard_model_read.py delegates to guard_common.py functions internally
- Mermaid sanitization regex patterns
- Entry rotation implementation in strip.py

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 stdlib | 3.12+ | All scripts (argparse, json, pathlib, re, sys, os) | Already used by all existing scripts and hooks |
| argparse | stdlib | CLI argument parsing for extracted scripts | Decision: all scripts use argparse for typed CLI arguments |
| judospec_registry.py | existing | SQLite registry access for session/change state | Existing shared module, scripts import it directly |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| guard_common.py | existing | Shared guard utilities (block/allow, .model protection) | All guard hooks import from it |
| Handlebars (.hbs) | 4.1.2 | Template engine for code generation | All generated files use `.hbs` templates |

### Alternatives Considered
None -- all decisions locked. The stack is the existing project stack.

## Architecture Patterns

### Current File Structure (scripts and hooks)
```
.claude/
  scripts/
    add-spec.py.hbs            # rename to add_spec.py.hbs
    get_tasks.py.hbs           # existing
    judospec_registry.py.hbs   # existing shared module
    parse_tasks.py.hbs         # existing
    resolve_tier.py.hbs        # existing
    update_state.py.hbs        # existing
  hooks/judospec/
    guards/
      guard_common.py.hbs      # existing shared utilities
      model-designer-guard.py.hbs     # refactor
      model-researcher-guard.py.hbs   # refactor
      backend-researcher-guard.py.hbs # existing (will get new hook)
      frontend-researcher-guard.py.hbs # existing (will get new hook)
      verifier-guard.py.hbs           # existing (will get new hook)
      backpropagator-guard.py.hbs     # existing (will get new hook)
      proposal-writer-guard.py.hbs    # existing (will get new hook)
      git-manager-guard.py.hbs        # existing (will get new hook)
    mermaid/
      inject.py.hbs            # existing (no changes)
      strip.py.hbs             # fix: filtering, sanitization, entry cap
      whole-model.py.hbs       # fix: remove -q flag
    context/
      inject-change-context.py.hbs  # no changes needed
```

### New Scripts to Create (post-extraction)
```
.claude/scripts/
  scan_active_change.py.hbs    # shared: proposal + apply change resolution
  update_task_status.py.hbs    # consolidated: apply task completion + T-FINALIZE
  manage_registry.py.hbs       # consolidated: resume list-active + delete-orphan
  update_settings.py.hbs       # extracted: config settings writer
```

### New Guard Hooks to Create
```
.claude/hooks/judospec/guards/
  guard_model_read.py.hbs      # universal .model file protection
  guard_model_query.py.hbs     # judo-cli -m path allowlist
```

### Pattern 1: Script Extraction Pattern
**What:** Move inline Python from command `.md.hbs` templates to standalone `.py.hbs` script files
**When to use:** Any time a command template contains `python3 -c "..."` blocks

**Current pattern (inline):**
```markdown
### Step 3: Read Settings

Use Bash inline Python to read `.claude/settings.json`:

\`\`\`bash
python3 -c "
import json, os
from pathlib import Path
settings_path = Path(os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd())) / '.claude' / 'settings.json'
...
"
\`\`\`
```

**Target pattern (extracted):**
```markdown
### Step 3: Read Settings

Read settings from `.claude/settings.json`:

\`\`\`bash
python3 .claude/scripts/read_settings.py
\`\`\`
```

**Script template pattern:**
```python
#!/usr/bin/env python3
"""
Script description.
Generated from judo-esm-fullstack-project-template.
"""
import argparse
import json
import os
import sys
from pathlib import Path

def main():
    parser = argparse.ArgumentParser(description="...")
    parser.add_argument("--change-id", required=False, help="Change ID")
    args = parser.parse_args()

    # Script logic here

if __name__ == "__main__":
    main()
```

### Pattern 2: Guard Hook Delegation Pattern
**What:** New universal guard hook that existing agent-specific guards delegate to
**When to use:** When multiple guards share identical protection logic

**Current pattern (duplicated in each guard):**
```python
# In model-designer-guard.py, model-researcher-guard.py, etc.
from guard_common import check_model_file_access, check_bash_model_access
# ... duplicated logic for .model file protection
```

**Target pattern (delegation):**
```python
# guard_model_read.py -- universal .model protection
from guard_common import (
    parse_hook_input, validate_required_fields,
    check_model_file_access, check_bash_model_access,
    allow_response, block_response,
)

def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)

    # Universal .model file protection
    check_model_file_access(tool_name, tool_input)
    if tool_name == "Bash":
        check_bash_model_access(tool_input.get("command", ""))

    allow_response()
```

**Agent frontmatter hooks then stack:**
```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_query.py"
    - matcher: "Read|Bash|Write|Grep"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-designer-guard.py"
```

### Pattern 3: Mermaid Content Sanitization
**What:** Clean mermaid diagram content before writing to VISUAL_CHANGELOG.md
**When to use:** In strip.py before appending entries

```python
def sanitize_mermaid(content: str) -> str:
    """Remove log prefix lines and JSON fragments from mermaid blocks."""
    lines = content.split("\n")
    clean = []
    for line in lines:
        stripped = line.strip()
        if stripped.startswith("[INFO]") or stripped.startswith("[ERROR]") or stripped.startswith("[WARN]") or stripped.startswith("{"):
            continue
        clean.append(line)
    return "\n".join(clean)
```

### Anti-Patterns to Avoid
- **Inline Python in command templates:** Commands should call pre-written scripts, never contain Python code blocks. Settings especially must NEVER be read by commands/agents directly.
- **Global hook configuration:** Hooks live in agent/command frontmatter ONLY, never in settings.json.
- **Agent reading .model files:** No agent should ever read .model XML directly -- use CLI queries only.
- **Querying derived models:** Never use judo-cli with `-m` pointing to `-psm.model`, `-esm.model`, etc. Always query the base model and use GraphQL namespaces.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| .model file protection | Custom logic per guard | `guard_common.py` functions (check_model_file_access, check_bash_model_access) | Already handles Read/Grep/Write/Edit/Bash with edge cases |
| Registry access | Raw SQLite queries | `judospec_registry.py` module functions | Handles concurrent writes, self-healing, exponential backoff |
| Hook input parsing | Manual JSON parsing | `guard_common.parse_hook_input()` | Fail-closed on parse errors, standard format |
| Argument parsing | Manual sys.argv parsing | `argparse` stdlib module | Typed arguments, help text, validation built-in |

**Key insight:** The existing `guard_common.py` already has all the building blocks needed for the new guards. `guard_model_read.py` is essentially a thin wrapper that calls existing functions. `guard_model_query.py` is the only genuinely new logic (CLI `-m` path validation).

## Common Pitfalls

### Pitfall 1: Breaking Hook Execution Order
**What goes wrong:** Claude Code executes PreToolUse hooks in order. If a universal guard (guard_model_read.py) is added AFTER an agent-specific guard, the agent-specific guard might allow something the universal guard should block.
**Why it happens:** Hook matchers fire in declaration order in frontmatter YAML.
**How to avoid:** Always list guard_model_read.py FIRST in PreToolUse hooks, then guard_model_query.py, then agent-specific guards. The first hook to exit(2) blocks the tool call.
**Warning signs:** An agent successfully reads a .model file or queries a derived model despite guards being present.

### Pitfall 2: Settings.json Elimination Incompleteness
**What goes wrong:** Removing the settings reader from apply.md but leaving settings references in the command's step descriptions.
**Why it happens:** apply.md has multiple references to settings values (supervision_level, max_concurrent, max_iterations, auto_commit) in its step descriptions and step 3.
**How to avoid:** When eliminating the settings reader, also update step descriptions to explain that settings are consumed by hooks/scripts transparently. The command still needs to reference these values conceptually but must not read them.
**Warning signs:** Command template still contains `python3 -c "` or `settings.json` references in Bash blocks.
**IMPORTANT NOTE:** The decision says "Eliminate settings.json reader from apply". But apply.md currently uses settings values (supervision_level, max_concurrent) to drive its own orchestration logic (e.g., "if supervision_level >= 2, use AskUserQuestion"). The settings reader cannot simply be removed without rethinking how the orchestrator gets these values. This is a tension between the decision and the current architecture. **Recommendation:** The planner should clarify whether (a) settings are still read but via a script call rather than inline Python, or (b) settings-driven orchestrator logic is moved to hooks entirely. Option (a) is simpler and aligns with "extract inline Python to scripts/".

### Pitfall 3: whole-model.py -q Flag Context
**What goes wrong:** Removing `-q` but not understanding the full CLI command structure.
**Why it happens:** The command on line 170-171 is: `"java", "-jar", str(jar_path), "-m", str(model_path), "--mermaid", "graphql", "-q", WHOLE_MODEL_QUERY`. The `-q` flag is for `graphql -q <query>` (query argument). Removing it changes command semantics.
**How to avoid:** The fix is to remove ONLY the `-q` string from the cmd list at line 171, keeping WHOLE_MODEL_QUERY as a positional argument. Verify the CLI accepts the query as a positional arg after `graphql` without `-q`.
**Warning signs:** CLI errors about missing query argument after removing `-q`.
**CRITICAL NOTE:** On closer inspection, line 171 constructs: `[..., "--mermaid", "graphql", "-q", WHOLE_MODEL_QUERY]`. The `-q` is the query flag for the `graphql` subcommand. Removing it means the query string becomes a positional argument. The user's testing confirmed this works. But the planner should verify whether the fix is "remove `-q`" or "replace `-q` with an alternative flag".

### Pitfall 4: strip.py Entry Cap Race Condition
**What goes wrong:** Multiple concurrent agents generate mermaid output, and the 100-entry cap logic truncates entries mid-write.
**Why it happens:** strip.py appends to VISUAL_CHANGELOG.md and multiple agents can trigger it simultaneously (agents run in parallel waves).
**How to avoid:** Implement entry cap as a post-write rotation: after appending, count entries (delimited by `## [` headings), remove oldest entries beyond 100. Use file locking or accept eventual consistency (100 is a soft cap).
**Warning signs:** VISUAL_CHANGELOG.md has corrupted entries or inconsistent formatting.

### Pitfall 5: Template Registration for New Scripts
**What goes wrong:** New script .hbs files created but not registered in fullstack-project.yaml, so they are not generated in consumer projects.
**Why it happens:** Easy to forget the YAML registration step when creating new templates.
**How to avoid:** Every new `.hbs` file in `.claude/scripts/` needs a corresponding entry in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"` and `permission: rwxrwx---`.
**Warning signs:** Scripts exist in template but are missing from generated consumer projects.

### Pitfall 6: Handlebars Template Variables in Python Scripts
**What goes wrong:** New Python scripts that need the model name (e.g., for `model/<name>.model` path) must use `{{ "{{" }} model.name {{ "}}" }}` Handlebars syntax, which looks wrong in Python.
**Why it happens:** All `.hbs` files are processed by Handlebars before deployment. Python scripts that reference project-specific paths need template variables.
**How to avoid:** Look at existing scripts (e.g., `whole-model.py.hbs` line 166: `model_path = get_project_dir() / "model" / "{{ model.name }}.model"`) for the correct pattern. The `guard_model_query.py` script will need `{{ model.name }}` to know the allowed base model path.
**Warning signs:** Script references a hardcoded model name or has unresolved `{{ model.name }}` in generated output.

## Code Examples

### Example 1: Existing Script Registration in fullstack-project.yaml
```yaml
  - name: .claude/scripts/parse_tasks.py
    pathExpression: "'.claude/scripts/parse_tasks.py'"
    templateName: .claude/scripts/parse_tasks.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```
Source: `fullstack-project.yaml` lines 1177-1182

### Example 2: Agent Frontmatter with Stacked Hooks
```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-designer-guard.py"
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/inject.py"
```
Source: `judo-model-designer.md.hbs` lines 9-17

### Example 3: whole-model.py Bug Location (line 168-171)
```python
    cmd = [
        "java", "-jar", str(jar_path),
        "-m", str(model_path),
        "--mermaid", "graphql", "-q", WHOLE_MODEL_QUERY
    ]
```
Source: `whole-model.py.hbs` lines 168-172. Fix: remove `"-q"` from the list.

### Example 4: strip.py Valid Mermaid Check (current)
```python
def is_valid_mermaid(content: str) -> bool:
    """Check if content looks like valid mermaid diagram, not an error message."""
    if not content:
        return False
    stripped = content.strip()
    error_patterns = ["Error:", "error:", "Exception:", "Validation error", "%% Error:"]
    for pattern in error_patterns:
        if pattern in stripped:
            return False
    valid_starts = [
        "classDiagram", "flowchart", "sequenceDiagram", "stateDiagram",
        "erDiagram", "gantt", "pie", "graph ", "graph\n",
    ]
    return any(stripped.startswith(start) for start in valid_starts)
```
Source: `strip.py.hbs` lines 109-125. Needs enhancement: add `%% No elements found` to error_patterns.

### Example 5: Backpropagator Dispatch in apply.md (current Step 8)
```markdown
  1. Spawn judo-change-backpropagator via Task:

     "Fix verification gaps for change: <change-id>

      Analyze verification.md for gaps and:
      1. Append a '## Gap Fixes (Retry <retry_count + 1>)' section to proposal.md
      2. Add fix tasks to tasks.md with appropriate agent assignments

      Output destination: judospec/changes/<change-id>/"
```
Source: `apply.md.hbs` lines 658-666. Fix: Add `@judospec/changes/<change_id>/verification.md` reference and gap count summary to the prompt.

### Example 6: guard_common.py check_model_file_access (reusable)
```python
def check_model_file_access(tool_name: str, tool_input: dict) -> None:
    """Universal .model file protection."""
    if tool_name == "Read":
        check_read_model_file(tool_input)
    elif tool_name == "Grep":
        check_grep_model_file(tool_input)
    elif tool_name in ("Write", "Edit"):
        check_write_model_file(tool_input)
```
Source: `guard_common.py.hbs` lines 285-298. The new `guard_model_read.py` wraps this + `check_bash_model_access`.

## Inline Script Inventory (Complete)

### apply.md.hbs -- 4 inline Python blocks
| # | Location | Purpose | Extraction Target |
|---|----------|---------|-------------------|
| 1 | Step 2 (lines 166-177) | Scan meta.json for active change | `scan_active_change.py --fallback-scan` (shared with proposal) |
| 2 | Step 3 (lines 208-219) | Read settings.json | **ELIMINATE** per decision: settings consumed by hooks only |
| 3 | Step 5e (lines 316-330) | Update tasks.md on task completion | `update_task_status.py --change-id X --task-id TX --status completed` |
| 4 | Step 6 (lines 516-528) | Update tasks.md for T-FINALIZE | `update_task_status.py --change-id X --task-id T-FINALIZE --status completed` (same script as #3) |

### proposal.md.hbs -- 1 inline Python block
| # | Location | Purpose | Extraction Target |
|---|----------|---------|-------------------|
| 5 | Step 2 (lines 126-137) | Scan meta.json for active change | `scan_active_change.py --fallback-scan` (shared with apply) |

### resume.md.hbs -- 2 inline Python blocks
| # | Location | Purpose | Extraction Target |
|---|----------|---------|-------------------|
| 6 | Step 3 (lines 175-182) | List active changes from registry | `manage_registry.py --list-active` |
| 7 | Orphan handling (lines 488-499) | Delete orphaned change from registry | `manage_registry.py --delete <id>` |

### config.md.hbs -- 1 inline Python block
| # | Location | Purpose | Extraction Target |
|---|----------|---------|-------------------|
| 8 | Step 2a (lines 58-70) | Update settings.json tier | `update_settings.py --tier <name> --model <model>` |

### research.md.hbs -- 1 inline Python block (potential)
| # | Location | Purpose | Extraction Target |
|---|----------|---------|-------------------|
| 9 | Step 2 (similar to apply/proposal) | Scan meta.json for active change | `scan_active_change.py --fallback-scan` (shared) |

**Total: 9 inline Python blocks across 4-5 commands, consolidating to 4 new scripts.**

## Agent-Skill-Guard Mapping

### Agents with judo-model-cli (read-write)
| Agent | Skill | Current Guard | New Guards Needed |
|-------|-------|--------------|-------------------|
| judo-model-designer | judo-model-cli | model-designer-guard.py | guard_model_read.py + guard_model_query.py |

### Agents with judo-model-cli-readonly
| Agent | Skill | Current Guard | New Guards Needed |
|-------|-------|--------------|-------------------|
| judo-verifier | judo-model-cli-readonly | verifier-guard.py | guard_model_read.py + guard_model_query.py |
| judo-model-researcher | judo-model-cli-readonly | model-researcher-guard.py | guard_model_read.py + guard_model_query.py |
| judo-backend-developer | judo-model-cli-readonly | (none) | guard_model_read.py + guard_model_query.py |
| judo-frontend-developer | judo-model-cli-readonly | (none) | guard_model_read.py + guard_model_query.py |
| judo-backend-researcher | judo-model-cli-readonly | backend-researcher-guard.py | guard_model_read.py + guard_model_query.py |
| judo-frontend-researcher | judo-model-cli-readonly | frontend-researcher-guard.py | guard_model_read.py + guard_model_query.py |
| judo-integration-testing | judo-model-cli-readonly | (none) | guard_model_read.py + guard_model_query.py |

### Agents without model-cli skill (guard_model_read.py only)
| Agent | Current Guard | New Guards Needed |
|-------|--------------|-------------------|
| judo-change-backpropagator | backpropagator-guard.py | guard_model_read.py |
| judo-proposal-writer | proposal-writer-guard.py | guard_model_read.py |
| judo-research-summarizer | (none) | guard_model_read.py |
| judo-git-manager | git-manager-guard.py | guard_model_read.py |
| judo-e2e-testing | (none) | guard_model_read.py |

### Frontend Developer ui.model Reference
The `judo-frontend-developer.md.hbs` contains a reference at line 50:
```
- `Execute frontend task: extract-ui Path: application/frontend-react/model/ui.model`
```
This must be removed per the decision: "no agent reads .model files."

## Guard Refactoring Detail

### model-designer-guard.py Refactoring
Currently: contains .model file protection + judo-cli.jar allowlisting + shell metachar rejection
After: removes .model file protection (handled by guard_model_read.py), keeps:
- judo-cli.jar command allowlisting (agent-specific)
- Shell metacharacter rejection (agent-specific)
- Supervision level gating (agent-specific)

### model-researcher-guard.py Refactoring
Currently: contains .model file protection + Bash whitelist + Write path restriction + judo-cli.jar check
After: removes .model file protection (handled by guard_model_read.py), keeps:
- Bash command whitelist (agent-specific)
- Write path restriction to `research/model.md` (agent-specific)
- judo-cli.jar reference check (agent-specific)
- Supervision level gating (agent-specific)

### Other Guards (backend-researcher, frontend-researcher, verifier, backpropagator, proposal-writer)
These already call `check_model_file_access()` from guard_common.py. With guard_model_read.py handling .model protection universally, these guards can remove their `check_model_file_access()` calls -- but keeping them is harmless (defense in depth). Decision is Claude's discretion.

## Visual Changelog Pipeline

### Current Flow
```
Agent runs CLI query
  -> inject.py (PreToolUse): adds --mermaid flag to graphql commands
  -> CLI executes with --mermaid
  -> strip.py (PostToolUse): captures mermaid from output, appends to VISUAL_CHANGELOG.md
  -> whole-model.py (SubagentStop/Stop): generates full model diagram to MODEL_OVERVIEW.md
```

### Issues Found
1. **whole-model.py line 171**: `-q` flag suppresses `[INFO] Mermaid diagram:` marker. Fix: remove `"-q"` from cmd list.
2. **strip.py**: Does not filter null/empty entries, does not sanitize mermaid content, has no entry cap.
3. **No error logging**: Both scripts silently exit 0 on failure.

### Fixes Needed
1. **whole-model.py**: Remove `"-q"` from line 171 cmd list
2. **strip.py**:
   - Add `%% No elements found` to `is_valid_mermaid()` error_patterns
   - Add mermaid content sanitization (remove `[INFO]`, `[ERROR]`, `[WARN]`, `{` lines)
   - Add 100-entry cap with oldest-first eviction
   - Add error logging to `judospec/.logs/` directory
   - Skip entries where mermaid is null or invalid

## Backpropagator Context Injection

### Current State
In apply.md Step 8 (line 658-666), the backpropagator is dispatched with:
```
"Fix verification gaps for change: <change-id>

 Analyze verification.md for gaps and:
 1. Append a '## Gap Fixes (Retry <retry_count + 1>)' section to proposal.md
 2. Add fix tasks to tasks.md with appropriate agent assignments

 Output destination: judospec/changes/<change-id>/"
```

The inject-change-context.py hook already auto-injects `@proposal.md`, `@tasks.md`, etc. But it does NOT inject `@verification.md` because `verification.md` is not in the `CONTEXT_FILES` list (line 26-35 of inject-change-context.py).

### Fix Options
**Option A (recommended):** Add verification.md to the explicit `@` reference in apply.md's backpropagator Task prompt. This is the locked decision: fix is in apply.md, not in the hook.

**Option B (rejected by decision):** Add `verification.md` to inject-change-context.py's CONTEXT_FILES list.

### Implementation
In apply.md Step 8 retry loop item 1, change the Task prompt to:
```
"Fix verification gaps for change: <change-id>

 @judospec/changes/<change-id>/verification.md
 Verifier found N gaps - see @verification.md for details

 Analyze verification.md for gaps and:
 ..."
```

Also add conditional dispatch: only spawn backpropagator when `<gaps>` is present in verifier result (this is already partially in the current flow but needs to be explicit).

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Inline Python in commands | Extracted scripts with argparse | Phase 13 | All 4 commands cleaned up |
| Duplicated .model protection per guard | Universal guard_model_read.py | Phase 13 | Single source of truth |
| No CLI -m path validation | guard_model_query.py allowlist | Phase 13 | Prevents derived model queries |
| Noisy VISUAL_CHANGELOG | Filtered, sanitized, capped | Phase 13 | Clean visual reference |
| Manual verification.md injection | Auto-injected via apply.md prompt | Phase 13 | Backpropagator has full context |

**Deprecated/outdated:**
- `add-spec.py` filename: rename to `add_spec.py` (snake_case convention)
- Inline `python3 -c "..."` blocks in command templates: replaced by script calls

## Open Questions

1. **Settings elimination tension**
   - What we know: Decision says "Eliminate settings.json reader from apply". Apply.md currently uses settings values (supervision_level, max_concurrent, max_iterations, auto_commit) to drive orchestration logic in steps 3, 5, 7, 8, 9.
   - What's unclear: Does "eliminate" mean (a) replace inline Python with a script call that returns the values, or (b) move ALL settings-driven logic to hooks? Option (b) would be a much larger architectural change.
   - Recommendation: Interpret as option (a) -- extract to a script, keeping the command's orchestration logic intact. The decision's intent is "zero inline Python" + "commands don't read settings directly via Python blocks". A script call (`python3 .claude/scripts/read_settings.py`) satisfies both constraints. But note: the decision also says "commands and agents must NEVER know about settings" which could mean option (b). **The planner must resolve this ambiguity.**

2. **whole-model.py `-q` flag semantics**
   - What we know: User tested and confirmed removing `-q` fixes the issue. The `[INFO] Mermaid diagram:` marker appears when `-q` is absent.
   - What's unclear: Whether the CLI accepts the query as a positional argument without `-q`, or whether the command structure needs restructuring.
   - Recommendation: Test in the plan verification step: `java -jar judo-cli.jar -m model/X.model --mermaid graphql '{ esm { ... } }'` (query as positional arg). If this fails, use `--query` long form instead.

3. **judospec/.logs/ directory**
   - What we know: Decision says "Log failures to judospec/.logs/ (existing log directory)".
   - What's unclear: Research found no references to `judospec/.logs/` in the codebase (Grep returned no matches). This may be a directory that exists in the consumer project but not in the template.
   - Recommendation: Create the directory in the logging code (`mkdir -p` equivalent via `Path.mkdir(parents=True, exist_ok=True)`). The template may need a `.gitkeep` or the scripts should create it on demand.

## Sources

### Primary (HIGH confidence)
- Direct codebase inspection of all template files listed in this document
- `apply.md.hbs`, `resume.md.hbs`, `proposal.md.hbs`, `config.md.hbs` -- inline Python blocks enumerated
- `guard_common.py.hbs` -- shared guard utilities API documented
- `model-designer-guard.py.hbs`, `model-researcher-guard.py.hbs` -- current guard structure analyzed
- `whole-model.py.hbs` line 171 -- `-q` flag bug confirmed by code inspection
- `strip.py.hbs` -- current filtering logic analyzed
- `inject-change-context.py.hbs` -- CONTEXT_FILES list confirmed (no verification.md)
- All 13 agent `.md.hbs` files -- frontmatter hooks and skills mapped
- `fullstack-project.yaml` -- template registration patterns confirmed

### Secondary (MEDIUM confidence)
- User's consumer testing results from ~/webshop (referenced in CONTEXT.md decisions)
- User's confirmation that `-q` removal fixes whole-model.py (tested live)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all Python stdlib, no new dependencies, patterns established
- Architecture: HIGH -- all patterns observed in existing codebase, just extracting/refactoring
- Pitfalls: HIGH -- identified from direct code analysis, settings tension flagged as open question
- Inline script inventory: HIGH -- complete enumeration from reading all 4 command templates
- Guard mapping: HIGH -- complete enumeration from reading all 13 agent files

**Research date:** 2026-02-17
**Valid until:** 2026-03-17 (stable internal codebase, no external dependency changes)
