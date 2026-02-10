# Feature Research

**Domain:** Agent orchestration pipeline for Claude Code -- execution phase (proposal, apply, verify, archive) in a spec-driven JUDO ESM fullstack development workflow
**Researched:** 2026-02-10
**Confidence:** HIGH

## Context: Two Coexisting Systems

This project has two distinct agent orchestration layers:

1. **JUDOSPEC templates** (`.hbs` files) -- generated into consumer JUDO projects. These use the Command Orchestrator Sandbox pattern with specialized subagents (model-researcher, backend-developer, etc.), guard hooks, and a custom registry. The research phase is complete; execution phase is stub/WIP.

2. **OPSX commands + OpenSpec CLI** -- used in this template repository itself. These use the openspec CLI for schema-driven artifact workflows (new, continue, ff, apply, verify, archive, sync, explore). The apply skill already has wave execution via TaskCreate/blockedBy. The verify command has completeness/correctness/coherence checks.

Features below apply to the **JUDOSPEC template execution pipeline** (the system generated into consumer projects), informed by what already works in the OPSX layer and what the industry does.

---

## Feature Landscape

### Table Stakes (Pipeline Breaks Without These)

Features the execution pipeline needs to function at all. Missing any of these means the proposal-to-archive workflow cannot complete.

| # | Feature | Why Expected | Complexity | Notes |
|---|---------|--------------|------------|-------|
| TS-1 | **Proposal command + proposal-writer agent** | Without a command to produce `proposal.md` + `tasks.md`, there is no input for the apply command. The pipeline literally has no starting material. | HIGH | WIP #5 in state.md. Requires new command (`judospec:proposal`), new agent (`judo-proposal-writer`), guard hook restricting Write paths, SubagentStop hook, template registration. OPSX's `continue` already does this via openspec CLI -- JUDOSPEC needs its own orchestrator-sandboxed equivalent. |
| TS-2 | **Apply command body -- wave execution engine** | The apply command is currently frontmatter-only. Without an execution body, tasks.md is a dead document. | HIGH | WIP #4 in state.md. Must: read tasks.md via script, create tasks via TaskCreate with blockedBy dependencies, execute waves by spawning developer agents via Task, mark tasks complete in both Task tracking and tasks.md. OPSX's apply skill already demonstrates this pattern -- port the logic. |
| TS-3 | **Task dependency resolution (blockedBy graph)** | Tasks have inter-section dependencies. Without dependency tracking, the orchestrator either serializes everything (slow) or parallelizes incorrectly (broken). | MEDIUM | Claude Code 2.1+ natively supports TaskCreate with blockedBy. The challenge is correct graph construction from tasks.md sections, not the execution mechanism itself. Section N tasks blocked by last task of section N-1 is the baseline pattern. |
| TS-4 | **Parallel subagent dispatch** | Model tasks, backend tasks, and frontend tasks within a wave are independent. Without parallel dispatch, execution time scales linearly with task count. | MEDIUM | Claude Code supports parallel Task calls in a single message. Key constraint: respect `max_concurrent` from settings.json (default 3). Known issue: Claude sometimes thinks it runs in parallel but doesn't (github.com/anthropics/claude-code/issues/7406). Verify actual parallelism. |
| TS-5 | **Model finalize sequence** | After model tasks complete, derived models must be generated and validated before code tasks can proceed. Without this gate, backend/frontend code generates against stale or invalid model state. | HIGH | WIP #20. Sequence: validate ESM -> transform -> validate PSM/RDBMS -> verify derived -> save -> build. Each step must validate before proceeding. Failure at any step stops the pipeline. This is JUDO-specific and has no OPSX equivalent. |
| TS-6 | **Verifier agent** | Without verification, the pipeline has no feedback loop. Tasks complete but nobody checks if the actual implementation matches the proposal's acceptance criteria. The pipeline produces unverified output. | HIGH | WIP #3. Creates `judo-verifier` agent (Read, Write, Glob, Grep, Bash; no Edit/Task). Guard hook restricts Write to `verification.md`. Reads proposal.md acceptance criteria, queries actual model state via judo-cli graphql, outputs structured pass/fail per check. |
| TS-7 | **Supervision level integration** | Without configurable supervision, the pipeline is either fully automated (risky) or fully manual (slow). Users need control over how much human oversight the pipeline requires. | MEDIUM | Four levels from settings.json: 0=auto, 1=errors-only, 2=phase-boundaries, 3=debug/manual. Verifier and backpropagator behavior varies per level. The `--user-check` flag on apply forces level 3. |
| TS-8 | **Registry state tracking through execution** | The registry must track phase transitions (research -> proposal -> apply -> verify -> archive). Without this, resume cannot determine where a change is in the pipeline. | LOW | Registry infrastructure exists (register_change.py). Needs: phase derivation for proposal/apply/verify phases, correct last_command tracking. Incremental over existing code. |
| TS-9 | **Context injection for execution subagents** | Subagents spawned during apply need proposal.md, tasks.md, and relevant spec files in their context. Without injection, each subagent starts blind. | LOW | inject-change-context.py already handles this for research. Needs extension to inject proposal.md and tasks.md. Incremental change to existing hook. |
| TS-10 | **Task completion tracking (dual write)** | Tasks must be marked complete in both Claude's native Task tracking AND the tasks.md file. Without dual write, resume from a different session loses progress (if only Task tracking) or the orchestrator loses state (if only tasks.md). | LOW | OPSX apply skill already does this. Pattern: after subagent completes, orchestrator calls TaskUpdate(completed) AND edits tasks.md `- [ ]` -> `- [x]`. |

