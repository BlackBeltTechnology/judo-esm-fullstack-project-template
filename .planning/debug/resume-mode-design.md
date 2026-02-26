---
status: resolved
trigger: "Explore architectural design: Apply --resume-mode with script-based task filtering"
created: 2026-02-24T00:00:00
updated: 2026-02-24T00:00:00
---

## Current Focus

hypothesis: Resume-mode is a sound design that fits the existing architecture
test: Architectural analysis against existing patterns
expecting: Clear implementation plan with minimal friction
next_action: Deliver analysis and implementation prompt

## Symptoms

expected: A well-designed resume-mode that follows existing script-based patterns
actual: No resume-mode exists yet -- this is design exploration
errors: N/A -- design phase
reproduction: N/A
started: New feature design

---

# Phase 1: Architecture Analysis

## How Apply Currently Works

### File: `.claude/commands/judospec/apply.md.hbs`

**Argument parsing:** Extracts optional `change-id` and `--skip-verify` flag from command args.

**Change resolution:** Uses `arg-resolution.md` protocol (argument > registry query > prompt user). Then validates prerequisites via `template_manager.py --command apply --change-id <id>` which checks that `tasks.md` exists.

**Task creation (Steps 4):**
1. Calls `python3 .claude/scripts/parse_tasks.py --change <change-id>` to parse `tasks.md` YAML into structured JSON
2. Output: `{ tasks: [...], has_verify_model: bool, task_count: int }`
3. For each task: calls `TaskCreate` with subject, description, activeForm
4. Builds ID mapping table: `{ "T1": "<session-id>", "T2": "<session-id>" }`
5. Wires up dependencies via `TaskUpdate(addBlockedBy: [...])`

**Wave loop (Step 5):**
- Polls `TaskList`, finds unblocked pending tasks
- Dispatches agents up to `max_concurrent`
- Serial enforcement for `judo-model-designer`
- On completion: `TaskUpdate(status: "completed")` + dual-write via `update_task_status.py`
- Deadlock detection (3 stale polls)
- Special T-VERIFY-MODEL handling

**Context injection:** The `inject_change_context.py` PreToolUse hook auto-prepends `@path` references for change files (proposal.md, tasks.md, research.md, etc.) to every Task dispatch. This is transparent to apply.

**Scripts called by apply:**
- `template_manager.py --command apply --change-id <id>` -- prerequisite validation
- `parse_tasks.py --change <id>` -- parse tasks.md into JSON
- `update_task_status.py --change-id <id> --task-id <tid> --status <status>` -- dual-write
- `judospec_registry.py update-phase --change-id <id> --phase apply` -- phase registration
- `update_settings.py --read` -- read max_concurrent and auto_commit

### File loading / context:
Apply does NOT directly load change files into its own context. The `inject_change_context.py` hook does that automatically for every Task dispatch. Apply only reads the `parse_tasks.py` output (JSON) to know what tasks to create.

## How Resume Currently Works

### File: `.claude/commands/judospec/resume.md.hbs`

**Current design: Clone & Hydrate pattern**

1. Shows status dashboard (`judospec_registry.py status`)
2. Asks user: resume or just checking?
3. If resume: shows change selection menu
4. Fetches tasks via `get_tasks.py --change <id>` -- reads from Claude Code native task storage (`~/.claude/tasks/<session_uuid>/*.json`)
5. Hydrates tasks into current session via `TaskCreate` + `TaskUpdate` (ID remapping)
6. Injects phase context message
7. Displays completion summary with hydrated task state

**Key observation:** Resume currently reads from Claude Code's native task storage. This is fragile -- sessions get cleaned up, storage format may change. The tasks.md file is the durable source of truth (dual-write ensures it stays current).

**Scripts called by resume:**
- `judospec_registry.py status` -- dashboard display
- `judospec_registry.py list-active` -- active changes for selection
- `get_tasks.py --change <id>` -- fetches from `~/.claude/tasks/` via registry session UUID lookup

