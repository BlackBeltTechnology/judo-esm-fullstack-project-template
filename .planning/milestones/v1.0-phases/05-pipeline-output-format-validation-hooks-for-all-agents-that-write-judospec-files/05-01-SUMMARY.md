---
phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files
plan: 01
subsystem: hooks
tags: [python, posttooluse, validation, exit-2-feedback, judospec]

# Dependency graph
requires:
  - phase: 02-agent-creation
    provides: Agent templates defining output formats for research, proposal, verification files
  - phase: 04-apply-execution-engine
    provides: Pipeline file structures (tasks.md YAML, verification.md, backpropagation protocol)
provides:
  - 5 PostToolUse validator Python scripts for all judospec pipeline file formats
  - validators/ directory under .claude/hooks/judospec/
affects: [05-02 (hook registration and frontmatter wiring)]

# Tech tracking
tech-stack:
  added: []
  patterns: [PostToolUse exit-2 feedback validators, parse_hook_input with tool_input.content, multi-file dispatch by suffix]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/researcher-validator.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/summarizer-validator.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/proposal-writer-validator.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/verifier-validator.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/backpropagator-validator.py.hbs
  modified: []

key-decisions:
  - "Validators fail open on JSON parse errors (exit 0) unlike guards that fail closed"
  - "Content validated via tool_input.content not filesystem reads -- avoids race conditions"
  - "Content emptiness check placed before dispatch to prevent false positives on empty content"

patterns-established:
  - "PostToolUse validator pattern: parse_hook_input -> match path suffix -> validate content -> exit 2 with stderr feedback or exit 0"
  - "Multi-file dispatch: single validator script dispatches on file_path.endswith() for agents that write multiple file types"
  - "Structural invariant validation: backpropagator checks section existence not diffs for append-only protocol"

# Metrics
duration: 2min
completed: 2026-02-10
---

# Phase 5 Plan 1: Validator Scripts Summary

**5 PostToolUse validator Python scripts covering all judospec pipeline file formats with domain-specific section checks, YAML task structure validation, and append-only invariant enforcement**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-10T18:48:45Z
- **Completed:** 2026-02-10T18:51:35Z
- **Tasks:** 2
- **Files created:** 5

## Accomplishments
- Created researcher-validator.py.hbs with 3-way dispatch for model/backend/frontend research files
- Created summarizer-validator.py.hbs that matches aggregated research.md while excluding domain files
- Created proposal-writer-validator.py.hbs with proposal.md section validation and tasks.md YAML structure + T-FINALIZE wiring checks
- Created verifier-validator.py.hbs with acceptance criteria table detection and conditional Gap List enforcement
- Created backpropagator-validator.py.hbs with append-only structural invariant checks and fix task traceability

## Task Commits

Each task was committed atomically:

1. **Task 1: Create researcher-validator.py.hbs and summarizer-validator.py.hbs** - `e1c7816` (feat)
2. **Task 2: Create proposal-writer-validator.py.hbs, verifier-validator.py.hbs, and backpropagator-validator.py.hbs** - `971968b` (feat)

## Files Created/Modified
- `.claude/hooks/judospec/validators/researcher-validator.py.hbs` - Shared validator for model/backend/frontend researchers, dispatches on file path suffix
- `.claude/hooks/judospec/validators/summarizer-validator.py.hbs` - Validator for research.md aggregated summary
- `.claude/hooks/judospec/validators/proposal-writer-validator.py.hbs` - Multi-file validator for proposal.md sections and tasks.md YAML structure
- `.claude/hooks/judospec/validators/verifier-validator.py.hbs` - Validator for verification.md report format with criteria table
- `.claude/hooks/judospec/validators/backpropagator-validator.py.hbs` - Validator for append-only proposal.md and fix tasks in tasks.md

## Decisions Made
- Validators fail open on JSON parse errors (exit 0) -- unlike guards that fail closed, validators should not waste agent tokens on unhelpful errors when input cannot be parsed
- Content validated via tool_input.content not filesystem reads -- avoids race conditions and latency
- Content emptiness check placed before dispatch logic to prevent running validation functions on empty strings

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Fixed content emptiness check ordering in proposal-writer and backpropagator validators**
- **Found during:** Task 2
- **Issue:** The `not content` check was placed after the dispatch (validation function call), meaning validation would run on empty content and produce false positive errors
- **Fix:** Moved `not content` check before the dispatch logic in both proposal-writer-validator.py.hbs and backpropagator-validator.py.hbs
- **Files modified:** proposal-writer-validator.py.hbs, backpropagator-validator.py.hbs
- **Verification:** Both files pass Python syntax check; empty content now exits 0 before validation
- **Committed in:** 971968b (part of Task 2 commit)

---

**Total deviations:** 1 auto-fixed (1 bug)
**Impact on plan:** Bug fix necessary for correctness. No scope creep.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 5 validator scripts are ready for Plan 02 which will handle hook registration in fullstack-project.yaml and agent frontmatter wiring
- No blockers or concerns

## Self-Check: PASSED

All 5 validator files found on disk. Both task commits (e1c7816, 971968b) verified in git log.

---
*Phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files*
*Completed: 2026-02-10*
