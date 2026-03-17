---
phase: 29-catalog-script-infrastructure
plan: 01
subsystem: infra
tags: [git, sparse-checkout, bash, handlebars, blueprint-cache, judo-blueprint]

# Dependency graph
requires: []
provides:
  - fetch_blueprint_cache function in judo.sh.hbs (Handlebars-guarded)
  - gitignore entry for judospec/.blueprint-cache/
  - Sparse-clone infrastructure for judo-blueprint catalog content
affects: [blueprint-searcher-agent, proposal-writer-enhancement, developer-agent-enhancement]

# Tech tracking
tech-stack:
  added: [git sparse-checkout, git filter blob:none]
  patterns: [Handlebars-guarded bash functions, graceful degradation on fetch failure]

key-files:
  created: []
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/gitignore

key-decisions:
  - "SSH URL hardcoded (git@github.com:BlackBeltTechnology/judo-blueprint.git) -- no HTTPS fallback"
  - "Always fetch develop branch -- no version pinning to judo-version.properties"
  - "Graceful degradation on fetch failure -- warning to stderr, return 0, do not block generate-root"
  - "Cache wiped and re-fetched on every generate-root -- no incremental updates"

patterns-established:
  - "Handlebars-guarded function pattern: wrap entire function definition in {{# if (shouldGenerateAgentCli) }}...{{/if}}"
  - "Sparse-checkout allowlist pattern: explicitly list included paths, everything else excluded"
  - "generate-root exit code preservation: capture mvnd exit code, run post-steps, exit with captured code"

requirements-completed: [SCRIPT-01, SCRIPT-02, SCRIPT-03, SCRIPT-04]

# Metrics
duration: 2min
completed: 2026-03-10
---

# Phase 29 Plan 01: Catalog Script Infrastructure Summary

**Sparse-clone fetch function in judo.sh.hbs pulls model-blueprints/, best-practices/, and query-catalog.py from judo-blueprint develop into judospec/.blueprint-cache/ at generate-root time**

## Performance

- **Duration:** 2 min
- **Started:** 2026-03-10T08:50:38Z
- **Completed:** 2026-03-10T08:52:08Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments
- Added `fetch_blueprint_cache` function to judo.sh.hbs with git sparse-checkout of judo-blueprint (SSH, develop branch)
- Guarded function definition and call site with `{{# if (shouldGenerateAgentCli) }}` -- only present when generateAgentCli=true
- Added `judospec/.blueprint-cache/` to static gitignore (always present, prevents cache from being committed)
- Sparse-checkout allowlists only model-blueprints/, best-practices/, and query-catalog.py -- excludes tests/, pom.xml, .github/, agent-docs/, README.md, PROGRESS.md
- Graceful degradation: fetch failure prints warning to stderr and returns 0, never blocks generate-root
- Build verification: mvn clean install passes, build artifacts contain expected content

## Task Commits

Each task was committed atomically:

1. **Task 1: Add blueprint cache gitignore entry and judo.sh fetch function** - `99622ca` (feat)
2. **Task 2: Build verification** - no source changes (verification-only task)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` - Added fetch_blueprint_cache function (sparse-clone of judo-blueprint) and call in generate-root section, both Handlebars-guarded
- `judo-esm-fullstack-project-template-root/src/main/resources/gitignore` - Added judospec/.blueprint-cache/ exclusion entry

## Decisions Made
- SSH URL hardcoded per user decision (no HTTPS fallback, developers have SSH keys)
- develop branch always (no version pinning -- latest catalog content at generation time)
- Graceful degradation chosen: fetch failure prints warning, returns 0, does not block generate-root
- Cache is completely wiped and re-fetched each time (rm -rf then fresh clone) -- simplicity over incremental
- Used plain variable (not `local`) for `generate_exit` in generate-root block since it's not inside a function

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Blueprint cache infrastructure complete -- consumer projects will have judospec/.blueprint-cache/ populated after generate-root (when generateAgentCli=true)
- query-catalog.py will be available at judospec/.blueprint-cache/query-catalog.py for agent queries
- Ready for Phase 30 (Blueprint Searcher Agent) to build agent that queries the cache
- No blockers

## Self-Check: PASSED

- judo.sh.hbs: FOUND
- gitignore: FOUND
- 29-01-SUMMARY.md: FOUND
- commit 99622ca: FOUND

---
*Phase: 29-catalog-script-infrastructure*
*Completed: 2026-03-10*
