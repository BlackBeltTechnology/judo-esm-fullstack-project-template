# Codebase Concerns

**Analysis Date:** 2026-02-13

## Tech Debt

**Dead Code: judo-deployment Agent**
- Issue: Fully implemented agent that no command references
- Files:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-deployment.md.hbs` (158 lines)
  - `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` (registration entries)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/skills/judo-deployment-docs/` (6 documentation files)
- Impact: Bloats template generation, adds maintenance burden, confuses consumers
- Fix approach: Remove agent template, remove fullstack-project.yaml registration (lines 144-146), assess if judo-deployment-docs skill is referenced elsewhere before removal
- Source: `openspec/state.md` line 56, 631-636; marked as WIP #7 Priority P3

**Model-Designer CLI Mutations Untracked**
- Issue: `track_files.py` hook only fires on Write/Edit PostToolUse, so judo-model-designer's CLI-driven model mutations via Bash are not tracked in registry
- Files:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py.hbs` (lines 52-54 filter only Write/Edit)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs` (uses Bash + judo-cli.jar for mutations)
- Impact: Registry files_touched array misses model files changed via CLI, breaking change tracking accuracy
- Fix approach: Three options per `openspec/state.md` lines 646-652:
  - Option A: Add PostToolUse `"Bash"` hook on model-designer that detects `judo-cli.jar` commands and infers modified model files
  - Option B: Track at command level — `judospec:apply` Stop hook scans `model/` for git-changed files
  - Option C: Post-phase scan in `phase-complete.py` using `git diff --name-only` for model/ directory
- Source: `openspec/state.md` WIP #9 Priority P2

**Resume Command: Basic Status vs Rich Dashboard**
- Issue: Current resume command hydrates tasks but lacks rich status display — users can't check progress without restoring session
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs`
- Impact: Limited observability — users need a "just checking" mode to see change status without session restoration
- Fix approach: Phase 11 planned enhancement per `.planning/ROADMAP.md` lines 123-124:
  - Display per-change status (phase, task progress X/Y, files touched, last activity) in dashboard format
  - Add exit option to show status without restoring session
- Source: `.planning/ROADMAP.md` RESUME-01, RESUME-02

## Known Bugs

**None Currently Identified**

No active bugs found in TODO/FIXME/HACK comments. Recent Phase 6-10 work fixed most issues:
- format-agent-decision.py rewritten as generic validator (Phase 6)
- All 14 agents now have structured XML output (Phases 6-8)
- Orchestrators consume structured fields (Phase 9)
- Meta-agent routing complete (Phase 10)

## Security Considerations

**.env File Presence**
- Risk: Environment files may contain secrets in generated consumer projects
- Files: `.env*` files (mentioned in exploration patterns but not directly read per policy)
- Current mitigation: Codebase mapper forbidden_files policy blocks reading .env contents
- Recommendations: Verify fullstack-project.yaml excludes .env from template generation or includes .gitignore coverage

**Guard Hook Coverage**
- Risk: Missing guards on agents could allow unsafe operations
- Files: Current guards exist for:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-designer-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-researcher-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend-researcher-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend-researcher-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/proposal-writer-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backpropagator-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/git-manager-guard.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs` (shared utilities)
- Current mitigation: guard_common.py implements supervision_level enforcement (lines 52-119), .model file protection (lines 19-150), Bash safety checks
- Recommendations: All 8 guards exist and active; supervision_level 2-3 gates mutating tools; model-designer guard blocks Write/Edit correctly (lines 67-72)

## Performance Bottlenecks

