---
phase: 13-consumer-testing-fixes
plan: 01
subsystem: agent-tooling
tags: [python, argparse, guard-hooks, template-registry, inline-extraction]

# Dependency graph
requires: []
provides:
  - "4 new extracted Python script templates (scan_active_change, update_task_status, manage_registry, update_settings)"
  - "2 new universal model guard hooks (guard_model_read, guard_model_query)"
  - "Renamed add-spec.py to add_spec.py (snake_case convention)"
  - "All new files registered in fullstack-project.yaml"
affects: [13-02, 13-03, 13-04, 13-05]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Extracted Python scripts replace inline Python in command templates"
    - "Guard hooks as thin wrappers around guard_common.py shared functions"
    - "Mutually exclusive argparse argument groups for script subcommands"

key-files:
  created:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scan_active_change.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_task_status.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/manage_registry.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_model_read.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_model_query.py.hbs"
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/add_spec.py.hbs (renamed from add-spec.py.hbs)"

key-decisions:
  - "Scripts that need registry access import judospec_registry.py directly (not subprocess)"
  - "guard_model_read.py is a thin wrapper around guard_common.py with no new logic"
  - "guard_model_query.py uses regex to extract -m argument and validates against base model allowlist"
  - "update_task_status.py handles both existing and missing status fields in tasks.md YAML"

patterns-established:
  - "Extracted scripts follow standard pattern: shebang, docstring, argparse, main(), if __name__"
  - "Guard hooks delegate to guard_common.py functions for .model file protection"
  - "Registry imports use sys.path.insert(0, str(Path(__file__).parent)) for sibling modules"

requirements-completed:
  - ISSUE-1
  - ISSUE-2

# Metrics
duration: 4min
completed: 2026-02-17
---

# Phase 13 Plan 01: New Scripts and Guard Hooks Summary

**4 extracted Python scripts for inline-to-script migration plus 2 universal model guard hooks with full template registry integration**

## Performance

- **Duration:** 4 min
- **Started:** 2026-02-17T16:12:37Z
- **Completed:** 2026-02-17T16:17:10Z
- **Tasks:** 3
- **Files modified:** 8

## Accomplishments
- Created 4 new Python script templates (scan_active_change, update_task_status, manage_registry, update_settings) following the established argparse/main pattern
- Created 2 new model guard hooks (guard_model_read for universal .model protection, guard_model_query for judo-cli -m path allowlisting)
- Renamed add-spec.py.hbs to add_spec.py.hbs (snake_case convention) via git mv
- Registered all 6 new files and 1 rename in fullstack-project.yaml with correct conditionExpression

## Task Commits

Each task was committed atomically:

1. **Task 1: Create 4 extracted Python scripts + rename add-spec.py** - `6159dd9` (feat)
2. **Task 2: Create 2 new model guard hook scripts** - `87f8197` (feat)
3. **Task 3: Register all new files in fullstack-project.yaml** - `71b0b35` (chore)

## Files Created/Modified
- `.claude/scripts/scan_active_change.py.hbs` - Shared change resolution for apply + proposal commands
- `.claude/scripts/update_task_status.py.hbs` - Consolidated task completion + T-FINALIZE updater
- `.claude/scripts/manage_registry.py.hbs` - Registry operations (list-active, delete) for resume command
- `.claude/scripts/update_settings.py.hbs` - Settings.json reader/writer for apply and config commands
- `.claude/hooks/judospec/guards/guard_model_read.py.hbs` - Universal .model file protection for all agents
- `.claude/hooks/judospec/guards/guard_model_query.py.hbs` - judo-cli -m path allowlist guard
- `.claude/scripts/add_spec.py.hbs` - Renamed from add-spec.py.hbs (snake_case)
- `fullstack-project.yaml` - 6 new entries + 1 updated entry (add-spec -> add_spec)

## Decisions Made
- Scripts that need registry access import judospec_registry.py directly via Python import (not subprocess) following the established get_tasks.py pattern
- guard_model_read.py is deliberately a thin wrapper around guard_common.py -- no new logic, just wiring
- guard_model_query.py extracts the -m argument via regex and validates against a list of blocked derived model suffixes
- update_task_status.py handles both existing status fields (replacement) and missing status fields (insertion)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Foundation scripts and guards are ready for Plans 02-05 to reference
- Plan 02 can now wire scan_active_change.py and update_settings.py into apply.md.hbs
- Plan 03 can now wire update_task_status.py into apply.md.hbs dual-write sections
- Plan 04 can now wire manage_registry.py into resume.md.hbs
- Plan 05 can now wire guard_model_read.py and guard_model_query.py into agent frontmatter

---
*Phase: 13-consumer-testing-fixes*
*Completed: 2026-02-17*

## Self-Check: PASSED
