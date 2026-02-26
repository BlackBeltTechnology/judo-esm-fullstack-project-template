---
phase: 14-serial-designer-verifier-validation
plan: 04
subsystem: orchestrator
tags: [apply-command, serial-enforcement, wave-loop, T-VERIFY-MODEL, fix-loop, retry-limits]

# Dependency graph
requires:
  - phase: 14-01
    provides: "Retry limit settings, T-VERIFY-MODEL sentinel in parse_tasks.py, verification.md context injection, verify-retry-limit.py hook"
  - phase: 14-03
    provides: "Proposal writer sequential chaining, verifier mid-pipeline mode, model designer editing-only scope, backpropagator T-MODEL-FIX naming"
provides:
  - "Fully restructured apply command with serial model-designer enforcement, T-VERIFY-MODEL wave-loop integration, and mid-pipeline fix loop"
  - "9-step orchestrator (finalize step eliminated)"
  - "Conditional end-pipeline build (skips if only model changes)"
affects: [apply-command, wave-loop, orchestrator-workflow]

# Tech tracking
tech-stack:
  added: []
  patterns: [serial-agent-dispatch, mid-pipeline-fix-loop, conditional-build-skip, retry-counter-wave-display]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs

key-decisions:
  - "Serial enforcement is a template-embedded rule (not settings-driven): check for in-progress judo-model-designer before dispatch"
  - "T-VERIFY-MODEL failure triggers mid-pipeline fix loop within wave loop (not a separate step)"
  - "End-pipeline build conditional on backend/frontend tasks running (T-VERIFY-MODEL already built for model-only changes)"

patterns-established:
  - "Serial agent dispatch: wave loop checks agent type before dispatch, silently deferring serialized agents"
  - "Mid-pipeline fix loop: backpropagator creates T-MODEL-FIX tasks, T-VERIFY-MODEL status reset to pending for re-dispatch"
  - "Conditional build skip: end-pipeline verification skips build when T-VERIFY-MODEL already built successfully"

requirements-completed: []

# Metrics
duration: 5.4min
completed: 2026-02-18
---

# Phase 14 Plan 04: Apply Command Restructure Summary

**Serial model-designer enforcement in wave loop, T-FINALIZE elimination, T-VERIFY-MODEL integration with mid-pipeline fix loop, and 9-step orchestrator with conditional build**

## Performance

- **Duration:** 5.4 min
- **Started:** 2026-02-18T08:18:44Z
- **Completed:** 2026-02-18T08:24:08Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Restructured apply command from 10 steps to 9 steps by eliminating the dedicated model finalize step (Step 6)
- Added serial enforcement rule to wave loop: at most 1 judo-model-designer dispatched per wave (readonly agents unaffected)
- Integrated T-VERIFY-MODEL into wave loop with full mid-pipeline fix loop (backpropagator dispatch, T-MODEL-FIX task creation, T-VERIFY-MODEL status reset)
- Wired verify-retry-limit.py as PreToolUse hook on Task in apply command frontmatter
- Made end-pipeline build conditional on backend/frontend tasks (avoids double-build when only model changes ran)
- Added retry counter initialization in Step 2 and wave progress display showing "Model verify: attempt N/max"

## Task Commits

Each task was committed atomically:

1. **Task 1: Add serial enforcement and integrate T-VERIFY-MODEL into wave loop** - `f4d9b15` (feat)

## Files Created/Modified
- `.claude/commands/judospec/apply.md.hbs` - Frontmatter hook wiring, serial enforcement in wave loop, T-VERIFY-MODEL fix loop, T-FINALIZE elimination, step renumbering (10->9), conditional end-pipeline build, retry counter init and wave progress display

## Decisions Made
- Serial enforcement is a template-embedded rule (not settings-driven) -- the wave loop checks for in-progress judo-model-designer tasks before dispatching another model-designer
- T-VERIFY-MODEL failure handling integrated directly into wave loop step 5g (not a separate orchestrator step)
- End-pipeline build skipped when has_verify_model is true and no backend/frontend tasks ran, preventing double-build

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 14 is now complete: all 4 plans executed
- Apply command orchestrates the full serial-designer, verifier-owned-build workflow end-to-end
- Model designers cannot run in parallel (enforced by both proposal writer chaining and wave loop dispatch rule)
- T-VERIFY-MODEL integrates naturally into the wave loop as a regular task with special failure handling
- Build failures route through backpropagator with T-MODEL-FIX naming and retry counting
- Settings-driven retry limits enforced via PreToolUse hook (verify-retry-limit.py)
- No double-build: T-VERIFY-MODEL build covers model-only changes, end-pipeline build only for code changes

## Self-Check: PASSED

- FOUND: apply.md.hbs
- FOUND: 14-04-SUMMARY.md
- FOUND: f4d9b15 (Task 1 commit)

---
*Phase: 14-serial-designer-verifier-validation*
*Completed: 2026-02-18*
