# Change Request: Add `--resume` Flag to Apply Command

## Problem Statement

When an apply session is interrupted (session expires, user pauses, crash), the user currently has no reliable way to continue where they left off. The existing `resume` command (`resume.md.hbs`) uses a **Clone & Hydrate** pattern that:

1. Reads from Claude Code's ephemeral session storage (`~/.claude/tasks/<session_uuid>/`) which gets cleaned up unpredictably
2. Hydrates tasks into the current session via `TaskCreate`/`TaskUpdate` but **has no execution engine** — no `Task` tool permission, no wave loop, no agent dispatch, no verification, no backpropagation
3. Tells the user to "continue execution of pending tasks" but provides no mechanism to do so
4. If the user then runs `/judospec:apply`, apply re-parses `tasks.md` from scratch and creates **duplicate** TaskCreate entries on top of the hydrated ones

The root cause is an architectural gap: apply owns the entire execution engine (~500 lines of wave loop, agent dispatch, verification, backpropagation) but has no concept of "tasks already partially completed." Resume can restore state but cannot execute.

## Solution

Add a `--resume` flag to the apply command. In resume mode, apply reads task completion state from `tasks.md` (the durable source of truth, already kept in sync by `update_task_status.py`'s dual-write pattern) and only creates `TaskCreate` entries for pending tasks. The wave loop, verification, and all other apply logic remain completely unchanged.

The separate `resume` command becomes a lightweight status viewer that prints the `/judospec:apply <id> --resume` command for the user. Its Clone & Hydrate logic is removed entirely.

## Key Architectural Insight

**`tasks.md` is already a durable state store.** During normal apply execution, every task completion triggers a dual-write:
1. `TaskUpdate(status: "completed")` — updates Claude Code's in-memory task list
2. `python3 update_task_status.py --change-id <id> --task-id <tid> --status completed` — updates `tasks.md` on disk

This means `tasks.md` always has accurate `status:` fields for completed and failed tasks after any apply run. We can read this file to know exactly which tasks are done, which failed, and which are still pending — **across sessions, without any session storage dependency**.

This eliminates:
- The "same session" constraint (tasks.md is file-based, survives `/clear`, terminal close, anything)
- The `get_tasks.py` script (reads from fragile `~/.claude/tasks/` storage)
- The entire Clone & Hydrate pattern in resume (~100+ lines)

## Files to Modify

### 1. `parse_tasks.py.hbs` — Extend with `--pending-only` flag

**Path:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs`

**Current behavior:** Parses `tasks.md` YAML, returns all tasks with `id`, `subject`, `agent`, `description`, `blockedBy`, `activeForm`. Does NOT parse the `status:` field.

**Changes needed:**

a) Add `--pending-only` CLI argument (`store_true`, default `False`):
```python
parser.add_argument(
    "--pending-only",
    action="store_true",
    default=False,
    help="Filter to pending tasks only. Returns completed/failed metadata for resume mode.",
)
```

b) In `parse_task_entries()`, also parse the `status:` field when present. Currently the parser only accepts `subject`, `agent`, `description` in the `elif key in (...)` check. Add `status` to the accepted keys:
```python
elif key in ("subject", "agent", "description", "status"):
    current[key] = val
```

Default `status` to `"pending"` for tasks that don't have a status field (never ran or crashed before dual-write):
```python
# After building tasks list, default missing status
for task in tasks:
    if "status" not in task:
        task["status"] = "pending"
```

c) Add a `filter_pending_tasks(tasks)` function:
```python
def filter_pending_tasks(tasks: List[Dict[str, Any]]) -> Dict[str, Any]:
    """
    Separate tasks into completed, failed, and pending groups.

    - "completed" tasks are done
    - "failed" tasks are excluded (not retried in resume mode)
    - "pending", "in_progress", or missing status → treated as pending (need execution)

    Note: "in_progress" tasks had their session interrupted before dual-write.
    update_task_status.py only writes "completed" or "failed", so "in_progress"
    in tasks.md means the task started but never finished. Re-execute it.
    """
    completed_ids = []
    failed_ids = []
    pending = []

    for task in tasks:
        status = task.get("status", "pending")
        if status == "completed":
            completed_ids.append(task["id"])
        elif status == "failed":
            failed_ids.append(task["id"])
        else:  # pending, in_progress, or missing
            pending.append(task)

    return {
        "pending_tasks": pending,
        "completed_ids": completed_ids,
        "failed_ids": failed_ids,
        "completed_count": len(completed_ids),
        "failed_count": len(failed_ids),
    }
```

d) In `main()`, after parsing tasks, branch on `--pending-only`:
```python
if args.pending_only:
    filter_result = filter_pending_tasks(tasks)

    # Clean blockedBy: remove completed task IDs (they're satisfied dependencies)
    completed_set = set(filter_result["completed_ids"])
    for task in filter_result["pending_tasks"]:
        task["blockedBy"] = [
            dep for dep in task.get("blockedBy", [])
            if dep not in completed_set
        ]

    # Also remove failed task IDs from blockedBy and cascade-mark those as blocked
    failed_set = set(filter_result["failed_ids"])
    for task in filter_result["pending_tasks"]:
        if any(dep in failed_set for dep in task.get("blockedBy", [])):
            task["_blocked_by_failure"] = True

    result = {
        "tasks": filter_result["pending_tasks"],
        "has_verify_model": has_verify_model,
        "task_count": len(tasks),          # total count (all tasks)
        "pending_count": len(filter_result["pending_tasks"]),
        "completed_count": filter_result["completed_count"],
        "completed_ids": filter_result["completed_ids"],
        "failed_count": filter_result["failed_count"],
        "failed_ids": filter_result["failed_ids"],
    }
else:
    # Existing behavior — unchanged
    result = {
        "tasks": tasks,
        "has_verify_model": has_verify_model,
        "task_count": len(tasks),
    }
```

**Output format when `--pending-only` is set:**
```json
{
  "tasks": [
    {
      "id": "T3",
      "subject": "Implement backend endpoint",
      "agent": "judo-backend-developer",
      "description": "Create REST endpoint for customer entity",
      "blockedBy": [],
      "activeForm": "Implementing backend endpoint",
      "status": "pending"
    }
  ],
  "has_verify_model": true,
  "task_count": 5,
  "pending_count": 2,
  "completed_count": 2,
  "completed_ids": ["T1", "T2"],
  "failed_count": 1,
  "failed_ids": ["T-VERIFY-MODEL"]
}
```

**Critical behaviors:**
- `blockedBy` arrays have completed task IDs **removed** (they're satisfied — apply won't create TaskCreate for them, so wiring would fail)
- `blockedBy` arrays still contain failed task IDs (apply can detect and cascade-fail these)
- `has_verify_model` reflects the **full** task set, not just pending (apply needs to know if T-VERIFY-MODEL exists even if it already completed)
- Missing `status` field in tasks.md → treated as `"pending"` (task never ran or crashed pre-dual-write)
- `"in_progress"` status → treated as pending (session died before task completed)
- Existing callers of `parse_tasks.py` (without `--pending-only`) are **completely unaffected**

---

### 2. `apply.md.hbs` — Add `--resume` flag and resume-mode branch

**Path:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`

**Current behavior:** Always parses all tasks, creates TaskCreate for every task, enters wave loop.

**Changes needed:**

a) **Update frontmatter `argument-hint`:**
```yaml
argument-hint: "[change-id] [--skip-verify] [--resume]"
```

