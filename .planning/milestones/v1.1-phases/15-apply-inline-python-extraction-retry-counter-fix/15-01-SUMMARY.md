---
phase: 15-apply-inline-python-extraction-retry-counter-fix
plan: 01
subsystem: database, protocol
tags: [sqlite, registry, retry-counter, xml-protocol, hook-denial]

# Dependency graph
requires:
  - phase: 13-consumer-testing-fixes
    provides: "judospec_registry.py.hbs with schema migration pattern and execute_with_retry"
  - phase: 09-orchestrator-schema-awareness-e2e-integration
    provides: "xml-rule.md.hbs with agent_result format and orchestrator behavior"
provides:
  - "Retry counter schema columns (model_verify_retries, acceptance_verify_retries) in registry DB"
  - "Three registry functions: get_retry_counters, increment_retry_counter, reset_retry_counters"
  - "Hook Denial Protocol documentation with <denial> XML format"
affects: [15-02-PLAN, 15-03-PLAN]

# Tech tracking
tech-stack:
  added: []
  patterns: ["atomic counter increment with COALESCE for NULL-safe updates", "hook denial XML protocol with blocked/ambiguous statuses"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs"

key-decisions:
  - "None - followed plan as specified"

patterns-established:
  - "COALESCE-based counter increment: SET col = COALESCE(col, 0) + 1 for NULL-safe atomic updates"
  - "Hook denial XML reuses agent_result vocabulary (status, reason, delegate_to) -- no new concepts"

requirements-completed: ["Integration-1", "Flow-1"]

# Metrics
duration: 1.5min
completed: 2026-02-18
---

# Phase 15 Plan 01: Registry Retry Counters and Hook Denial Protocol Summary

**Retry counter columns + 3 registry functions (get/increment/reset) for hook retry state, plus Hook Denial Protocol XML documentation in xml-rule.md**

## Performance

- **Duration:** 1.5 min
- **Started:** 2026-02-18T12:25:49Z
- **Completed:** 2026-02-18T12:27:16Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Added model_verify_retries and acceptance_verify_retries INTEGER DEFAULT 0 columns to registry _migrate_schema()
- Implemented get_retry_counters(), increment_retry_counter(), and reset_retry_counters() following established patterns (ensure_registry, execute_with_retry, finally close)
- Added Hook Denial Protocol section to xml-rule.md with denial XML format, elements table, output channel guidance, and orchestrator handling

## Task Commits

Each task was committed atomically:

1. **Task 1: Add retry counter columns and functions to judospec_registry.py.hbs** - `bc22c4a` (feat)
2. **Task 2: Add Hook Denial Protocol section to xml-rule.md.hbs** - `9688d98` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` - Added 2 migration columns and 3 retry counter functions
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs` - Added Hook Denial Protocol section with denial XML format

## Decisions Made
None - followed plan as specified

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Registry retry counter functions are ready for Plan 02's hooks (verify-retry-limit.py) to call
- Hook Denial Protocol is documented for Plan 02's hooks to produce denial XML on stderr
- All established patterns (ensure_registry, execute_with_retry, finally close) followed consistently

## Self-Check: PASSED

All files found, all commits verified.

---
*Phase: 15-apply-inline-python-extraction-retry-counter-fix*
*Completed: 2026-02-18*
