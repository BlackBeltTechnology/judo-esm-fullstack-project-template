---
phase: 13-consumer-testing-fixes
plan: 04
subsystem: commands
tags: [inline-python-extraction, script-calls, proposal, resume, config, research]

# Dependency graph
requires:
  - phase: 13-01
    provides: "Pre-written scripts (scan_active_change.py, manage_registry.py, update_settings.py)"
provides:
  - "Zero inline Python across all 4 remaining command templates (proposal, resume, config, research)"
  - "All JUDOSPEC commands now exclusively call pre-written scripts from .claude/scripts/"
affects: [consumer-testing, command-templates]

# Tech tracking
tech-stack:
  added: []
  patterns: ["Inline Python replacement with script calls using CLI arguments"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs"

key-decisions:
  - "research.md.hbs already had zero inline Python -- no changes needed (uses state.md + user prompt resolution instead of meta.json scan)"

patterns-established:
  - "Command templates call scripts via python3 .claude/scripts/<script>.py with CLI flags"

requirements-completed: [ISSUE-1]

# Metrics
duration: 2.1min
completed: 2026-02-17
---

# Phase 13 Plan 04: Inline Python Extraction Summary

**Replaced all inline Python in proposal, resume, and config command templates with calls to pre-written scripts (scan_active_change.py, manage_registry.py, update_settings.py)**

## Performance

- **Duration:** 2.1 min
- **Started:** 2026-02-17T16:20:29Z
- **Completed:** 2026-02-17T16:22:40Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments

- Replaced inline Python in proposal.md.hbs Step 2 fallback scan with `scan_active_change.py --fallback-scan`
- Replaced 2 inline Python blocks in resume.md.hbs with `manage_registry.py --list-active` and `--delete`
- Replaced inline Python in config.md.hbs Step 2a with `update_settings.py --tier/--model`
- Verified zero `python3 -c` patterns remain across all JUDOSPEC command templates

## Task Commits

Each task was committed atomically:

1. **Task 1: Replace inline Python in proposal.md and research.md** - `bb624a5` (refactor)
2. **Task 2: Replace inline Python in resume.md and config.md** - `26840ad` (refactor)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` - Replaced inline meta.json scan with scan_active_change.py call
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` - Replaced 2 inline registry operations with manage_registry.py calls
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs` - Replaced inline settings.json write with update_settings.py call

## Decisions Made

- **research.md.hbs unchanged:** Already had zero inline Python. It uses a different resolution strategy (state.md lookup then AskUserQuestion prompt) rather than meta.json scanning, so scan_active_change.py is not applicable.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] research.md.hbs already clean -- no script call added**
- **Found during:** Task 1 (proposal.md and research.md)
- **Issue:** Plan expected research.md.hbs to contain inline Python and to add scan_active_change.py call. Actual file never had inline Python -- it uses state.md + user prompt resolution, not meta.json scanning.
- **Fix:** Verified zero inline Python, documented the discrepancy. Did not add an unnecessary script call that would change the command's resolution behavior.
- **Files modified:** None
- **Verification:** grep confirmed 0 matches for `python3 -c` in research.md.hbs

---

**Total deviations:** 1 auto-fixed (1 bug -- plan assumption mismatch)
**Impact on plan:** Minimal. The must_have truth "research.md.hbs contains zero inline Python" is satisfied. The command's existing resolution strategy is correct.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- All 5 JUDOSPEC command templates (apply, proposal, research, resume, config) now have zero inline Python
- Combined with Plan 03 (apply.md.hbs), the inline script extraction objective is fully achieved
- Ready for remaining Phase 13 plans (visual changelog, context injection)

## Self-Check: PASSED

- All 3 modified files exist on disk
- SUMMARY.md created successfully
- Both task commits (bb624a5, 26840ad) found in git log

---
*Phase: 13-consumer-testing-fixes*
*Completed: 2026-02-17*
