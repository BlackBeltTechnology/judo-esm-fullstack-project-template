---
phase: 04-apply-execution-engine
plan: 02
subsystem: orchestration
tags: [claude-code-tasks, model-finalize, T-FINALIZE, judo-model-designer, build-log-capture]

# Dependency graph
requires:
  - phase: 04-apply-execution-engine
    plan: 01
    provides: "apply.md.hbs with frontmatter, task protocol, wave execution engine (Steps 1-5), placeholder for Steps 6-10"
provides:
  - "Step 6: Model finalize sequence with T-FINALIZE sentinel detection"
  - "Conditional finalize: skip when no model tasks, execute 5-step CLI sequence when T-FINALIZE unblocks"
  - "Build log capture to judospec/changes/<id>/logs/build.log with truncated output"
  - "Cascade failure propagation from T-FINALIZE to all dependent code tasks"
affects: [04-03-verification, 04-04-backpropagation, 04-05-git-delegation]

# Tech tracking
tech-stack:
  added: []
  patterns: [sentinel-task-pattern, conditional-step-execution, build-log-redirection, cascade-failure-on-finalize]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Single model-designer spawn for entire 5-step finalize sequence (vs 5 separate spawns) -- more efficient, agent handles errors autonomously"
  - "Build output goes to log file only, with exit code + last 20 lines returned to orchestrator (prevents context overflow)"
  - "Cascade failure on finalize error marks all T-FINALIZE dependents (transitively) as failed"

patterns-established:
  - "Sentinel task pattern: T-FINALIZE is a special task ID that triggers conditional orchestrator behavior"
  - "Build log redirection: redirect stdout/stderr to file, return only summary to orchestrator"
  - "Conditional step execution: steps check has_finalize flag and skip entirely when not applicable"

# Metrics
duration: 2min
completed: 2026-02-10
---

# Phase 4 Plan 2: Model Finalize Sequence Summary

**T-FINALIZE sentinel task triggers conditional 5-step model finalize via judo-model-designer with build log capture and cascade failure propagation**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-10T15:39:39Z
- **Completed:** 2026-02-10T15:41:19Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Added Step 6 to apply.md.hbs: complete model finalize sequence triggered by T-FINALIZE sentinel task
- Conditional execution: step skips entirely when tasks.md has no T-FINALIZE task (has_finalize flag from Step 4)
- Single judo-model-designer spawn with 5-step CLI sequence (validate ESM, transform, validate derived, save, build)
- Build output redirected to logs/build.log with only exit code + last 20 lines returned via agent_result
- Cascade failure: T-FINALIZE failure marks all dependent code tasks as failed with descriptive reason
- Dual-write on success: TaskUpdate + tasks.md status update via Bash inline Python

## Task Commits

Each task was committed atomically:

1. **Task 1: Add Step 6 - Model finalize sequence with T-FINALIZE sentinel** - `8b78eef` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Added Step 6 model finalize section (~80 lines) replacing Steps 6-10 placeholder with Step 6 content + Steps 7-10 placeholder

## Decisions Made
- Single model-designer spawn for the full 5-step finalize sequence rather than 5 separate Task spawns -- more efficient and lets the agent handle error diagnosis within the sequence
- Build output must go to log file (not orchestrator context) to prevent context window overflow -- only exit code + last 20 lines returned
- Cascade failure marks all tasks with T-FINALIZE in their blockedBy chain (transitively, not just direct dependents)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs has placeholder comment `<!-- Steps 7-10 are defined in subsequent sections below -->` ready for plans 04-03 through 04-05
- Plan 04-03 (verification delegation) can append Step 7 directly after the Steps 7-10 placeholder
- Step 6 integrates with the wave loop from Step 5 (T-FINALIZE unblocking triggers finalize, completion unblocks code tasks)

## Self-Check: PASSED

All files exist, all commits verified.

---
*Phase: 04-apply-execution-engine*
*Completed: 2026-02-10*
