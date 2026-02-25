---
phase: 20-file-lifecycle-manager
plan: 01
subsystem: tooling
tags: [python, cli, templates, scaffold, validation, file-lifecycle]

# Dependency graph
requires:
  - phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files
    provides: shared rule pattern (xml-rule.md, task-protocol.md, arg-resolution.md)
provides:
  - template_manager.py unified file lifecycle script (validate/scaffold/probe)
  - 9 external template files with FILL markers for LLM agents
  - templating-rule.md shared rule documenting the marker protocol
  - fullstack-project.yaml registrations for all new files
affects: [20-02-PLAN, 20-03-PLAN, research.md.hbs, proposal.md.hbs, apply.md.hbs, archive.md.hbs, AGENTS.md.hbs]

# Tech tracking
tech-stack:
  added: []
  patterns: [external-templates-with-fill-markers, unified-file-lifecycle-cli, manifest-driven-validation]

key-files:
  created:
    - .claude/scripts/template_manager.py
    - .claude/templates/research-summary.md
    - .claude/templates/research-model.md
    - .claude/templates/research-backend.md
    - .claude/templates/research-frontend.md
    - .claude/templates/research-summary-append.md
    - .claude/templates/research-model-append.md
    - .claude/templates/research-backend-append.md
    - .claude/templates/research-frontend-append.md
    - .claude/templates/mini-apply-proposal.md
    - .claude/rules/templating-rule.md
  modified:
    - fullstack-project.yaml

key-decisions:
  - "HTML comment markers (<!-- FILL: section-name -->) for LLM fill-in sections -- invisible in rendered markdown, no HBS collision"
  - "Separate append template files (e.g., research-model-append.md) rather than subsection extraction from main templates"
  - "MANIFEST dict maps commands to prerequisites and outputs -- single source of truth for file lifecycle"

patterns-established:
  - "External template pattern: .claude/templates/*.md.hbs files with {placeholder} runtime substitution and <!-- FILL: --> markers"
  - "Unified CLI pattern: template_manager.py --command <cmd> with --create for scaffold, without for validate/probe"

requirements-completed: [LIFE-01, LIFE-02, LIFE-03, LIFE-05]

# Metrics
duration: 3min
completed: 2026-02-23
---

# Phase 20 Plan 01: File Lifecycle Manager Summary

**Unified template_manager.py with MANIFEST-driven validation/scaffold, 9 external templates with FILL markers, and templating-rule.md shared rule**

## Performance

- **Duration:** 3 min
- **Started:** 2026-02-23T10:02:14Z
- **Completed:** 2026-02-23T10:05:52Z
- **Tasks:** 2
- **Files modified:** 12

## Accomplishments
- Created template_manager.py.hbs with complete MANIFEST dict, argparse CLI, validate/probe_research/scaffold/load_template functions, and mini-apply registry integration
- Extracted 9 external templates from add_spec.py f-strings into separate .md.hbs files with FILL markers replacing bracketed placeholder text
- Created templating-rule.md.hbs shared rule documenting the HTML comment marker protocol
- Updated fullstack-project.yaml with 11 new registrations and removed validate_prerequisites.py entry

## Task Commits

Each task was committed atomically:

1. **Task 1: Create template_manager.py.hbs, external templates, and templating-rule.md.hbs** - `2a6b3bb` (feat)
2. **Task 2: Register new files and remove validate_prerequisites.py in fullstack-project.yaml** - `faf121e` (chore)

## Files Created/Modified
- `.claude/scripts/template_manager.py.hbs` - Unified file lifecycle CLI with MANIFEST, validate/probe/scaffold functions
- `.claude/templates/research-summary.md.hbs` - Research summary scaffold template with FILL markers
- `.claude/templates/research-model.md.hbs` - Model research scaffold template
- `.claude/templates/research-backend.md.hbs` - Backend research scaffold template
- `.claude/templates/research-frontend.md.hbs` - Frontend research scaffold template
- `.claude/templates/research-summary-append.md.hbs` - Research summary append section template
- `.claude/templates/research-model-append.md.hbs` - Model research append section template
- `.claude/templates/research-backend-append.md.hbs` - Backend research append section template
- `.claude/templates/research-frontend-append.md.hbs` - Frontend research append section template
- `.claude/templates/mini-apply-proposal.md.hbs` - Mini-apply proposal scaffold template
- `.claude/rules/templating-rule.md.hbs` - Shared rule documenting FILL marker protocol
- `fullstack-project.yaml` - Added 11 new registrations, removed validate_prerequisites.py entry

## Decisions Made
- Used HTML comment markers (`<!-- FILL: section-name -->`) for LLM fill-in sections -- invisible in rendered markdown, ignored by Handlebars, easily grepable
- Created separate append template files rather than extracting subsections from main templates -- keeps each file simple and script logic trivial
- MANIFEST dict serves as single source of truth for what files each command needs -- consistent with the approach from validate_prerequisites.py

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Foundation infrastructure complete: unified script, external templates, shared rule, and YAML registrations all in place
- Ready for command template migration in Plan 02 (update research.md.hbs, proposal.md.hbs, apply.md.hbs, archive.md.hbs, AGENTS.md.hbs to use template_manager.py)
- Ready for old script removal in Plan 03 (delete add_spec.py.hbs and scaffold_mini_apply.py.hbs)

---
*Phase: 20-file-lifecycle-manager*
*Completed: 2026-02-23*
