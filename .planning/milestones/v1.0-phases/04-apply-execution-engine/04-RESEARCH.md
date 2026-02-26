# Phase 4: Apply Execution Engine - Research

**Researched:** 2026-02-10 (exhaustive analysis of all commands, agents, hooks, scripts, and state.md WIP items)
**Domain:** Claude Code task-based orchestration, wave execution, model finalization, verification delegation, backpropagation retry, git delegation
**Confidence:** HIGH

## Summary

Phase 4 transforms the `/judospec:apply` command from a frontmatter-only phase marker into the full execution engine for the JUDOSPEC pipeline. Currently, `apply.md.hbs` has 17 lines total: YAML frontmatter with `disallowedTools: [Read, Write, Edit]` and two Stop hooks (`register_change.py` + `phase-complete.py`). The command body is completely empty -- no markdown content exists below the frontmatter separator.

The execution engine must implement five major subsystems: (1) task-based wave execution that reads `tasks.md`, creates `TaskCreate` entries with `blockedBy` dependencies, and polls `TaskList` to dispatch domain-specific agents for unblocked tasks; (2) model finalize sequence triggered by the T-FINALIZE sentinel task (validate ESM, transform, validate derived, save, build); (3) verification delegation to `judo-verifier` with supervision-level-controlled flow; (4) backpropagation retry loop via `judo-change-backpropagator` with max 3 retries; and (5) git delegation to `judo-git-manager` for phase-complete commits.

All agents, guard hooks, and supporting infrastructure already exist from Phase 2. The proposal command and `tasks.md` format already exist from Phase 3. The context injection hook (`inject-change-context.py`) already injects `proposal.md` and `tasks.md` into Task prompts. The `register_change.py` Stop hook already maps `judospec:apply` to the `apply` phase. The `phase-complete.py` Stop hook already updates the registry on completion. This phase is exclusively about writing the command body (markdown orchestrator instructions) inside the existing `apply.md.hbs` template, plus updating its frontmatter to add the PreToolUse context injection hook, and refactoring the two lifecycle hooks to delegate git operations to `judo-git-manager` instead of calling `git add -A && git commit` directly.

**Primary recommendation:** Write the complete command body as orchestrator instructions following the exact same pattern as `research.md.hbs` and `proposal.md.hbs` (Task Management Protocol, settings-driven limits, step-by-step instructions). The command needs a PreToolUse hook on Task (for context injection) and `disable-model-invocation: true` added to frontmatter. Refactor `phase-complete.py` and `archive-change.py` to output affected file lists instead of auto-committing, with the orchestrator delegating to `judo-git-manager`.

## Standard Stack

### Core
| Library/Tool | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Handlebars | 4.1.2 (via jknack) | Template engine for `.hbs` files | Maven dependency; all templates use this |
| Claude Code Command Frontmatter | N/A | YAML frontmatter defining command config | Native Claude Code feature |
| Claude Code Task Tools | N/A | TaskCreate/TaskUpdate/TaskList/TaskGet | Native Claude Code feature for orchestration |
| fullstack-project.yaml | N/A | Template registry for code generation | Already registered for apply.md.hbs |

### Supporting
| Tool | Purpose | When to Use |
|------|---------|-------------|
| `inject-change-context.py` | Auto-injects `@path` references into Task prompts | PreToolUse hook on Task tool -- **must be added to apply frontmatter** |
| `register_change.py` | Registers change session in registry | Stop hook -- already registered on apply |
| `phase-complete.py` | Updates registry on apply completion | Stop hook -- already registered on apply; **needs refactoring** |
| `settings.json` | Configuration: `supervision_level`, `max_concurrent`, `max_iterations`, `auto_commit` | Read via Bash script at command startup |
| `tasks.md` | Machine-readable YAML task plan from proposal | Read via Bash to parse task entries |
| All Tier 3 agents | Domain execution agents | Spawned via Task tool for wave execution |
| `judo-verifier` | Verification subagent | Spawned after all tasks complete |
| `judo-change-backpropagator` | Fix task creator | Spawned when verification finds gaps |
| `judo-git-manager` | Commit delegation | Spawned for phase-complete commits |
| `@.claude/rules/xml-rule.md` | XML delegation rule | Referenced in command body for XML output guidance |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Parsing tasks.md via inline Python in Bash | Using a dedicated `parse_tasks.py` script | Inline Python is consistent with research/resume command patterns and avoids a new script file |
| Polling TaskList in a loop | Using TaskGet for individual task status | TaskList returns all tasks in one call, more efficient for wave detection |
| Refactoring lifecycle hooks to output file lists | Keeping direct git add/commit in hooks | Refactoring aligns with WIP #14 (judo-git-manager), but hooks currently work; could defer git-manager delegation to a later phase if needed |