## How parse_tasks.py Works

- Takes `--change <change-id>` argument
- Reads `judospec/changes/<change-id>/tasks.md`
- Extracts YAML from markdown code fence
- Line-based parser: recognizes `- id:`, `subject:`, `agent:`, `description:`, `blockedBy:`
- Derives `activeForm` from subject verb (gerund mapping)
- Returns JSON: `{ tasks: [...], has_verify_model: bool, task_count: int }`
- Does NOT parse `status:` field from tasks.md (only parses fields needed for TaskCreate)

## How update_task_status.py Works

- Takes `--change-id`, `--task-id`, `--status` arguments
- Reads tasks.md, finds the task entry by ID, adds/updates `status:` field
- This means tasks.md DOES have status info after apply starts running (dual-write)

## How get_tasks.py Works

- Takes `--change <change-id>` argument
- Looks up session UUID from registry (`judospec_registry.py`)
- Reads `~/.claude/tasks/<session_uuid>/*.json` files
- Parses each JSON file for id, subject, description, status, blockedBy
- Returns topologically sorted task list with metadata

---

# Phase 2: Design Analysis

## Question 1: Is `--resume-mode` the right pattern?

**Yes, it is the right pattern.** Reasons:

1. **Same command, different entry point.** Apply already does everything needed for execution (wave loop, agent dispatch, dual-write, verification). Resume-mode is just "skip the TaskCreate setup, read existing state instead."

2. **No new command needed.** A separate `apply-resume` command would duplicate all the wave loop logic. A flag on apply is cleaner.

3. **Consistent with existing flag pattern.** Apply already has `--skip-verify`. Adding `--resume` follows the same convention.

4. **Alternative considered: `resume <change-id>` calling apply internally.** This would work but adds indirection. The user's proposal of resume printing the command and apply accepting the flag is simpler and more explicit.

**Recommended syntax:** `/judospec:apply <change-id> --resume`

## Question 2: What new script is needed?

A new script: **`get_pending_tasks.py`** (or extend `parse_tasks.py` with a `--filter` flag).

**Option A: New standalone script `get_pending_tasks.py`**
- Input: `--change <change-id>`
- Reads `judospec/changes/<change-id>/tasks.md`
- Parses ALL fields including `status:`
- Filters: returns only tasks where status is NOT "completed"
- Output: same JSON format as `parse_tasks.py` but filtered
- Also returns `has_verify_model` (from the full task set, not just pending)

**Option B: Extend `parse_tasks.py` with `--pending-only` flag**
- `python3 .claude/scripts/parse_tasks.py --change <id> --pending-only`
- When flag is set: also parse `status:` field, filter out completed tasks
- Preserves existing behavior when flag is absent

**Recommendation: Option B (extend parse_tasks.py).** Reasons:
1. Single source of truth for task parsing logic
2. No code duplication
3. The parser already reads the file and builds task dicts -- adding status parsing is trivial
4. The `--pending-only` flag makes intent clear
5. Existing callers are unaffected (flag defaults to off)

**What the extended script should return in `--pending-only` mode:**

```json
{
  "tasks": [
    {
      "id": "T3",
      "subject": "Implement backend endpoint",
      "agent": "judo-backend-developer",
      "description": "...",
      "blockedBy": ["T2"],
      "activeForm": "Implementing backend endpoint",
      "status": "pending"
    }
  ],
  "has_verify_model": true,
  "task_count": 5,
  "pending_count": 3,
  "completed_count": 2,
  "completed_ids": ["T1", "T2"]
}
```

The `completed_ids` field is critical -- apply needs to know which tasks are done to properly resolve `blockedBy` dependencies. When creating TaskCreate entries for pending tasks, any `blockedBy` reference to a completed task should NOT be wired as a dependency (since that task is already done).

## Question 3: How should apply load change context in resume mode?

