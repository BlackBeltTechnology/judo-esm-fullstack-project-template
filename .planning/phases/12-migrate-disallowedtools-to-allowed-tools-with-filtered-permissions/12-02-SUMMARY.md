---
phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions
plan: 02
subsystem: agent-permissions
tags: [claude-code, agent-frontmatter, permissionMode, dontAsk, allowlist, tools]

# Dependency graph
requires:
  - phase: 12-01
    provides: command-level tools allowlist migration pattern
provides:
  - "13 agent templates with tools: allowlist + permissionMode: dontAsk"
  - "AskUserQuestion on all 13 active agents"
  - "Grep added to backpropagator, proposal-writer, research-summarizer"
  - "Zero disallowedTools references in agent frontmatter or body text"
affects: [12-03, 12-04]

# Tech tracking
tech-stack:
  added: []
  patterns: ["tools: allowlist + permissionMode: dontAsk as deny-by-default permission model", "positive-framing constraints referencing tools: list instead of disallowedTools"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-git-manager.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-integration-testing.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs"

key-decisions:
  - "Positive-framing for constraints: body text references tools: list instead of saying disallowed"
  - "Researchers reordered tools to canonical Read, Write, Grep, Glob, Bash order"

patterns-established:
  - "Agent constraints use 'Your tools: list does not include X' or 'X is not in your tools: list' instead of 'X is disallowed'"

requirements-completed: [PERM-02]

# Metrics
duration: 3.0min
completed: 2026-02-17
---

# Phase 12 Plan 02: Agent Frontmatter Migration Summary

**All 13 active agents migrated from disallowedTools blocklist to tools: allowlist + permissionMode: dontAsk with AskUserQuestion and clean body text**

## Performance

- **Duration:** 3.0 min
- **Started:** 2026-02-17T09:17:33Z
- **Completed:** 2026-02-17T09:20:33Z
- **Tasks:** 2
- **Files modified:** 13

## Accomplishments
- Migrated all 13 active agent frontmatters to the deny-by-default allowlist model (tools: + permissionMode: dontAsk)
- Added AskUserQuestion to all 13 agents for user communication capability
- Added Grep to 3 text-processing agents (backpropagator, proposal-writer, research-summarizer)
- Removed all disallowedTools blocks and rewrote 8 agent Constraints sections with positive framing

## Task Commits

Each task was committed atomically:

1. **Task 1: Migrate frontmatter for all 13 active agents** - `5f56897` (feat)
2. **Task 2: Remove disallowedTools references from agent body text** - `c855b27` (refactor)

## Files Created/Modified
- `judo-backend-developer.md.hbs` - Added AskUserQuestion, set dontAsk
- `judo-frontend-developer.md.hbs` - Added AskUserQuestion, set dontAsk
- `judo-model-designer.md.hbs` - Added AskUserQuestion, set dontAsk
- `judo-backend-researcher.md.hbs` - Removed disallowedTools (Edit), added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-frontend-researcher.md.hbs` - Removed disallowedTools (Edit), added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-model-researcher.md.hbs` - Removed disallowedTools (Edit), added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-verifier.md.hbs` - Removed disallowedTools (Edit, Task), added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-git-manager.md.hbs` - Removed disallowedTools (Read, Write, Edit, Grep, Glob, Task), set dontAsk, rewrote constraints
- `judo-integration-testing.md.hbs` - Added AskUserQuestion, set dontAsk (kept Write/Edit per locked decisions)
- `judo-e2e-testing.md.hbs` - Added AskUserQuestion, set dontAsk (kept Write/Edit per locked decisions)
- `judo-change-backpropagator.md.hbs` - Removed disallowedTools (Edit, Task, Bash), added Grep, added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-proposal-writer.md.hbs` - Removed disallowedTools (Edit, Task, Bash), added Grep, added AskUserQuestion, set dontAsk, rewrote constraints
- `judo-research-summarizer.md.hbs` - Removed disallowedTools (Edit, Task), added Grep, added AskUserQuestion, set dontAsk, rewrote constraints

## Decisions Made
- Adopted positive-framing for constraint text: "Your tools: list does not include Edit" instead of "Edit is disallowed"
- Reordered researcher tools to canonical order (Read, Write, Grep, Glob, Bash, AskUserQuestion) for consistency
- Consolidated git-manager constraints from 6 negation lines to 2 positive-framing lines

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- All 13 agent frontmatters ready for hook matcher alignment in Plan 12-03
- Guard hooks still reference old tool sets in their matchers -- Plan 12-03 will align them
- Build passes cleanly (`mvn clean install -q`)

---
*Phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions*
*Completed: 2026-02-17*
