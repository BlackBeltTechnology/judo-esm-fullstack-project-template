# Architecture

**Analysis Date:** 2026-02-13

## Pattern Overview

**Overall:** Multi-tier orchestrator-agent delegation with hook-based interception

**Key Characteristics:**
- Commands dispatch domain-specific agents via Task tool
- Hooks intercept tool execution at PreToolUse/PostToolUse/SubagentStop lifecycle points
- Agents communicate completion via structured XML output
- Model tier system (reasoning/implementation/utility) assigns Claude model variants
- Template-driven code generation for distributing agent framework to consumer projects

## Layers

**Orchestrator Layer (Commands):**
- Purpose: Coordinate multi-agent workflows, maintain project state, handle routing
- Location: `.claude/commands/gsd/*.md` (GSD system), `.claude/commands/judospec/*.md` (JUDOSPEC system), `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/*.md.hbs` (templates)
- Contains: Command definitions with frontmatter (allowed-tools, hooks, disable-model-invocation), workflow execution logic
- Depends on: Agents (via Task tool), workflows (via @-reference), hooks (via frontmatter hooks configuration)
- Used by: User invocation (slash commands like `/gsd:execute-phase` or `/judospec:apply`)

**Agent Layer:**
- Purpose: Execute domain-specific tasks with constrained permissions and output contracts
- Location: `.claude/agents/*.md` (GSD agents), `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/*.md.hbs` (JUDOSPEC agent templates)
- Contains: Agent role definitions with frontmatter (name, tools, model tier, hooks, skills), task execution instructions, output schemas
- Depends on: Hooks (guard hooks for permission enforcement, context injection, output validation), Skills (reusable tool bundles)
- Used by: Commands (orchestrators spawn agents via Task tool with subagent_type parameter)

**Hook Layer:**
- Purpose: Intercept tool execution for validation, context injection, tracking, and output formatting
- Location: `.claude/hooks/*.js` (GSD infrastructure hooks), `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/**/*.py.hbs` (JUDOSPEC hook templates organized by function)
- Contains: Python/Node.js scripts that read JSON from stdin, manipulate tool input/output, exit with status codes
- Depends on: Registry (`.claude/scripts/judospec_registry.py.hbs`), guard_common module
- Used by: Agent and command frontmatter (hooks: PreToolUse/PostToolUse/SubagentStop with matcher patterns)

**Workflow Layer:**
- Purpose: Define step-by-step execution logic for complex multi-agent operations
- Location: `.claude/get-shit-done/workflows/*.md`
- Contains: Markdown documents with structured steps, context loading, orchestration logic
- Depends on: Nothing (workflows are passive documentation loaded via @-reference)
- Used by: Commands (via `@./.claude/get-shit-done/workflows/execute-phase.md` in execution_context)

**State Management Layer:**
- Purpose: Track project progress, session state, file modifications, and change lifecycle
- Location: `.planning/STATE.md`, `.planning/ROADMAP.md`, `.claude/scripts/judospec_registry.py.hbs` (SQLite registry)
- Contains: Markdown state files updated by commands, SQLite database for session tracking, JSON settings
- Depends on: Python registry module with self-healing database initialization
- Used by: All orchestrators (read STATE.md at workflow start), hooks (track files via registry)

