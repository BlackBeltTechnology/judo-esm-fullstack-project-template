---
phase: 26-research-incrementality
plan: 02
subsystem: tooling
tags: [research, delta, domain-selection, handlebars, askuserquestion]

requires:
  - phase: 26-research-incrementality
    provides: "research_delta.py delta computation script and ## Files Analyzed sections in researchers"
  - phase: 25-web-researcher
    provides: "Web researcher agent and Step 5b web topic detection in research.md.hbs"
provides:
  - "Step 3.5: Domain selection with unified AskUserQuestion (delta hints + web topics)"
  - "Step 3.6: No-delta UX with Force/Merge/Cancel options"
  - "Delta-aware Step 7 dispatch injecting file lists into researcher prompts"
  - "Conditional Step 5b skip when Step 3.5 already handled web topics"
  - "selected_domains scoping for non-global append mode"
affects: [research-command, incremental-research]

tech-stack:
  added: []
  patterns: [unified-domain-selection, delta-aware-dispatch, conditional-step-skip]

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs"

key-decisions:
  - "Domain selection (Step 3.5) runs BEFORE scaffold (Step 4) to avoid creating empty scaffolds if user cancels"
  - "Web topic confirmation from Phase 25 (Step 5b) is merged into the unified selection prompt for non-global append mode, but preserved separately for global/replace/merge modes"
  - "Step 3.6 Force re-analyze sets force_full flag -- researchers get all source files, not delta list"
  - "Step 3.6 Switch to merge seamlessly changes research_mode and skips scaffold step"
  - "selected_domains scoping only applies to non-global append mode; other modes dispatch all detected domains (existing behavior)"

patterns-established:
  - "Conditional step execution: step_3_5_ran flag controls Step 5b skip"
  - "Unified multiSelect: domain researchers + web topics in single AskUserQuestion with delta context"
  - "Delta-aware dispatch: researcher prompts include file lists based on delta status"

requirements-completed: [RSCH-01, RSCH-02, RSCH-03, RSCH-04]

duration: 10min
completed: 2026-03-03
---

# Plan 26-02: Research Command Domain Selection + Delta-Aware Dispatch Summary

**Added delta-aware domain selection, no-delta UX flow, and focused researcher dispatch to the research command for incremental append mode**

## Performance

- **Duration:** 10 min
- **Started:** 2026-03-03
- **Completed:** 2026-03-03
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments
- Step 3.5 adds domain selection with unified AskUserQuestion combining domain researchers (with delta hints like "Backend (3 new/changed files)") and Phase 25 web topics in a single prompt
- Step 3.6 handles the all-unchanged case with Force re-analyze / Switch to merge / Cancel options and per-domain context display
- Step 7 now injects delta file lists into researcher prompts for focused analysis in append mode
- All researcher and web researcher prompts include "Include a ## Files Analyzed section" instruction
- Step 5b conditionally skips when Step 3.5 already handled web topics (avoiding duplicate prompts)
- Global, replace, and merge modes remain completely unchanged

## Task Commits

Each task was committed atomically:

1. **Task 1: Add domain selection, no-delta check, and delta-aware dispatch** - `8679269` (feat)

## Files Created/Modified
- `.claude/commands/judospec/research.md.hbs` - Added Steps 3.5, 3.6, modified Step 5b and Step 7/7b

## Decisions Made
- Domain selection runs before scaffold (Step 4) to prevent empty scaffolds on Cancel
- Force re-analyze passes full source file lists (not delta), set via force_full flag
- Step 5b uses step_3_5_ran flag to conditionally skip for non-global append mode

## Deviations from Plan

None - plan executed exactly as written

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 26 is complete -- incremental research with delta detection, domain selection, and focused dispatch is fully implemented
- Phase 27 (Discuss Auto-Research) can build on this foundation

---
*Phase: 26-research-incrementality*
*Completed: 2026-03-03*
