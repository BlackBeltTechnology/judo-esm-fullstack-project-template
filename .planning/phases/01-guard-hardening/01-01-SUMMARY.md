---
phase: 01-guard-hardening
plan: 01
subsystem: security
tags: [python, guard-hooks, claude-code, pretooluse, fail-closed]

# Dependency graph
requires: []
provides:
  - Hardened guard hooks that fail closed on all error conditions
  - Hook convention documentation (guard vs tracking vs utility)
  - Exit code 2 blocking protocol in all guard hooks
affects: [02-agent-pipeline]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Guard hooks fail closed (block on parse error, missing fields)"
    - "sys.exit(2) for blocking, sys.exit(0) for allow, never sys.exit(1)"
    - "Convention doc at .claude/docs/hook-conventions.md"

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/docs/hook-conventions.md.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-researcher-guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend-researcher-guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend-researcher-guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "Used sys.exit(2) for blocking instead of JSON stdout permissionDecision deny -- simpler, officially documented"
  - "Kept XML stderr format in block_response for backward compatibility while fixing exit code"
  - "Convention doc registered with shouldGenerateAgentCli condition to match guard hook entries"

patterns-established:
  - "GUARD convention: fail-closed hooks block on parse errors, missing fields, and unexpected input"
  - "TRACKING convention: fail-open hooks silently allow on all errors"
  - "Exit code protocol: 0=allow, 1=non-blocking error, 2=blocking error"

# Metrics
duration: 4min
completed: 2026-02-10
---

# Phase 1 Plan 1: Guard Hardening Summary

**Three researcher guard hooks hardened to fail closed on errors with sys.exit(2) blocking, plus hook-conventions.md documenting guard/tracking/utility classification**

## Performance

- **Duration:** 4 min
- **Started:** 2026-02-10T10:28:23Z
- **Completed:** 2026-02-10T10:32:25Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- All three guard hooks now block on JSON parse errors instead of silently allowing
- Field validation added: tool_name and tool_input checked before any guard logic runs
- Exit code fixed from sys.exit(1) (non-blocking) to sys.exit(2) (blocking) in block_response()
- Hook conventions document created covering guard, tracking, and utility hook classifications
- Convention document registered in fullstack-project.yaml template system

## Task Commits

Each task was committed atomically:

1. **Task 1: Harden guard hooks** - `6236f33` (fix)
2. **Task 2: Create hook conventions document** - `6cd3597` (feat)

## Files Created/Modified
- `.claude/docs/hook-conventions.md.hbs` - New convention document defining guard (fail-closed), tracking (fail-open), utility (fail-open) hook classifications with exit code reference
- `.claude/hooks/judospec/guards/model-researcher-guard.py.hbs` - Hardened: fail-closed on parse errors, field validation, exit(2) blocking, convention docstring
- `.claude/hooks/judospec/guards/backend-researcher-guard.py.hbs` - Hardened: same pattern as model researcher
- `.claude/hooks/judospec/guards/frontend-researcher-guard.py.hbs` - Hardened: same pattern as model researcher
- `fullstack-project.yaml` - Added hook-conventions.md template registration

## Decisions Made
- Used sys.exit(2) for blocking instead of the JSON stdout `permissionDecision: "deny"` approach -- simpler and directly matches the official Claude Code exit code documentation
- Kept the existing XML stderr format in block_response() for backward compatibility with any systems parsing it, while fixing the exit code from 1 to 2
- Registered convention doc with `conditionExpression: "#shouldGenerateAgentCli()"` to match the guard hook entries pattern

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Guard hooks hardened and convention documented -- ready for Phase 2 to create new guard hooks following the established fail-closed pattern
- Exit code protocol (sys.exit(2) for blocking) established as the standard for all future guard hooks
- Convention doc provides reference for any new hook development

## Self-Check: PASSED

All files verified present. All commits verified in git log.

---
*Phase: 01-guard-hardening*
*Completed: 2026-02-10*