b) **Add `--resume` to the Flags table** (after existing `--skip-verify` row):
```
| `--resume` | Resume an interrupted apply session. Reads task state from tasks.md and only creates/executes pending tasks. Completed tasks are skipped. Failed tasks and their dependents are skipped (use normal mode to retry). |
```

c) **Add to Examples:**
```
/judospec:apply customer-feature --resume
/judospec:apply --resume
```

d) **Update Step 1 (Parse Arguments):**

Add `--resume` flag detection alongside existing `--skip-verify`:
```
- Detect `--resume` flag: if present, use resume mode in Step 4.
  Resume mode reads existing task completion state from tasks.md and only
  creates TaskCreate entries for pending tasks. The wave loop (Step 5+)
  is identical regardless of mode.
```

e) **Update Step 2 (Resolve Active Change) — add resume-mode discovery:**

When `--resume` is used **without** a change-id argument:

```
If --resume flag AND no change-id argument:
  1. Query registry for changes in "apply" phase:
     ```bash
     python3 .claude/scripts/judospec_registry.py list-active
     ```
  2. Filter results to changes where `active_phase == "apply"`
  3. If exactly ONE match: auto-select it, display:
     "Resuming change: <change-id> (<pending>/<total> tasks pending)"
  4. If MULTIPLE matches: present selection menu via AskUserQuestion
  5. If ZERO matches: display "No changes in apply phase. Nothing to resume." and STOP.
```