**It already does.** The `inject_change_context.py` hook automatically injects `@path` references for all change context files into every Task dispatch. Apply itself never reads proposal.md, specs, or design.md -- agents get context via the hook.

So in resume mode, apply just needs to:
1. Run `parse_tasks.py --change <id> --pending-only` to get pending tasks
2. Create `TaskCreate` entries for pending tasks only
3. Wire dependencies (excluding completed tasks from blockedBy)
4. Enter wave loop normally

**The change files are:** `description.md`, `research.md`, `research/model.md`, `research/backend.md`, `research/frontend.md`, `proposal.md`, `tasks.md`, `verification.md`, `spec.md` -- all auto-discovered by `inject_change_context.py`.

## Question 4: What should resume print?

Resume should print:

```
============================================================
JUDOSPEC Resume Ready
============================================================

Change ID: <change-id>
Phase: apply
Pending tasks: <N> of <total>

Completed tasks (already done):
  T1: <subject> -- completed
  T2: <subject> -- completed

Pending tasks (to be executed):
  T3: <subject> -- pending (blocked by: T2)
  T4: <subject> -- pending

To continue execution, run this command NOW (in this session):

  /judospec:apply <change-id> --resume

WARNING: Do NOT /clear before running the command above.
         The apply command needs to run in the same session.
============================================================
```

## Question 5: Session Flow

1. User opens new session
2. Runs `/judospec:resume`
3. Resume runs dashboard, user selects change
4. Resume calls `parse_tasks.py --change <id> --pending-only` to get task state
5. Resume displays pending/completed breakdown and the apply command
6. User runs `/judospec:apply <id> --resume` in SAME session
7. Apply detects `--resume` flag
8. Apply calls `parse_tasks.py --change <id> --pending-only`
9. Apply creates TaskCreate only for pending tasks
10. Apply wires dependencies (completed tasks excluded from blockedBy)
11. Apply enters wave loop normally
12. Everything from here is identical to normal apply

**Why same session matters:** It does not actually matter for the script-based approach! Since resume-mode reads from tasks.md (durable file), not from Claude Code's session task storage, it works regardless of session. The "same session" guidance is just to preserve any context the user has in mind. Actually, we can relax this constraint.

**Revised insight:** With the script-based approach reading from tasks.md, the "same session" constraint is unnecessary. `/clear` and then `/judospec:apply <id> --resume` would work fine. This is a significant improvement over the Clone & Hydrate approach which depends on session task storage.

## Question 6: Edge Cases

1. **Apply --resume without resume being run first:** No problem! Since resume-mode reads from tasks.md (not session state), it works independently. The only prerequisite is that tasks.md exists with status fields (which it does if apply ran previously and dual-wrote statuses). The `template_manager.py` prerequisite check already validates tasks.md exists.

2. **All tasks already complete:** `parse_tasks.py --pending-only` returns empty task list. Apply should detect this and exit gracefully: "All tasks already completed for change <id>. Nothing to resume."

3. **Some tasks have partial state (in_progress):** The `update_task_status.py` script only writes `completed` or `failed` statuses. Tasks that were `in_progress` when the session ended will NOT have a `status:` field in tasks.md (they were never dual-written to tasks.md). So they'll be treated as pending, which is correct -- they need to be re-executed.

4. **Failed tasks:** The script should also include `failed` tasks in the output. Apply needs to decide: re-attempt failed tasks or skip them. Recommendation: skip failed tasks (and their dependents) by default. Add `--retry-failed` flag for explicit re-attempt.

5. **tasks.md has no status fields at all:** This means apply never ran (or ran but crashed before any task completed). `--pending-only` should treat missing status as "pending" and return all tasks. This is identical to a normal (non-resume) apply run.

---

# Phase 3: Implementation Prompt

## Concrete Implementation Plan

### Overview

