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

#### Legacy Commands (migration planned to JUDOSPEC sandbox)

| Command | Allowed Tools | Context | Spawns Agents | Notes |
|---------|--------------|---------|---------------|-------|
| `judo-implement-feature` | Task, TaskOutput, Bash, Glob, Grep, Read, Edit, Write, WebFetch, AskUserQuestion, Skill, EnterPlanMode, ExitPlanMode | **fork** | model-designer, backend-developer, integration-testing, frontend-developer | `disable-model-invocation: true` |
| `judo-model-documentation` | Task, TaskOutput, Bash, Glob, Grep, Read, Edit, Write, WebFetch, AskUserQuestion, Skill, EnterPlanMode, ExitPlanMode | **fork** | model-designer (via Task delegation in command body) | `disable-model-invocation: true` |
| `judo-help` | Read, Glob, Grep | **fork** (sonnet) | None — self-contained help | `disable-model-invocation: true` |

**`context: fork`** means the command runs in an isolated context like a subagent — it does NOT share conversation history with the user session. Use sparingly; only needed for commands that should not pollute the main context.

**Migration status:** These commands are planned for migration to the JUDOSPEC sandbox pattern (disallowedTools + Task delegation). Not deprecated yet, but will be replaced by JUDOSPEC equivalents (proposal, apply body, verify commands).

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
| `session-resume-command` | DONE | `commands/judospec/resume.md.hbs` | Clone & Hydrate works; Task unblocked; redundant tool docs removed |
| (proposal command) | WIP | **NOT CREATED** | Referenced in phase derivation but no command file exists |
| (verify command) | WIP | **NOT CREATED** | Referenced in phase derivation but no command file exists |
| (apply command body) | WIP | `commands/judospec/apply.md.hbs` | Frontmatter-only phase marker. Needs disallowedTools + decision on orchestration body |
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
| `judo-implement-feature` | **No** - allows Read, Edit, Write | Yes | Migration planned |
| `judo-model-documentation` | **No** - allows Read, Edit, Write | Yes | Migration planned |
| `judo-help` | Read allowed (read-only) | No | Migration planned |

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
| `judospec:proposal` | **judo-proposal-writer** | Reads research.md, writes proposal/spec | **NO** |
| `judospec:verify` | **judo-verifier** | Reads spec + implementation, writes verification report | **NO** |
| `judospec:apply` (if body added) | Existing developer agents | backend-developer, frontend-developer, model-designer | YES |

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

### 3. `/judospec:verify` command + subagent
**Priority:** P2
**Spec:** No dedicated spec yet (referenced in phase-context-tracker phase derivation)
**What's needed:**
- Create spec: `openspec/specs/verify-command/spec.md`
- Create command: `commands/judospec/verify.md.hbs`
  - disallowedTools: Read, Write, Edit
  - Orchestrator spawns verifier via Task with `@proposal.md` injected
  - Context injection hook auto-injects change context
  - Stop hook calling register_change.py
- Create agent: `agents/judo-verifier.md.hbs`
  - tools: Read, Write, Glob, Grep (Read for implementation files - too large for `@`)
  - disallowedTools: Edit, Task
  - Guard hook restricting Write to `verification.md` path
  - SubagentStop + track_files hooks

### 4. `/judospec:apply` command body
**Priority:** P2
**Spec:** `session-registry` says frontmatter-only
**Decision needed:**
- Option A: Add orchestration body with disallowedTools: Read, Write, Edit. Delegates to developer agents via Task.
- Option B: Keep as phase-marker and document that users drive implementation manually
- Current: Frontmatter-only with Stop hooks (register_change.py + phase-complete.py)

### 5. `/judospec:proposal` command + subagent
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
  - Guard hook restricting Write to `proposal.md` or `spec.md` paths
  - SubagentStop + track_files hooks

### 6. Legacy command migration
**Priority:** P2
**What's needed:**
- Migrate `judo-implement-feature`, `judo-model-documentation`, `judo-help` to JUDOSPEC sandbox pattern
- Each command needs: `disallowedTools: Read, Write, Edit`, Task-based delegation, `@path` injection
- Or deprecate and replace with JUDOSPEC equivalents (proposal/apply/verify commands)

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
- [x] Identified non-compliant commands (judo-implement-feature, judo-model-documentation)
- [x] Mapped settings.json consumers to specific hooks
