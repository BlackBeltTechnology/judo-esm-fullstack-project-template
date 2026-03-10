---
phase: 31-proposal-writer-enhancement
plan: "02"
subsystem: agent-hooks
tags: [proposal-writer, blueprint-wiring, guard-hook, validator, bash-access, query-catalog]

# Dependency graph
requires:
  - phase: 30-blueprint-searcher-agent
    provides: Blueprint searcher agent producing <blueprint_context> XML with blueprint IDs and domains
  - phase: 29-catalog-script-infrastructure
    provides: query-catalog.py supporting get and list subcommands with --layer flag
provides:
  - Proposal-writer with guarded Bash access for query-catalog.py get
  - ## Blueprint Wiring workflow section in agent file documenting per-blueprint sequential process
  - Optional blueprints: field in tasks.md YAML (documented and validated)
  - ## Relevant Blueprints table format in proposal.md output
  - proposal_writer_guard.py with validate_bash_command() blocking list, allowing get
  - Backward-compatible validator accepting optional blueprints: list field
affects: [32-developer-agent-enhancement, proposal-writer-usage, tasks-yaml-schema]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Guard hook Bash whitelist (inverted from blueprint-searcher): allow get, block list"
    - "Optional YAML field validation: check only when field present, skip loop when absent"
    - "Per-blueprint sequential wiring workflow: query -> wire -> next"

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/proposal_writer_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/proposal_writer_validator.py.hbs

key-decisions:
  - "PROP-02 (best-practice wiring) deferred to Phase 32 DEV-04 per CONTEXT.md decision -- not implemented"
  - "Guard inverts blueprint-searcher pattern: proposal-writer allows get (implementation details), blocks list (catalog searching)"
  - "blueprints: field is optional and backward compatible -- tasks without it validate unchanged"
  - "Validator is lightweight: only checks non-empty strings, no blueprint ID format enforcement"

patterns-established:
  - "Guard Bash whitelist: reject_shell_metacharacters first, then check command, then block with descriptive message"
  - "Agent blueprint wiring: query-catalog.py get per domain, then annotate/create tasks, then next blueprint"

requirements-completed: [PROP-01, PROP-03]

# Metrics
duration: 3min
completed: 2026-03-10
---

# Phase 31 Plan 02: Proposal-Writer Blueprint Wiring Summary

**Proposal-writer gains guarded Bash access to query-catalog.py get, Blueprint Wiring workflow documentation, and blueprints: field support in tasks.md validator**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-10T13:27:06Z
- **Completed:** 2026-03-10T13:30:23Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Proposal-writer can call `query-catalog.py get <id> --layer <domain>` via guarded Bash (PROP-01, PROP-03)
- Guard hook blocks `query-catalog.py list` and all other Bash commands with descriptive error messages
- Agent file has complete `## Blueprint Wiring` section documenting the per-blueprint sequential workflow
- Agent file documents the optional `blueprints:` YAML field with examples
- Agent file has `## Relevant Blueprints` table format in Proposal Format section
- Validator accepts optional `blueprints:` field while keeping full backward compatibility

## Task Commits

Each task was committed atomically:

1. **Task 1: Add Bash tool and Blueprint Wiring to proposal-writer agent + update guard** - `6a1783f` (feat)
2. **Task 2: Update validator to accept optional blueprints field in tasks.md** - `dda9120` (feat)

**Plan metadata:** (to be committed with SUMMARY.md)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` - Added Bash to tools list, updated second PreToolUse hook matcher to include Bash, added ## Blueprint Wiring section with per-blueprint sequential workflow, added ## Relevant Blueprints table format, updated Constraints note about Bash
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/proposal_writer_guard.py.hbs` - Added reject_shell_metacharacters import, added validate_bash_command() (allows get, blocks list), added Bash dispatch in main() before model file check
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/proposal_writer_validator.py.hbs` - Added blueprints: field validation loop (optional, non-empty string check) after required-field checks and before T-VERIFY-MODEL validation

## Decisions Made
- PROP-02 (best-practice wiring) confirmed deferred to Phase 32 DEV-04 per CONTEXT.md
- Guard pattern inverts blueprint-searcher: proposal-writer allows `get` (needs implementation details), blocks `list` (independent searching is the searcher's role)
- Validator blueprints check is fail-open and lightweight: only validates non-empty string entries, no format enforcement

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Phase 31 Plan 02 complete: proposal-writer is now a full blueprint consumer with guarded get access
- Phase 32 (Developer Agent Enhancement) can now read the `blueprints:` field from tasks.md to query implementation layers
- PROP-02 (best-practice wiring) waiting for Phase 32 DEV-04 implementation

---
*Phase: 31-proposal-writer-enhancement*
*Completed: 2026-03-10*
