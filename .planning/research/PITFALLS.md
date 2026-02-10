# Pitfalls Research

**Domain:** Claude Code agent orchestration — execution pipeline for JUDOSPEC workflow system
**Researched:** 2026-02-10
**Confidence:** HIGH (codebase evidence + official Claude Code docs + community patterns)

## Critical Pitfalls

### Pitfall 1: Wave Execution Creates Zombie Tasks on Partial Failure

**What goes wrong:**
The apply orchestrator creates all tasks from `tasks.md` via `TaskCreate` upfront with `blockedBy` dependencies. If a mid-wave task fails (e.g., model-designer cannot create an entity), downstream tasks remain permanently `pending` because their `blockedBy` dependency is never satisfied. The orchestrator has no mechanism to detect this deadlock: it waits for unblocked tasks, but none will ever unblock.

**Why it happens:**
Claude Code's native task system auto-unblocks tasks when dependencies complete, but has no concept of "dependency failed" propagation. The `blockedBy` mechanism only checks if a blocker is `completed`, not if it is `error` or `stuck`. The WIP #4 spec describes creating all tasks upfront (state.md lines 521-531), which front-loads this risk. Additionally, the `max_iterations` limit (default: 20 from settings.json) may be exhausted polling tasks that will never unblock.

**How to avoid:**
1. Implement failure propagation: when a task fails, the orchestrator must cascade-fail all tasks that transitively depend on it via `blockedBy`. Mark them as `blocked` with a reason referencing the root failure.
2. Use wave-based task creation instead of upfront: create only the current wave's tasks, wait for completion, then create the next wave. This prevents phantom tasks that can never run.
3. Add a deadlock detector: if `TaskList` returns the same set of `pending` tasks across 3 consecutive wave-loop iterations, declare deadlock and escalate to user.
4. Track per-task retry count. If a task fails and is retried 2 times, mark it as `failed` and cascade.

**Warning signs:**
- Orchestrator logs show "No unblocked tasks" repeatedly
- `TaskList` returns tasks stuck in `pending` for multiple iterations
- `max_iterations` limit hit without all tasks completing
- User sees "apply command stopped" with tasks still pending

