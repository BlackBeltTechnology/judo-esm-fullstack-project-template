# Phase 14: Serial Model-Designer Enforcement with Verifier-Owned Build and Validation Workflow - Research

**Researched:** 2026-02-17
**Domain:** Apply pipeline restructuring -- model editing serialization, build/validation ownership transfer, fix-loop delegation
**Confidence:** HIGH

## Summary

This research documents the current state of the apply pipeline's model editing workflow and maps every component that Phase 14 must change. The apply command (`apply.md.hbs`) orchestrates agents via a wave loop that dispatches unblocked tasks up to `max_concurrent` (default 3), with no special serialization for any agent type -- model-designers can run in parallel today. The T-FINALIZE sentinel is a task in `tasks.md` assigned to `judo-model-designer` that runs a 6-step finalize sequence (validate ESM, transform/build model, validate derived, save, build). Verification runs after the wave loop as a separate step (Step 7) using `judo-verifier`, and backpropagation (Step 8) creates fix tasks via `judo-change-backpropagator` and re-enters the wave loop.

Phase 14 restructures this flow fundamentally: (1) model-designer runs serially (max 1 per wave), enforced both in the proposal writer's task chaining and the apply command's dispatch logic; (2) T-FINALIZE is eliminated and replaced by T-VERIFY-MODEL, a verifier-owned task that runs `transform --load`, verifies model requirements, and builds; (3) build failures route through the backpropagator to create T-MODEL-FIX-{cycle} tasks; (4) retry limits are settings-driven with hook enforcement; (5) a model query guard (from Phase 13) is pulled into this phase.

**Primary recommendation:** Plan changes across 7 template files (apply.md.hbs, judo-proposal-writer.md.hbs, judo-verifier.md.hbs, judo-model-designer.md.hbs, settings.json.hbs, guard hooks) plus 2 new files (retry-limit hook, model-query-guard hook), working bottom-up: skills/settings first, then agent templates, then proposal writer rules, then apply command orchestration.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Serial enforcement (dual enforcement)
- **Both** proposal writer AND apply command enforce serial model-designer execution
- Proposal writer chains ALL model-designer tasks into a single sequential chain: T1 -> T2 -> T3 (regardless of whether they touch related entities)
- Apply command rule: "Dispatch at most 1 model-designer task per wave. Other agent types respect max_concurrent."
- When a second model-designer is unblocked but one is already running, silently defer to next wave (no log message)
- Only model-designer (write) is serialized -- agents with judo-model-cli-readonly can run in parallel with everything, including a running designer

#### T-FINALIZE elimination and T-VERIFY-MODEL sentinel
- T-FINALIZE sentinel is **eliminated entirely** -- no longer exists
- New sentinel: **T-VERIFY-MODEL** with `agent: judo-verifier` replaces it
- T-VERIFY-MODEL is an explicit task in tasks.md (proposal writer creates it, not auto-injected)
- T-VERIFY-MODEL `blockedBy` only the **last** model task in the chain (since tasks are already chained, no need to list all)
- All code/test tasks `blockedBy: [T-VERIFY-MODEL]` -- code tasks only unblock after model verification passes
- Proposal writer example updated to show: T1 -> T2 -> T3 -> T-VERIFY-MODEL -> T4 (backend), T5 (frontend)
- Proposal writer knows both rules: sequential chaining AND T-VERIFY-MODEL sentinel

#### Pipeline flow (complete sequence)
1. Model designer edits (T1 -> T2 -> T3, sequential chain)
2. T-VERIFY-MODEL (verifier):
   a. `transform --load` (refresh derived models in memory for querying)
   b. Query models to verify ALL items in proposal.md `## Model Requirements` section
   c. `./judo.sh build` (generate code from model)
   d. If any step fails -> fix loop (see below)
3. Code tasks unblock (backend/frontend implement custom operations)
4. End-pipeline verification:
   a. Conditional full build (only if backend-developer or frontend-developer tasks ran)
   b. Acceptance criteria from proposal.md
   c. Build output always to log file: `judospec/changes/<change-id>/logs/build.log`

#### Build-failure fix loop
- Subagents cannot spawn subagents -- fix loop goes through the orchestrator
- When T-VERIFY-MODEL fails: apply command dispatches **backpropagator** (not designer directly)
- Backpropagator creates fix tasks with convention: **T-MODEL-FIX-{cycle}** (e.g., T-MODEL-FIX-1, T-MODEL-FIX-2)
- Fix task naming tracks cycle count so loop progress is visible
- Code tasks remain blocked until T-VERIFY-MODEL eventually succeeds
- Designer receives error context: error details + verification.md (inject-change-context.py handles injection)

#### Retry limits (settings-driven with hook enforcement)
- **Separate counters** for model verification and acceptance verification
- Settings: `workflow.model_verify_max_retries` (default: 3) and `workflow.acceptance_verify_max_retries` (default: 3)
- Retry counter stored **per-change in meta.json** (not /tmp/)
- **PreToolUse hook on Task(judo-verifier)** checks retry count before allowing dispatch
- When limit exceeded, hook blocks with actionable message:
  "Build-fix retry limit (N) reached for <change-id>. Review errors manually, check model research, then reset counter with /judospec:apply --reset-retries"