This replaces the need for a separate `resume` command for discovery.

f) **Branch Step 4 into Normal Mode and Resume Mode:**

Replace the current Step 4 content with:

```markdown
### Step 4: Parse tasks.md and Create Task Entries

**Mode detection:** Check if `--resume` flag was detected in Step 1.

#### Normal mode (no --resume flag):

[KEEP EXISTING STEP 4 CONTENT EXACTLY AS-IS — no changes]

#### Resume mode (--resume flag):

Use the `parse_tasks.py` script with `--pending-only` to read durable task state:

```bash
python3 .claude/scripts/parse_tasks.py --change <change-id> --pending-only
```

Parse the JSON output. Handle edge cases:

1. **All tasks complete** (`pending_count == 0`):
   Display: "All <task_count> tasks already completed for change <change-id>. Nothing to resume."
   Proceed to Step 10 (commit/summary) to finalize if needed, then STOP.

2. **Failed tasks exist** (`failed_count > 0`):
   Display: "Note: <failed_count> task(s) previously failed: <failed_ids>.
   These and their dependents will be skipped. Use normal apply mode (without --resume) to retry from scratch."

3. **Tasks blocked by failed tasks** (tasks with `_blocked_by_failure` flag):
   Skip these tasks entirely — do not create TaskCreate entries.
   Display: "Skipping <N> task(s) blocked by previously failed tasks."

Display resume summary:
```
============================================================
RESUME MODE: <pending_count> pending of <task_count> total tasks
============================================================
Completed: <completed_count> (<completed_ids>)
Failed:    <failed_count> (<failed_ids or "none">)
Pending:   <pending_count> (will execute now)
============================================================
```

For each PENDING task in the output (the `tasks` array, excluding `_blocked_by_failure`):
1. Call `TaskCreate` with `subject`, `description` (including agent), `activeForm`
   — **identical to normal mode's TaskCreate logic**
2. Store ID mapping: `{ "T3": "<new-id>", "T4": "<new-id>" }`

Note: The `blockedBy` references in the script output already exclude completed tasks
(the script cleaned them). Wire dependencies normally using the mapping table.

After all TaskCreate calls, wire dependencies via `TaskUpdate(addBlockedBy: [...])` —
**same as normal mode**.
```

g) **No changes to Steps 5-11.** The wave loop, E2E detection, verification, backpropagation, git commit, and summary all work identically. They operate on whatever tasks are in the TaskList — whether they came from full parse (normal mode) or filtered parse (resume mode).

h) **Update the TaskCreate initialization list at the top.** Add resume-mode awareness to task 4 and 5:

```
4. subject: "Parse tasks.md"
   description: "Normal mode: parse full YAML task list via parse_tasks.py. Resume mode: parse with --pending-only flag to get only pending tasks with completion metadata."
   activeForm: "Parsing tasks"

5. subject: "Create task entries with dependencies"
   description: "Normal mode: TaskCreate for ALL tasks. Resume mode: TaskCreate for PENDING tasks only (completed/failed excluded). Wire blockedBy dependencies (completed refs already cleaned by script)."
   activeForm: "Creating task entries"
```

---

### 3. `resume.md.hbs` — Simplify to status viewer + command printer

**Path:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs`

**Current behavior:** Full Clone & Hydrate — fetches from `~/.claude/tasks/`, creates TaskCreate/TaskUpdate entries, injects phase context. 478 lines, 7 orchestrator tasks.

**New behavior:** Lightweight status display + prints the apply command. No task creation. No session state dependency.

**Changes needed:**

a) **Update frontmatter description:**
```yaml
description: Check JUDOSPEC change status and get resume instructions
```

b) **Remove `get_tasks.py` dependency entirely.** Replace with `parse_tasks.py --pending-only`.

c) **Replace the TaskCreate initialization list** (simplify from 7 tasks to 4):

```
TaskCreate calls (execute sequentially):
1. subject: "Show status dashboard"
   description: "Run judospec_registry.py status to display ANSI dashboard of all active changes. If no active changes, inform user and stop."
   activeForm: "Showing dashboard"

