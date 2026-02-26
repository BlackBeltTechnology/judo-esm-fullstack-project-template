---
phase: 14-serial-designer-verifier-validation
plan: 01
subsystem: infra
tags: [guard-hooks, settings-json, retry-limits, task-parser, context-injection]

# Dependency graph
requires:
  - phase: 13-consumer-testing-fixes
    provides: guard_common.py shared utilities and existing guard hook patterns
provides:
  - Retry limit settings (model_verify_max_retries, acceptance_verify_max_retries) in settings.json
  - T-VERIFY-MODEL sentinel detection in parse_tasks.py (replaces T-FINALIZE)
  - verification.md in context injection for fix task context
  - verify-retry-limit.py PreToolUse guard hook enforcing settings-driven retry limits
affects: [14-02, 14-03, 14-04, apply-command, proposal-writer, verifier-agent]

# Tech tracking
tech-stack:
  added: []
  patterns: [settings-json-driven-hook-validation, per-change-retry-counters]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "verify-retry-limit.py detects verification type from prompt keywords (T-VERIFY-MODEL for model, acceptance keywords for end-pipeline)"
  - "Missing settings.json or meta.json handled gracefully with defaults (allow through, not block)"
  - "verification.md placed after tasks.md in CONTEXT_FILES ordering (produced after tasks are created)"

patterns-established:
  - "Settings.json-driven hook validation: guard hooks read workflow config to enforce limits"
  - "Per-change retry counters in meta.json: model_verify_retries and acceptance_verify_retries"

requirements-completed: []

# Metrics
duration: 2.1min
completed: 2026-02-18
---

# Phase 14 Plan 01: Foundation Infrastructure Summary

**Retry limit settings, T-VERIFY-MODEL sentinel in parse_tasks.py, verification.md context injection, and verify-retry-limit.py guard hook**

## Performance

- **Duration:** 2.1 min
- **Started:** 2026-02-18T08:08:09Z
- **Completed:** 2026-02-18T08:10:16Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- Added model_verify_max_retries and acceptance_verify_max_retries settings (default 3) to settings.json workflow section
- Renamed T-FINALIZE to T-VERIFY-MODEL throughout parse_tasks.py (sentinel detection and output flag)
- Added verification.md to context injection so fix tasks receive verification results
- Created verify-retry-limit.py guard hook that enforces per-change retry limits from meta.json against settings.json limits
- Registered verify-retry-limit.py in fullstack-project.yaml with conditionExpression

## Task Commits

Each task was committed atomically:

1. **Task 1: Add retry settings and update parse_tasks + context injection** - `c5079bc` (feat)
2. **Task 2: Create verify-retry-limit.py hook and register in YAML** - `dec2df4` (feat)

## Files Created/Modified
- `.claude/settings.json.hbs` - Added model_verify_max_retries and acceptance_verify_max_retries to workflow section
- `.claude/scripts/parse_tasks.py.hbs` - Renamed T-FINALIZE to T-VERIFY-MODEL, has_finalize to has_verify_model
- `.claude/hooks/judospec/context/inject-change-context.py.hbs` - Added verification.md to CONTEXT_FILES list
- `.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` - New PreToolUse guard enforcing retry limits from settings.json and meta.json
- `fullstack-project.yaml` - Registered verify-retry-limit.py.hbs template

## Decisions Made
- verify-retry-limit.py detects verification type from prompt keywords (T-VERIFY-MODEL for model verification, acceptance keywords for end-pipeline verification)
- Missing settings.json or meta.json handled gracefully with defaults (allow through, not block) -- fail-closed applies to unexpected errors, not missing optional files
- verification.md placed after tasks.md in CONTEXT_FILES ordering since it is produced after tasks are created

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Foundation infrastructure ready for agent templates (14-02), apply command updates (14-03), and proposal writer updates (14-04)
- Settings define retry limits consumed by the new hook
- Task parser detects the new T-VERIFY-MODEL sentinel for orchestrator use
- Context injection provides verification results to fix tasks via inject-change-context.py

## Self-Check: PASSED

- FOUND: verify-retry-limit.py.hbs
- FOUND: 14-01-SUMMARY.md
- FOUND: c5079bc (Task 1 commit)
- FOUND: dec2df4 (Task 2 commit)

---
*Phase: 14-serial-designer-verifier-validation*
*Completed: 2026-02-18*