- This is the **first settings.json-driven hook validation** in the pipeline

#### Verifier scope and skills
- Verifier gets **judo-model-cli-readonly** skill added (for model queries and transform --load)
- transform --load is part of judo-model-cli-readonly (considered readonly -- refreshes derived models in memory, doesn't edit source)
- `save` stays write-only -- NOT in readonly skill
- Verifier uses Bash for `./judo.sh build` (already has Bash access)
- No Task tool for verifier -- it reports back to orchestrator only
- Same `<agent_result>` XML schema for both mid-pipeline and end-pipeline verification
- Orchestrator crafts different prompts based on context; verifier acts based on what the prompt asks

#### Model query guard (pulled from Phase 13)
- PreToolUse hook on Bash, applies to **ALL agents with Bash** (not just readonly agents)
- **Allowlist pattern**: only `model/*.model` files are queryable
- NOT a blocklist of suffixes -- allowlist is simpler and catches future suffixes automatically
- Blocks any judo-cli query targeting model files outside the allowed pattern

#### Designer scope
- judo-model-cli already does NOT include build commands -- no changes needed to designer's tool access
- Designer's Output Schema unchanged: still reports task_id, files_modified, affected_models
- Scope reduction is about removing build/validate **responsibility from instructions**, not tool access

#### Fix task naming conventions
- Model fixes (from T-VERIFY-MODEL failure): **T-MODEL-FIX-{cycle}** (one per retry cycle)
- Acceptance fixes (from end-pipeline verification failure): **T-FIX-*** (existing backpropagation convention)
- Different prefix distinguishes model fix cycles from acceptance fix cycles

#### Orchestrator updates
- T-VERIFY-MODEL handled within the wave loop (no distinct step -- merged)
- Apply command's orchestrator task list renumbered sequentially (finalize step removed)
- Wave progress display shows fix cycle count: "Model verify: attempt 2/3"
- Template rule for serial enforcement (not settings-driven): "Dispatch at most 1 model-designer per wave"

### Claude's Discretion

(No explicit Claude's Discretion section in CONTEXT.md -- all decisions are locked)

### Deferred Ideas (OUT OF SCOPE)

- Phase 13 model query guard is pulled INTO Phase 14 -- but remaining Phase 13 items (inline script extraction, visual changelog, context injection) stay in Phase 13
- Phase 13 depends on Phase 12; Phase 14's dependency on Phase 13 should be updated since the guard is now in Phase 14
</user_constraints>

## Current State Analysis

### Apply Command Wave Loop (apply.md.hbs)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`

The apply command is a 10-step orchestrator:

| Step | Name | Current Behavior |
|------|------|-----------------|
| 1 | Parse arguments | Extract change-id, `--user-check`, `--skip-verify` flags |
| 2 | Resolve active change | Resolution chain: arg > state.md > meta.json scan > prompt |
| 3 | Read settings | Load supervision_level, max_concurrent, max_iterations, auto_commit |
| 4 | Parse tasks.md | `parse_tasks.py` extracts YAML, detects `has_finalize` flag |
| 5 | Execute wave loop | Main dispatch loop with deadlock detection |
| 5b | E2E auto-detection | Conditional: auto-detect E2E from frontend changes |
| 6 | Model finalize (T-FINALIZE) | Conditional: 6-step finalize sequence via judo-model-designer |
| 7 | Verification | Conditional: judo-verifier checks acceptance criteria |
| 8 | Backpropagation | Conditional: fix tasks for verification gaps, max 3 retries |
| 9 | Git commit | Conditional: delegate to judo-git-manager |
| 10 | Summary | Display completion summary |

**Wave loop mechanics (Step 5):**
```
LOOP:
  1. TaskList to get current state
  2. Deadlock detection (3 consecutive stale snapshots)
  3. Find unblocked tasks: pending + all blockedBy completed
  4. Exit conditions: all completed (success) or stuck (failure)
  5. For each unblocked (up to max_concurrent):
     a. TaskUpdate -> in_progress
     b. Determine agent from description
     c. Spawn agent via Task tool
     d. Parse <agent_result> XML
     e. On success: TaskUpdate completed + dual-write to tasks.md
     f. On failure: cascade fail dependents
  6. Display wave progress
  7. GOTO LOOP
```

**Critical observation:** The current wave loop has NO agent-type-aware dispatch rules. It dispatches any unblocked task up to `max_concurrent`, meaning two `judo-model-designer` tasks with no dependencies between them can run simultaneously.

**Task Management Protocol (orchestrator's own tasks):**
Currently 11 items. Step 8 is "Run model finalize sequence" (conditional on T-FINALIZE). This needs to be eliminated since T-FINALIZE goes away.

### T-FINALIZE Sentinel (Current)

**Created by:** `judo-proposal-writer` in tasks.md
**Agent:** `judo-model-designer`
**Triggered by:** Apply command Step 6 (separate from wave loop)

**Current T-FINALIZE execution (6 steps):**
1. Validate ESM: `judo_cli graphql '{ esm { _validation { errors { message } } } }'`
2. Transform: `./judo.sh build model`
3. Validate derived: `judo_cli graphql '{ psm { _validation { errors { message } } } }'`
4. Save: `judo_cli save`
5. Build: `./judo.sh build > .../logs/build.log 2>&1`

**T-FINALIZE wiring rules (current proposal writer):**
- T-FINALIZE `blockedBy` ALL model task IDs
- ALL code/test tasks `blockedBy` T-FINALIZE
- T-FINALIZE has `agent: judo-model-designer`

**Key difference with T-VERIFY-MODEL:**
- T-FINALIZE runs as a dedicated step (Step 6) OUTSIDE the wave loop
- T-VERIFY-MODEL will run INSIDE the wave loop as a regular task
- T-FINALIZE uses model-designer agent; T-VERIFY-MODEL uses verifier agent
- T-FINALIZE includes save; T-VERIFY-MODEL does not (designer already saves)

### Proposal Writer Task Chaining (Current)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs`

**Current behavior:**
- Model tasks can be independent (parallel): T1 and T2 both `blockedBy: []`
- T-FINALIZE depends on ALL model tasks: `blockedBy: [T1, T2]`
- Code tasks depend on T-FINALIZE: `blockedBy: [T-FINALIZE]`

**Example (current):**
```yaml
- id: T1
  agent: judo-model-designer
  blockedBy: []         # <-- independent
- id: T2
  agent: judo-model-designer
  blockedBy: []         # <-- independent (can run in parallel)
- id: T-FINALIZE
  agent: judo-model-designer
  blockedBy: [T1, T2]   # <-- waits for ALL model tasks
- id: T3
  agent: judo-backend-developer
  blockedBy: [T-FINALIZE]
```

**Required change for Phase 14:**
```yaml
- id: T1
  agent: judo-model-designer
  blockedBy: []         # <-- first in chain
- id: T2
  agent: judo-model-designer
  blockedBy: [T1]       # <-- chained sequentially
- id: T-VERIFY-MODEL
  agent: judo-verifier
  blockedBy: [T2]       # <-- only last model task
- id: T3
  agent: judo-backend-developer
  blockedBy: [T-VERIFY-MODEL]
```

### Model Designer Agent (Current)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs`

**Key attributes:**
- `model: sonnet` (implementation tier)
- `skills: judo-model-cli` (full CLI: mutations, queries, transforms, tracing)
- `tools: Read, Grep, Glob, Bash, AskUserQuestion`
- Guard hook: `model-designer-guard.py` (blocks .model direct access)
- SubagentStop: `format-agent-decision.py --output-fields "agent,status,artifacts,reason,task_id,files_modified,affected_models"`

**Current workflow instructions include:**
1. Query: check existing model structure
2. Plan: design the mutation approach
3. Dry-run: preview with `--dry-run`
4. Execute: run actual CLI command
5. Validate: verify results
6. Save/Discard: `judo_cli save` or `judo_cli discard --force`

**Phase 14 change:** The designer's instructions already focus on editing. The key change is removing the T-FINALIZE finalize sequence from being dispatched TO the designer. The designer's Output Schema stays the same. The "Standard Workflow" step 6 (Save) stays -- designer saves after editing. The finalize/build/validate responsibility moves to verifier.

### Verifier Agent (Current)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs`

**Key attributes:**
- `model: opus` (reasoning tier)
- `skills: judo-model-cli-readonly` (queries, transforms, tracing -- no mutations)
- `tools: Read, Write, Grep, Glob, Bash, AskUserQuestion`
- Guard hook: `verifier-guard.py` (bash whitelist: ls/cat/grep/find/head/tail/wc/python3/test/echo/stat/file/diff/mvn/judo_cli + ./judo.sh)
- Write restricted to `verification.md` paths only
- SubagentStop: `format-agent-decision.py --output-fields "agent,status,artifacts,reason,gaps,verification_results"`

**Current verifier dispatch (from apply Step 7):**
```
Verify implementation for change: <change-id>
Output destination: judospec/changes/<change-id>/verification.md
Read acceptance criteria from proposal.md and verify each criterion.
```

**Current capabilities already present:**
- `judo-model-cli-readonly` skill is already loaded (includes `transform --load`)
- Bash access already includes `./judo.sh` and `judo_cli`
- Already writes to `verification.md`

**Phase 14 changes needed:**
- Verifier gets a NEW dispatch context for T-VERIFY-MODEL (mid-pipeline model verification)
- Needs to run `transform --load`, query model requirements, and `./judo.sh build`
- Same `<agent_result>` XML schema works for both mid-pipeline and end-pipeline
- The verifier guard needs update to also allow writing to `build.log` (or build output goes to Bash stdout and is captured)

### Backpropagator Agent (Current)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs`

**Key attributes:**
- `model: sonnet` (implementation tier)
- `tools: Read, Write, Grep, Glob, AskUserQuestion` (no Bash)
- Guard: only writes to `proposal.md` and `tasks.md`
- Creates fix tasks with sequential numbering (T6, T7, etc.)
- Fix tasks get `fix_for` field for traceability

**Phase 14 changes needed:**
- Backpropagator needs to know about T-MODEL-FIX-{cycle} naming convention for model fixes
- When invoked for T-VERIFY-MODEL failure (vs end-pipeline acceptance failure), creates tasks with T-MODEL-FIX-{cycle} prefix
- The orchestrator must pass context about WHICH verification failed (model vs acceptance)

### Settings JSON (Current)

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs`

**Current schema:**
```json
{
  "permissions": { "allow": [...], "deny": [] },
  "hooks": { "PostToolUse": [...] },
  "workflow": {
    "supervision_level": 0,
    "max_iterations": 20
  },
  "agents": { "max_concurrent": 3 },
  "logging": { "level": "info" },
  "integration": { "version_control": { "auto_commit": true } },
  "model_tiers": { "reasoning": "opus", "implementation": "sonnet", "utility": "haiku" },
  "agent_tiers": { ... }
}
```

**Phase 14 additions needed:**
```json
{
  "workflow": {
    "model_verify_max_retries": 3,
    "acceptance_verify_max_retries": 3
  }
}
```

### Skills: judo-model-cli vs judo-model-cli-readonly

**judo-model-cli (full):**
- Topics: querying, mutations, transform, tracing
- Used by: `judo-model-designer`
- Includes: `save`, `discard`, mutation operations, `transform --load`

**judo-model-cli-readonly:**
- Topics: querying, transform, tracing (NO mutations)
- Used by: `judo-verifier`
- Includes: `transform --load`, `discard --derived --force`, `validate`
- Does NOT include: `save`, create/update/delete mutations

**Key finding:** `transform --load` is already in `judo-model-cli-readonly`. The verifier already has this capability. No skill changes needed for the transform --load part.

### Context Injection Hook

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs`

**Behavior:**
- PreToolUse hook on `Task` tool
- Auto-discovers active change from state.md or meta.json scan
- Injects `@path` references for: description.md, research.md, research/model.md, research/backend.md, research/frontend.md, proposal.md, tasks.md, spec.md
- Prevents double-injection via marker check

**Phase 14 relevance:** The decision says "Designer receives error context: error details + verification.md (inject-change-context.py handles injection)". Currently `verification.md` is NOT in the `CONTEXT_FILES` list. This needs to be added so that fix tasks receive verification context.

### Guard Common Utilities

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs`

**Capabilities:**
- `.model` file protection (Read, Grep, Write, Bash)
- Shell metacharacter rejection
- Supervision level enforcement (reads from settings.json)
- `parse_hook_input()` and `validate_required_fields()` for all guards

**Phase 14 relevance:** The new retry-limit hook will need to read settings.json (similar pattern to `_load_supervision_level()`) and read meta.json for retry counts.

### Parse Tasks Script

**File:** `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs`

**Current behavior:**
- Parses YAML from tasks.md markdown code fence
- Detects `has_finalize` flag by checking for task with `id: T-FINALIZE`
- Outputs JSON with tasks array, has_finalize boolean, task_count integer

**Phase 14 changes needed:**
- `has_finalize` flag becomes `has_verify_model` (or similar)
- Detection changes from `T-FINALIZE` to `T-VERIFY-MODEL`
- The apply command uses this flag to know if mid-pipeline verification exists

## Architecture Patterns

### Pattern 1: Serial Dispatch in Wave Loop

**What:** Add agent-type awareness to the wave loop dispatch logic
**Where:** Apply command Step 5, sub-step 6
**Current code (pseudocode in template):**
```
For each unblocked task (up to max_concurrent):
    dispatch(task)
```
**Required change:**
```
model_designer_running = any task in-progress with agent == "judo-model-designer"

For each unblocked task (up to max_concurrent):
    if task.agent == "judo-model-designer" and model_designer_running:
        skip  # silently defer to next wave
    else:
        dispatch(task)
        if task.agent == "judo-model-designer":
            model_designer_running = true
```

**Key nuance:** Only `judo-model-designer` (write access) is serialized. Agents with `judo-model-cli-readonly` (e.g., verifier, researchers) can run in parallel because they only read.

### Pattern 2: Proposal Writer Sequential Chaining

**What:** Proposal writer chains ALL model-designer tasks into T1 -> T2 -> T3
**Where:** `judo-proposal-writer.md.hbs`, T-FINALIZE Sentinel Rule section
**Current rule:** Model tasks can be independent; T-FINALIZE depends on ALL
**Required change:** All model tasks form a linear chain; T-VERIFY-MODEL depends only on the last

**Anti-pattern to avoid:** Do NOT chain model tasks based on entity relationships or logical coupling. Chain ALL model tasks regardless of whether they touch the same entities. This is simpler and eliminates the possibility of parallel model writes.

### Pattern 3: Mid-Pipeline Verification via Wave Loop

**What:** T-VERIFY-MODEL runs inside the wave loop, not as a separate step
**Where:** Apply command -- T-FINALIZE handling (Step 6) is eliminated; wave loop handles T-VERIFY-MODEL naturally
**Current:** Step 6 is a dedicated finalize step with special handling
**Required:** T-VERIFY-MODEL is just another task in the wave loop; the verifier agent does the work

**How this works in practice:**
1. Tasks.md: `T-VERIFY-MODEL` has `agent: judo-verifier` and `blockedBy: [T3]` (last model task)
2. Wave loop naturally picks it up when T3 completes
3. Verifier runs transform --load, verifies model requirements, runs build
4. On success: task completes, code tasks unblock
5. On failure: orchestrator enters fix loop (backpropagator -> fix tasks -> re-verify)

### Pattern 4: Build-Failure Fix Loop

**What:** When T-VERIFY-MODEL fails, orchestrator runs backpropagator to create fix tasks
**Where:** Apply command Step 5 (integrated into wave loop failure handling)

**Flow:**
```
T-VERIFY-MODEL fails ->
  orchestrator dispatches backpropagator ->
  backpropagator creates T-MODEL-FIX-1 (agent: judo-model-designer) ->
  orchestrator re-enters wave loop ->
  T-MODEL-FIX-1 executes ->
  orchestrator re-dispatches T-VERIFY-MODEL ->
  if fails again: T-MODEL-FIX-2, ... up to model_verify_max_retries
```

**Key difference from current backpropagation:** Currently, backpropagation only happens at the END of the pipeline (Step 8). Phase 14 adds mid-pipeline backpropagation for T-VERIFY-MODEL failures. The fix loop mechanism is similar but uses different task naming (T-MODEL-FIX-{cycle} vs T-FIX-*).

### Pattern 5: Retry Limit Hook

**What:** PreToolUse hook on Task(judo-verifier) that checks retry count in meta.json
**Where:** New hook file, wired in apply command frontmatter
**Pattern:**

```python
# Read settings for max retries
settings = load_settings()
max_retries = settings.get("workflow", {}).get("model_verify_max_retries", 3)

# Read meta.json for current retry count
meta = load_meta(change_id)
current_retries = meta.get("model_verify_retries", 0)

if current_retries >= max_retries:
    block_response("Build-fix retry limit reached...")
```

**Key design:** The hook must distinguish between model-verify retries and acceptance-verify retries. It can do this by checking the task prompt content for "T-VERIFY-MODEL" or similar markers.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Settings access | Custom file reading | `guard_common._load_supervision_level()` pattern | Already established, handles errors gracefully |
| Task parsing | New parser | `parse_tasks.py` with updated flag name | Existing, tested, handles edge cases |
| Context injection | Manual @-refs | `inject-change-context.py` with verification.md added | Automatic, prevents double-injection |
| XML validation | New validator | Existing `format-agent-decision.py` | Already validates field presence |

**Key insight:** Most Phase 14 changes are restructuring existing patterns, not creating new infrastructure. The wave loop, agent dispatch, XML schemas, guard hook pattern, and settings.json pattern all exist and just need adaptation.

## Common Pitfalls

### Pitfall 1: T-VERIFY-MODEL Treated as Special Step
**What goes wrong:** Implementing T-VERIFY-MODEL as a special step (like T-FINALIZE Step 6) instead of letting the wave loop handle it naturally.
**Why it happens:** T-FINALIZE had special handling; temptation to replicate the pattern.
**How to avoid:** T-VERIFY-MODEL is a regular task with `agent: judo-verifier`. The wave loop dispatches it when dependencies are met. The only special handling is the fix loop on failure.
**Warning signs:** A separate "Step N: Run model verification" appearing in the orchestrator task list.

### Pitfall 2: Fix Loop Re-entry Without Retry Counter
**What goes wrong:** The fix loop runs indefinitely because nobody increments the retry counter in meta.json.
**Why it happens:** The orchestrator dispatches backpropagator and designer but forgets to update meta.json.
**How to avoid:** The apply command must increment `model_verify_retries` in meta.json each time it dispatches the backpropagator for a T-VERIFY-MODEL failure. The PreToolUse hook checks this counter BEFORE dispatch.
**Warning signs:** No meta.json write between fix cycles.

### Pitfall 3: Verifier Write Guard Blocking Build Log
**What goes wrong:** The verifier guard currently only allows writing to `verification.md`. If the build log needs to be written by the verifier, the guard blocks it.
**Why it happens:** Phase 14 moves build responsibility to verifier, but the guard was designed for end-pipeline verification only.
**How to avoid:** Either (a) route build output to a Bash pipeline that writes the log file (Bash is already allowed), or (b) update verifier guard to also allow writing to paths matching `*/logs/build.log`. Option (a) is simpler since `./judo.sh build > .../logs/build.log 2>&1` runs in Bash.
**Warning signs:** Verifier errors when trying to write build.log.

### Pitfall 4: Serial Enforcement Not Distinguishing Designer from Readonly
**What goes wrong:** The serial dispatch rule accidentally serializes ALL model-related agents, including verifier and researchers that only have `judo-model-cli-readonly`.
**Why it happens:** Checking for "model" in agent name instead of specifically `judo-model-designer`.
**How to avoid:** The serial rule checks for exactly `agent == "judo-model-designer"`. The verifier has `agent: judo-verifier`. Researchers have their own agent names. Only exact match triggers serialization.
**Warning signs:** Verifier or researcher tasks being deferred to next wave when a designer is running.

### Pitfall 5: Proposal Writer Not Chaining All Model Tasks
**What goes wrong:** Proposal writer chains only "related" model tasks, leaving some independent, defeating serial enforcement.
**Why it happens:** Over-optimization -- trying to be smart about which tasks are related.
**How to avoid:** The rule is explicit: chain ALL model-designer tasks. T1 -> T2 -> T3 regardless of entity relationships. The apply command's serial dispatch is the backup enforcement.
**Warning signs:** tasks.md showing model tasks with `blockedBy: []` (except the first one).

### Pitfall 6: Double Build in Pipeline
**What goes wrong:** T-VERIFY-MODEL runs `./judo.sh build`, then end-pipeline verification runs it again for no reason.
**Why it happens:** Not distinguishing between the two verification contexts.
**How to avoid:** End-pipeline verification should only run a full build if backend-developer or frontend-developer tasks ran. If the only changes were model changes, T-VERIFY-MODEL already built. The conditional check already exists in the decisions.
**Warning signs:** Two build.log files or duplicate build runs.

## Code Examples

### Example 1: Serial Dispatch Logic for Apply Command

This is the key change to the wave loop in Step 5:

```
6. For each unblocked task (up to max_concurrent from Step 3):

   SERIAL ENFORCEMENT RULE:
   If the task's agent is "judo-model-designer", check whether any
   currently in-progress task also has agent "judo-model-designer".
   If yes, skip this task silently (defer to next wave iteration).
   Only agents with judo-model-cli (write access) are serialized.
   Agents with judo-model-cli-readonly (verifier, researchers) are NOT
   affected by this rule and dispatch normally.

   a. Call TaskUpdate(taskId: <id>, status: "in_progress")
   ...
```

### Example 2: Proposal Writer T-VERIFY-MODEL Rule

Replace the current T-FINALIZE Sentinel Rule:

```markdown
## Task Chaining Rules

### Model Task Sequential Chain
ALL model-designer tasks MUST form a sequential chain:
- First model task: `blockedBy: []`
- Each subsequent model task: `blockedBy: [previous-model-task-id]`
- Chain ALL model tasks regardless of entity relationships

### T-VERIFY-MODEL Sentinel
- Include ONLY when model tasks exist
- Agent: `judo-verifier` (NOT judo-model-designer)
- `blockedBy: [last-model-task-id]` (only the LAST in the chain)
- ALL code/test tasks `blockedBy: [T-VERIFY-MODEL]`

### Example
tasks:
  - id: T1
    subject: "Add Customer entity"
    agent: judo-model-designer
    blockedBy: []
  - id: T2
    subject: "Add Order entity"
    agent: judo-model-designer
    blockedBy: [T1]
  - id: T3
    subject: "Add relation between Customer and Order"
    agent: judo-model-designer
    blockedBy: [T2]
  - id: T-VERIFY-MODEL
    subject: "Verify model changes and build"
    agent: judo-verifier
    blockedBy: [T3]
  - id: T4
    subject: "Implement order service interceptors"
    agent: judo-backend-developer
    blockedBy: [T-VERIFY-MODEL]
  - id: T5
    subject: "Build order management UI"
    agent: judo-frontend-developer
    blockedBy: [T-VERIFY-MODEL]
```

### Example 3: T-VERIFY-MODEL Dispatch Prompt

When the wave loop dispatches T-VERIFY-MODEL, the orchestrator sends:

```
Verify model changes for change: <change-id>

Agent: judo-verifier
Task ID: T-VERIFY-MODEL

Steps:
1. Run transform --load to refresh derived models
2. Query models to verify ALL items in proposal.md Model Requirements section
3. Run ./judo.sh build > judospec/changes/<change-id>/logs/build.log 2>&1
4. Write results to judospec/changes/<change-id>/verification.md
```

### Example 4: Fix Loop Flow in Apply Command

When T-VERIFY-MODEL fails:

```
1. Parse <agent_result> from verifier: status == "complete", <gaps> present
   (or status == "error" for build failure)

2. Increment model_verify_retries in meta.json:
   python3 -c "
   import json
   from pathlib import Path
   meta = Path('judospec/changes/<change-id>/meta.json')
   data = json.loads(meta.read_text())
   data['model_verify_retries'] = data.get('model_verify_retries', 0) + 1
   meta.write_text(json.dumps(data, indent=2))
   print(f'Model verify retry: {data[\"model_verify_retries\"]}')
   "

3. Display: "Model verify: attempt N/max"

4. Dispatch backpropagator:
   "Fix model verification gaps for change: <change-id>
    Create fix tasks with naming convention: T-MODEL-FIX-<cycle>"

5. Backpropagator creates T-MODEL-FIX-N task(s)

6. Re-enter wave loop: T-MODEL-FIX-N dispatches to designer

7. After T-MODEL-FIX-N completes, T-VERIFY-MODEL needs to re-run
   (this requires resetting T-VERIFY-MODEL status to pending or creating a new verify task)
```

### Example 5: Retry Limit PreToolUse Hook

```python
#!/usr/bin/env python3
"""
Verifier Retry Limit Hook

PreToolUse hook on Task tool. Checks model_verify_retries
and acceptance_verify_retries in meta.json against settings.json limits.
"""

import json, os, sys
from pathlib import Path

def main():
    input_data = json.load(sys.stdin)
    tool_name = input_data.get("tool_name", "")
    tool_input = input_data.get("tool_input", {})

    if tool_name != "Task":
        sys.exit(0)  # Only check Task dispatch

    prompt = tool_input.get("prompt", "")

    # Detect which type of verification
    if "T-VERIFY-MODEL" in prompt or "judo-verifier" in prompt:
        counter_key = "model_verify_retries"
        limit_key = "model_verify_max_retries"
    else:
        sys.exit(0)  # Not a verifier dispatch

    # Load settings
    project_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))
    settings_path = project_dir / ".claude" / "settings.json"
    settings = json.loads(settings_path.read_text()) if settings_path.exists() else {}
    max_retries = settings.get("workflow", {}).get(limit_key, 3)

    # Find active change and load meta.json
    # ... (resolve change_id from state.md)
    # meta = load meta.json for change
    # current = meta.get(counter_key, 0)
    # if current >= max_retries: block

    sys.exit(0)

if __name__ == "__main__":
    main()
```

### Example 6: Model Query Guard Hook

```python
#!/usr/bin/env python3
"""
Model Query Guard Hook

PreToolUse hook on Bash for ALL agents with Bash access.
Enforces allowlist: only model/*.model files are queryable via judo-cli.
"""

import json, os, re, sys

ALLOWED_MODEL_PATTERN = re.compile(r'model/[^/]+\.model')

def main():
    input_data = json.load(sys.stdin)
    tool_name = input_data.get("tool_name", "")
    tool_input = input_data.get("tool_input", {})

    if tool_name != "Bash":
        sys.exit(0)

    command = tool_input.get("command", "")

    # Only check judo-cli commands that specify model paths
    if "judo-cli" not in command and "judo_cli" not in command:
        sys.exit(0)

    # Extract -m / --model-path argument
    # If model path is specified and doesn't match model/*.model -> block
    model_path_match = re.search(r'-m\s+(\S+)', command)
    if model_path_match:
        model_path = model_path_match.group(1)
        if not ALLOWED_MODEL_PATTERN.match(model_path):
            print(f"Model query guard: only model/*.model files are allowed. Got: {model_path}", file=sys.stderr)
            sys.exit(2)

    sys.exit(0)

if __name__ == "__main__":
    main()
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| T-FINALIZE as separate step | T-VERIFY-MODEL in wave loop | Phase 14 | Eliminates dedicated finalize step |
| Model-designer owns build | Verifier owns build | Phase 14 | Separation of concerns |
| Parallel model-designers | Serial model-designers | Phase 14 | Prevents concurrent model writes |
| Hardcoded retry limit | Settings-driven retry limit | Phase 14 | First settings-driven hook |
| No model query guard | Allowlist-based guard | Phase 14 (from Phase 13) | Prevents querying wrong model files |

## Open Questions

1. **T-VERIFY-MODEL Re-Run Mechanics**
   - What we know: After T-MODEL-FIX-1 completes, T-VERIFY-MODEL needs to run again
   - What's unclear: How to re-dispatch a task that already ran. Options: (a) reset T-VERIFY-MODEL status to pending, (b) create a new T-VERIFY-MODEL-2 task, (c) the orchestrator manually re-dispatches without task status change
   - Recommendation: Reset T-VERIFY-MODEL status to pending via TaskUpdate. The wave loop will naturally pick it up again. The apply command should explicitly handle this: "After fix task completes, reset T-VERIFY-MODEL to pending."

2. **Verifier Guard Write Scope**
   - What we know: Verifier currently can only write to `verification.md`
   - What's unclear: Does `./judo.sh build > .../logs/build.log 2>&1` count as a Write or a Bash? Since it's a Bash redirect, the guard's Bash validation handles it, not the Write validation.
   - Recommendation: Bash redirect (`>`) is part of the Bash command, not a Write tool call. The verifier guard already allows `./judo.sh` commands. No guard change needed for build.log output. But the shell metacharacter check in guard_common.py blocks `>` (redirect). This needs investigation -- the current guard_common.py rejects semicolons, &&, ||, $(), backticks, but does NOT explicitly reject `>`. The `SHELL_METACHAR_PATTERN` regex does not include `>`. So redirects should work.

3. **Backpropagator Context for Model vs Acceptance Fixes**
   - What we know: The backpropagator needs to create T-MODEL-FIX-{cycle} for model fixes and T-FIX-* for acceptance fixes
   - What's unclear: How the backpropagator distinguishes which context it's in
   - Recommendation: The orchestrator's dispatch prompt to the backpropagator should explicitly state the fix type. E.g., "Fix MODEL VERIFICATION gaps (cycle 1)" vs "Fix ACCEPTANCE gaps (retry 1)". The backpropagator reads the prompt and uses the appropriate naming convention.

4. **meta.json Retry Counter Initialization**
   - What we know: Retry counters stored per-change in meta.json
   - What's unclear: When are they initialized? Does meta.json already exist at apply time?
   - Recommendation: meta.json already exists (created during research/proposal phases). The apply command should initialize `model_verify_retries: 0` and `acceptance_verify_retries: 0` at the start (Step 2 or Step 4). The retry hook reads this counter.

5. **E2E Auto-Detection After T-VERIFY-MODEL**
   - What we know: Step 5b auto-detects E2E from frontend changes
   - What's unclear: Does E2E auto-detection change with T-VERIFY-MODEL?
   - Recommendation: E2E auto-detection stays the same. It runs AFTER the wave loop completes (after T-VERIFY-MODEL and all code tasks). The only change is removing the T-FINALIZE reference from the pre-flight check (Step 5b currently checks "If T-FINALIZE was present and completed successfully: build already passed, skip build step"). This should change to check T-VERIFY-MODEL instead.

## Affected Templates Inventory

| Template File | Type of Change | Reason |
|---------------|---------------|--------|
| `.claude/commands/judospec/apply.md.hbs` | Major restructure | Wave loop serial enforcement, T-FINALIZE elimination, fix loop, retry counters, orchestrator task renumbering |
| `.claude/agents/judo-proposal-writer.md.hbs` | Rule rewrite | Sequential chaining, T-VERIFY-MODEL sentinel replaces T-FINALIZE |
| `.claude/agents/judo-verifier.md.hbs` | Scope expansion | Mid-pipeline verification instructions, T-VERIFY-MODEL dispatch handling |
| `.claude/agents/judo-model-designer.md.hbs` | Minor | Remove finalize sequence references from instructions (if any remain) |
| `.claude/agents/judo-change-backpropagator.md.hbs` | Convention update | T-MODEL-FIX-{cycle} naming convention for model fix tasks |
| `.claude/settings.json.hbs` | Schema addition | Add `model_verify_max_retries` and `acceptance_verify_max_retries` |
| `.claude/scripts/parse_tasks.py.hbs` | Flag rename | `has_finalize` -> `has_verify_model`, detect `T-VERIFY-MODEL` |
| `.claude/hooks/judospec/context/inject-change-context.py.hbs` | List addition | Add `verification.md` to CONTEXT_FILES |
| NEW: `.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` | New file | PreToolUse hook checking retry limits from settings.json/meta.json |
| NEW: `.claude/hooks/judospec/guards/model-query-guard.py.hbs` | New file | PreToolUse hook on Bash enforcing model/*.model allowlist |
| `.claude/hooks/judospec/guards/guard_common.py.hbs` | Potential addition | Shared utility for settings/meta.json reading if needed |

## Sources

### Primary (HIGH confidence)
- `apply.md.hbs` -- Full apply command template, read line-by-line (855 lines)
- `judo-model-designer.md.hbs` -- Model designer agent template (200 lines)
- `judo-verifier.md.hbs` -- Verifier agent template (230 lines)
- `judo-proposal-writer.md.hbs` -- Proposal writer agent template (248 lines)
- `judo-change-backpropagator.md.hbs` -- Backpropagator agent template (210 lines)
- `settings.json.hbs` -- Settings JSON template (58 lines)
- `parse_tasks.py.hbs` -- Task parser script (289 lines)
- `inject-change-context.py.hbs` -- Context injection hook (163 lines)
- `guard_common.py.hbs` -- Guard common utilities (299 lines)
- `model-designer-guard.py.hbs` -- Model designer guard (82 lines)
- `verifier-guard.py.hbs` -- Verifier guard (127 lines)
- `backpropagator-guard.py.hbs` -- Backpropagator guard (71 lines)
- `judo-model-cli/SKILL.md.hbs` -- Full CLI skill (102 lines)
- `judo-model-cli-readonly/SKILL.md.hbs` -- Readonly CLI skill (91 lines)
- `judo-model-cli/transform.md.hbs` -- Transform guide (492 lines)
- `judo-model-cli-readonly/transform.md.hbs` -- Readonly transform guide (165 lines)
- `judo-model-cli/mutations.md.hbs` -- Mutations guide (714 lines)
- `format-agent-decision.py.hbs` -- Agent XML validator (171 lines)
- `update_settings.py.hbs` -- Settings manager script (185 lines)
- `.planning/STATE.md` -- Project state with all accumulated decisions

### Secondary (MEDIUM confidence)
- CONTEXT.md (Phase 14 decisions) -- User-provided decisions, not codebase but authoritative

## Metadata

**Confidence breakdown:**
- Current state analysis: HIGH -- all source templates read directly
- Architecture patterns: HIGH -- patterns derived from existing code
- Pitfalls: HIGH -- identified from specific code structures
- Fix loop mechanics: MEDIUM -- some open questions about re-run mechanics

**Research date:** 2026-02-17
**Valid until:** 2026-03-17 (stable -- this is internal template architecture, not external dependencies)
