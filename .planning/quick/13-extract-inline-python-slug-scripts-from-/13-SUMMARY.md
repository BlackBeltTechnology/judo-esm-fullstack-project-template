---
phase: quick-13
plan: 01
subsystem: tooling
tags: [python, slugify, scripts, deduplication, judospec]

# Dependency graph
requires:
  - phase: quick-12
    provides: judospec commands infrastructure
provides:
  - Shared slugify.py script as single source of truth for slug generation
  - CLI interface for bash callers and Python import interface for Python callers
affects: [research.md.hbs, template_manager.py.hbs, any future scripts needing slug generation]

# Tech tracking
tech-stack:
  added: []
  patterns: [shared-utility-script, cli-and-import-dual-interface]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "slugify() function default fallback kept as 'research' (matching template_manager.py.hbs original), not 'web-research' from inline code -- callers that need a specific default handle it themselves"
  - "slugify.py supports dual interface: CLI via __main__ block and Python import via module import"
  - "Inserted slugify.py entry in fullstack-project.yaml between ensure_blueprint_cache.py and update_task_status.py entries"
  - "Removed 'import re' from template_manager.py.hbs as it was only used by the now-extracted slugify function"

patterns-established:
  - "Shared utility script pattern: CLI callable via python3 .claude/scripts/<script>.py and importable via from <module> import <func>"

requirements-completed: [QUICK-13]

# Metrics
duration: 2min
completed: 2026-03-10
---

# Quick Task 13: Extract Inline Python Slug Scripts Summary

**Shared `slugify.py.hbs` eliminates three duplicate slug generation implementations by providing a single CLI and import interface used by `research.md.hbs` and `template_manager.py.hbs`.**

## Performance

- **Duration:** ~2 min
- **Started:** 2026-03-10T15:41:21Z
- **Completed:** 2026-03-10T15:43:18Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Created `slugify.py.hbs` as standalone script with both CLI (`python3 .claude/scripts/slugify.py "<text>"`) and Python import (`from slugify import slugify`) interfaces
- Replaced 13-line inline `python3 -c` bash slug block in `research.md.hbs` with a 1-line CLI call
- Updated two descriptive slug references in `research.md.hbs` (lines 157 and 274) to reference the shared script
- Removed local `slugify()` function from `template_manager.py.hbs` and replaced with import from shared module
- Registered `slugify.py` in `fullstack-project.yaml` with standard `shouldGenerateAgentCli()` condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create slugify.py.hbs and register in YAML** - `cc06a6a` (feat)
2. **Task 2: Replace inline slug code in research.md.hbs and DRY template_manager.py.hbs** - `690421f` (feat)

**Plan metadata:** (see final commit in SUMMARY commit)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs` - New shared slugify script with CLI and import interfaces
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` - Replaced inline Python slug block and updated two descriptive references to point to shared script
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs` - Removed local slugify() definition, added import from shared module, removed unused 'import re'
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Added slugify.py entry in scripts section

## Decisions Made

- Kept `return slug or 'research'` as the fallback (matching template_manager.py.hbs original behavior). The `'web-research'` default from the inline code was specific to that one context and not canonical.
- Used `sys.path.insert(0, ...)` pattern in template_manager.py.hbs for the import (consistent with how judospec_registry is imported in the mini-apply scaffold block).
- Slugify.py registered between `ensure_blueprint_cache.py` and `update_task_status.py` for logical grouping of utility scripts.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## Self-Check

## Self-Check: PASSED

- `slugify.py.hbs` exists: FOUND
- YAML entry for slugify.py: FOUND (3 occurrences in fullstack-project.yaml)
- Zero `python3 -c` calls in research.md.hbs: CONFIRMED
- `from slugify import slugify` in template_manager.py.hbs: FOUND (1 occurrence)
- `def slugify` NOT in template_manager.py.hbs: CONFIRMED
- Commits cc06a6a and 690421f: FOUND

## Next Phase Readiness

- Any future script needing slug generation can `from slugify import slugify` or call `python3 .claude/scripts/slugify.py`
- No breaking changes: `slugify()` function signature and behavior are identical to the removed template_manager.py.hbs version

---
*Phase: quick-13*
*Completed: 2026-03-10*