### Differentiators (Quality Improvements)

Features that make the pipeline robust, fast, or pleasant to use. The pipeline works without these but is fragile, slow, or frustrating.

| # | Feature | Value Proposition | Complexity | Notes |
|---|---------|-------------------|------------|-------|
| D-1 | **Backpropagator agent (fix loop)** | When verification finds gaps, automatically creates fix tasks and re-executes affected waves instead of failing and requiring manual intervention. Turns verification from a pass/fail gate into a self-healing loop. | HIGH | WIP #19. New agent (`judo-change-backpropagator`). Appends `## Gap Fixes` to proposal.md (audit trail), creates new task entries in tasks.md, returns new task IDs to orchestrator. Max 3 retries. Requires careful interaction with supervision_level. |
| D-2 | **Git manager agent** | Replaces hard-coded `git add -A && git commit` in lifecycle hooks with branch-aware, policy-enforcing commit delegation. Prevents accidental commits to develop/main, enforces ticket-number prefixed messages, never creates branches. | MEDIUM | WIP #14. New agent (`judo-git-manager`), haiku model (cheap/fast). Guard hook whitelists only `git add` and `git commit`. Requires refactoring phase-complete.py and archive-change.py from direct git calls to delegation pattern. |
| D-3 | **Rich resume with pipeline status** | When user runs `judospec:resume`, show per-change status (phase, task progress X/Y, files touched, last command, blockers) before selection. Doubles as a status view -- "just checking, don't restore" option. Eliminates need for a separate status command. | MEDIUM | WIP #15. Enhances existing resume command. Needs `get_tasks.py --summary` mode for lightweight task counts. Selection prompt gains "View status only" option. |
| D-4 | **Model-designer guard hook** | Block Write/Edit on model-designer agent so model changes only happen via CLI mutations, never via direct file writing. Prevents model file corruption from agents that don't understand XMI format. | LOW | WIP #8. Simple PreToolUse guard. Block Write and Edit tools, allow Bash unrestricted. Low implementation cost, high safety value. |
| D-5 | **CLI mutation tracking** | Track model changes made by model-designer via Bash (judo-cli mutations) in the registry, since track_files.py only fires on Write/Edit. Without this, model changes are invisible to resume and status views. | MEDIUM | WIP #9. Three options: (A) PostToolUse Bash hook on model-designer detecting judo-cli commands, (B) command-level scan in apply Stop hook using `git diff --name-only model/`, (C) phase-complete.py scan. Option C is simplest (post-phase git diff). |
| D-6 | **Artifact discovery script** | Script that lists all artifact paths for a change as JSON. Commands use this instead of Glob patterns to find what `@` refs to pass to subagents. Makes context injection explicit and schema-aware. | LOW | WIP #2. Alternative: commands use Glob directly (already works in research). Script is cleaner but optional. |
| D-7 | **Build log management** | Redirect build output to `judospec/changes/<id>/logs/build.log`. Orchestrator sees only exit code + tail 20 lines. Prevents context window fill from verbose Maven/build output. Investigation agents can grep the full log on failures. | LOW | Part of WIP #20 (model finalize). Simple stdout redirect pattern. High value for context window preservation. |
| D-8 | **Wave progress reporting** | During apply execution, display wave progress: "Wave 2/4: [entity task, interceptor task] executing... Wave 1 complete (3/3)". Gives users visibility into parallel execution state. | LOW | Enhance apply command body with progress output between waves. OPSX apply already does this. |
| D-9 | **E2E testing agent wiring** | Wire `judo-e2e-testing` into the apply command's agent roster so E2E tests can be created as part of wave execution. Currently orphaned -- agent exists but no command spawns it. | LOW | WIP #16. Add to apply's agent spawn logic alongside backend-developer and frontend-developer. Needs tasks.md to support `agent: judo-e2e-testing` assignments. |
| D-10 | **Help command migration** | Rename `judo-help` to `judospec:help` and scope to judospec workflow guidance. Recommends appropriate commands for user's situation (quick vs full pipeline). | LOW | WIP #18. File rename + content update. Same read-only tools (Read, Glob, Grep). Fork context with sonnet. |
| D-11 | **Dead code removal** | Remove `judo-deployment` agent and `judo-deployment-docs` skill. No command or agent references them. Reduces template surface and confusion. | LOW | WIP #7. Delete agent template, remove from fullstack-project.yaml, remove associated skill. |
| D-12 | **Unassigned skill resolution** | Decide fate of `judo-domain-docs` and `judo-agent-documenter` skills -- assign to agents, create utility agents, or document as user-invoked. Currently orphaned. | LOW | WIP #17. Decision required, not just implementation. Domain-docs likely user-invoked. Agent-documenter possibly assigned to a future template-maintenance agent. |

