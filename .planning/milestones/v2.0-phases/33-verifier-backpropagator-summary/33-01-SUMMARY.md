---
phase: 33-verifier-backpropagator-summary
plan: "01"
subsystem: agents
tags: [blueprint, verifier, backpropagator, query-catalog, guard-hook, verification]

# Dependency graph
requires:
  - phase: 32-developer-agent-enhancement
    provides: "Developer agent guards with query-catalog.py get whitelist (model/backend/frontend layers)"
  - phase: 30-blueprint-searcher-agent
    provides: "query-catalog.py script and .blueprint-cache structure; blueprint-searcher guard pattern"
provides:
  - "verifier_guard.py.hbs with validate_query_catalog_command() allowing get --layer, blocking list"
  - "judo-verifier.md.hbs with ## Blueprint Verification 5-step workflow and 5-column verification.md table"
  - "judo-change-backpropagator.md.hbs with Blueprint-Aware Fix Tasks subsection and re-read instruction format"
affects:
  - "judo-verifier agent consumers: blueprint ID (domain) format in verification.md"
  - "judo-change-backpropagator agent consumers: must parse 5-column table and blueprint-aware subject lines"

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Verifier guard inverts blueprint-searcher pattern: get allowed (specific ID lookup), list blocked"
    - "Blueprint column in verification.md uses 'blueprint-id (domain1,domain2)' format for traceability"
    - "Backpropagator embeds full query-catalog.py get command in fix task subject for developer re-read"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier_guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs"

key-decisions:
  - "Verifier guard allows query-catalog.py get with --layer (all three domains), blocks list -- verifier queries specific IDs from tasks.md blueprints: field, not the full catalog"
  - "Blueprint column in verification.md uses 'blueprint-id (domain1,domain2)' format; N/A for non-blueprint checks"
  - "Backpropagator fix task subject embeds full query-catalog.py get --layer command so developer agent knows exactly what to re-read"
  - "Blueprint-aware fix tasks are an ADDITIONAL variant -- standard non-blueprint fix tasks unchanged"

patterns-established:
  - "validate_query_catalog_command() pattern: guards inverting searcher's list/get access model"
  - "5-column verification.md table: Requirement | Scenario | Blueprint | Status | Evidence"
  - "Blueprint-aware fix task subject: 'Fix: <description>. Re-read via: python3 ... query-catalog.py ... get <id> --layer <domain>'"

requirements-completed: [VER-01, VER-02, VER-03, VER-04]

# Metrics
duration: 15min
completed: 2026-03-10
---

# Phase 33 Plan 01: Verifier, Backpropagator & Summary Summary

**Blueprint catalog wired into verifier guard (get whitelist), verifier agent (5-step workflow + 5-column table), and backpropagator (blueprint-aware fix tasks with query-catalog.py re-read instruction)**

## Performance

- **Duration:** ~15 min
- **Started:** 2026-03-10T13:35:00Z
- **Completed:** 2026-03-10T13:50:14Z
- **Tasks:** 3
- **Files modified:** 3

## Accomplishments
- Verifier guard now allows `query-catalog.py get <id> --layer model/backend/frontend` and blocks `list` and missing flags via `validate_query_catalog_command()`
- Verifier agent has a clear 5-step blueprint verification workflow (extract IDs, query layers, verify detection, multi-domain check, report) with updated 5-column verification.md table format
- Backpropagator agent parses Blueprint column and creates fix tasks with embedded `python3 ... query-catalog.py get <id> --layer <domain>` re-read commands in subject lines

## Task Commits

Each task was committed atomically:

1. **Task 1: Add query-catalog.py get whitelist to verifier guard** - `a9bd7f0` (feat)
2. **Task 2: Add Blueprint Verification section and Blueprint column to verifier agent** - `e441b74` (feat)
3. **Task 3: Add blueprint-aware fix task format to backpropagator agent** - `f39b3e9` (feat)

**Plan metadata:** (docs: complete plan) - to be created

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier_guard.py.hbs` - Added `ALLOWED_CATALOG_LAYERS` constant, `validate_query_catalog_command()` function, and catalog check insertion in `validate_bash_command()`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` - Added `## Blueprint Verification` section with 5-step workflow, updated 4-column table to 5-column (added Blueprint column), added query-catalog.py to CLI Quick Reference
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs` - Added `### Blueprint-Aware Fix Tasks` subsection with 5-column table parsing, blueprint-aware fix task YAML format, and domain-to-agent mapping note

## Decisions Made

- Verifier guard inverts blueprint-searcher access model: `get` allowed (verifier needs specific blueprints by ID from tasks.md), `list` blocked (verifier doesn't need the full catalog). Pattern mirrors Phase 32 developer guards.
- Blueprint column in verification.md uses `"blueprint-id (domain1,domain2)"` format -- compact but parseable. `N/A` for non-blueprint checks maintains backward compatibility.
- Fix task subject embeds the full `query-catalog.py get --layer <domain>` command rather than just the blueprint ID -- this gives the developer agent an actionable re-read command without needing to construct it from parts.
- Blueprint-aware fix tasks are an additional variant (not a replacement). Existing standard fix task formats (Model Verification Failure, Acceptance Verification Failure) remain unchanged.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 33 (Verifier, Backpropagator & Summary) is now complete with this plan
- All four requirements (VER-01 through VER-04) satisfied
- v2.0 Domain Intelligence milestone is complete: all phases (29-33) have been executed
- The complete blueprint pipeline is wired: catalog fetch (29) -> searcher (30) -> proposal-writer (31) -> developer agents (32) -> verifier + backpropagator (33)

---
*Phase: 33-verifier-backpropagator-summary*
*Completed: 2026-03-10*
