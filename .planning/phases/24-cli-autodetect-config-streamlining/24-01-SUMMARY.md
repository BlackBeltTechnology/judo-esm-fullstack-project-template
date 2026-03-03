---
phase: 24-cli-autodetect-config-streamlining
plan: 01
subsystem: guards
tags: [python, guard-hooks, judo-cli, os-path-exists, block-response]

# Dependency graph
requires:
  - phase: none
    provides: N/A (independent fix)
provides:
  - check_cli_jar_exists() shared utility in guard_common.py.hbs
  - Jar existence pre-check in model_designer_guard.py.hbs ALLOWED_CLI_JAR branch
affects: [model-designer, guard-hooks]

# Tech tracking
tech-stack:
  added: []
  patterns: [conditional-block-before-allow in guard hooks]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model_designer_guard.py.hbs

key-decisions:
  - "Block message includes both 'project root directory' primary emphasis and './judo.sh generate-root' secondary action"
  - "Shared utility placed at end of guard_common.py.hbs after check_model_file_access()"

patterns-established:
  - "Conditional block before allow: insert pre-check inside existing allow branch that may block_response() before allow_response()"

requirements-completed: [CLI-01, CLI-02]

# Metrics
duration: 2min
completed: 2026-03-03
---

# Phase 24 Plan 01: CLI Autodetect Guard Hook Summary

**Guard-level jar existence check in model-designer using os.path.exists() with structured block_response() guidance when judo-cli.jar is missing**

## Performance

- **Duration:** 2 min
- **Started:** 2026-03-03T10:46:02Z
- **Completed:** 2026-03-03T10:48:20Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Added `check_cli_jar_exists()` shared utility to guard_common.py.hbs with JAR_RELATIVE_PATH constant
- Wired jar existence check into model_designer_guard.py.hbs inside the ALLOWED_CLI_JAR branch
- Block message provides clear recovery instructions: run from project root + run ./judo.sh generate-root
- Non-jar Bash commands (ls, cat, grep, find) remain completely unaffected

## Task Commits

Each task was committed atomically:

1. **Task 1: Add check_cli_jar_exists() to guard_common.py.hbs** - `794ff87` (feat)
2. **Task 2: Wire check_cli_jar_exists into model_designer_guard.py.hbs** - `d70346c` (feat)

## Files Created/Modified
- `guard_common.py.hbs` - Added JAR_RELATIVE_PATH constant and check_cli_jar_exists() function at end of file
- `model_designer_guard.py.hbs` - Added check_cli_jar_exists to import; inserted call inside ALLOWED_CLI_JAR branch before allow_response()

## Decisions Made
- Block message wording follows CONTEXT.md discretion: "Make sure you are running Claude Code from the project root directory" (primary) + "run: ./judo.sh generate-root with a fullstack version that includes the judo CLI" (secondary)
- Placed JAR_RELATIVE_PATH constant directly above the function at end of guard_common.py.hbs

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- CLI autodetect complete (CLI-01, CLI-02 satisfied)
- Ready for 24-02 (config streamlining) which is independent of this plan

## Self-Check: PASSED

- FOUND: guard_common.py.hbs
- FOUND: model_designer_guard.py.hbs
- FOUND: 24-01-SUMMARY.md
- FOUND: commit 794ff87
- FOUND: commit d70346c

---
*Phase: 24-cli-autodetect-config-streamlining*
*Completed: 2026-03-03*
