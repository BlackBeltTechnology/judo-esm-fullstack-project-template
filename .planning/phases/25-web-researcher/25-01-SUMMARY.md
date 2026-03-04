---
phase: 25-web-researcher
plan: 01
subsystem: tooling
tags: [web-researcher, agent, guard-hook, validator, handlebars-template]

# Dependency graph
requires:
  - phase: 11-researcher-agents
    provides: "Researcher agent pattern (frontmatter, guard hooks, validator, SubagentStop)"
provides:
  - "judo-web-researcher agent template with WebFetch/WebSearch tools"
  - "web_researcher_guard.py guard hook blocking unauthorized tools"
  - "research-web.md and research-web-append.md scaffold templates"
  - "Validator support for research/web/ prefix-based file matching"
affects: [25-02, 26-research-incrementality]

# Tech tracking
tech-stack:
  added: []
  patterns: [prefix-based-validator-matching, web-only-agent-toolset]

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-web-researcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/web_researcher_guard.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-web.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/templates/research-web-append.md.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/researcher_validator.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

key-decisions:
  - "Validator uses prefix check ('research/web/' in file_path) before existing endswith loop -- handles dynamic topic slugs"
  - "Guard blocks all tools except WebFetch, WebSearch, AskUserQuestion (unconditional), and Write to research/web/ paths"

patterns-established:
  - "Prefix-based validator matching: check 'prefix in path' before suffix-based VALIDATORS loop for dynamic filenames"
  - "Web-only agent toolset: WebFetch, WebSearch, Write, AskUserQuestion -- no filesystem tools"

requirements-completed: [WEB-01, WEB-03]

# Metrics
duration: 3min
completed: 2026-03-03
---

# Phase 25 Plan 01: Web Researcher Agent Summary

**Web researcher agent with WebFetch/WebSearch tools, fail-closed guard hook, prefix-based validator matching, and scaffold templates registered in fullstack-project.yaml**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-03T11:39:42Z
- **Completed:** 2026-03-03T11:42:49Z
- **Tasks:** 2
- **Files modified:** 6

## Accomplishments
- Created judo-web-researcher agent with WebFetch/WebSearch as primary tools, no filesystem access
- Created fail-closed guard hook allowing only web tools and Write to research/web/ paths
- Extended shared researcher_validator with prefix-based matching for dynamic web research filenames
- Registered all 4 new templates in fullstack-project.yaml with shouldGenerateAgentCli condition

## Task Commits

Each task was committed atomically:

1. **Task 1: Create web researcher agent, guard hook, and scaffold templates** - `a2f9c30` (feat)
2. **Task 2: Register in fullstack-project.yaml and update researcher_validator.py.hbs** - `ae72a3b` (feat)

## Files Created/Modified
- `.claude/agents/judo-web-researcher.md.hbs` - Web researcher agent definition with WebFetch/WebSearch tools, guard/validator/SubagentStop hooks
- `.claude/hooks/judospec/guards/web_researcher_guard.py.hbs` - Guard hook: allows web tools unconditionally, Write only to research/web/
- `.claude/templates/research-web.md.hbs` - Scaffold template with Summary, Sources, Key Findings sections
- `.claude/templates/research-web-append.md.hbs` - Append template for re-research runs
- `.claude/hooks/judospec/validators/researcher_validator.py.hbs` - Added REQUIRED_SECTIONS_WEB and prefix-based matching
- `fullstack-project.yaml` - 4 new registration entries (agent, guard, 2 templates)

## Decisions Made
- Validator uses prefix-based check (`"research/web/" in file_path`) before the existing `endswith()` loop because web research files have dynamic topic slugs (e.g., `web-react-query.md`) unlike fixed-name domain research files
- Guard is simpler than other researcher guards (no Bash/Read/Grep whitelist logic needed) since web researcher has no filesystem tools

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Web researcher agent is ready for integration into the research command dispatch (Plan 25-02)
- Guard and validator patterns established for prefix-based web research file matching

## Self-Check: PASSED

All 4 created files verified on disk. Both commit hashes (a2f9c30, ae72a3b) verified in git log.

---
*Phase: 25-web-researcher*
*Completed: 2026-03-03*
