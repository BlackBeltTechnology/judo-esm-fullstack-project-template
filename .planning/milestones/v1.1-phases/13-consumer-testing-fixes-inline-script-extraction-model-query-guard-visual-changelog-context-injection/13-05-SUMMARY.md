---
phase: 13-consumer-testing-fixes
plan: 05
subsystem: guards
tags: [guard-hooks, model-protection, agent-frontmatter, pretooluse]

requires:
  - phase: 13-01
    provides: guard_model_read.py universal guard hook and guard_common.py shared utilities
provides:
  - Universal .model file protection via guard_model_read.py on all 13 agents
  - Deduplicated guard logic (model-designer-guard and model-researcher-guard simplified)
affects: [13-06-model-query-guard]

tech-stack:
  added: []
  patterns:
    - Universal guard-first hook ordering (guard_model_read.py always first PreToolUse entry)
    - Agent-specific guards retain only domain logic after universal guards run

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-designer-guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-researcher-guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-git-manager.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs

key-decisions:
  - "guard_model_read.py wired as first PreToolUse hook in all 13 agents with matcher Read|Grep|Write|Edit|Bash"
  - "Agent-specific guards (model-designer, model-researcher) stripped of .model protection logic, retaining only domain-specific validation"

patterns-established:
  - "Universal guard first: guard_model_read.py always runs before agent-specific guards in PreToolUse hook order"

requirements-completed: [ISSUE-2]

duration: 3.4min
completed: 2026-02-17
---

# Phase 13 Plan 05: Universal Model Read Guard Wiring Summary

**Centralized .model file protection in guard_model_read.py across all 13 agents with deduplicated agent-specific guards**

## Performance

- **Duration:** 3.4 min
- **Started:** 2026-02-17T16:20:19Z
- **Completed:** 2026-02-17T16:23:46Z
- **Tasks:** 2
- **Files modified:** 15

## Accomplishments
- Refactored model-designer-guard.py and model-researcher-guard.py to remove duplicated .model file protection logic (check_model_file_access, check_bash_model_access)
- Wired guard_model_read.py as the FIRST PreToolUse hook in all 13 agent frontmatter files
- 3 agents (frontend-developer, research-summarizer, e2e-testing) gained new PreToolUse sections; 10 agents had universal guard prepended before existing hooks

## Task Commits

Each task was committed atomically:

1. **Task 1: Refactor model-designer-guard.py and model-researcher-guard.py** - `e7b67c5` (refactor)
2. **Task 2: Wire guard_model_read.py into all 13 agent frontmatter files** - `09ce1b1` (feat)

## Files Created/Modified
- `hooks/judospec/guards/model-designer-guard.py.hbs` - Removed check_model_file_access/check_bash_model_access, retains CLI allowlisting and metacharacter rejection
- `hooks/judospec/guards/model-researcher-guard.py.hbs` - Removed check_model_file_access/check_bash_model_access, retains Bash whitelist and Write path restriction
- `agents/judo-model-designer.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-verifier.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-model-researcher.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-backend-developer.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-frontend-developer.md.hbs` - New PreToolUse section with guard_model_read.py
- `agents/judo-backend-researcher.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-frontend-researcher.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-integration-testing.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-change-backpropagator.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-proposal-writer.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-research-summarizer.md.hbs` - New PreToolUse section with guard_model_read.py
- `agents/judo-git-manager.md.hbs` - Added guard_model_read.py as first PreToolUse hook
- `agents/judo-e2e-testing.md.hbs` - New PreToolUse section with guard_model_read.py

## Decisions Made
- guard_model_read.py uses matcher "Read|Grep|Write|Edit|Bash" consistently across all 13 agents (matching the hook's own documented matcher)
- Agent-specific guards retain their existing matchers unchanged (only the universal guard was prepended)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 13 agents now have universal .model file protection as their first PreToolUse hook
- Plan 06 (guard_model_query.py wiring) can proceed -- this plan provides the foundational pattern

## Self-Check: PASSED

- 13-05-SUMMARY.md: FOUND
- Commit e7b67c5: FOUND
- Commit 09ce1b1: FOUND

---
*Phase: 13-consumer-testing-fixes*
*Completed: 2026-02-17*
