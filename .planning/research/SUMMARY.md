# Project Research Summary

**Project:** JUDOSPEC Execution Pipeline
**Domain:** Claude Code agent orchestration -- spec-driven task execution, verification loops, git automation for JUDO ESM fullstack development
**Researched:** 2026-02-10
**Confidence:** HIGH

## Executive Summary

This project extends an existing, partially-built Claude Code agent orchestration system (JUDOSPEC) with its execution pipeline: the proposal, apply, verify, and archive phases that turn research artifacts into implemented code in consumer JUDO projects. The foundation layer is solid -- the research phase, registry, context injection, file tracking, and developer/researcher agents are all operational. What remains is the execution engine: a proposal-writer agent that produces machine-readable task plans, an apply command that executes those plans via wave-based parallelism with model integrity gates, a verifier that checks implementation against acceptance criteria, and a backpropagator that auto-fixes gaps. The git automation and cleanup work rounds out the pipeline.

The recommended approach is to build this in four distinct phases, ordered by strict dependency chains. Phase 1 creates the four new agents (proposal-writer, verifier, backpropagator, git-manager) plus the model-designer guard hook -- all of which can be built in parallel since they have zero inter-dependencies. Phase 2 builds the two command bodies (proposal and apply) that consume those agents. Phase 3 wires integration concerns (git delegation, resume enhancement, e2e testing). Phase 4 handles cleanup. This order is dictated by architecture: agents must exist before the commands that spawn them, and the apply command is the keystone that consumes every other component.