### Anti-Features (Deliberately NOT Building)

Features that seem good but create problems in this context.

| Anti-Feature | Why Requested | Why Problematic | Alternative |
|--------------|---------------|-----------------|-------------|
| **Separate `/judospec:verify` command** | Seems natural for users to verify manually whenever they want. | Verification is tightly coupled to apply's execution context (task completion state, model state, recent changes). Making it user-callable breaks the orchestrator sandbox -- verifier needs apply's context to know what to check. A standalone verify invoked at random times would either verify nothing (no context) or re-read everything (expensive). | Verifier is a subagent of apply, not a standalone command. Users who want manual verification use `--user-check` flag on apply, which stops before auto-verify and returns control. |
| **Separate `/judospec:status` command** | Users want to see pipeline state without committing to resume. | Creates a maintenance burden for a second status view. Resume already queries the same data (registry, tasks, phase). Two commands showing status diverge over time. | Enhance resume with "View status only -- don't restore" exit option (D-3). One command, two modes. |
| **Automatic branch creation** | Git manager could auto-create feature branches when none exists. | Branch naming requires ticket context and team conventions that agents cannot reliably determine. Wrong branch names require manual cleanup. Creating branches is a human-intent decision. | Git manager uses AskUserQuestion to prompt user to create a branch. Agent never creates branches itself. |
| **Full pipeline replay** | Re-run the entire research -> proposal -> apply -> verify chain from scratch. | Expensive, wasteful when only one phase needs re-execution. Research and proposal artifacts are designed to be frozen and reused. | Individual phase re-entry: re-run apply with updated tasks.md, re-run research with append mode, manually edit proposal if design changed. |
| **Real-time inter-agent communication** | Agents sharing state mid-execution (e.g., model-designer notifying backend-developer of a schema change during the same wave). | Massively increases complexity for marginal benefit. Wave boundaries provide natural synchronization points. The model finalize sequence between model and code phases handles this cleanly. | Wave-based execution with model finalize as the synchronization gate between phases. Agents within a wave work on independent tasks by design. |
| **Auto-retry on any subagent failure** | Automatically retry failed subagents without user intervention. | Hides errors, risks infinite retry loops, wastes tokens on consistently failing tasks. Not all failures are transient -- many indicate spec ambiguity or impossible tasks that need human judgment. | Backpropagator handles verification failures (structured, max 3 retries). For task execution failures: mark task as blocked, surface to user, continue with unblocked tasks. |
| **Centralized logging agent** | A dedicated agent/hook that aggregates all agent logs into a unified view. | Spec `agent-logging-hooks` was correctly REMOVED. Native Claude Code logging + registry pointers provide sufficient observability. A logging agent adds overhead to every subagent call for marginal tracing benefit. | Registry's `files_touched` column + `last_command` tracking + native Claude Code session logs. |

## Feature Dependencies

