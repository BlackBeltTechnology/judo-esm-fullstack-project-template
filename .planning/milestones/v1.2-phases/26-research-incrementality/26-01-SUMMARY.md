---
phase: 26-research-incrementality
plan: 01
subsystem: tooling
tags: [python, research, delta, validation, handlebars]

requires:
  - phase: 25-web-researcher
    provides: Web researcher agent and scaffold templates to add Files Analyzed section to
provides:
  - "## Files Analyzed section in all 4 researcher agent templates (model, backend, frontend, web)"
  - "## Files Analyzed placeholder in all 8 scaffold templates (replace + append for each domain)"
  - "Warn-only validation for Files Analyzed in researcher_validator.py"
  - "research_delta.py -- per-domain delta computation script combining registry + git sources"
  - "YAML registration for research_delta.py"
affects: [26-02, research-command, incremental-research]

tech-stack:
  added: [research_delta.py]
  patterns: [optional-section-validation, dual-source-delta-computation]

key-files:
  created:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/research_delta.py.hbs"
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-web-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-model.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-backend.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-frontend.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-web.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-model-append.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-backend-append.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-frontend-append.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-web-append.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/researcher_validator.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"

key-decisions:
  - "Files Analyzed uses ## heading in replace templates, ### heading in append templates (one level deeper since append sections are sub-sections within ## Research Run)"
  - "Optional section validation uses exit 0 with stderr warnings (truly warn-only, no agent retry) -- separate code path from required section validation which uses exit 2"
  - "Delta script uses prefix-based domain classification (model/, application/, frontend/src/) matching Step 5 detection patterns in research.md.hbs"
  - "Delta combines registry files_touched (absolute paths normalized to project-relative) with git log --since (committed) and git diff --name-only HEAD (uncommitted)"

patterns-established:
  - "Optional section validation: OPTIONAL_SECTIONS list + check_optional_sections() returning warnings, exit 0 with stderr"
  - "Dual-source delta: registry.db files_touched + git log/diff for comprehensive change detection"

requirements-completed: [RSCH-01, RSCH-05]

duration: 8min
completed: 2026-03-03
---

# Plan 26-01: Files Analyzed Section + Delta Script Summary

**Added ## Files Analyzed output tracking to all 4 researcher agents and 8 scaffold templates, warn-only validator check, and research_delta.py for per-domain file change detection**

## Performance

- **Duration:** 8 min
- **Started:** 2026-03-03
- **Completed:** 2026-03-03
- **Tasks:** 2
- **Files modified:** 15

## Accomplishments
- All 4 researcher agent templates (model, backend, frontend, web) document the ## Files Analyzed output section with format examples and instructions
- All 8 scaffold templates (4 replace + 4 append) include Files Analyzed placeholder sections at the correct heading level
- Researcher validator warns (exit 0 + stderr) when optional Files Analyzed section is missing, without affecting required section validation (exit 2)
- research_delta.py.hbs computes per-domain deltas combining registry files_touched and git log/diff, outputting structured JSON
- research_delta.py registered in fullstack-project.yaml with rwxrwx--- permissions and shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Add Files Analyzed section to all researcher agent templates and scaffold templates** - `5b80e83` (feat)
2. **Task 2: Create research_delta.py.hbs and register in fullstack-project.yaml** - `8231b50` (feat)

## Files Created/Modified
- `.claude/scripts/research_delta.py.hbs` - Delta computation script (new)
- `.claude/agents/judo-model-researcher.md.hbs` - Added Files Analyzed to output format
- `.claude/agents/judo-backend-researcher.md.hbs` - Added Files Analyzed to output format
- `.claude/agents/judo-frontend-researcher.md.hbs` - Added Files Analyzed to output format
- `.claude/agents/judo-web-researcher.md.hbs` - Added Files Analyzed to output format (URLs)
- `.claude/templates/research-model.md.hbs` - Added ## Files Analyzed placeholder
- `.claude/templates/research-backend.md.hbs` - Added ## Files Analyzed placeholder
- `.claude/templates/research-frontend.md.hbs` - Added ## Files Analyzed placeholder
- `.claude/templates/research-web.md.hbs` - Added ## Files Analyzed placeholder
- `.claude/templates/research-model-append.md.hbs` - Added ### Files Analyzed placeholder
- `.claude/templates/research-backend-append.md.hbs` - Added ### Files Analyzed placeholder
- `.claude/templates/research-frontend-append.md.hbs` - Added ### Files Analyzed placeholder
- `.claude/templates/research-web-append.md.hbs` - Added ### Files Analyzed placeholder
- `.claude/hooks/judospec/validators/researcher_validator.py.hbs` - Added warn-only optional section check
- `fullstack-project.yaml` - Registered research_delta.py

## Decisions Made
- Used exit 0 (not exit 2) for optional section warnings -- truly warn-only, no retry pressure on agents
- Append templates use ### heading (one level deeper) since they are sub-sections within ## Research Run
- Domain classification uses simple prefix matching rather than full glob evaluation for speed and simplicity

## Deviations from Plan

None - plan executed exactly as written

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Plan 02 can now use research_delta.py for domain selection and delta-aware dispatch
- Files Analyzed sections in researcher output provide the baseline for future delta comparisons

---
*Phase: 26-research-incrementality*
*Completed: 2026-03-03*
