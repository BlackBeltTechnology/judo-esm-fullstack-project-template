---
phase: quick-3
plan: 01
subsystem: scripts
tags: [python, yaml-parser, tasks.md, orchestration, activeForm]

# Dependency graph
requires:
  - phase: quick-1
    provides: apply.md.hbs Step 7 verification fix (related apply.md changes)
provides:
  - parse_tasks.py.hbs standalone YAML task parser
  - activeForm derivation for TaskCreate calls
  - Reusable task parser for resume, backpropagation skills
affects: [apply-command, resume-command, backpropagation]

# Tech tracking
tech-stack:
  added: []
  patterns: [external-script-delegation, gerund-derivation]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs

key-decisions:
  - "Error output to stderr with JSON format matching get_tasks.py pattern"
  - "activeForm derived via verb-to-gerund mapping with Working on fallback"
  - "Multi-word verbs (set up) checked before single-word verbs via reverse-length sort"

patterns-established:
  - "External script delegation: apply.md delegates YAML parsing to standalone script instead of inline Python"
  - "Verb-to-gerund mapping: VERB_GERUND_MAP dict for converting imperative subjects to progressive form"

# Metrics
duration: 3.5min
completed: 2026-02-13
---

# Quick Task 3: parse_tasks.py Standalone YAML Parser Summary

**Standalone parse_tasks.py script extracts inline YAML parser from apply.md Step 4, adds verb-to-gerund activeForm derivation, and registers as reusable script template**

## Performance

- **Duration:** 3.5 min
- **Started:** 2026-02-13T10:41:53Z
- **Completed:** 2026-02-13T10:45:27Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Created parse_tasks.py.hbs standalone script following get_tasks.py.hbs pattern
- Added activeForm derivation with 21-verb gerund mapping (Implement -> Implementing, Set up -> Setting up, etc.)
- Replaced ~35-line inline Python block in apply.md.hbs Step 4 with single script call
- Registered script in fullstack-project.yaml with conditionExpression shouldGenerateAgentCli()
- Maven build passes (44s)

## Task Commits

Each task was committed atomically:

1. **Task 1: Create parse_tasks.py.hbs script** - `7a43476` (feat)
2. **Task 2: Register script in fullstack-project.yaml and update apply.md.hbs Step 4** - `4623b95` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs` - Standalone Python script: parses tasks.md YAML, derives activeForm, outputs JSON
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Added parse_tasks.py registration entry
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Step 4 now calls external script instead of inline Python

## Decisions Made
- Error output goes to stderr (matching get_tasks.py pattern), not stdout
- activeForm uses verb-to-gerund mapping with "Working on" fallback for unrecognized verbs
- Multi-word verbs (e.g., "set up") sorted by length descending to match before single-word prefixes

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- parse_tasks.py is ready for reuse by resume and backpropagation skills
- apply.md.hbs Step 4 is cleaner and delegates to testable external script

---
*Quick Task: 3*
*Completed: 2026-02-13*