## Architecture Patterns

### File Layout for Phase 4

All templates live under:
```
judo-esm-fullstack-project-template-root/src/main/resources/
```

Modified files:
```
.claude/
  commands/judospec/
    apply.md.hbs                    # MODIFY - Add command body + update frontmatter (04-01 through 04-05)
.claude/
  hooks/judospec/lifecycle/
    phase-complete.py.hbs           # MODIFY - Refactor from direct git to file list output (04-05)
    archive-change.py.hbs           # MODIFY - Refactor from direct git to file list output (04-05)
```

No new files needed (all agents, guards, and hooks already exist from Phase 2).

### Pattern 1: Command Orchestrator Sandbox (Complete Apply Frontmatter)

**What:** The apply command must follow the orchestrator sandbox pattern exactly like research and proposal commands.

**Current apply.md.hbs frontmatter (17 lines total):**
```yaml
---
description: Apply a JUDOSPEC change
argument-hint: "<change-id>"
user-invocable: true
disallowedTools:
  - Read
  - Write
  - Edit
hooks:
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/lifecycle/phase-complete.py"
---
```

**Required frontmatter additions:**
1. `disable-model-invocation: true` -- consistent with research and proposal commands
2. PreToolUse hook on Task for context injection -- same as research and proposal commands

**Target frontmatter:**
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
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject-change-context.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/lifecycle/phase-complete.py"
---
```

**Source:** Direct analysis of `research.md.hbs` and `proposal.md.hbs` frontmatter patterns.

### Pattern 2: Task Management Protocol Section

**What:** Every orchestrator command starts with a Task Management Protocol section. This is mandatory and follows a strict structure.

**Source:** Direct analysis of research.md.hbs (lines 28-94) and proposal.md.hbs (lines 28-83).

The apply command needs MORE tasks than research (8 tasks) or proposal (5 tasks) because it orchestrates a multi-phase execution:

```
TaskCreate calls (execute sequentially):
1. "Parse command arguments and flags"
2. "Resolve active change"
3. "Read and parse tasks.md"
4. "Create TaskCreate entries with dependencies"
5. "Execute wave loop"
6. "Run model finalize sequence" (conditional: only if T-FINALIZE present)
7. "Run verification" (conditional: respects --skip-verify flag)
8. "Handle verification results and backpropagation" (conditional: only if gaps found)
9. "Delegate git commit" (conditional: respects auto_commit setting)
10. "Display completion summary"
```

**Key difference from research/proposal:** The apply command has conditional tasks (model finalize only runs if model tasks exist, verification controlled by flags, backpropagation only on failures). The Task Management Protocol section must describe this conditionality.

### Pattern 3: Wave Execution Engine (Core Algorithm)

**What:** The apply command reads `tasks.md`, creates TaskCreate entries with blockedBy dependencies, then executes waves by polling TaskList and spawning agents for unblocked tasks.

**Source:** openspec/state.md WIP #4, verified against Claude Code's native task system behavior.

**Algorithm:**
```
1. Parse tasks.md (YAML) via Bash inline Python
2. For each task in tasks.md:
   - TaskCreate with subject, description (from task subject + agent context), activeForm
   - Store ID mapping: tasks.md T-id -> TaskCreate new-id
3. After all created, set blockedBy dependencies via TaskUpdate (using ID mapping)
4. Enter wave loop:
   a. Call TaskList to get current state
   b. Find tasks with status=pending AND all blockedBy=completed (unblocked tasks)
   c. For each unblocked task (up to max_concurrent):
      - TaskUpdate(status: in_progress)
      - Spawn agent via Task tool with appropriate prompt
      - Wait for agent completion
      - Parse <agent_result> XML
      - TaskUpdate(status: completed) if success
      - On failure: mark task as "failed" (leave in_progress, note failure)
   d. Check for T-FINALIZE: if T-FINALIZE becomes unblocked AND all its blockedBy are completed,
      run model finalize sequence before marking T-FINALIZE complete
   e. Repeat until all tasks completed OR failure/deadlock detected
