---
phase: 06-agent-xml-delegation-protocol
plan: 03
subsystem: hooks
tags: [xml-validation, subagent-stop, agent-frontmatter, output-schema, command-reference]

# Dependency graph
requires:
  - phase: 06-agent-xml-delegation-protocol
    plan: 01
    provides: Generic XML validator hook with --output-fields CLI support
provides:
  - SubagentStop hooks with --output-fields on 7 previously-unhook agents
  - "## Output Schema" documentation sections on 7 agents (model-designer, backend-developer, frontend-developer, git-manager, integration-testing, e2e-testing, deployment)
  - xml-rule.md scoped to commands-only with updated Agent Responsibility section
affects: [07-pipeline-agents, 08-orchestrator-e2e]

# Tech tracking
tech-stack:
  added: []
  patterns: [per-agent SubagentStop hook with --output-fields, self-describing agent Output Schema, three-layer documentation (agent schema / command reference / per-command extensions)]

key-files:
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-git-manager.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-deployment.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs

key-decisions:
  - "git-manager ## Completion section replaced entirely with ## Output Schema (XML output replaces plain-text format)"
  - "Agents without file artifacts (model-designer, git-manager, deployment) use self-closing <artifacts/> in examples"
  - "xml-rule.md scoped via HTML comment header and title suffix, not file restructuring"

patterns-established:
  - "All 14 agents now have SubagentStop hooks and ## Output Schema -- universal XML output coverage"
  - "Three-layer documentation complete: agent Output Schema -> xml-rule.md for commands -> per-command extensions"

# Metrics
duration: 3.4min
completed: 2026-02-13
---

# Phase 6 Plan 3: Agent SubagentStop Hooks + xml-rule.md Scoping Summary

**Added SubagentStop hooks and Output Schema to 7 remaining agents (model-designer, backend-developer, frontend-developer, git-manager, integration-testing, e2e-testing, deployment) and scoped xml-rule.md to commands-only reference**

## Performance

- **Duration:** 3.4 min
- **Started:** 2026-02-13T05:56:51Z
- **Completed:** 2026-02-13T06:00:19Z
- **Tasks:** 2
- **Files modified:** 8

## Accomplishments

- Added SubagentStop hook with `--output-fields "agent,status,artifacts,reason"` to all 7 agents that previously lacked them, completing universal coverage across all 14 agents
- Added `## Output Schema` section with XML examples and Fields table to all 7 agents, providing self-describing output contracts
- Replaced git-manager's plain-text `## Completion` section with XML-based `## Output Schema`
- Scoped xml-rule.md to commands-only with HTML comment header, title update, and redirected Agent Responsibility section
- Preserved all existing hooks (PreToolUse guards on model-designer and git-manager, PostToolUse trackers on backend/frontend-developer, integration-testing, e2e-testing)

## Task Commits

Each task was committed atomically:

1. **Task 1: Add SubagentStop hook and Output Schema to 7 agents** - `99ae96f` (feat)
2. **Task 2: Scope xml-rule.md to commands-only** - `c6af4db` (feat)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs` - Added SubagentStop hook to PreToolUse-only agent; appended Output Schema with empty artifacts
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs` - Added SubagentStop hook to PostToolUse agent; appended Output Schema with Java artifact example
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs` - Added SubagentStop hook to PostToolUse agent; appended Output Schema with TS hook artifact example
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-git-manager.md.hbs` - Added SubagentStop hook to PreToolUse agent; replaced ## Completion with ## Output Schema (empty artifacts)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs` - Added SubagentStop hook to PostToolUse agent; appended Output Schema with Java test artifact example
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs` - Added SubagentStop hook to PostToolUse agent; appended Output Schema with Playwright spec artifact example
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-deployment.md.hbs` - Created new hooks section with SubagentStop (had no hooks before); appended Output Schema with empty artifacts
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs` - Added command-facing HTML comment, updated title to "(Command Reference)", replaced Agent Responsibility section

## Decisions Made

- **git-manager Completion replaced entirely:** The existing plain-text `## Completion` output format was replaced with XML `## Output Schema`. The git-manager now outputs XML like all other agents.
- **Empty artifacts for non-file-producing agents:** model-designer (CLI operations), git-manager (commits), and deployment (build/deploy commands) use self-closing `<artifacts/>` since they don't produce file artifacts.
- **xml-rule.md scoped via content changes, not file moves:** Updated the existing file with an HTML comment header and title suffix rather than restructuring the file system, keeping all existing command references intact.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- All 14 agents now have SubagentStop hooks with --output-fields and ## Output Schema sections
- xml-rule.md is scoped to commands-only, completing the three-layer documentation strategy
- Ready for Phase 7 (Pipeline Agents) and Phase 8 (Orchestrator+E2E) which will expand per-agent --output-fields with extension fields

## Self-Check: PASSED

- FOUND: all 8 modified files exist
- FOUND: 06-03-SUMMARY.md
- FOUND: 99ae96f (Task 1 commit)
- FOUND: c6af4db (Task 2 commit)

---
*Phase: 06-agent-xml-delegation-protocol*
*Completed: 2026-02-13*