2. subject: "Select change to resume"
   description: "If change-id argument provided, use it. Otherwise present selection menu from judospec_registry.py list-active. Filter to changes in apply phase. If user selects 'just checking', stop."
   activeForm: "Selecting change"

3. subject: "Fetch task state"
   description: "Run parse_tasks.py --change <id> --pending-only to get durable task state from tasks.md. Display pending/completed/failed breakdown."
   activeForm: "Fetching task state"

4. subject: "Display resume instructions"
   description: "Show formatted task state breakdown and print the /judospec:apply <id> --resume command. If all tasks complete, suggest /judospec:archive instead."
   activeForm: "Displaying instructions"
```

d) **Rewrite Steps 4-7 as a single Step 3-4:**

**Step 3: Fetch Task State**

```bash
TASK_STATE=$(python3 .claude/scripts/parse_tasks.py --change "<change_id>" --pending-only)
```

Parse the JSON output. If error (tasks.md not found), display:
"Change <change_id> has no tasks.md. It may not have reached the apply phase yet."

**Step 4: Display Resume Instructions**

```
If pending_count == 0:
  ============================================================
  JUDOSPEC: All tasks complete
  ============================================================

  Change: <change_id>
  All <task_count> tasks completed.

  Next step: /judospec:archive <change_id>
  ============================================================

Else:
  ============================================================
  JUDOSPEC Resume
  ============================================================

  Change: <change_id>
  Phase:  apply

  Completed: <completed_count>/<task_count>
    <for each completed_id: "  T1: <subject> — completed">

  Failed: <failed_count>
    <for each failed_id: "  T5: <subject> — failed">

  Pending: <pending_count>
    <for each pending task: "  T3: <subject> (blocked by: T2)">

  To continue execution, run:

    /judospec:apply <change_id> --resume

  ============================================================
```

e) **Remove entirely:**
- Step 5 (Clone & Hydrate) — all TaskCreate/TaskUpdate/ID-remapping logic
- Step 6 (Inject phase context)
- Step 7 (Completion summary)
- All references to `get_tasks.py`
- All references to `~/.claude/tasks/` session storage
- Error handling for `session_not_found` (no longer applicable)

f) **Keep the `allowed-tools` minimal** — resume no longer needs TaskCreate/TaskUpdate since it doesn't create any tasks:
```yaml
allowed-tools:
  - Bash
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList
```
Note: Keep TaskCreate/TaskUpdate/TaskList for the orchestrator's own task tracking (the 4 steps above), not for task hydration.

---

### 4. `get_tasks.py.hbs` — Deprecate

**Path:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/get_tasks.py.hbs`

With resume no longer reading from `~/.claude/tasks/`, this script has no callers.

**Action:** Add deprecation notice to docstring:
```python
"""
DEPRECATED: This script reads from Claude Code's native task storage (~/.claude/tasks/)
which is ephemeral and unreliable. Use parse_tasks.py --pending-only instead, which reads
from the durable tasks.md file (kept in sync by update_task_status.py dual-write).

Scheduled for removal in next cleanup pass.
"""
```

---

## Edge Cases (All Handled)

| Scenario | Behavior |
|----------|----------|
| `--resume` but apply never ran (no status fields in tasks.md) | `parse_tasks.py --pending-only` treats missing status as `"pending"`. Returns all tasks. Identical to normal apply. |
| `--resume` but all tasks complete | `pending_count == 0`. Apply displays "Nothing to resume" and proceeds to commit/summary step. |
| `--resume` with failed tasks | Failed tasks excluded from pending list. Their dependents detected via `_blocked_by_failure` flag and also skipped. User informed which tasks were skipped. |
| `--resume` with `in_progress` tasks (session died mid-task) | `in_progress` status treated as `"pending"` — task must be re-executed. This is correct because `update_task_status.py` only writes `completed`/`failed`, so `in_progress` means the task started but never finished. |
| `--resume` without change-id | Apply queries registry for changes in apply phase, auto-selects if one, prompts if multiple, errors if none. |
| `--resume` combined with `--skip-verify` | Both flags respected independently. Resume mode handles Step 4, skip-verify handles Steps 8-9. No interaction. |
| User runs `/judospec:resume` then `/judospec:apply --resume` in same session | Works fine. Resume is now purely informational (no TaskCreate side effects). Apply reads from tasks.md. No duplication. |
| User runs `/judospec:apply --resume` directly (skipping resume) | Works fine. Apply discovers changes from registry and reads tasks.md directly. Resume is optional. |
| T-VERIFY-MODEL already completed in previous session | `has_verify_model` still reports `true` (from full task set). If T-VERIFY-MODEL is in `completed_ids`, it won't be re-created. Code tasks that were blocked by it will have that blocker removed from `blockedBy`. |
| T-VERIFY-MODEL failed in previous session | It appears in `failed_ids`. Tasks that depended on it get `_blocked_by_failure` and are skipped. User must use normal mode to retry. |
| tasks.md file doesn't exist | `parse_tasks.py` returns `tasks_not_found` error. Apply displays error and stops — same behavior as normal mode. |

