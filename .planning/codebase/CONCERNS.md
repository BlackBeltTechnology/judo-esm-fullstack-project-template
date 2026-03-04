# Codebase Concerns

**Analysis Date:** 2026-02-26

## Tech Debt

**Openspec/Judospec Gap Closure Missing:**
- Issue: The judospec template does NOT use gap closure after proposal if the user re-runs `/judospec:proposal` or uses `/judospec:discuss`
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` (lines 147-206), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs` (lines 171-184, 332-365), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` (lines 63-109)
- Impact: When users re-run proposal, the system enters "revise mode" that INSERTS GAP markers into existing proposal.md but does NOT resolve them automatically. The discuss command provides interactive category-based gap resolution, but this is a separate manual step. Users must explicitly run `/judospec:discuss` to resolve gaps via Q&A. Re-running proposal multiple times accumulates unresolved GAP markers without automatic closure.
- Fix approach: This is by design - the workflow separates gap identification (proposal revise mode) from gap resolution (discuss command). No fix needed unless automatic gap closure after proposal re-run is desired. Current design gives users control over when to engage in interactive Q&A vs. manual gap filling.

**Task Tool Model Parameter Broken:**
- Issue: Claude Code's Task tool `model` parameter is non-functional; runtime model tier switching impossible
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/PROJECT.md` (line 120), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/milestones/v1.1-MILESTONE-AUDIT.md` (line 28)
- Impact: Cannot switch agent models dynamically at runtime. Agents run on build-time frontmatter model assignments only.
- Fix approach: Workaround implemented using build-time frontmatter + `resolve_tier.py` for display/logging. Wait for Claude Code to fix Task tool model parameter support, then migrate to runtime tier switching.

**Orphaned Session Storage:**
- Issue: Task storage may be ephemeral (tied to Claude Code conversation context), making judospec sessions disappear between conversations
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/debug/orphaned-judospec-session.md`
- Impact: Users cannot resume changes across conversation boundaries. Running `/judospec:resume` after closing and reopening Claude Code fails with `session_not_found` error. Registry entry exists but task storage doesn't persist.
- Fix approach: Investigate storage mechanism in `get_tasks.py` and `judospec_registry.py`. If storage uses Claude Code native APIs (ephemeral), migrate to file-based task persistence (e.g., `.judospec/sessions/<change-id>/tasks.json`).

**No Autodetect for Missing judo_cli.jar:**
- Issue: When running judo-model-developer, missing `judo_cli.jar` causes cryptic failures
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/2026-02-26 TODO.md` (lines 8-9)
- Impact: Users must manually diagnose and run `judo.sh` to generate `application/model/target/judo_cli.jar`
- Fix approach: Add detection to judo-model-developer agent: check if `judo_cli.jar` exists, if not, delegate to user with instructions to run `./judo.sh` inside the application directory before retrying.

**Pending Todos After Resume Not Surfaced:**
- Issue: Resume command does not check for pending todos; user must manually remember to check after context restoration
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/STATE.md` (line 46)
- Impact: Resumed sessions may miss critical next actions stored in `.planning/todos/` directory
- Fix approach: Enhance `resume.md.hbs` to list pending todos after restoring change context and suggest next action.

**Custom Operation File Placement Not Enforced in Docs:**
- Issue: Backend developer agent docs do not explicitly prohibit writing to `.generated-files` paths for custom operations
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/STATE.md` (line 45)
- Impact: Developers may unknowingly place custom operations in generated directories, causing checksum conflicts on rebuild
- Fix approach: Add explicit prohibition in `agent-docs/backend` matching skill enforcement language for custom operation file placement.

## Known Bugs

**Guard Hooks Fail-Open on Parse Errors (FIXED):**
- Symptoms: Prior to v1.0 phase 01, JSON parse errors in guard hooks would allow tool execution instead of blocking
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/milestones/v1.0-phases/01-guard-hardening/01-RESEARCH.md` (lines 136-179)
- Trigger: Malformed JSON input to guard hook
- Workaround: Fixed in v1.0 phase 01 - all guards now fail-closed with `block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")`

**Failed Task Cascade-Fail Not Implemented:**
- Symptoms: Claude Code's native task system only checks if blocker is `completed`, not if it is `error` or `stuck`
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/.planning/research/PITFALLS.md` (lines 21-27)
- Trigger: Task fails but dependent tasks still unblock
- Workaround: Track per-task retry count; mark as failed after 2 retries and cascade-fail dependents

## Security Considerations

**Environment Variables in Templates:**
- Risk: Template files (.hbs) generate code that references environment variables; accidental hardcoding of secrets possible
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/deployment/application-config.md.hbs` (lines 32, 325, 399), multiple `.env` references throughout docs
- Current mitigation: Documentation emphasizes `.env` files for secret storage; `.env*` files gitignored by default; strict forbidden_files policy in mapper agents prevents reading `.env` contents
- Recommendations: Add pre-commit hook to scan generated projects for hardcoded API keys (regex patterns: `sk-...`, `pk_...`, AWS access keys). Add validation to template_manager.py to block writes containing secret-like patterns.

