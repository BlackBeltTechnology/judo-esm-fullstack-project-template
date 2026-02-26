---
phase: 16-cross-cutting-reference-fixes-traceability-update
plan: 01
subsystem: templates
tags: [handlebars, guard-hooks, script-references, at-references]

# Dependency graph
requires:
  - phase: 13-consumer-testing-fixes
    provides: guard_model_query.py hook and three-layer PreToolUse ordering pattern
  - phase: 15-inline-python-extraction-retry-counter-fix
    provides: audit that identified these three wiring bugs
provides:
  - Correct script name reference in research command (add_spec.py)
  - Query guard hook wiring in E2E testing agent
  - Correct @-reference without .hbs suffix in resume command
affects: []

# Tech tracking
tech-stack:
  added: []
  patterns: []

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs

key-decisions:
  - "No decisions needed -- all three fixes were single-line edits with clear correct values"

patterns-established: []

requirements-completed: [FIX-01, FIX-02, FIX-03]

# Metrics
duration: 1.2min
completed: 2026-02-19
---

# Phase 16 Plan 01: Cross-Cutting Reference Fixes Summary

**Fixed 3 template wiring bugs: script name underscore in research command, Bash query guard in E2E agent, and .hbs suffix removal from resume @-reference**

## Performance

- **Duration:** 1.2 min
- **Started:** 2026-02-19T09:11:20Z
- **Completed:** 2026-02-19T09:12:32Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Fixed research.md.hbs to call `add_spec.py` (underscore) matching the registered file name in fullstack-project.yaml
- Added `guard_model_query.py` as a separate Bash-only PreToolUse hook in judo-e2e-testing.md.hbs, completing the three-layer guard ordering pattern
- Removed `.hbs` suffix from `@.claude/rules/xml-rule.md` reference in resume.md.hbs so it correctly points to the generated consumer file path

## Task Commits

Each task was committed atomically:

1. **Task 1: Fix research.md.hbs script name and judo-e2e-testing.md.hbs guard hook wiring** - `496e551` (fix)
2. **Task 2: Fix resume.md.hbs @-reference .hbs suffix** - `7c8b06b` (fix)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` - Changed `add-spec.py` to `add_spec.py` (line 185)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs` - Added guard_model_query.py Bash PreToolUse hook after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` - Changed `@.claude/rules/xml-rule.md.hbs` to `@.claude/rules/xml-rule.md`

## Decisions Made
None - followed plan as specified. All three fixes were single-line edits with unambiguous correct values.

## Deviations from Plan
None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All three wiring bugs fixed with zero side effects
- Ready for 16-02 (REQUIREMENTS.md traceability update)

## Self-Check: PASSED

- All 4 files verified present on disk
- Both commits verified in git log (496e551, 7c8b06b)

---
*Phase: 16-cross-cutting-reference-fixes-traceability-update*
*Completed: 2026-02-19*