5. Cascade failure: if a task fails, mark all tasks that depend on it (transitively) as failed
6. Deadlock detection: if 3 consecutive TaskList calls return identical results, report deadlock
```

**Task ID mapping (critical detail):** `tasks.md` uses identifiers like T1, T2, T-FINALIZE. Claude Code's TaskCreate returns session-scoped numeric IDs (1, 2, 3...). The command must maintain a mapping table `{ "T1": "7", "T2": "8", "T-FINALIZE": "9" }` and translate all `blockedBy` references through this mapping before calling `TaskUpdate(addBlockedBy: ...)`.

This is the exact same pattern used by `/judospec:resume` for Clone & Hydrate (see resume.md.hbs Step 4).

**Agent dispatch prompt format:**
```
Execute task: <subject from tasks.md>

Agent: <agent-name>
Task ID: <original T-id from tasks.md>

<task description/instructions>

When complete, output an <agent_result> XML element.
```

The context injection hook will automatically prepend `@path` references for change context files (proposal.md, tasks.md, research.md, etc.).

### Pattern 4: T-FINALIZE Sentinel and Model Finalize Sequence

**What:** The T-FINALIZE sentinel task is a special task in `tasks.md` that triggers the model finalization sequence. It is created by the proposal-writer when model tasks exist.

**Source:** openspec/state.md WIP #20, `judo-proposal-writer.md.hbs` T-FINALIZE rules, `judo-model-designer.md.hbs` CLI patterns.

**T-FINALIZE detection:** When parsing `tasks.md`, if any task has `id: T-FINALIZE`, the command knows model finalization is required. The T-FINALIZE task in `tasks.md` has `agent: judo-model-designer` and `blockedBy: [all model task IDs]`.

**Model finalize sequence (6 steps):**
```
1. validate ESM    -> judo_cli graphql '{ esm { _validation { errors { message } } } }'
2. transform       -> judo_cli transform (or ./judo.sh build model)
3. validate derived -> judo_cli graphql '{ psm { _validation { errors { message } } } }'
4. verify          -> judo_cli graphql (confirm expected entities exist in PSM/RDBMS)
5. save            -> judo_cli save
6. build           -> ./judo.sh build > judospec/changes/<id>/logs/build.log 2>&1
```

**Build log management (WIP #20/MODEL-03):**
- Redirect build stdout/stderr to `judospec/changes/<id>/logs/build.log`
- Only return to orchestrator: exit code + last 20 lines (`tail -20 build.log`)
- This prevents filling the orchestrator's context window with build output
- On failure, agents can `grep`/`read` the full build.log

**Implementation:** The orchestrator spawns `judo-model-designer` via Task for the finalize sequence, passing the 6-step list as the task prompt. The model-designer has `judo-model-cli` skill loaded and knows how to run these commands. Alternatively, the orchestrator can run each step sequentially by spawning separate Task calls, but this is less efficient -- a single Task with the full sequence is better since the model-designer agent can handle the sequence autonomously.

**Finalize failure handling (MODEL-04):** If any finalize step fails, all tasks that list T-FINALIZE in their `blockedBy` (i.e., all code tasks) are cascade-failed. The orchestrator does NOT proceed to code tasks.

### Pattern 5: Verification and Supervision Levels

**What:** After all tasks complete, the command spawns `judo-verifier` to check acceptance criteria. The verification flow is controlled by `supervision_level` from `settings.json`.

**Source:** openspec/state.md WIP #3, `judo-verifier.md.hbs`, `settings.json.hbs`.

**Supervision levels:**
| Level | Name | Verification Behavior |
|-------|------|----------------------|
| 0 | auto | Verifier runs automatically, returns results |
| 1 | errors-only | Verifier runs automatically, only pauses on failure |
| 2 | phase-boundary | AskUserQuestion before running verification |
| 3 | debug | Skip verification, return control to user |

**Flags:**
- `--user-check`: Forces level 3 behavior (skip auto-verify, return to user)
- `--skip-verify`: Bypasses verification entirely (jump to completion)

**Verifier spawning prompt:**
```
Verify implementation for change: <change-id>

Output destination: judospec/changes/<change-id>/verification.md

Read acceptance criteria from proposal.md and verify each criterion.
Use CLI queries for model checks and build/test commands for code checks.

