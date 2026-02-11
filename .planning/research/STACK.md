# Stack Research: Claude Code Agent Orchestration for JUDOSPEC Execution Pipeline

**Domain:** Claude Code agent orchestration -- wave-based task execution, verification loops, git automation
**Researched:** 2026-02-10
**Confidence:** HIGH (verified against official Claude Code docs + community patterns + existing codebase)

---

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Claude Code Task System | v2.1+ (Jan 2026) | Wave-based task execution with `TaskCreate`/`TaskUpdate` dependencies | Native `blockedBy`/`addBlocks` dependency resolution replaces manual wave tracking. Tasks persist in `~/.claude/tasks/`, survive compaction, and share state via `CLAUDE_CODE_TASK_LIST_ID`. This is the canonical orchestration primitive -- do not build your own. |
| Claude Code Subagents | Current | Isolated execution contexts for developer/verifier/backpropagator agents | Each subagent gets its own context window, tool restrictions via frontmatter, and `maxTurns` limit. Subagents cannot spawn other subagents (design constraint), forcing flat orchestration from the command level. |
| Python guard hooks | N/A | PreToolUse/PostToolUse enforcement for security boundaries | Python scripts reading JSON from stdin, exiting 0/2, returning `updatedInput` for transparent modification. Already proven in the research pipeline -- extend the same pattern to apply/verify/git. |
| `@path` injection | N/A | Context passing from orchestrator to subagents | Orchestrator passes file paths, Claude Code auto-injects content into subagent context. Keeps orchestrator lean (no `Read` tool needed). Already working via `inject-change-context.py`. |
| `settings.json` configuration | N/A | Supervision level, concurrency limits, auto-commit toggle | Centralized configuration consumed by hooks and commands. Already wired into research pipeline hooks. |

### Supporting Patterns

| Pattern | Purpose | When to Use |
|---------|---------|-------------|
| Orchestrator Sandbox | Commands block Read/Write/Edit, delegate everything via Task | Every JUDOSPEC command (research, proposal, apply, archive). Already implemented and proven. |
| `<agent_result>` XML protocol | Structured return from subagents to orchestrator | Every subagent completion. Orchestrator parses status, artifacts, delegate_to fields to route next actions. |
| `SubagentStop` decision hooks | Format and validate subagent output before return to orchestrator | JUDOSPEC workflow agents (researchers, summarizer, verifier, backpropagator). NOT developer agents -- they return directly. |
| Clone & Hydrate (resume) | Reconstruct task state from native storage into new session | `/judospec:resume` only. Uses `get_tasks.py` to read `~/.claude/tasks/<uuid>/` and replay via `TaskCreate`. |
| Spec-as-Contract | `proposal.md` + `tasks.md` as frozen execution plan | `/judospec:apply` reads `tasks.md` to bootstrap `TaskCreate` calls. `proposal.md` provides acceptance criteria for verification. |

### Development Tools

