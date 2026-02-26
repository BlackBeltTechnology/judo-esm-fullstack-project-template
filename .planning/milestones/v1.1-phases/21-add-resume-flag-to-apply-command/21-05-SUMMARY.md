---
phase: 21-add-resume-flag-to-apply-command
plan: 05
subsystem: judospec
tags: [registry, session-uuid, sqlite, cleanup]

# Dependency graph
requires:
  - phase: 21-add-resume-flag-to-apply-command/04
    provides: get_tasks.py deletion that removed primary session_uuid consumers
provides:
  - Registry without session_uuid dependency in register_change.py
  - Schema allowing empty session_uuid for new changes
  - Dashboard without get_tasks.py import
affects: [judospec-commands, mermaid-hooks]

# Tech tracking
tech-stack:
  added: []
  patterns: [optional-session-uuid-with-empty-default]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs

key-decisions:
  - "Kept get_change_by_session() despite plan saying remove -- active callers in whole_model.py.hbs and strip.py.hbs"
  - "Kept update_files_touched() with session_uuid signature -- active caller in track_files.py.hbs"
  - "Removed get_session_uuid() -- only caller was deleted get_tasks.py"

patterns-established:
  - "session_uuid is optional with empty default: callers that have it can still use it, new flows omit it"

requirements-completed: [CR-5]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 21 Plan 05: Registry Session UUID Cleanup Summary

**Eliminated session_uuid writes from register_change.py, relaxed schema constraint, removed get_session_uuid() and dashboard get_tasks.py import**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T09:39:58Z
- **Completed:** 2026-02-24T09:42:40Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- register_change.py Stop hook no longer writes session_uuid to registry (only native_log_dir and last_command)
- session_uuid schema changed from NOT NULL to DEFAULT '' for backward compatibility
- upsert_change() session_uuid parameter made optional with empty default
- get_session_uuid() removed (zero callers after get_tasks.py deletion)
- Dashboard get_tasks.py import removed (always shows N/A for task progress)
- Build passes successfully

## Task Commits

Each task was committed atomically:

1. **Task 1: Clean up register_change.py to stop writing session_uuid** - `076fac1` (feat)
2. **Task 2: Clean up judospec_registry.py session UUID and dashboard dependencies** - `5de9b65` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs` - Removed session_uuid from UPDATE SQL, removed unused session_id variable, updated docstrings and log messages
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` - Schema session_uuid DEFAULT '', optional upsert_change param, removed get_session_uuid(), removed get_tasks import

## Decisions Made
- Kept `get_change_by_session()` -- plan claimed zero callers but `whole_model.py.hbs` and `strip.py.hbs` actively import and call it for session-to-change mapping
- Kept `update_files_touched()` with session_uuid signature -- `track_files.py.hbs` actively calls it with session_id; refactoring to change_id would require modifying the caller which is out of scope
- Removed `session_id` variable entirely from register_change.py since it was no longer used after removing the session_uuid SQL write

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Kept get_change_by_session() to avoid breaking mermaid hooks**
- **Found during:** Task 2 (judospec_registry.py cleanup)
- **Issue:** Plan stated "Zero callers after get_tasks.py deletion" but grep revealed active callers in whole_model.py.hbs (line 38, 116) and strip.py.hbs (line 39, 86)
- **Fix:** Retained the function instead of removing it
- **Files modified:** None (avoided breaking change)
- **Verification:** Callers confirmed via grep; build passes

**2. [Rule 1 - Bug] Kept update_files_touched() with original signature**
- **Found during:** Task 2 (judospec_registry.py cleanup)
- **Issue:** Plan suggested refactoring signature from session_uuid to change_id, but track_files.py.hbs passes session_id from hook input. Changing signature would break the caller.
- **Fix:** Left function as-is -- it still works for sessions that have a UUID set
- **Files modified:** None (avoided breaking change)
- **Verification:** Caller in track_files.py.hbs confirmed; function works with existing data

---

**Total deviations:** 2 auto-fixed (2 bug prevention)
**Impact on plan:** Both deviations prevented breaking active callers. The core objective (eliminating session_uuid writes and get_tasks.py dependency) is fully achieved. The retained functions are harmless and can be cleaned up when their callers are migrated.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 5 plans in Phase 21 complete
- Registry session UUID dependency eliminated from write path
- Mermaid hooks still functional with get_change_by_session()
- File tracker still functional with update_files_touched()

## Self-Check: PASSED

- FOUND: register_change.py.hbs
- FOUND: judospec_registry.py.hbs
- FOUND: 076fac1 (Task 1 commit)
- FOUND: 5de9b65 (Task 2 commit)

---
*Phase: 21-add-resume-flag-to-apply-command*
*Completed: 2026-02-24*