When complete, output an <agent_result> XML element.
```

Context injection hook automatically adds `@proposal.md`, `@tasks.md`, etc.

### Pattern 6: Backpropagation Retry Loop

**What:** When verification finds gaps, the command spawns `judo-change-backpropagator` to create fix tasks, then re-executes affected waves. Maximum 3 retry iterations.

**Source:** openspec/state.md WIP #19, `judo-change-backpropagator.md.hbs`.

**Algorithm:**
```
retry_count = 0
MAX_RETRIES = 3

while verification has gaps AND retry_count < MAX_RETRIES:
    1. Spawn judo-change-backpropagator with @verification.md + @proposal.md + @tasks.md
    2. Backpropagator appends Gap Fixes section to proposal.md and adds fix tasks to tasks.md
    3. Parse <agent_result> for new task IDs
    4. Create new TaskCreate entries for fix tasks (with dependencies)
    5. Re-enter wave execution loop for new tasks only
    6. Run model finalize again if new model tasks were added
    7. Re-run verification
    8. retry_count++

if retry_count >= MAX_RETRIES and still gaps:
    Report to user: "Max retries exceeded. Remaining gaps: ..."
    Suggest manual intervention
```

**Supervision level interaction:**
- Level 0-1: Backpropagation runs automatically
- Level 2: AskUserQuestion before each retry
- Level 3: Skip backpropagation, return gap list to user

### Pattern 7: Git Delegation via judo-git-manager

**What:** Instead of lifecycle hooks calling `git add -A && git commit` directly, the orchestrator delegates to `judo-git-manager` agent.

**Source:** openspec/state.md WIP #14, `judo-git-manager.md.hbs`, `phase-complete.py.hbs` (current direct commit code), `archive-change.py.hbs` (current direct commit code).

**Current behavior of phase-complete.py (lines 103-134):**
- `auto_commit()` function runs `git add -A && git commit`
- Called if `settings.json` `auto_commit` is true
- Runs as Stop hook -- after the command finishes

**Refactoring plan:**
1. Remove `auto_commit()` function from `phase-complete.py` (and `archive-change.py`)
2. Instead, the hooks should only update the registry (which they already do)
3. Git delegation happens in the command body's final step:
   - Orchestrator collects files_touched from registry
   - If `auto_commit` is true, spawns `judo-git-manager` via Task with the file list
   - If `auto_commit` is false, just prints the affected file list

**judo-git-manager prompt format:**
```
Commit changes for JUDOSPEC apply phase.

Description: JUDOSPEC apply complete - <change-id>

Files to commit:
<file1>
<file2>
...
```

**Key constraint:** The git-manager agent cannot read files (Read is disallowed). It only receives file paths as plain text and runs `git add <files>` then `git commit`.

### Pattern 8: Dual-Write Task Completion (APPLY-06)

**What:** When a task completes, the orchestrator must both update the Claude Code task system (TaskUpdate) AND update the tasks.md file checkbox.

**Source:** APPLY-06 requirement.

**Challenge:** The orchestrator has `disallowedTools: [Read, Write, Edit]` -- it cannot directly write to tasks.md. This means dual-write either requires:

**Option A: Delegate tasks.md updates to a subagent.** After each wave, spawn a lightweight agent (or the executing agent itself) to check off completed tasks in tasks.md. This is inefficient -- spawning an agent per task just to toggle a checkbox.

**Option B: Use Bash to update tasks.md via inline Python/sed.** The orchestrator can use Bash (which is NOT disallowed) to run a small Python script that checks off completed tasks in tasks.md. This is consistent with how research/resume commands use inline Python for registry queries.

**Option C: Defer tasks.md updates to the phase-complete hook.** The Stop hook already has Write capability (it writes meta.json). It could also read TaskList state and update tasks.md checkboxes at the end of execution. This batches all updates but means tasks.md is only updated at the end, not incrementally.

**Recommended: Option B.** Use Bash with inline Python to update tasks.md checkboxes after each task completion. This is consistent with existing orchestrator patterns, works within the sandbox constraints, and provides incremental updates.

**Bash inline Python pattern (from research/resume commands):**
```bash
python3 -c "
import sys
from pathlib import Path
tasks_file = Path('judospec/changes/<change-id>/tasks.md')
content = tasks_file.read_text()
# Mark task T<N> as completed by adding [x] prefix or similar
# Write back
tasks_file.write_text(content)
"
```

### Pattern 9: Parsing tasks.md YAML via Bash

**What:** The orchestrator reads tasks.md content through Bash (since Read is disallowed) and parses the YAML task list.

**Source:** Resume command pattern for reading structured data via Bash.

**Inline Python pattern:**
```bash
python3 -c "
import json, sys
from pathlib import Path

