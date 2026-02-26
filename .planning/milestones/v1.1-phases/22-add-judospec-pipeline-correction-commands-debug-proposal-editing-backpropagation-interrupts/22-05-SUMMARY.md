---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
plan: 05
subsystem: judospec
tags: [agents-md, routing, registry, proposal-scaffolding, requirements, roadmap]

# Dependency graph
requires:
  - phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
    plan: 03
    provides: "discuss.md.hbs command template for routing wiring"
  - phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
    plan: 04
    provides: "apply backpropagation-on-resume for CORR-04"
provides:
  - "AGENTS.md.hbs meta-agent routing for /judospec:discuss command"
  - "Registry NEXT_STEP_MAP with discuss phase entries"
  - "Proposal command scaffolding via template_manager.py --create"
  - "REQUIREMENTS.md with 6 CORR requirement definitions and traceability"
  - "ROADMAP.md Phase 22 with real goal, 5 plans, and progress table"
affects: []

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "DISCUSS scope signal pattern in meta-agent request routing"
    - "GAP marker state detection in state-aware recommendations"

key-files:
  created: []
  modified:
    - "AGENTS.md.hbs"
    - ".claude/scripts/judospec_registry.py.hbs"
    - ".claude/commands/judospec/proposal.md.hbs"
    - ".planning/REQUIREMENTS.md"
    - ".planning/ROADMAP.md"

key-decisions:
  - "discuss MANIFEST entry outputs only design.md to prevent overwriting existing proposal files in post-proposal mode"
  - "GAP markers use question text for meaningful Q&A resolution via discuss command"

patterns-established:
  - "Scope signal expansion: new command categories added to meta-agent Step 2 assessment and Step 3 routing"
  - "State-aware GAP detection: proposal state subdivided by GAP marker presence"

requirements-completed: [CORR-06]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 22 Plan 05: Wiring + Docs Summary

**AGENTS.md.hbs discuss routing with DISCUSS scope signals and GAP state detection, registry NEXT_STEP_MAP discuss entries, proposal scaffolding via template_manager.py, and CORR-01 through CORR-06 requirements with ROADMAP traceability**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T13:37:25Z
- **Completed:** 2026-02-24T13:39:25Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- Wired /judospec:discuss into AGENTS.md.hbs with command reference table entry, DISCUSS scope signals, routing path, and GAP marker state detection
- Extended registry NEXT_STEP_MAP with discuss phase entries (active/completed/error) positioned between proposal and apply
- Added Step 3b to proposal command for scaffolding output files via template_manager.py --create before dispatch
- Added 6 CORR requirements to REQUIREMENTS.md with definitions and traceability (68 total requirements)
- Completed ROADMAP.md Phase 22 with all 5 plans marked complete and progress table updated

## Task Commits

Each task was committed atomically:

1. **Task 1: Update AGENTS.md.hbs routing, registry NEXT_STEP_MAP, and proposal scaffolding** - `038c36b` (feat)
2. **Task 2: Update REQUIREMENTS.md and ROADMAP.md for Phase 22 traceability** - `f1ec1e8` (docs)

## Files Created/Modified
- `AGENTS.md.hbs` - Added /judospec:discuss to command reference, DISCUSS scope signals, routing path, and GAP marker state detection in recommendations
- `.claude/scripts/judospec_registry.py.hbs` - Added discuss phase entries (active/completed/error) to NEXT_STEP_MAP
- `.claude/commands/judospec/proposal.md.hbs` - Added Step 3b for scaffolding output files via template_manager.py --create
- `.planning/REQUIREMENTS.md` - Added CORR-01 through CORR-06 definitions and traceability entries, updated coverage to 68 total
- `.planning/ROADMAP.md` - Updated Phase 22 to 5/5 Complete with all plans marked [x]

## Decisions Made
None - followed plan as specified.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 22 is the final phase in the current roadmap
- All 5 plans complete: template scaffolding, agent updates, discuss command, apply backpropagation, wiring + docs
- Pipeline correction commands ready for consumer project testing

## Self-Check: PASSED

- 22-05-SUMMARY.md verified present on disk
- Both task commits (038c36b, f1ec1e8) verified in git log
- All 5 modified files verified present on disk

---
*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Completed: 2026-02-24*