**.generator-ignore File Permissions:**
- Risk: `.generator-ignore` is gitignored by default but must be force-added with `git add -f` when modified
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-git-manager.md.hbs` (lines related to .generator-ignore), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs` (generator_ignore annotation)
- Current mitigation: judo-git-manager agent has specific guard allowing `-f` flag ONLY for `.generator-ignore` files; documentation in agent instructions
- Recommendations: Add verification step to ensure `.generator-ignore` modifications are committed before phase completion.

**Inline Python in Templates:**
- Risk: Python code embedded in Handlebars templates (.hbs files contain Python scripts as strings)
- Files: Multiple `.py.hbs` files across `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/` and hooks directories (82 Python template files)
- Current mitigation: v1.1 phase 15 aimed to extract inline Python but some remain; strict guard hooks validate all writes
- Recommendations: Complete Python extraction to separate `.py.hbs` files for easier security auditing and syntax validation.

## Performance Bottlenecks

**Large Template Files:**
- Problem: Some template files exceed 2000 lines (frontend/advanced-patterns.md.hbs: 2149 lines, e2e-testing/model-screen-layout.md.hbs: 1355 lines)
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/frontend/advanced-patterns.md.hbs` (2149 lines), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/e2e-testing/model-screen-layout.md.hbs` (1355 lines)
- Cause: Comprehensive documentation in monolithic files
- Improvement path: Split large docs into focused sub-documents with index files; use `@include` directives for composition; improves agent context loading and user navigation

**judospec_registry.py Size:**
- Problem: Single registry script handles all change state management (824 lines, 27KB)
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs`
- Cause: Unified registry with dashboard, phase tracking, next-step logic, and session management
- Improvement path: Extract dashboard generation to separate script; split phase management from session storage; maintain single SQLite DB but decompose operations

**559 Template Files:**
- Problem: Full build processes 559 Handlebars template files
- Files: Entire `judo-esm-fullstack-project-template-root/src/main/resources/` tree
- Cause: Comprehensive code generation archetype for fullstack JUDO applications
- Improvement path: Implement incremental template compilation caching; only rebuild changed templates; consider template dependency graph for selective regeneration

## Fragile Areas

**Judospec Proposal Revise Mode (Category Gap Analysis):**
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` (lines 147-206), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs` (lines 53-310), `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` (lines 91-130)
- Why fragile: Complex state machine with two modes (pre-proposal/post-proposal), iterative category discussion loop with depth tracking, convergence detection via empty `<gap_questions/>` XML, accumulated_answers serialization across multiple dispatches
- Safe modification: Always verify XML parsing of `<gap_questions>` output; test category filter dispatch with accumulated answers; ensure post-proposal finalization step regenerates tasks.md; validate GAP marker insertion vs. resolution distinction
- Test coverage: No automated tests for discuss workflow; Phase 22 verification checked artifact structure but not runtime orchestration logic

**Model Task Sequential Chaining:**
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` (lines 278-320)
- Why fragile: All model-designer tasks MUST form sequential chain regardless of entity relationships; T-VERIFY-MODEL sentinel wiring depends on correct last-task-id in blockedBy; inclusion rule is binary (model tasks exist → include T-VERIFY-MODEL, else omit)
- Safe modification: Never parallelize model tasks even if entities appear independent; always wire T-VERIFY-MODEL.blockedBy to LAST model task only (not all model tasks); validate that ALL code/test tasks include T-VERIFY-MODEL in their blockedBy when model tasks present
- Test coverage: Phase 22 verification confirmed T-VERIFY-MODEL wiring in examples; no automated validation of task dependency graph correctness

**Hook Matcher Regex:**
- Files: Multiple agent frontmatter `matcher:` fields across `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/` (commands and agents)
- Why fragile: Matchers use regex - `"Bash|Write"` fires for both tools, but just `Write` misses Bash calls; dead code in hooks for unmatched tools is common gap source (noted in MEMORY.md)
- Safe modification: Test hook matchers with both positive and negative cases; verify hook fires for all intended tools; remove dead code branches for tools not in matcher; use explicit tool lists not negation patterns
- Test coverage: Manual verification during phase development; no automated hook matcher coverage analysis

