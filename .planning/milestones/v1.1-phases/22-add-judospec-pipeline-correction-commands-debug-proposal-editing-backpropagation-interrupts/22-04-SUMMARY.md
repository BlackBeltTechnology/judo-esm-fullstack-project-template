---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
plan: 04
subsystem: judospec
tags: [apply-command, backpropagation, issue-correction, auto-detection, resume]

# Dependency graph
requires:
  - phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
    plan: 02
    provides: "Backpropagator with Mode 2 (issue correction) operating mode"
provides:
  - "Apply command with backpropagation-on-resume via Describe an issue option"
  - "Step 4e issue correction flow: gather issue -> dispatch backpropagator -> parse result -> fresh apply"
affects: [22-05]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Three-option auto-detection: Continue / Start fresh / Describe an issue"
    - "Mode 2 dispatch with completed task preservation and pending task rewrite"
    - "Post-backpropagation routes to fresh apply for clean task re-parse"

key-files:
  created: []
  modified:
    - ".claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "After backpropagation, route to fresh apply (4c) rather than continue (4d) because backpropagator may rewrite pending tasks"

patterns-established:
  - "Issue correction flow: user describes issue -> backpropagator inserts fix tasks + rewrites pending -> fresh execution"

requirements-completed: [CORR-04]

# Metrics
duration: 1min
completed: 2026-02-24
---

# Phase 22 Plan 04: Apply Backpropagation-on-Resume Summary

**Third "Describe an issue" option in apply auto-detection dispatching backpropagator Mode 2 for mid-execution issue correction without starting over**

## Performance

- **Duration:** 1 min
- **Started:** 2026-02-24T13:32:24Z
- **Completed:** 2026-02-24T13:34:08Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Added "Describe an issue" as third option in Step 4b auto-detection prompt alongside Continue and Start fresh
- Added Step 4e with three substeps: issue gathering via AskUserQuestion, backpropagator Mode 2 dispatch with full task state context, and result parsing with routing
- Updated TaskCreate item 4 and Usage section descriptions to reflect the new option
- Backpropagator dispatch includes completed/failed/pending task state for informed issue correction

## Task Commits

Each task was committed atomically:

1. **Task 1: Add "Describe an issue" option to apply Step 4b auto-detection** - `076958e` (feat)

## Files Created/Modified
- `.claude/commands/judospec/apply.md.hbs` - Added third option to Step 4b AskUserQuestion, added Step 4e (Issue correction / backpropagation-on-resume), updated TaskCreate item 4 description and Usage section

## Decisions Made
- After backpropagation completes, route to fresh apply (4c) rather than continue (4d) because the backpropagator may have rewritten pending tasks, changing their subjects, agents, or dependencies -- a fresh parse ensures consistency

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Apply command now supports all three resume modes: continue, fresh, and issue correction
- Ready for Plan 05 (final plan in phase 22)

## Self-Check: PASSED

All 1 modified file verified present. Task commit (076958e) verified in git log.

---
*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Completed: 2026-02-24*
