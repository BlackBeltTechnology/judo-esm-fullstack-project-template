---
phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
plan: 02
subsystem: tooling
tags: [judospec, rules, dry, orchestrator, templates, refactor]

# Dependency graph
requires:
  - phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
    plan: 01
    provides: 3 shared rule files (task-protocol, arg-resolution, file-validation) and Agent Dispatch Protocol in xml-rule.md
provides:
  - 3 refactored command templates using shared rule references instead of inline boilerplate
  - 168-line total reduction across apply, research, and proposal commands
affects: [19-03]

# Tech tracking
tech-stack:
  added: []
  patterns: [at-reference-delegation, shared-rule-consumption]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs

key-decisions:
  - "Command-specific TaskCreate lists kept inline with section heading linking to shared protocol"
  - "Research flag-based routing kept inline with shared arg-resolution referenced for the standard no-flag path"

patterns-established:
  - "Shared rule reference pattern: section heading + @.claude/rules/<name>.md + command-specific notes"
  - "Proportional reduction validation: before/after line counts tracked per file"

requirements-completed: []

# Metrics
duration: 3min
completed: 2026-02-23
---

# Phase 19 Plan 02: Refactor 3 Largest Commands with Shared Rule References Summary

**Replaced inline duplicated boilerplate in apply, research, and proposal commands with @.claude/rules/ references, reducing 168 lines total while preserving all command-specific logic**

## Performance

- **Duration:** 3 min
- **Started:** 2026-02-23T08:03:21Z
- **Completed:** 2026-02-23T08:07:11Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Refactored apply.md.hbs with 3 shared rule references (task-protocol, arg-resolution, file-validation): 818->759 lines (-59)
- Refactored research.md.hbs with 2 shared rule references (task-protocol, arg-resolution): 452->404 lines (-48)
- Refactored proposal.md.hbs with 3 shared rule references (task-protocol, arg-resolution, file-validation): 236->175 lines (-61, proportionally largest at 26%)
- Total reduction: 168 lines across all 3 files with zero loss of command-specific functionality

## Task Commits

Each task was committed atomically:

1. **Task 1: Refactor apply.md.hbs and research.md.hbs with shared rule references** - `1619b89` (refactor)
2. **Task 2: Refactor proposal.md.hbs with shared rule references** - `3ba9afb` (refactor)

## Files Created/Modified
- `.claude/commands/judospec/apply.md.hbs` - Replaced Task Management Protocol, arg resolution, and file validation boilerplate with @ references
- `.claude/commands/judospec/research.md.hbs` - Replaced Task Management Protocol and arg resolution boilerplate with @ references
- `.claude/commands/judospec/proposal.md.hbs` - Replaced Task Management Protocol, arg resolution, and file validation boilerplate with @ references

## Line Count Summary

| Command | Before | After | Reduction | % |
|---------|--------|-------|-----------|---|
| apply.md.hbs | 818 | 759 | -59 | 7% |
| research.md.hbs | 452 | 404 | -48 | 11% |
| proposal.md.hbs | 236 | 175 | -61 | 26% |
| **Total** | **1506** | **1338** | **-168** | **11%** |

## Decisions Made
- Command-specific TaskCreate lists kept inline under a dedicated subsection heading that links to the shared protocol via @ reference (balance readability vs DRY)
- Research flag-based routing (--global, --new-change, --change) kept inline since it heavily extends the standard 3-step resolution; shared arg-resolution.md referenced for the common path
- Registry phase transitions delegated to shared task-protocol.md (removed from all 3 commands per Plan 01 inclusion)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 3 largest commands now reference shared rules
- Plan 03 can refactor the remaining 4 smaller commands (archive, resume, config, help) using the same @ reference pattern established here

## Self-Check: PASSED

All files exist, all commits verified.

---
*Phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files*
*Completed: 2026-02-23*
