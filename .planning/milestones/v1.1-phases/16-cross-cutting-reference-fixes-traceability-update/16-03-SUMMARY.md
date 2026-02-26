---
phase: 16-cross-cutting-reference-fixes-traceability-update
plan: 03
subsystem: scripts
tags: [python, cli, consolidation, registry]

# Dependency graph
requires:
  - phase: 11-resume-cleanup-integration
    provides: manage_registry.py and scan_active_change.py scripts
provides:
  - Consolidated manage_registry.py with --scan-active and --scan-active-fallback subcommands
  - Elimination of scan_active_change.py (one fewer script to maintain)
affects: [apply-command, proposal-command, fullstack-project-yaml]

# Tech tracking
tech-stack:
  added: []
  patterns: [consolidated-cli-tool, registry-with-fallback]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/manage_registry.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "scan_active_change.py functionality merged into manage_registry.py as --scan-active and --scan-active-fallback subcommands"
  - "Output contract preserved exactly: single change_id to stdout, exit 0 on success, exit 1 on not found"

patterns-established:
  - "Consolidated CLI pattern: related registry operations share a single script with mutually exclusive subcommands"

requirements-completed: [CONSOL-01]

# Metrics
duration: 2.3min
completed: 2026-02-19
---

# Phase 16 Plan 03: Consolidate scan_active_change.py into manage_registry.py Summary

**Merged active-change scanning into manage_registry.py as --scan-active/--scan-active-fallback subcommands, updated both callers, deleted old script and YAML registration**

## Performance

- **Duration:** 2.3 min
- **Started:** 2026-02-19T09:11:24Z
- **Completed:** 2026-02-19T09:13:43Z
- **Tasks:** 2
- **Files modified:** 5 (3 modified, 1 deleted, 1 YAML updated)

## Accomplishments
- Added scan_meta_json_fallback() and scan_active() functions to manage_registry.py with identical behavior to the original scan_active_change.py
- Updated apply.md.hbs and proposal.md.hbs to call manage_registry.py --scan-active-fallback instead of scan_active_change.py --fallback-scan
- Deleted scan_active_change.py.hbs and removed its 6-line registration from fullstack-project.yaml
- Zero remaining references to scan_active_change anywhere in the codebase

## Task Commits

Each task was committed atomically:

1. **Task 1: Add scan-active subcommands to manage_registry.py and update callers** - `2e054c0` (feat)
2. **Task 2: Delete scan_active_change.py.hbs and remove fullstack-project.yaml registration** - `bd089b1` (chore)

## Files Created/Modified
- `manage_registry.py.hbs` - Added import os, scan_meta_json_fallback(), scan_active(), --scan-active and --scan-active-fallback CLI options, updated docstring
- `apply.md.hbs` - Updated Step 2 fallback call from scan_active_change.py to manage_registry.py
- `proposal.md.hbs` - Updated Step 2 fallback call from scan_active_change.py to manage_registry.py
- `scan_active_change.py.hbs` - Deleted (functionality merged into manage_registry.py)
- `fullstack-project.yaml` - Removed scan_active_change.py registration block

## Decisions Made
- Output contract preserved exactly: single change_id string to stdout, exit 0 on success, exit 1 on not found -- both callers use command substitution $() and depend on this contract
- Functions ported verbatim from scan_active_change.py (scan_meta_json_fallback, scan_active logic) to preserve identical behavior

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- manage_registry.py is now the single consolidated CLI for all registry operations
- Ready for remaining Phase 16 plans

## Self-Check: PASSED

All files verified, all commits found, deleted file confirmed absent.

---
*Phase: 16-cross-cutting-reference-fixes-traceability-update*
*Completed: 2026-02-19*
