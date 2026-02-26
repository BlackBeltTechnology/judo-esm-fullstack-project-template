---
phase: 15-apply-inline-python-extraction-retry-counter-fix
plan: 02
subsystem: hooks, protocol
tags: [retry-counter, registry, xml-denial, pretooluse, guard, utility-hook]

# Dependency graph
requires:
  - phase: 15-apply-inline-python-extraction-retry-counter-fix
    plan: 01
    provides: "Registry retry counter functions (get/increment/reset) and Hook Denial Protocol XML format"
provides:
  - "PreToolUse:Skill reset hook that resets retry counters on /judospec:apply invocation"
  - "Rewritten PreToolUse:Task guard using registry (no state.md/meta.json) with atomic increment+check and XML deny"
  - "fullstack-project.yaml registration for reset-retry-counters.py"
affects: [15-03-PLAN]

# Tech tracking
tech-stack:
  added: []
  patterns: ["fail-open utility hook with hookSpecificOutput.additionalContext for ambiguity signaling", "atomic increment-then-check guard pattern via registry"]

key-files:
  created:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs"
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"

key-decisions:
  - "None - followed plan as specified"

patterns-established:
  - "Utility hook pattern: fail-open, never deny, exit 0 on all paths"
  - "hookSpecificOutput.additionalContext for passing context from PreToolUse exit-0 hooks (raw stdout discarded)"
  - "Atomic increment+check: increment counter first, then check limit (new_count > max_retries for N full attempts)"

requirements-completed: ["Integration-1", "Integration-2", "Flow-1"]

# Metrics
duration: 2.5min
completed: 2026-02-18
---

# Phase 15 Plan 02: Reset Hook + Retry Guard Rewrite Summary

**PreToolUse:Skill reset hook for /judospec:apply counter reset, plus rewritten verify-retry-limit.py using registry with atomic increment+check and XML denial protocol**

## Performance

- **Duration:** 2.5 min
- **Started:** 2026-02-18T12:29:57Z
- **Completed:** 2026-02-18T12:32:32Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Created reset-retry-counters.py.hbs utility hook handling 7 behavior matrix cases (parse error, wrong skill, explicit change-id, single active, no active, multiple active, registry unavailable) -- never denies the Skill call
- Rewrote verify-retry-limit.py.hbs to use registry exclusively (eliminated all state.md parsing and meta.json scanning), with atomic increment+check flow and XML denial format
- Registered reset-retry-counters.py in fullstack-project.yaml with shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create reset-retry-counters.py.hbs PreToolUse:Skill hook** - `92c960c` (feat)
2. **Task 2: Rewrite verify-retry-limit.py.hbs + register new hook in fullstack-project.yaml** - `9fe4c2f` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs` - New utility hook that resets retry counters on /judospec:apply invocation
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` - Rewritten to use registry, atomic increment+check, XML denial, context-appropriate messages
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Added registration entry for reset-retry-counters.py

## Decisions Made
None - followed plan as specified

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Both hooks are ready for Plan 03's apply.md.hbs cleanup (removing the 4 inline Python blocks that these hooks replace)
- Reset hook fires on PreToolUse:Skill for /judospec:apply, replacing the inline counter-reset Python
- Verify-retry-limit hook fires on PreToolUse:Task for verifier dispatch, replacing the inline counter-check Python
- Registry-only data flow: no more state.md or meta.json for retry counters

## Self-Check: PASSED

All files found, all commits verified.

---
*Phase: 15-apply-inline-python-extraction-retry-counter-fix*
*Completed: 2026-02-18*
