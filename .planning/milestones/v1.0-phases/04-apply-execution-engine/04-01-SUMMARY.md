---
phase: 04-apply-execution-engine
plan: 01
subsystem: orchestration
tags: [claude-code-tasks, wave-execution, dependency-graph, handlebars-template]

# Dependency graph
requires:
  - phase: 03-proposal-command
    provides: "proposal.md.hbs orchestrator pattern, tasks.md format"
  - phase: 02-agent-creation
    provides: "All domain agents (model-designer, backend-developer, frontend-developer, integration-testing, verifier, backpropagator, git-manager)"
provides:
  - "apply.md.hbs with frontmatter, task protocol, and wave execution engine (steps 1-5)"
  - "Context injection of tasks.md into subagent prompts (APPLY-07)"
affects: [04-02-model-finalize, 04-03-verification, 04-04-backpropagation, 04-05-git-delegation]

# Tech tracking
tech-stack:
  added: []
  patterns: [wave-execution-loop, task-id-mapping, cascade-failure, deadlock-detection, dual-write-task-status]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs"

key-decisions:
  - "Tasks 1+2 committed together since apply.md.hbs is a single cohesive template (frontmatter + protocol + steps cannot be separated)"
  - "10-task Task Management Protocol covers full apply lifecycle including conditional steps (model finalize, verification, backpropagation)"
  - "Wave loop uses stale_count deadlock detection (3 consecutive identical snapshots) matching research pattern"
  - "Dual-write uses Bash inline Python (Option B from research) for tasks.md status updates within orchestrator sandbox"
  - "Cascade failure marks transitive dependents as failed, not just direct dependents"

patterns-established:
  - "Apply orchestrator sandbox: identical frontmatter pattern to research/proposal commands (disable-model-invocation + PreToolUse Task hook)"
  - "Task ID mapping table: tasks.md T-ids -> Claude Code session-scoped IDs, used for blockedBy translation"
  - "Wave execution loop: poll TaskList, dispatch unblocked tasks up to max_concurrent, handle success/failure per task"

# Metrics
duration: 3min
completed: 2026-02-10
---

# Phase 4 Plan 1: Wave Execution Engine Summary

**Apply command template with orchestrator frontmatter, 10-task protocol, and wave execution engine (Steps 1-5) covering argument parsing, change resolution, settings loading, tasks.md parsing with ID mapping, and agent dispatch loop with cascade failure and deadlock detection**

## Performance

- **Duration:** 3 min
- **Started:** 2026-02-10T15:33:41Z
- **Completed:** 2026-02-10T15:37:05Z
- **Tasks:** 3
- **Files modified:** 2

## Accomplishments
- Updated apply.md.hbs from 17-line frontmatter-only stub to 363-line orchestrator command with frontmatter, task protocol, usage docs, and Steps 1-5
- Added PreToolUse Task hook and disable-model-invocation to apply command frontmatter (matching research/proposal pattern)
- Implemented wave execution loop with agent dispatch, dual-write status tracking, cascade failure propagation, and deadlock detection
- Added tasks.md to inject-change-context.py CONTEXT_FILES so subagents receive task plan context (APPLY-07)

## Task Commits

Each task was committed atomically:

1. **Task 1+2: Frontmatter + Task Protocol + Steps 1-5** - `6575c1d` (feat)
2. **Task 3: Add tasks.md to context injection CONTEXT_FILES** - `f21d05c` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Full apply command template with frontmatter, 10-task protocol, usage docs, and Steps 1-5 (argument parsing, change resolution, settings loading, tasks.md parsing with ID mapping/blockedBy wiring, wave execution loop)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs` - Added "tasks.md" to CONTEXT_FILES list after "proposal.md"

## Decisions Made
- Combined Tasks 1 and 2 into a single commit since the template file is one cohesive document -- frontmatter, protocol, and orchestrator steps are inseparable
- Used 10 tasks in the Task Management Protocol (vs 5 for proposal, 8 for research) to cover the full apply lifecycle including conditional steps
- Adopted Bash inline Python for dual-write task status updates (research Option B), consistent with existing orchestrator sandbox constraints
- Added `supervision_level` documentation alongside `max_concurrent` and `max_iterations` in the Settings-Driven Limits section

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs has placeholder comment `<!-- Steps 6-10 are defined in subsequent sections below -->` ready for plans 04-02 through 04-05
- Plan 04-02 (model finalize sequence) can append Step 6 directly after the placeholder
- All existing hooks (register_change.py, phase-complete.py) are preserved in frontmatter

## Self-Check: PASSED

All files exist, all commits verified.

---
*Phase: 04-apply-execution-engine*
*Completed: 2026-02-10*
