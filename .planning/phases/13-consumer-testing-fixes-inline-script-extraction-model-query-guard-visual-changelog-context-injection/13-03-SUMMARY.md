---
phase: 13-consumer-testing-fixes
plan: 03
subsystem: commands
tags: [apply, inline-python, script-extraction, backpropagator, context-injection]

# Dependency graph
requires:
  - phase: 13-01
    provides: "scan_active_change.py, update_task_status.py, update_settings.py scripts"
provides:
  - "Clean apply.md.hbs with zero inline Python -- all logic delegated to .claude/scripts/"
  - "Backpropagator dispatch prompt with @verification.md context and gap count"
affects: [13-04, 13-05, 13-06]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Script-call pattern: all inline Python replaced with python3 .claude/scripts/<script>.py invocations"
    - "Context injection pattern: @verification.md reference in backpropagator dispatch for informed fix tasks"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Step 9 registry query replaced with git status (git-manager handles file collection natively)"
  - "Step 5f failure path also updated to use update_task_status.py with --status failed"
  - "TaskCreate descriptions updated to reference scripts instead of inline Python"

patterns-established:
  - "Zero inline Python convention: all command templates delegate to .claude/scripts/ for Python logic"

requirements-completed: [ISSUE-1, ISSUE-4]

# Metrics
duration: 3.9min
completed: 2026-02-17
---

# Phase 13 Plan 03: Apply Inline Python Extraction and Backpropagator Context Injection Summary

**Replaced all 5 inline Python blocks in apply.md.hbs with script calls and added @verification.md context injection to backpropagator dispatch**

## Performance

- **Duration:** 3.9 min
- **Started:** 2026-02-17T16:20:15Z
- **Completed:** 2026-02-17T16:24:10Z
- **Tasks:** 2
- **Files modified:** 1

## Accomplishments
- Eliminated all `python3 -c` inline blocks from apply.md.hbs (5 blocks total: Step 2 scanner, Step 3 settings reader, Step 5e/5f task status, Step 6 T-FINALIZE, Step 9 registry query)
- Replaced with clean script calls to scan_active_change.py, update_settings.py, and update_task_status.py
- Added @verification.md reference and gap count summary to backpropagator dispatch prompt in Step 8
- Net reduction of 46 lines (855 -> 809) in apply.md.hbs

## Task Commits

Each task was committed atomically:

1. **Task 1: Replace inline Python blocks with script calls** - `deac9f4` (refactor)
2. **Task 2: Add backpropagator context injection with conditional dispatch** - `52f724c` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Apply orchestrator with all inline Python replaced by script calls and backpropagator context injection

## Decisions Made
- Step 9 inline Python registry query replaced with `git status` approach -- the git-manager agent handles file collection natively, so the orchestrator only needs to provide the file list from git status rather than querying the registry directly
- Step 5f failure path was also using inline Python text reference -- updated to use update_task_status.py script with `--status failed` flag
- TaskCreate descriptions in the Task Management Protocol updated from "via Bash inline Python" to reference the actual script names

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing Critical] Fixed 5th inline Python block in Step 9 (registry query)**
- **Found during:** Task 1 (Replace inline Python blocks)
- **Issue:** Plan identified 4 inline Python blocks but Step 9 contained a 5th `python3 -c` block querying judospec_registry for files_touched
- **Fix:** Replaced with `git status --short` approach since git-manager handles file collection
- **Files modified:** apply.md.hbs
- **Verification:** `grep -c "python3 -c"` returns 0
- **Committed in:** deac9f4 (Task 1 commit)

**2. [Rule 2 - Missing Critical] Fixed inline Python text references in Step 5f and TaskCreate descriptions**
- **Found during:** Task 1 (Replace inline Python blocks)
- **Issue:** Step 5f failure path referenced "Bash inline Python" without code block, and TaskCreate descriptions mentioned "via Bash inline Python"
- **Fix:** Updated Step 5f to use update_task_status.py with --status failed; updated TaskCreate descriptions to reference script names
- **Files modified:** apply.md.hbs
- **Verification:** `grep "inline Python"` returns 0 matches
- **Committed in:** deac9f4 (Task 1 commit)

---

**Total deviations:** 2 auto-fixed (2 missing critical)
**Impact on plan:** Both auto-fixes necessary for correctness -- plan required zero inline Python but missed the 5th block and text references. No scope creep.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs is now clean of all inline Python -- ready for any further template refinements
- Backpropagator has full verification context for creating informed fix tasks
- All scripts referenced by apply.md were created in Plan 01 and are ready for use

---
## Self-Check: PASSED

- FOUND: apply.md.hbs
- FOUND: 13-03-SUMMARY.md
- FOUND: deac9f4 (Task 1 commit)
- FOUND: 52f724c (Task 2 commit)

---
*Phase: 13-consumer-testing-fixes*
*Completed: 2026-02-17*
