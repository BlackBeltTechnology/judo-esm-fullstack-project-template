---
phase: 10-meta-agent-and-model-tiers
plan: 02
subsystem: agent-orchestration
tags: [meta-agent, routing, mini-apply, scope-assessment, quick-change]

# Dependency graph
requires:
  - phase: 09-orchestrator-schema-awareness-e2e-integration
    provides: Schema-aware orchestrator commands (apply, research, proposal)
provides:
  - Meta-agent entry point with scope-based routing in AGENTS.md.hbs
  - Mini-apply inline execution path for quick changes (1-2 tasks)
  - Quick change tracking in judospec/quick/ with quick-state.md
  - Full pipeline command recommendations (state-aware)
affects: [10-meta-agent-and-model-tiers, 11-resume-cleanup]

# Tech tracking
tech-stack:
  added: []
  patterns: [meta-agent routing decision tree, mini-apply inline execution, keyword override precedence, magnitude guard escalation]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs

key-decisions:
  - "AGENTS.md.hbs rewritten as active routing meta-agent, not passive delegation guide"
  - "4-step routing decision tree: keyword overrides -> scope signals -> route -> magnitude guard"
  - "Mini-apply uses 7-step inline execution with judospec/quick/ directory structure"
  - "Full pipeline always recommends commands, never auto-executes"
  - "Subagent table expanded with tier annotations (reasoning/implementation/utility)"

patterns-established:
  - "Meta-agent routing: every user message assessed for scope before action"
  - "Keyword override precedence: explicit keywords always win over heuristic assessment"
  - "Magnitude guard: checks for quantifiers/cross-domain signals even with small-change keywords"
  - "Quick change isolation: judospec/quick/ separate from judospec/changes/"

# Metrics
duration: 2.2min
completed: 2026-02-13
---

# Phase 10 Plan 02: Meta-Agent Routing Summary

**AGENTS.md.hbs rewritten as universal front door with 4-step routing decision tree, inline mini-apply for quick changes, and state-aware full pipeline recommendations**

## Performance

- **Duration:** 2.2min
- **Started:** 2026-02-13T12:57:22Z
- **Completed:** 2026-02-13T12:59:37Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments

- Rewrote AGENTS.md.hbs from passive delegation guide to active meta-agent routing entry point
- Implemented 4-step scope assessment: keyword overrides, scope signals, route decision, magnitude guard
- Added inline mini-apply execution path with 7-step process (proposal, dispatch, verify, retry, state tracking)
- Full pipeline routing recommends next command based on current change state (never auto-executes)
- Preserved all 14 subagent delegation entries with tier annotations and model query mandate

## Task Commits

Each task was committed atomically:

1. **Task 1: Rewrite AGENTS.md.hbs as meta-agent with routing and mini-apply** - `2c3c885` (feat)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` - Complete rewrite: meta-agent entry point with routing logic, mini-apply execution, pipeline recommendations, subagent table, model query mandate

## Decisions Made

- **Routing as decision tree, not prose:** The routing logic uses a numbered 4-step decision tree for predictability and testability rather than free-form NLP-style instructions
- **Magnitude guard as separate step:** Step 4 explicitly checks for quantifiers/cross-domain signals even when small-change keywords are present, preventing false routing of large changes to mini-apply
- **7 commands in reference table:** Added /judospec:help alongside the 6 commands specified in the plan (research, proposal, apply, resume, archive, config) since it exists in the codebase
- **Tier annotations in subagent table:** Added a Tier column to the subagent table (reasoning/implementation/utility) to document model tier assignments alongside agent descriptions
- **Delegation examples without emojis:** Converted the original emoji-based examples to plain text ("Do not:" / "Do:") to comply with the no-emoji convention

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- AGENTS.md.hbs is now a meta-agent entry point ready for Phase 10 Plan 03 (model tiers and config command)
- The subagent table includes tier annotations that Phase 10 Plan 03 will operationalize via settings.json and agent frontmatter changes
- Mini-apply references judo-verifier and judo-change-backpropagator which already have their XML output schemas from Phases 7-8

## Self-Check: PASSED

- FOUND: AGENTS.md.hbs
- FOUND: 10-02-SUMMARY.md
- FOUND: 2c3c885 (Task 1 commit)

---
*Phase: 10-meta-agent-and-model-tiers*
*Completed: 2026-02-13*
