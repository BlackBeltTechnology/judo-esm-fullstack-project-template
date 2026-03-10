---
phase: 27-discuss-auto-research
plan: 01
subsystem: tooling
tags: [proposal-writer, design-scaffold, priority-classification, gap-questions, xml-schema]

# Dependency graph
requires:
  - phase: 26-research-incrementality
    provides: "Established researcher agent patterns and research artifacts"
provides:
  - "Priority-tagged gap_questions XML schema (<priority>high|low</priority>)"
  - "Self-Answer Mode (Finalization) in proposal-writer for delegated questions"
  - "Source attribution field in design scaffold Decision Template"
  - "Rewritten DISC-01 through DISC-04 requirements reflecting priority-based approach"
affects: [27-02-discuss-orchestrator]

# Tech tracking
tech-stack:
  added: []
  patterns: [priority-based question classification, self-answer delegation, source attribution]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/design-scaffold.md.hbs
    - .planning/REQUIREMENTS.md

key-decisions:
  - "Priority element added as sibling of <text>, <options>, <context>, <domain> in existing <question> schema"
  - "Self-Answer Mode section placed after Convergence, before Custom Implementation Boundary"
  - "Source field placed after Domain as last field in Decision Template"

patterns-established:
  - "Priority classification heuristic: architecture/entity/data-flow/security = high; UI/naming/cosmetic = low"
  - "Self-answer grounding: answers must reference research artifacts, prefer JUDO conventions > simpler > more standard"

requirements-completed: [DISC-01, DISC-02, DISC-03, DISC-04]

# Metrics
duration: 2min
completed: 2026-03-03
---

# Phase 27 Plan 01: Discuss Auto-Research (Proposal Writer + Scaffold) Summary

**Priority-tagged gap questions, self-answer finalization mode, and Source attribution in proposal-writer and design scaffold**

## Performance

- **Duration:** 2 min
- **Started:** 2026-03-03T14:09:43Z
- **Completed:** 2026-03-03T14:12:13Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Proposal-writer gap_questions XML now includes `<priority>high|low</priority>` per question with classification heuristic
- New Self-Answer Mode (Finalization) section enables proposal-writer to answer delegated questions grounded in research
- Design scaffold Decision Template includes `**Source:** [User | Claude's discretion]` for downstream reviewers
- DISC-01 through DISC-04 requirements rewritten to reflect priority-based approach (no researcher spawning)

## Task Commits

Each task was committed atomically:

1. **Task 1: Add priority classification and self-answer mode to proposal-writer** - `ee3c57a` (feat)
2. **Task 2: Update design scaffold with Source field and rewrite DISC requirements** - `6af01d0` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` - Added priority classification to gap analysis instructions, priority element to XML schema example, Self-Answer Mode section, updated Fields table
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/design-scaffold.md.hbs` - Added Source field to Decision Template
- `.planning/REQUIREMENTS.md` - Rewrote DISC-01 through DISC-04 for priority-based question flow

## Decisions Made
- Priority element added as a sibling of existing `<question>` children (not a wrapper) -- minimal schema change
- Self-Answer Mode section placed between Convergence and Custom Implementation Boundary -- natural flow in the document
- Source field is last in Decision Template (after Domain) -- least disruptive to existing structure

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Proposal-writer schema ready for Plan 02 (discuss orchestrator) to consume `<priority>` tags
- Design scaffold Source field ready for proposal-writer to populate during finalization
- DISC requirements aligned with actual implementation approach for traceability

## Self-Check: PASSED

All files exist, all commits verified.

---
*Phase: 27-discuss-auto-research*
*Completed: 2026-03-03*
