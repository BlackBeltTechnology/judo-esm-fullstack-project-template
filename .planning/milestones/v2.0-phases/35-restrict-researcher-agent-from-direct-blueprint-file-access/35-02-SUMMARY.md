---
phase: 35-restrict-researcher-agent-from-direct-blueprint-file-access
plan: 02
subsystem: security
tags: [guard-hooks, blueprint-cache, access-control, python, handlebars]

# Dependency graph
requires:
  - phase: 29-catalog-script-infrastructure
    provides: query-catalog.py CLI tool and .blueprint-cache structure
  - phase: 32-developer-agent-enhancement
    provides: validate_catalog_command functions in developer guards (now replaced)
  - phase: 33-verifier-backpropagator-summary
    provides: validate_query_catalog_command in verifier guard (now replaced)
provides:
  - check_blueprint_cache_access shared function in guard_common.py blocking all agents from direct .blueprint-cache/ file access
  - check_catalog_bash_access shared parameterized function for per-agent query-catalog.py validation
  - Uniform blueprint access enforcement across all 15 per-agent guards
affects: [35-03-agent-definition-updates]

# Tech tracking
tech-stack:
  added: []
  patterns: [shared parameterized guard functions, zero-direct-file-access model]

key-files:
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model_designer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_developer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_developer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/external_developer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/proposal_writer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backpropagator_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model_researcher_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_researcher_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/integration_testing_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/e2e_testing_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/archiver_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/summarizer_guard.py.hbs

key-decisions:
  - "Shared check_blueprint_cache_access blocks Read/Grep/Glob using simple substring check on .blueprint-cache/ after backslash normalization"
  - "Shared check_catalog_bash_access uses allowed_layers parameter to enforce both list and get restrictions in one function"
  - "list command with non-empty allowed_layers requires --type best-practice --domain constraint; empty allowed_layers allows bare list (searcher)"
  - "Blueprint cache check placed FIRST in every guard main() -- before any allow_response() for Glob/Read/Grep"
  - "Archiver and summarizer guards need blueprint cache blocking because their judospec/ .md Read allow would match judospec/.blueprint-cache/ paths"

patterns-established:
  - "Shared parameterized guard functions: guard_common.py provides functions that accept per-agent policy parameters, each guard calls with its specific access tier"
  - "Blueprint cache check ordering: check_blueprint_cache_access must always run before any allow_response() for file-reading tools"

requirements-completed: [ACCESS-03, ACCESS-04, ACCESS-05]

# Metrics
duration: 7min
completed: 2026-03-11
---

# Phase 35 Plan 02: Guard Hook Blueprint Access Control Summary

**Two shared functions in guard_common.py enforce zero-direct-file-access model across all 15 per-agent guards, replacing 4 duplicated validation functions with parameterized per-agent access tiers**

## Performance

- **Duration:** 7 min
- **Started:** 2026-03-11T11:23:33Z
- **Completed:** 2026-03-11T11:31:05Z
- **Tasks:** 2
- **Files modified:** 16

## Accomplishments
- Added check_blueprint_cache_access to guard_common.py blocking Read/Grep/Glob of .blueprint-cache/ paths across all agents
- Added check_catalog_bash_access to guard_common.py providing parameterized query-catalog.py validation per agent access tier
- Removed duplicated validate_catalog_command from model_designer, backend_developer, frontend_developer guards (DRY consolidation)
- Removed validate_query_catalog_command from verifier guard
- Rewrote blueprint_searcher_guard to use shared functions (removed direct BLUEPRINT.md Read/Grep)
- Closed archiver/summarizer gap where judospec/ .md Read allow would have matched .blueprint-cache/ paths

## Task Commits

Each task was committed atomically:

1. **Task 1: Add shared blueprint access functions to guard_common.py.hbs** - `02b0f12` (feat)
2. **Task 2: Update all 15 guard hooks to use shared functions** - `745d99a` (feat)

## Files Created/Modified
- `guard_common.py.hbs` - Added check_blueprint_cache_access and check_catalog_bash_access shared functions
- `blueprint_searcher_guard.py.hbs` - Major rewrite: list/describe/search only via shared functions, no direct file reads
- `model_designer_guard.py.hbs` - Replaced local validate_catalog_command with shared function (get+list, model layer)
- `backend_developer_guard.py.hbs` - Replaced local validate_catalog_command with shared function (get+list, backend layer)
- `frontend_developer_guard.py.hbs` - Replaced local validate_catalog_command with shared function (get+list, frontend layer)
- `external_developer_guard.py.hbs` - Added catalog access (get+list, backend+frontend layers) before python3 whitelist
- `verifier_guard.py.hbs` - Replaced validate_query_catalog_command with shared function (get only, all layers)
- `proposal_writer_guard.py.hbs` - Replaced inline validation with shared function (get only, all layers)
- `backpropagator_guard.py.hbs` - Added blueprint cache check (zero catalog access, no Bash tool)
- `model_researcher_guard.py.hbs` - Added zero-access catalog blocking and blueprint cache check
- `backend_researcher_guard.py.hbs` - Added zero-access catalog blocking and blueprint cache check
- `frontend_researcher_guard.py.hbs` - Added zero-access catalog blocking and blueprint cache check
- `integration_testing_guard.py.hbs` - Added zero-access catalog blocking and blueprint cache check
- `e2e_testing_guard.py.hbs` - Added zero-access catalog blocking and blueprint cache check
- `archiver_guard.py.hbs` - Added blueprint cache check before judospec/ Read validation and zero-access catalog blocking
- `summarizer_guard.py.hbs` - Added blueprint cache check before judospec/ Read validation and zero-access catalog blocking

## Decisions Made
- Blueprint cache check uses simple `.blueprint-cache/` substring match after backslash normalization (no regex needed)
- check_catalog_bash_access differentiates searcher (bare list allowed) from developers (list requires --type best-practice --domain) via allowed_layers emptiness
- External developer catalog check placed after check_bash_model_access but before JUDO blocklist to intercept before generic python3 whitelist allow
- Backpropagator gets only check_blueprint_cache_access (no Bash tool, no check_catalog_bash_access call needed in main)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All guards now enforce zero-direct-file-access for .blueprint-cache/
- Plan 03 (agent definition updates) can proceed to update searcher agent definition and external developer agent definition
- Template build passes (mvn clean install verified)

## Self-Check: PASSED

All 16 modified files verified present on disk. Both task commits (02b0f12, 745d99a) verified in git history.

---
*Phase: 35-restrict-researcher-agent-from-direct-blueprint-file-access*
*Completed: 2026-03-11*
