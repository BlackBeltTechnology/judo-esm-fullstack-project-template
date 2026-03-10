---
phase: 34-lazy-blueprint-cache-fetch-script
plan: 01
subsystem: agent-infrastructure
tags: [python, git, sparse-clone, blueprint-cache, lazy-fetch, agent-cli]

# Dependency graph
requires:
  - phase: 29-catalog-script-infrastructure
    provides: query-catalog.py, blueprint cache path convention (judospec/.blueprint-cache/)
  - phase: 30-blueprint-searcher-agent
    provides: blueprint-searcher agent, proposal.md Step 3a flow
  - phase: 31-proposal-writer-enhancement
    provides: proposal.md.hbs Step 3a blueprint search integration
provides:
  - ensure_blueprint_cache.py lazy-fetch script (idempotent, --refresh flag)
  - Reverted judo.sh.hbs (no fetch_blueprint_cache bash function)
  - blueprint-rule.md Cache Prerequisite section covering all developer agents + verifier
  - proposal.md.hbs Step 3a using ensure script instead of test -d
affects:
  - judo-model-designer, judo-backend-developer, judo-frontend-developer, judo-verifier (via blueprint-rule.md)
  - proposal.md orchestrator (Step 3a)

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Lazy-fetch pattern: idempotent Python script exits 0 immediately if cache exists, clones on first use"
    - "Git sparse-checkout via subprocess with cwd= parameter (no cd needed)"
    - "Per-directory validation: warn to stderr but exit 0 (only total clone failure exits 1)"

key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/ensure_blueprint_cache.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs

key-decisions:
  - "ensure_blueprint_cache.py is idempotent: exits 0 immediately if cache exists (no network cost on subsequent calls)"
  - "blueprint-rule.md Cache Prerequisite section added at top: single-file change propagates to all four developer/verifier agents"
  - "blueprint_searcher_guard blocks all Bash except query-catalog.py list, so ensure call stays at orchestrator level (proposal.md Step 3a) only"
  - "judo.sh.hbs reverted clean via git checkout develop -- path (removes both fetch_blueprint_cache function and call)"
  - "Stale DOC-MISMATCH-01 fixed: blueprint-rule.md line previously claimed guards check cache existence (incorrect); now instructs ensure script"

patterns-established:
  - "Pattern: lazy-fetch via dedicated ensure script before any query-catalog.py invocation"
  - "Pattern: orchestrator (proposal.md) calls ensure script before dispatching specialized agents that need cache"

requirements-completed: [LAZY-01, LAZY-02, LAZY-03, LAZY-04]

# Metrics
duration: 3min
completed: 2026-03-10
---

# Phase 34 Plan 01: Lazy Blueprint Cache Fetch Script Summary

**Lazy blueprint cache fetch via idempotent ensure_blueprint_cache.py sparse-clone script, replacing eager judo.sh fetch with on-demand population wired into blueprint-rule.md and proposal.md**

## Performance

- **Duration:** 3 min
- **Started:** 2026-03-10T15:17:11Z
- **Completed:** 2026-03-10T15:19:42Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments

- Reverted judo.sh.hbs to develop branch (removes 46-line fetch_blueprint_cache bash function and its call at generate-root)
- Created ensure_blueprint_cache.py.hbs with idempotent sparse-clone logic, --refresh flag, and graceful degradation on failure
- Wired all blueprint-accessing developer agents and verifier via Cache Prerequisite section in blueprint-rule.md.hbs
- Fixed proposal.md.hbs Step 3a to call ensure script instead of test -d cache existence check
- Fixed DOC-MISMATCH-01: blueprint-rule.md no longer claims guards check cache existence

## Task Commits

Each task was committed atomically:

1. **Task 1: Revert judo.sh.hbs and create ensure_blueprint_cache.py.hbs script with yaml registration** - `f7db272` (feat)
2. **Task 2: Wire blueprint-rule.md.hbs and proposal.md.hbs to call ensure script** - `a5bd3a7` (feat)

**Plan metadata:** (final docs commit below)

## Files Created/Modified

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/ensure_blueprint_cache.py.hbs` - New lazy-fetch Python script: idempotent sparse-clone of judo-blueprint with --refresh flag
- `judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` - Reverted to develop branch (no fetch_blueprint_cache function)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Added ensure_blueprint_cache.py registration entry
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs` - Added Cache Prerequisite section; fixed stale generate-root guidance
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` - Step 3a now calls ensure_blueprint_cache.py instead of test -d

## Decisions Made

- ensure_blueprint_cache.py uses CLAUDE_PROJECT_DIR env var (falls back to cwd) to resolve cache path -- same pattern as judospec_registry.py.hbs
- No --base-dir parameter added: cache path is project convention, hardcoded as judospec/.blueprint-cache/
- blueprint_searcher_guard blocks all Bash except query-catalog.py list: ensure call must stay at orchestrator level (proposal.md), not inside the searcher agent
- Cache Prerequisite section placed at the very top of blueprint-rule.md.hbs so agents see it before any workflow instructions

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 34 complete: blueprint cache is now lazy-fetched on first agent use
- All blueprint-accessing agents (model-designer, backend-developer, frontend-developer, verifier) get ensure-call via blueprint-rule.md
- proposal.md orchestrator calls ensure script before dispatching blueprint-searcher agent
- judo.sh remains a clean build tool with no agent infrastructure concerns

## Self-Check: PASSED

All created files exist on disk. Both task commits (f7db272, a5bd3a7) verified in git log.

---
*Phase: 34-lazy-blueprint-cache-fetch-script*
*Completed: 2026-03-10*
