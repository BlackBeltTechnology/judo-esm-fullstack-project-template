---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
plan: 03
subsystem: judospec
tags: [discuss-command, design-qa, gap-markers, template-manager, proposal-writer]

# Dependency graph
requires:
  - phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
    provides: "Template scaffolding (22-01) and agent updates (22-02) for discuss command integration"
provides:
  - "New /judospec:discuss command with pre-proposal and post-proposal operating modes"
  - "discuss.md.hbs registered in fullstack-project.yaml"
affects: [22-05]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Two-mode command pattern: single command detects pipeline state and branches behavior"
    - "Proposal writer reuse: discuss dispatches same agent with mode-specific prompts"

key-files:
  created:
    - ".claude/commands/judospec/discuss.md.hbs"
  modified:
    - "fullstack-project.yaml"

key-decisions:
  - "discuss command uses template_manager.py --command proposal to detect post-proposal mode (proposal.md existence)"
  - "discuss command positioned after proposal in fullstack-project.yaml (logically extends proposal workflow)"

patterns-established:
  - "Two-mode orchestration: command checks file existence via template_manager to determine behavior path"
  - "Mode-specific Task prompts: same agent receives different MODE instructions for different output targets"

requirements-completed: [CORR-03]

# Metrics
duration: 2min
completed: 2026-02-24
---

# Phase 22 Plan 03: Discuss Command Summary

**New /judospec:discuss command with two-mode orchestration: pre-proposal design Q&A via scaffolded design.md, and post-proposal GAP marker resolution with tasks.md regeneration**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-24T13:32:40Z
- **Completed:** 2026-02-24T13:34:40Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Created discuss.md.hbs command template with complete orchestrator instructions for both operating modes
- Pre-proposal mode scaffolds design.md via template_manager then dispatches proposal writer for Q&A-only design decisions
- Post-proposal mode dispatches proposal writer to scan/fill GAP markers and regenerate tasks.md
- Registered discuss command in fullstack-project.yaml with shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create discuss.md.hbs command template** - `076958e` (feat)
2. **Task 2: Register discuss command in fullstack-project.yaml** - `2d7f7f8` (feat)

## Files Created/Modified
- `.claude/commands/judospec/discuss.md.hbs` - New discuss command with two-mode orchestration (pre-proposal Q&A, post-proposal gap resolution)
- `fullstack-project.yaml` - discuss.md.hbs registration with shouldGenerateAgentCli condition

## Decisions Made
- discuss command uses template_manager.py --command proposal to detect post-proposal mode by checking if proposal.md exists (reuses existing MANIFEST validation)
- discuss command positioned after proposal entry in fullstack-project.yaml since it logically extends the proposal workflow

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- discuss command ready for end-to-end testing alongside plans 04 (apply backpropagation-on-resume) and 05 (wiring/integration)
- Proposal writer agents (updated in 22-02) are fully equipped for discuss dispatches

## Self-Check: PASSED

- discuss.md.hbs verified present on disk
- Both task commits (076958e, 2d7f7f8) verified in git log
- 22-03-SUMMARY.md verified present on disk

---
*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Completed: 2026-02-24*
