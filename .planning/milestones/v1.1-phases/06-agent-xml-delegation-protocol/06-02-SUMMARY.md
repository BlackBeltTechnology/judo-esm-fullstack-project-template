---
phase: 06-agent-xml-delegation-protocol
plan: 02
subsystem: agents
tags: [handlebars, agent-templates, xml-output, subagent-stop, output-schema]

# Dependency graph
requires:
  - phase: 06-agent-xml-delegation-protocol
    plan: 01
    provides: Generic XML validator hook with --output-fields CLI support
provides:
  - 7 agent templates with --output-fields in SubagentStop command
  - Self-contained ## Output Schema sections replacing @xml-rule.md dependency
  - Standardized agent XML output contract (agent, status, artifacts, reason)
affects: [06-03-xml-rule-scoping]

# Tech tracking
tech-stack:
  added: []
  patterns: [self-contained Output Schema in agent templates, CLI-driven field declaration via --output-fields]

key-files:
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs

key-decisions:
  - "All 7 agents get identical core fields: agent,status,artifacts,reason (per-agent extensions deferred to Phases 7-8)"
  - "## Output Schema replaces ## Completion -- same XML examples but with Fields table for structured documentation"
  - "@xml-rule.md removed from agent bodies -- agents now have self-contained output contracts"

patterns-established:
  - "Output Schema pattern: ## Output Schema section with success/error XML examples and Fields table"
  - "Standardized error format: <artifacts/> (self-closing) in error cases across all agents"

# Metrics
duration: 2.1min
completed: 2026-02-13
---

# Phase 6 Plan 2: Agent Frontmatter and Output Schema Upgrade Summary

**Added --output-fields CLI argument, ## Output Schema section, and removed @xml-rule.md from all 7 SubagentStop agents**

## Performance

- **Duration:** 2.1 min
- **Started:** 2026-02-13T05:56:57Z
- **Completed:** 2026-02-13T05:59:06Z
- **Tasks:** 1
- **Files modified:** 7

## Accomplishments

- Added `--output-fields "agent,status,artifacts,reason"` to SubagentStop command in all 7 agent frontmatters
- Replaced old `## Completion` section with new `## Output Schema` section including Fields table in all 7 agents
- Removed `@.claude/rules/xml-rule.md` reference from all 7 agent bodies
- Updated "Signal Completion" process step text in 4 agents (model-researcher, backend-researcher, frontend-researcher, research-summarizer) to reference Output Schema section
- Standardized error XML to use `<artifacts/>` self-closing element across all agents (previously had `<error_context>` and `<delegate_to>` fields that are not part of the validated schema)

## Task Commits

Each task was committed atomically:

1. **Task 1: Update 7 existing SubagentStop agents with --output-fields and ## Output Schema** - `d0f5605` (feat)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs` - Added --output-fields, ## Output Schema, removed @xml-rule.md

## Decisions Made

- **Uniform core fields for all agents:** All 7 agents get `agent,status,artifacts,reason` as their --output-fields value. Per-agent extension fields (like `error_context`, `delegate_to`) were intentionally removed from the error XML examples since they are not part of the validated field set. These can be re-added as per-agent extensions in Phases 7-8.
- **Self-closing artifacts in errors:** Error examples use `<artifacts/>` instead of omitting the element, ensuring the validator always finds all 4 required fields even in error responses.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- All 7 existing SubagentStop agents now have self-contained XML output contracts
- The remaining 7 agents without SubagentStop hooks (model-designer, backend-developer, frontend-developer, integration-testing, e2e-testing, git-manager, deployment) will be addressed in Plan 06-03
- Plan 06-03 can proceed to scope xml-rule.md since agents no longer depend on it for output format guidance

## Self-Check: PASSED

- FOUND: all 7 agent template files
- FOUND: 06-02-SUMMARY.md
- FOUND: d0f5605 (task 1 commit)

---
*Phase: 06-agent-xml-delegation-protocol*
*Completed: 2026-02-13*
