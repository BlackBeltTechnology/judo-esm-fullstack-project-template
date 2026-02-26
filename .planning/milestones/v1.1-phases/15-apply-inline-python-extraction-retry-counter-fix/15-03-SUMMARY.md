---
phase: 15-apply-inline-python-extraction-retry-counter-fix
plan: 03
subsystem: orchestrator, protocol
tags: [inline-python, hook-integration, retry-counter, denial-handler, apply-command]

# Dependency graph
requires:
  - phase: 15-apply-inline-python-extraction-retry-counter-fix
    plan: 01
    provides: "Registry retry counter functions (get/increment/reset) and Hook Denial Protocol XML format"
  - phase: 15-apply-inline-python-extraction-retry-counter-fix
    plan: 02
    provides: "PreToolUse:Skill reset hook and rewritten verify-retry-limit.py with atomic increment+check and XML denial"
provides:
  - "Clean apply.md.hbs with zero inline Python and hook-driven retry management"
  - "PreToolUse:Skill hook registered in apply.md.hbs frontmatter for automatic counter reset"
  - "Generic orchestrator denial handler for <delegate_to>user</delegate_to> signals from any hook"
affects: []

# Tech tracking
tech-stack:
  added: []
  patterns: ["generic orchestrator denial handler for XML deny signals", "Skill matcher hook registration in command frontmatter"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"

key-decisions:
  - "Denial handler placed as top-level subsection in Orchestrator Instructions (before Step 1) for pipeline-wide applicability"
  - "Wave progress display updated to remove meta.json reference -- fix cycle tracking uses T-VERIFY-MODEL reset detection instead"

patterns-established:
  - "Zero inline Python convention fully enforced in apply.md.hbs: all state management delegated to hooks and registry"
  - "Generic denial handler pattern: detect <denial> XML -> extract status/reason -> blocked=terminal, ambiguous=clarify"

requirements-completed: ["Integration-1", "Integration-2", "Flow-1"]

# Metrics
duration: 2.9min
completed: 2026-02-18
---

# Phase 15 Plan 03: Apply Cleanup -- Zero Inline Python + Denial Handler Summary

**Deleted all 4 inline Python blocks from apply.md.hbs, registered PreToolUse:Skill hook in frontmatter, and added generic orchestrator denial handler for XML deny signals**

## Performance

- **Duration:** 2.9 min
- **Started:** 2026-02-18T12:35:10Z
- **Completed:** 2026-02-18T12:38:08Z
- **Tasks:** 2
- **Files modified:** 1

## Accomplishments
- Deleted 4 inline `python3 -c` blocks: retry counter initialization (Step 2), model verify increment (Step 5g), max retries read (Step 5g), acceptance verify increment (Step 7)
- Added PreToolUse:Skill matcher with reset-retry-counters.py hook before existing Task matcher in frontmatter
- Added generic "Handling Hook Denials" section for orchestrator handling of `<delegate_to>user</delegate_to>` signals (blocked=terminal+summary, ambiguous=AskUserQuestion)
- Renumbered step 5g items and step 7 items to maintain coherent flow after deletions
- Removed meta.json reference from wave progress display text

## Task Commits

Each task was committed atomically:

1. **Task 1: Add PreToolUse:Skill hook to frontmatter and delete all 4 inline Python blocks** - `280dd17` (feat)
2. **Task 2: Add orchestrator denial handler section to apply.md.hbs** - `d71656f` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Deleted 4 inline Python blocks, added Skill hook in frontmatter, added generic denial handler section

## Decisions Made
- Denial handler placed as top-level subsection in Orchestrator Instructions (before Step 1) for pipeline-wide applicability rather than buried in a specific step
- Wave progress display updated to remove meta.json reference -- fix cycle tracking uses T-VERIFY-MODEL reset detection instead of reading counter from file

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 15 is now complete: all 3 plans delivered registry schema + functions (Plan 01), hooks (Plan 02), and orchestrator cleanup (Plan 03)
- apply.md.hbs has zero inline Python and fully hook-driven retry management
- Ready for Phase 16 or any future work -- zero inline Python convention is enforced

## Self-Check: PASSED

All files found, all commits verified.

---
*Phase: 15-apply-inline-python-extraction-retry-counter-fix*
*Completed: 2026-02-18*
