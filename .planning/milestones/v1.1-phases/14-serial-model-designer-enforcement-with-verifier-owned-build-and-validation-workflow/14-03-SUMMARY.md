---
phase: 14-serial-designer-verifier-validation
plan: 03
subsystem: agents
tags: [proposal-writer, verifier, model-designer, backpropagator, T-VERIFY-MODEL, sequential-chaining]

# Dependency graph
requires:
  - phase: 14-01
    provides: "Retry limit settings, T-VERIFY-MODEL sentinel in parse_tasks.py, verification.md context injection"
  - phase: 14-02
    provides: "guard_model_query.py wired into 8 model-cli agents"
provides:
  - "Proposal writer with sequential model task chaining (T1->T2->T3) and T-VERIFY-MODEL sentinel"
  - "Verifier with mid-pipeline model verification instructions (transform --load, model requirements, build)"
  - "Model designer scoped to editing-only (no finalize, no build, no validation)"
  - "Backpropagator with T-MODEL-FIX-{cycle} naming convention for model verification failures"
affects: [14-04, apply-command, orchestrator-wave-loop]

# Tech tracking
tech-stack:
  added: []
  patterns: [dual-verification-modes, sequential-model-chaining, fix-task-naming-convention]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs

key-decisions:
  - "Proposal writer chains ALL model tasks sequentially regardless of entity relationships -- simplicity over optimization"
  - "Verifier uses same agent_result XML schema for both mid-pipeline and end-pipeline verification"
  - "Model designer error example updated from build-failure-during-finalize to CLI-mutation-failure"
  - "Backpropagator distinguishes fix types via orchestrator dispatch prompt context (not self-detection)"

patterns-established:
  - "Dual verification modes: mid-pipeline (T-VERIFY-MODEL) and end-pipeline (acceptance) with shared XML schema"
  - "Fix task naming convention: T-MODEL-FIX-{cycle} for model fixes, T-FIX-* for acceptance fixes"

requirements-completed: []

# Metrics
duration: 3.1min
completed: 2026-02-18
---

# Phase 14 Plan 03: Agent Template Updates Summary

**Sequential model task chaining in proposal writer, dual-mode verification in verifier, editing-only scope for designer, T-MODEL-FIX naming in backpropagator**

## Performance

- **Duration:** 3.1 min
- **Started:** 2026-02-18T08:13:00Z
- **Completed:** 2026-02-18T08:16:07Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments
- Replaced T-FINALIZE with T-VERIFY-MODEL sentinel across all 4 agent templates (zero T-FINALIZE references remain)
- Proposal writer now chains ALL model-designer tasks sequentially (T1->T2->T3) with T-VERIFY-MODEL (agent: judo-verifier) as boundary
- Verifier handles both mid-pipeline model verification (transform --load, model requirements check, build) and end-pipeline acceptance verification
- Model designer scoped to editing and saving only -- no build, no validation, no finalize references
- Backpropagator creates T-MODEL-FIX-{cycle} tasks for model verification failures and T-FIX-* for acceptance failures

## Task Commits

Each task was committed atomically:

1. **Task 1: Rewrite proposal-writer task chaining rules and verifier mid-pipeline instructions** - `a90e957` (feat)
2. **Task 2: Update model-designer scope and backpropagator fix task naming** - `2ae2e47` (feat)

## Files Created/Modified
- `.claude/agents/judo-proposal-writer.md.hbs` - Sequential chaining rules, T-VERIFY-MODEL sentinel, updated examples
- `.claude/agents/judo-verifier.md.hbs` - Mid-pipeline model verification instructions, dual verification modes
- `.claude/agents/judo-model-designer.md.hbs` - Removed finalize references, updated error example and task_id field
- `.claude/agents/judo-change-backpropagator.md.hbs` - T-MODEL-FIX-{cycle} naming convention, model vs acceptance fix task sections

## Decisions Made
- Proposal writer chains ALL model tasks sequentially regardless of entity relationships -- simplicity over optimization prevents parallel model writes
- Verifier uses same agent_result XML schema for both mid-pipeline and end-pipeline verification -- gaps presence/absence determines pass/fail
- Model designer error example updated from "build failure during finalize" to "CLI mutation failure" since designer no longer builds
- Backpropagator distinguishes fix types via orchestrator dispatch prompt context ("Fix MODEL VERIFICATION gaps" vs "Fix ACCEPTANCE gaps")

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 4 agent templates reflect the Phase 14 workflow restructuring
- Ready for 14-04 (apply command orchestration updates) which will wire the serial dispatch rule and fix loop
- Agents have clear, non-overlapping responsibilities: designer edits, verifier validates, backpropagator creates fixes
- Proposal writer produces correct dependency graphs for the new workflow

## Self-Check: PASSED

- FOUND: judo-proposal-writer.md.hbs
- FOUND: judo-verifier.md.hbs
- FOUND: judo-model-designer.md.hbs
- FOUND: judo-change-backpropagator.md.hbs
- FOUND: 14-03-SUMMARY.md
- FOUND: a90e957 (Task 1 commit)
- FOUND: 2ae2e47 (Task 2 commit)

---
*Phase: 14-serial-designer-verifier-validation*
*Completed: 2026-02-18*
