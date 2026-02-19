---
phase: quick-5
plan: 01
subsystem: templates
tags: [handlebars, bash, claude-hooks, path-resolution]

# Dependency graph
requires: []
provides:
  - "Correct relative path resolution for inline Bash code blocks in 7 template files"
affects: [resume, research, proposal, archive, apply, config, agents]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Inline Bash code blocks use relative paths (not $CLAUDE_PROJECT_DIR) since the env var is only available in hook execution context"

key-files:
  created: []
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs"

key-decisions:
  - "Frontmatter command: lines left untouched -- $CLAUDE_PROJECT_DIR is correctly set during hook execution (PreToolUse, PostToolUse, Stop)"
  - "os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd()) patterns left untouched -- they already have correct fallback"
  - "Inline Bash code blocks switched to relative paths since they execute via the Bash tool where $CLAUDE_PROJECT_DIR is unset"

patterns-established:
  - "Inline Bash scripts in command/agent markdown bodies must use relative paths, not $CLAUDE_PROJECT_DIR"

# Metrics
duration: 1.8min
completed: 2026-02-16
---

# Quick Task 5: Replace Inline $CLAUDE_PROJECT_DIR with Relative Paths Summary

**15 inline $CLAUDE_PROJECT_DIR references replaced with relative paths across 7 template files, fixing path resolution failures in Bash tool execution**

## Performance

- **Duration:** 1.8 min
- **Started:** 2026-02-16T16:02:04Z
- **Completed:** 2026-02-16T16:03:57Z
- **Tasks:** 1
- **Files modified:** 7

## Accomplishments
- Replaced 15 inline $CLAUDE_PROJECT_DIR references with relative paths across 7 .hbs template files
- Preserved all 12 frontmatter command: lines unchanged (hooks correctly receive $CLAUDE_PROJECT_DIR)
- Preserved all os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd()) fallback patterns unchanged
- Verified with 3 grep checks: no stale inline references, all frontmatter intact, 11 relative python3 paths confirmed

## Task Commits

Each task was committed atomically:

1. **Task 1: Replace inline $CLAUDE_PROJECT_DIR with relative paths in all 7 files** - `2c12ff6` (fix)

## Files Created/Modified
- `resume.md.hbs` - 6 inline path fixes (registry status, sys.path.insert x2, get_tasks.py, test -f x2)
- `research.md.hbs` - 2 inline path fixes (update_state.py, add-spec.py)
- `proposal.md.hbs` - 1 inline path fix (update_state.py)
- `archive.md.hbs` - 1 inline path fix (update_state.py)
- `apply.md.hbs` - 2 inline path fixes (update_state.py, parse_tasks.py)
- `config.md.hbs` - 2 inline path fixes (resolve_tier.py show, resolve_tier.py sync)
- `AGENTS.md.hbs` - 1 inline path fix (judospec_registry.py status)

## Decisions Made
- Frontmatter command: lines left untouched -- $CLAUDE_PROJECT_DIR is correctly set during hook execution
- os.environ.get fallback patterns left untouched -- they already have correct fallback to os.getcwd()
- All inline Bash code blocks switched to relative paths since they execute via the Bash tool where $CLAUDE_PROJECT_DIR is unset

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- All 7 template files now use correct relative paths in inline code blocks
- No further action needed

---
*Quick Task: 5-replace-all-inline-bash-claude-project-d*
*Completed: 2026-02-16*
