---
phase: 35-restrict-researcher-agent-from-direct-blueprint-file-access
plan: 01
subsystem: api
tags: [python, argparse, cli, query-catalog, blueprint-access]

# Dependency graph
requires:
  - phase: 29-catalog-script-infrastructure
    provides: query-catalog.py with list and get subcommands
provides:
  - query-catalog.py describe subcommand for BLUEPRINT.md content retrieval
  - query-catalog.py search subcommand for regex-based BLUEPRINT.md searching
affects: [30-blueprint-searcher-agent, 35-restrict-researcher-agent-from-direct-blueprint-file-access]

# Tech tracking
tech-stack:
  added: []
  patterns: [describe-subcommand-for-blueprint-content, search-subcommand-with-context-snippets]

key-files:
  modified:
    - /home/botond/judo-blueprint/query-catalog.py

key-decisions:
  - "describe returns full BLUEPRINT.md content (frontmatter + body) not just frontmatter fields -- matches what searcher currently reads via direct Read"
  - "search scans both model-blueprints and best-practices directories for comprehensive coverage"
  - "Invalid regex patterns handled gracefully with error message rather than traceback"

patterns-established:
  - "cmd_describe pattern: ID-based lookup with directory fallback and best-practice scanning"
  - "cmd_search pattern: regex search with 3-line context windows grouped by blueprint ID"

requirements-completed: [ACCESS-01, ACCESS-02]

# Metrics
duration: 3min
completed: 2026-03-11
---

# Phase 35 Plan 01: Upstream query-catalog.py describe and search subcommands Summary

**Added describe and search subcommands to query-catalog.py enabling zero-direct-file-access blueprint content retrieval and regex searching**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-11T11:23:26Z
- **Completed:** 2026-03-11T11:26:10Z
- **Tasks:** 2
- **Files modified:** 1

## Accomplishments
- Added `describe` subcommand that returns BLUEPRINT.md content (frontmatter + body) without layer files, supporting multiple IDs and fallback scanning across blueprints and best-practices
- Added `search` subcommand that regex-searches across all BLUEPRINT.md and best-practice files with case-insensitive matching, 3-line context windows, and results grouped by blueprint ID with score
- Both commands respect `--base-dir` parameter consistent with existing `list` and `get`
- Updated module docstring with describe and search usage examples

## Task Commits

Each task was committed atomically:

1. **Task 1: Add describe subcommand to query-catalog.py** - `b8d5d9e` (feat)
2. **Task 2: Add search subcommand to query-catalog.py** - `53847cf` (feat)

## Files Created/Modified
- `/home/botond/judo-blueprint/query-catalog.py` - Added cmd_describe and cmd_search functions with argparse registration and routing

## Decisions Made
- describe returns the full BLUEPRINT.md content (frontmatter + body text) rather than just frontmatter fields, since this is what the searcher agent currently reads via direct Read access
- search scans both model-blueprints/*/BLUEPRINT.md and best-practices/domain/*.md files for comprehensive coverage across the entire catalog
- Added invalid regex error handling in cmd_search (Rule 2 - missing critical: graceful error vs traceback)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing Critical] Added invalid regex error handling**
- **Found during:** Task 2 (search subcommand implementation)
- **Issue:** Plan did not specify handling for invalid regex patterns passed to `re.compile()`
- **Fix:** Added try/except around `re.compile()` with descriptive error message to stderr
- **Files modified:** `/home/botond/judo-blueprint/query-catalog.py`
- **Verification:** `python3 query-catalog.py search "[invalid"` prints error message instead of traceback
- **Committed in:** 53847cf (Task 2 commit)

---

**Total deviations:** 1 auto-fixed (1 missing critical)
**Impact on plan:** Essential for robustness when agents pass malformed regex. No scope creep.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Upstream query-catalog.py now has all four subcommands (list, describe, search, get) needed for the zero-direct-file-access model
- Ready for Plan 02: guard_common.py shared functions and guard hook updates
- Ready for Plan 03: agent definition and documentation updates

---
*Phase: 35-restrict-researcher-agent-from-direct-blueprint-file-access*
*Completed: 2026-03-11*
