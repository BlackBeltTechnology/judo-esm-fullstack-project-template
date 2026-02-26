---
status: resolved
trigger: "Investigate design opportunity: mid-workflow correction for judospec apply pipeline"
created: 2026-02-24T00:00:00
updated: 2026-02-24T00:00:00
type: architecture-discovery
---

# Architecture Discovery: Mid-Workflow Correction for Judospec Apply Pipeline

## Executive Summary

The judospec pipeline (proposal -> apply -> verify -> backpropagate) is a forward-only flow. Once `proposal.md` and `tasks.md` are written, they are consumed as-is. Once apply launches and creates Claude Code Task entries, there is no mechanism to modify the task list mid-execution. The existing backpropagator pattern (creating fix tasks from verification gaps) is the closest analog to a correction mechanism and can serve as the foundation for user-initiated corrections.

---

## 1. Current Architecture: Complete Data Flow

### 1.1 Pipeline Phases

```
/judospec:research -> /judospec:proposal -> /judospec:apply -> [verify] -> [backpropagate] -> [commit]
```

### 1.2 Artifact Lifecycle

| Artifact | Created By | Consumed By | Location | Mutable? |
|----------|-----------|-------------|----------|----------|
| `description.md` | User/research | proposal-writer | `judospec/changes/<id>/description.md` | Yes (before proposal) |
| `research.md` | judo-researcher agents | proposal-writer | `judospec/changes/<id>/research.md` | Yes (before proposal) |
| `research/*.md` | judo-researcher agents | proposal-writer | `judospec/changes/<id>/research/` | Yes (before proposal) |
| `proposal.md` | judo-proposal-writer | apply orchestrator, verifier, backpropagator | `judospec/changes/<id>/proposal.md` | Append-only (Gap Fixes) |
| `tasks.md` | judo-proposal-writer | parse_tasks.py, apply orchestrator, backpropagator | `judospec/changes/<id>/tasks.md` | Yes (status updates, fix task appends) |
| `verification.md` | judo-verifier | backpropagator | `judospec/changes/<id>/verification.md` | Overwritten per cycle |
| `build.log` | judo-verifier | N/A | `judospec/changes/<id>/logs/build.log` | Overwritten per build |
| `summary.md` | judo-summarizer | N/A | `judospec/summaries/<id>.md` | Created once |

### 1.3 State Storage: Three-Layer Model

**Layer 1: File System (persistent across sessions)**
- `judospec/changes/<id>/` directory tree contains all artifacts
- `tasks.md` is the source of truth for task definitions and status
- `update_task_status.py` writes status changes to tasks.md (dual-write with Task API)

**Layer 2: Claude Code Task API (session-scoped)**
- TaskCreate/TaskUpdate/TaskList manage in-session task state
- Task IDs are session-scoped (not stable across sessions)
- ID mapping table maintained in orchestrator memory: `{ "T1": "<session-id>", "T2": "<session-id>" }`
- Task state lost on session end; tasks.md persists

**Layer 3: SQLite Registry (persistent across sessions)**
- `~/.claude/judospec/state/registry.db`
- Tracks: change_id, session_uuid, active_phase, status, files_touched, verify_retries
- Phases: idle, research, proposal, apply, verify, mini-apply, archived
- Status: active, completed, error, archived
- Updated by orchestrators (inline scripts) and Stop hooks (session journaling only)

### 1.4 Detailed Apply Flow

```
Step 1: Parse arguments (change-id, --skip-verify)
Step 2: Resolve active change (registry query or user prompt)
         -> template_manager.py --command apply validates tasks.md exists
         -> judospec_registry.py update-phase --phase apply
Step 3: Read settings (max_concurrent, auto_commit)
Step 4: Parse tasks.md via parse_tasks.py
         -> Returns JSON: { tasks: [...], has_verify_model: bool, task_count: int }
         -> For each task: TaskCreate -> store ID mapping
         -> Wire blockedBy dependencies via TaskUpdate
Step 5: Execute wave loop
         -> Poll TaskList for current state
         -> Deadlock detection (3 stale polls = deadlock)
         -> Find unblocked tasks (pending + all deps completed)
         -> Serial enforcement: max 1 judo-model-designer in-progress
         -> Dispatch agents via Task tool (inject_change_context.py prepends @ refs)
         -> Parse <agent_result> XML from each agent
         -> On success: TaskUpdate(completed) + update_task_status.py
         -> On failure: cascade-fail dependents + update_task_status.py
         -> T-VERIFY-MODEL special handling:
            If gaps: spawn backpropagator -> create fix tasks -> reset T-VERIFY-MODEL to pending
            If no gaps: mark completed, code tasks unblock naturally
Step 5b: E2E auto-detection (conditional, after wave loop)
Step 6: End-pipeline verification (judo-verifier, conditional on --skip-verify)
Step 7: Backpropagation loop (if verification found gaps)
         -> Gap comparison (circular behavior detection)
         -> Spawn backpropagator -> create fix tasks in tasks.md and Task API
         -> Re-enter wave loop for fix tasks
         -> Re-run verification
         -> Loop until pass or circular behavior
Step 8: Git commit (conditional on auto_commit)
Step 9: Display completion summary
Step 10: Generate change summary (judo-summarizer)
```

