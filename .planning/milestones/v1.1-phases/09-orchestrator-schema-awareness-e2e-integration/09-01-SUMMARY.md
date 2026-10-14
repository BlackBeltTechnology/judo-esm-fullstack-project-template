---
phase: 09-orchestrator-schema-awareness-e2e-integration
plan: 01
subsystem: orchestration
tags: [xml-schema, agent-dispatch, e2e-testing, wave-progress, apply-command]

# Dependency graph
requires:
  - phase: 06-schema-foundation
    provides: "Agent ## Output Schema sections and format-agent-decision.py validator"
  - phase: 07-critical-blocker-agents
    provides: "Verifier gaps convention, backpropagator structured new_tasks"
  - phase: 08-pipeline-agent-schemas
    provides: "Per-agent XML fields (task_id, files_modified, components_affected, affected_models, etc.)"
provides:
  - "Schema-aware apply orchestrator with inline per-agent-type XML field parsing"
  - "E2E auto-detection with backend pre-flight gate in apply pipeline"
  - "Cumulative wave progress tracking display"
  - "Gaps-based verifier pass/fail detection"
  - "Structured backpropagator verdict/task parsing"
  - "Structured git-manager commit sub-element parsing"
affects: [09-02, 09-03, 10-meta-agent-tiers, 11-resume-cleanup]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Inline action-oriented field references at each dispatch step"
    - "Agents know their contract -- no output format instructions in dispatch prompts"
    - "Gaps presence/absence for verifier pass/fail detection"
    - "E2E auto-detection via frontend task/file heuristic with backend pre-flight gate"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Output format instructions removed from all dispatch prompts (agents use ## Output Schema)"
  - "Per-agent-type field extraction inline at each step (not in reference section)"
  - "Gaps presence/absence determines verifier pass/fail (not status text)"
  - "E2E auto-detected from frontend agent type or file path heuristic"
  - "Backend pre-flight (build+start) required before E2E dispatch"
  - "E2E failures route to backpropagation (not a hard gate)"
  - "Task Management Protocol renumbered to include E2E as item 7"

patterns-established:
  - "Inline field parsing: each dispatch step specifies exactly which XML fields to extract and what to do with them"
  - "Agent contract separation: dispatch prompts focus on task, agents own their output format"
  - "Cumulative wave progress: wave count, task progress, file counts displayed after each wave"
  - "E2E auto-detection: conditional step that runs only when frontend changes detected and no explicit E2E tasks exist"

# Metrics
duration: 5.2min
completed: 2026-02-13
---

# Phase 9 Plan 01: Apply Schema Awareness + E2E Integration Summary

**Schema-aware apply orchestrator with inline per-agent-type XML field parsing, cumulative wave progress tracking, and E2E auto-detection with backend pre-flight gate**

## Performance

- **Duration:** 5.2 min
- **Started:** 2026-02-13T11:01:33Z
- **Completed:** 2026-02-13T11:06:50Z
- **Tasks:** 2
- **Files modified:** 1

## Accomplishments
- Replaced all generic agent_result handling with inline, per-agent-type XML field parsing across Steps 5-10
- Removed output format instructions from all dispatch prompts (verifier, backpropagator, git-manager, model-designer, wave loop agents)
- Added cumulative wave progress display showing wave number, task progress, and file counts
- Added Step 5b for E2E auto-detection with frontend change heuristic and backend pre-flight gate
- Updated verifier handling to use gaps presence/absence for pass/fail (not status text)
- Updated backpropagator handling to parse verdict, task_count, and structured new_tasks with child elements
- Updated git-manager handling to parse commit sub-elements (hash, branch, files_committed, message)
- Added E2E orchestrator task to Task Management Protocol and E2E result line to completion summary

## Task Commits

Each task was committed atomically:

1. **Task 1: Make Steps 5-10 schema-aware with inline field parsing and wave progress** - `96328f1` (feat)
2. **Task 2: Add E2E auto-detection, backend pre-flight, and E2E dispatch to apply** - `296106a` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Schema-aware apply orchestrator with E2E integration

## Decisions Made
- Output format instructions removed from all dispatch prompts -- agents know their XML contract via ## Output Schema (satisfies CONTEXT.md decision)
- Gaps presence/absence used for verifier pass/fail detection (not status text) -- matches Phase 7 gap convention
- Backpropagator uses verdict/task_count/new_tasks structured XML with child elements -- matches Phase 8 schema
- E2E auto-detected via dual heuristic: `agent: judo-frontend-developer` tasks OR `application/frontend-react/` file paths
- Backend pre-flight gates E2E dispatch: skips build if T-FINALIZE passed, runs full build+start otherwise
- E2E failures create fix tasks via backpropagation (same loop as other failures, not a hard gate)
- Task Management Protocol renumbered: E2E becomes item 7, model finalize 8, verification 9, backpropagation 10, commit+summary 11

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Apply command is now fully schema-aware with inline field parsing for all agent types
- E2E testing is wired into the pipeline with auto-detection and backend pre-flight
- Ready for Plan 09-02 (research command domain tracking) and Plan 09-03 (proposal command summary display)
- All three commands can be updated independently (no cross-dependencies between 09-02 and 09-03)

## Self-Check: PASSED

- apply.md.hbs: FOUND
- 09-01-SUMMARY.md: FOUND
- Commit 96328f1 (Task 1): FOUND
- Commit 296106a (Task 2): FOUND

---
*Phase: 09-orchestrator-schema-awareness-e2e-integration*
*Completed: 2026-02-13*
