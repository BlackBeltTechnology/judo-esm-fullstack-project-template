---
phase: 08-pipeline-agent-schemas
plan: 03
subsystem: agents
tags: [xml-schema, output-schema, handlebars, planning-agents, proposal-writer, researcher, summarizer]

# Dependency graph
requires:
  - phase: 06-schema-foundation
    provides: "Core 4-field XML schema (agent,status,artifacts,reason) and format-agent-decision.py validator"
  - phase: 07-critical-blocker-agents
    provides: "Three-example Output Schema pattern, --output-fields extension convention"
provides:
  - "proposal-writer XML schema with proposal path field"
  - "Three researcher XML schemas with domain field (model, backend, frontend)"
  - "research-summarizer XML schema with domains_synthesized field"
affects: [09-orchestrator-e2e]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Single-field extension for simple agents (domain, proposal)"
    - "Collection sub-elements for list fields (domains_synthesized > domain)"
    - "Domain field always present even on error for orchestrator tracking"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs"

key-decisions:
  - "Researcher domain field always present even on error -- orchestrator uses it for completion tracking"
  - "Proposal path is a convenience duplicate of artifacts entry -- useful for orchestrator status display"
  - "domains_synthesized uses domain sub-elements matching researcher domain values (model, backend, frontend)"

patterns-established:
  - "Single-field minimal extension: agents with simple tracking needs get one extension field"
  - "Always-present field convention: domain is always present regardless of status for tracking"

# Metrics
duration: 2.5min
completed: 2026-02-13
---

# Phase 8 Plan 3: Planning Agents Output Schema Summary

**Five planning agents extended with role-specific XML fields: proposal path, researcher domain tracking, and domain synthesis listing**

## Performance

- **Duration:** 2.5 min
- **Started:** 2026-02-13T10:09:19Z
- **Completed:** 2026-02-13T10:12:17Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- Proposal-writer extended with `<proposal>` path field and 3-example Output Schema
- All three researcher agents extended with `<domain>` field (model/backend/frontend) and 3-example Output Schemas
- Research-summarizer extended with `<domains_synthesized>` collection field and 3-example Output Schema
- All 5 agents have correct --output-fields strings matching their extension fields

## Task Commits

Each task was committed atomically:

1. **Task 1: Extend proposal-writer and research-summarizer** - `507c3a1` (feat)
2. **Task 2: Extend three researcher agents** - `4109880` (feat)

**Plan metadata:** (pending)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` - Added proposal field to --output-fields and 3-example Output Schema with proposal path
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs` - Added domains_synthesized to --output-fields and 3-example Output Schema with domain sub-elements
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs` - Added domain to --output-fields and 3-example Output Schema with domain=model
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs` - Added domain to --output-fields and 3-example Output Schema with domain=backend
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs` - Added domain to --output-fields and 3-example Output Schema with domain=frontend

## Decisions Made
- Researcher domain field always present even on error -- the orchestrator uses it to track which researcher reported, regardless of success/failure
- Proposal path duplicates the artifacts entry -- it is a convenience field for orchestrator status display (hook handles injection)
- domains_synthesized uses `<domain>` sub-elements that match the researcher domain values (model, backend, frontend) for consistency

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 5 planning agents now have role-specific XML extensions following Phase 7 conventions
- Plan 08-04 (operational agents: backpropagator + git-manager + doc updates) can proceed
- Phase 9 orchestrator updates can consume these fields when ready

## Self-Check: PASSED

All 5 modified agent files exist. Both task commits verified (507c3a1, 4109880). SUMMARY.md created.

---
*Phase: 08-pipeline-agent-schemas*
*Completed: 2026-02-13*
