---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
plan: 02
subsystem: judospec
tags: [proposal-writer, backpropagator, gap-markers, design-md, agent-instructions]

# Dependency graph
requires:
  - phase: 14-serial-model-designer-enforcement-with-verifier-owned-build-validation-workflow
    provides: "Backpropagator agent with append-only verification gap fix protocol"
provides:
  - "Proposal writer with GAP marker protocol and design.md awareness"
  - "Proposal writer guard allowing design.md writes"
  - "Context injection with design.md in pipeline order"
  - "Backpropagator with Mode 1 (verification fixes) and Mode 2 (issue correction) operating modes"
affects: [22-03, 22-04, 22-05]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "GAP marker protocol: inline HTML comments for unresolved decisions"
    - "Dual operating modes: append-only vs read-then-rewrite based on dispatch context"

key-files:
  created: []
  modified:
    - ".claude/agents/judo-proposal-writer.md.hbs"
    - ".claude/hooks/judospec/guards/proposal_writer_guard.py.hbs"
    - ".claude/hooks/judospec/context/inject_change_context.py.hbs"
    - ".claude/agents/judo-change-backpropagator.md.hbs"

key-decisions:
  - "GAP markers use HTML comment format for invisible rendering in markdown"
  - "Backpropagator Mode 2 preserves completed tasks verbatim while enabling rewrite of pending tasks"

patterns-established:
  - "GAP marker protocol: <!-- GAP: question --> inline where decision would go"
  - "Mode-based agent behavior: same agent switches behavior based on orchestrator dispatch context"

requirements-completed: [CORR-02, CORR-05]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 22 Plan 02: Agent Updates Summary

**Proposal writer with inline GAP marker protocol and design.md awareness; backpropagator with dual operating modes for verification fixes and issue correction**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T13:26:48Z
- **Completed:** 2026-02-24T13:29:09Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments
- Added GAP marker protocol to proposal writer enforcing "never assume" behavior with inline HTML comment markers
- Enabled design.md as a write target in proposal writer guard, context injection, and output files
- Enhanced backpropagator with Mode 1 (append-only verification fixes) and Mode 2 (insert + rewrite issue correction)

## Task Commits

Each task was committed atomically:

1. **Task 1: Update proposal writer with GAP marker protocol and design.md awareness** - `7e96d0a` (feat)
2. **Task 2: Enhance backpropagator with insert + rewrite power for pending tasks** - `7d66358` (feat)

## Files Created/Modified
- `.claude/agents/judo-proposal-writer.md.hbs` - Added @templating-rule.md reference, Gap Marker Protocol section, design.md in Output Files
- `.claude/hooks/judospec/guards/proposal_writer_guard.py.hbs` - Added design.md to ALLOWED_SUFFIXES and GUIDANCE
- `.claude/hooks/judospec/context/inject_change_context.py.hbs` - Added design.md to CONTEXT_FILES in pipeline order
- `.claude/agents/judo-change-backpropagator.md.hbs` - Added Operating Modes section with Mode 1/Mode 2, updated Constraints

## Decisions Made
- GAP markers use HTML comment format (`<!-- GAP: question -->`) so they are invisible in rendered markdown but discoverable by `/judospec:discuss`
- Backpropagator Mode 2 uses read-then-rewrite pattern for tasks.md while always preserving completed task entries verbatim

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Agent-level changes complete, ready for command-level changes in plans 03 and 04
- Proposal writer and backpropagator agents are now equipped for the discuss and debug command flows

## Self-Check: PASSED

All 4 modified files verified present. Both task commits (7e96d0a, 7d66358) verified in git log.

---
*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Completed: 2026-02-24*
