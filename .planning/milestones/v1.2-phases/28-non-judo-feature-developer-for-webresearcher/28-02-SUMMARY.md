---
phase: 28-non-judo-feature-developer-for-webresearcher
plan: 02
subsystem: judospec-pipeline
tags: [judo-external-developer, proposal-writer, backpropagator, yaml-registry, research-command]

# Dependency graph
requires:
  - phase: 28-non-judo-feature-developer-for-webresearcher
    provides: "judo-external-developer agent and guard templates (Plan 01)"
provides:
  - "Proposal-writer recognizes judo-external-developer as valid agent with gate rule"
  - "Backpropagator routes external/non-JUDO gaps to judo-external-developer"
  - "fullstack-project.yaml registers agent and guard templates for generation"
  - "Research command shows SDD alternative subtext on web domain options"
affects: [judospec-pipeline, proposal-writer, backpropagator, research-command]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Gate rule pattern: agent assignment gated by research/web/ file existence"
    - "SDD alternative subtext pattern: non-blocking suggestion in option descriptions"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs"

key-decisions:
  - "External developer gate rule: only assign when research/web/ files exist (autonomous, no user confirmation)"
  - "SDD alternative appears as subtext only at research time, not at proposal or apply time"
  - "Full dependency support: external developer tasks wire into T-VERIFY-MODEL like other code/test agents"

patterns-established:
  - "Gate rule: proposal-writer checks research/web/ existence before assigning judo-external-developer"
  - "SDD subtext: non-blocking alternative suggestion mentioning /opsx and /gsd in web domain option descriptions"

requirements-completed: [EXTDEV-04, EXTDEV-05]

# Metrics
duration: 3min
completed: 2026-03-05
---

# Phase 28 Plan 02: Pipeline Integration Summary

**judo-external-developer integrated into JUDOSPEC pipeline: proposal-writer agent roster with gate rule, backpropagator gap mapping, YAML template registry, and research command SDD alternative subtext**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-05T11:56:54Z
- **Completed:** 2026-03-05T12:00:19Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments
- Proposal-writer recognizes judo-external-developer as valid agent assignment with T-VERIFY-MODEL wiring and documented gate rule
- Backpropagator maps External/non-JUDO gaps to judo-external-developer in gap-type-to-agent table
- fullstack-project.yaml registers both the agent template and guard hook with conditionExpression
- Research command web domain options display SDD alternative subtext at Step 3.5 and Step 5b

## Task Commits

Each task was committed atomically:

1. **Task 1: Add judo-external-developer to proposal-writer and backpropagator** - `12f56f5` (feat)
2. **Task 2: Register agent and guard in YAML, add SDD subtext to research command** - `ac90315` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` - Added judo-external-developer to agent list, T-VERIFY-MODEL wiring, External Developer Tasks section with gate rule, and example comment
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs` - Added External/non-JUDO gaps row to gap-type-to-agent mapping table
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Registered judo-external-developer.md agent template and external_developer_guard.py guard hook
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` - Added SDD alternative subtext to web topic options in Step 3.5 and Step 5b

## Decisions Made
- External developer gate rule: proposal-writer only assigns judo-external-developer when research/web/ files exist (autonomous decision, no user confirmation at dispatch)
- SDD alternative subtext appears at research time only (Step 3.5 domain selection and Step 5b topic confirmation) -- by proposal time user has committed to JUDOSPEC pipeline
- Full T-VERIFY-MODEL dependency wiring for external developer tasks, same as backend/frontend/testing agents
- SDD subtext mentions /opsx and /gsd as alternatives with "spec-driven development" framing

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Pipeline integration complete: proposal-writer, backpropagator, YAML registry, and research command all know about judo-external-developer
- Plan 01 artifacts (agent template and guard hook) are assumed to exist; this plan wires them into the pipeline
- External developer is now fully discoverable by the JUDOSPEC pipeline

## Self-Check: PASSED

All 4 modified files verified present. Both task commits (12f56f5, ac90315) confirmed in git log.

---
*Phase: 28-non-judo-feature-developer-for-webresearcher*
*Completed: 2026-03-05*
