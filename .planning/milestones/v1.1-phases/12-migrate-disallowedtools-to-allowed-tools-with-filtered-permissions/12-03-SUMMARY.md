---
phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions
plan: 03
subsystem: agent-permissions
tags: [claude-code, guard-hooks, PreToolUse, matcher, deployment-removal, CLEAN-01]

# Dependency graph
requires:
  - phase: 12-02
    provides: agent frontmatter with tools: allowlist + permissionMode: dontAsk
provides:
  - "7 guard hooks with simplified matchers matching only tools in agent's tools: list"
  - "Zero redundant tool blocks (Edit/Bash/Task) in guard hooks"
  - "judo-deployment agent completely removed (CLEAN-01 closed)"
  - "Clean fullstack-project.yaml and AGENTS.md.hbs without deployment entries"
affects: [12-04]

# Tech tracking
tech-stack:
  added: []
  patterns: ["Guard matchers match only tools in agent's tools: list (no dead code for auto-denied tools)"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backpropagator-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/proposal-writer-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-designer-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend-researcher-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend-researcher-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-researcher-guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"
    - "judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs"
  deleted:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-deployment.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/README.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/application-config.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/build-process.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/local-development.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/production.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/schema-evolution.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/tooling-guide.md.hbs"

key-decisions:
  - "Guard hook .model protection comments updated to reflect actual tool scope (removed Edit from comment lists where matcher no longer includes Edit)"
  - "Empty agent-docs/deployment/ directory removed after file deletion"

patterns-established:
  - "Guard matchers list only tools present in the agent's tools: allowlist -- no dead-code matchers for auto-denied tools"

requirements-completed: [CLEAN-01]

# Metrics
duration: 4.6min
completed: 2026-02-17
---

# Phase 12 Plan 03: Guard Hook Simplification and Deployment Agent Removal Summary

**7 guard hooks simplified to match only allowed tools, judo-deployment agent removed with 15 YAML entries and 8 template files deleted**

## Performance

- **Duration:** 4.6 min
- **Started:** 2026-02-17T09:22:57Z
- **Completed:** 2026-02-17T09:27:35Z
- **Tasks:** 2
- **Files modified:** 24 (14 modified + 8 deleted + 2 registry files)

## Accomplishments
- Simplified 7 guard hooks by removing redundant Edit/Bash/Task blocks now auto-denied by permissionMode: dontAsk
- Updated PreToolUse matchers in 7 agent frontmatters to match only tools in their tools: list
- Removed judo-deployment agent completely: 8 template files, 15 YAML entries, 1 AGENTS.md.hbs row (CLEAN-01)
- Preserved PostToolUse Write|Edit entries in integration-testing and e2e-testing agents (Write/Edit in their tools: list)
- Build passes cleanly after all changes

## Task Commits

Each task was committed atomically:

1. **Task 1: Simplify guard hooks (remove redundant tool blocks)** - `0dec64e` (refactor)
2. **Task 2: Remove judo-deployment agent (CLEAN-01)** - `7966cb1` (feat)

## Files Created/Modified
- `backpropagator-guard.py.hbs` - Removed Edit/Bash/Task blocks, updated matcher comment
- `proposal-writer-guard.py.hbs` - Removed Edit/Bash/Task blocks and "defense in depth" comments
- `model-designer-guard.py.hbs` - Removed Write/Edit block
- `verifier-guard.py.hbs` - Removed Edit block
- `backend-researcher-guard.py.hbs` - Removed Edit block
- `frontend-researcher-guard.py.hbs` - Removed Edit block
- `model-researcher-guard.py.hbs` - Removed Edit block
- `judo-change-backpropagator.md.hbs` - Matcher: Read|Write|Edit|Bash|Task|Grep -> Read|Write|Grep
- `judo-proposal-writer.md.hbs` - Matcher: Read|Write|Edit|Bash|Task|Grep -> Read|Write|Grep
- `judo-model-designer.md.hbs` - Matcher: Read|Write|Edit|Grep|Bash -> Read|Grep|Bash
- `judo-verifier.md.hbs` - Matcher: Read|Bash|Write|Edit|Grep -> Read|Bash|Write|Grep
- `judo-backend-researcher.md.hbs` - Matcher: Read|Bash|Write|Edit|Grep -> Read|Bash|Write|Grep
- `judo-frontend-researcher.md.hbs` - Matcher: Read|Bash|Write|Edit|Grep -> Read|Bash|Write|Grep
- `judo-model-researcher.md.hbs` - Matcher: Read|Bash|Write|Edit|Grep -> Read|Bash|Write|Grep
- `judo-deployment.md.hbs` - DELETED
- `agent-docs/deployment/*.md.hbs` - 7 files DELETED
- `fullstack-project.yaml` - 15 deployment entries removed
- `AGENTS.md.hbs` - judo-deployment subagent row removed

## Decisions Made
- Updated .model protection comments in all 6 guards (excluding model-designer which already had no Edit reference) to remove Edit from the description since Edit no longer reaches these guards
- Removed empty agent-docs/deployment/ directory after deleting all template files

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Updated .model protection comments to match actual tool scope**
- **Found during:** Task 1 (guard simplification)
- **Issue:** After removing Edit blocks, the `check_model_file_access` comments still listed "(Read, Grep, Write, Edit)" -- stale comment for guards that no longer receive Edit
- **Fix:** Updated comments to "(Read, Grep, Write)" in all 6 affected guards
- **Files modified:** 6 guard files
- **Verification:** grep -c "Edit" returns 0 for all 7 guards
- **Committed in:** 0dec64e (Task 1 commit)

---

**Total deviations:** 1 auto-fixed (1 bug - stale comments)
**Impact on plan:** Comment accuracy fix. No scope creep.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- All guard hooks aligned with agent tools: allowlists
- Zero dead code blocks for tools auto-denied by dontAsk
- CLEAN-01 (judo-deployment removal) fully closed
- Ready for Plan 12-04: final verification and build validation

---
*Phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions*
*Completed: 2026-02-17*
