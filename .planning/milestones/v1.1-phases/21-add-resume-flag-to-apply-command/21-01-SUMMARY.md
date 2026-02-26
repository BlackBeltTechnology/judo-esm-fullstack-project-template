---
phase: 21-add-resume-flag-to-apply-command
plan: 01
subsystem: scripting
tags: [python, parse-tasks, resume-mode, pending-filter, cli]

# Dependency graph
requires:
  - phase: 20-file-lifecycle-manager
    provides: template_manager.py, zero inline Python convention
provides:
  - "--pending-only flag in parse_tasks.py for resume mode task filtering"
  - "filter_pending_tasks() function separating completed/failed/pending tasks"
  - "Status field parsing in YAML task parser"
  - "BlockedBy cleanup (completed deps removed, failed deps flagged)"
affects: [21-02-PLAN (apply --resume), 21-03-PLAN (resume simplification)]

# Tech tracking
tech-stack:
  added: []
  patterns: [pending-only filter pattern, status-aware task parsing, dependency cleanup on resume]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs

key-decisions:
  - "Status field defaults to 'pending' when missing (backward compat with pre-resume tasks.md)"
  - "in_progress status treated as pending (session died mid-task, needs re-execution)"
  - "Completed task IDs removed from blockedBy arrays (satisfied dependencies)"
  - "Failed task IDs retained in blockedBy with _blocked_by_failure cascade flag"
  - "Existing callers without --pending-only completely unaffected (else branch unchanged)"

patterns-established:
  - "Resume mode reads durable task state from tasks.md (not ephemeral session storage)"
  - "Additive CLI flags with branched output preserving backward compatibility"

requirements-completed: [CR-1]

# Metrics
duration: 3min
completed: 2026-02-24
---

# Phase 21 Plan 01: Extend parse_tasks.py with --pending-only Summary

**parse_tasks.py extended with --pending-only flag for resume-mode task filtering, status field parsing, and filter_pending_tasks function with blockedBy dependency cleanup**

## Performance

- **Duration:** 3 min
- **Started:** 2026-02-24T09:28:50Z
- **Completed:** 2026-02-24T09:31:41Z
- **Tasks:** 2 (1 implementation + 1 verification-only)
- **Files modified:** 1

## Accomplishments
- Added `--pending-only` CLI flag to parse_tasks.py for resume mode
- Added `filter_pending_tasks()` function that separates tasks into completed/failed/pending groups
- Status field now parsed from tasks.md YAML with "pending" default for missing values
- BlockedBy arrays cleaned: completed deps removed, failed deps flagged with `_blocked_by_failure`
- Existing callers without `--pending-only` produce identical output (zero regression)
- Template builds successfully and generated Python passes syntax validation

## Task Commits

Each task was committed atomically:

1. **Task 1: Add --pending-only flag and filter_pending_tasks to parse_tasks.py** - `ff49c4e` (feat)
2. **Task 2: Test parse_tasks.py with /doctester** - verification-only, no code changes

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs` - Extended with --pending-only flag, status field parsing, filter_pending_tasks function, and branched main() output

## Decisions Made
- Status field defaults to "pending" when missing from tasks.md YAML (backward compat with pre-resume tasks)
- "in_progress" status treated as pending -- session died before dual-write completed, task must be re-executed
- Completed task IDs removed from blockedBy arrays (satisfied dependencies that no longer need TaskCreate)
- Failed task IDs retained in blockedBy with `_blocked_by_failure` cascade flag for skip detection
- Dual type annotation (`result: Dict[str, Any]`) in both if/else branches -- valid Python syntax, matches plan specification exactly

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- parse_tasks.py `--pending-only` flag ready for apply.md.hbs resume mode (Plan 21-02)
- parse_tasks.py `--pending-only` flag ready for resume.md.hbs status viewer (Plan 21-03)
- Existing callers unaffected; zero regression risk

## Self-Check: PASSED

- FOUND: parse_tasks.py.hbs
- FOUND: 21-01-SUMMARY.md
- FOUND: commit ff49c4e

---
*Phase: 21-add-resume-flag-to-apply-command*
*Completed: 2026-02-24*
