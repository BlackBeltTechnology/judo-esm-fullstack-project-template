---
phase: 06-agent-xml-delegation-protocol
plan: 01
subsystem: hooks
tags: [python, argparse, xml-validation, subagent-stop, fail-open]

# Dependency graph
requires:
  - phase: 05-pipeline-apply-command
    provides: format-agent-decision.py v1.0 with XML generation
provides:
  - Generic XML validator hook with --output-fields CLI support
  - Presence-only validation pattern for agent XML output
  - Fail-open validation with <validation_warnings> stdout output
affects: [06-02-agent-frontmatter, 06-03-xml-rule-scoping]

# Tech tracking
tech-stack:
  added: [argparse CLI parsing, xml.etree.ElementTree validation]
  patterns: [CLI-driven field validation, transcript JSONL scanning, fail-open validation]

key-files:
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/format-agent-decision.py.hbs

key-decisions:
  - "Hook becomes pure validator -- zero XML generation, zero agent-specific logic"
  - "--output-fields CLI argument is sole source of truth for expected fields"
  - "Transcript JSONL scanning with defensive multi-path content extraction"
  - "Warnings output as <validation_warnings> XML to stdout, not stderr"

patterns-established:
  - "CLI-driven validation: hook behavior controlled entirely by CLI args, not hardcoded dicts"
  - "Fail-open on all paths: every error condition exits 0 with optional warning"
  - "Transcript scanning: reverse-order JSONL reading with multiple content field fallbacks"

# Metrics
duration: 1.1min
completed: 2026-02-13
---

# Phase 6 Plan 1: Generic XML Validator Hook Summary

**Rewrote format-agent-decision.py from hardcoded XML generator into a generic presence-only validator with --output-fields CLI argument and transcript JSONL scanning**

## Performance

- **Duration:** 1.1 min
- **Started:** 2026-02-13T05:53:19Z
- **Completed:** 2026-02-13T05:54:29Z
- **Tasks:** 1
- **Files modified:** 1

## Accomplishments

- Complete rewrite of format-agent-decision.py.hbs from 174-line XML generator to 166-line generic validator
- Removed all agent-specific logic: AGENT_ARTIFACTS dict, format_xml_result(), get_artifacts_for_agent(), determine_status(), judospec_registry import
- Added argparse with --output-fields CLI argument as sole source of truth for expected XML fields
- Added find_agent_xml() that scans agent transcript JSONL in reverse order with defensive multi-path content extraction
- Added validate_xml() for presence-only field checking (no type/enum/structure validation)
- Added format_warnings_xml() producing `<validation_warnings>` XML stdout output
- Every code path exits 0 (fail-open) -- 4 exit points, all sys.exit(0)

## Task Commits

Each task was committed atomically:

1. **Task 1: Rewrite format-agent-decision.py as generic validator** - `730526d` (feat)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` - Completely rewritten: XML generator replaced with generic presence-only validator using --output-fields CLI argument

## Decisions Made

- **Pure validator, zero generation:** Removed all XML generation capability. Hook only validates what agents produce, never creates XML on their behalf.
- **--output-fields as CLI arg:** Using argparse to parse comma-separated field names from the command string in agent frontmatter. This makes the hook fully generic -- adding new agents requires zero hook changes.
- **Defensive transcript scanning:** Tries .content, .message.content, and .text paths when reading JSONL entries. Handles list-type content (Claude API format) by joining text items. Scans in reverse so most recent agent_result wins.
- **Warnings as XML:** Outputs `<validation_warnings>` XML to stdout so orchestrator can programmatically detect issues. Only outputs when there ARE warnings -- clean stdout when validation passes.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Hook is ready to be referenced by all 14 agent frontmatters with per-agent --output-fields values (Plan 02)
- Hook accepts any field list via CLI, so Plan 02 can add SubagentStop hooks to all agents immediately
- Plan 03 can scope xml-rule.md to commands-only now that the hook no longer needs agent-specific knowledge

## Self-Check: PASSED

- FOUND: format-agent-decision.py.hbs
- FOUND: 06-01-SUMMARY.md
- FOUND: 730526d (task 1 commit)

---
*Phase: 06-agent-xml-delegation-protocol*
*Completed: 2026-02-13*
