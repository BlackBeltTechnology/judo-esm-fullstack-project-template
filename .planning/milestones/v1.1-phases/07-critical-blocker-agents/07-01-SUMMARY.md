---
phase: 07-critical-blocker-agents
plan: 01
subsystem: agents
tags: [xml, verification, gaps, structured-output, handlebars]

# Dependency graph
requires:
  - phase: 06-schema-foundation-validation-hook
    provides: "Core --output-fields pattern and ## Output Schema section in all agents"
provides:
  - "judo-verifier structured XML output with gaps and verification_results"
  - "Machine-readable gap data for orchestrator pass/fail determination"
  - "Gap severity and fix_hint for backpropagator prioritization"
affects: [07-02-model-designer-xml, 09-orchestrator, backpropagator]

# Tech tracking
tech-stack:
  added: []
  patterns: ["Role-specific XML extension fields beyond core 4 fields"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs"

key-decisions:
  - "Three XML examples: gaps-found, all-pass (no gaps element), error -- covers all verifier outcomes"
  - "Gap absence = pass convention documented via HTML comments and field table note"
  - "Verification result categories: must_haves, artifacts_check, build -- maps to plan must_haves structure"

patterns-established:
  - "Role-specific XML extensions: add fields to --output-fields and document in ## Output Schema with multiple examples"
  - "Conditional field absence pattern: omit element when not applicable, validator warns but does not block"

# Metrics
duration: 1.5min
completed: 2026-02-13
---

# Phase 7 Plan 01: Verifier XML Output Summary

**Extended judo-verifier with gaps and verification_results XML fields for machine-readable pass/fail determination and backpropagator gap prioritization**

## Performance

- **Duration:** 1.5 min
- **Started:** 2026-02-13T06:53:52Z
- **Completed:** 2026-02-13T06:55:22Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Extended SubagentStop --output-fields from 4 core fields to 6 (added gaps, verification_results)
- Replaced generic Output Schema with role-specific section containing 3 XML examples
- Added Fields table (6 fields), Gap Fields sub-table (3 fields), Verification Result Categories sub-table (3 categories)
- Documented conditional absence pattern: no `<gaps>` element when all criteria pass

## Task Commits

Each task was committed atomically:

1. **Task 1: Extend judo-verifier Output Schema and --output-fields** - `72c7488` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` - Updated --output-fields and replaced Output Schema with 3 examples, field tables, and gap documentation

## Decisions Made
- Used three examples (gaps found, all pass, error) to cover all verifier outcome states
- Verification result categories named must_haves, artifacts_check, build -- maps directly to plan must_haves structure per user decision
- File paths changed from change-directory-relative to project-root-relative (e.g., `judospec/changes/CHANGE_ID/verification.md`)
- Gap severity fixed enum: critical (blocks acceptance) and minor (non-blocking)

## Deviations from Plan

None -- plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None -- no external service configuration required.

## Next Phase Readiness
- judo-verifier XML contract fully documented, ready for orchestrator consumption (Phase 9)
- Plan 07-02 (model-designer XML) is independent and can proceed
- format-agent-decision.py requires no changes (already generic)

## Self-Check: PASSED

- [x] judo-verifier.md.hbs exists
- [x] 07-01-SUMMARY.md exists
- [x] Commit 72c7488 exists

---
*Phase: 07-critical-blocker-agents*
*Completed: 2026-02-13*
