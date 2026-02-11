# Architecture Research

**Domain:** Claude Code Agent Orchestration -- JUDOSPEC Execution Pipeline
**Researched:** 2026-02-10
**Confidence:** HIGH (primary source: existing codebase, state.md, hook/command implementations)

## System Overview

```
                    USER
                     |
                     v
    ============================================
    |         COMMAND LAYER (Orchestrators)     |
    |   disallowedTools: Read, Write, Edit     |
    |   runs: Glob, Grep, Bash(scripts), Task  |
    |------------------------------------------|
    |  research  proposal  apply  archive      |
    |  resume    quick     help                |
    ============================================
         |              |             |
         v              v             v
    ============================================
    |         AGENT LAYER (Workers)            |
    |  Tiered permissions, skill-loaded        |
    |----|----------|----------|---------------|
    | T1 Researchers | T2 Summarizer          |
    | T3 Developers  | T4 Infrastructure      |
    ============================================
         |              |             |
         v              v             v
    ============================================
    |          HOOK LAYER (Lifecycle)          |
    |  PreToolUse | PostToolUse | Stop        |
    |-----------------------------------------|
    | guards   context-inject  registry       |
    | track    mermaid         phase-complete  |
    | decisions                archive-change  |
    ============================================
         |              |             |
         v              v             v
    ============================================
    |       INFRASTRUCTURE LAYER              |
    |  Scripts | Registry | Filesystem        |
    |-----------------------------------------|
    | judospec_registry.py  (SQLite)          |
    | get_tasks.py          (native storage)  |
    | add-spec.py           (scaffolding)     |
    | settings.json         (configuration)   |
    | meta.json anchors     (per-change)      |
    ============================================
```

### Component Responsibilities

| Component | Responsibility | Communicates With |
|-----------|----------------|-------------------|
| **Commands** | Orchestrate workflow phases; spawn agents via Task; enforce sandbox (no Read/Write/Edit) | Agents (via Task), Scripts (via Bash), Hooks (via frontmatter) |
| **Agents** | Execute domain-specific work with tiered tool permissions; return `<agent_result>` XML | Commands (parent), Skills (loaded), Hooks (guard/track) |
| **Hooks** | Enforce security boundaries (guards), inject context (PreToolUse), track state (PostToolUse/Stop) | Registry (write), Filesystem (read state.md, meta.json), Agents (intercept) |
| **Registry** | SQLite database tracking change lifecycle: session_uuid, phase, files_touched, status | Hooks (write), Scripts (read/write), Commands (read via Bash) |
| **Scripts** | Data access layer for commands; JSON interface to registry and native task storage | Registry (query), Native storage (~/.claude/tasks/), Commands (stdout) |
| **Settings** | Configuration source for workflow behavior (supervision_level, auto_commit, max_iterations) | Hooks (read), Commands (read indirectly via embedded protocol) |
| **Filesystem Artifacts** | Change directory tree: description.md, research.md, proposal.md, tasks.md, verification.md, meta.json | Agents (write), Hooks (inject @path refs), Commands (Glob discovery) |

## Recommended Project Structure

This describes the execution pipeline components and where they live within the existing template structure:

```
.claude/
  commands/judospec/
    research.md.hbs          # DONE - orchestrator with full body
    resume.md.hbs             # DONE - Clone & Hydrate orchestrator
    apply.md.hbs              # WIP #4 - needs wave execution body
    archive.md.hbs            # DONE - frontmatter-only phase marker
    proposal.md.hbs           # WIP #5 - NOT CREATED
    help.md.hbs               # WIP #18 - rename from judo-help
  agents/
    judo-model-researcher.md.hbs        # DONE
    judo-backend-researcher.md.hbs      # DONE
    judo-frontend-researcher.md.hbs     # DONE
    judo-research-summarizer.md.hbs     # DONE
    judo-model-designer.md.hbs          # DONE (needs guard - WIP #8)
    judo-backend-developer.md.hbs       # DONE
    judo-frontend-developer.md.hbs      # DONE
    judo-integration-testing.md.hbs     # DONE
    judo-e2e-testing.md.hbs             # DONE (orphaned - WIP #16)
    judo-proposal-writer.md.hbs         # WIP #5 - NOT CREATED
    judo-verifier.md.hbs                # WIP #3 - NOT CREATED
    judo-change-backpropagator.md.hbs   # WIP #19 - NOT CREATED
    judo-git-manager.md.hbs             # WIP #14 - NOT CREATED
  hooks/judospec/
    guards/
      model-researcher-guard.py.hbs     # DONE
      backend-researcher-guard.py.hbs   # DONE
      frontend-researcher-guard.py.hbs  # DONE
      model-designer-guard.py.hbs       # WIP #8 - NOT CREATED
      git-manager-guard.py.hbs          # WIP #14 - NOT CREATED
      proposal-writer-guard.py.hbs      # WIP #5 - NOT CREATED
      verifier-guard.py.hbs             # WIP #3 - NOT CREATED
      backpropagator-guard.py.hbs       # WIP #19 - NOT CREATED
    context/
      inject-change-context.py.hbs      # DONE
    registry/
      register_change.py.hbs            # DONE
      track_files.py.hbs                # DONE
    lifecycle/
      phase-complete.py.hbs             # DONE (needs git-manager delegation - WIP #14)
      archive-change.py.hbs             # DONE (needs git-manager delegation - WIP #14)
    decisions/
      format-agent-decision.py.hbs      # DONE (add new agents - WIP #3, #5, #19)
    mermaid/
      inject.py.hbs                     # DONE
      strip.py.hbs                      # DONE
      whole-model.py.hbs                # DONE
  scripts/
    judospec_registry.py.hbs            # DONE
    get_tasks.py.hbs                    # DONE
    add-spec.py.hbs                     # DONE
    get_change_artifacts.py.hbs         # WIP #2 - NOT CREATED (may be unnecessary)
  settings.json.hbs                     # DONE
```

### Structure Rationale

