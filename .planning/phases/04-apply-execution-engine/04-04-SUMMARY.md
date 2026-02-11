---
phase: 04-apply-execution-engine
plan: 04
subsystem: orchestration
tags: [backpropagation, retry-loop, judo-change-backpropagator, supervision-levels, MAX_RETRIES, gap-fixes]

# Dependency graph
requires:
  - phase: 04-apply-execution-engine
    plan: 03
    provides: "Step 7 verification delegation with pass/fail routing -- fail routes to Step 8"
provides:
  - "Step 8: Backpropagation retry loop with supervision-level-gated entry"
  - "MAX_RETRIES=3 cap with user escalation and options"
  - "Backpropagator spawn via Task with gap context and fix task creation"
  - "Wave loop re-entry for fix tasks with re-verification"
affects: [04-05-git-delegation]

# Tech tracking
tech-stack:
  added: []
  patterns: [retry-loop-with-cap, supervision-gated-conditional-step, backpropagation-fix-cycle]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Supervision level gating: level 3 skips backpropagation entirely, level 2 asks per-retry, level 0-1 runs automatically"
  - "MAX_RETRIES=3 hard cap prevents infinite backpropagation loops"
  - "Fix tasks re-enter the existing wave loop (Step 5) rather than a separate execution path"
  - "Four exit conditions: verification passed, backpropagator failed, MAX_RETRIES exceeded, user declined"

patterns-established:
  - "Retry loop with cap: counter-based loop with MAX_RETRIES constant and multiple break conditions"
  - "Supervision-gated entry: level 3 skips, level 2 asks, level 0-1 auto-proceeds"
  - "Escalation message with user options: fix manually, accept current, review gaps"

# Metrics
duration: 1min
completed: 2026-02-10
---

# Phase 4 Plan 4: Backpropagation Retry Loop Summary

**Self-healing retry loop spawning judo-change-backpropagator for gap fixes with 3-retry cap, supervision-level gating, and user escalation**

## Performance

- **Duration:** 1 min
- **Started:** 2026-02-10T18:17:51Z
- **Completed:** 2026-02-10T18:19:06Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Added Step 8 to apply.md.hbs: complete backpropagation retry loop (~120 lines)
- Supervision-level-gated entry: level 3 skips entirely, level 2 asks user per-retry, level 0-1 proceeds automatically
- Retry loop capped at MAX_RETRIES=3 with judo-change-backpropagator spawn per iteration
- Backpropagator receives gap context (criterion, reason, severity) and creates fix tasks
- Fix tasks created via TaskCreate with ID mapping updates and blockedBy dependency wiring
- Wave loop re-entry (Step 5 logic) for executing fix tasks with dual-write and cascade-fail
- Re-verification (Step 7 logic) after each retry cycle to check if gaps resolved
- Four distinct exit conditions: success, agent failure, MAX_RETRIES exceeded, user declined
- Escalation message on MAX_RETRIES with three user options: fix manually, accept current, review gaps

## Task Commits

Each task was committed atomically:

1. **Task 1: Add Step 8 - Backpropagation retry loop with escalation** - `fe3c2bd` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Added Step 8 backpropagation section replacing Steps 8-10 placeholder with Step 8 content + Steps 9-10 placeholder

## Decisions Made
- Supervision level gating at entry: level 3 skips backpropagation (consistent with Step 7 skip pattern), level 2 prompts user before each retry, level 0-1 auto-proceeds
- MAX_RETRIES=3 hard cap to prevent infinite loops (from plan spec, consistent with research Pattern 6)
- Fix tasks re-enter existing wave loop rather than a separate execution path -- reuses Step 5 dispatch, dual-write, and cascade-fail logic
- Four distinct exit conditions ensure every loop termination path has appropriate user messaging and proceeds to Step 9

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs has placeholder comment `<!-- Steps 9-10 are defined in subsequent sections below -->` ready for plan 04-05
- Plan 04-05 (git delegation + completion summary) can append Steps 9-10 directly after the placeholder
- Step 8 exit conditions all proceed to Step 9 -- clean handoff point for git delegation

---
*Phase: 04-apply-execution-engine*
*Completed: 2026-02-10*
