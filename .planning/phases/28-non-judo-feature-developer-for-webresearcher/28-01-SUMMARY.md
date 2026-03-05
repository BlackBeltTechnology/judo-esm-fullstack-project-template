---
phase: 28-non-judo-feature-developer-for-webresearcher
plan: 01
subsystem: tooling
tags: [agent, guard-hook, context-injection, judospec-pipeline]

# Dependency graph
requires:
  - phase: 25-web-researcher-agent
    provides: web research pipeline and research/web/ directory convention
provides:
  - judo-external-developer agent template with sonnet model and dontAsk permissions
  - external_developer_guard.py with Bash whitelist and JUDO blocklist enforcement
  - directory suffix glob convention in context_files.py for dynamic file inclusion
affects: [28-02 proposal-writer-integration, backpropagator, apply-command]

# Tech tracking
tech-stack:
  added: []
  patterns: [directory-suffix-glob-convention, bash-whitelist-guard]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-external-developer.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/external_developer_guard.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/context_files.py.hbs

key-decisions:
  - "External developer guard uses whitelist-only Bash enforcement (14 allowed commands) rather than blocklist-only approach for defense-in-depth"
  - "Directory suffix convention (entries ending with /) in context_files.py globs *.md files at runtime for dynamic web research topics"
  - "Agent has no JUDO-specific skills -- all model context arrives via research.md summary and detailed task descriptions"

patterns-established:
  - "Bash whitelist guard pattern: BASH_WHITELIST tuple + JUDO_BLOCKLIST tuple for agent-specific command restrictions"
  - "Directory suffix convention: AGENT_CONTEXT entries ending with / trigger sorted glob of *.md files in get_existing_files()"

requirements-completed: [EXTDEV-01, EXTDEV-02, EXTDEV-03]

# Metrics
duration: 3min
completed: 2026-03-05
---

# Phase 28 Plan 01: Core Agent Template and Guard Summary

**judo-external-developer agent with Bash whitelist guard and directory-suffix glob context injection for non-JUDO feature implementation**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-05T11:56:43Z
- **Completed:** 2026-03-05T11:59:29Z
- **Tasks:** 2
- **Files modified:** 3

## Accomplishments
- Created judo-external-developer agent template (129 lines) with correct frontmatter: sonnet model, dontAsk permission, guard_model_read + external_developer_guard PreToolUse, track_files PostToolUse, format_agent_decision SubagentStop
- Created external_developer_guard.py (118 lines) with 14-command Bash whitelist, 5-pattern JUDO blocklist, and .model file protection via guard_common imports
- Extended context_files.py with judo-external-developer AGENT_CONTEXT entry including research.md and research/web/ directory suffix, plus directory suffix glob convention in get_existing_files()

## Task Commits

Each task was committed atomically:

1. **Task 1: Create external developer agent template and guard hook** - `dc5aa79` (feat)
2. **Task 2: Extend context_files.py with external developer entry and directory suffix glob** - `20d8c41` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-external-developer.md.hbs` - External developer agent template with frontmatter, competencies, limitations, output schema
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/external_developer_guard.py.hbs` - Guard hook with Bash whitelist, JUDO blocklist, .model protection
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/context_files.py.hbs` - Added judo-external-developer entry and directory suffix glob convention

## Decisions Made
- External developer guard uses whitelist-only Bash enforcement (14 allowed commands) rather than blocklist-only approach, providing defense-in-depth alongside the JUDO blocklist
- Directory suffix convention in context_files.py uses sorted glob to ensure deterministic ordering of web research files
- Agent has no JUDO-specific skills or docs -- gets all model context through research.md summary and detailed task descriptions from proposal-writer

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Agent template ready for dispatch by apply command (reads agent: field from tasks.md)
- Guard hook ready for PreToolUse enforcement
- Context injection ready for judo-external-developer context assembly
- Plan 28-02 can proceed with proposal-writer integration and backpropagator mapping

## Self-Check: PASSED

- All 3 created files exist on disk
- Both task commits (dc5aa79, 20d8c41) found in git log

---
*Phase: 28-non-judo-feature-developer-for-webresearcher*
*Completed: 2026-03-05*