---

## 2. Backpropagator Architecture (Existing Pattern)

### 2.1 How It Works

The backpropagator (`judo-change-backpropagator` agent) is the system's existing self-correction mechanism. It operates in two contexts:

**Context A: Mid-pipeline model verification (T-VERIFY-MODEL fails)**
- Triggered: When T-VERIFY-MODEL completes with `<gaps>` in its `<agent_result>`
- Input: `verification.md` with gap details
- Output:
  1. Appends `## Gap Fixes` section to `proposal.md` (append-only, preserves original)
  2. Adds fix task entries to `tasks.md` (T-MODEL-FIX-{cycle} IDs)
- Orchestrator then: creates TaskCreate for new tasks, resets T-VERIFY-MODEL to pending, re-enters wave loop

**Context B: End-pipeline acceptance verification (Step 7)**
- Triggered: When judo-verifier finds acceptance criteria gaps
- Input: `verification.md` with gap details
- Output: Same as above (Gap Fixes section + fix tasks in tasks.md)
- Orchestrator then: creates TaskCreate for new tasks, re-enters wave loop, re-runs verification
- Circular behavior detection: if same gaps reappear, loop breaks

### 2.2 Key Backpropagator Behaviors

1. **Reads** verification.md, proposal.md, tasks.md
2. **Appends** Gap Fixes section to proposal.md (never overwrites original content)
3. **Appends** fix task entries to tasks.md YAML
4. **Returns** `<agent_result>` XML with `<new_tasks>` containing task metadata
5. **Constrained** by guards: can only write to proposal.md and tasks.md paths
6. **Validated** by PostToolUse hook: checks proposal.md has Gap Fixes section, tasks.md has fix_for traceability

### 2.3 Reusability Assessment

The backpropagator pattern is **highly reusable** for user-initiated corrections because:

- It already knows how to append fix tasks to tasks.md
- It already knows how to preserve proposal.md content while adding corrections
- The orchestrator already handles creating new TaskCreate entries from backpropagator output
- The wave loop already handles mixing original + fix tasks

**What it CANNOT do currently:**
- Accept user-provided correction instructions (it reads verification.md, not user input)
- Delete or replace existing tasks (it only appends)
- Modify tasks that are already in-progress or completed
- Handle the case where a task needs to be replaced rather than added

---

## 3. Task Management Deep Dive

### 3.1 tasks.md Format

```yaml
tasks:
  - id: T1
    subject: "Add Customer entity"
    agent: judo-model-designer
    blockedBy: []
  - id: T2
    subject: "Add Order entity"
    agent: judo-model-designer
    blockedBy: [T1]
  - id: T-VERIFY-MODEL
    subject: "Verify model changes and build"
    agent: judo-verifier
    blockedBy: [T2]
```

After apply starts, status fields are added by `update_task_status.py`:
```yaml
  - id: T1
    status: completed
    subject: "Add Customer entity"
    ...
```

### 3.2 parse_tasks.py Behavior

- Reads tasks.md from `judospec/changes/<id>/tasks.md`
- Extracts YAML from markdown code fence (```yaml ... ```)
- Line-based parser: recognizes `- id:`, `subject:`, `agent:`, `description:`, `blockedBy:`
- Derives `activeForm` from subject verb (e.g., "Add X" -> "Adding X")
- Returns JSON with tasks array, has_verify_model flag, task_count
- **Does NOT filter by status** -- returns all tasks including completed/failed ones

### 3.3 update_task_status.py Behavior

- Finds task by ID in tasks.md content
- Adds or replaces `status:` field on the line after `- id:`
- Writes the entire file back
- **Regex-based, line-by-line** -- no full YAML parser

### 3.4 Task ID Mapping Problem

The apply orchestrator maintains an in-memory mapping:
```
{ "T1": "<session-task-id-1>", "T2": "<session-task-id-2>", ... }
```

This mapping:
- Lives only in orchestrator's context window
- Is rebuilt from scratch on each apply invocation
- Is NOT persisted to any file
- Is extended when backpropagator creates fix tasks

