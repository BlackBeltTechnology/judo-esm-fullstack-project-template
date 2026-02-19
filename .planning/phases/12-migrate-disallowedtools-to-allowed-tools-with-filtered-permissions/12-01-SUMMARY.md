---
phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions
plan: 01
subsystem: permissions
tags: [allowed-tools, disallowedTools, command-frontmatter, docwriter, permission-migration]

# Dependency graph
requires: []
provides:
  - "6 JUDOSPEC command templates migrated from disallowedTools to allowed-tools with per-command Task filters"
  - "Docwriter command-template.md teaches allowed-tools format with generic examples"
  - "Docwriter agent-template.md teaches tools: + permissionMode: dontAsk pattern"
affects: [12-02, 12-03, 12-04]

# Tech tracking
tech-stack:
  added: []
  patterns: [allowed-tools allowlist in command frontmatter, Task(agent-name) filter syntax for agent spawning]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
    - .claude/skills/docwriter/command-template.md
    - .claude/skills/docwriter/agent-template.md

key-decisions:
  - "Per-command Task filters list exactly the agents each command can spawn"
  - "Config command gets explicit allowed-tools: Bash (previously bare frontmatter)"
  - "Docwriter templates use generic examples (not JUDOSPEC-specific) per locked decision"
  - "Agent template teaches tools: + permissionMode: dontAsk as the standard pattern"

patterns-established:
  - "allowed-tools: YAML list in command frontmatter replaces deprecated disallowedTools blocklist"
  - "Task(agent-name, ...) filter syntax restricts which agents a command can spawn"

requirements-completed: [PERM-01, PERM-03]

# Metrics
duration: 2min
completed: 2026-02-17
---

# Phase 12 Plan 01: Command Permission Migration Summary

**Migrated 6 JUDOSPEC commands from disallowedTools blocklist to explicit allowed-tools allowlist with per-command Task filters, and updated docwriter skill templates to teach the new permission format**

## Performance

- **Duration:** 2 min
- **Started:** 2026-02-17T09:17:32Z
- **Completed:** 2026-02-17T09:20:00Z
- **Tasks:** 2
- **Files modified:** 8

## Accomplishments
- All 5 pipeline commands (apply, research, proposal, archive, resume) migrated from disallowedTools to allowed-tools with per-command tool lists and Task agent filters
- Config command received explicit allowed-tools: Bash (previously had no tool restrictions in frontmatter)
- Docwriter command-template.md updated with allowed-tools in frontmatter example and Optional Fields table
- Docwriter agent-template.md updated to teach tools: + permissionMode: dontAsk, removed all disallowedTools references

## Task Commits

Each task was committed atomically:

1. **Task 1: Migrate 5 pipeline commands + config to allowed-tools format** - `98b746c` (feat)
2. **Task 2: Update docwriter skill templates for new permission format** - `70a3744` (feat)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Replaced disallowedTools with allowed-tools including Task filter for 8 agents
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` - Replaced disallowedTools with allowed-tools including Task filter for 4 researchers
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` - Replaced disallowedTools with allowed-tools including Task filter for proposal-writer
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs` - Replaced disallowedTools with Bash + AskUserQuestion
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` - Replaced disallowedTools with Bash/AskUserQuestion/TaskCreate/TaskUpdate/TaskList
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs` - Added allowed-tools: Bash to previously bare frontmatter
- `.claude/skills/docwriter/command-template.md` - Added allowed-tools to frontmatter example and Optional Fields table
- `.claude/skills/docwriter/agent-template.md` - Switched to tools: + dontAsk pattern, removed all disallowedTools references

## Decisions Made
- Per-command Task filters list exactly the agents each command dispatches (not a shared superset)
- Config command gets explicit allowed-tools: Bash even though it had no previous disallowedTools
- Docwriter templates use generic examples (Task(worker-agent-name)) per CONTEXT.md locked decision
- Agent template teaches permissionMode: dontAsk as standard for restricted agents

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- All 6 JUDOSPEC command templates now use allowed-tools format
- Plans 02-04 can proceed to migrate agent frontmatter (tools: + permissionMode: dontAsk) and simplify guard hooks
- Zero disallowedTools references remain in commands or docwriter skill directory

## Self-Check: PASSED

All 8 modified files verified present. Both task commits (98b746c, 70a3744) verified in git log.

---
*Phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions*
*Completed: 2026-02-17*
