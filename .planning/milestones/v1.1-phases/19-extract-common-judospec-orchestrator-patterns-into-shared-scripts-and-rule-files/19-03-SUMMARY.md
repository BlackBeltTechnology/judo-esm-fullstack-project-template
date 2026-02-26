---
phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
plan: 03
subsystem: tooling
tags: [judospec, rules, dry, orchestrator, templates, docwriter, requirements, roadmap]

# Dependency graph
requires:
  - phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
    plan: 01
    provides: 3 shared rule files (task-protocol, arg-resolution, file-validation) and Agent Dispatch Protocol in xml-rule.md
provides:
  - Refactored archive, resume, help commands with appropriate shared rule references
  - Updated docwriter command-template.md teaching shared rule convention for future commands
  - DRY-01 through DRY-04 requirement IDs in REQUIREMENTS.md with traceability
  - Phase 19 fully documented in ROADMAP.md with goal, success criteria, and plan list
affects: []

# Tech tracking
tech-stack:
  added: []
  patterns: [shared-rule-references, docwriter-rule-convention]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/help.md.hbs
    - .claude/skills/docwriter/command-template.md
    - .planning/REQUIREMENTS.md
    - .planning/ROADMAP.md

key-decisions:
  - "archive.md.hbs gets arg-resolution + file-validation only (no task-protocol since it has no TaskCreate/TaskUpdate/TaskList)"
  - "resume.md.hbs gets task-protocol only (unique dashboard-first arg resolution, no file validation)"
  - "help.md.hbs gets task-protocol only (reads pipeline state differently, no arg resolution or file validation)"
  - "Docwriter template teaches which rules to include based on command type with explicit guidance in Notes section"

patterns-established:
  - "Each command references ONLY the shared rules it actually needs -- not a blanket set"
  - "Docwriter Notes section provides rule selection guidance for new command authors"

requirements-completed: []

# Metrics
duration: 4min
completed: 2026-02-23
---

# Phase 19 Plan 03: Refactor Archive, Resume, Help + Docwriter + Documentation Summary

**Refactored 3 remaining commands with shared rule references, updated docwriter template to teach the convention, and added DRY-01 through DRY-04 requirements with ROADMAP completion**

## Performance

- **Duration:** 4 min
- **Started:** 2026-02-23T08:03:12Z
- **Completed:** 2026-02-23T08:07:17Z
- **Tasks:** 2
- **Files modified:** 6

## Accomplishments
- Refactored archive.md.hbs with @.claude/rules/arg-resolution.md and @.claude/rules/file-validation.md references (207 -> 180 lines, -27)
- Refactored resume.md.hbs with @.claude/rules/task-protocol.md reference, keeping command-specific 7-task TaskCreate list (498 -> 477 lines, -21)
- Refactored help.md.hbs with @.claude/rules/task-protocol.md reference, keeping command-specific 2-task TaskCreate list (325 -> 310 lines, -15)
- Updated docwriter command-template.md to teach shared rule convention with rule selection guidance in Notes
- Added DRY-01 through DRY-04 to REQUIREMENTS.md with traceability table entries (57 total requirements)
- Updated ROADMAP.md Phase 19 to 3/3 complete

## Line Count Table (Plan 03 files)

| Command | Before | After | Saved |
|---------|--------|-------|-------|
| archive.md.hbs | 207 | 180 | 27 |
| resume.md.hbs | 498 | 477 | 21 |
| help.md.hbs | 325 | 310 | 15 |
| **Plan 03 Total** | **1,030** | **967** | **63** |

Note: Plan 02 (apply, research, proposal) line counts pending Plan 02 execution. config.md.hbs (74 lines) has no shared patterns to extract.

## Task Commits

Each task was committed atomically:

1. **Task 1: Refactor archive, resume, and help commands with shared rule references** - `012426e` (feat)
2. **Task 2: Update docwriter template + REQUIREMENTS.md + ROADMAP.md** - `1f12008` (feat)

## Files Created/Modified
- `archive.md.hbs` - Replaced inline arg resolution and file validation with shared rule references
- `resume.md.hbs` - Replaced inline Task Management Protocol with shared rule reference
- `help.md.hbs` - Replaced inline Task Management Protocol with shared rule reference
- `.claude/skills/docwriter/command-template.md` - Teaches shared rule convention with rule selection guidance
- `.planning/REQUIREMENTS.md` - Added DRY-01 through DRY-04 with traceability (57 total)
- `.planning/ROADMAP.md` - Phase 19 marked 3/3 complete

## Decisions Made
- archive gets arg-resolution + file-validation only (no task-protocol) because it has no TaskCreate/TaskUpdate/TaskList in allowed-tools
- resume gets task-protocol only because it has a unique dashboard-first argument resolution flow (not the standard 3-step protocol)
- help gets task-protocol only because it reads pipeline state differently (no change ID resolution, no file validation)
- Docwriter command-template.md Notes section provides explicit rule selection guidance per command type

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 19 is fully complete (Plans 01 and 03 executed; Plan 02 handles apply/research/proposal)
- All 3 remaining commands refactored with appropriate shared rule references
- Docwriter convention established for future command authors
- REQUIREMENTS.md and ROADMAP.md fully updated

## Self-Check: PASSED

All files verified present. All commits verified in git log.

---
*Phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files*
*Completed: 2026-02-23*
