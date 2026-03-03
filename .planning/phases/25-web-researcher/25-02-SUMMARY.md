---
phase: 25-web-researcher
plan: 02
subsystem: tooling
tags: [web-researcher, research-command, template-manager, summarizer, handlebars-template]

# Dependency graph
requires:
  - phase: 25-web-researcher
    plan: 01
    provides: "judo-web-researcher agent, guard hook, scaffold templates, validator support"
provides:
  - "Research command auto-detects external topics and dispatches web researchers"
  - "Template_manager MANIFEST includes web research entries with slug-based paths"
  - "Research summarizer aggregates web research into ## Web Research section"
affects: [26-research-incrementality]

# Tech tracking
tech-stack:
  added: []
  patterns: [auto-detect-confirm-dispatch, per-topic-parallel-web-research]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-research-summarizer.md.hbs

key-decisions:
  - "Web topic auto-detection uses AskUserQuestion with multiSelect for user confirmation before dispatching"
  - "Probe function skips web MANIFEST entries and uses glob for dynamic slug-based web research files"
  - "One scaffold call per topic with --slug flag to set the slug path variable for web research files"

patterns-established:
  - "Auto-detect-confirm-dispatch: scan topic text, confirm with user, spawn parallel agents per confirmed item"
  - "Per-topic parallel web research: each web researcher gets one topic, all run in parallel"

requirements-completed: [WEB-02]

# Metrics
duration: 4min
completed: 2026-03-03
---

# Phase 25 Plan 02: Web Researcher Pipeline Integration Summary

**Research command auto-detects external topics, dispatches parallel web researchers with AskUserQuestion confirmation, and summarizer aggregates web findings into unified research.md**

## Performance

- **Duration:** 4 min
- **Started:** 2026-03-03T11:46:18Z
- **Completed:** 2026-03-03T11:50:07Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Extended research command with Steps 5b (auto-detect external topics) and 7b (spawn web researchers) plus updated summarizer/display steps
- Added web research MANIFEST entry with slug-based output path and updated probe to glob existing web files
- Updated research summarizer with web research inputs, output format, aggregation process, and output schema examples

## Task Commits

Each task was committed atomically:

1. **Task 1: Extend research command with web researcher auto-detection and dispatch** - `e45cd00` (feat)
2. **Task 2: Update research summarizer to handle web research files** - `b9fa22f` (feat)

## Files Created/Modified
- `.claude/commands/judospec/research.md.hbs` - Added judo-web-researcher to allowed-tools, Step 5b (auto-detect), Step 7b (spawn web researchers), updated Steps 8-9
- `.claude/scripts/template_manager.py.hbs` - Added web research MANIFEST entry, updated probe_research() with glob-based web file detection
- `.claude/agents/judo-research-summarizer.md.hbs` - Added web research inputs, ## Web Research output section, web domain in XML schema, model+web example

## Decisions Made
- Web topic auto-detection uses AskUserQuestion with multiSelect for user confirmation -- user can add, remove topics, or skip web research entirely
- Probe function skips the web MANIFEST entry (which has a `{slug}` placeholder) and instead globs `web-*.md` in the web directory for existing file detection
- Each web topic gets its own scaffold call with `--slug <topic-slug>` to generate the correct output path, reusing the existing slug path variable mechanism

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Web researcher pipeline fully integrated: auto-detect, confirm, scaffold, dispatch, summarize
- Phase 26 (Research Incrementality) can build on this foundation

## Self-Check: PASSED

All 3 modified files verified on disk. Both commit hashes (e45cd00, b9fa22f) verified in git log.

---
*Phase: 25-web-researcher*
*Completed: 2026-03-03*