**Large Template Files: Frontend Advanced Patterns**
- Problem: Frontend documentation template is unusually large
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/frontend/advanced-patterns.md.hbs` (2149 lines)
- Cause: Comprehensive pattern documentation with many code examples
- Improvement path: Consider splitting into multiple skill documents (e.g., advanced-patterns-state.md, advanced-patterns-forms.md, advanced-patterns-navigation.md) to reduce per-skill load time

**Apply Command Complexity**
- Problem: apply.md.hbs orchestrator is very large with inline logic
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` (848 lines)
- Cause: Comprehensive 11-step orchestration with wave loop, E2E detection, backpropagation
- Improvement path: Some inline Python extracted to scripts (parse_tasks.py completed in quick task #3 per `.planning/STATE.md` line 135), continue extracting complex logic to .claude/scripts/ utilities

**Registry Database Contention**
- Problem: Multiple hooks write to SQLite registry concurrently
- Files:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` (implements retry with exponential backoff lines 96-98)
  - All hooks import judospec_registry module
- Cause: PostToolUse hooks fire frequently during agent execution
- Improvement path: Current exponential backoff (50ms, 100ms, 200ms, 400ms, 800ms max 5 retries) handles contention; monitor for lock timeout errors in production

## Fragile Areas

**Hook Matcher Patterns**
- Files: All agent frontmatter in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/*.md.hbs`
- Why fragile: Matcher uses regex — `"Write"` matches only Write tool, but `"Write|Edit"` matches both; forgetting pipe syntax means hooks don't fire
- Safe modification: Always test matcher patterns; use `"Read|Write|Edit|Bash|Grep"` for comprehensive coverage (see judo-verifier.md.hbs line 14)
- Test coverage: Hook matchers recently updated (Phase 6-10 work) and consistent across agents; researchers use `"Read|Bash|Write|Edit|Grep"`, developers use tool-specific matchers

**Settings.json Consumption Consistency**
- Files: Multiple files reference `.claude/settings.json`:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` (load_settings function lines 77-94)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs` (_load_supervision_level lines 57-68)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` (inline Python read lines 200-213)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` (references settings)
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` (lines 72-73 mention max_iterations, max_concurrent)
- Why fragile: Three different read patterns (judospec_registry.load_settings, guard_common._load_supervision_level, inline Python); schema inconsistency could break one but not others
- Safe modification: Standardize on judospec_registry.load_settings() for all hooks/commands; inline Python in apply.md.hbs is acceptable for commands but hooks should use shared utility
- Test coverage: Phase 11 includes settings consumption audit per `.planning/ROADMAP.md` line 126

**Lifecycle Hook Git Operations**
- Files:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive-change.py.hbs`
- Why fragile: Lifecycle hooks currently perform git operations directly; inconsistent with git-manager delegation pattern used elsewhere
- Safe modification: Refactor to spawn judo-git-manager agent for commit operations instead of direct git commands
- Test coverage: Phase 11 planned standardization per `.planning/ROADMAP.md` line 127: "Lifecycle hooks use git-manager delegation pattern consistently"
- Priority: Medium — current implementation works but breaks delegation pattern

## Scaling Limits

**Agent Count Per Template**
- Current capacity: 14 JUDOSPEC agents registered in fullstack-project.yaml (includes judo-deployment marked for removal = 13 active)
- Limit: No hard limit, but agent frontmatter parsing and hook registration linear with count
- Scaling path: Current architecture supports 20+ agents without changes; beyond that consider agent grouping or lazy loading

**Command Orchestrator Complexity**
- Current capacity: apply.md.hbs handles 11-step pipeline with wave loop, 3 concurrent agents (configurable via settings.json)
- Limit: Single-file orchestrator becomes unmaintainable beyond ~1000 lines
- Scaling path: Continue extracting inline Python to .claude/scripts/ utilities (parse_tasks.py already extracted); consider splitting orchestrator into phases (wave-loop.md, backpropagation.md)

## Dependencies at Risk

**No High-Risk Dependencies**

Project uses stable Maven build system and Handlebars templating. Consumer projects generate with known JUDO framework stack. No deprecated or unmaintained critical dependencies identified.

## Missing Critical Features

**Phase 11 Items**
- Problem: Resume command lacks rich status display
- Blocks: User workflow — can't check change status without full session restore
- Source: `.planning/ROADMAP.md` Phase 11, RESUME-01 and RESUME-02

**Guard Hook for Integration/E2E Testing Agents**
- Problem: judo-integration-testing and judo-e2e-testing lack PreToolUse guards beyond generic supervision
- Blocks: Test agents could theoretically write to wrong directories or mutate source files
- Source: Implicit from guard analysis; integration-testing.md.hbs and e2e-testing.md.hbs hooks only include track_files (PostToolUse) and guard_common supervision

## Test Coverage Gaps

**Hook Matcher Test Coverage**
- What's not tested: Matcher regex patterns not verified programmatically
- Files: All agent frontmatter hooks sections with `matcher:` fields
- Risk: Typo in matcher regex means hook never fires (e.g., `"Write"` instead of `"Write|Edit"` misses Edit calls)
- Priority: Medium — recent Phase 6-10 work standardized matchers, but no automated validation

**Lifecycle Hook Integration Tests**
- What's not tested: phase-complete.py and archive-change.py behavior with concurrent registry updates
- Files:
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs`
  - `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive-change.py.hbs`
- Risk: Edge case where apply command finishes while another hook updates registry could cause data race
- Priority: Low — registry implements retry with exponential backoff, but no explicit integration test

**Settings.json Schema Validation**
- What's not tested: Malformed settings.json handling in all consumers
- Files: All files that call `load_settings()` or inline Python settings reads
- Risk: Invalid JSON or missing required keys could break hooks silently (current implementation uses defaults on error)
- Priority: Low — fail-safe defaults implemented, but no test coverage

---

*Concerns audit: 2026-02-13*
