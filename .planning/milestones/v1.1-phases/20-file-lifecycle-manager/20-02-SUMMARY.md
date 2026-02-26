---
phase: 20-file-lifecycle-manager
plan: 02
subsystem: tooling
tags: [python, cli, templates, migration, commands, agents]

# Dependency graph
requires:
  - phase: 20-file-lifecycle-manager
    plan: 01
    provides: template_manager.py unified file lifecycle script
provides:
  - All 7 callers migrated from old scripts to template_manager.py
  - templating-rule.md references added to commands that write template-generated files
affects: [20-03-PLAN, validate_prerequisites.py removal, add_spec.py removal, scaffold_mini_apply.py removal]

# Tech tracking
tech-stack:
  added: []
  patterns: [unified-script-caller-migration, shared-rule-cross-referencing]

key-files:
  created: []
  modified:
    - .claude/commands/judospec/research.md.hbs
    - .claude/commands/judospec/proposal.md.hbs
    - .claude/commands/judospec/apply.md.hbs
    - .claude/commands/judospec/archive.md.hbs
    - AGENTS.md.hbs
    - .claude/agents/judo-archiver.md.hbs
    - .claude/skills/docwriter/command-template.md

key-decisions:
  - "All callers updated in-place with identical JSON output contract -- no downstream parsing changes needed"

patterns-established: []

requirements-completed: [LIFE-04]

# Metrics
duration: 2min
completed: 2026-02-23
---

# Phase 20 Plan 02: Caller Migration Summary

**Migrated all 7 callers of validate_prerequisites.py, add_spec.py, and scaffold_mini_apply.py to use the unified template_manager.py**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-23T10:08:39Z
- **Completed:** 2026-02-23T10:11:07Z
- **Tasks:** 2
- **Files modified:** 7

## Accomplishments
- Migrated 4 command templates (research, proposal, apply, archive) to use template_manager.py for validation and scaffolding
- Migrated AGENTS.md.hbs mini-apply scaffold call from scaffold_mini_apply.py to template_manager.py
- Migrated judo-archiver.md.hbs global research bootstrap from add_spec.py to template_manager.py
- Updated docwriter command-template.md to reference template_manager.py and added templating-rule.md guidance
- Added @.claude/rules/templating-rule.md shared rule references to research and apply commands

## Task Commits

Each task was committed atomically:

1. **Task 1: Migrate 4 command templates to template_manager.py** - `7859bc0` (feat)
2. **Task 2: Migrate AGENTS.md.hbs, judo-archiver.md.hbs, and docwriter template** - `f17a509` (feat)

## Files Created/Modified
- `research.md.hbs` - Replaced validate_prerequisites.py probe call and add_spec.py scaffold calls with template_manager.py; added templating-rule.md reference
- `proposal.md.hbs` - Replaced validate_prerequisites.py validation call with template_manager.py
- `apply.md.hbs` - Replaced validate_prerequisites.py validation call with template_manager.py; added templating-rule.md reference
- `archive.md.hbs` - Replaced validate_prerequisites.py validation call with template_manager.py
- `AGENTS.md.hbs` - Replaced scaffold_mini_apply.py with template_manager.py --command mini-apply; updated reference text
- `judo-archiver.md.hbs` - Replaced add_spec.py --global with template_manager.py --command research --global
- `command-template.md` - Updated validation script reference and Notes section; added templating-rule.md to shared rules

## Decisions Made
- All callers updated in-place with identical JSON output contract -- no downstream parsing changes needed

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- All 7 callers now point to template_manager.py -- zero references to old scripts remain in caller files
- Ready for old script removal in Plan 03 (delete add_spec.py.hbs and scaffold_mini_apply.py.hbs)

## Self-Check: PASSED

All files found, all commits verified.

---
*Phase: 20-file-lifecycle-manager*
*Completed: 2026-02-23*
