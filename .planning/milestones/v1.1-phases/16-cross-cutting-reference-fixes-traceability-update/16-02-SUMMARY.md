---
phase: 16-cross-cutting-reference-fixes-traceability-update
plan: 02
subsystem: hooks
tags: [xml, denial-protocol, guard-hooks, guard-common, escape-xml]

# Dependency graph
requires:
  - phase: 15-inline-python-extraction-retry-counter-fix
    provides: "Hook Denial Protocol with XML <denial> format introduced in apply.md.hbs"
provides:
  - "Centralized XML denial wrapping in block_response() for all guard hooks"
  - "_escape_xml() helper for safe XML character escaping in denial messages"
  - "Consistent XML denial output across all 45 block_response() calls in 11 guard files"
affects: [guard-hooks, orchestrator-denial-handling]

# Tech tracking
tech-stack:
  added: []
  patterns: ["centralized XML denial wrapping via block_response()", "XML escape helper for denial reason text"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs"

key-decisions:
  - "XML wrapping centralized in block_response() rather than modifying each guard file individually"
  - "verify-retry-limit.py converted from pre-constructed XML to raw text to prevent double-wrapping"

patterns-established:
  - "Guard hooks pass plain text to block_response(); XML wrapping is transparent to callers"
  - "_escape_xml() prevents XML breakage from &, <, >, quotes in denial reason text"

requirements-completed: [DENY-01]

# Metrics
duration: 1.3min
completed: 2026-02-19
---

# Phase 16 Plan 02: XML Denial Wrapping Summary

**Centralized XML `<denial>` wrapping in guard_common.py block_response() with _escape_xml() -- all 45 block_response calls across 11 guard files produce consistent XML denial output**

## Performance

- **Duration:** 1.3 min
- **Started:** 2026-02-19T09:11:24Z
- **Completed:** 2026-02-19T09:12:44Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Added `_escape_xml()` helper to safely escape `&`, `<`, `>`, `"`, `'` in denial reason text
- Modified `block_response()` to auto-wrap all denial messages in `<denial><status>blocked</status><reason>...</reason><delegate_to>user</delegate_to></denial>` XML
- Updated `verify-retry-limit.py` to pass raw text instead of pre-constructed XML, preventing double-wrapping

## Task Commits

Each task was committed atomically:

1. **Task 1: Modify block_response() in guard_common.py to auto-wrap in XML denial format** - `2a0dd53` (feat)
2. **Task 2: Update verify-retry-limit.py to pass raw text to block_response()** - `9e8d6ef` (fix)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs` - Added `_escape_xml()` and XML-wrapping `block_response()`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` - Converted pre-constructed XML denial to raw text

## Decisions Made
- XML wrapping centralized in `block_response()` rather than modifying each of the 11 guard files individually -- single point of change
- `verify-retry-limit.py` was the only guard file that pre-constructed its own XML denial, so only that file needed the double-wrapping fix

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All guard hooks now produce consistent XML `<denial>` format denials
- Ready for remaining Phase 16 plans (reference fixes, traceability updates)

## Self-Check: PASSED

- FOUND: guard_common.py.hbs
- FOUND: verify-retry-limit.py.hbs
- FOUND: 16-02-SUMMARY.md
- FOUND: commit 2a0dd53
- FOUND: commit 9e8d6ef

---
*Phase: 16-cross-cutting-reference-fixes-traceability-update*
*Completed: 2026-02-19*