Add `--resume` mode to the apply command. In resume mode, apply reads existing task state from `tasks.md` (via an extended `parse_tasks.py` script) instead of creating all tasks from scratch. This enables continuing interrupted apply sessions without depending on Claude Code's native task storage.

### Files to Modify

1. **`judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs`** -- Extend with `--pending-only` flag
2. **`judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`** -- Add `--resume` flag and resume-mode behavior
3. **`judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs`** -- Simplify to use `parse_tasks.py --pending-only` and print apply command

### Step-by-Step Implementation

---

#### Step 1: Extend `parse_tasks.py` with `--pending-only` flag

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs`

**Changes:**

1. Add `--pending-only` CLI argument (store_true, default false)

2. In `parse_task_entries()`, also parse the `status:` field if present:
   ```python
   elif key == "status":
       current[key] = val
   ```
   Default status to `"pending"` if not present in the YAML.

3. Add a new function `filter_pending_tasks(tasks)`:
   ```python
   def filter_pending_tasks(tasks: List[Dict[str, Any]]) -> Dict[str, Any]:
       """
       Separate tasks into completed and pending groups.

       Tasks with status "completed" are separated out.
       Tasks with status "failed" are separated out.
       Tasks with no status or status "pending"/"in_progress" are considered pending.

       Returns dict with:
         - pending_tasks: list of tasks to execute
         - completed_ids: list of IDs that are already done
         - failed_ids: list of IDs that failed
         - completed_count: number of completed tasks
         - failed_count: number of failed tasks
       """
       completed = []
       failed = []
       pending = []

       for task in tasks:
           status = task.get("status", "pending")
           if status == "completed":
               completed.append(task["id"])
           elif status == "failed":
               failed.append(task["id"])
           else:  # pending, in_progress, or missing
               pending.append(task)

       return {
           "pending_tasks": pending,
           "completed_ids": completed,
           "failed_ids": failed,
           "completed_count": len(completed),
           "failed_count": len(failed),
       }
   ```

4. In `main()`, after parsing tasks, if `--pending-only` flag is set:
   ```python
   if args.pending_only:
       filter_result = filter_pending_tasks(tasks)

       # Clean blockedBy references: remove completed task IDs
       completed_set = set(filter_result["completed_ids"])
       for task in filter_result["pending_tasks"]:
           task["blockedBy"] = [
               dep for dep in task.get("blockedBy", [])
               if dep not in completed_set
           ]

       result = {
           "tasks": filter_result["pending_tasks"],
           "has_verify_model": has_verify_model,
           "task_count": len(tasks),  # total count
           "pending_count": len(filter_result["pending_tasks"]),
           "completed_count": filter_result["completed_count"],
           "completed_ids": filter_result["completed_ids"],
           "failed_count": filter_result["failed_count"],
           "failed_ids": filter_result["failed_ids"],
       }
   else:
       result = {
           "tasks": tasks,
           "has_verify_model": has_verify_model,
           "task_count": len(tasks),
       }
   ```

**Key design decisions:**
- `blockedBy` references to completed tasks are REMOVED from pending tasks. This prevents apply from trying to wire dependencies to tasks that won't be created.
- Failed tasks are excluded from the pending list (not re-attempted by default).
- `has_verify_model` reflects the full task set, not just pending tasks.
- Total `task_count` is the full count (for progress display).

---

#### Step 2: Modify apply command for `--resume` flag

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`

**Changes:**

1. **Update frontmatter argument-hint:**
   ```yaml
   argument-hint: "[change-id] [--skip-verify] [--resume]"
   ```

2. **Add `--resume` to the Flags table** (after the existing `--skip-verify` row):
   ```
   | `--resume` | Resume an interrupted apply session. Reads task state from tasks.md and only executes pending tasks. Skips TaskCreate for completed tasks. |
   ```

