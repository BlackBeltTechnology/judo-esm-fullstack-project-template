---
phase: 04-apply-execution-engine
plan: 03
subsystem: orchestration
tags: [verification, supervision-levels, judo-verifier, AskUserQuestion, skip-verify, user-check]

# Dependency graph
requires:
  - phase: 04-apply-execution-engine
    plan: 02
    provides: "apply.md.hbs with Steps 1-6 (wave execution + model finalize), placeholder for Steps 7-10"
provides:
  - "Step 7: Verification delegation with supervision-level-controlled flow"
  - "Flag priority chain: --skip-verify > supervision_level 3 > level 2 > level 0-1"
  - "Verifier spawn via Task with output destination for verification.md"
  - "Result routing: pass -> Step 9 (skip backprop), fail -> Step 8 (backprop)"
affects: [04-04-backpropagation, 04-05-git-delegation]

# Tech tracking
tech-stack:
  added: []
  patterns: [supervision-level-priority-chain, conditional-verification, verifier-delegation]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Flag priority order: --skip-verify takes highest priority (skips entirely), then supervision_level 3 (manual review), then level 2 (ask user), then level 0-1 (auto-run)"
  - "Partial verification: run verifier even if some tasks failed -- partial results are better than none"
  - "Level 1 displays gap summary to user before proceeding to backpropagation; level 0 proceeds silently"

patterns-established:
  - "Supervision level priority chain: flags override settings, higher levels override lower"
  - "Conditional step execution with multiple exit paths based on supervision configuration"
  - "AskUserQuestion for level 2 interactive confirmation before spawning agents"

# Metrics
duration: 1min
completed: 2026-02-10
---

# Phase 4 Plan 3: Verification Delegation Summary

**Supervision-level-controlled verification delegation via judo-verifier with --skip-verify/--user-check flag priority and pass/fail result routing**

## Performance

- **Duration:** 1 min
- **Started:** 2026-02-10T18:14:27Z
- **Completed:** 2026-02-10T18:15:32Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Added Step 7 to apply.md.hbs: complete verification delegation section (~90 lines)
- Four-level supervision check priority: --skip-verify flag > level 3/--user-check > level 2 (AskUserQuestion) > level 0-1 (auto)
- Verifier spawned via Task with output destination for judospec/changes/<change-id>/verification.md
- Context injection hook automatically provides proposal.md and tasks.md to verifier
- Result parsing: pass skips backpropagation (Step 9), fail routes to backpropagation (Step 8)
- Level-specific fail behavior: level 1 displays gap summary to user, level 0 proceeds silently

## Task Commits

Each task was committed atomically:

1. **Task 1: Add Step 7 - Verification delegation with supervision levels** - `415965b` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Added Step 7 verification section replacing Steps 7-10 placeholder with Step 7 content + Steps 8-10 placeholder

## Decisions Made
- Flag priority order: --skip-verify (highest, skip entirely) > supervision_level 3 (skip auto-verify, manual review) > level 2 (ask user) > level 0-1 (auto-run)
- Partial verification: verifier runs even when some tasks failed, since partial verification is better than none
- Level 1 behavior: display gap summary to user before proceeding to backpropagation (unlike level 0 which proceeds silently)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- apply.md.hbs has placeholder comment `<!-- Steps 8-10 are defined in subsequent sections below -->` ready for plans 04-04 and 04-05
- Plan 04-04 (backpropagation retry) can append Step 8 directly after the Steps 8-10 placeholder
- Step 7 result routing stores gaps array for Step 8 consumption

---
*Phase: 04-apply-execution-engine*
*Completed: 2026-02-10*