**Phase to address:**
Apply command implementation (WIP #4) -- must be part of the wave execution loop design, not bolted on afterward.

---

### Pitfall 2: Model Finalize Sequence Runs Too Early or Skips Entirely

**What goes wrong:**
The model finalize sequence (validate -> transform -> validate derived -> save -> build) must run exactly once after ALL model-phase tasks complete but BEFORE code-phase tasks begin. Two failure modes: (a) it runs after each individual model task, wasting 5-10 minutes per redundant build cycle, or (b) the orchestrator misidentifies when "all model tasks" are done and starts code tasks before the build, causing code-gen agents to work against stale generated code.

**Why it happens:**
The `tasks.md` format uses `agent: judo-model-designer` to identify model tasks, but the orchestrator must aggregate across waves to know when the last model task completes. If model tasks span multiple waves (e.g., T1: create enum, T2: create entity that depends on enum), the orchestrator sees model tasks completing in wave 1 and might trigger finalize prematurely -- before T2 even starts. The WIP #20 spec (state.md lines 813-838) describes the sequence but not the trigger condition.

**How to avoid:**
1. Explicitly partition `tasks.md` into model-phase and code-phase groups. The orchestrator processes ALL model-phase tasks to completion before running finalize, then ALL code-phase tasks.
2. Add a sentinel task: `TaskCreate subject: "Model finalize gate" blockedBy: [all model task IDs]`. When this task unblocks, run finalize. Code tasks have `blockedBy` on the finalize gate.
3. Never trigger finalize from a PostToolUse or individual task completion hook -- only from the orchestrator's wave loop when it confirms zero pending model tasks.

**Warning signs:**
- Build failures in code-phase tasks referencing "class not found" or "symbol not found" (stale generated code)
- Multiple validate/transform/build cycles in logs when only one was needed
- Frontend developer agent fails because SDK types don't match model state

**Phase to address:**
Apply command implementation (WIP #4) and model finalize spec (WIP #20) -- these must be designed together.

---

### Pitfall 3: Verification Loop Becomes Infinite Retry Spiral

**What goes wrong:**
The verifier finds gaps, backpropagator creates fix tasks, apply re-executes, verifier finds the SAME gaps (because the fix was wrong or the verification criteria are impossible to satisfy with the current model state), backpropagator creates more fix tasks. The 3-retry limit (WIP #19 spec) prevents literal infinite loops, but 3 full cycles of (fix tasks -> model finalize -> verify) could consume 30+ minutes and enormous context window -- and still fail.

**Why it happens:**
The backpropagator (WIP #19) creates fix tasks based on verification gap descriptions, but it has no memory of what was already tried. If the gap description says "Customer entity missing field X" and the fix attempt creates field X with wrong type, the next verification will report the same gap with the same description. The backpropagator will generate an identical fix task. Additionally, the `stop_hook_active` field in Stop hooks (documented at code.claude.com/docs/en/hooks) warns about exactly this pattern -- hooks continuing execution without checking if they're in a retry loop.

**How to avoid:**
1. Track fix attempt history: each backpropagation attempt must record what was tried (the exact task description + agent + result) and the backpropagator must receive ALL previous attempts as context to avoid repeating the same fix.
2. Implement progressive escalation: attempt 1 is autonomous fix, attempt 2 forces `supervision_level: 2` (user approval before fix), attempt 3 presents the full gap + attempt history and asks the user what to do.
3. Check `stop_hook_active` in the apply command's Stop hook -- if the hook fires while already in a retry from a previous hook, abort the retry cycle.
4. Require that backpropagator fix tasks are structurally different from the original failed tasks (at minimum, different description or different approach).

**Warning signs:**
- Same gap appearing in consecutive `verification.md` files
- Context window compaction happening during apply command (sign of exhaustion)
- Fix tasks with identical descriptions to previously failed tasks
- User waiting 20+ minutes with no visible progress

**Phase to address:**
Verifier agent (WIP #3) and backpropagator agent (WIP #19) -- both need attempt-history tracking from initial design.

---

### Pitfall 4: Parallel Agents Create File Conflicts During Apply

**What goes wrong:**
Wave 3 in the apply execution might spawn `judo-backend-developer` and `judo-frontend-developer` in parallel. Both agents can Write/Edit files. If both try to modify the same file (e.g., a shared configuration, a routing file, or a model file that both need to reference), one agent's Write will overwrite the other's. The `track_files.py` hook records both writes, but the second write silently destroys the first write's content.

**Why it happens:**
Claude Code spawns parallel Task agents in separate execution threads that share the filesystem but have no file-level locking. The `track_files.py` hook is a PostToolUse hook -- it fires AFTER the write, so it cannot prevent conflicts. There is no pre-write conflict detection in the current architecture. The existing `disallowedTools` and guard hooks control WHICH tools agents can use, not WHICH files they can touch (except for researchers, which are path-restricted).

**How to avoid:**
1. Partition file ownership by agent type in `tasks.md`: backend-developer owns `application/app/`, frontend-developer owns `frontend/`, model-designer owns `model/`. Enforce via guard hooks on Write/Edit paths.
2. Add a file-lock table to the registry: when an agent starts a task, register its expected file paths. If another agent's task overlaps, force sequential execution (remove from parallel wave).
3. At minimum, add a conflict detection check AFTER each wave: `git diff --name-only` before and after the wave, flag files modified by multiple agents.
4. For shared files (like pom.xml or configuration), designate a single "owner" agent per wave and pass the shared file as a sequential dependency.

**Warning signs:**
- Git diff shows unexpected file content (lines that should exist are missing)
- Build failures from missing imports or incomplete configurations
- `track_files.py` records multiple writes to the same file in the same wave
- Agent results show "wrote file X" but the file doesn't contain that agent's changes

**Phase to address:**
Apply command implementation (WIP #4) -- file ownership rules must be established when parsing `tasks.md` into waves. Guard hooks for developer agents should enforce path constraints.

---

### Pitfall 5: Git Manager Agent Operates Without Branch Context

**What goes wrong:**
The `judo-git-manager` agent (WIP #14) receives a file list and constructs a commit. But it must also validate branch policy before committing. The planned guard hook blocks commits to `develop`/`main`, but there are edge cases: (a) user is on a detached HEAD (no branch name), (b) branch was switched between task execution and git commit, (c) multiple apply sessions running simultaneously on different branches. The guard hook only checks the branch at commit time, not at task-start time, so the branch could change mid-execution.

**Why it happens:**
The git-manager-guard (WIP #14, state.md lines 695-701) validates branch at PreToolUse time for the `git commit` Bash command. But the apply orchestrator may have been started on a feature branch, and a user or another process could switch branches during the long execution. The guard sees the current branch, not the branch the apply was started on. Additionally, `git add -A` (currently used in phase-complete.py line 110) stages EVERYTHING including unrelated changes -- files from other work, `.claude/` internal state, etc.

**How to avoid:**
1. Capture the branch name at apply-command start and pass it as context to git-manager. The guard should validate against the captured branch, not the current branch.
2. Replace `git add -A` with explicit `git add <specific-files>` using the `files_touched` list from the registry. Never stage files not in the registry.
3. Add a pre-commit sanity check: `git diff --cached --name-only` should only contain files from `files_touched`. If extra files are staged, abort and report.
4. Handle detached HEAD: if no branch is active, git-manager should refuse to commit and ask user to create/checkout a branch.

**Warning signs:**
- Commit includes files not related to the current change
- Commit lands on wrong branch (develop/main instead of feature branch)
- Git status after commit shows unexpected changes still staged
- User sees "Cannot commit directly to develop" error when they expected a feature branch

**Phase to address:**
Git manager agent (WIP #14) -- branch capture and file-scoped staging must be in the initial implementation.

---

### Pitfall 6: Guard Hook Bypass via JSON Parse Failure

**What goes wrong:**
All three researcher guard hooks (model, backend, frontend) contain this pattern: `except json.JSONDecodeError: allow_response()` (model-researcher-guard.py.hbs line 94). If the hook receives malformed JSON input, it silently ALLOWS the tool call instead of blocking it. This means a corrupted or truncated stdin pipe bypasses all guard restrictions. The agent could write to any file or run any Bash command.

**Why it happens:**
The defensive pattern was chosen to "not block the agent on malformed input" (comment on line 94). This makes sense for non-security hooks (like track_files), but is backwards for security guards. The CONCERNS.md already flags this (line 92-93), but no fix is in the WIP list. This same pattern exists or will be replicated in the planned model-designer-guard (WIP #8) and git-manager-guard (WIP #14).

**How to avoid:**
1. Guards must fail closed: `except json.JSONDecodeError: block_response("Guard received malformed input -- blocking for safety")`. Log the error to stderr for debugging.
2. Non-security hooks (track_files, mermaid inject) can fail open (allow on error).
3. Establish a convention: all files named `*-guard.py` fail closed, all other hooks fail open. Document this in the Handlebars template comments.
4. Add input validation before accessing nested fields: check `tool_name` exists, check `tool_input` exists, check expected fields are present. Missing fields = block.

**Warning signs:**
- Guard hook logs "JSONDecodeError" to stderr but tool call proceeds anyway
- Agent writes to unexpected paths with no guard blocking
- Hook debug output (`claude --debug`) shows "hook completed with status 0" for what should have been a blocked call

**Phase to address:**
Guard hook hardening -- should be addressed BEFORE implementing new guards (WIP #8, #14). Otherwise the same fail-open vulnerability is replicated.

---

### Pitfall 7: Context Window Exhaustion in Apply Orchestrator

**What goes wrong:**
The apply command orchestrator must: parse tasks.md, create tasks via TaskCreate, spawn agents via Task with `@`-injected context, process `<agent_result>` XML responses, manage wave state, run model finalize, spawn verifier, process verification results, potentially spawn backpropagator, and display summaries. Each Task spawn injects `@proposal.md` + `@tasks.md` + auto-injected change context files (description.md, research.md, research/*.md). A complex change with 10+ tasks, 3 retry cycles, and multi-file proposals will exhaust the orchestrator's context window.

**Why it happens:**
Claude Code has finite context windows, and the `inject-change-context.py` hook auto-injects ALL existing context files into EVERY Task spawn (inject-change-context.py.hbs lines 26-33: description.md, research.md, research/model.md, research/backend.md, research/frontend.md, proposal.md, spec.md). For a change with all 7 files populated, each Task call injects the full content of 7 files. With 10 tasks, that is 70 file injections into the orchestrator's context. The orchestrator also accumulates all `<agent_result>` XML responses.

**How to avoid:**
1. Keep artifacts concise: proposal.md should be 200-300 lines max, not a novel. Research.md should be a summary, not raw data.
2. Selective injection: the orchestrator should NOT inject ALL context files for every task. Model tasks need model research + proposal; backend tasks need backend research + proposal. Modify `inject-change-context.py` to accept a filter parameter.
3. Use compaction strategically: after each wave completes, compact the orchestrator context. The PreCompact hook can preserve critical state (current wave number, completed tasks, active change_id).
4. Limit `<agent_result>` verbosity: agent results should be 5-10 lines max (status + artifact path), not full output dumps.
5. Consider adding `async: true` to some task hooks to avoid blocking and accumulating results synchronously.

**Warning signs:**
- Claude Code triggers auto-compaction during apply execution
- Orchestrator "forgets" earlier wave results after compaction
- Tasks in later waves get incomplete or confused instructions
- Apply command hits `max_turns` limit and stops unexpectedly

**Phase to address:**
Apply command implementation (WIP #4) and context injection hook refinement -- design for context budget from the start.

---

### Pitfall 8: Template Escaping Collision Between Handlebars and Python

**What goes wrong:**
All hook scripts are `.hbs` Handlebars templates that generate Python files. Handlebars uses `{{ }}` for variable substitution, but Python f-strings also use `{ }`. If a developer adds Python f-strings with complex expressions (e.g., `f"phase: {change.get('phase', 'unknown')}"`) to a `.hbs` template, Handlebars will try to interpret the braces as template expressions and either error or produce corrupt Python output. The generated `.py` file will have syntax errors that cause hooks to fail silently.

**Why it happens:**
The existing hooks carefully avoid this collision (e.g., `phase-complete.py.hbs` uses `f"judospec: phase complete -- {change_id} ({phase})"` which works because Handlebars doesn't find a matching helper for `change_id` and passes it through in some implementations, or the template variables are at the `{{ model.name }}` level which is clearly distinct). But new execution pipeline hooks (git-manager-guard, verifier, backpropagator) will need more complex Python logic with nested dicts and f-strings. The `judo-agent-documenter` skill exists specifically to help with "template sync, Handlebars escaping" but is unassigned to any agent (WIP #17).

**How to avoid:**
1. Use `\{{` Handlebars raw-block syntax for all Python f-string braces, or use `{{{` triple-brace for unescaped output where needed.
2. Prefer `str.format()` or `%` formatting over f-strings in `.hbs` templates to avoid brace collisions entirely.
3. Test template generation as part of the build: `mvn clean install` should validate that generated Python files are syntactically valid (`python3 -m py_compile`).
4. Assign the `judo-agent-documenter` skill to whatever agent creates new hook templates, so it has escaping guidance in context.
5. Consider a `fullstack-project.yaml` post-generation validation step that runs `python3 -c "compile(open('file').read(), 'file', 'exec')"` on generated Python files.

**Warning signs:**
- Build generates Python files with `{{` or `}}` literal strings where variable names should be
- Hook fails with `SyntaxError: invalid syntax` in generated consumer project
- Handlebars compilation warns about "unknown helper" for Python variable names
- Generated file contains raw Handlebars expressions like `{{ model.name }}` that were not substituted

**Phase to address:**
Every phase that creates new `.hbs` templates for Python hooks -- establish the escaping convention first, then enforce it.

---

## Technical Debt Patterns

Shortcuts that seem reasonable but create long-term problems.

| Shortcut | Immediate Benefit | Long-term Cost | When Acceptable |
|----------|-------------------|----------------|-----------------|
| Creating all tasks upfront via TaskCreate instead of wave-by-wave | Simpler orchestrator loop, all dependencies visible | Zombie tasks on failure, context exhaustion, no deadlock detection | Never for >10 tasks; only for small changes with <5 tasks and no model-to-code dependency chains |
| Using `git add -A` in auto-commit instead of explicit file list | No need to track which files changed | Commits unrelated files, secrets, IDE configs, other changes in progress | Never -- always use `files_touched` from registry |
| Reusing same context injection for all agent types | One hook serves all agents, simpler config | Model agents get irrelevant frontend research, context bloat, wasted tokens | Only during research phase where all agents need similar context; not during apply |
| Failing open on JSON parse errors in guards | Agents never blocked by infrastructure issues | Security bypass: corrupted input defeats guard restrictions | Only for non-security hooks (track_files, mermaid); never for guards |
| Parsing state.md via regex for change_id extraction | Works without adding environment variable plumbing | Breaks silently when markdown format changes, no tests, fragile | Never -- use `JUDOSPEC_CHANGE_ID` environment variable or registry lookup instead |
| Storing build logs in change directory without size limits | Simple, all logs colocated with change | Build logs for large projects can be 50MB+, filling disk, bloating git | Only with size cap (1MB) and log rotation per finalize attempt |

## Integration Gotchas

Common mistakes when connecting JUDOSPEC components.

| Integration | Common Mistake | Correct Approach |
|-------------|----------------|------------------|
| Task tool + context injection hook | Assuming `inject-change-context.py` always finds the active change -- it can return nothing if state.md has no `change_id:` line or no `meta.json` files exist | Orchestrator must verify injection happened by checking the returned prompt for `INJECTION_MARKER`; if missing, manually construct `@` refs |
| Subagent + guard hook | Defining guard as `PreToolUse "Write"` but agent also writes via `Edit` tool -- guard never fires for Edit | Matcher must always be `"Write\|Edit"` for write-restriction guards; verify with `claude --debug` that both tools trigger the hook |
| TaskCreate + blockedBy | Using string task IDs from `tasks.md` ("T1", "T2") directly as `blockedBy` values -- TaskCreate returns NEW numeric IDs that don't match | Must maintain an ID remapping table: `tasks.md` IDs -> TaskCreate-returned IDs. Translate ALL blockedBy references through the map before calling TaskUpdate |
| Model finalize + backend build | Running `./judo.sh build` while Karaf is running -- build and runtime compete for file locks on model artifacts | Stop Karaf before build (`./judo.sh stop`), build, then restart. Or use `mvn clean install -pl <specific-module>` for incremental hot-deploy |
| SubagentStop hook + format-agent-decision | Adding a new execution agent (verifier, backpropagator) but not adding it to `AGENT_ARTIFACTS` dict in format-agent-decision.py -- hook silently ignores the agent | Every new agent that returns `<agent_result>` XML must be registered in `AGENT_ARTIFACTS`; add to the hook when creating the agent template |
| Stop hook + retry prevention | Using `decision: "block"` in a Stop hook to force Claude to continue, without checking `stop_hook_active` field | Always check `stop_hook_active` in Stop/SubagentStop hooks to prevent infinite continuation loops; official docs warn about this explicitly |

## Performance Traps

Patterns that work at small scale but fail as usage grows.

| Trap | Symptoms | Prevention | When It Breaks |
|------|----------|------------|----------------|
| SQLite registry with parallel agent writes | "database is locked" warnings, retries in hook logs, 100ms+ hook latency | Limit concurrent writers to 3 (already in settings); use WAL journal mode for SQLite; batch file-tracking updates | >5 simultaneous write-tracking hooks (apply command with 5+ parallel agents) |
| Auto-injecting all context files into every Task spawn | Context window compaction during apply, orchestrator loses earlier context | Selective injection by agent type; limit file sizes; use @-ref only for files the specific agent needs | >5 context files totaling >2000 lines; or >8 Task spawns in single apply |
| Running model finalize after every model task | 5-10 minute finalize cycle per task, 30+ minutes for 3 model tasks | Single finalize after ALL model tasks complete; use sentinel gate task | Always -- even 2 redundant finalize cycles is 10 minutes wasted |
| Accumulating `<agent_result>` XML in orchestrator context | Context fills with verbose agent results, losing earlier task context | Agent results should be <10 lines; status + artifact path only; discard verbose output | >8 agent results in single apply session |
| `track_files.py` opening/closing DB connection per write | Connection overhead multiplied by file count; 50ms per connection | Connection pooling or batch mode: collect files per wave, update once | >20 file writes in rapid succession (typical for backend developer creating multiple Java files) |

## Security Mistakes

Domain-specific security issues beyond general web security.

| Mistake | Risk | Prevention |
|---------|------|------------|
| Guard hooks fail open on JSON parse error | Agent bypasses all restrictions when stdin pipe is corrupted or truncated | Fail closed: `except JSONDecodeError: block_response("Malformed input")` for all `*-guard.py` hooks |
| `change_id` accepted without format validation | Git commit messages could contain shell metacharacters; registry queries could have SQL injection (mitigated by parameterized queries, but defense-in-depth) | Validate `change_id` matches `^[a-zA-Z0-9][a-zA-Z0-9_-]{0,49}$` at command entry point |
| `git add -A` stages secrets and IDE files | `.env`, `credentials.json`, IDE configs committed to repository | Always use explicit `git add <files>` from `files_touched` list; never `-A` |
| Subagent inherits parent's filesystem access | Model-designer could read/write files outside `model/` directory via Bash; no filesystem sandboxing | Guard hooks enforce path restrictions; but Bash with `cat > some/other/file` bypasses Write-tool guards entirely. Need Bash command validation for ALL mutation agents, not just researchers |
| PreToolUse hook cannot block `@`-injection in Task prompts | A malicious or misconfigured `inject-change-context.py` could inject arbitrary content into subagent prompts | Validate injected paths exist within `judospec/` directory; reject absolute paths outside project root |

## "Looks Done But Isn't" Checklist

Things that appear complete but are missing critical pieces.

- [ ] **Apply command with Task creation:** Creates tasks but does not handle failure propagation -- if one task fails, dependent tasks hang forever. Verify: simulate a task failure and confirm cascade behavior.
- [ ] **Git-manager guard hook:** Blocks `develop`/`main` commits but does not handle detached HEAD, branch switches mid-execution, or `git add -A` staging unrelated files. Verify: test with `git checkout --detach` then trigger commit.
- [ ] **Verifier agent reads proposal.md:** Reads acceptance criteria but does not cross-reference with actual model state via CLI queries. A verifier that only reads the proposal without querying reality is useless. Verify: verifier's output references specific `judo_cli graphql` query results, not just prose.
- [ ] **Model finalize runs build:** Build runs but output is not captured to `logs/build.log`. Build failure is reported but the last 20 lines are not extracted for the orchestrator. Verify: trigger a build failure and confirm orchestrator receives actionable error context.
- [ ] **Backpropagator creates fix tasks:** Creates tasks but does not set `blockedBy` dependencies correctly for the re-execution wave. Fix tasks run in parallel when they should be sequential. Verify: fix task for "add relation" correctly blocks on fix task for "create entity".
- [ ] **Track_files hook tracks all modifications:** Tracks Write/Edit but misses Bash-based file creation (`echo "content" > file.txt`) and CLI-driven model mutations. Verify: after model-designer runs CLI, check `files_touched` in registry includes model files.
- [ ] **Resume command hydrates tasks:** Hydrates task subjects and statuses but does not restore the agent type assignment from `tasks.md`. Rehydrated tasks lose their agent mapping. Verify: after resume, check that tasks are dispatched to the correct specialized agents.
- [ ] **Context injection works for proposal phase:** Injects research files but `proposal.md` does not exist yet during proposal phase (it is being created). Injection should not fail or inject an empty file reference. Verify: run proposal command and confirm injection does not include nonexistent `proposal.md`.

## Recovery Strategies

When pitfalls occur despite prevention, how to recover.

| Pitfall | Recovery Cost | Recovery Steps |
|---------|---------------|----------------|
| Zombie tasks (wave deadlock) | LOW | 1. `TaskList` to identify stuck tasks. 2. `TaskUpdate` to mark failed tasks as `completed` with error note. 3. Downstream tasks auto-unblock. 4. Or `/judospec:resume` in new session skipping failed tasks. |
| Model finalize ran too early | MEDIUM | 1. Run `judo_cli discard --force` to reset model state. 2. Re-execute model tasks from last known good state. 3. Run finalize again. 4. Alternative: `git checkout -- model/` to restore pre-change model files. |
| Verification infinite retry | LOW | 1. Settings `supervision_level: 3` to disable auto-verification. 2. Review `verification.md` manually. 3. Fix gaps manually via `judospec:quick`. 4. Run `/judospec:archive` to close the change. |
| File conflicts from parallel agents | HIGH | 1. `git diff` to identify conflicting files. 2. `git stash` the current state. 3. Re-run affected tasks sequentially (not in parallel). 4. Manually merge if both agents' changes are needed. |
| Git commit on wrong branch | MEDIUM | 1. `git log --oneline -5` to find the bad commit. 2. `git cherry-pick` the commit to the correct branch. 3. `git reset --hard HEAD~1` on the wrong branch (destructive -- verify first). 4. Update registry with correct branch context. |
| Guard bypass via JSON parse error | HIGH | 1. Check audit logs (`claude --debug` output) for guard pass-through events. 2. Identify files written by the unguarded agent. 3. `git diff` against last known-good commit. 4. Revert unauthorized changes. 5. Fix guard to fail closed. |
| Context window exhaustion | MEDIUM | 1. `/compact` to free context space. 2. Review and trim large artifacts (research.md, proposal.md). 3. Continue with `/judospec:resume` in fresh session. 4. Reduce context injection scope in settings. |
| Template escaping error in generated hooks | LOW | 1. `mvn clean install` in template project to regenerate. 2. Check generated `.py` files for raw `{{` artifacts. 3. Fix escaping in `.hbs` source. 4. Rebuild and redeploy to consumer project. |

## Pitfall-to-Phase Mapping

How roadmap phases should address these pitfalls.

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| Zombie tasks (wave deadlock) | Apply command body (WIP #4) | Create a test scenario with intentionally failing task; confirm cascade-fail propagates to dependents within 2 wave iterations |
| Model finalize timing | Apply command + model finalize (WIP #4 + #20) | Run apply with 3 model tasks across 2 waves; confirm finalize runs exactly once after all model tasks complete |
| Verification infinite retry | Verifier (WIP #3) + backpropagator (WIP #19) | Inject a deliberately unsatisfiable acceptance criterion; confirm max 3 retries then escalation to user |
| File conflicts from parallel agents | Apply command body (WIP #4) + new guard hooks | Run 2 parallel agents that both target `application/app/pom.xml`; confirm conflict detection or sequential fallback |
| Git manager branch context | Git manager (WIP #14) | Start apply on feature branch, switch branch externally, confirm guard blocks commit or uses captured branch |
| Guard hook JSON bypass | Guard hook hardening (before WIP #8, #14) | Send truncated JSON to guard hook stdin; confirm tool call is blocked, not allowed |
| Context window exhaustion | Apply command (WIP #4) + context injection refinement | Run apply with 15+ tasks and 7 context files; confirm no auto-compaction or graceful handling |
| Template escaping | Every `.hbs` creation phase | Add `python3 -m py_compile` validation to build; confirm all generated Python files compile |

## Sources

- [Claude Code Hooks Reference](https://code.claude.com/docs/en/hooks) -- official documentation for all hook events, matchers, input/output formats, and decision control (HIGH confidence)
- [Claude Code Swarm Orchestration](https://gist.github.com/kieranklaassen/4f2aba89594a4aea4ad64d753984b2ea) -- community guide to multi-agent coordination with Task system (MEDIUM confidence)
- [Claude Code Tasks Complete Guide](https://www.dplooy.com/blog/claude-code-tasks-complete-guide-to-ai-agent-workflow) -- session-scoped task limitations and best practices (MEDIUM confidence)
- [Why AI Agent Pilots Fail](https://composio.dev/blog/why-ai-agent-pilots-fail-2026-integration-roadmap) -- enterprise agent failure patterns including data pipeline and state management failures (MEDIUM confidence)
- [AI Coding Agents: Coherence Through Orchestration](https://mikemason.ca/writing/ai-coding-agents-jan-2026/) -- argument that orchestration, not autonomy, is the key to reliable agent systems (MEDIUM confidence)
- [Claude Code Agentic Loop Detection](https://github.com/anthropics/claude-code/issues/4277) -- official issue tracking infinite loop detection needs (HIGH confidence)
- [Ralph Claude Code Circuit Breaker Pattern](https://dev.to/tumf/ralph-claude-code-the-technology-to-stop-ai-agents-how-the-circuit-breaker-pattern-prevents-3di4) -- circuit breaker implementation for preventing runaway agent loops (MEDIUM confidence)
- Codebase evidence: `openspec/state.md`, `phase-complete.py.hbs`, `archive-change.py.hbs`, `inject-change-context.py.hbs`, `model-researcher-guard.py.hbs`, `track_files.py.hbs`, `settings.json.hbs`, `CONCERNS.md` -- direct analysis of existing implementation (HIGH confidence)

---
*Pitfalls research for: Claude Code agent orchestration execution pipeline (JUDOSPEC)*
*Researched: 2026-02-10*