```
TS-1 (proposal command)
    |
    v
TS-2 (apply command body)
    |--- requires ---> TS-3 (task dependency resolution)
    |--- requires ---> TS-4 (parallel subagent dispatch)
    |--- requires ---> TS-9 (context injection for execution)
    |--- requires ---> TS-10 (dual task tracking)
    |
    |--- requires ---> TS-5 (model finalize) [only when tasks include model-designer]
    |
    v
TS-6 (verifier agent)
    |--- requires ---> TS-7 (supervision level integration)
    |
    v
D-1 (backpropagator) --- enhances ---> TS-6

D-2 (git manager) --- enhances ---> TS-2 (replaces hard-coded git in lifecycle hooks)
D-3 (rich resume) --- independent (enhances UX only)
D-4 (model-designer guard) --- independent (safety, can ship anytime)
D-5 (CLI mutation tracking) --- enhances ---> D-4 (completes model-designer safety story)
D-6 (artifact discovery) --- enhances ---> TS-9 (cleaner context injection)
D-7 (build log mgmt) --- enhances ---> TS-5 (prevents context fill during finalize)
D-8 (wave progress) --- enhances ---> TS-2 (UX during apply)
D-9 (e2e test wiring) --- enhances ---> TS-2 (adds agent to roster)
D-10 (help migration) --- independent
D-11 (dead code removal) --- independent
D-12 (skill resolution) --- independent
```

### Dependency Notes

- **TS-1 (proposal) requires nothing upstream**: research.md already exists from the completed research phase. The proposal command reads it and produces proposal.md + tasks.md.
- **TS-2 (apply body) requires TS-1**: apply reads tasks.md which is produced by proposal. Without it, apply has nothing to execute.
- **TS-5 (model finalize) is conditional**: only runs when tasks.md includes model-designer agent assignments. Pure backend/frontend changes skip it entirely.
- **TS-6 (verifier) requires TS-2**: verification is triggered at the end of apply's wave execution loop. Without apply, there is nothing to verify.
- **D-1 (backpropagator) requires TS-6**: backpropagation is triggered by verification failures. Without a verifier, there are no gaps to fix.
- **D-2 (git manager) enhances TS-2 but is not blocking**: apply can ship with the current hard-coded git in lifecycle hooks. Git manager is a safety/quality improvement.
- **D-4 (model-designer guard) conflicts with nothing**: pure safety feature, can be implemented at any time independently of the execution pipeline.

## MVP Definition

### Launch With (v1)

The minimum set to make the proposal-to-archive pipeline actually work end-to-end:

- [x] TS-1: Proposal command + proposal-writer agent -- without this, no tasks.md exists
- [x] TS-2: Apply command body with wave execution -- the core execution engine
- [x] TS-3: Task dependency resolution -- required for correct execution order
- [x] TS-4: Parallel subagent dispatch -- required for reasonable execution time
- [x] TS-5: Model finalize sequence -- required for JUDO model integrity
- [x] TS-8: Registry state tracking -- required for resume to work across phases
- [x] TS-9: Context injection extension -- required for subagents to have context
- [x] TS-10: Task completion dual write -- required for cross-session resume

### Add After Validation (v1.x)

Features to add once the core pipeline is proven:

- [ ] TS-6: Verifier agent -- add once apply produces output that can be verified
- [ ] TS-7: Supervision level -- add alongside verifier
- [ ] D-1: Backpropagator -- add once verification identifies real gaps to fix
- [ ] D-2: Git manager -- add when hard-coded git causes branch/commit problems
- [ ] D-4: Model-designer guard -- add for safety (low cost, ship early)
- [ ] D-7: Build log management -- add when context window fill becomes a problem

### Future Consideration (v2+)

Features to defer until the pipeline is stable:

- [ ] D-3: Rich resume -- defer until multiple users report confusion about pipeline state
- [ ] D-5: CLI mutation tracking -- defer until model changes are invisible in practice
- [ ] D-8: Wave progress reporting -- defer until users complain about lack of visibility
- [ ] D-9: E2E testing wiring -- defer until backend/frontend task execution is stable
- [ ] D-10: Help migration -- cosmetic, defer until namespace consistency matters
- [ ] D-11: Dead code removal -- cleanup, defer until it causes confusion
- [ ] D-12: Skill resolution -- decision only, defer until skills are actively needed

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority |
|---------|------------|---------------------|----------|
| TS-1 Proposal command | HIGH | HIGH | P1 |
| TS-2 Apply body | HIGH | HIGH | P1 |
| TS-3 Task dependencies | HIGH | MEDIUM | P1 |
| TS-4 Parallel dispatch | HIGH | MEDIUM | P1 |
| TS-5 Model finalize | HIGH | HIGH | P1 |
| TS-6 Verifier agent | HIGH | HIGH | P1 |
| TS-7 Supervision level | MEDIUM | MEDIUM | P1 |
| TS-8 Registry tracking | MEDIUM | LOW | P1 |
| TS-9 Context injection ext | MEDIUM | LOW | P1 |
| TS-10 Dual task tracking | MEDIUM | LOW | P1 |
| D-1 Backpropagator | HIGH | HIGH | P2 |
| D-2 Git manager | MEDIUM | MEDIUM | P2 |
| D-3 Rich resume | MEDIUM | MEDIUM | P2 |
| D-4 Model-designer guard | MEDIUM | LOW | P2 |
| D-5 CLI mutation tracking | LOW | MEDIUM | P3 |
| D-6 Artifact discovery | LOW | LOW | P3 |
| D-7 Build log mgmt | MEDIUM | LOW | P2 |
| D-8 Wave progress | LOW | LOW | P3 |
| D-9 E2E test wiring | LOW | LOW | P3 |
| D-10 Help migration | LOW | LOW | P3 |
| D-11 Dead code removal | LOW | LOW | P3 |
| D-12 Skill resolution | LOW | LOW | P3 |