- **commands/judospec/**: All JUDOSPEC workflow commands grouped under a namespace. Each command is an orchestrator that delegates to agents.
- **agents/**: Flat namespace. Agent names use `judo-` prefix for consistency. Each agent has a single responsibility aligned with a domain or workflow function.
- **hooks/judospec/**: Organized by function (guards, context, registry, lifecycle, decisions, mermaid). This separation makes it clear which hook serves which purpose.
- **scripts/**: Data access layer. Commands invoke these via Bash to get structured JSON without reading files directly.

## Architectural Patterns

### Pattern 1: Command Orchestrator Sandbox

**What:** Commands coordinate workflow by spawning agents and invoking scripts. They are forbidden from reading or writing files directly (via `disallowedTools: [Read, Write, Edit]`).

**When to use:** Every JUDOSPEC workflow command (research, proposal, apply, archive, resume).

**Trade-offs:**
- Pro: Commands stay lean (no file content in context window), security boundary enforced
- Pro: Agents can be parallelized without command-level contention
- Con: Requires all data access to go through scripts (adds indirection)
- Con: Context injection hook needed to pass file references to agents

**Example (from research.md.hbs):**
```
Command: /judospec:research
  1. Bash: python3 add-spec.py --new-change --topic "..."  (scaffold)
  2. Glob: model/*.model  (detect content)
  3. Task: spawn judo-model-researcher  (parallel)
  4. Task: spawn judo-backend-researcher  (parallel)
  5. Task: spawn judo-frontend-researcher  (parallel)
  6. [wait for all]
  7. Task: spawn judo-research-summarizer  (sequential)
  8. Display summary (no file reading)
```

### Pattern 2: Task-Based Wave Execution

**What:** The apply command reads `tasks.md` (via script), creates `TaskCreate` entries with `blockedBy` dependencies, then executes in waves. Claude Code's native task system handles parallelism within each wave.

**When to use:** The `/judospec:apply` command body (WIP #4).

**Trade-offs:**
- Pro: Leverages Claude Code's native `TaskCreate`/`blockedBy` for dependency management
- Pro: Parallel execution within waves is automatic
- Con: Wave boundaries must be explicitly managed by the orchestrator
- Con: Model finalize sequence creates a hard boundary between model and code phases

**Example (from state.md WIP #4):**
```
tasks.md input:
  T1: Create enum      (model-designer, blockedBy: [])
  T2: Create entity    (model-designer, blockedBy: [T1])
  T3: Add interceptor  (backend-developer, blockedBy: [T2])
  T4: Add hook         (frontend-developer, blockedBy: [T2])

Wave execution:
  Wave 1: [T1]           -> model-designer
  Wave 2: [T2]           -> model-designer
  --- MODEL FINALIZE ---  (validate, transform, save, build)
  Wave 3: [T3, T4]       -> backend-dev + frontend-dev (PARALLEL)
```

### Pattern 3: Verify-Fix Loop

**What:** After all tasks complete, the apply orchestrator spawns `judo-verifier` which reads `proposal.md` acceptance criteria and queries actual model/code state. If gaps are found, `judo-change-backpropagator` creates fix tasks, and the orchestrator re-executes affected waves.

**When to use:** End of the apply command execution (WIP #3, #19).

**Trade-offs:**
- Pro: Catches drift between proposal intent and actual implementation
- Pro: Bounded retry (max 3 attempts) prevents infinite loops
- Pro: Controlled by `supervision_level` setting for different trust levels
- Con: Each retry cycle adds latency
- Con: Some gaps require human architectural decisions (cannot be auto-fixed)

### Pattern 4: @ File Injection via Context Hook

**What:** The `inject-change-context.py` PreToolUse hook on Task intercepts agent spawning and auto-prepends `@path/to/file` references to the agent prompt. Claude Code expands these into full file content in the agent's context.

**When to use:** Every command that spawns agents via Task (research, proposal, apply).

**Trade-offs:**
- Pro: Orchestrator does not need to know which context files exist (hook discovers them)
- Pro: All agents in a wave get identical baseline context automatically
- Con: Files must be small enough to fit in agent context (size constraint)
- Con: Double-injection risk mitigated by marker check (`INJECTION_MARKER`)

### Pattern 5: Git Manager Delegation

**What:** Instead of hooks directly running `git add -A && git commit`, lifecycle hooks delegate to a `judo-git-manager` agent via Task. The agent validates branch policy, constructs commit messages from ticket numbers, and only commits on feature branches.

**When to use:** End of apply (phase-complete.py) and archive (archive-change.py) commands (WIP #14).

**Trade-offs:**
- Pro: Branch policy enforced (no commits to develop/main)
- Pro: Consistent commit message format
- Con: Extra indirection (hook -> command -> Task -> agent -> git)
- Con: Requires guard hook to restrict git-manager to only `git add`/`git commit`

## Data Flow

### Full Pipeline Flow

```
USER: /judospec:research "add customer feature"
    |
    v
[research command]
    |-- Bash: add-spec.py --new-change --topic "add-customer-feature"
    |-- Glob: detect project content
    |-- Task(parallel): model-researcher, backend-researcher, frontend-researcher
    |       |                                        |
    |       |-- [inject-change-context.py hooks]     |
    |       |-- agents write to research/{domain}.md |
    |       |-- [track_files.py records writes]      |
    |       |-- [format-agent-decision.py on stop]   |
    |       v                                        v
    |-- Task(sequential): research-summarizer
    |       |-- reads @research/model.md, @research/backend.md, @research/frontend.md
    |       |-- writes research.md
    |       v
    |-- [register_change.py Stop hook: phase=research]
    v
OUTPUT: research.md + research/{model,backend,frontend}.md

USER: /judospec:proposal "add-customer-feature"
    |
    v
[proposal command] (WIP #5)
    |-- [inject-change-context.py injects @research.md, @description.md]
    |-- Task: judo-proposal-writer
    |       |-- reads @research.md (auto-injected)
    |       |-- writes proposal.md (design + acceptance criteria)
    |       |-- writes tasks.md (YAML task plan for apply)
    |       v
    |-- [register_change.py Stop hook: phase=proposal]
    v
OUTPUT: proposal.md + tasks.md

USER: /judospec:apply "add-customer-feature"
    |
    v
[apply command] (WIP #4)
    |-- Bash: read tasks.md via script -> JSON task list
    |-- TaskCreate: create all tasks with blockedBy dependencies
    |-- WAVE LOOP:
    |   |-- Pick unblocked tasks
    |   |-- Task(parallel): spawn appropriate agents per task
    |   |       |-- model-designer for model tasks
    |   |       |-- backend-developer for backend tasks
    |   |       |-- frontend-developer for frontend tasks
    |   |       |-- e2e-testing/integration-testing for test tasks
    |   |       v
    |   |-- TaskUpdate: mark completed
    |   |-- CHECK: all model tasks done?
    |   |       |-- YES: MODEL FINALIZE (validate->transform->save->build)
    |   |       |-- NO: continue waves
    |   v
    |-- VERIFY (WIP #3):
    |   |-- Task: judo-verifier
    |   |       |-- reads @proposal.md acceptance criteria
    |   |       |-- queries model via judo-cli
    |   |       |-- writes verification.md (pass/fail per check)
    |   |       v
    |   |-- IF GAPS:
    |   |   |-- Task: judo-change-backpropagator (WIP #19)
    |   |   |       |-- reads verification.md gaps + proposal.md
    |   |   |       |-- appends Gap Fixes section to proposal.md
    |   |   |       |-- adds fix tasks to tasks.md
    |   |   |       v
    |   |   |-- RE-EXECUTE affected waves (max 3 retries)
    |   v
    |-- GIT COMMIT (WIP #14):
    |   |-- Task: judo-git-manager
    |   |       |-- validates feature branch
    |   |       |-- git add <specific-files> && git commit
    |   v
    |-- [register_change.py: phase=apply-complete]
    |-- [phase-complete.py: marks registry]
    v
OUTPUT: implemented code + verification.md + commit

USER: /judospec:archive "add-customer-feature"
    |
    v
[archive command]
    |-- [register_change.py: status=archived]
    |-- [archive-change.py: archive registry + auto-commit]
    v
OUTPUT: registry status=archived
```

### State Management Flow

```
[Command execution]
    |
    v
[register_change.py] --writes--> [SQLite registry]
    |                                    ^
    |                                    |
    +--writes--> [meta.json]        [track_files.py] --updates--> files_touched
                                         ^
                                         |
                                    [Agent Write/Edit operations]

[Resume command]
    |
    +--reads--> [SQLite registry] ---> active changes list
    |
    +--invokes--> [get_tasks.py] --reads--> [~/.claude/tasks/<uuid>/]
    |
    +--TaskCreate--> [hydrated tasks in current session]
```

### Key Data Flows

1. **Research artifacts flow downstream:** `research/{model,backend,frontend}.md` -> `research.md` -> injected into proposal-writer context -> informs `proposal.md` design decisions.

2. **Proposal feeds execution:** `proposal.md` (acceptance criteria) + `tasks.md` (execution plan) are the two artifacts that bridge the design phase and the execution phase. The apply command consumes `tasks.md` mechanically and passes `proposal.md` to the verifier.

3. **Registry is the session bridge:** When a Claude Code session ends, all in-memory Task state is lost. The registry (SQLite) + meta.json + native task storage (`~/.claude/tasks/`) provide the persistence layer that `/judospec:resume` uses to reconstruct session state.

4. **Context injection is automatic:** The `inject-change-context.py` hook intercepts every `Task` call from JUDOSPEC commands and prepends `@path` references for the active change's artifacts. Agents never need to discover context themselves.

5. **Verification closes the loop:** `proposal.md` acceptance criteria -> `verification.md` gap analysis -> `backpropagator` fix tasks -> re-execution. This is a closed feedback loop bounded by 3 retries.

## Component Dependency Graph and Build Order

### Dependency Analysis

The execution pipeline has clear dependency chains. Components below depend on components above:

```
LAYER 0 (Foundation - already DONE):
  registry.py, settings.json, register_change.py, track_files.py,
  inject-change-context.py, format-agent-decision.py,
  existing agents (researchers, summarizer, developers, testers)

LAYER 1 (New Agents - no inter-dependencies):
  judo-proposal-writer     (needs: guard hook, format-agent-decision entry)
  judo-verifier             (needs: guard hook, format-agent-decision entry)
  judo-change-backpropagator (needs: guard hook, format-agent-decision entry)
  judo-git-manager          (needs: guard hook)
  model-designer-guard      (standalone guard)

LAYER 2 (Command Bodies - depend on LAYER 1 agents):
  /judospec:proposal body   (depends on: judo-proposal-writer)
  /judospec:apply body      (depends on: ALL Layer 1 agents + model finalize logic)

LAYER 3 (Integration - depends on LAYER 2):
  git-manager delegation    (refactor phase-complete.py + archive-change.py)
  resume enhancement        (depends on: apply body being testable)
  e2e-testing wiring        (depends on: apply body spawn list)

LAYER 4 (Cleanup):
  remove judo-deployment    (standalone)
  utility skill decisions   (standalone)
  help rename               (standalone)
```

### Suggested Build Order

Build order must respect these constraints:
1. Agents before the commands that spawn them
2. Guard hooks before the agents they protect
3. Format-agent-decision updates alongside new agents
4. Apply body after ALL agents it spawns exist

**Phase 1: New Agents (can be built in parallel)**

These four agents have no dependencies on each other. Each requires: agent .md.hbs template, guard hook .py.hbs, fullstack-project.yaml registration, format-agent-decision.py update.

| Component | WIP | Can Parallelize With | Rationale |
|-----------|-----|----------------------|-----------|
| judo-proposal-writer + guard | #5 (partial) | verifier, backpropagator, git-manager | Standalone agent, no cross-agent deps |
| judo-verifier + guard | #3 | proposal-writer, backpropagator, git-manager | Standalone agent, no cross-agent deps |
| judo-change-backpropagator + guard | #19 | proposal-writer, verifier, git-manager | Standalone agent, no cross-agent deps |
| judo-git-manager + guard | #14 (partial) | proposal-writer, verifier, backpropagator | Standalone agent, no cross-agent deps |
| model-designer-guard | #8 | ALL above | Standalone guard, existing agent |

**Phase 2: Command Bodies (sequential within, parallel across)**

| Component | WIP | Depends On | Notes |
|-----------|-----|------------|-------|
| /judospec:proposal command body | #5 | judo-proposal-writer (Phase 1) | Creates proposal.md + tasks.md |
| /judospec:apply command body | #4 | ALL Phase 1 agents | Wave execution + model finalize + verify + fix loop |

The proposal command can be built and tested independently of the apply command. The apply command is the most complex single component.

**Phase 3: Integration (after Phase 2 commands are testable)**

| Component | WIP | Depends On | Notes |
|-----------|-----|------------|-------|
| Git-manager delegation in hooks | #14 | git-manager agent + apply body | Refactor phase-complete.py, archive-change.py |
| Resume enhancement | #15 | Apply body (for status data) | Rich status display |
| E2E testing wiring | #16 | Apply body spawn list | Wire into apply wave execution |
| Help rename | #18 | Proposal + apply (for workflow docs) | Reference new commands |

**Phase 4: Cleanup (independent, any time)**

| Component | WIP | Depends On | Notes |
|-----------|-----|------------|-------|
| Remove judo-deployment | #7 | Nothing | Dead code removal |
| Utility skill decisions | #17 | Nothing | Organizational decision |
| get_change_artifacts.py | #2 | Nothing | May be unnecessary (Glob works) |
| CLI mutation tracking | #9 | Model-designer guard (#8) | Depends on guard being in place first |

### What Can Be Built in Parallel

```
Phase 1 (ALL in parallel):
  +-- judo-proposal-writer agent + guard
  +-- judo-verifier agent + guard
  +-- judo-change-backpropagator agent + guard
  +-- judo-git-manager agent + guard
  +-- model-designer-guard

Phase 2 (partially parallel):
  +-- /judospec:proposal command body  (only needs proposal-writer from Phase 1)
  +-- /judospec:apply command body     (needs ALL Phase 1 -- starts after Phase 1 done)

Phase 3 (partially parallel, after Phase 2):
  +-- git-manager delegation
  +-- resume enhancement
  +-- e2e-testing wiring
  +-- help rename

Phase 4 (any time, independent):
  +-- judo-deployment removal
  +-- utility skill decisions
  +-- CLI mutation tracking
```

## Scaling Considerations

These are not user-scale concerns but orchestration complexity concerns:

| Scale | Architecture Adjustments |
|-------|--------------------------|
| 1-5 tasks per change | Current wave execution is straightforward. Single model-finalize boundary. |
| 5-20 tasks per change | Task dependency graph gets complex. Apply body must handle multi-wave execution efficiently. Resume must handle >15 task collapse. |
| 20+ tasks per change | Context window pressure on apply orchestrator. May need task batching or split into sub-changes. Backpropagation retries become expensive. |

### Scaling Priorities

1. **First bottleneck: Apply command context window.** Every TaskCreate/TaskUpdate/TaskGet call adds to the orchestrator's context. With 20+ tasks, the apply command could exhaust its context before completing. Mitigation: only use TaskList for status checks, minimize agent result parsing.

2. **Second bottleneck: Model finalize sequence.** The validate-transform-save-build sequence is serial and can take minutes. If model tasks produce errors caught only at finalize, the feedback loop is slow. Mitigation: validate after each model-designer wave (not just once at the end).

## Anti-Patterns

### Anti-Pattern 1: Command Reads Files Directly

**What people do:** Add `Read` to a command's tool list to inspect file contents before spawning agents.
**Why it's wrong:** Fills the orchestrator's context with file content, breaking the sandbox boundary. Large files can exhaust the command's context budget.
**Do this instead:** Use scripts via Bash to extract structured data (JSON). Pass `@path` references to agents via Task.

### Anti-Pattern 2: Agent Self-Discovery of Change Context

**What people do:** Agents use Glob/Read to find their own context files (proposal.md, research.md).
**Why it's wrong:** Duplicates discovery logic across every agent. Agents may find stale or wrong change context.
**Do this instead:** The `inject-change-context.py` hook auto-injects `@path` references. Agents receive context passively.

### Anti-Pattern 3: Unbounded Verify-Fix Loops

**What people do:** Let the backpropagator retry indefinitely when verification fails.
**Why it's wrong:** Creates infinite loops when gaps require human architectural decisions (e.g., "should this be a composition or inheritance?").
**Do this instead:** Hard limit of 3 retries. After 3 failures, escalate to user with gap summary.

### Anti-Pattern 4: Direct Git Operations in Hooks

**What people do:** Run `git add -A && git commit` directly in lifecycle hooks (current implementation in phase-complete.py and archive-change.py).
**Why it's wrong:** No branch validation, no ticket number extraction, no protection against committing to main/develop.
**Do this instead:** Delegate to judo-git-manager agent which enforces branch policy via guard hook.

### Anti-Pattern 5: Monolithic Task Lists

**What people do:** Put all tasks into a single flat list with no wave boundaries.
**Why it's wrong:** Model tasks must complete and finalize before code tasks can start (model artifacts are code dependencies). Mixing them causes runtime failures.
**Do this instead:** tasks.md groups tasks by agent type. The apply orchestrator inserts a MODEL FINALIZE barrier between model-designer waves and developer waves.

## Integration Points

### Internal Boundaries

| Boundary | Communication | Notes |
|----------|---------------|-------|
| Command -> Agent | Task tool with @path injection (auto via hook) | Hook intercepts Task calls, agent returns `<agent_result>` XML |
| Command -> Script | Bash with JSON stdout | Scripts return structured JSON, commands parse output |
| Hook -> Registry | Python import of judospec_registry module | Direct SQLite access via shared module |
| Hook -> Filesystem | Python file I/O for meta.json, state.md | Hooks read/write anchor files in judospec/ tree |
| Agent -> Agent | NOT directly; via command re-dispatch | Agents never spawn other agents. Commands mediate. |
| Apply -> Model Finalize | Bash commands for judo-cli validate/transform/save | Sequential pipeline within the apply orchestrator |
| Apply -> Verify | Task to spawn judo-verifier | Verifier returns structured pass/fail in `<agent_result>` |
| Verify -> Backpropagate | Task from apply orchestrator (NOT from verifier) | Apply reads verifier result, decides whether to spawn backpropagator |

### Configuration Touchpoints

| Setting | Consumed By | Effect |
|---------|-------------|--------|
| `supervision_level` | apply (verify), backpropagator, register_change | Controls auto/manual verification flow |
| `auto_commit` | phase-complete.py, archive-change.py, (future: git-manager) | Enable/disable automatic git commits |
| `max_iterations` | research, resume, apply | Bounds agent spawns and retry cycles |
| `max_concurrent` | research, apply | Limits parallel agent spawns |
| `logging.level` | All hooks with `load_settings()` | Controls stderr verbosity |

## Critical Implementation Notes

### Apply Command is the Keystone

The `/judospec:apply` command body (WIP #4) is by far the most complex single component. It combines:
- Task parsing from tasks.md (via script)
- TaskCreate with dependency mapping
- Multi-wave execution loop
- Model finalize sequence (5 sequential steps)
- Verification delegation
- Backpropagation with bounded retry
- Git commit delegation
- Registry updates

**Recommendation:** Build apply incrementally. Start with basic wave execution (no verify/fix loop), then layer in model finalize, then verification, then backpropagation.

### Two Distinct "Get Tasks" Patterns Must Not Be Confused

| Pattern | Used By | Source | Purpose |
|---------|---------|--------|---------|
| `get_tasks.py --change <id>` | `/judospec:resume` | `~/.claude/tasks/<uuid>/` native storage | Reload tasks from previous session |
| Read `tasks.md` + `TaskCreate` | `/judospec:apply` | `judospec/changes/<id>/tasks.md` | Bootstrap new task list from proposal |

These serve completely different purposes. Resume restores an interrupted session. Apply bootstraps fresh execution from a design document.

### Proposal Writer Output Format is a Contract

The `tasks.md` format is a machine-readable contract between proposal-writer and apply:

```yaml
tasks:
  - id: T1
    subject: "Create CustomerType enum"
    agent: judo-model-designer
    blockedBy: []
```

The apply command parses this to create TaskCreate calls. If the format drifts, apply breaks. The proposal-writer guard hook should enforce that tasks.md follows this exact YAML schema.

## Sources

- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/openspec/state.md` -- PRIMARY: Complete system state, WIP items, architectural principles
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/AGENTS.md` -- Project overview and structure
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs` -- Research command implementation (reference for orchestrator pattern)
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs` -- Resume command implementation (Clone & Hydrate pattern)
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` -- Apply command (frontmatter-only, needs body)
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs` -- Context injection hook implementation
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` -- Phase completion hook (has auto-commit to be refactored)
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive-change.py.hbs` -- Archive hook (has auto-commit to be refactored)
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` -- Registry module implementation
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/get_tasks.py.hbs` -- Task fetcher implementation
- `/home/botond/judo-ng/template/judo-esm-fullstack-project-template/judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs` -- Registry indexer hook

---
*Architecture research for: JUDOSPEC execution pipeline*
*Researched: 2026-02-10*