tasks_file = Path('judospec/changes/<change-id>/tasks.md')
content = tasks_file.read_text()

# tasks.md contains YAML block within markdown
# Extract YAML between ```yaml and ``` fences, or parse raw YAML section
import re
yaml_match = re.search(r'```ya?ml\n(.*?)```', content, re.DOTALL)
if yaml_match:
    yaml_text = yaml_match.group(1)
else:
    # Fallback: look for 'tasks:' line and parse from there
    yaml_text = content

# Simple YAML parser for flat task list (avoid external dependency)
tasks = []
current = {}
for line in yaml_text.splitlines():
    line = line.strip()
    if line.startswith('- id:'):
        if current:
            tasks.append(current)
        current = {'id': line.split(':', 1)[1].strip().strip('\"')}
    elif line.startswith('subject:'):
        current['subject'] = line.split(':', 1)[1].strip().strip('\"')
    elif line.startswith('agent:'):
        current['agent'] = line.split(':', 1)[1].strip().strip('\"')
    elif line.startswith('blockedBy:'):
        deps = line.split(':', 1)[1].strip()
        if deps == '[]':
            current['blockedBy'] = []
        else:
            current['blockedBy'] = [d.strip().strip('\"') for d in deps.strip('[]').split(',') if d.strip()]
if current:
    tasks.append(current)

print(json.dumps(tasks, indent=2))
"
```

**Alternative: PyYAML.** The system has Python 3 available. PyYAML may or may not be installed. The inline parser above avoids the external dependency. However, if PyYAML is available, `yaml.safe_load(yaml_text)['tasks']` is simpler and more robust.

**Recommended:** Use the inline YAML parser approach (no external dependency) as the primary path, with a try/except fallback to `yaml.safe_load` if PyYAML happens to be available.

### Anti-Patterns to Avoid

- **Reading files directly:** The apply command has `disallowedTools: [Read, Write, Edit]`. All file reading must go through Bash (inline Python scripts) or be delegated to subagents.
- **Spawning too many agents simultaneously:** Respect `max_concurrent` from settings.json (default: 3). The wave loop must throttle parallel spawns.
- **Auto-committing without branch validation:** The git-manager handles branch policy, but the orchestrator should check `auto_commit` setting before even spawning it.
- **Ignoring T-FINALIZE order:** Code tasks MUST NOT start until T-FINALIZE completes. The blockedBy dependency enforces this, but the orchestrator should also explicitly check.
- **Filling context with build output:** Build logs must go to a file, with only exit code + tail 20 lines returned.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Task dependency management | Custom dependency tracker | Claude Code's native TaskCreate/blockedBy | Native system handles dependency resolution |
| YAML parsing | Custom regex parser | Inline Python with simple line parser (or PyYAML) | More robust than regex, consistent with existing patterns |
| Git operations | Direct git commands in hooks | judo-git-manager agent | Branch policy enforcement, commit message formatting |
| File tracking | Custom file list builder | Registry `files_touched` column | Already tracked by track_files.py PostToolUse hook |

**Key insight:** Claude Code's task system already handles dependency resolution, parallel execution, and status tracking. The apply command orchestrates AROUND this system -- it does not reimplement it.

## Common Pitfalls

### Pitfall 1: Context Window Overflow from Build Output
**What goes wrong:** The `./judo.sh build` command produces megabytes of Maven output that fills the orchestrator's context.
**Why it happens:** Running build commands without output redirection.
**How to avoid:** Always redirect build output to log file: `./judo.sh build > judospec/changes/<id>/logs/build.log 2>&1; echo "EXIT_CODE=$?"; tail -20 judospec/changes/<id>/logs/build.log`
**Warning signs:** Model messages about context length, truncated output.

### Pitfall 2: Task ID Mapping Errors
**What goes wrong:** blockedBy references use wrong IDs, causing tasks to be permanently blocked or to execute out of order.
**Why it happens:** Forgetting to translate tasks.md T-IDs to Claude Code session-scoped IDs.
**How to avoid:** Maintain explicit ID mapping table. Always translate through the mapping before calling TaskUpdate(addBlockedBy).
**Warning signs:** Tasks showing as "blocked" when their dependencies are already completed.

### Pitfall 3: Deadlock from Failed Dependency
**What goes wrong:** A failed task leaves all its dependents permanently blocked, but the wave loop keeps polling without progress.
**Why it happens:** No cascade failure logic -- the loop just spins waiting for blocked tasks to become unblocked.
**How to avoid:** Implement cascade failure: when a task fails, mark all tasks transitively depending on it as failed. Implement deadlock detection: if 3 consecutive TaskList results are identical, report deadlock.
**Warning signs:** Wave loop producing identical TaskList output repeatedly.

### Pitfall 4: Infinite Backpropagation Loop
**What goes wrong:** Verification keeps finding the same gaps, backpropagator keeps creating the same fix tasks, cycle never ends.
**Why it happens:** No retry counter or escalation logic.
**How to avoid:** Hard cap at 3 retries per session. After 3 failures, escalate to user with full gap summary.
**Warning signs:** retry_count approaching 3, same gap descriptions repeating.

### Pitfall 5: Supervision Level Ignored
**What goes wrong:** Auto-verification runs when user expected manual control (or vice versa).
**Why it happens:** Not reading supervision_level from settings.json at command startup.
**How to avoid:** Read settings.json via Bash at the beginning of execution. Check supervision_level before every verification/backpropagation decision.
**Warning signs:** User surprised by automatic actions.

### Pitfall 6: T-FINALIZE Runs Before All Model Tasks Complete
**What goes wrong:** Model finalization runs with incomplete model state, causing validation errors.
**Why it happens:** T-FINALIZE becomes "unblocked" in TaskList before all model tasks are marked completed (race condition with parallel model tasks).
**How to avoid:** T-FINALIZE has explicit `blockedBy: [all model task IDs]` in tasks.md. The proposal-writer enforces this wiring. The wave loop should verify all model tasks show status=completed before triggering finalize.
**Warning signs:** ESM validation errors during finalize step.

### Pitfall 7: Dual-Write Inconsistency
**What goes wrong:** TaskUpdate shows task completed but tasks.md checkbox is not checked (or vice versa).
**Why it happens:** One write succeeds and the other fails, or they happen at different times.
**How to avoid:** Always do both writes in sequence immediately after confirming task success. If tasks.md update fails, log warning but don't fail the task.
**Warning signs:** tasks.md and TaskList showing different task states on resume.

## Code Examples

### Example 1: Reading settings.json via Bash
```bash
python3 -c "
import json, os
from pathlib import Path
settings_path = Path(os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd())) / '.claude' / 'settings.json'
if settings_path.exists():
    settings = json.load(open(settings_path))
    print(json.dumps(settings))