**Priority key:**
- P1: Must have for pipeline to function end-to-end
- P2: Should have, add after core pipeline works
- P3: Nice to have, future consideration

## Competitor / Reference Analysis

| Feature | OPSX/OpenSpec (this repo) | GitHub Spec Kit | Claude Flow | JUDOSPEC (planned) |
|---------|--------------------------|-----------------|-------------|-------------------|
| Proposal/spec creation | openspec CLI + continue command | Spec-driven.md template | N/A (not spec-driven) | judospec:proposal command with dedicated writer agent |
| Task execution | Apply skill with TaskCreate/blockedBy waves | Manual implementation | Swarm workers with task list | Apply command with orchestrator sandbox + domain-specific agents |
| Verification | Verify command (completeness/correctness/coherence) | No built-in verify | No built-in verify | Verifier subagent with judo-cli graphql model state checks |
| Fix loop | None (manual) | None | None | Backpropagator agent with max 3 retries |
| Git management | Manual user commits | Manual | Manual | Git manager agent with branch policy enforcement |
| Supervision control | None (always interactive) | None | Ecomode (token efficiency) | 4-level supervision_level in settings.json |
| Domain-specific agents | Generic subagents | None | Generic workers | model-designer, backend-developer, frontend-developer, integration-testing, e2e-testing |
| Model integrity gate | N/A (no model concept) | N/A | N/A | Model finalize sequence (validate -> transform -> verify -> save -> build) |
| Resume / state | openspec list + continue | Git-based state | Session persistence | Registry-based resume with task hydration |

**Key differentiator:** JUDOSPEC is the only system that combines spec-driven workflow with domain-specific agent specialization AND a model integrity gate. The model finalize sequence is unique to JUDO's ESM-based architecture and has no equivalent in generic agent orchestration frameworks.

## Sources

- [Claude Code Tasks: Complete Guide](https://www.dplooy.com/blog/claude-code-tasks-complete-guide-to-ai-agent-workflow) -- TaskCreate/blockedBy patterns
- [Claude Code Sub-Agents: Parallel vs Sequential](https://claudefa.st/blog/guide/agents/sub-agent-best-practices) -- parallel dispatch patterns
- [Claude Code issue #7406: Parallel execution bug](https://github.com/anthropics/claude-code/issues/7406) -- known parallel dispatch issue
- [Agents At Work: 2026 Playbook](https://promptengineering.org/agents-at-work-the-2026-playbook-for-building-reliable-agentic-workflows/) -- verification-aware planning, retry with backoff
- [AI Agent Orchestration Patterns - Azure](https://learn.microsoft.com/en-us/azure/architecture/ai-ml/guide/ai-agent-design-patterns) -- sequential/parallel orchestration patterns
- [OpenSpec Guide](https://redreamality.com/garden/notes/openspec-guide/) -- spec-driven development architecture
- [OpenSpec GitHub](https://github.com/Fission-AI/OpenSpec) -- CLI features, workflow schemas
- [GitHub Spec Kit](https://github.com/github/spec-kit/blob/main/spec-driven.md) -- spec-driven.md reference
- [Claude Code Agent Teams](https://code.claude.com/docs/en/agent-teams) -- official multi-agent coordination docs
- [Claude Code Hidden Swarm](https://paddo.dev/blog/claude-code-hidden-swarm/) -- swarm patterns analysis
- Project state: `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/openspec/state.md` (HIGH confidence -- primary source)
- OPSX commands: `.claude/commands/opsx/*.md` (HIGH confidence -- direct codebase inspection)
- OpenSpec skills: `.claude/skills/openspec-*-change/SKILL.md` (HIGH confidence -- direct codebase inspection)

---
*Feature research for: Agent orchestration execution pipeline (JUDOSPEC)*
*Researched: 2026-02-10*
