---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
plan: 01
subsystem: judospec
tags: [templates, scaffolding, FILL-markers, GAP-markers, template-manager]

requires:
  - phase: 20-centralized-file-lifecycle
    provides: template_manager.py MANIFEST pattern and templating-rule.md
provides:
  - proposal-scaffold.md.hbs with FILL markers for approach, model-requirements, acceptance-criteria
  - design-scaffold.md.hbs with FILL marker for decisions and Q&A decision template
  - tasks-scaffold.md.hbs with FILL marker for YAML task entries
  - MANIFEST entries for proposal (3 outputs) and discuss (1 output) commands
  - GAP marker protocol documentation in templating-rule.md
affects: [22-02, 22-03, 22-05]

tech-stack:
  added: []
  patterns: [GAP marker protocol for unresolved decisions, discuss command MANIFEST with design-only output]

key-files:
  created:
    - .claude/templates/proposal-scaffold.md.hbs
    - .claude/templates/design-scaffold.md.hbs
    - .claude/templates/tasks-scaffold.md.hbs
  modified:
    - .claude/scripts/template_manager.py.hbs
    - .claude/rules/templating-rule.md.hbs
    - fullstack-project.yaml

key-decisions:
  - "discuss MANIFEST entry outputs only design.md (not proposal.md or tasks.md) to prevent overwriting existing proposal files in post-proposal mode"
  - "GAP markers use question text (not labels) to describe what needs clarification"

patterns-established:
  - "GAP markers: HTML comments (<!-- GAP: question -->) for unresolved decisions, placed by proposal writer, resolved by discuss command"
  - "FILL vs GAP distinction: FILL is structural (templates), GAP is semantic (agent decisions)"

requirements-completed: [CORR-01, CORR-02]

duration: 2min
completed: 2026-02-24
---

# Phase 22 Plan 01: Template Scaffolding Summary

**Scaffold templates for proposal/design/tasks with FILL markers, MANIFEST entries for proposal and discuss commands, and GAP marker protocol in templating-rule.md**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T13:26:49Z
- **Completed:** 2026-02-24T13:28:47Z
- **Tasks:** 2
- **Files modified:** 6

## Accomplishments
- Created 3 scaffold templates (proposal-scaffold.md, design-scaffold.md, tasks-scaffold.md) with FILL markers for LLM fill-in
- Updated template_manager.py MANIFEST with proposal entry (3 outputs) and new discuss entry (1 output: design.md only)
- Added GAP marker protocol to templating-rule.md with FILL vs GAP distinction table and rules
- Registered all 3 new templates in fullstack-project.yaml with shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create scaffold templates and update template_manager.py MANIFEST** - `fd9bcb9` (feat)
2. **Task 2: Add GAP marker protocol to templating-rule.md and register new templates in fullstack-project.yaml** - `e764769` (feat)

## Files Created/Modified
- `.claude/templates/proposal-scaffold.md.hbs` - Proposal scaffold with FILL markers for approach, model-requirements, acceptance-criteria
- `.claude/templates/design-scaffold.md.hbs` - Design scaffold with FILL marker for decisions and Q&A decision template
- `.claude/templates/tasks-scaffold.md.hbs` - Tasks scaffold with FILL marker for YAML task entries inside code fence
- `.claude/scripts/template_manager.py.hbs` - Updated MANIFEST with proposal (3 outputs) and discuss (1 output) entries
- `.claude/rules/templating-rule.md.hbs` - Added GAP marker section, 5 new common markers, FILL vs GAP distinction table
- `fullstack-project.yaml` - 3 new template registrations for scaffold files

## Decisions Made
- discuss MANIFEST entry outputs only design.md to prevent overwriting existing proposal files when running discuss in post-proposal mode (per CONTEXT.md Pitfall 4)
- GAP markers use question text (not labels) to describe what needs clarification, enabling meaningful Q&A resolution

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Scaffold templates ready for proposal writer to fill (Plan 22-02 agent updates)
- MANIFEST entries ready for discuss command to use (Plan 22-03)
- GAP marker protocol documented for proposal writer to emit markers (Plan 22-02)

## Self-Check: PASSED

- All 4 created files verified to exist on disk
- Both task commits (fd9bcb9, e764769) verified in git log

---
*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Completed: 2026-02-24*
