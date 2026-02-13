# OpenSpec Implementation State

Tracks implementation status of all specs in `openspec/specs/`.

**Last audited:** 2026-02-09

## Status Legend

| Symbol | Meaning |
|--------|---------|
| DONE | Implemented and matches spec |
| WIP | Partially implemented or spec exists but implementation incomplete |
| REMOVED | Intentionally removed per spec |
| DRIFT | Spec and implementation have diverged (needs sync) |

---

## Agent & Command Tool Matrix

### Agent Tool Permissions

Agents are organized into 4 tiers by permission level.

#### Tier 1: Researchers (read-only + guarded Write + whitelisted Bash)

| Agent | Tools | Disallowed | Model | permissionMode | Hooks |
|-------|-------|------------|-------|----------------|-------|
| `judo-model-researcher` | Read, Grep, Glob, Bash, Write | Edit | sonnet | default | PreToolUse `"Bash\|Write"` → guard; SubagentStop → decision |
| `judo-backend-researcher` | Read, Grep, Glob, Bash, Write | Edit | sonnet | default | PreToolUse `"Bash\|Write"` → guard; SubagentStop → decision |
| `judo-frontend-researcher` | Read, Grep, Glob, Bash, Write | Edit | sonnet | default | PreToolUse `"Bash\|Write"` → guard; SubagentStop → decision |

#### Tier 2: Summarizer (Read + Write, no Edit/Task)

| Agent | Tools | Disallowed | Model | permissionMode | Hooks |
|-------|-------|------------|-------|----------------|-------|
| `judo-research-summarizer` | Read, Write, Glob | Edit, Task | sonnet | default | PostToolUse `"Write"` → track_files; SubagentStop → decision |

#### Tier 3: Developers & Testers (full Read/Write/Edit, file-tracked)

| Agent | Tools | Disallowed | Model | permissionMode | Hooks |
|-------|-------|------------|-------|----------------|-------|
| `judo-backend-developer` | Read, Write, Edit, Grep, Glob, Bash | — | inherit | default | PostToolUse `"Write\|Edit"` → track_files |
| `judo-frontend-developer` | Read, Write, Edit, Grep, Glob, Bash | — | inherit | default | PostToolUse `"Write\|Edit"` → track_files |
| `judo-model-designer` | Read, Grep, Glob, Bash | — | inherit | default | — |
| `judo-integration-testing` | Read, Write, Edit, Grep, Glob, Bash | — | inherit | default | PostToolUse `"Write\|Edit"` → track_files |
| `judo-e2e-testing` | Read, Write, Edit, Grep, Glob, Bash | — | inherit | default | PostToolUse `"Write\|Edit"` → track_files |

#### Tier 4: Infrastructure (read-only + Bash for ops)

| Agent | Tools | Disallowed | Model | permissionMode | Hooks |
|-------|-------|------------|-------|----------------|-------|
| `judo-deployment` | Read, Grep, Glob, Bash | — | sonnet | default | — |
| `judo-git-manager` | Bash(git add/commit only), AskUserQuestion | Read, Write, Edit, Grep, Glob, Task, all others | haiku | default | PreToolUse `"Bash"` → git-manager-guard (branch policy + command whitelist) |

