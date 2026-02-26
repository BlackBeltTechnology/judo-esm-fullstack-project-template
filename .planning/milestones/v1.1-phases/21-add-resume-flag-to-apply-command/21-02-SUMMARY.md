---
phase: 21-add-resume-flag-to-apply-command
plan: 02
subsystem: commands
tags: [handlebars, apply-command, resume-mode, flag-detection, task-filtering]

# Dependency graph
requires:
  - phase: 21-add-resume-flag-to-apply-command
    provides: parse_tasks.py --pending-only flag for resume-mode task filtering
provides:
  - "--resume flag in apply.md.hbs for resuming interrupted apply sessions"
  - "Resume-mode branch in Step 4 with pending-only task parsing"
  - "Resume-mode discovery in Step 2 for --resume without change-id"
affects: [21-03-PLAN (resume simplification), 21-05-PLAN (integration testing)]

# Tech tracking
tech-stack:
  added: []
  patterns: [resume-mode branching in orchestrator command, flag-based mode detection, filtered TaskCreate for pending tasks]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs

key-decisions:
  - "Step 4 branches into Normal mode and Resume mode subsections (heading level change from ### to ####)"
  - "Resume mode uses parse_tasks.py --pending-only for durable task state (not session storage)"
  - "All-complete edge case routes to Step 10 commit/summary for finalization"
  - "Failed tasks and their dependents skipped in resume mode with user notification"
  - "Steps 5-11 remain completely unchanged -- wave loop operates on TaskList contents regardless of mode"

patterns-established:
  - "Flag-based mode branching within orchestrator steps preserves backward compatibility"
  - "Resume discovery from registry (list-active filtered to apply phase) eliminates separate resume command dependency"

requirements-completed: [CR-2]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 21 Plan 02: Add --resume Flag to apply.md.hbs Summary

**apply.md.hbs extended with --resume flag for resuming interrupted sessions: branched Step 4 with pending-only task parsing and resume-mode discovery in Step 2**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T09:34:52Z
- **Completed:** 2026-02-24T09:37:06Z
- **Tasks:** 2
- **Files modified:** 1

## Accomplishments
- Added --resume flag to frontmatter argument-hint, usage syntax, flags table, and examples
- Step 1 detects --resume flag alongside existing --skip-verify
- Step 2 adds resume-mode discovery: queries registry for apply-phase changes when --resume used without change-id
- TaskCreate initialization list items 4 and 5 updated with resume-mode awareness
- Step 4 branched into Normal mode (original content preserved exactly) and Resume mode (--pending-only, edge cases, filtered TaskCreate)
- Steps 5-11 remain byte-for-byte identical to pre-change state

## Task Commits

Each task was committed atomically:

1. **Task 1: Add --resume flag to apply.md.hbs frontmatter, usage, and Step 1** - `3965750` (feat)
2. **Task 2: Add resume-mode branch to apply.md.hbs Step 4** - `e2d8fa9` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Extended with --resume flag detection, resume-mode discovery, branched Step 4 with Normal/Resume modes

## Decisions Made
- Step 4 heading remains ### but subsections use #### for Normal mode and Resume mode
- Resume-mode discovery placed in Step 2 after existing registry phase update (AFTER arg-resolution, not replacing it)
- Normal mode subsection preserves original Step 4 content verbatim (no formatting changes)
- Edge case handling follows Change Request specification exactly: all-complete, failed tasks, blocked-by-failure

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs --resume flag ready for integration testing (Plan 21-05)
- resume.md.hbs simplification (Plan 21-03) can now reference apply --resume as the execution path
- Normal apply mode completely unaffected; zero regression risk

## Self-Check: PASSED

- FOUND: apply.md.hbs
- FOUND: 21-02-SUMMARY.md
- FOUND: commit 3965750
- FOUND: commit e2d8fa9

---
*Phase: 21-add-resume-flag-to-apply-command*
*Completed: 2026-02-24*