3. **Update Step 1 (Parse Arguments):**
   Add detection of `--resume` flag alongside existing `--skip-verify` detection:
   ```
   - Detect `--resume` flag: if present, use resume mode (Steps 4 and 5 are modified).
   ```

4. **Update Step 4 heading and content.** Replace the current Step 4 with a branched version:

   ```markdown
   ### Step 4: Parse tasks.md and Create Task Entries

   **Normal mode (no --resume flag):**

   [Keep existing Step 4 content exactly as-is]

   **Resume mode (--resume flag):**

   Use the `parse_tasks.py` script with `--pending-only` to get only pending tasks:

   ```bash
   python3 .claude/scripts/parse_tasks.py --change <change-id> --pending-only
   ```

   Parse the JSON output. Check for edge cases:

   - If `pending_count` is 0: Display "All tasks already completed for change <change-id>. Nothing to resume." and STOP (proceed to Step 8 for optional commit).
   - If `failed_count` > 0: Display "Note: <N> task(s) previously failed and will be skipped: <failed_ids>. Use normal apply mode to re-attempt."

   Display resume summary:
   ```
   ============================================================
   RESUME MODE: <pending_count> pending of <task_count> total tasks
   ============================================================
   Completed: <completed_count> (<completed_ids joined by comma>)
   Failed: <failed_count> (<failed_ids joined by comma, or "none">)
   Pending: <pending_count>
   ============================================================
   ```

   For each PENDING task in the output (the `tasks` array):
   1. Call `TaskCreate` with subject, description, activeForm (same as normal mode)
   2. Store ID mapping: `{ "T3": "<new-id>", "T4": "<new-id>" }`

   Note: The `blockedBy` references in the output already exclude completed tasks
   (the script cleaned them). Wire dependencies normally using the mapping table.

   After all TaskCreate calls, wire dependencies via TaskUpdate (same as normal mode).
   ```

5. **No changes to Step 5 (Wave Loop)** -- it works identically whether tasks came from normal mode or resume mode.

6. **Add to the TaskCreate list** (the initialization tasks at the top): No changes needed. The orchestrator's own meta-tasks (Steps 1-11) remain the same. The difference is only in Step 4's behavior.

---

#### Step 3: Simplify resume command

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs`

**Changes to Step 4 (Fetch Tasks):**

Replace the `get_tasks.py` call with `parse_tasks.py --pending-only`:

```bash
python3 .claude/scripts/parse_tasks.py --change "<change_id>" --pending-only
```

This reads from tasks.md (durable) instead of `~/.claude/tasks/` (ephemeral).

**Error handling changes:**
- Remove `session_not_found` handling (no longer relevant since we read tasks.md)
- Replace `change_not_found` with file-not-found error from parse_tasks.py
- Keep orphaned session handling but add note that it only applies to registry cleanup

**Changes to Step 5 (Hydrate Tasks):**

Replace the entire Clone & Hydrate protocol with a simpler display-only step. Resume no longer creates TaskCreate entries -- it just shows the state and tells the user what command to run.

```markdown
### Step 5: Display Task State and Resume Instructions

Based on the parse_tasks.py output:

If `pending_count` is 0:
  Display: "All tasks already completed for change <change-id>. Nothing to resume."
  Suggest: "/judospec:archive <change-id>"
  STOP workflow.

Otherwise, display:

```
============================================================
JUDOSPEC Resume Ready
============================================================

Change ID: <change_id>
Phase: <active_phase from registry>

Task State:
  Completed: <completed_count> task(s)
  <list completed_ids with subjects if available>

  Failed: <failed_count> task(s)
  <list failed_ids if any>

  Pending: <pending_count> task(s)
  <list pending tasks with subjects and blockedBy>

To continue execution, run:

  /judospec:apply <change_id> --resume

============================================================
```
```

**Remove Steps 6-7** (Phase context injection and completion summary) -- these are no longer needed since resume is now a lightweight status + instruction command, not a hydration command.

**Update the TaskCreate list** at the top of the file to reflect the simplified flow:

```
TaskCreate calls (execute sequentially):
1. subject: "Show status dashboard"
   description: "Run judospec_registry.py status..."
   activeForm: "Showing dashboard"

