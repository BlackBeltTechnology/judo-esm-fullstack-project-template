---
phase: 13-consumer-testing-fixes
plan: 06
subsystem: agents
tags: [guard-hooks, model-query, frontmatter, judo-cli]

requires:
  - phase: 13-05
    provides: "guard_model_read.py wired as first PreToolUse hook in all 13 agents"
  - phase: 13-01
    provides: "guard_model_query.py hook script created"
provides:
  - "8 model-cli agents with guard_model_query.py wired as Bash PreToolUse hook"
  - "Clean hook ordering: guard_model_read -> guard_model_query -> agent-specific guard"
  - "Frontend developer agent no longer references ui.model"
affects: [14-serial-model-designer]

tech-stack:
  added: []
  patterns: ["Three-layer guard ordering: universal read guard -> query guard -> agent-specific guard"]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs

key-decisions:
  - "guard_model_query.py positioned after guard_model_read.py and before agent-specific guards in all 8 agents"
  - "Removed ui.model extract-ui example from frontend developer agent per locked decision"

patterns-established:
  - "Three-layer PreToolUse ordering: universal read guard -> query guard -> domain-specific guard"

requirements-completed: [ISSUE-2]

duration: 2min
completed: 2026-02-17
---

# Phase 13 Plan 06: Model Query Guard Wiring Summary

**guard_model_query.py wired into 8 model-cli agents with three-layer hook ordering, ui.model reference removed from frontend developer**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-17T16:26:48Z
- **Completed:** 2026-02-17T16:29:08Z
- **Tasks:** 2
- **Files modified:** 8

## Accomplishments
- Wired guard_model_query.py as a Bash PreToolUse hook in all 8 agents that have judo-model-cli or judo-model-cli-readonly skill
- Established consistent three-layer hook ordering: guard_model_read -> guard_model_query -> agent-specific guard
- Removed stale ui.model reference from judo-frontend-developer agent

## Task Commits

Each task was committed atomically:

1. **Task 1: Wire guard_model_query.py into 8 model-cli agents** - `6c1a887` (feat)
2. **Task 2: Remove ui.model reference from frontend developer agent** - `66b949a` (fix)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs` - Added guard_model_query.py after guard_model_read.py, removed ui.model reference
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs` - Added guard_model_query.py after guard_model_read.py
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs` - Added guard_model_query.py after guard_model_read.py

## Decisions Made
- guard_model_query.py positioned after guard_model_read.py and before agent-specific guards in all 8 agents, establishing a consistent three-layer ordering pattern
- Removed ui.model extract-ui example from frontend developer per locked decision (no agent reads .model files directly)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 13 is now fully complete (6/6 plans executed)
- All model query guards wired, all agent templates updated
- Ready for Phase 14 (serial model-designer enforcement)

## Self-Check: PASSED

- All 8 modified agent files exist on disk
- All 1 created file (SUMMARY.md) exists on disk
- Commit 6c1a887 (Task 1) verified in git log
- Commit 66b949a (Task 2) verified in git log

---
*Phase: 13-consumer-testing-fixes*
*Completed: 2026-02-17*