**Custom vs Generated File Boundary:**
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` (lines 132-174), multiple developer agents
- Why fragile: Breaking custom-first rule causes checksum conflicts and build failures; generator_ignore annotations easy to forget; `.generator-ignore` file itself must be force-committed
- Safe modification: Always design implementations that write to custom directories first; insert GAP marker if non-custom modification needed; validate generator_ignore annotation presence before creating tasks that touch generated files; test build after any .generator-ignore modification
- Test coverage: Proposal-writer guard blocks non-custom writes during proposal creation; developer agent guards enforce custom paths; no automated end-to-end checksum validation

## Scaling Limits

**Claude Code Task System Ephemerality:**
- Current capacity: Task storage tied to conversation context
- Limit: Sessions cannot persist across conversation boundaries
- Scaling path: Migrate to file-based task persistence in `.judospec/sessions/<change-id>/tasks.json`; maintain compatibility with Claude Code native task APIs for in-session tracking

**SQLite Registry Performance:**
- Current capacity: Single judospec_registry.db file for all change state
- Limit: Concurrent write contention if multiple changes are processed in parallel (not currently supported)
- Scaling path: Use WAL mode (Write-Ahead Logging) for SQLite; add connection pooling; consider per-change database files if multi-change parallelism is added

**Maven Build Time:**
- Current capacity: 38 Java files across 6 modules (helper, common, test, application, root, parent)
- Limit: Clean install time scales linearly with template count (559 templates)
- Scaling path: Implement incremental builds; use Maven build cache; profile template processing bottlenecks

## Dependencies at Risk

**Claude Code Hook System Version Dependency:**
- Risk: Template relies on Claude Code hooks v2 API (documented at code.claude.com); deprecated top-level decision field for PreToolUse
- Files: All guard hooks use `hookSpecificOutput.permissionDecision: "deny"` pattern
- Impact: If Claude Code changes hook API, all 40+ guard/validator/registry hooks break
- Migration plan: Monitor Claude Code changelog; maintain backwards compatibility layer; version hooks with feature detection

**Handlebars Template Engine:**
- Risk: Template uses Handlebars 4.x features (helpers, partials, conditionals)
- Files: All 559 `.hbs` files; custom helper class in `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
- Impact: Handlebars major version changes could break template syntax
- Migration plan: Pin Handlebars version in Maven dependencies; test against Handlebars release candidates before upgrading

## Missing Critical Features

**No Multi-Change Parallelism:**
- Problem: Judospec registry assumes one active change at a time
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` (get-active returns single change)
- Blocks: Cannot work on frontend and backend changes concurrently; cannot pipeline research for next change while applying current change
- Priority: Medium - workaround is to complete one change before starting next

**No Automated Rollback on Apply Failure:**
- Problem: If apply fails mid-execution, partially completed tasks remain committed
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`
- Blocks: Manual git revert needed to undo partial changes
- Priority: Medium - backpropagation-on-resume provides fix-forward path, but rollback would be cleaner for severe failures

**No Visual Diff for Proposal Changes:**
- Problem: When revising proposals with GAP markers, no visual comparison of before/after
- Files: Discuss command produces updated proposal.md but doesn't generate diff artifacts
- Blocks: Users must manually compare versions to understand what changed
- Priority: Low - git diff provides this, but inline diff view would improve UX

## Test Coverage Gaps

**Judospec Orchestrator Workflows:**
- What's not tested: End-to-end discuss workflow (category decomposition → iteration → finalization); proposal revise mode GAP marker insertion; backpropagation-on-resume trigger and continuation
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs`, `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs`, `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` (Step 4b-4e)
- Risk: State machine bugs in multi-dispatch orchestration could leave artifacts in inconsistent state; empty `<gap_questions/>` convergence detection might fail silently
- Priority: High - these are core workflows added in v1.1 phase 22; verification checked artifact structure but not runtime behavior

**Guard Hook Error Paths:**
- What's not tested: Hook behavior on tool input JSON parse errors after fail-closed fix; permissionDecision denial propagation; hook timeout handling
- Files: All 40+ guard hooks in `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/`
- Risk: Regression to fail-open behavior on unexpected input
- Priority: High - security-critical code path

**Template Manager Scaffolding:**
- What's not tested: MANIFEST entry collision detection; scaffold FILL marker preservation on repeated --create calls; output file path resolution with change-id substitution
- Files: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs`
- Risk: Silent overwrites of user-modified scaffold files; incorrect path generation breaking proposal/discuss commands
- Priority: Medium - scaffolding happens early in workflow so failures are visible, but data loss risk exists

**T-VERIFY-MODEL Sentinel Wiring:**
- What's not tested: Validation that T-VERIFY-MODEL is omitted when no model tasks exist; verification that ALL code/test tasks have T-VERIFY-MODEL in blockedBy when model tasks present; detection of broken sequential chain in model tasks
- Files: Task validation logic in proposal-writer agent
- Risk: Incorrect task dependencies cause build-before-model or parallel-model-edits bugs
- Priority: High - core execution correctness depends on this

**Custom vs Generated Boundary Enforcement:**
- What's not tested: End-to-end build failure simulation when generator_ignore annotation is missing; checksum conflict detection; `.generator-ignore` file force-commit verification
- Files: Developer agent generator_ignore handling, git-manager `.generator-ignore` auto-inclusion
- Risk: Silent checksum conflicts break builds on next generator run
- Priority: High - this is the primary failure mode for custom implementations

---

*Concerns audit: 2026-02-26*