The primary risks are wave execution deadlocks from partial task failure (Claude Code's `blockedBy` has no failure propagation), context window exhaustion in the apply orchestrator (each Task spawn injects 7 context files), and the verify-fix loop becoming an expensive retry spiral when gaps require human judgment. All three are addressable with specific design patterns identified in research: cascade-fail propagation, selective context injection by agent type, and progressive escalation with attempt-history tracking. The guard hook fail-open vulnerability (JSON parse errors bypass security) must be fixed before creating any new guards.

## Key Findings

### Recommended Stack

The execution pipeline builds entirely on Claude Code's native primitives -- no external frameworks, no custom schedulers, no experimental features. The core orchestration uses `TaskCreate` with `blockedBy` dependencies for wave-based parallel execution, which is Claude Code 2.1+ native functionality. Subagents (not Agent Teams) provide isolated execution contexts for each domain-specific worker. Python guard hooks enforce security boundaries. `@path` injection passes context from orchestrator to workers. Settings.json centralizes configuration.

**Core technologies:**
- **Claude Code Task System (v2.1+):** Wave-based execution via `TaskCreate`/`blockedBy` -- native dependency resolution replaces manual wave tracking
- **Claude Code Subagents:** Isolated execution contexts per agent type with tool restrictions and `maxTurns` limits -- flat architecture, no nesting
- **Python guard hooks:** PreToolUse/PostToolUse security enforcement -- fail-closed for guards, fail-open for tracking hooks
- **`@path` injection via context hook:** Automatic context passing from orchestrator to agents -- already proven in research phase
- **SQLite registry (`judospec_registry.py`):** Change lifecycle tracking with concurrent write support -- extend for verification status
- **haiku model for git-manager:** Cost-optimized agent for simple git operations -- only does `git add` and `git commit`

**Critical version requirements:** Claude Code v2.1+ is mandatory for TaskCreate/blockedBy, `type: "agent"` hooks, and `TaskCompleted` hook events. Do NOT use Agent Teams (experimental, 7x token cost, known session bugs).

### Expected Features

**Must have (table stakes -- pipeline breaks without these):**
- TS-1: Proposal command + proposal-writer agent (produces `proposal.md` + `tasks.md` from research)
- TS-2: Apply command body with wave execution engine (reads `tasks.md`, spawns agents, manages waves)
- TS-3: Task dependency resolution via `blockedBy` graph (correct execution order)
- TS-4: Parallel subagent dispatch (respecting `max_concurrent` from settings)
- TS-5: Model finalize sequence (validate -> transform -> verify derived -> save -> build)
- TS-6: Verifier agent (checks implementation against proposal acceptance criteria)
- TS-7: Supervision level integration (4-level control: auto/errors-only/phase-boundaries/debug)
- TS-8 through TS-10: Registry tracking, context injection extension, dual task tracking

**Should have (quality/safety improvements):**
- D-1: Backpropagator agent (self-healing fix loop, max 3 retries)
- D-2: Git manager agent (branch-aware, policy-enforcing commit delegation)
- D-4: Model-designer guard hook (block Write/Edit, model changes only via CLI)
- D-7: Build log management (redirect verbose output, preserve context window)

**Defer (v2+):**
- D-3: Rich resume with pipeline status (wait for user confusion signals)
- D-5: CLI mutation tracking (wait for model invisibility to become a real problem)
- D-8 through D-12: Wave progress, E2E wiring, help rename, dead code removal, skill resolution

**Anti-features (deliberately NOT building):**
- Separate `/judospec:verify` command (verification is tightly coupled to apply context)
- Separate `/judospec:status` command (enhance resume with "view only" mode instead)
- Automatic branch creation (human-intent decision, not agent's job)
- Real-time inter-agent communication (wave boundaries provide natural sync points)

### Architecture Approach

The architecture follows a strict four-layer separation: Command Layer (orchestrators with no file I/O), Agent Layer (domain-specific workers with tiered permissions), Hook Layer (lifecycle enforcement for security/tracking/context), and Infrastructure Layer (scripts, registry, filesystem). Commands delegate ALL work to agents via Task. Agents return structured `<agent_result>` XML. Hooks enforce invariants transparently. This pattern is already proven in the research phase and must be extended, not reinvented, for the execution pipeline.

**Major components:**
1. **Proposal command + proposal-writer agent** -- reads research artifacts, produces `proposal.md` (design + acceptance criteria) and `tasks.md` (YAML execution plan). The `tasks.md` format is a machine-readable contract that the apply command consumes mechanically.
2. **Apply command body (the keystone)** -- reads `tasks.md`, creates TaskCreate entries with `blockedBy`, executes waves by spawning domain-specific agents, runs model finalize between model and code phases, triggers verification, manages backpropagation retry, delegates git commit.
3. **Verifier + backpropagator agents** -- closed feedback loop. Verifier checks acceptance criteria against actual state (model queries, build, file inspection). Backpropagator creates fix tasks from gaps. Bounded by 3 retries with progressive escalation.
4. **Git manager agent** -- replaces hard-coded `git add -A && git commit` in lifecycle hooks. Branch policy enforcement via guard. Only `git add` and `git commit` allowed. Never creates branches.
5. **Model finalize gate** -- explicit task in `tasks.md` with all model tasks as dependencies. All code tasks depend on it. Makes the model-to-code synchronization point visible and auditable.

### Critical Pitfalls

1. **Wave execution deadlock from partial task failure** -- Claude Code's `blockedBy` has no failure propagation; failed tasks leave dependents permanently pending. Prevent with cascade-fail logic in the apply orchestrator and a deadlock detector (3 consecutive identical `TaskList` results = deadlock).

2. **Model finalize timing errors** -- finalize runs too early (after one model task, not all) or gets skipped entirely. Prevent by making finalize an explicit sentinel task in `tasks.md` with `blockedBy` on ALL model tasks, and ALL code tasks depending on it.

3. **Verify-fix spiral consuming 30+ minutes** -- backpropagator has no memory of previous attempts, creates identical failing fixes. Prevent with attempt-history tracking, progressive escalation (attempt 2 forces user approval, attempt 3 presents full history and asks).

4. **Parallel agent file conflicts** -- backend and frontend agents writing the same file in the same wave. Prevent with file ownership partitioning by agent type and guard hooks enforcing path constraints on Write/Edit.

5. **Guard hook bypass via JSON parse failure** -- existing guards fail open on `JSONDecodeError`, allowing unrestricted tool calls. Prevent by changing ALL `*-guard.py` hooks to fail closed. Fix this BEFORE creating new guards.

6. **Context window exhaustion in apply orchestrator** -- 7 context files injected into every Task spawn across 10+ tasks fills the orchestrator. Prevent with selective injection by agent type and concise `<agent_result>` responses (<10 lines).

## Implications for Roadmap

Based on research, suggested phase structure:

### Phase 0: Guard Hook Hardening

**Rationale:** Pitfall 6 (guard bypass via JSON parse) is a security vulnerability in existing code that will be replicated into every new guard created in Phase 1. Fix the pattern BEFORE creating new guards. This is low-effort, high-safety-value work.
**Delivers:** Fail-closed behavior for all `*-guard.py` hooks; convention documented; existing researcher guards patched.
**Addresses:** Pitfall 6 (guard bypass), security debt in existing code
**Avoids:** Replicating fail-open vulnerability across 4 new guard hooks
**Features:** None directly -- foundational safety fix

### Phase 1: New Agents (all parallelizable)

**Rationale:** Architecture research shows all four new agents have zero inter-dependencies. Each is a self-contained unit: agent `.md.hbs` template + guard hook `.py.hbs` + `fullstack-project.yaml` registration + `format-agent-decision.py` update. Building them in parallel is the fastest path to Phase 2.
**Delivers:** judo-proposal-writer, judo-verifier, judo-change-backpropagator, judo-git-manager agents with guards; model-designer-guard hook
**Addresses:** TS-1 (partially -- agent without command), TS-6 (agent), D-1 (agent), D-2 (agent), D-4 (guard)
**Avoids:** Pitfall 8 (template escaping) by establishing Handlebars/Python conventions during first agent creation
**Features from FEATURES.md:** Agents for TS-1, TS-6, D-1, D-2, D-4

### Phase 2: Command Bodies (partially parallel)

**Rationale:** Commands depend on agents (Phase 1) but proposal and apply have different dependency scopes. Proposal only needs proposal-writer. Apply needs ALL Phase 1 agents. Proposal can start as soon as proposal-writer is done; apply waits for all of Phase 1.
**Delivers:** `/judospec:proposal` command body (produces `proposal.md` + `tasks.md`), `/judospec:apply` command body (wave execution + model finalize + verification + fix loop + git delegation)
**Addresses:** TS-1 (command), TS-2, TS-3, TS-4, TS-5, TS-7, TS-8, TS-9, TS-10
**Avoids:** Pitfall 1 (zombie tasks -- cascade-fail in wave loop), Pitfall 2 (model finalize timing -- sentinel task), Pitfall 3 (retry spiral -- attempt history), Pitfall 4 (file conflicts -- ownership partitioning), Pitfall 7 (context exhaustion -- selective injection)
**Features from FEATURES.md:** TS-2 through TS-10, D-7 (build log management as part of model finalize)

**Apply command build order (incremental within Phase 2):**
1. Basic wave execution (TaskCreate + blockedBy + agent dispatch)
2. Model finalize sequence with sentinel gate task
3. Verification delegation (spawn verifier, process results)
4. Backpropagation with bounded retry and attempt history
5. Git commit delegation via git-manager

### Phase 3: Integration and Wiring

**Rationale:** These components depend on Phase 2 commands being testable. Git-manager delegation refactors existing lifecycle hooks. Resume enhancement needs apply's status data. E2E wiring needs apply's agent roster.
**Delivers:** Git-manager delegation in lifecycle hooks, resume with pipeline status, E2E testing wiring, help command rename
**Addresses:** D-2 (full integration), D-3 (rich resume), D-8 (wave progress), D-9 (E2E wiring), D-10 (help rename)
**Avoids:** Pitfall 5 (git branch context -- captured at apply start, passed to git-manager)

### Phase 4: Cleanup and Deferred Items

**Rationale:** Independent of execution pipeline. Can be done at any time. Low risk, low value relative to pipeline work.
**Delivers:** Dead code removal, skill assignment decisions, artifact discovery script, CLI mutation tracking
**Addresses:** D-5, D-6, D-11, D-12

### Phase Ordering Rationale

- **Phase 0 before Phase 1** because every new guard hook in Phase 1 would inherit the fail-open vulnerability if not fixed first. The fix is small (~20 lines per guard) and eliminates a class of security bugs.
- **Phase 1 before Phase 2** because commands spawn agents via Task -- the agent templates must exist before the command body can reference them. Architecture research confirms this is a hard dependency.
- **Proposal command before apply command** (within Phase 2) because apply reads `tasks.md` which is the output of proposal. Without a working proposal command, apply has no input to test against.
- **Phase 3 after Phase 2** because integration concerns (git delegation, resume status, E2E wiring) require the apply command to be functional enough to produce testable output.
- **Phase 4 independent** because cleanup items have no functional dependencies on the execution pipeline.

### Research Flags

Phases likely needing deeper research during planning:
- **Phase 2 (Apply command body):** Most complex single component in the system. Combines wave execution, model finalize, verification, backpropagation, and git delegation. The apply command is the keystone -- needs detailed design spec before implementation. Research the exact `TaskCreate`/`TaskUpdate` API surface for edge cases (task cancellation, retry semantics). Also needs research into the model finalize sequence (WIP #20) since it is JUDO-specific with no community precedent.
- **Phase 1 (Proposal-writer agent):** The `tasks.md` YAML schema is a contract between proposal-writer and apply. The exact schema needs specification. Research the proposal-writer's guard hook (path restrictions on Write) and the SubagentStop hook formatting.
- **Phase 3 (Git delegation):** Refactoring existing `phase-complete.py` and `archive-change.py` from direct git calls to delegation pattern. The hook-to-command-to-agent indirection is novel (no community precedent for hook output triggering agent spawn).

Phases with standard patterns (skip research-phase):
- **Phase 0 (Guard hardening):** Well-documented pattern. Change `except JSONDecodeError: allow_response()` to `block_response()`. No research needed.
- **Phase 1 (Verifier, backpropagator, git-manager agents):** Follow the same template pattern as existing researcher agents. Guard hooks follow the established model-researcher-guard pattern. Standard work.
- **Phase 4 (Cleanup):** File deletions, renames, and organizational decisions. No technical research needed.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Verified against official Claude Code v2.1 docs, community implementations, and existing codebase. Core primitives (TaskCreate/blockedBy, subagents, hooks) are stable and well-documented. |
| Features | HIGH | Feature list derives from direct codebase inspection (state.md WIP items) cross-referenced with community patterns and competitor analysis. The two-system distinction (JUDOSPEC templates vs OPSX commands) is well understood. |
| Architecture | HIGH | Architecture is largely already implemented in the research phase. The execution pipeline extends existing patterns (orchestrator sandbox, context injection, registry tracking) rather than introducing new ones. Primary source is the codebase itself. |
| Pitfalls | HIGH | Pitfalls identified from three converging sources: codebase analysis (existing vulnerabilities like fail-open guards), Claude Code platform constraints (no failure propagation in blockedBy), and community failure patterns (infinite retry, context exhaustion). |

**Overall confidence:** HIGH

### Gaps to Address

- **`tasks.md` YAML schema specification:** The exact format is referenced everywhere but not formally defined. The proposal-writer must produce it and the apply command must parse it. Define the schema as part of Phase 1 (proposal-writer agent) implementation.
- **Model finalize sequence validation:** The 5-step sequence (validate -> transform -> validate derived -> save -> build) is JUDO-specific with no community precedent. Needs hands-on validation in a consumer project during Phase 2.
- **Parallel execution reality check:** Claude Code issue #7406 reports that parallel Task calls sometimes execute sequentially. Verify actual parallelism in the consumer project environment during Phase 2.
- **Context injection filtering:** The current `inject-change-context.py` injects ALL context files for every agent. Selective injection by agent type is recommended but the filtering mechanism (how to pass agent type to the hook) is not designed.
- **Backpropagator attempt-history format:** Research identifies the need to track fix attempt history, but the exact format (append to proposal.md? separate attempts.md?) is not specified.
- **Build log size management:** Build logs for large JUDO projects can be 50MB+. The truncation strategy (last 20 lines to orchestrator, full log to file) needs size caps and rotation.

## Sources

### Primary (HIGH confidence)
- Claude Code Subagents Documentation (code.claude.com/docs/en/sub-agents) -- agent configuration, tools, permissions, hooks, maxTurns
- Claude Code Hooks Guide (code.claude.com/docs/en/hooks-guide) -- PreToolUse, PostToolUse, Stop hook lifecycle
- Claude Code Agent Teams Documentation (code.claude.com/docs/en/agent-teams) -- why NOT to use experimental teams
- Claude Code issue #4277 -- agentic loop detection needs
- Claude Code issue #7406 -- parallel execution bug
- Existing codebase: `openspec/state.md`, all `.hbs` templates, registry, hooks, scripts (direct inspection)

### Secondary (MEDIUM confidence)
- Claude Code Tasks Guide (claudefa.st/blog) -- task lifecycle, blockedBy, multi-session coordination
- Claude Code Sub-Agent Best Practices (claudefa.st/blog) -- parallel vs sequential patterns
- Spec-Driven Development with Claude Code (alexop.dev) -- real-world spec workflow
- Azure AI Agent Design Patterns (learn.microsoft.com) -- orchestration patterns
- Ralph Circuit Breaker Pattern (dev.to) -- runaway agent prevention
- Agents At Work 2026 Playbook (promptengineering.org) -- verification-aware planning
- OpenSpec Guide and GitHub -- spec-driven development reference

### Tertiary (LOW confidence)
- Claude Code Swarm Orchestration Skill (GitHub gist) -- multi-agent coordination patterns; community gist, unverified
- Claude Code Hidden Swarm (paddo.dev) -- swarm patterns analysis; single-author blog post

---
*Research completed: 2026-02-10*
*Ready for roadmap: yes*
