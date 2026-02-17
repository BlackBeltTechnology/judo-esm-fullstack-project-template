# Codebase Concerns

**Analysis Date:** 2026-02-10

## Tech Debt

**Dead Code: `judo-deployment` Agent**
- Issue: Agent exists in `.claude/agents/judo-deployment.md.hbs` but is never spawned by any command or agent. No references in orchestrator flow.
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-deployment.md.hbs`
- Impact: Template bloat, confusing agent reference, `judo-deployment-docs` skill similarly orphaned
- Fix approach: Remove agent file, remove skill registration from `fullstack-project.yaml`, verify no external references (WIP #7 in state.md)

**Incomplete Phase Implementation: `/judospec:apply` Command**
- Issue: Apply command is frontmatter-only (Stop hooks only) with no orchestration body. Missing wave execution, verification loop, and backpropagation logic.
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`
- Impact: Cannot execute implementation tasks, verify model changes, or fix gaps. Apply phase workflow is non-functional.
- Fix approach: Implement full orchestration body per spec (WIP #4 in state.md) — spawns developer agents via Task with task batching, runs model finalize, delegates to judo-verifier, judo-change-backpropagator

**Missing Command: `/judospec:proposal`**
- Issue: Referenced in phase derivation logic but command does not exist (`commands/judospec/proposal.md.hbs`)
- Files: Missing entirely
- Impact: Cannot generate proposal.md + tasks.md from research artifacts. Workflow cannot proceed past research phase.
- Fix approach: Create command file + judo-proposal-writer subagent (WIP #5 in state.md)

**Missing Subagents**
- Issue: Three agents referenced in specs but not created:
  - `judo-verifier` — spawned by apply command for verification (WIP #3)
  - `judo-change-backpropagator` — spawned by apply for gap fixes (WIP #19)
  - `judo-proposal-writer` — spawned by proposal command (WIP #5)
- Files: Not created yet
- Impact: Apply command cannot verify changes or backpropagate failures. Proposal command cannot exist.
- Fix approach: Create three agent templates per specs in openspec/state.md

**Untracked Model Mutations: CLI Changes Not in Registry**
- Issue: `judo-model-designer` uses Bash to invoke `judo-cli.jar` for mutations. The `track_files.py` hook only fires on Write/Edit, so CLI-driven model changes are invisible to registry.
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py.hbs` (lines 49-50: only processes Write/Edit tools)
- Impact: Registry `files_touched` is incomplete for model phases; prevents accurate gap detection during verification
- Fix approach: Add PostToolUse hook on model-designer for Bash+CLI detection OR post-phase scan using `git diff model/` (WIP #9 in state.md)

**Missing Guard Hook: `judo-model-designer`**
- Issue: Agent has full Read/Write/Edit/Bash access with no guards. Should block Write/Edit (model changes via CLI only), allow Bash unrestricted.
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs` (lines 3-7: no hooks registered)
- Impact: Designer could bypass CLI and directly edit .model files, breaking model consistency
- Fix approach: Create `guards/model-designer-guard.py.hbs` PreToolUse hook blocking Write/Edit, register in agent frontmatter (WIP #8 in state.md)

**Orphaned Agent: `judo-e2e-testing`**
- Issue: Agent exists with full tools + skill but no command spawns it (not in `judospec:quick` spawn list, not in apply orchestration)
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-e2e-testing.md.hbs`
- Impact: E2E testing agent is unreachable unless users manually invoke via Task
- Fix approach: Wire into `judospec:quick` or apply orchestration (WIP #16 in state.md) OR document as user-invocable-only pattern

**Unassigned Skills**
- Issue: Two skills exist but no agent loads them:
  - `judo-domain-docs` — from `agent-docs/domain/`, contains diagram generation scripts
  - `judo-agent-documenter` — `.claude/skills/judo-agent-documenter/SKILL.md.hbs`
- Files: Skills registered in `fullstack-project.yaml` but no `skills:` attribute in any agent
- Impact: Skill knowledge is unavailable; scripts in domain-docs cannot be discovered
- Fix approach: Assign to existing agents OR create utility agents OR document as manual-invoke patterns (WIP #17 in state.md)

---

## Known Bugs

**Direct Git Commits in Lifecycle Hooks**
- Issue: `phase-complete.py` and `archive-change.py` directly call `git add -A && git commit` instead of delegating to `judo-git-manager` agent
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` (lines 103-135), `archive-change.py.hbs`
- Symptoms: Auto-commits on feature branches work correctly, but no branch validation, no ticket extraction, no branch policy enforcement
- Workaround: Settings `integration.version_control.auto_commit=false` disables auto-commit entirely
- Fix approach: Replace direct git calls with `judo-git-manager` delegation (WIP #14 in state.md)

**Apply Command Argument Extraction Not Robust**
- Issue: `phase-complete.py` extracts change_id from command arguments via regex on state.md, fragile to formatting changes
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` (lines 41-73)
- Pattern: `re.search(r"##\s*Current\s+Change.*?ID:\s*([^\n\s]+)", content, ...)`
- Impact: If state.md format changes, change_id extraction fails silently
- Fix approach: Use environment variable `JUDOSPEC_CHANGE_ID` passed by orchestrator instead of parsing state.md

---

## Security Considerations

**Subprocess Calls Without Shell Injection Protection**
- Risk: Phase-complete.py and archive-change.py invoke git via `subprocess.run()` with list-based args (safe), but command construction is robust to special characters in change_id
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` (lines 110-124), `archive-change.py.hbs`
- Current mitigation: Arguments passed as list (not shell string), so command injection is blocked
- Recommendation: Add validation on change_id format (should match `^[a-zA-Z0-9_-]+$`) before using in commit messages. Currently accepts any string which could be confusing in git logs.

**JSON Parsing Failures Silent**
- Risk: Multiple hooks silently fail on malformed JSON instead of raising exceptions
- Files: `model-researcher-guard.py.hbs` (line 94), `track_files.py.hbs` (line 39), `inject.py.hbs` (line 86)
- Pattern: `except json.JSONDecodeError: allow_response()` — silently allows tool execution on parse error
- Impact: If hook input is corrupted, restrictions are bypassed instead of being enforced
- Recommendation: Log parse errors to stderr, fail closed (exit 1) instead of silently allowing. For guards, errors should block by default.

**Regex Patterns in Guards Not Anchored**
- Risk: Path validation in guards uses `endswith()` which allows path traversal if not careful
- Files: `model-researcher-guard.py.hbs` (lines 120-121: `file_path.endswith(ALLOWED_SUFFIX)`)
- Current mitigation: `ALLOWED_SUFFIX = "research/model.md"` — only matches exact suffix, no wildcard
- Recommendation: Path should be normalized first: `os.path.normpath(file_path).endswith(allowed_suffix)` to prevent `../research/model.md` tricks

**Environment Variable Dependency on `CLAUDE_PROJECT_DIR`**
- Risk: Multiple scripts assume `CLAUDE_PROJECT_DIR` environment variable is set. If missing, fall back to `os.getcwd()` which may be wrong
- Files: `track_files.py.hbs` (line 18), `judospec_registry.py.hbs` (line 27), phase-complete.py (line 28)
- Impact: If scripts are invoked outside project directory context, they may write to wrong registry location
- Recommendation: Validate that resolved project directory contains expected `.claude/` subdirectory before proceeding

---

## Performance Bottlenecks

**File Tracking Hook Concurrent Access**
- Problem: `track_files.py` updates `files_touched` array in registry without explicit locking
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py.hbs` (lines 69-75: calls `update_files_touched()`)
- Cause: Registry write is wrapped in `execute_with_retry()` but multiple parallel Write/Edit tools could race
- Performance target: <100ms per hook invocation stated in header (line 8)
- Improvement path: Verify `execute_with_retry()` in `judospec_registry.py` uses proper SQLite transaction isolation; add explicit rowlock for deduplication

**Mermaid Hook Regex on Every Bash Command**
- Problem: `inject.py` runs multiple regex checks on every Bash command even when not CLI invocations
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/inject.py.hbs` (lines 28-67)
- Cause: `is_cli_execution()` has 3 separate regex.search() calls; runs for every Bash tool call (including `ls`, `grep`, etc.)
- Impact: <1ms per call but multiplied by frequency of Bash usage
- Improvement path: Optimize by checking for `judo-cli` or `judo_cli` pattern first (most common), exit early

**Model Finalize Sequence Without Streaming**
- Problem: WIP #20 specifies model finalize (validate, transform, validate, save, build) runs sequentially without streaming output
- Files: Referenced in state.md (WIP #20, lines 813-838) but not yet implemented
- Cause: Apply command not yet created
- Impact: Large model builds could stall without user feedback
- Improvement path: Stream build output to `judospec/changes/<id>/logs/build.log` in real-time; return last 20 lines only to orchestrator

---

## Fragile Areas

**Phase Complete Hook State.md Parsing**
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` (lines 41-73)
- Why fragile: Regex-based extraction of change_id from markdown heading depends on exact formatting: `## Current Change` with `ID: <value>` on same paragraph
- Safe modification: Use environment variable instead of parsing; document format clearly; add format validation tests
- Test coverage: No unit tests for regex extraction; could break silently if state.md format evolves

**Git Commit Message Construction**
- Files: `phase-complete.py.hbs` (line 119: `f"judospec: phase complete — {change_id} ({phase})"`), `archive-change.py.hbs`
- Why fragile: change_id is user-provided (from command args or state.md), no validation on format. Could contain quotes, newlines, unicode
- Safe modification: Validate change_id format strictly (alphanumeric + dash/underscore only); add defensive quoting around change_id in commit message
- Test coverage: No validation tests for change_id format

**Settings.json Deep Merge Logic**
- Files: `judospec_registry.py.hbs` (lines 61-94: `_deep_merge()` function)
- Why fragile: Custom dict merge logic with no validation on data types. If user provides malformed settings (e.g., string where dict expected), merge will fail
- Safe modification: Add schema validation using json-schema or pydantic before merging; validate loaded_settings has required keys
- Test coverage: Merge logic tested in unit tests (if they exist) but not validated against actual settings schema

**Hook Input JSON Field Assumptions**
- Files: All hooks assume specific fields: `tool_name`, `tool_input`, `session_id`, `cwd`, `hook_event_name`
- Why fragile: If orchestrator changes field names or structure, hooks silently fail or behave unexpectedly
- Safe modification: Add input validation at start of every hook main(): check for required fields, provide clear error on missing fields
- Test coverage: No integration tests of hook input contracts

---

## Scaling Limits

**Registry Database File-Based Locking**
- Current capacity: Single SQLite database at `~/.claude/judospec/state/registry.db`
- Limit: SQLite's default timeout is ~5 seconds. With many parallel agents writing (feature/WIP #4 apply with 10+ concurrent developers), lock contention could cause retries
- Scaling path: Upgrade to PostgreSQL-backed registry if concurrency exceeds 5 simultaneous writers; add connection pooling; increase `execute_with_retry()` max_retries for higher contention

**Mermaid Output Capture Unbounded**
- Current capacity: Mermaid diagrams captured to `VISUAL_CHANGELOG` artifact via `strip.py` hook
- Limit: No size limits on mermaid output. Large models could produce massive diagrams, filling context window
- Scaling path: Add max size check on mermaid output; truncate gracefully; store full diagrams in separate file, return pointer

**Task Batching In Apply Phase**
- Current capacity: Not yet implemented (WIP #4) but spec proposes creating all tasks via TaskCreate upfront
- Limit: Creating 100+ tasks in single apply command could exhaust context window or orchestrator's task limit
- Scaling path: Implement wave-based task creation (create wave N tasks, wait for completion, then create wave N+1); limit batch size to 10-15 tasks per wave

---

## Dependencies at Risk

**Hardcoded CLI Command Patterns in Guards and Hooks**
- Risk: Multiple guards assume specific `judo-cli.jar` command syntax. If CLI changes subcommand names or flags, guards and regex patterns will break
- Impact: Model researcher agent could be blocked from legitimate CLI commands; mermaid injection could fail silently
- Files: `guards/model-researcher-guard.py.hbs` (lines 73-78: checks for `judo-cli.jar` + `model/` ref), `inject.py.hbs` (lines 42-43: regex for `graphql|query|server|validate` subcommands)
- Migration plan: Maintain compatibility mode in guards (warn on unknown commands, allow by default) OR move guard responsibility to CLI itself (sign commands instead of regex matching)

**Registry Module Import Failure Graceful Degradation**
- Risk: Multiple hooks catch ImportError for `judospec_registry` and silently continue (e.g., phase-complete.py line 32-33)
- Impact: If registry module is missing, all tracking/phase updates are skipped silently; change history is lost
- Migration plan: Make registry module mandatory; fail loudly if unavailable; document setup requirements clearly

**Python 3 Dependency Without Version Pin**
- Risk: Shebang `#!/usr/bin/env python3` assumes python3 is in PATH and version >= 3.7 (for f-strings)
- Impact: Environments with only python2 or python3.6 will fail cryptically
- Migration plan: Pin to python3.9+ in shebang or wrapper; add version check at script start

---

## Missing Critical Features

**Change Verification Loop**
- Problem: No verification step after apply phase completes. Cannot confirm implementation matches proposal acceptance criteria.
- Blocks: Gap detection, backpropagation fixes, user confidence in apply phase
- Impact: Users cannot trust that apply actually produced the desired model state; must manually verify via CLI

**Gap Backpropagation**
- Problem: If verification finds gaps (missing entities, incomplete relations), no automated fix loop exists
- Blocks: Iterative refinement, self-healing apply phase
- Impact: Apply phase is one-shot; if incomplete, user must manually fix or restart entire workflow

**Model Finalize Sequence**
- Problem: Apply orchestrator has no logic to run validate → transform → validate derived → save → build after model tasks complete
- Blocks: Derived model generation (PSM, RDBMS), consistency validation, project build
- Impact: Model changes are never transformed or built; frontend/backend code is never regenerated

**Git Branch Policy Enforcement**
- Problem: Direct git commits in lifecycle hooks have no branch validation. Could commit to `develop` or `main` directly.
- Blocks: Safe CI/CD integration, pull request workflow
- Impact: Without branch policy, risk of committing incomplete changes to main/develop

---

## Test Coverage Gaps

**Guard Hook Error Handling Not Tested**
- What's not tested: Guard hook behavior on malformed JSON input, missing tool_input fields, empty commands
- Files: `guards/model-researcher-guard.py.hbs`, `guards/backend-researcher-guard.py.hbs`, `guards/frontend-researcher-guard.py.hbs`
- Risk: Silent failures on corrupted input; restrictions bypassed unexpectedly
- Priority: High — guards are security-critical

**Mermaid Injection Regex Patterns Not Tested**
- What's not tested: Edge cases like multiline commands, shell variable substitution, `$CLI_JAR` expansion
- Files: `hooks/judospec/mermaid/inject.py.hbs` (lines 28-79)
- Risk: Injection could fail silently on non-standard CLI invocation patterns
- Priority: Medium — feature (not critical, but mermaid feature breaks silently)

**Registry Concurrent Access Not Tested**
- What's not tested: Multiple parallel Write/Edit tool calls updating same change's files_touched array
- Files: `judospec_registry.py.hbs` and `track_files.py.hbs`
- Risk: Race conditions causing incomplete file tracking
- Priority: High — could lose implementation history under parallel execution

**Settings.json Deep Merge Not Tested**
- What's not tested: Merging user settings with defaults, handling of malformed user settings, type mismatches
- Files: `judospec_registry.py.hbs` (lines 61-94)
- Risk: Crashes on invalid settings; defaults not used correctly; type errors at runtime
- Priority: Medium — affects all hooks but has graceful fallback

**Apply Command Orchestration Not Testable**
- What's not tested: Task creation, wave batching, model finalize, verification, backpropagation (all WIP — not implemented yet)
- Files: `commands/judospec/apply.md.hbs` (currently empty body)
- Risk: Complex orchestration logic will be buggy on first implementation; no unit tests planned yet
- Priority: Critical — apply is core feature, needs test suite before release

---

## Architectural Concerns

**Auto-Commit Dependency on User Configuration**
- Concern: Phase-complete and archive hooks auto-commit based on `settings.json` flag, but no validation that git is initialized or branch is valid
- Files: `phase-complete.py.hbs` (lines 103-135), `archive-change.py.hbs`
- Impact: If git repo is not initialized, auto-commit fails silently (logged to stderr only)
- Recommendation: Validate git repo is initialized before attempting commits; fail loudly if repo check fails

**Hook Output Semantics Unclear**
- Concern: Multiple hooks output to stderr AND exit with status code; unclear what happens if stderr output is malformed
- Files: All guard hooks, lifecycle hooks
- Impact: If hook output parsing in orchestrator expects specific format, stderr pollution could break orchestrator
- Recommendation: Document hook output contract explicitly; use structured JSON for all hook responses; separate diagnostic logs from protocol output

**Missing "Disable All Hooks" Circuit Breaker**
- Concern: No way to disable all hooks at once if orchestrator is in bad state. Users must modify settings.json individually.
- Files: `settings.json.hbs` has `auto_commit` flag but no global `enable_hooks` override
- Impact: If hooks are buggy, workflow is blocked until manual intervention
- Recommendation: Add `hooks.enabled: true/false` to settings.json with default `true`; allow override via `JUDOSPEC_DISABLE_HOOKS=1` env var

---

*Concerns audit: 2026-02-10*