## Architecture Diagram

```
NORMAL APPLY FLOW (unchanged):
  /judospec:apply <id>
    → template_manager.py --command apply (prereq check)
    → parse_tasks.py --change <id>                    ← all tasks
    → TaskCreate for ALL tasks
    → Wire dependencies
    → Wave loop (dispatch agents, dual-write)
    → Verification + backpropagation
    → Git commit + summary

RESUME FLOW (new):
  /judospec:resume                                     ← OPTIONAL, purely informational
    → judospec_registry.py status (dashboard)
    → parse_tasks.py --change <id> --pending-only
    → Display status breakdown
    → Print: "/judospec:apply <id> --resume"

  /judospec:apply <id> --resume                        ← THE ACTUAL EXECUTION
    → template_manager.py --command apply (prereq check — same)
    → parse_tasks.py --change <id> --pending-only      ← pending tasks only
    → TaskCreate for PENDING tasks only
    → Wire dependencies (completed refs already removed by script)
    → Wave loop (IDENTICAL to normal mode)
    → Verification + backpropagation (IDENTICAL)
    → Git commit + summary (IDENTICAL)
```

## What Does NOT Change

- **Wave loop** (Step 5) — operates on TaskList contents, agnostic to how tasks were created
- **E2E auto-detection** (Step 5b) — unchanged
- **Verification** (Step 6/8) — unchanged
- **Backpropagation** (Step 7/9) — unchanged
- **Git commit** (Step 8/10) — unchanged
- **Summary generation** (Step 10) — unchanged
- **`inject_change_context.py` hook** — unchanged, auto-injects context to all Task dispatches
- **`update_task_status.py`** — unchanged, continues dual-writing status
- **`template_manager.py`** — unchanged, validates prerequisites same way
- **`judospec_registry.py`** — unchanged, tracks phase same way
- **Agent subagent definitions** — unchanged, agents don't know about resume mode
- **`xml-rule.md`, `task-protocol.md`, `templating-rule.md`** — unchanged

## Implementation Order

1. **First:** Extend `parse_tasks.py` with `--pending-only` (no callers affected, purely additive)
2. **Second:** Modify `apply.md.hbs` to add `--resume` flag and branched Step 4
3. **Third:** Simplify `resume.md.hbs` to status viewer
4. **Fourth:** Deprecate `get_tasks.py` docstring

Steps 1 and 2 are the critical path. Step 3 can be done independently. Step 4 is cleanup.

## Testing Checklist

- [ ] `parse_tasks.py --change <id>` (no --pending-only) — output identical to before (regression)
- [ ] `parse_tasks.py --change <id> --pending-only` — returns only pending tasks, correct counts
- [ ] `parse_tasks.py --pending-only` with no status fields in tasks.md — returns all tasks as pending
- [ ] `parse_tasks.py --pending-only` with all tasks completed — returns empty tasks array, correct counts
- [ ] `parse_tasks.py --pending-only` blockedBy cleaning — completed IDs removed, failed IDs kept
- [ ] `/judospec:apply <id>` (normal mode) — behavior identical to before (regression)
- [ ] `/judospec:apply <id> --resume` — creates TaskCreate only for pending tasks
- [ ] `/judospec:apply --resume` (no id) — discovers from registry
- [ ] `/judospec:apply <id> --resume` with all tasks done — exits gracefully
- [ ] `/judospec:apply <id> --resume --skip-verify` — both flags work together
- [ ] `/judospec:resume` — shows status, prints apply command, no TaskCreate side effects