**Implication for corrections:** A correction mechanism that adds/removes tasks mid-flow must update both tasks.md AND the in-memory ID mapping.

---

## 4. Proposal Lifecycle

### 4.1 Creation

`/judospec:proposal` spawns `judo-proposal-writer` which:
1. Reads research artifacts (research.md, research/*.md)
2. Produces `proposal.md` with: Approach, Model Requirements, Acceptance Criteria
3. Produces `tasks.md` with YAML task definitions
4. Guard hook ensures writes only to proposal.md, tasks.md, spec.md paths

### 4.2 Consumption Points

**proposal.md is read by:**
- apply orchestrator: inject_change_context.py auto-injects as @ reference to every Task dispatch
- judo-verifier: reads Acceptance Criteria for verification checks
- judo-change-backpropagator: reads original proposal to preserve while appending Gap Fixes
- judo-summarizer: reads proposal for summary generation

**tasks.md is read by:**
- parse_tasks.py: parses task definitions for apply orchestrator
- apply orchestrator: dual-write status updates via update_task_status.py
- judo-change-backpropagator: reads existing tasks to determine next task ID numbers, appends fix tasks

### 4.3 Current Mutability

- **proposal.md**: Created once by proposal-writer. Only modified by backpropagator (append-only Gap Fixes). Validator enforces original sections preserved.
- **tasks.md**: Created by proposal-writer. Modified by: update_task_status.py (status field updates), backpropagator (appends fix tasks).

### 4.4 Pre-Apply Window

Between `/judospec:proposal` and `/judospec:apply`, files are on disk and editable. The proposal.md Step 5 completion summary explicitly says:
```
Next Steps:
  -> Edit: Manually adjust proposal.md or tasks.md before applying
```

**But there is no tooling support for this.** The user would need to manually edit YAML in tasks.md, which is error-prone.

---

## 5. Resume Flow

### 5.1 How Resume Works

`/judospec:resume` implements a **Clone & Hydrate** pattern:
1. Queries registry for active changes
2. Fetches task state from Claude Code's native storage (`~/.claude/tasks/<session_uuid>/*.json`) via `get_tasks.py`
3. Creates new TaskCreate entries in current session for each old task
4. Maintains ID remapping table: `{ oldId: newId }`
5. Sets statuses and dependencies in new session
6. Injects phase context based on registry active_phase

### 5.2 Resume Limitations

- Task state comes from Claude's native storage, which may not survive session cleanup
- Orphaned sessions (native storage deleted) cannot be resumed
- Large task lists (>15) are collapsed: completed tasks become a single summary task
- **Resume does NOT re-read tasks.md** -- it reads Claude's native task JSON files
- No mechanism to "resume with corrections"

### 5.3 Implication for Corrections

Resume demonstrates that task state can be reconstructed. A correction mechanism could:
- Read tasks.md (the persistent source of truth)
- Present current state to user
- Accept corrections
- Re-create task entries with corrections applied

---

## 6. Registry State Transitions

### 6.1 Phase Lifecycle

```
idle -> research -> proposal -> apply -> [completed/error]
                                  |
                                  +-> archived (via /judospec:archive)
```

### 6.2 Columns Relevant to Corrections

| Column | Purpose | Correction Relevance |
|--------|---------|---------------------|
| active_phase | Current workflow phase | Would need new phase (e.g., "correcting") or stay in "apply" |
| status | active/completed/error | Corrections happen while status=active |
| verify_retries | Counter for backprop cycles | Could track correction cycles |
| session_uuid | Links to Claude task storage | Changes each session; correction may be new session |
| last_command | What was running | Would show correction command |

### 6.3 No "Correction" Phase Exists

The registry has no concept of mid-pipeline correction. Adding one would require:
- New phase value (or reuse "apply" with a sub-state)
- New status tracking for correction cycles
- Potentially new columns for correction metadata

---

## 7. Intervention Points Analysis

### 7.1 Point A: Pre-Apply (Proposal Editing)

**When:** After `/judospec:proposal`, before `/judospec:apply`

**Current state:** Files on disk, no Task entries yet, registry phase = "proposal" status = "completed"

**What exists:**
- proposal.md and tasks.md are plain files, manually editable
- template_manager.py validates tasks.md exists before apply starts
- parse_tasks.py will parse whatever YAML is in tasks.md

**What's missing:**
- No command to edit proposal/tasks interactively
- No validation that edited tasks.md is structurally correct
- No way to re-run proposal-writer with corrections without losing existing content

**Difficulty: LOW** -- Files are static, no running state to manage

**Suggested approach:** A `/judospec:correct proposal <change-id>` command that:
1. Reads current proposal.md and tasks.md
2. Asks user what needs changing
3. Spawns a "proposal-corrector" agent (or reuses proposal-writer with correction context)
4. Writes corrected files
5. Validates structural integrity

### 7.2 Point B: Mid-Apply (Task Correction During Wave Loop)

**When:** During `/judospec:apply` execution, between wave iterations

**Current state:** Some tasks completed, some in-progress, some pending. Both Task API and tasks.md have state.

**What exists:**
- Wave loop polls TaskList each iteration (natural pause point)
- Backpropagator can create new fix tasks
- update_task_status.py can mark tasks as failed
- ID mapping table tracks all tasks

**What's missing:**
- No mechanism for user to interrupt and provide corrections
- No way to mark a pending task as "replaced" or "cancelled"
- No way to inject user-provided replacement tasks into the wave loop
- Deadlock detection only watches for stale state, not user interrupts

**Difficulty: HIGH** -- Must coordinate Task API state, tasks.md state, and orchestrator memory

**Suggested approach:** This is the hardest intervention point. Options:
1. **AskUserQuestion checkpoint:** After each wave, optionally ask user if corrections needed (adds latency)
2. **Hook-based interruption:** A file-based signal (e.g., `judospec/changes/<id>/CORRECT.md`) that the wave loop checks for
3. **Separate command:** `/judospec:correct apply <change-id>` that operates on tasks.md and creates a resume-compatible state

### 7.3 Point C: Post-Verification (Before Backpropagation)

**When:** After Step 6 (verification finds gaps), before Step 7 (backpropagation)

**Current state:** All original tasks completed, verification.md exists with gaps, backpropagator not yet spawned.

**What exists:**
- Backpropagator pattern already creates fix tasks from gaps
- Gap comparison loop detects circular behavior
- The orchestrator decides whether to enter backpropagation

**What's missing:**
- No option for user to review gaps and provide their own fix tasks
- No way to override backpropagator's fix task suggestions
- No hybrid mode (backpropagator suggests, user approves/edits)

**Difficulty: MEDIUM** -- Verification is complete, state is settled, just need to intercept before backpropagation

**Suggested approach:** Before spawning backpropagator, offer user a choice:
1. Auto-fix (current behavior: spawn backpropagator)
2. Manual correction (user provides fix instructions, which are used as input to a correction agent)
3. Accept as-is (skip backpropagation, proceed to commit)

### 7.4 Point D: Post-Failure (Task Failed, Resume with Corrections)

**When:** Apply partially completed, some tasks failed (either cascade or direct failure)

**Current state:** tasks.md has status markers, registry phase = "apply" status = "error" or "active", some work done.

**What exists:**
- `/judospec:resume` can hydrate task state from previous session
- tasks.md persists status across sessions
- parse_tasks.py reads all tasks (no status filter)

**What's missing:**
- Resume re-creates ALL tasks (including completed ones as summary)
- No way to "resume with corrections" -- modify failed/pending tasks before re-execution
- Re-running `/judospec:apply` starts fresh (re-parses tasks.md, creates new Task entries)
- No concept of "skip completed tasks" in apply

**Difficulty: MEDIUM-HIGH** -- Need to distinguish completed work from remaining work

**Suggested approach:** A `/judospec:correct resume <change-id>` that:
1. Reads tasks.md with status markers
2. Shows user completed vs. failed vs. pending tasks
3. Allows user to edit/replace/delete pending and failed tasks
4. Writes corrected tasks.md
5. A modified apply that can "skip" already-completed tasks

---

## 8. Backpropagator Pattern Extension for User Corrections

### 8.1 Current Backpropagator Input/Output Contract

**Input:** Spawned via Task tool with prompt containing:
- `@verification.md` reference (gap details)
- Change ID
- Verification type (model or acceptance)

**Output:** `<agent_result>` XML with:
- `<new_tasks>`: array of `<task>` elements with id, description, agent, severity, source
- `<verdict>`: pass or fail
- `<task_count>`: number of fix tasks created

**Side effects:**
- Appends `## Gap Fixes` section to proposal.md
- Appends fix task YAML entries to tasks.md

### 8.2 Proposed "User Correction" Extension

A user correction agent (could be a new agent or extended backpropagator) would:

**Input:** Spawned with prompt containing:
- User's correction instructions (natural language)
- `@proposal.md` reference (current design)
- `@tasks.md` reference (current task plan with statuses)
- Change ID

**Output:** Same `<agent_result>` XML contract as backpropagator:
- `<new_tasks>`: replacement/new tasks
- `<deleted_tasks>`: tasks to remove (NEW field)
- `<modified_tasks>`: tasks to update (NEW field)

**Side effects:**
- Appends `## User Correction` section to proposal.md (audit trail)
- Modifies tasks.md: remove deleted tasks, add new tasks, update modified tasks

### 8.3 Orchestrator Changes Needed

The apply orchestrator would need:

1. **Task cancellation logic:** Mark tasks as "cancelled" in both Task API and tasks.md
2. **Task replacement logic:** Cancel old task + create new task with same/updated dependencies
3. **Dependency rewiring:** If a cancelled task was in other tasks' blockedBy, update dependencies
4. **Status check on correction:** Only allow correction of pending/failed tasks (not completed ones)

---

## 9. Key Scripts and Files Summary

### Commands
| File | Role |
|------|------|
| `commands/judospec/proposal.md.hbs` | Orchestrates proposal creation |
| `commands/judospec/apply.md.hbs` | Orchestrates task execution (765 lines, the main pipeline) |
| `commands/judospec/resume.md.hbs` | Resumes interrupted sessions via Clone & Hydrate |

### Agents
| File | Role |
|------|------|
| `agents/judo-proposal-writer.md.hbs` | Creates proposal.md + tasks.md from research |
| `agents/judo-change-backpropagator.md.hbs` | Creates fix tasks from verification gaps |
| `agents/judo-verifier.md.hbs` | Verifies implementation against acceptance criteria |

### Scripts
| File | Role |
|------|------|
| `scripts/parse_tasks.py.hbs` | Parses tasks.md YAML -> JSON (line-based parser) |
| `scripts/update_task_status.py.hbs` | Updates task status in tasks.md (regex-based) |
| `scripts/judospec_registry.py.hbs` | SQLite registry for cross-session state |
| `scripts/template_manager.py.hbs` | Validates prerequisites, scaffolds files |
| `scripts/get_tasks.py.hbs` | Fetches task state from Claude Code native storage |

### Hooks
| File | Role |
|------|------|
| `hooks/judospec/context/inject_change_context.py.hbs` | Auto-injects @ refs for change files into Task prompts |
| `hooks/judospec/registry/register_change.py.hbs` | Stop hook for session journaling |
| `hooks/judospec/guards/backpropagator_guard.py.hbs` | Constrains backpropagator writes to proposal.md + tasks.md |
| `hooks/judospec/validators/backpropagator_validator.py.hbs` | Validates backpropagator output format |

---

## 10. Recommended Design Approach

### Phase 1: Pre-Apply Correction (LOW effort, HIGH value)

Create `/judospec:correct` command that operates on the proposal/tasks artifacts before apply starts.

**New files needed:**
- `commands/judospec/correct.md.hbs` -- orchestrator command
- `agents/judo-corrector.md.hbs` -- agent that reads current artifacts and user instructions, rewrites tasks.md

**Modified files:**
- `scripts/template_manager.py.hbs` -- add "correct" command to MANIFEST (prerequisites: tasks.md exists)
- `scripts/parse_tasks.py.hbs` -- no changes needed (already parses any valid YAML)

### Phase 2: Post-Verification User Choice (MEDIUM effort, HIGH value)

Modify apply.md.hbs Step 7 to offer user a choice before auto-backpropagating.

**Modified files:**
- `commands/judospec/apply.md.hbs` -- add AskUserQuestion before backpropagation
- Possibly a new corrector agent variant that takes user instructions instead of verification.md

### Phase 3: Mid-Apply Interruption (HIGH effort, MEDIUM value)

Add file-based signal checking to the wave loop for mid-execution corrections.

**New files needed:**
- Signal file convention (`judospec/changes/<id>/PAUSE.md` or similar)
- Correction handler logic in apply.md.hbs
- Scripts for task deletion/replacement in tasks.md

**Modified files:**
- `commands/judospec/apply.md.hbs` -- wave loop checks for signal file
- `scripts/update_task_status.py.hbs` -- add "cancelled" status support
- `scripts/parse_tasks.py.hbs` -- handle cancelled tasks

### Phase 4: Resume with Corrections (MEDIUM effort, MEDIUM value)

Modify resume to support "resume with corrections" mode.

**Modified files:**
- `commands/judospec/resume.md.hbs` -- add correction option
- Need "skip completed" logic for re-apply

---

## Resolution

root_cause: N/A (design investigation, not a bug)
investigation_type: architecture_discovery
files_analyzed: 15+ template files across commands, agents, scripts, hooks
intervention_points_identified: 4 (pre-apply, mid-apply, post-verification, post-failure)
reusable_patterns: backpropagator task creation, dual-write (Task API + tasks.md), inject_change_context hook