**Notes:**
- `judo-deployment` is **dead code** — no command or agent references it. Marked for removal (see WIP #7).
- `judo-git-manager` is **planned** (WIP #14) — replaces direct auto-commit in lifecycle hooks with smart branch-aware delegation.
- `judo-model-designer` needs a partial guard hook: block Write/Edit (model files should only change via CLI), allow Bash unrestricted (see WIP #8).
- `judo-model-designer` CLI mutations are **untracked** by `track_files.py` — the hook only fires on Write/Edit, not Bash. Needs a tracking solution (see WIP #9).
- `permissionMode: default` now explicit on all agents (WIP #10 — DONE).

### Agent Guard Hook Detail

| Agent | Guard Hook | Write Restriction | Bash Restriction |
|-------|-----------|-------------------|------------------|
| `judo-model-researcher` | `guards/model-researcher-guard.py` | Only `**/research/model.md` | Whitelist + `judo-cli.jar` with `model/` ref |
| `judo-backend-researcher` | `guards/backend-researcher-guard.py` | Only `**/research/backend.md` | Whitelist + `judo-cli.jar` with `model/` ref |
| `judo-frontend-researcher` | `guards/frontend-researcher-guard.py` | Only `**/research/frontend.md` | Whitelist + `judo-cli.jar` with `model/` ref |
| `judo-model-designer` | **NONE — needs guard** | Unrestricted (should block Write/Edit) | Unrestricted (correct — needs full CLI access) |
| `judo-git-manager` | **PLANNED** `guards/git-manager-guard.py` | N/A (no Write tool) | Only `git add` and `git commit`; blocks `develop`/`main` branches |
| All others | — | Unrestricted | Unrestricted |

**Bash whitelist** (all 3 researchers): `ls`, `cat`, `grep`, `find`, `head`, `tail`, `wc`, `python3`, `test`, `echo`, `stat`, `file`, `diff`, plus `java -jar ...judo-cli.jar` when referencing `model/` directory. Piped commands validated by first segment.

### Agent Skill Loading

| Agent | Skills | Notes |
|-------|--------|-------|
| `judo-model-researcher` | `judo-model-docs`, `judo-model-cli-readonly` | |
| `judo-backend-researcher` | `judo-backend-docs`, `judo-model-cli-readonly` | |
| `judo-frontend-researcher` | `judo-frontend-docs`, `judo-model-cli-readonly` | |
| `judo-research-summarizer` | — | No skills needed — reads research files directly |
| `judo-backend-developer` | `judo-backend-docs`, `judo-model-cli-readonly` | |
| `judo-frontend-developer` | `judo-frontend-docs`, `judo-model-cli-readonly` | |
| `judo-model-designer` | `judo-model-cli` (read-write) | Only agent with mutating CLI access |
| `judo-integration-testing` | `judo-integration-testing-docs`, `judo-model-cli-readonly` | Needs model context for entity/DAO test setup |
| `judo-e2e-testing` | `judo-e2e-testing-docs` | No model CLI — correct by design. E2E tests at DOM/Playwright level only |
| `judo-deployment` | `judo-deployment-docs` | Dead code — agent marked for removal |

**Mermaid hooks** are registered on skill frontmatter (not agent frontmatter) for both `judo-model-cli` and `judo-model-cli-readonly`:
- PreToolUse `"Bash"` → `mermaid/inject.py` (injects `--mermaid` flag invisibly)
- PostToolUse `"Bash"` → `mermaid/strip.py` (captures Mermaid output to VISUAL_CHANGELOG)
- Stop → `mermaid/whole-model.py` (generates MODEL_OVERVIEW diagram)

### Command Tool Permissions & Agent Usage

#### JUDOSPEC Orchestrator Commands (sandboxed)

| Command | Disallowed Tools | Context | Hooks | Spawns Agents |
|---------|-----------------|---------|-------|---------------|
| `judospec:research` | Read, Write, Edit | inherit | PreToolUse `"Task"` → inject-change-context.py; Stop → register_change.py | model-researcher, backend-researcher, frontend-researcher (parallel); research-summarizer (sequential) |
| `judospec:resume` | Read, Write, Edit, NotebookEdit, WebFetch, WebSearch, Skill | inherit | Stop → register_change.py | None currently (Task unblocked for future use) |
| `judospec:apply` | Read, Write, Edit | inherit | Stop → register_change.py + phase-complete.py | N/A — frontmatter-only phase marker |
| `judospec:archive` | Read, Write, Edit | inherit | Stop → register_change.py + archive-change.py | N/A — frontmatter-only phase marker |

**`context: inherit`** (default) means the command runs in the main conversation context — it shares history and state with the user session.

**Notes:**
- `judospec:research` has `disable-model-invocation: true` — correct, it's a pure orchestrator.
- `judospec:apply` and `judospec:archive` now have `disallowedTools: Read, Write, Edit` (WIP #11 — DONE).

#### Quick Command (one-shot small changes)

| Command | Allowed Tools | Context | Spawns Agents | Notes |
|---------|--------------|---------|---------------|-------|
| `judospec:quick` | Task, TaskOutput, Bash, Glob, Grep, Read, Edit, Write, WebFetch, AskUserQuestion, Skill, EnterPlanMode, ExitPlanMode | **fork** | model-designer, backend-developer, integration-testing, frontend-developer | `disable-model-invocation: true` |

**Renamed from** `judo-implement-feature`. This is a one-shot command that combines planning and applying into a single pass — designed for small, well-scoped changes only. It intentionally does NOT follow the orchestrator sandbox pattern (it needs Read/Write/Edit for speed).

**Scope guard:** If the change is too large or complex, `judospec:quick` should detect this and suggest the full pipeline (`judospec:proposal` → `judospec:apply`) instead of attempting the work itself.

#### Help Command (judospec workflow guidance)

| Command | Allowed Tools | Context | Spawns Agents | Notes |
|---------|--------------|---------|---------------|-------|
| `judospec:help` | Read, Glob, Grep | **fork** (sonnet) | None — self-contained help | `disable-model-invocation: true` |

**Renamed from** `judo-help`. Same read-only functionality, but scoped to the judospec workflow — recommends appropriate judospec commands and workflows for the user's task (e.g., "use `judospec:quick` for small changes, `judospec:research` → `judospec:proposal` → `judospec:apply` for large ones"). See WIP #18.

#### Standalone Commands (no migration planned)

| Command | Allowed Tools | Context | Spawns Agents | Notes |
|---------|--------------|---------|---------------|-------|
| `judo-model-documentation` | Task, TaskOutput, Bash, Glob, Grep, Read, Edit, Write, WebFetch, AskUserQuestion, Skill, EnterPlanMode, ExitPlanMode | **fork** | model-designer (via Task delegation in command body) | `disable-model-invocation: true` |

**`context: fork`** means the command runs in an isolated context like a subagent — it does NOT share conversation history with the user session.

**`judo-model-documentation`** is a standalone command — it works correctly as-is and is NOT planned for migration to the JUDOSPEC sandbox pattern.

### `format-agent-decision.py` Coverage

The SubagentStop decision hook formats `<agent_result>` XML output. It covers **JUDOSPEC workflow agents only** (by design — developer/testing agents return results directly to their spawning command):

| Agent | In AGENT_ARTIFACTS? | Artifact |
|-------|---------------------|----------|
| `judo-model-researcher` | YES | `research/model.md` |
| `judo-backend-researcher` | YES | `research/backend.md` |
| `judo-frontend-researcher` | YES | `research/frontend.md` |
| `judo-research-summarizer` | YES | `research.md` |
| Developer/testing agents | NO (correct) | N/A — results flow to spawning command directly |

### Hook Registry

| Hook | Type | Matcher | Registered On | Purpose |
|------|------|---------|---------------|---------|
| `guards/model-researcher-guard.py` | PreToolUse | `"Bash\|Write"` | `judo-model-researcher` agent | Enforce write path + Bash whitelist |
| `guards/backend-researcher-guard.py` | PreToolUse | `"Bash\|Write"` | `judo-backend-researcher` agent | Enforce write path + Bash whitelist |
| `guards/frontend-researcher-guard.py` | PreToolUse | `"Bash\|Write"` | `judo-frontend-researcher` agent | Enforce write path + Bash whitelist |
| `context/inject-change-context.py` | PreToolUse | `"Task"` | `judospec:research` command | Auto-inject @path refs for change context |
| `decisions/format-agent-decision.py` | SubagentStop | — | 3 researchers + summarizer (4 agents) | Format `<agent_result>` XML output |
| `registry/register_change.py` | Stop | — | research, resume, apply, archive commands | Upsert registry + write meta.json |
| `registry/track_files.py` | PostToolUse | `"Write"` or `"Write\|Edit"` | summarizer, backend-dev, frontend-dev, integration-test, e2e-test | Track file modifications in registry |
| `lifecycle/phase-complete.py` | Stop | — | apply command | Generate phase completion artifacts |
| `lifecycle/archive-change.py` | Stop | — | archive command | Move change to archive |
| `mermaid/inject.py` | PreToolUse | `"Bash"` | `judo-model-cli` + `judo-model-cli-readonly` skills | Invisibly inject `--mermaid` flag |
| `mermaid/strip.py` | PostToolUse | `"Bash"` | `judo-model-cli` + `judo-model-cli-readonly` skills | Capture Mermaid output to VISUAL_CHANGELOG |
| `mermaid/whole-model.py` | Stop | — | `judo-model-cli` + `judo-model-cli-readonly` skills | Generate MODEL_OVERVIEW diagram |

---

## Command → Agent → Skill Graph

```mermaid
graph TD
    %% ═══ COMMANDS ═══
    subgraph CMD_JS["JUDOSPEC Commands"]
        research["judospec:research"]
        resume["judospec:resume"]
        apply["judospec:apply — phase-marker"]
        archive["judospec:archive — phase-marker"]
    end

    subgraph CMD_QUICK["Quick Command — one-shot small changes"]
        quick["judospec:quick"]
    end

    subgraph CMD_HELP["Help — judospec workflow guidance"]
        help["judospec:help"]
    end

    subgraph CMD_STANDALONE["Standalone Commands"]
        moddoc["judo-model-documentation"]
    end

    %% ═══ AGENTS ═══
    subgraph T1["Tier 1 · Researchers — sonnet · read-only + guarded Write/Bash"]
        mr["model-researcher"]
        br["backend-researcher"]
        fr["frontend-researcher"]
    end

    subgraph T2["Tier 2 · Summarizer — sonnet · Read/Write/Glob only"]
        rs["research-summarizer"]
    end

    subgraph T3["Tier 3 · Developers & Testers — full Read/Write/Edit"]
        mdes["model-designer"]
        bdev["backend-developer"]
        fdev["frontend-developer"]
        itest["integration-testing"]
        etest["e2e-testing"]
    end

    subgraph T4["Tier 4 · Infrastructure"]
        dep["deployment — dead code"]
    end

    %% ═══ SKILLS ═══
    subgraph S_CLI["CLI Skills — JUDO model CLI wrappers"]
        cli{{"judo-model-cli ✎ read-write"}}
        cliro{{"judo-model-cli-readonly"}}
    end

    subgraph S_DOC["Documentation Skills — sourced from agent-docs/"]
        s_mod(["judo-model-docs"])
        s_bak(["judo-backend-docs"])
        s_frt(["judo-frontend-docs"])
        s_int(["judo-integration-testing-docs"])
        s_e2e(["judo-e2e-testing-docs"])
        s_dep(["judo-deployment-docs"])
    end

    subgraph S_UTIL["Utility Skills — not agent-assigned"]
        s_dom(["judo-domain-docs"])
        s_adoc(["judo-agent-documenter"])
    end

    %% ═══ COMMAND → AGENT EDGES ═══
    research ==>|"parallel"| mr
    research ==>|"parallel"| br
    research ==>|"parallel"| fr
    research -.->|"sequential"| rs

    quick ==> mdes
    quick ==> bdev
    quick ==> itest
    quick ==> fdev

    moddoc ==> mdes

    %% ═══ AGENT → SKILL EDGES ═══
    mr --> s_mod
    mr --> cliro
    br --> s_bak
    br --> cliro
    fr --> s_frt
    fr --> cliro
    mdes --> cli
    bdev --> s_bak
    bdev --> cliro
    fdev --> s_frt
    fdev --> cliro
    itest --> s_int
    itest --> cliro
    etest --> s_e2e
    dep --> s_dep

    %% ═══ STYLING ═══
    classDef cmd fill:#3498db,color:#fff,stroke:#2471a3,stroke-width:2px
    classDef cmd_stub fill:#85c1e9,color:#1a5276,stroke:#2471a3,stroke-dasharray:5 5
    classDef cmd_standalone fill:#9b59b6,color:#fff,stroke:#8e44ad,stroke-width:2px
    classDef agent_r fill:#27ae60,color:#fff,stroke:#1e8449
    classDef agent_s fill:#2ecc71,color:#fff,stroke:#27ae60
    classDef agent_d fill:#e67e22,color:#fff,stroke:#d35400
    classDef agent_dead fill:#bdc3c7,color:#7f8c8d,stroke:#95a5a6,stroke-dasharray:5 5
    classDef skill_cli fill:#e74c3c,color:#fff,stroke:#c0392b,stroke-width:2px
    classDef skill_doc fill:#1abc9c,color:#fff,stroke:#16a085
    classDef skill_util fill:#95a5a6,color:#fff,stroke:#7f8c8d,stroke-dasharray:3 3

    class research,resume cmd
    class apply,archive cmd_stub
    class quick,help cmd
    class moddoc cmd_standalone
    class mr,br,fr agent_r
    class rs agent_s
    class mdes,bdev,fdev,itest,etest agent_d
    class dep agent_dead
    class cli,cliro skill_cli
    class s_mod,s_bak,s_frt,s_int,s_e2e,s_dep skill_doc
    class s_dom,s_adoc skill_util
```

**Legend:** `══>` spawns agent · `──>` loads skill · `- - ->` sequential dependency · dashed border = stub/dead/unassigned

**Unconnected elements:**
- `judospec:resume` — Task unblocked but no agents spawned yet
- `judospec:apply` / `judospec:archive` — phase-markers only (Stop hooks, no agent delegation)
- `judospec:help` — self-contained read-only command (Read/Glob/Grep, no agents); recommends judospec workflows
- `judospec:quick` — one-shot command for small changes (plans + applies in one pass); suggests full pipeline for large changes
- `judo-e2e-testing` — agent exists but no command spawns it
- `judo-deployment` — dead code, no command references it (WIP #7)
- `judo-domain-docs` / `judo-agent-documenter` — skills exist but not assigned to any agent

### Skill Contents Reference

Each doc skill is generated from its `agent-docs/<domain>/` source. CLI skills live in `.claude/skills/`.

| Skill | Source | Sibling Files (knowledge modules) | Purpose |
|-------|--------|-----------------------------------|---------|
| **judo-model-cli** | `.claude/skills/judo-model-cli/` | `querying.md` · `mutations.md` · `tracing.md` · `transform.md` | Full JUDO CLI — GraphQL queries + mutations for model changes |
| **judo-model-cli-readonly** | `.claude/skills/judo-model-cli-readonly/` | `querying.md` · `tracing.md` · `transform.md` | Read-only CLI — queries + tracing, no mutations |
| **judo-model-docs** | `agent-docs/model/` | `model-development.md` · `advanced-modeling-patterns.md` · `generalization-guide.md` · `xmi-id-traceability.md` · `esm_metamodel/` (10 files: index, accesspoint, namespace, operation, other, structure, type, ui, ui-behaviour, ui-visual-styleguide) | ESM metamodel concepts, entity/relation/enum patterns, XMI tracing |
| **judo-backend-docs** | `agent-docs/backend/` | `architectural-patterns.md` · `authentication-guide.md` · `custom-operations.md` · `data-access-guide.md` · `debugging-and-monitoring-guide.md` · `error-handling-guide.md` · `interceptors.md` · `internationalization-guide.md` · `patterns-and-best-practices.md` · `testing-guide.md` · `type-system-guide.md` | Java/OSGi backend — interceptors, services, custom ops, DI, DAO patterns |
| **judo-frontend-docs** | `agent-docs/frontend/` | `advanced-patterns.md` · `development-workflow.md` · `i18n.md` · `model-screen-layout.md` · `theming.md` · `hooks/` (7 files: action, data, navigation-and-access, table, ui, validation) · `esm-to-ui-mappings/` (4 files: index, overview, widgets, tables-navigation) | React frontend — hooks, theming, i18n, ESM-to-UI widget mappings |
| **judo-integration-testing-docs** | `agent-docs/integration-testing/` | `advanced-patterns.md` · `best-practices.md` · `getting-started.md` · `supplementary-patterns.md` · `type-safety.md` | @JudoTest, ReferenceInjector, DAO test patterns, type-safe assertions |
| **judo-e2e-testing-docs** | `agent-docs/e2e-testing/` | `helpers-reference.md` · `language-independent-testing.md` · `model-screen-layout.md` · `testing-patterns.md` · `troubleshooting.md` · `writing-tests.md` | Playwright E2E — page objects, helpers, screen-model-aware selectors |
| **judo-deployment-docs** | `agent-docs/deployment/` | `application-config.md` · `build-process.md` · `local-development.md` · `production.md` · `schema-evolution.md` · `tooling-guide.md` | Build, Karaf, Docker, judo.sh orchestration, schema evolution |
| **judo-domain-docs** | `agent-docs/domain/` | _(no sibling .md files)_ + `diagram_generator.py` · `generate-domain-docs.py` · `generate-domain-docs.sh` | Domain documentation generation scripts — **not assigned to any agent** |
| **judo-agent-documenter** | `.claude/skills/judo-agent-documenter/` | _(SKILL.md only)_ | Template sync, Handlebars escaping for agent/skill documentation — **not assigned to any agent** |

**All doc skills** use `conditionExpression: "#shouldGenerateAgentCli()"` — they are only generated when the consumer project has `enableAgentCli=true`.

---

## Spec Status

### Core Infrastructure

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `session-registry` | DONE | `scripts/judospec_registry.py.hbs` | Schema, self-healing, concurrent writes all correct |
| `registry-indexer-hook` | DONE | `hooks/judospec/registry/register_change.py.hbs` | Phase derivation, meta.json anchor, upsert all working |
| `file-tracker-hook` | DONE | `hooks/judospec/registry/track_files.py.hbs` | Registered on developer agents + summarizer. Researchers excluded (correct - guard-restricted writes) |
| `xml-delegation-rule` | DONE | `rules/xml-rule.md.hbs` | Embedded by agents/commands via @ reference |
| `workflow-settings-config` | DONE | `settings.json.hbs` | All settings consumed by hooks/commands. `agents.default_timeout` is aspirational (no hook API for timeout enforcement). |
| `agent-logging-hooks` | REMOVED | N/A | Correctly removed. Native Claude Code logging + registry pointers instead. |
| `orchestrator-task-protocol` | DONE | Embedded in research.md.hbs, resume.md.hbs | Task Management Protocol sections present |

### Commands

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `research-command` | DONE | `commands/judospec/research.md.hbs` | Orchestrator sandbox compliant; context injection hook registered; spec synced |
| `session-resume-command` | DONE | `commands/judospec/resume.md.hbs` | Clone & Hydrate works; Task unblocked; redundant tool docs removed. **Enhancement planned (WIP #15):** rich status display per change before selection — absorbs pipeline status use case |
| (proposal command) | WIP | **NOT CREATED** | Referenced in phase derivation but no command file exists. Must output proposal.md + tasks.md (WIP #5) |
| (apply command body) | WIP | `commands/judospec/apply.md.hbs` | Frontmatter-only phase marker. Needs wave execution body + verify + fix loop (WIP #4) |
| (verify — subagent, not command) | WIP | **NOT CREATED** | judo-verifier is spawned by apply, not user-callable. Controlled by supervision_level (WIP #3) |
| (archive command body) | DONE | `commands/judospec/archive.md.hbs` | Frontmatter-only phase marker. Needs disallowedTools added |

### Agents

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `model-researcher-agent` | DONE | `agents/judo-model-researcher.md.hbs` | sonnet, skills, guard hook with Bash whitelist, SubagentStop |
| `backend-researcher-agent` | DONE | `agents/judo-backend-researcher.md.hbs` | sonnet, skills, guard hook with Bash whitelist, SubagentStop |
| `frontend-researcher-agent` | DONE | `agents/judo-frontend-researcher.md.hbs` | sonnet, skills, guard hook with Bash whitelist, SubagentStop |
| `research-summarizer-agent` | DONE | `agents/judo-research-summarizer.md.hbs` | Read/Write/Glob, no Task/Edit, track_files hook |

### Hooks

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `agent-decision-hooks` | DONE | `hooks/judospec/decisions/format-agent-decision.py.hbs` | XML output, 4 JUDOSPEC agents only (by design) |
| `researcher-guard-hooks` | DONE | `hooks/judospec/guards/{model,backend,frontend}-researcher-guard.py.hbs` | Matcher `"Bash\|Write"`; Bash whitelist enforced; CLI with model/ constraint |
| `context-injection-hook` | DONE | `hooks/judospec/context/inject-change-context.py.hbs` | PreToolUse on Task; auto-injects @path refs from active change |
| `mermaid-injection-hook` | DONE | `hooks/judospec/mermaid/inject.py.hbs` | PreToolUse `"Bash"` on both CLI skills |
| `mermaid-stripping-hook` | DONE | `hooks/judospec/mermaid/strip.py.hbs` | PostToolUse `"Bash"` on both CLI skills |
| `mermaid-composite-scribe` | DONE | Both pre/post hooks on both CLI skills | Combined spec for inject+strip |
| `skill-diagram-generator` | DONE | `hooks/judospec/mermaid/whole-model.py.hbs` | Stop hook on both CLI skills, hardcoded query, idempotent |

### Phase & Context

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `phase-context-tracker` | DONE | Registry columns + resume context injection | active_phase, last_command, context format |
| `phase-state-generator` | DONE | Moved to skill lifecycle (whole-model.py) | REMOVED from apply command, MODIFIED to skill Stop hook |
| `task-fetcher-script` | DONE | `scripts/get_tasks.py.hbs` | Registry lookup, native storage parsing, topological sort |

### Documentation

| Spec | Status | Implementation | Notes |
|------|--------|---------------|-------|
| `agent-documentation` | DONE | `skills/judo-agent-documenter/SKILL.md.hbs` | Template sync, Handlebars escaping |
| `agents-md-command-reference` | DONE | AGENTS.md.hbs | Canonical command reference |
| `research-artifact-format` | DONE | Format embedded in agent templates | Domain file structure, aggregate format |

---

## Architectural Principle: Command Orchestrator Sandbox

**Status: IMPLEMENTED (P0 complete)**

Commands are orchestrators - they coordinate subagents but never read/write files directly.

### The Pattern

Commands SHALL:
- Use `Glob`/`Grep` to discover file paths (search only, no content reading)
- Use `Bash` to invoke scripts (registry, task fetcher) for structured JSON data
- Use `Task` to spawn subagents, passing `@path` references to inject file contents into subagent context
- Use `TaskCreate`/`TaskUpdate`/`TaskList`/`TaskGet` for workflow state
- Use `AskUserQuestion` for user decisions
- Parse `<agent_result>` XML from subagent output to route next actions

Commands SHALL NOT:
- Use `Read` to read file contents (delegate to subagents)
- Use `Write`/`Edit` to modify files (delegate to subagents)
- Use `NotebookEdit` (delegate to subagents)

Commands SHALL have `disable-model-invocation: true` — they are always explicitly invoked by the user, never auto-triggered by the model.

### Automatic Context Injection

The `inject-change-context.py` PreToolUse hook on `Task` auto-injects `@path` references for the active change's context files into subagent prompts. This means:
- Orchestrators don't need to manually construct context file lists
- All parallel subagents receive identical baseline context
- The orchestrator's context window stays lean (no file content)

**Discovery order:** `judospec/state.md` (change_id field) → `judospec/changes/*/meta.json` scan (most recent non-archived) → pass-through if nothing found.

**Injected files** (if they exist): `description.md`, `research.md`, `research/model.md`, `research/backend.md`, `research/frontend.md`, `proposal.md`, `spec.md`.

### `@` File Injection Pattern (Critical)

When a command spawns a subagent via `Task`, it MUST pass relevant files using `@path/to/file` syntax in the subagent prompt. Claude Code auto-injects the entire file content into the subagent's context window.

**Size constraint**: Each `@`-injected file must be small enough to fit in the subagent's context. Artifacts (research.md, proposal.md, verification.md) MUST be kept concise. Large files should be split into focused domain files rather than one monolith.

**Who reads vs who gets injected:**
| Actor | Gets files via | Why |
|-------|---------------|-----|
| Command (orchestrator) | Never reads files | Blocked by disallowedTools |
| Subagent (via Task) | `@path` injection in prompt | Orchestrator passes paths, Claude auto-injects |
| Subagent (fallback) | `Read` tool | Only when file is too large for `@` injection |

### Current Command Compliance

| Command | Blocks Read/Write/Edit? | Can spawn subagents? | Compliant? |
|---------|------------------------|---------------------|------------|
| `judospec:research` | **Yes** (disallowedTools) | Yes (Task + context injection hook) | **YES** |
| `judospec:resume` | **Yes** (disallowedTools) | Yes (Task unblocked) | **YES** |
| `judospec:apply` | **Yes** (disallowedTools) | N/A | **YES** (frontmatter-only phase marker) |
| `judospec:archive` | **Yes** (disallowedTools) | N/A | **YES** (frontmatter-only phase marker) |
| `judospec:quick` | **No** — intentional (one-shot speed) | Yes | **Compliant by design** — not sandbox-pattern, scope-guards to full pipeline for large changes |
| `judospec:help` | Read allowed (read-only) | No | **YES** — read-only, recommends judospec workflows (WIP #18) |
| `judo-model-documentation` | **No** — allows Read, Edit, Write | Yes | **Standalone** — works correctly as-is, no migration planned |

### Data Access Scripts for Commands

Commands use scripts (via Bash) instead of Read tool for structured data:

| Script | What it provides | Used by |
|--------|-----------------|---------|
| `judospec_registry.py list` | Active changes as JSON | resume (inline python) |
| `judospec_registry.py get <id>` | Change metadata as JSON | resume (inline python) |
| `get_tasks.py --change <id>` | Tasks from native storage as JSON | resume |
| `add-spec.py` | Scaffold directories, returns paths | research |
| (missing) `get_change_artifacts.py` | WIP - list artifact paths for a change as JSON | proposal, verify, apply |

### Missing Subagents for Command Delegation

| Command (WIP) | Needs subagent | Purpose | Exists? |
|---------------|---------------|---------|---------|
| `judospec:proposal` | **judo-proposal-writer** | Reads research.md, writes proposal.md + tasks.md | **NO** |
| `judospec:apply` (body) | Existing developer agents + **judo-verifier** + **judo-change-backpropagator** | Wave execution, verification, fix loop | Developers: YES, verifier/backpropagator: **NO** |

---

## WIP Items Requiring Implementation

### ~~1. `settings.json` consumption~~ DONE
~~**Priority:** P1~~
~~**Spec:** `workflow-settings-config`~~
Added `load_settings()` to `judospec_registry.py`. Wired 4 hooks (format-agent-decision, register_change, phase-complete, archive-change) and 2 command templates (research, resume). `agents.default_timeout` marked aspirational.
Completed via change: `settings-json-consumption`

### 2. `get_change_artifacts.py` script
**Priority:** P2
**What's needed:**
- Script that lists all artifact paths for a change as JSON
- Input: `--change <id>` or `--global`
- Output: `{ "research": "path/research.md", "proposal": "path/proposal.md", "verification": "path/verification.md", ... }`
- Used by future proposal/verify/apply commands to discover what `@` refs to pass to subagents
- Alternative: commands can use Glob patterns directly (simpler, already works in research command)

### 3. `judo-verifier` agent (subagent of apply, NOT a standalone command)
**Priority:** P2
**Spec:** No dedicated spec yet

**Key design decision:** Verification is NOT a user-callable command. It is a subagent spawned by `/judospec:apply` at the end of the wave execution loop. The user never runs `/judospec:verify` directly.

**What's needed:**
- Create agent: `agents/judo-verifier.md.hbs`
  - tools: Read, Write, Glob, Grep, Bash (Read for implementation files — too large for `@`; Bash for `judo-cli` verification queries)
  - disallowedTools: Edit, Task
  - Guard hook restricting Write to `verification.md` path
  - SubagentStop + track_files hooks
- **Stop hook behavior** — checks `settings.json` `supervision_level` to control verification flow:
  - `supervision_level: 0` (auto) → verifier runs automatically, returns `<agent_result>` with pass/fail
  - `supervision_level: 1` (errors only) → verifier runs automatically, only pauses on failure
  - `supervision_level: 2` (phase boundaries) → verifier asks user permission before running via `AskUserQuestion`
  - `supervision_level: 3` (debug) → verifier does NOT run; returns `<agent_result status="blocked"><reason>User verification requested</reason></agent_result>` so the user can verify manually
- **`--user-check` flag on `/judospec:apply`** → forces supervision_level 3 behavior regardless of settings. Apply stops before verification and returns control to user with a `<block>` message listing what to verify.
- Verifier reads `proposal.md` acceptance criteria and `tasks.md` completed tasks
- Queries actual model state via `judo-cli graphql` to compare expected vs actual
- Outputs `verification.md` with structured pass/fail per check + gap list

### 4. `/judospec:apply` command body — wave execution + verify + fix loop
**Priority:** P1
**Spec:** No dedicated spec yet
**Current:** Frontmatter-only with Stop hooks (register_change.py + phase-complete.py)

**Decision: Option A — full orchestration body.** The apply command becomes the execution engine for the entire pipeline.

#### Execution model: Task-based wave execution

The orchestrator uses `TaskCreate`/`TaskUpdate`/`TaskList`/`TaskGet` as the native mechanism for blocking and parallel execution. Claude Code's task system already supports `blockedBy` dependencies and parallel execution of unblocked tasks.

**Workflow:**

```
1. READ tasks.md (from judospec:proposal output)
   │
2. CREATE tasks via TaskCreate with blockedBy dependencies
   │  ┌─ TaskCreate: "Create CustomerType enum" (no blockers)
   │  ├─ TaskCreate: "Create Customer entity" (blockedBy: enum task)
   │  ├─ TaskCreate: "Add customer interceptor" (blockedBy: entity task)
   │  └─ TaskCreate: "Add validation hook" (blockedBy: entity task)
   │
3. EXECUTE wave loop — pick unblocked tasks, spawn agents via Task
   │  Wave 1: [enum]          → model-designer
   │  Wave 2: [entity]        → model-designer
   │  Wave 3: [interceptor, hook] → backend-dev + frontend-dev (PARALLEL)
   │  Between waves: model-finalize if model tasks completed
   │
4. MODEL FINALIZE (after all model tasks complete)
   │  validate (--model esm) → transform → validate derived → save → build
   │
5. VERIFY (after all tasks complete) — spawns judo-verifier subagent
   │  Controlled by settings.json supervision_level (see WIP #3)
   │  --user-check flag: skip auto-verify, return to user
   │
6. FIX LOOP (if gaps found) — spawns judo-change-backpropagator (see WIP #19)
   │  Max 3 retries → escalate to user
   │
7. COMPLETE — update registry, run phase-complete.py
```

#### Two distinct "get tasks" patterns

| Pattern | Used by | Source | Purpose |
|---------|---------|--------|---------|
| `get_tasks.py --change <id>` | `/judospec:resume` | Reads `~/.claude/tasks/<session_uuid>/` native storage | **Reload** previously created tasks into a new session (Clone & Hydrate) |
| Read `tasks.md` + `TaskCreate` | `/judospec:apply` | Reads `judospec/changes/<id>/tasks.md` (proposal output) | **Build new** task list from proposal's suggested tasks; never touches native storage |

The resume pattern restores an interrupted session. The apply pattern bootstraps a fresh execution from the proposal's task plan.

#### Command implementation
- `disallowedTools: Read, Write, Edit` (orchestrator sandbox — delegates everything)
- Uses `Bash` to read `tasks.md` via script (or Glob to find it)
- Uses `Task` to spawn developer agents with `@proposal.md` + `@tasks.md` injected
- Context injection hook auto-injects change context
- Stop hooks: `register_change.py` + `phase-complete.py`
- Flags: `--user-check` (force user verification), `--skip-verify` (skip verification entirely)

### 5. `/judospec:proposal` command + subagent — outputs proposal.md + tasks.md
**Priority:** P2
**Spec:** No dedicated spec yet (referenced in phase-context-tracker phase derivation)

**What's needed:**
- Create spec: `openspec/specs/proposal-command/spec.md`
- Create command: `commands/judospec/proposal.md.hbs`
  - disallowedTools: Read, Write, Edit
  - Context injection hook auto-injects change context
  - Stop hook calling register_change.py
- Create agent: `agents/judo-proposal-writer.md.hbs`
  - tools: Read, Write, Glob
  - disallowedTools: Edit, Task
  - Guard hook restricting Write to `proposal.md`, `tasks.md`, or `spec.md` paths
  - SubagentStop + track_files hooks

#### Output artifacts

The proposal-writer produces **two files** in `judospec/changes/<id>/`:

**1. `proposal.md`** — frozen design document
- Approach section (what and why)
- YAML requirements for model changes (entity, enum, relation, attribute, operation)
- Acceptance criteria for verification
- Frozen after creation — only append-only `## Gap Fixes` section added during apply (by backpropagator)

**2. `tasks.md`** — task execution plan for `/judospec:apply`
- Lists every task that apply should create via `TaskCreate`
- Each task specifies: id, subject, description, agent, blockedBy (dependency list)
- The apply command reads this file and bootstraps its task list from it

**tasks.md format:**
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
  - id: T3
    subject: "Add customer interceptor"
    agent: judo-backend-developer
    blockedBy: [T2]
  - id: T4
    subject: "Add customer validation hook"
    agent: judo-frontend-developer
    blockedBy: [T2]
  - id: T5
    subject: "Add customer list page e2e test"
    agent: judo-e2e-testing
    blockedBy: [T3, T4]
```

**Why separate files?** `proposal.md` is a human-readable design document. `tasks.md` is a machine-readable execution plan. The proposal-writer reasons about the design, then outputs the concrete tasks. The apply command only needs `tasks.md` to bootstrap execution — it doesn't parse prose.

### ~~6. Legacy command migration~~ DONE
~~**Priority:** P2~~
All legacy commands resolved:
- `judo-implement-feature` → **RENAMED to `judospec:quick`** (one-shot with full tool access for small changes; scope-guards to full pipeline for large changes)
- `judo-help` → **RENAMED to `judospec:help`** (same read-only functionality, scoped to judospec workflows — see WIP #18)
- `judo-model-documentation` → **KEPT AS-IS** (standalone command, works correctly, no migration needed)

### 7. Remove `judo-deployment` agent (dead code)
**Priority:** P3
**What's needed:**
- Remove `agents/judo-deployment.md.hbs` — no command or agent references it
- Remove from `fullstack-project.yaml` template registration
- Remove `judo-deployment-docs` skill if nothing else uses it

### 8. Add guard hook to `judo-model-designer`
**Priority:** P2
**What's needed:**
- Create `guards/model-designer-guard.py.hbs`
- Block Write and Edit tools (model files should only change via CLI, never via direct file writing)
- Allow Bash unrestricted (needs full CLI mutation access)
- Register as PreToolUse `"Write|Edit"` in agent frontmatter

### 9. Track model-designer CLI mutations in registry
**Priority:** P2
**What's needed:**
- `track_files.py` only fires on Write/Edit, so CLI-driven model mutations (via Bash) are untracked
- Option A: Add PostToolUse `"Bash"` hook on model-designer that detects `judo-cli.jar` commands and infers modified model files
- Option B: Track at command level — `judospec:apply` Stop hook scans `model/` for git-changed files
- Option C: Post-phase scan in `phase-complete.py` using `git diff --name-only` for model/ directory

### ~~10. Add `permissionMode: default` to 3 agents~~ DONE
~~**Priority:** P3~~
Added `permissionMode: default` to `judo-deployment`, `judo-integration-testing`, `judo-e2e-testing`.
Completed via change: `quick-wins-frontmatter-fixes`

### ~~11. Add `disallowedTools` to phase-marker commands~~ DONE
~~**Priority:** P2~~
Added `disallowedTools: [Read, Write, Edit]` to `judospec:apply` and `judospec:archive` frontmatter.
Completed via change: `quick-wins-frontmatter-fixes`

### ~~12. Fix `disable-model-invocation` on legacy commands~~ DONE
~~**Priority:** P3~~
Changed `disable-model-invocation: false` → `true` on `judo-implement-feature`, `judo-model-documentation`, `judo-help`.
Completed via change: `quick-wins-frontmatter-fixes`

### ~~13. Remove invalid `agent:` directive from `judo-model-documentation`~~ DONE
~~**Priority:** P3~~
Removed `agent: judo-model-designer` from `judo-model-documentation.md.hbs` frontmatter.
Completed via change: `quick-wins-frontmatter-fixes`

### 14. `judo-git-manager` agent — smart commit delegation
**Priority:** P2
**Spec:** No dedicated spec yet
**Replaces:** Direct `git add -A && git commit` in `phase-complete.py` and `archive-change.py` hooks
**What's needed:**

#### Agent: `agents/judo-git-manager.md.hbs`
- **Allowed tools:** `Bash(git add:*)`, `Bash(git commit:*)`, `AskUserQuestion`
- **Disallowed tools:** Everything else (Read, Write, Edit, Grep, Glob, Task, etc.)
- **Model:** haiku (cheap, fast — only does git operations)
- **permissionMode:** default

**Behavior:**
1. Receives affected file paths as context (plain paths, no `@` injection — files are already written)
2. Validates it is on a feature branch matching `feature/<ticket-number>_<description>` pattern
3. Extracts `<ticket-number>` from branch name
4. Constructs commit message: `<ticket-number> <one-liner description>` (always a one-liner)
5. If branch is `develop` or `main` → does NOT commit, instead prints the would-be commit message and affected file list so the user knows what to stage manually
6. If no branch matches the feature pattern → uses `AskUserQuestion` to ask the user to create a branch and provide the branch name (agent NEVER creates branches itself)
7. Runs `git add <specific-files>` then `git commit -m "<message>"`

#### Guard hook: `hooks/judospec/guards/git-manager-guard.py.hbs`
- **Event:** PreToolUse
- **Matcher:** `"Bash"`
- **Behavior:**
  - Allow only commands starting with `git add` or `git commit`
  - Block everything else with reason: "git-manager can only run git add/commit"
  - If current branch is `develop` or `main` → block with reason: "Cannot commit directly to {branch}. Switch to a feature branch first."

#### Hook integration — delegation pattern
- `phase-complete.py` and `archive-change.py` currently call `git add -A && git commit` directly
- **Refactor:** Instead of auto-committing, these hooks should:
  1. Collect the list of affected files (from `files_touched` registry column + `git diff --name-only`)
  2. Output a `<delegate_to>judo-git-manager</delegate_to>` element in their result (same pattern as `format-agent-decision.py`)
  3. Include affected file paths in the delegation context (plain text list, no `@` prefix)
  4. The orchestrator (apply/archive command) spawns `judo-git-manager` via Task with the file list as prompt context
- If `auto_commit` is false in settings → skip delegation entirely, just print the affected files list

#### Key constraints
- Commit message is ALWAYS a one-liner: `<ticket-number> <description>`
- Agent NEVER creates branches — only `AskUserQuestion` if branch is missing
- Agent NEVER force-pushes or does destructive git operations
- Guard hook enforces branch policy at PreToolUse level (cannot be bypassed)
- If git commit fails for any reason, log warning to stderr, never exit non-zero

### 15. Enhance `/judospec:resume` with rich status display
**Priority:** P2
**What's needed:**
- Currently `resume` shows a slim change list (change_id, files_touched count, last_updated)
- Enhance to show **per-change status summary** before the selection prompt:
  - Current phase (research/proposal/apply/verify)
  - Task progress (X/Y completed, Z blocked)
  - Files touched count
  - Last command + relative timestamp
  - Recent decisions (from registry)
  - Active errors/blockers (if any)
- If exactly **one active change** → show it expanded automatically
- Add explicit **"Just checking — don't restore"** exit option via `AskUserQuestion`
- This makes `resume` double as a **status view** — users who just want to see pipeline state run resume and exit without selecting
- No separate status command needed; resume already queries all the same data

**Implementation approach:**
- Enhance the registry query section in `resume.md.hbs` to display richer per-change summaries
- Add `get_tasks.py --change <id> --summary` mode that returns task counts instead of full task list (lighter query for status display)
- The selection prompt should include a "View status only — don't restore" option

### 16. Wire `judo-e2e-testing` agent into a command
**Priority:** P3
**What's needed:**
- Agent exists with full tools (Read, Write, Edit, Grep, Glob, Bash) + `judo-e2e-testing-docs` skill
- Currently **no command spawns it** — orphaned agent
- Option A: Wire into `judospec:quick` alongside integration-testing (add to spawn list)
- Option B: Wire into future `judospec:apply` orchestration body (if Option A chosen for WIP #4)
- Option C: Keep as standalone agent users invoke manually via `Task` — document this pattern

### 17. Decide on unassigned utility skills
**Priority:** P3
**What's needed:**
- `judo-domain-docs` — skill exists (from `agent-docs/domain/`) but no agent loads it. Contains domain diagram generation scripts.
- `judo-agent-documenter` — skill exists (`.claude/skills/judo-agent-documenter/`) but no agent loads it. Used for template sync and Handlebars escaping.
- Decision: assign to existing agents, create dedicated utility agents, or document as user-invoked-only skills

### 18. Rename `judo-help` → `judospec:help` with workflow guidance
**Priority:** P2
**What's needed:**
- Rename command file: `commands/judo-help.md.hbs` → `commands/judospec/help.md.hbs`
- Update `fullstack-project.yaml` registration to new path
- Same read-only tools: Read, Glob, Grep (no Write/Edit/Task)
- Same context: **fork** (sonnet) — self-contained, does not pollute main context
- **New behavior:** Scoped to judospec workflow guidance. When users ask for help:
  - Explain available `judospec:*` commands and when to use each
  - Recommend `judospec:quick` for small, well-scoped changes
  - Recommend full pipeline (`judospec:research` → `judospec:proposal` → `judospec:apply` → `judospec:verify` → `judospec:archive`) for larger/complex changes
  - Show current change status if active changes exist (query registry via Bash)
  - Explain the agent architecture (which agents handle which domains)
- **Scope guard awareness:** Should know about `judospec:quick`'s scope guard — if a user runs `judospec:help` after `judospec:quick` suggested the full pipeline, confirm the recommendation and guide them to `judospec:research`

### 19. `judo-change-backpropagator` agent — fix loop after verification failure
**Priority:** P2
**Spawned by:** `/judospec:apply` orchestrator (after judo-verifier reports gaps)

**What it does:**
When the verifier finds gaps between proposal acceptance criteria and actual implementation, the backpropagator:
1. Receives verification.md gap list + proposal.md from the apply orchestrator
2. Appends fix tasks to `proposal.md` in an **append-only `## Gap Fixes` section** (preserves original proposal for audit trail)
3. Creates corresponding entries in `tasks.md` for the new fix tasks
4. Returns `<agent_result>` with the list of new task IDs → apply orchestrator re-executes affected waves

**Agent: `agents/judo-change-backpropagator.md.hbs`**
- tools: Read, Write, Glob
- disallowedTools: Edit, Task, Bash
- Guard hook restricting Write to `proposal.md` (append only — Gap Fixes section) and `tasks.md`
- SubagentStop + track_files hooks

**Gap Fixes section format (appended to proposal.md):**
```markdown
## Gap Fixes

### Gap Fix 1: Missing Customer → Address relation
- **Gap found:** Query returned totalCount: 0 for Customer relations
- **Found by:** judo-verifier (verification.md)
- **Fix task added:** T15 - Create relation via mutation
- **Agent:** judo-model-designer
- **Attempt:** 1/3
```

**Retry policy:**
- Maximum **3 backpropagation attempts** per apply session
- After 3 failures → orchestrator escalates to user:
  1. Updates registry with `blocked` status
  2. Prints user-facing message with: gaps summary, attempts (3/3), suggested manual action
  3. Returns `<agent_result status="blocked"><reason>Max backpropagation retries exceeded</reason></agent_result>`
- **Rationale:** Prevents infinite loops when gaps require human architectural decisions

**Interaction with supervision_level:**
- `supervision_level: 0-1` → backpropagator runs automatically after verification failure
- `supervision_level: 2` → asks user permission before each backpropagation attempt
- `supervision_level: 3` → does NOT run; returns control to user with gap list

### 20. Model finalize sequence (within apply)
**Priority:** P2
**Triggered by:** `/judospec:apply` orchestrator after all model-phase tasks complete

When `tasks.md` contains model tasks (agent: `judo-model-designer`), the apply orchestrator runs a finalization sequence before proceeding to code/build/test phases:

```
1. validate (--model esm)           → Check source model consistency
2. transform (-o /tmp/derived)      → Generate derived models (PSM, RDBMS)
3. validate derived (--model psm,rdbms) → Check derived model consistency
4. verify (query derived models)    → Confirm expected entities/tables exist
5. save                             → Persist model changes
6. build (./judo.sh build)          → Full project build
```

**Implementation:**
- The apply orchestrator spawns `judo-model-designer` for step 1-5 (CLI commands)
- Step 6 uses `judo-deployment` agent (currently dead code — WIP #7 removes it; needs replacement decision) OR direct Bash
- Each step validates before proceeding; failure at any step → stop and report
- Build logs redirect to `judospec/changes/<id>/logs/build.log` (stdout restriction: only exit code + tail 20 lines returned to orchestrator)

**Build log management:**
- Commands: `./judo.sh build > changes/<id>/logs/build.log 2>&1`
- Orchestrator sees: exit code + last 20 lines only (prevents context fill)
- Investigation: agents can `grep`/`read` the full build.log if failures occur

---

## Completed Changes

- [x] **P0: Orchestrator Sandbox Compliance** (2026-02-09)
  - Fixed guard hook matcher: `Write` → `"Bash|Write"` on all 3 researchers
  - Added Bash whitelist + JUDO CLI enforcement on all 3 guard hooks
  - Created context injection hook (`inject-change-context.py`) for auto @path injection
  - Registered hook on research command PreToolUse for Task tool
  - Unblocked Task in resume command; removed redundant tool docs section
  - Synced researcher-guard-hooks and research-command specs
  - Change artifacts: `openspec/changes/p0-orchestrator-sandbox-compliance/`

- [x] **Quick-wins: Frontmatter fixes** (2026-02-09)
  - Added `disallowedTools: [Read, Write, Edit]` to apply and archive commands (WIP #11)
  - Added `permissionMode: default` to deployment, integration-testing, e2e-testing agents (WIP #10)
  - Fixed `disable-model-invocation: false` → `true` on 3 legacy commands (WIP #12)
  - Removed invalid `agent: judo-model-designer` from judo-model-documentation (WIP #13)
  - Change artifacts: `openspec/changes/quick-wins-frontmatter-fixes/`

### Previous Session Fixes
- [x] Fixed `researcher-guard-hooks` spec paths: `hooks/guards/` -> `hooks/judospec/guards/`
- [x] Verified `AGENT_ARTIFACTS` in `format-agent-decision.py` matches current 4 agents (already correct)
- [x] Created this state.md tracking file
- [x] Added architectural principle: Command Orchestrator Sandbox
- [x] Identified missing subagents for proposal and verify commands
- [x] Identified non-compliant commands (judo-implement-feature → judospec:quick; judo-model-documentation kept as standalone)
- [x] Mapped settings.json consumers to specific hooks
