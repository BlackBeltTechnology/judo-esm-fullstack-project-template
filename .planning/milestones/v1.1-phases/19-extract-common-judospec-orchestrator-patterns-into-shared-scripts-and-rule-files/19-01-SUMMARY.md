---
phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
plan: 01
subsystem: tooling
tags: [judospec, rules, dry, orchestrator, templates]

# Dependency graph
requires:
  - phase: 18-enhance-judospec-archive-with-archiver-subagent-and-changelog
    provides: Complete set of judospec commands with shared boilerplate patterns
provides:
  - 3 new shared rule files (task-protocol, arg-resolution, file-validation)
  - Agent Dispatch Protocol section in xml-rule.md
  - YAML registration for all 3 new rule files
affects: [19-02, 19-03]

# Tech tracking
tech-stack:
  added: []
  patterns: [shared-rule-files, at-reference-delegation]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/task-protocol.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/arg-resolution.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/file-validation.md.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "Rule files are pure markdown with no Handlebars variables -- protocol docs not dependent on model context"
  - "Registry phase transitions included in task-protocol.md for completeness since all commands need them"

patterns-established:
  - "Shared rule files in .claude/rules/ referenced via @.claude/rules/<name>.md from command templates"
  - "Agent Dispatch Protocol is a section in xml-rule.md rather than a separate file"

requirements-completed: []

# Metrics
duration: 2min
completed: 2026-02-23
---

# Phase 19 Plan 01: Create Shared Rule Files Summary

**3 shared rule files (task-protocol, arg-resolution, file-validation) extracted from orchestrator patterns plus Agent Dispatch Protocol added to xml-rule.md**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-23T07:58:10Z
- **Completed:** 2026-02-23T08:00:42Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- Created task-protocol.md.hbs with orchestrator role, state management rules, settings-driven limits, completion requirement, and registry phase transitions
- Created arg-resolution.md.hbs with 3-step change ID resolution protocol and directory validation
- Created file-validation.md.hbs with prerequisite validation pattern and common prerequisites table
- Added Agent Dispatch Protocol section to xml-rule.md.hbs covering dispatch format, context injection, output format rule, and result parsing
- Registered all 3 new files in fullstack-project.yaml with shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create 3 new rule files from extracted command patterns** - `d455e5a` (feat)
2. **Task 2: Add Agent Dispatch Protocol to xml-rule.md.hbs and register new files in fullstack-project.yaml** - `8929bdc` (feat)

## Files Created/Modified
- `.claude/rules/task-protocol.md.hbs` - Shared orchestrator task management protocol
- `.claude/rules/arg-resolution.md.hbs` - Shared 3-step change ID resolution protocol
- `.claude/rules/file-validation.md.hbs` - Shared prerequisite file validation pattern
- `.claude/rules/xml-rule.md.hbs` - Added Agent Dispatch Protocol section
- `fullstack-project.yaml` - 3 new YAML registration entries for rule files

## Decisions Made
- Rule files are pure markdown with zero Handlebars variables -- they are protocol docs not dependent on model context
- Registry phase transitions included in task-protocol.md since all commands need them (despite CONTEXT.md noting they could stay inline, having them in the shared rule provides a single source of truth)
- Agent Dispatch Protocol kept as a section in existing xml-rule.md rather than a separate file, per CONTEXT.md decision

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 3 shared rule files are ready for Plans 02 and 03 to reference from command templates via `@.claude/rules/<name>.md`
- Plans 02 and 03 will replace inline duplicated blocks in each command with these @ references

---
*Phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files*
*Completed: 2026-02-23*
