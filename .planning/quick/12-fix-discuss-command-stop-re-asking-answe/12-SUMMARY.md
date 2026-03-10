---
phase: quick-12
plan: 01
subsystem: judospec
tags: [discuss, gap-analysis, priority-classification, design-decisions]

# Dependency graph
requires:
  - phase: quick-11
    provides: judospec config.json path updates
provides:
  - "No-re-ask behavior for discuss command dispatch prompts"
  - "Priority definitions (high=cascading/hard-to-reverse, low=localized/easy) in all gap analysis prompts"
  - "Step 3.2b to load existing design.md decisions before dispatching"
affects: [judospec-discuss, judo-proposal-writer]

# Tech tracking
tech-stack:
  added: []
  patterns: ["existing_decisions serialization from design.md before dispatch", "priority definitions injected into all gap analysis prompts"]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs"

key-decisions:
  - "Priority definitions based on blast radius: high = cascades through JUDO generation pipeline, low = localized to src/custom or single config files"
  - "existing_decisions is an orchestrator-level concept (not Handlebars variable) -- orchestrator reads design.md and serializes Decision entries"

patterns-established:
  - "IF/END IF conditionals in dispatch prompts for optional context injection"

requirements-completed: [QUICK-12]

# Metrics
duration: 2min
completed: 2026-03-09
---

# Quick Task 12: Fix Discuss Command -- Stop Re-Asking Answered Questions

**Added existing design.md decision injection, no-re-ask instructions, and JUDO-specific priority definitions to all three discuss command dispatch prompts**

## Performance

- **Duration:** 2 min
- **Started:** 2026-03-09T11:01:00Z
- **Completed:** 2026-03-09T11:02:54Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Added Priority Definitions section (before Step 3) defining high-priority as decisions cascading through JUDO's ESM generation pipeline and low-priority as localized changes in src/custom or config files
- Added Step 3.2b to load existing design.md `#### Decision:` entries into `existing_decisions` variable before any dispatch
- Injected priority definitions + existing decisions + no-re-ask instructions into pre-proposal mode dispatch prompt (Step 3.3)
- Injected priority definitions + existing decisions + no-re-ask instructions into post-proposal mode dispatch prompt (Step 3.3)
- Injected priority definitions + prior session decisions from design.md into expand deeper dispatch prompt (Step 4.2)

## Task Commits

Each task was committed atomically:

1. **Task 1: Add design.md pre-read, no-re-ask instructions, and priority definitions to all dispatch prompts** - `d4e8607` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs` - Added Priority Definitions section, Step 3.2b for existing decisions loading, and injected priority defs + existing decisions + no-re-ask into 3 dispatch prompts

## Decisions Made
- Priority definitions use JUDO-specific blast radius: high = model-level decisions (entity shape, relations, TOs, operations) that propagate to backend SDK + REST + React; low = localized changes (single button label, one tooltip, one hook's internal logic)
- `existing_decisions` is orchestrator-level pseudocode (IF/END IF blocks) since the file is .hbs but these conditionals are runtime instructions for the orchestrator, not Handlebars template variables

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Verification Results

- "Priority Definitions" count: 4 (section header + 3 dispatch prompts) -- PASS (>= 3)
- "existing_decisions" count: 8 (definition step + 3 dispatch prompts with conditionals) -- PASS (>= 4)
- "do NOT re-ask" count: 4 (3 new + 1 pre-existing in expand deeper) -- PASS (>= 3)
- Handlebars expression count: 0 (unchanged from baseline) -- PASS (no syntax broken)

---
*Quick Task: 12*
*Completed: 2026-03-09*