else:
    print(json.dumps({'workflow': {'supervision_level': 0, 'max_iterations': 20}, 'agents': {'max_concurrent': 3}, 'integration': {'version_control': {'auto_commit': True}}}))
"
```
**Source:** Direct analysis of `judospec_registry.py.hbs` `load_settings()` function.

### Example 2: Parsing tasks.md via Bash
```bash
python3 -c "
import json, re, sys
from pathlib import Path

tasks_file = Path('judospec/changes/CHANGE_ID/tasks.md')
if not tasks_file.exists():
    print(json.dumps({'error': 'tasks_not_found'}))
    sys.exit(1)

content = tasks_file.read_text()
tasks = []
current = {}
for line in content.splitlines():
    stripped = line.strip()
    if stripped.startswith('- id:'):
        if current: tasks.append(current)
        current = {'id': stripped.split(':', 1)[1].strip().strip('\"\\'')}
    elif ':' in stripped and current:
        key = stripped.split(':', 1)[0].strip()
        val = stripped.split(':', 1)[1].strip().strip('\"\\''')
        if key == 'blockedBy':
            if val == '[]': current[key] = []
            else: current[key] = [v.strip().strip('\"\\''+ ' ') for v in val.strip('[]').split(',') if v.strip()]
        elif key in ('subject', 'agent'):
            current[key] = val
if current: tasks.append(current)

has_finalize = any(t['id'] == 'T-FINALIZE' for t in tasks)
print(json.dumps({'tasks': tasks, 'has_finalize': has_finalize, 'task_count': len(tasks)}))
"
```

### Example 3: Checking Completion for Dual-Write (tasks.md update via Bash)
```bash
python3 -c "
import re
from pathlib import Path

tasks_file = Path('judospec/changes/CHANGE_ID/tasks.md')
content = tasks_file.read_text()
# Replace '- id: T1' line's preceding checkbox with [x]
# tasks.md does not have checkboxes in YAML; dual-write may need
# a status field instead, or a separate completion tracking section
# Simplest: append a '## Completed Tasks' section at the end
content += '\n## Completed Tasks\n- [x] TASK_ID: TASK_SUBJECT\n'
tasks_file.write_text(content)
print('Updated tasks.md')
"
```

### Example 4: Build Log Management
```bash
# Create logs directory
mkdir -p judospec/changes/CHANGE_ID/logs

# Run build with output capture
./judo.sh build > judospec/changes/CHANGE_ID/logs/build.log 2>&1
BUILD_EXIT=$?

# Return only summary to orchestrator
echo "BUILD_EXIT_CODE=$BUILD_EXIT"
echo "--- Last 20 lines ---"
tail -20 judospec/changes/CHANGE_ID/logs/build.log
```

### Example 5: Wave Detection from TaskList
The orchestrator does not need code examples for this -- it uses native TaskList/TaskUpdate tools directly. The wave loop is described in the command body markdown, not in code. The orchestrator's natural language instructions describe the algorithm, and the LLM executing the command implements it using tool calls.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Direct `git add -A && git commit` in hooks | Delegation to judo-git-manager (WIP #14) | Phase 4 | Branch policy enforcement, no accidental force-adds |
| Frontmatter-only apply command | Full orchestration body | Phase 4 | End-to-end execution capability |
| No verification | judo-verifier subagent with supervision | Phase 2 (agent) + Phase 4 (wiring) | Quality gates in pipeline |
| No fix loop | judo-change-backpropagator with retry cap | Phase 2 (agent) + Phase 4 (wiring) | Self-correcting pipeline |

**Deprecated/outdated:**
- Direct `git add -A && git commit` in lifecycle hooks: Should be replaced with git-manager delegation per WIP #14

## Open Questions

1. **tasks.md Format: YAML in Markdown or Pure YAML?**
   - What we know: The proposal-writer writes tasks.md. Its agent template shows YAML format. But it's unclear if the file is pure YAML, YAML in a markdown code fence, or markdown with YAML blocks.
   - What's unclear: The exact file format -- does tasks.md have markdown headers around the YAML, or is it pure YAML?
   - Recommendation: The parser should handle both formats (look for YAML in code fences, fall back to raw YAML parsing). The proposal-writer template shows pure YAML examples, so that's likely the primary format. **Confidence: MEDIUM** -- need to test with actual proposal output.

2. **Dual-Write: Checkbox vs Status Field in tasks.md**
   - What we know: APPLY-06 requires both TaskUpdate AND tasks.md update. But tasks.md is YAML, not markdown checkboxes.
   - What's unclear: How to represent "completed" in the YAML format. Adding a `status: completed` field? Or appending a `## Completed Tasks` markdown section?
   - Recommendation: Add a `status: completed` field to each task entry in the YAML via inline Python. This is cleaner than a separate section and keeps the data co-located. Alternatively, add checkboxes in a comment section. **Confidence: MEDIUM** -- planner should decide format.

3. **Model Finalize: Single Agent Spawn vs Step-by-Step**
   - What we know: The finalize sequence has 6 steps. The model-designer agent knows how to run all CLI commands.
   - What's unclear: Should the orchestrator spawn one model-designer with "run this 6-step sequence" or spawn 6 separate Task calls?
   - Recommendation: Single spawn is more efficient and gives the agent autonomy to handle errors within the sequence. Six spawns waste context on 6 separate agent startups. **Confidence: HIGH** -- single spawn is clearly better.

4. **Git-Manager Delegation Timing**
   - What we know: The Stop hooks (`phase-complete.py`, `archive-change.py`) currently auto-commit. WIP #14 says to delegate to git-manager.
   - What's unclear: Should git delegation happen INSIDE the command body (before the Stop hooks fire) or should the Stop hooks themselves spawn git-manager? Stop hooks cannot spawn agents (they're Python scripts, not orchestrators).
   - Recommendation: Git delegation must happen in the command body as the final step before the command completes. The Stop hooks should be refactored to REMOVE the auto_commit logic. The command body handles git delegation, then the Stop hooks fire for registry updates only. **Confidence: HIGH** -- Stop hooks cannot spawn agents.

5. **What Happens if tasks.md Does Not Exist?**
   - What we know: `/judospec:apply` depends on `/judospec:proposal` producing tasks.md.
   - What's unclear: Should apply validate tasks.md exists and abort with a helpful message, or should it try to discover tasks from other sources?
   - Recommendation: Validate early. If tasks.md does not exist, inform user to run `/judospec:proposal` first and STOP. Same pattern as proposal command's research.md validation (Step 3 in proposal.md.hbs). **Confidence: HIGH** -- consistent with existing patterns.

## Sources

### Primary (HIGH confidence)
- `apply.md.hbs` -- Current command template (17 lines, frontmatter only)
- `research.md.hbs` -- Reference orchestrator command (316 lines, full body)
- `proposal.md.hbs` -- Reference orchestrator command (215 lines, full body)
- `resume.md.hbs` -- Clone & Hydrate pattern reference (487 lines, full body)
- `judo-proposal-writer.md.hbs` -- tasks.md format and T-FINALIZE rules
- `judo-verifier.md.hbs` -- Verification report format
- `judo-change-backpropagator.md.hbs` -- Gap fix format and retry semantics
- `judo-git-manager.md.hbs` -- Commit delegation semantics
- `judo-model-designer.md.hbs` -- CLI command patterns
- `judo-backend-developer.md.hbs` -- Developer agent dispatch reference
- `judo-frontend-developer.md.hbs` -- Developer agent dispatch reference
- `judo-integration-testing.md.hbs` -- Testing agent dispatch reference
- `inject-change-context.py.hbs` -- Context injection mechanism
- `phase-complete.py.hbs` -- Current auto-commit implementation (to be refactored)
- `archive-change.py.hbs` -- Current auto-commit implementation (to be refactored)
- `register_change.py.hbs` -- Phase derivation (already maps apply -> apply)
- `format-agent-decision.py.hbs` -- AGENT_ARTIFACTS mapping (already includes verifier/backpropagator)
- `settings.json.hbs` -- supervision_level, max_concurrent, auto_commit
- `get_tasks.py.hbs` -- Task fetcher (used by resume, not apply)
- `track_files.py.hbs` -- File tracking hook (already on developer agents)
- `openspec/state.md` -- WIP items #3, #4, #14, #19, #20

### Secondary (MEDIUM confidence)
- Phase 3 research (03-RESEARCH.md) -- Pattern precedent for command template analysis
- AGENTS.md -- Project structure reference

### Tertiary (LOW confidence)
- None. All findings are from direct codebase analysis.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all tools are existing codebase components, no new libraries
- Architecture: HIGH -- patterns are directly observable in research.md.hbs, proposal.md.hbs, resume.md.hbs
- Pitfalls: HIGH -- derived from architectural constraints (sandbox, task IDs, context limits)
- Open questions: MEDIUM -- tasks.md format and dual-write strategy need planner decision

**Research date:** 2026-02-10
**Valid until:** 2026-03-10 (stable -- all patterns are internal to this codebase)

## Sketched Plan Decomposition

Based on the research, here is how the 5 sketched plans should map:

| Plan | Scope | Files Modified | Key Pattern |
|------|-------|---------------|-------------|
| **04-01** | Wave execution engine | `apply.md.hbs` (frontmatter + steps 1-5) | Patterns 1-3 (frontmatter, task protocol, wave loop) |
| **04-02** | Model finalize sequence | `apply.md.hbs` (step 6 -- T-FINALIZE handling) | Pattern 4 (sentinel task, 6-step finalize) |
| **04-03** | Verification delegation | `apply.md.hbs` (step 7 -- verification + supervision) | Pattern 5 (supervision levels, flags) |
| **04-04** | Backpropagation retry | `apply.md.hbs` (step 8 -- retry loop) | Pattern 6 (retry cap, escalation) |
| **04-05** | Git delegation + integration | `apply.md.hbs` (step 9), `phase-complete.py.hbs`, `archive-change.py.hbs` | Pattern 7 (git-manager, hook refactoring) |

**Important note on plan structure:** Plans 04-01 through 04-04 all modify the same file (`apply.md.hbs`). They should be planned as cumulative additions to the command body. Plan 04-01 creates the initial structure (frontmatter + task protocol + steps 1-5); subsequent plans ADD to that body. Plan 04-05 is the only one that touches additional files (lifecycle hooks).

**Alternatively:** Plans 04-01 could write the ENTIRE command body in one shot (since it's all one file), with plans 04-02 through 04-04 being verification/testing plans rather than separate implementation plans. The planner should decide based on preferred granularity.