**Template Generation Layer:**
- Purpose: Package entire agent framework as Handlebars templates for distribution to consumer projects
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/**/*.hbs`
- Contains: 65+ .hbs template files that generate agents, commands, hooks, scripts for generated JUDO projects
- Depends on: Maven build system, fullstack-project.yaml (template registry)
- Used by: JUDO ESM Generator Maven Plugin (processes templates during project generation)

## Data Flow

**Command Invocation Flow:**

1. User invokes command: `/gsd:execute-phase 10` or `/judospec:apply customer-feature`
2. Command loads execution_context via @-references (workflows, templates, references)
3. Command reads STATE.md and ROADMAP.md for project context
4. Command parses arguments and flags (e.g., `--skip-verify`, `--gaps-only`)
5. Command dispatches agents via Task tool with structured prompts
6. Agents execute with fresh 200k context (load plan files themselves)
7. Hooks intercept agent tool calls (guard validation, context injection, file tracking)
8. Agents output XML via `<agent_result>` blocks
9. Command parses XML, updates state, routes to next step

**Hook Interception Flow:**

1. Agent attempts tool call (e.g., Write to generated file)
2. PreToolUse hook fires if matcher matches tool name
3. Hook reads JSON from stdin: `{tool_name, tool_input, session_id, cwd, hook_event_name}`
4. Hook validates (guard logic) or modifies (context injection via updatedInput)
5. Hook outputs JSON to stdout: `{continue: true/false, updatedInput: {modified_params}, blockMessage: "reason"}`
6. If continue=false, tool call is blocked
7. If continue=true, tool executes (potentially with modified input)
8. PostToolUse hook fires after tool completes
9. SubagentStop hook fires when agent completes entire task

**XML Output Validation Flow:**

1. Agent completes work, outputs `<agent_result>` XML block
2. SubagentStop hook (format-agent-decision.py) fires
3. Hook scans agent transcript JSONL for XML block (last occurrence wins)
4. Hook parses XML, validates presence of expected fields (defined by `--output-fields` CLI arg)
5. Hook outputs `<validation_warnings>` to stdout (fail-open, never blocks)
6. Orchestrator reads agent response, parses XML for status/artifacts/reason
7. Orchestrator uses parsed fields for routing decisions (complete → next step, error → retry, blocked → alternative)

**Model Tier Resolution Flow:**

1. Agent frontmatter declares `model: sonnet` (source of truth)
2. `.claude/settings.json` defines model_tiers (reasoning→opus, implementation→sonnet, utility→haiku) and agent_tiers (agent-name→tier)
3. `resolve_tier.py show` displays tier→model mapping for logging/display
4. `resolve_tier.py sync` rewrites agent frontmatter model: lines to match settings (used by `/judospec:config` command)
5. Claude Code uses agent frontmatter model: to spawn appropriate model variant
6. Settings.json tier configuration is for display/logging only, not execution control

**State Management:**

- Commands read `.planning/STATE.md` at start for project context (current phase, decisions, blockers)
- Commands update STATE.md after major operations (phase completion, decisions)
- Hooks track file modifications via `judospec_registry.py` (SQLite database in `~/.claude/judospec/state/registry.db`)
- Registry provides atomic operations: `upsert_change`, `get_change`, `update_files_touched`

## Key Abstractions

**Command:**
- Purpose: User-invocable orchestrators that coordinate multi-agent workflows
- Examples: `.claude/commands/gsd/execute-phase.md`, `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs`
- Pattern: Frontmatter with metadata → workflow steps → agent dispatch → result aggregation

**Agent:**
- Purpose: Single-responsibility domain specialists with constrained permissions
- Examples: `.claude/agents/gsd-executor.md`, `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs`
- Pattern: Frontmatter with tools/hooks/skills → role description → task context contract → output schema

**Hook:**
- Purpose: Tool call interceptors for validation, transformation, tracking
- Examples: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/git-manager-guard.py.hbs`, `.claude/hooks/judospec/mermaid/inject.py.hbs`
- Pattern: Read JSON stdin → validate/transform → output JSON stdout → exit 0 (allow) or exit 1 (block)

**Output Schema:**
- Purpose: Structured XML contract for agent-to-orchestrator communication
- Examples: `## Output Schema` sections in agent definitions, `.claude/rules/xml-rule.md.hbs`
- Pattern: Agent outputs `<agent_result>` with status/artifacts/reason → orchestrator parses for routing

