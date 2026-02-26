---
phase: 21-add-resume-flag-to-apply-command
plan: 03
subsystem: judospec
tags: [resume, status-viewer, parse-tasks, template]

# Dependency graph
requires:
  - phase: 21-add-resume-flag-to-apply-command
    provides: "parse_tasks.py --pending-only flag (Plan 01)"
provides:
  - "Simplified resume.md.hbs as lightweight status viewer"
  - "Status dashboard with task completion breakdown from tasks.md"
  - "Prints /judospec:apply --resume command for execution"
affects: [apply-command, archive-command]

# Tech tracking
tech-stack:
  added: []
  patterns: ["Status viewer pattern: read-only command that displays state and suggests next action"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs"

key-decisions:
  - "Reduced orchestrator tasks from 7 to 4 (dashboard, select, fetch state, display instructions)"
  - "Kept TaskCreate/TaskUpdate/TaskList in allowed-tools for orchestrator's own 4-step tracking, not for task hydration"

patterns-established:
  - "Status viewer pattern: commands that display state without side effects, then suggest the action command"

requirements-completed: [CR-3]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 21 Plan 03: Resume Command Simplification Summary

**Rewrote resume.md.hbs from 478-line Clone & Hydrate command to 227-line lightweight status viewer using parse_tasks.py --pending-only**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T09:34:54Z
- **Completed:** 2026-02-24T09:36:28Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Completely rewrote resume.md.hbs, removing all Clone & Hydrate logic
- Eliminated all dependencies on get_tasks.py and ~/.claude/tasks/ session storage
- Simplified from 7 orchestrator tasks to 4 focused steps
- Added parse_tasks.py --pending-only integration for durable task state reading
- Resume now prints `/judospec:apply --resume` command for actual execution
- Suggests `/judospec:archive` when all tasks are already complete

## Task Commits

Each task was committed atomically:

1. **Task 1: Rewrite resume.md.hbs as status viewer** - `a8e55a6` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` - Lightweight status viewer with 4-step orchestration (dashboard, select change, fetch task state, display resume instructions)

## Decisions Made
- Reduced orchestrator tasks from 7 to 4: removed fetch-from-session, hydrate, inject-context, and completion-summary steps
- Kept TaskCreate/TaskUpdate/TaskList in allowed-tools for the orchestrator's own task tracking (the 4 steps), not for task hydration
- Maintained the dashboard-first AskUserQuestion pattern from the original command for consistency
- Updated Related Commands section to mention the --resume flag on /judospec:apply

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- resume.md.hbs is now a read-only status viewer
- Ready for Plan 04 (get_tasks.py deprecation) and Plan 05 (fullstack-project.yaml cleanup)
- The /judospec:apply --resume flow (Plan 02) can be tested end-to-end with this status viewer

## Self-Check: PASSED

- FOUND: resume.md.hbs
- FOUND: 21-03-SUMMARY.md
- FOUND: a8e55a6 (Task 1 commit)

---
*Phase: 21-add-resume-flag-to-apply-command*
*Completed: 2026-02-24*