| Tool | Purpose | Notes |
|------|---------|-------|
| `judospec_registry.py` | SQLite-backed change tracking (status, phase, files_touched) | Already handles concurrent writes, self-healing schema. Extend for verification status columns. |
| `get_tasks.py` | Read native task storage for resume pattern | Already implemented with topological sort. Add `--summary` mode for status display (WIP #15). |
| Pre-commit hooks (consumer project) | Automated type-check/lint/test gate on commits | Consumer-side enforcement. Subagents that commit will see failures and can self-correct. |

---

## Wave Execution Architecture

### The Core Pattern: TaskCreate with blockedBy Dependencies

**Confidence: HIGH** -- Verified in official Claude Code docs and multiple community implementations.

The apply command reads `tasks.md` (output of `/judospec:proposal`) and creates all tasks upfront using `TaskCreate`, establishing the full dependency graph before execution begins.

```
# Pseudocode for /judospec:apply orchestrator body

1. Parse tasks.md → task list with IDs, subjects, agents, blockedBy arrays
2. For each task in topological order:
   TaskCreate(
     subject: task.subject,
     description: task.description,
     activeForm: "Executing: {task.subject}"
   )
   Store ID mapping: logical_id → native_id
3. For each task with blockedBy:
   TaskUpdate(
     taskId: native_id,
     addBlockedBy: [mapped native IDs of dependencies]
   )
4. Execute wave loop (see below)
```

### Wave Execution Loop

**Confidence: HIGH** -- This is how Claude Code's Task system naturally works. Tasks with empty `blockedBy` lists become available immediately. Completing a task automatically unblocks dependents.

```
WHILE TaskList shows incomplete tasks:
  1. TaskList → identify tasks with status="pending" and no unresolved blockedBy
  2. Group available tasks by agent type (model-designer, backend-developer, etc.)
  3. For each group (respecting max_concurrent from settings.json):
     Spawn agent via Task tool with:
       - subagent_type: task.agent (e.g., "judo-backend-developer")
       - prompt: task description + @proposal.md + @tasks.md
       - Context injection hook auto-appends change context files
  4. Wait for spawned agents to complete
  5. Parse <agent_result> XML from each
  6. TaskUpdate completed tasks → status: "completed"
  7. Check for model-phase completion (see Model Finalize below)
  8. Loop continues — newly unblocked tasks become available
```

**Critical insight:** Claude Code executes tasks in batches, NOT dynamically. It waits for all tasks in the current batch to complete before starting the next batch. This means:
- Wave boundaries are natural batch boundaries
- You do NOT need to implement explicit wave tracking -- the Task system's `blockedBy` resolution handles it
- The orchestrator's job is to poll `TaskList`, identify unblocked tasks, spawn agents, and mark completions

### Model Finalize Checkpoint

**Confidence: MEDIUM** -- Pattern is sound but specific to JUDO; no community precedent to verify against.

After all model-phase tasks (agent: `judo-model-designer`) complete but BEFORE code-phase tasks begin:

```
IF any completed task had agent == "judo-model-designer":
  Spawn judo-model-designer with finalize prompt:
    1. validate --model esm
    2. transform -o /tmp/derived
    3. validate --model psm,rdbms
    4. save
  IF finalize fails:
    Mark dependent code tasks as blocked
    Report failure to user
    STOP
  ELSE:
    Continue to code-phase tasks
```

This is a synthetic gate -- the `tasks.md` should include a finalize task with `blockedBy` pointing to all model tasks, and all code tasks pointing to the finalize task. This way the Task system's native dependency resolution handles the sequencing.

**Recommendation:** Make the finalize step an explicit task in `tasks.md`, not hidden orchestrator logic. Example:

```yaml
tasks:
  - id: T1
    subject: "Create CustomerType enum"
    agent: judo-model-designer
    blockedBy: []
  - id: T2
    subject: "Create Customer entity"
    agent: judo-model-designer
    blockedBy: [T1]
  - id: T-FINALIZE
    subject: "Validate and build model"
    agent: judo-model-designer
    blockedBy: [T1, T2]   # all model tasks
  - id: T3
    subject: "Add customer interceptor"
    agent: judo-backend-developer
    blockedBy: [T-FINALIZE]  # code depends on finalize
```

---

## Verification Architecture

### Verifier as Subagent, NOT Command

**Confidence: HIGH** -- Matches community best practice. Verification is spawned by the apply orchestrator after all implementation tasks complete, not invoked directly by the user.

```
AFTER all implementation tasks complete:
  IF --skip-verify flag → skip
  IF --user-check flag → return control to user with checklist
  ELSE:
    Check supervision_level from settings.json:
      0 (auto): spawn verifier immediately
      1 (errors-only): spawn verifier, only pause on failure
      2 (phase-boundary): AskUserQuestion before spawning
      3 (debug): return control to user

    Spawn judo-verifier via Task:
      subagent_type: "judo-verifier"
      prompt: |
        Verify implementation against acceptance criteria.
        @proposal.md (acceptance criteria)
        @tasks.md (completed tasks)

        For each acceptance criterion:
        1. Read the relevant implementation files
        2. Query model state via judo-cli graphql (if model criteria)
        3. Run build/test commands via Bash (if testable criteria)
        4. Record PASS/FAIL with evidence

        Write results to verification.md
        Return <agent_result> with pass/fail summary
```

### What the Verifier Checks

**Confidence: MEDIUM** -- Based on community patterns (spec-driven workflow) + JUDO-specific model verification needs.

| Check Type | How | Tool |
|------------|-----|------|
| Model state matches proposal | `judo-cli graphql` queries for expected entities/relations/attributes | Bash |
| Code files exist and contain expected patterns | Read implementation files, grep for expected patterns | Read, Grep, Glob |
| Build succeeds | `./judo.sh build` | Bash |
| Tests pass | `mvn test` or equivalent | Bash |
| Acceptance criteria alignment | Compare proposal.md criteria against evidence gathered above | Read (proposal.md) |

### Verification Output Format

```markdown
# Verification Report

**Change:** <change-id>
**Verified:** <timestamp>
**Result:** PASS | PARTIAL | FAIL

## Checks

### [PASS] Customer entity exists in model
- Evidence: `judo-cli graphql` returned Customer with 5 attributes
- Expected: Customer entity with name, email, type, created, updated

### [FAIL] Customer → Address relation missing
- Evidence: `judo-cli graphql` returned 0 relations for Customer
- Expected: Customer has 1:N relation to Address
- Gap: Relation not created by model-designer

## Summary
- Passed: 4/5
- Failed: 1/5
- Gaps: [list for backpropagator]
```

### Retry Strategy (Backpropagation)

**Confidence: MEDIUM** -- Pattern is sound but novel in the Claude Code ecosystem. No direct community precedent for automated fix loops within subagent orchestration.

```
IF verifier returns FAIL or PARTIAL:
  attempt = 1
  WHILE attempt <= 3 AND gaps remain:
    Spawn judo-change-backpropagator:
      Input: verification.md (gaps) + proposal.md + tasks.md
      Output:
        - Append "## Gap Fixes" section to proposal.md
        - Add fix tasks to tasks.md
        - Return <agent_result> with new task IDs

    Create fix tasks via TaskCreate (with dependencies)
    Execute fix tasks (same wave loop as above)
    Re-run model finalize if model tasks were added
    Re-run verifier

    attempt += 1

  IF attempt > 3:
    Update registry: status = "blocked"
    Print escalation message to user:
      - Gaps remaining
      - Attempts exhausted (3/3)
      - Suggested manual actions
    Return <agent_result status="blocked">
```

**Why max 3 retries:** Prevents infinite loops when gaps require human architectural decisions. Most fixable gaps resolve in 1-2 attempts. Gaps surviving 3 attempts typically indicate a design problem in `proposal.md`, not an implementation miss.

**Why NOT more sophisticated retry:** Claude Code subagents have no memory across invocations. Each backpropagator spawn gets a fresh context. The retry count is the only state the orchestrator maintains, and it is simple enough to be reliable.

---

## Git Automation Architecture

### judo-git-manager Agent Pattern

**Confidence: HIGH** -- Community consensus is strong: git automation via guard-hooked subagents is the standard approach. PreToolUse hooks enforcing branch policy are well-documented.

```
Agent: judo-git-manager
Model: haiku (cheap, fast -- only does git operations)
Tools: Bash, AskUserQuestion
Disallowed: Read, Write, Edit, Grep, Glob, Task, everything else
Guard: PreToolUse "Bash" → git-manager-guard.py
  - Allow ONLY: git add, git commit
  - Block: git push, git reset, git checkout, git branch, everything else
  - Block if branch is develop or main
```

### Commit Strategy: Atomic Commits per Phase

**Confidence: HIGH** -- "14 tasks, 14 commits" pattern is community standard for spec-driven development. Each discrete unit of work = one commit, enabling trivial rollback.

| When | What Gets Committed | Message Format |
|------|-------------------|----------------|
| After each wave completes | Files modified by wave's tasks | `<ticket> Wave N: <summary>` |
| After model finalize | Model files + derived artifacts | `<ticket> Model finalize: validate + transform + build` |
| After verification passes | verification.md | `<ticket> Verification: PASS` |
| After backpropagation fix | Fix-related files | `<ticket> Fix: <gap description>` |

**Alternative (simpler):** Commit once at phase completion (apply-complete). Fewer commits, but harder rollback granularity. The state.md WIP #4 describes this as the current plan.

**Recommendation:** Start with per-phase commits (simpler). Move to per-wave commits only if rollback granularity becomes a real need. The git-manager agent supports both patterns -- the orchestrator decides when to invoke it.

### Branch Policy Enforcement

```python
# git-manager-guard.py (PreToolUse "Bash" hook)
# Input: {"tool_input": {"command": "git add src/..."}}

command = input_data["tool_input"]["command"]

# 1. Only allow git add and git commit
if not (command.startswith("git add") or command.startswith("git commit")):
    block("git-manager can only run git add/commit")

# 2. Check branch
branch = subprocess.check_output(["git", "branch", "--show-current"]).strip()
if branch in ("develop", "main", "master"):
    block(f"Cannot commit directly to {branch}. Switch to a feature branch first.")

# 3. Extract ticket from branch name
match = re.match(r"feature/(JNG-\d+)", branch)
if not match:
    # AskUserQuestion will be used by the agent itself
    pass_through()  # Agent handles missing branch via AskUserQuestion
```

### Delegation Pattern: Hook Output to Agent Spawn

**Confidence: MEDIUM** -- This is the planned pattern from state.md WIP #14. No direct community precedent for hook-to-agent delegation, but the `<delegate_to>` XML pattern follows the existing `<agent_result>` protocol.

```
# phase-complete.py Stop hook (refactored)
# Instead of auto-committing directly:

1. Collect affected files from files_touched registry column
2. Collect additional changes via git diff --name-only
3. IF auto_commit enabled in settings:
     Output <delegate_to>judo-git-manager</delegate_to>
     Include file list in delegation context
     Orchestrator (apply command) spawns judo-git-manager via Task
4. ELSE:
     Print affected files list for user to commit manually
```

**Key insight:** Stop hooks cannot spawn subagents directly. They can only output data. The orchestrator command reads the hook output and decides whether to spawn the git-manager. This means the delegation is a signal from hook to orchestrator, not a direct invocation.

---

## Alternatives Considered

| Recommended | Alternative | When to Use Alternative |
|-------------|-------------|-------------------------|
| Task system `blockedBy` for wave execution | Manual wave tracking with explicit wave numbers | Never -- `blockedBy` is strictly superior. Manual wave tracking is error-prone and duplicates Task system functionality |
| Subagent verifier spawned by apply | Standalone `/judospec:verify` command | Only if verification needs to be run independently of apply (not in current design) |
| haiku model for git-manager | inherit (use parent model) | If commit messages need more intelligence (unlikely -- they are one-liners) |
| Python guard hooks | Agent-based hooks (`type: "agent"`) | When validation requires reading files or running tools. Guard hooks only see tool_input JSON. For JUDOSPEC, tool_input is sufficient |
| `@path` injection for context | Skills with preloaded content | When the same context is needed by many subagents across sessions. Skills load at startup; `@path` loads at spawn time. For JUDOSPEC, `@path` is more dynamic |
| Per-phase git commits | Per-wave commits OR per-task commits | Per-wave if rollback granularity becomes important. Per-task adds overhead and token cost (spawning git-manager 14 times) |
| Agent Teams (experimental) | Subagents within single session | Agent teams add inter-agent messaging and shared task lists across sessions. Overkill for JUDOSPEC -- all orchestration happens within a single command session. Use subagents. |
| `prompt` hooks for verification | `agent` hooks for verification | Agent hooks can read files and run tools but are limited to 50 turns and 60s timeout. For full verification, use a proper subagent with `maxTurns` control |

---

## What NOT to Use

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Agent Teams (`CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS`) | Experimental, disabled by default, known session resumption bugs, no nested teams, higher token cost (7x). Adds unnecessary inter-session coordination complexity. | Subagents within a single session. JUDOSPEC orchestration is inherently single-session. |
| Manual wave numbering in orchestrator | Duplicates Task system dependency resolution. Brittle if task order changes. | `TaskCreate` + `addBlockedBy` -- let the Task system resolve execution order |
| `git add -A` in hooks | Stages everything including potentially unwanted files. Current `phase-complete.py` does this. | `git add <specific-files>` via git-manager agent. Use `files_touched` registry column for file list |
| Nested subagent spawning | Subagents cannot spawn subagents (Claude Code design constraint). Attempting it fails silently. | Flat orchestration from command level. All subagent spawning happens in the command body, never in subagent bodies. |
| `type: "agent"` hooks for complex verification | 50-turn limit, 60s default timeout (configurable but still bounded). Not enough for thorough model + code + build verification. | Dedicated verifier subagent with `maxTurns` and full tool access |
| Reading task storage directly from hooks | `~/.claude/tasks/` is an implementation detail. Format may change. | Use `get_tasks.py` script or `TaskList`/`TaskGet` tools |
| `context: fork` on apply command | Fork creates isolated context -- the apply orchestrator needs access to the user's conversation context for `AskUserQuestion` and supervision_level decisions | `context: inherit` (default). The orchestrator runs in the main session context |
| Committing from Stop hooks directly | Stop hooks run after command completes. They cannot spawn subagents. Direct `git commit` bypasses branch policy enforcement. | Output delegation signal from hook; orchestrator spawns git-manager agent |
| `bypassPermissions` on developer agents | Skips all permission checks. Dangerous for agents with Write/Edit access to production code. | `permissionMode: default` with explicit `disallowedTools` restrictions |

---

## Stack Patterns by Variant

**If the change involves ONLY model tasks (no code):**
- Skip code-phase wave execution entirely
- Model finalize is the last execution step before verification
- Verification focuses on model state queries only
- Git commit is a single model-phase commit

**If the change involves ONLY code tasks (no model changes):**
- Skip model finalize checkpoint entirely
- Wave execution proceeds directly to code tasks
- Verification focuses on build + test + file inspection
- No `judo-cli graphql` queries needed

**If the change involves BOTH model and code:**
- Full pipeline: model waves -> finalize -> code waves -> verify -> fix loop
- The finalize task in `tasks.md` acts as the synchronization point
- All code tasks depend on finalize via `blockedBy`

**If supervision_level is 3 (debug):**
- Apply executes all implementation tasks normally
- Verification and backpropagation are SKIPPED
- Control returns to user with a checklist of what to verify manually
- Git commit is NOT performed automatically (user commits manually)

**If --user-check flag is set:**
- Same as supervision_level 3 regardless of settings.json value
- Apply prints what it accomplished and what needs verification
- No git commit

---

## Version Compatibility

| Component | Compatible With | Notes |
|-----------|-----------------|-------|
| Task system (TaskCreate/Update/List/Get) | Claude Code v2.1+ (Jan 2026) | Replaced TodoWrite. Do not use TodoWrite -- it is deprecated and will be removed |
| `maxTurns` in agent frontmatter | Claude Code v2.0+ | Limits agentic turns per subagent invocation. Use for cost control on verifier/backpropagator |
| `type: "agent"` hooks | Claude Code v2.1+ | 50-turn limit, 60s default timeout. Configurable via `timeout` field |
| `type: "prompt"` hooks | Claude Code v2.0+ | Single-turn LLM evaluation. Fast but cannot use tools |
| `updatedInput` in PreToolUse | Claude Code v2.0.10+ | Allows transparent modification of tool input. Used by context injection hook |
| Agent Teams | Experimental, Feb 2026 | Requires `CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS=1`. Do NOT depend on this for production orchestration |
| `TaskCompleted` hook event | Claude Code v2.1+ | Fires when task is marked complete. Can be used for per-task verification gates |
| `TeammateIdle` hook event | Agent Teams only | Not relevant for subagent-based orchestration |
| `memory` field in agent frontmatter | Claude Code v2.1+ | Persistent memory across sessions (user/project/local scope). Could be useful for verifier learning patterns |
| `resume` parameter in Task tool | Claude Code v2.1+ | Resume previous subagent by ID. Retains full conversation history. Useful for fix-loop continuation |

---

## Key Design Decisions

### 1. Subagents over Agent Teams

**Decision:** Use subagents (within single session) for all JUDOSPEC orchestration.
**Rationale:** Agent teams are experimental, require `CLAUDE_CODE_EXPERIMENTAL_AGENT_TEAMS`, have known bugs (no session resumption for in-process teammates, task status lag), and use 7x more tokens. JUDOSPEC orchestration is inherently single-session -- the apply command runs, spawns workers, and completes. No inter-session coordination needed.
**Confidence:** HIGH

### 2. TaskCreate dependency graph over manual wave tracking

**Decision:** Let `blockedBy` handle execution ordering. Do not track wave numbers explicitly.
**Rationale:** The Task system already resolves dependencies and makes unblocked tasks available. Manual wave tracking duplicates this and breaks when task ordering changes. The orchestrator's only job is to poll `TaskList`, find unblocked pending tasks, spawn agents, and mark completions.
**Confidence:** HIGH

### 3. Model finalize as explicit task in tasks.md

**Decision:** The proposal-writer agent includes a `T-FINALIZE` task in `tasks.md` with all model tasks as dependencies, and all code tasks depending on it.
**Rationale:** This leverages the Task system's native dependency resolution instead of requiring the orchestrator to detect "all model tasks complete" and insert a synthetic step. Makes the finalize step visible, auditable, and resumable.
**Confidence:** MEDIUM -- The proposal-writer must be instructed to always include this task when model changes are present.

### 4. Flat subagent architecture (no nesting)

**Decision:** All subagent spawning happens from the command-level orchestrator. Subagents never spawn other subagents.
**Rationale:** Claude Code prevents subagent nesting by design. Even if it were possible, nested spawning creates unpredictable context usage and makes error handling complex. The flat architecture keeps the orchestrator in full control of execution order, retry logic, and error escalation.
**Confidence:** HIGH

### 5. Verification as subagent, not hook

**Decision:** `judo-verifier` is a full subagent spawned by the apply orchestrator, not a `type: "agent"` hook.
**Rationale:** Agent-based hooks have a 50-turn limit and 60s default timeout. Full verification requires reading implementation files, querying model state, running builds, and writing a structured report. This needs full subagent capabilities with `maxTurns` control and no arbitrary timeout.
**Confidence:** HIGH

### 6. Per-phase commits (not per-wave or per-task)

**Decision:** Git commit once per major phase boundary (model-complete, apply-complete, verification-pass).
**Rationale:** Per-task commits (spawning git-manager 14+ times) add token cost and latency. Per-wave commits add moderate overhead. Per-phase is the simplest starting point. If rollback granularity proves insufficient, escalate to per-wave. The git-manager agent supports both patterns -- only the orchestrator invocation frequency changes.
**Confidence:** MEDIUM -- May need to adjust based on real-world usage.

### 7. Backpropagation with append-only proposal modification

**Decision:** The backpropagator appends a `## Gap Fixes` section to `proposal.md` instead of modifying the original proposal.
**Rationale:** Preserves audit trail. The original proposal remains readable. Gap fixes are clearly attributed to verification failure. If the fix loop is abandoned (max retries), the user can see exactly what was attempted.
**Confidence:** HIGH

---

## Sources

- [Claude Code Subagents Documentation](https://code.claude.com/docs/en/sub-agents) -- Official docs on subagent configuration, tools, permissions, hooks, maxTurns (HIGH confidence)
- [Claude Code Agent Teams Documentation](https://code.claude.com/docs/en/agent-teams) -- Official docs on experimental agent teams, shared task lists, delegation mode (HIGH confidence)
- [Claude Code Hooks Guide](https://code.claude.com/docs/en/hooks-guide) -- Official docs on PreToolUse, PostToolUse, Stop, SubagentStop hooks, exit codes, updatedInput (HIGH confidence)
- [Claude Code Tasks Guide](https://claudefa.st/blog/guide/development/task-management) -- Task lifecycle, blockedBy, multi-session coordination, native storage (MEDIUM confidence -- community source verified against official docs)
- [Claude Code Sub-Agent Best Practices](https://claudefa.st/blog/guide/agents/sub-agent-best-practices) -- Parallel vs sequential patterns, invocation quality, domain splitting (MEDIUM confidence)
- [Spec-Driven Development with Claude Code](https://alexop.dev/posts/spec-driven-development-claude-code-in-action/) -- Real-world spec workflow with task delegation, atomic commits, pre-commit verification (MEDIUM confidence)
- [Claude Code Spec Workflow](https://github.com/Pimzino/claude-code-spec-workflow) -- Requirements -> Design -> Tasks -> Implementation pipeline, validation agents (MEDIUM confidence)
- [The Task Tool: Claude Code's Agent Orchestration System](https://dev.to/bhaidar/the-task-tool-claude-codes-agent-orchestration-system-4bf2) -- TaskCreate parameters, subagent spawning (MEDIUM confidence)
- [Claude Code Swarm Orchestration Skill](https://gist.github.com/kieranklaassen/4f2aba89594a4aea4ad64d753984b2ea) -- Multi-agent coordination patterns, batch execution (LOW confidence -- community gist)
- [Claude Code Git Workflow Automation](https://www.eesel.ai/blog/git-workflows-claude-code) -- Git automation via hooks, branch management patterns (MEDIUM confidence)
- [GitButler Claude Code Hooks](https://blog.gitbutler.com/automate-your-ai-workflows-with-claude-code-hooks/) -- Lifecycle hook patterns, Stop hooks for auto-commit (MEDIUM confidence)
- Existing codebase: `openspec/state.md`, `commands/judospec/research.md.hbs`, `commands/judospec/resume.md.hbs`, `hooks/judospec/context/inject-change-context.py.hbs`, `scripts/get_tasks.py.hbs` (HIGH confidence -- primary source)

---
*Stack research for: Claude Code agent orchestration (JUDOSPEC execution pipeline)*
*Researched: 2026-02-10*
