# Phase 14: Serial model-designer enforcement with verifier-owned build and validation workflow - Context

**Gathered:** 2026-02-17
**Status:** Ready for planning

<domain>
## Phase Boundary

Restructure the apply pipeline's model editing workflow: (1) model-designer runs serially, never in parallel, (2) designer only edits the model -- no build, no validation, (3) verifier owns the full validation cycle (transform --load, verify Model Requirements, build), (4) on build failure, backpropagator creates fix tasks routed through the orchestrator, (5) readonly model agents run in parallel, only writers are serialized. Also: pull model query guard from Phase 13 into this phase.

</domain>

<decisions>
## Implementation Decisions

### Serial enforcement (dual enforcement)
- **Both** proposal writer AND apply command enforce serial model-designer execution
- Proposal writer chains ALL model-designer tasks into a single sequential chain: T1 -> T2 -> T3 (regardless of whether they touch related entities)
- Apply command rule: "Dispatch at most 1 model-designer task per wave. Other agent types respect max_concurrent."
- When a second model-designer is unblocked but one is already running, silently defer to next wave (no log message)
- Only model-designer (write) is serialized -- agents with judo-model-cli-readonly can run in parallel with everything, including a running designer

### T-FINALIZE elimination and T-VERIFY-MODEL sentinel
- T-FINALIZE sentinel is **eliminated entirely** -- no longer exists
- New sentinel: **T-VERIFY-MODEL** with `agent: judo-verifier` replaces it
- T-VERIFY-MODEL is an explicit task in tasks.md (proposal writer creates it, not auto-injected)
- T-VERIFY-MODEL `blockedBy` only the **last** model task in the chain (since tasks are already chained, no need to list all)
- All code/test tasks `blockedBy: [T-VERIFY-MODEL]` -- code tasks only unblock after model verification passes
- Proposal writer example updated to show: T1 -> T2 -> T3 -> T-VERIFY-MODEL -> T4 (backend), T5 (frontend)
- Proposal writer knows both rules: sequential chaining AND T-VERIFY-MODEL sentinel

### Pipeline flow (complete sequence)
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

### Build-failure fix loop
- Subagents cannot spawn subagents -- fix loop goes through the orchestrator
- When T-VERIFY-MODEL fails: apply command dispatches **backpropagator** (not designer directly)
- Backpropagator creates fix tasks with convention: **T-MODEL-FIX-{cycle}** (e.g., T-MODEL-FIX-1, T-MODEL-FIX-2)
- Fix task naming tracks cycle count so loop progress is visible
- Code tasks remain blocked until T-VERIFY-MODEL eventually succeeds
- Designer receives error context: error details + verification.md (inject-change-context.py handles injection)

### Retry limits (settings-driven with hook enforcement)
- **Separate counters** for model verification and acceptance verification
- Settings: `workflow.model_verify_max_retries` (default: 3) and `workflow.acceptance_verify_max_retries` (default: 3)
- Retry counter stored **per-change in meta.json** (not /tmp/)
- **PreToolUse hook on Task(judo-verifier)** checks retry count before allowing dispatch
- When limit exceeded, hook blocks with actionable message:
  "Build-fix retry limit (N) reached for <change-id>. Review errors manually, check model research, then reset counter with /judospec:apply --reset-retries"
- This is the **first settings.json-driven hook validation** in the pipeline

### Verifier scope and skills
- Verifier gets **judo-model-cli-readonly** skill added (for model queries and transform --load)
- transform --load is part of judo-model-cli-readonly (considered readonly -- refreshes derived models in memory, doesn't edit source)
- `save` stays write-only -- NOT in readonly skill
- Verifier uses Bash for `./judo.sh build` (already has Bash access)
- No Task tool for verifier -- it reports back to orchestrator only
- Same `<agent_result>` XML schema for both mid-pipeline and end-pipeline verification
- Orchestrator crafts different prompts based on context; verifier acts based on what the prompt asks

### Model query guard (pulled from Phase 13)
- PreToolUse hook on Bash, applies to **ALL agents with Bash** (not just readonly agents)
- **Allowlist pattern**: only `model/*.model` files are queryable
- NOT a blocklist of suffixes -- allowlist is simpler and catches future suffixes automatically
- Blocks any judo-cli query targeting model files outside the allowed pattern

### Designer scope
- judo-model-cli already does NOT include build commands -- no changes needed to designer's tool access
- Designer's Output Schema unchanged: still reports task_id, files_modified, affected_models
- Scope reduction is about removing build/validate **responsibility from instructions**, not tool access

### Fix task naming conventions
- Model fixes (from T-VERIFY-MODEL failure): **T-MODEL-FIX-{cycle}** (one per retry cycle)
- Acceptance fixes (from end-pipeline verification failure): **T-FIX-*** (existing backpropagation convention)
- Different prefix distinguishes model fix cycles from acceptance fix cycles

### Orchestrator updates
- T-VERIFY-MODEL handled within the wave loop (no distinct step -- merged)
- Apply command's orchestrator task list renumbered sequentially (finalize step removed)
- Wave progress display shows fix cycle count: "Model verify: attempt 2/3"
- Template rule for serial enforcement (not settings-driven): "Dispatch at most 1 model-designer per wave"

</decisions>

<specifics>
## Specific Ideas

- "The most important thing: we should not continue until everything verifies against the proposal's model requirements" -- model verification is the hard gate
- Fix task naming (T-MODEL-FIX-{cycle}) specifically designed to track "how many loops are we in" at a glance
- PreToolUse retry limit hook is the first settings.json-driven hook validation -- establishes a pattern for future hook-settings integration
- transform --load belongs in readonly skill because it refreshes derived models in memory without editing the source model
- Model query guard uses allowlist (model/*.model only) rather than blocklist of suffixes -- more robust, zero maintenance

</specifics>

<deferred>
## Deferred Ideas

- Phase 13 model query guard is pulled INTO Phase 14 -- but remaining Phase 13 items (inline script extraction, visual changelog, context injection) stay in Phase 13
- Phase 13 depends on Phase 12; Phase 14's dependency on Phase 13 should be updated since the guard is now in Phase 14

</deferred>

---

*Phase: 14-serial-model-designer-enforcement-with-verifier-owned-build-and-validation-workflow*
*Context gathered: 2026-02-17*
