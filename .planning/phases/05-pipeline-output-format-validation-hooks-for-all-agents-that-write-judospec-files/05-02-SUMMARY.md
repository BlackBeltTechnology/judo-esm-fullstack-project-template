---
phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files
plan: 02
subsystem: hooks
tags: [yaml-frontmatter, posttooluse, hook-wiring, fullstack-project-yaml, hook-conventions]

# Dependency graph
requires:
  - phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files
    plan: 01
    provides: 5 PostToolUse validator Python scripts in validators/ directory
  - phase: 02-agent-creation
    provides: Agent templates with hooks frontmatter structure
provides:
  - All 7 pipeline agent templates wired with PostToolUse validator hooks
  - 5 validator scripts registered in fullstack-project.yaml for template generation
  - Validator Hooks (feedback) category documented in hook-conventions.md
affects: []

# Tech tracking
tech-stack:
  added: []
  patterns: [PostToolUse dual-hook pattern (track_files + validator), Validator hook registration pattern in fullstack-project.yaml]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/docs/hook-conventions.md.hbs

key-decisions:
  - "Researchers get new PostToolUse section; pipeline agents append validator alongside existing track_files.py"
  - "Validator Hooks documented as 4th hook category distinct from guards, tracking, and utility"

patterns-established:
  - "Dual-hook PostToolUse pattern: track_files.py (always exit 0) + validator (may exit 2) under same Write matcher"
  - "Validator registration follows identical pattern to guard registrations: rwxrwx---, actorTypeBased false, shouldGenerateAgentCli condition"

# Metrics
duration: 2min
completed: 2026-02-10
---

# Phase 5 Plan 2: Hook Wiring and Registration Summary

**5 validator hooks wired into 7 agent frontmatter templates, registered in fullstack-project.yaml, and documented as new Validator Hooks (feedback) category in hook-conventions.md**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-10T18:54:04Z
- **Completed:** 2026-02-10T18:56:33Z
- **Tasks:** 2
- **Files modified:** 9

## Accomplishments
- Wired PostToolUse validator hooks into all 7 pipeline agent templates (3 researchers with new section, 4 pipeline agents with appended hook)
- Registered all 5 validator scripts in fullstack-project.yaml with correct permission, actorTypeBased, and conditionExpression
- Added Validator Hooks (feedback) category to hook-conventions.md with convention table, implementation requirements, and current hooks list
- Updated exit code reference to clarify PostToolUse exit 2 feedback behavior

## Task Commits

Each task was committed atomically:

1. **Task 1: Add PostToolUse validator hooks to all 7 agent frontmatter templates** - `7b3e032` (feat)
2. **Task 2: Register validators in fullstack-project.yaml and update hook-conventions.md.hbs** - `c5d5efd` (feat)

## Files Created/Modified
- `.claude/agents/judo-model-researcher.md.hbs` - Added new PostToolUse section with researcher-validator.py
- `.claude/agents/judo-backend-researcher.md.hbs` - Added new PostToolUse section with researcher-validator.py
- `.claude/agents/judo-frontend-researcher.md.hbs` - Added new PostToolUse section with researcher-validator.py
- `.claude/agents/judo-research-summarizer.md.hbs` - Appended summarizer-validator.py alongside track_files.py
- `.claude/agents/judo-proposal-writer.md.hbs` - Appended proposal-writer-validator.py alongside track_files.py
- `.claude/agents/judo-verifier.md.hbs` - Appended verifier-validator.py alongside track_files.py
- `.claude/agents/judo-change-backpropagator.md.hbs` - Appended backpropagator-validator.py alongside track_files.py
- `fullstack-project.yaml` - 5 validator registration entries added after guard hooks section
- `.claude/docs/hook-conventions.md.hbs` - New Validator Hooks section + exit code reference update

## Decisions Made
- Researchers get a new PostToolUse section (they had none before); pipeline agents append validator as second hook under existing Write matcher
- Validator Hooks documented as distinct 4th category in hook-conventions.md, placed between Tracking and Utility sections

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Phase 5 is now fully complete: all 5 validators created (Plan 01) and wired/registered (Plan 02)
- All judospec pipeline agents will validate output format on every Write tool call
- No blockers or concerns

## Self-Check: PASSED

All 9 modified files found on disk. Both task commits (7b3e032, c5d5efd) verified in git log.

---
*Phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files*
*Completed: 2026-02-10*
