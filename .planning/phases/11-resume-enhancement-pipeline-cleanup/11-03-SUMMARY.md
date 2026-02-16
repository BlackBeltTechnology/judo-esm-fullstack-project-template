---
phase: 11-resume-enhancement-pipeline-cleanup
plan: 03
subsystem: meta-agent
tags: [agents-md, routing, dashboard, mini-apply, registry, requirements]

# Dependency graph
requires:
  - phase: 11-resume-enhancement-pipeline-cleanup
    plan: 01
    provides: judospec_registry.py status subcommand, display_status_dashboard()
provides:
  - AGENTS.md STATUS routing directly to dashboard script (no command invocation)
  - Mini-apply registry tracking (upsert on start, update on complete)
  - REQUIREMENTS.md CLEAN-01/02/03 deferred to Phase 12 with traceability
affects: [12-resume-enhancement, AGENTS.md.hbs, mini-apply-workflow]

# Tech tracking
tech-stack:
  added: []
  patterns: [inline Python registry calls from AGENTS.md mini-apply, STATUS-direct-to-script routing]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
    - .planning/REQUIREMENTS.md

key-decisions:
  - "STATUS queries route directly to judospec_registry.py status script, bypassing command invocation"
  - "Mini-apply uses deterministic session UUID pattern mini-apply-<slug> (task progress shows N/A)"
  - "CLEAN-01/02/03 deferred to Phase 12 in both requirements list and traceability table"

patterns-established:
  - "Direct script invocation from AGENTS.md routing for read-only queries"
  - "Inline Python registry calls for mini-apply lifecycle tracking"

# Metrics
duration: 1.9min
completed: 2026-02-16
---

# Phase 11 Plan 03: AGENTS.md Routing and Mini-Apply Registry Tracking Summary

**STATUS queries route to dashboard script directly, mini-apply tracks lifecycle in registry via upsert_change/update calls, REQUIREMENTS.md reflects narrowed Phase 11 scope**

## Performance

- **Duration:** 1.9 min
- **Started:** 2026-02-16T13:08:34Z
- **Completed:** 2026-02-16T13:10:30Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Split STATUS/RESEARCH signals into distinct routing categories with separate handling in AGENTS.md.hbs
- STATUS queries now invoke `judospec_registry.py status` directly and display output without any command invocation
- Mini-apply Step 1 registers quick changes in the registry with `upsert_change` using `mini-apply` state and deterministic `mini-apply-<slug>` session UUID
- Mini-apply Step 7 updates registry to `mini-apply-complete` on successful completion
- REQUIREMENTS.md CLEAN-01/02/03 marked as deferred to Phase 12 in both requirements list and traceability table

## Task Commits

Each task was committed atomically:

1. **Task 1: Update AGENTS.md.hbs with STATUS routing and mini-apply registry tracking** - `e0efab2` (feat)
2. **Task 2: Update REQUIREMENTS.md for narrowed Phase 11 scope** - `234bffb` (docs)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` - Split STATUS/RESEARCH routing, added dashboard script invocation, added mini-apply registry registration and completion calls
- `.planning/REQUIREMENTS.md` - Marked CLEAN-01/02/03 as deferred to Phase 12, updated traceability table mappings

## Decisions Made
- STATUS queries route directly to `judospec_registry.py status` script -- no command invocation needed, just run script and display output
- Mini-apply uses deterministic `mini-apply-<slug>` session UUID pattern -- since mini-apply runs inline without a separate session, task progress will show "N/A" on the dashboard
- CLEAN-01/02/03 deferred to Phase 12 -- ROADMAP.md already reflected this, only REQUIREMENTS.md needed updating

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 11 is now complete (all 3 plans executed)
- AGENTS.md.hbs fully integrated with dashboard and mini-apply registry
- Status dashboard accessible from both `/judospec:resume` and direct AGENTS.md STATUS routing
- Phase 12 (allowed-tools migration + CLEAN-01/02/03) can proceed independently

## Self-Check: PASSED

- FOUND: AGENTS.md.hbs
- FOUND: REQUIREMENTS.md
- FOUND: 11-03-SUMMARY.md
- FOUND: commit e0efab2 (Task 1)
- FOUND: commit 234bffb (Task 2)

---
*Phase: 11-resume-enhancement-pipeline-cleanup*
*Completed: 2026-02-16*