**Workflow:**
- Purpose: Reusable step-by-step execution logic for complex operations
- Examples: `.claude/get-shit-done/workflows/execute-phase.md`, `.claude/get-shit-done/workflows/execute-plan.md`
- Pattern: Markdown with `<step>` tags → loaded via @-reference → orchestrator follows steps

**Skill:**
- Purpose: Bundled tools and hooks for reusable capabilities
- Examples: `judo-model-cli` (CLI interaction), `judo-backend-docs` (documentation access)
- Pattern: Skill directory with SKILL.md → agents declare skills: in frontmatter → tools/hooks inherited

## Entry Points

**User Commands (Slash Commands):**
- Location: `.claude/commands/gsd/*.md`, `.claude/commands/judospec/*.md` (templates)
- Triggers: User types `/gsd:execute-phase 10` or `/judospec:apply change-id` in Claude Code
- Responsibilities: Parse arguments, load context, coordinate agents, update state

**Session Hooks:**
- Location: `.claude/settings.json` hooks.SessionStart configuration
- Triggers: Claude Code session initialization
- Responsibilities: Run gsd-check-update.js (check for GSD framework updates), display status line

**Agent Dispatch:**
- Location: Commands use `Task(subagent_type="agent-name", model="...", prompt="...")`
- Triggers: Orchestrator calls Task tool with agent specification
- Responsibilities: Spawn agent with fresh context, execute task, return XML result

**Template Generation:**
- Location: Maven build invokes `judo-esm-generator-maven-plugin` with `fullstack-project.yaml`
- Triggers: `mvn clean install` in this repository or `mvn generate-sources` in consumer project
- Responsibilities: Process .hbs templates, copy agent framework to generated project

## Error Handling

**Strategy:** Fail-open for hooks, structured XML for agents, retry with backpropagation for verification failures

**Patterns:**
- **Guard hooks (PreToolUse):** Exit 1 to block tool call, output blockMessage to stderr. Agent sees error, can route to alternative approach.
- **Validator hooks (PostToolUse/SubagentStop):** Exit 0 always (fail-open), output warnings to stdout. Never block agent completion.
- **Agent errors:** Output `<status>error</status>` with `<error_context>`. Orchestrator decides retry vs. escalate.
- **Verification failures:** Dispatch judo-change-backpropagator to create fix tasks, re-execute affected tasks (max 3 retries in apply, max 1 in mini-apply).
- **Deadlock detection:** Apply command tracks wave progress, detects if no tasks complete in iteration (all blocked → report to user).

## Cross-Cutting Concerns

**Logging:** Hook execution logged via Python logging module (INFO level), agent decisions captured in transcript JSONL files

**Validation:**
- PreToolUse guard hooks validate permissions (e.g., git-manager can only run specific git commands)
- SubagentStop validator hooks validate XML output presence (warn on missing fields, fail-open)
- Agents self-validate via acceptance criteria (judo-verifier checks proposal acceptance criteria against artifacts)

**Authentication:** Not applicable (local file system operations only)

**Context Injection:**
- PreToolUse hooks inject context via updatedInput (e.g., inject-change-context.py adds change directory to agent prompt)
- Mermaid injection hook invisibly adds --mermaid flag to JUDO CLI graphql commands

**File Tracking:**
- PostToolUse hook (track_files.py) records all Write/Edit operations to SQLite registry
- Registry tracks files_touched per session_id for orchestrator summary reporting

**Model Tier Assignment:**
- Three tiers: reasoning (opus), implementation (sonnet), utility (haiku)
- Agent frontmatter model: field is source of truth (Claude Code uses this for spawning)
- Settings.json provides mapping for display/logging, resolve_tier.py syncs frontmatter with settings

**Template Distribution:**
- Entire .claude/ framework packaged as .hbs templates
- 65+ template files in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`
- Maven build generates agent framework for consumer JUDO projects
- fullstack-project.yaml registry defines template paths and conditions

---

*Architecture analysis: 2026-02-13*
