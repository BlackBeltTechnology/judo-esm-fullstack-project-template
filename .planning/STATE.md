---
gsd_state_version: 1.0
milestone: v1.2
milestone_name: Minor-Fixes
status: completed
stopped_at: Plan 28-02 complete -- Phase 28 complete
last_updated: "2026-03-05T12:00:19Z"
last_activity: 2026-03-05 -- Plan 28-02 complete (pipeline integration for judo-external-developer)
progress:
  total_phases: 6
  completed_phases: 6
  total_plans: 12
  completed_plans: 12
---

# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-03-03)

**Core value:** Structured, safe agent orchestration -- sandboxed commands coordinate domain-specific agents with guard hooks, output validators, and context injection.
**Current focus:** v1.2 Minor-Fixes complete -- all 5 phases shipped

## Current Position

Phase: 28 of 28 (Non-Judo Feature Developer for WebResearcher)
Plan: 28-02 complete -- Phase 28 complete (2/2 plans)
Status: Complete
Last activity: 2026-03-05 -- Plan 28-02 complete (pipeline integration for judo-external-developer)

Progress:
- v1.0: 5 phases, 14 plans (shipped 2026-02-11)
- v1.1: 17 phases, 65 plans, 116 tasks (shipped 2026-02-26)
- v1.2: Phase 23 complete (2/2 plans, 4 tasks), Phase 24 complete (2/2 plans, 3 tasks), Phase 25 complete (2/2 plans, 4 tasks), Phase 26 complete (2/2 plans, 3 tasks), Phase 27 complete (2/2 plans, 3 tasks)
- Phase 28 complete (2/2 plans, 4 tasks)
- Total: 28 phases, 93 plans completed

## Performance Metrics

**v1.0 Velocity:**
- Plans: 14 | Execution time: 0.63 hours | Commits: 28 | Files: 39

**v1.1 Velocity:**
- Plans: 65 | Tasks: 116 | Timeline: 12 days (2026-02-13 -> 2026-02-24)
- Commits: 156 (+ 18 quick tasks) | Files: 465 | Lines: +86,867 / -23,605

## Accumulated Context

### Decisions

All v1.0 and v1.1 decisions archived in PROJECT.md Key Decisions table.
Full decision log preserved in `.planning/milestones/v1.1-ROADMAP.md`.

**v1.2 Phase 23:**
- Build Delegation section uses ### heading inside Orchestrator Instructions (consistent with other subsections)
- Guard matrix uses markdown table format referencing actual guard file names
- Step 5b build preflight uses T-E2E-BUILD task ID for verifier dispatch
- E2E BUILD_GUIDANCE says 'use ./judo.sh start' instead of backend's 'use module-level builds' -- E2E agents never do module builds

**v1.2 Phase 24:**
- Config command uses 2-call flow: Call 1 multiSelect for setting selection, Call 2 multi-question for values
- Model tiers grouped as single "Model profile" with quality/balanced/budget presets
- Custom tier input parsed via slash-separated, key:value pairs, or single-model fallback
- No loop after changes -- command stops after updated dashboard display
- CLI jar block message: primary emphasis on "run from project root", secondary on "./judo.sh generate-root"
- Shared check_cli_jar_exists() utility in guard_common.py.hbs for reuse by other guards

**v1.2 Phase 25:**
- Web topic auto-detection uses AskUserQuestion with multiSelect for user confirmation before dispatching
- Probe function skips web MANIFEST entries and uses glob for dynamic slug-based web research files
- One scaffold call per topic with --slug flag to set the slug path variable for web research files
- Validator uses prefix check ('research/web/' in file_path) before existing endswith loop for dynamic topic slugs
- Guard blocks all tools except WebFetch, WebSearch, AskUserQuestion (unconditional), and Write to research/web/ paths

**v1.2 Phase 26:**
- research_delta.py computes per-domain delta by combining registry files_touched (absolute paths normalized to project-relative) and git log --since + git diff --name-only HEAD
- Delta script uses prefix-based domain classification: model/, application/, frontend/src/
- ## Files Analyzed section added to all 4 researcher agents and 8 scaffold templates (## for replace, ### for append)
- Researcher validator warns (exit 0 + stderr) on missing Files Analyzed -- separate code path from required sections (exit 2)
- Step 3.5 (domain selection) runs BEFORE scaffold (Step 4) to avoid empty scaffolds on Cancel
- Unified AskUserQuestion merges domain researchers (with delta hints) and Phase 25 web topics into a single multiSelect prompt
- Step 3.6 no-delta: Force sets force_full=true (full source file lists), Switch changes research_mode to merge, Cancel exits
- Step 5b conditionally skips when Step 3.5 already handled web topics (step_3_5_ran flag)

**v1.2 Phase 27:**
- Priority element added as sibling of <text>, <options>, <context>, <domain> in existing <question> schema -- minimal XML change
- Self-Answer Mode section placed after Convergence, before Custom Implementation Boundary in proposal-writer
- Source field is last in Decision Template (after Domain) -- least disruptive to existing structure
- DISC-01 through DISC-04 rewritten for priority-based question flow (no researcher spawning from discuss)
- Removed category selection step entirely -- questions sorted by priority not grouped by category
- High-priority questions batched up to 4 per AskUserQuestion grouped by category name
- Single expand deeper round after high-priority (not repeated after expansion)
- Low-priority multiSelect for user to pick which to answer; rest auto-delegated
- Single finalization dispatch replaces per-category iteration (2 total vs N+1)
- Override gate with multiSelect on Claude's decisions and re-dispatch on override

**v1.2 Phase 28:**
- External developer guard uses whitelist-only Bash enforcement (14 allowed commands) rather than blocklist-only approach for defense-in-depth
- Directory suffix convention (entries ending with /) in context_files.py globs *.md files at runtime for dynamic web research topics
- Agent has no JUDO-specific skills -- all model context arrives via research.md summary and detailed task descriptions
- External developer gate rule: proposal-writer only assigns judo-external-developer when research/web/ files exist (autonomous, no user confirmation)
- SDD alternative subtext appears at research time only (Step 3.5 and Step 5b), not at proposal or apply time
- Full T-VERIFY-MODEL dependency wiring for external developer tasks, same as other code/test agents

### Pending Todos

1. **Enforce custom operation file placement in backend developer agent docs** (area: tooling)
2. **Make judospec commands check pending todos after resume** (area: judospec)

### Roadmap Evolution

- Phase 28 added: Non-Judo feature developer for WebResearcher

### Blockers/Concerns

None.

## Session Continuity

Last session: 2026-03-05T12:00:19Z
Stopped at: Completed 28-02-PLAN.md -- Phase 28 complete