2. subject: "Ask to resume or exit"
   description: "Ask user whether to resume..."
   activeForm: "Asking to resume"

3. subject: "Display change selection menu"
   description: "Present menu to user..."
   activeForm: "Displaying menu"

4. subject: "Fetch task state from tasks.md"
   description: "Run parse_tasks.py --pending-only to get durable task state. Handle errors."
   activeForm: "Fetching task state"

5. subject: "Display resume instructions"
   description: "Show task state breakdown and print the /judospec:apply --resume command."
   activeForm: "Displaying instructions"
```

---

#### Step 4: Consider deprecating get_tasks.py

With the move to tasks.md as the source of truth for resume, `get_tasks.py` is no longer called by any command. Options:

- **Keep it** as a utility for debugging or future use
- **Deprecate it** with a note in the docstring
- **Remove it** after confirming no other command uses it

**Recommendation:** Add a deprecation note to the docstring for now. Remove in a future cleanup pass.

---

### New Script Specification Summary

**Script:** `parse_tasks.py` (extended, not new)

**New argument:** `--pending-only` (store_true)

**Input:** `--change <change-id>` (existing), `--pending-only` (new, optional)

**Output (when `--pending-only` is set):**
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

**Key behaviors:**
- `blockedBy` arrays have completed task IDs removed (resolved as satisfied)
- Failed task IDs are excluded from pending tasks
- `status` field is parsed from tasks.md (dual-written by `update_task_status.py`)
- Missing `status` field treated as `"pending"`
- `has_verify_model` always reflects the full task set

**Error handling:** Same as existing (JSON error to stderr, exit 1).

---

### Architecture Diagram

```
NORMAL APPLY FLOW:
  /judospec:apply <id>
    -> template_manager.py --command apply (prereq check)
    -> parse_tasks.py --change <id> (parse ALL tasks)
    -> TaskCreate for ALL tasks
    -> Wire dependencies
    -> Wave loop (dispatch agents)
    -> update_task_status.py (dual-write on completion)

RESUME FLOW:
  /judospec:resume
    -> judospec_registry.py status (dashboard)
    -> parse_tasks.py --change <id> --pending-only (read durable state)
    -> Display pending/completed breakdown
    -> Print: "/judospec:apply <id> --resume"

  /judospec:apply <id> --resume
    -> template_manager.py --command apply (prereq check -- same)
    -> parse_tasks.py --change <id> --pending-only (get PENDING tasks only)
    -> TaskCreate for PENDING tasks only
    -> Wire dependencies (completed refs removed from blockedBy)
    -> Wave loop (identical to normal mode)
    -> update_task_status.py (dual-write -- same)
```

---

### Key Design Decisions

1. **tasks.md is the single source of truth for resume.** No more dependency on `~/.claude/tasks/` session storage. This is more robust and eliminates orphaned session problems.

2. **parse_tasks.py extended, not a new script.** Keeps parsing logic in one place. The `--pending-only` flag is additive.

3. **Resume command becomes lightweight.** It shows status and prints a command. No more Clone & Hydrate complexity.

4. **No "same session" requirement.** Since we read from files, `/clear` is fine. The `--resume` flag on apply is self-contained.

5. **Failed tasks are skipped.** Resume-mode does not retry failed tasks. This prevents infinite retry loops. Normal apply (without --resume) starts fresh.

6. **blockedBy cleaning happens in the script.** Apply doesn't need to know about completed tasks -- the script removes completed IDs from blockedBy before returning.

## Resolution

root_cause: Design exploration -- no bug. Architecture analysis complete.
fix: Implementation prompt written with concrete file changes.
verification: Design reviewed against all existing scripts and commands.
files_changed: []
