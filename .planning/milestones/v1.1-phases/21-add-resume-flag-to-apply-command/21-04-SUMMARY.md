---
phase: 21-add-resume-flag-to-apply-command
plan: 04
subsystem: judospec
tags: [cleanup, dead-code, template-registry]

# Dependency graph
requires:
  - phase: 21-02
    provides: "parse_tasks.py --pending-only replaces get_tasks.py callers in apply.md.hbs"
  - phase: 21-03
    provides: "resume.md.hbs rewritten without get_tasks.py dependency"
provides:
  - "get_tasks.py.hbs template deleted (zero callers)"
  - "fullstack-project.yaml registry entry removed"
affects: [21-05]

# Tech tracking
tech-stack:
  added: []
  patterns: []

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"

key-decisions:
  - "Deleted get_tasks.py entirely per CONTEXT.md decision (no deprecation notice)"

patterns-established: []

requirements-completed: [CR-4]

# Metrics
duration: 1min
completed: 2026-02-24
---

# Phase 21 Plan 04: Delete get_tasks.py Summary

**Deleted get_tasks.py.hbs template and YAML registration -- zero callers remain after resume migration to parse_tasks.py --pending-only**

## Performance

- **Duration:** 1 min
- **Started:** 2026-02-24T09:39:54Z
- **Completed:** 2026-02-24T09:41:12Z
- **Tasks:** 1
- **Files modified:** 2

## Accomplishments
- Deleted get_tasks.py.hbs template file (296 lines of dead code removed)
- Removed YAML registry entry from fullstack-project.yaml (6 lines)
- Verified only remaining reference is judospec_registry.py dashboard import which gracefully handles ImportError via try/except
- Build passes cleanly after deletion

## Task Commits

Each task was committed atomically:

1. **Task 1: Delete get_tasks.py.hbs and remove YAML registration** - `65a12d8` (chore)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/get_tasks.py.hbs` - Deleted (task fetcher script with zero callers)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Removed get_tasks.py registration entry

## Decisions Made
- Deleted get_tasks.py entirely per CONTEXT.md locked decision (no deprecation notice, no stub replacement)
- Left judospec_registry.py dashboard try/except import as-is (Plan 05 scope)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- get_tasks.py fully removed; Plan 05 can now clean up the residual try/except import in judospec_registry.py dashboard
- All prior callers already migrated to parse_tasks.py --pending-only (Plans 02 and 03)

## Self-Check: PASSED

- FOUND: 21-04-SUMMARY.md
- CONFIRMED DELETED: get_tasks.py.hbs
- FOUND: commit 65a12d8

---
*Phase: 21-add-resume-flag-to-apply-command*
*Completed: 2026-02-24*
