# Architecture

**Analysis Date:** 2026-02-10

## Pattern Overview

**Overall:** Maven-based code generation archetype with spec-driven agent orchestration

**Key Characteristics:**
- Multi-tier agent permission model (researchers, summarizer, developers, infrastructure)
- Handlebars template-driven code generation
- Guard hooks for tool access restriction
- OpenSpec workflow system for spec tracking and change management
- ESM-to-fullstack transformation: model → Java backend + React frontend + schema + docs

## Layers

**Template Generation Layer:**
- Purpose: Transform ESM models into complete project structures via Handlebars templates
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/`
- Contains: 88+ `.hbs` files, fullstack-project.yaml registry
- Depends on: JUDO Generator Commons, JUDO Meta ESM
- Used by: judo-esm-generator-maven-plugin (in consumer projects)

**Helper/Transformation Layer:**
- Purpose: Provide string/namespace transformation utilities for templates
- Location: `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/`
- Contains: EsmProjectHelper (static methods), StoredVariableHelper (variable mgmt)
- Depends on: JUDO Generator Commons
- Used by: Handlebars template engine during generation

**Agent Orchestration Layer:**
- Purpose: Coordinate multi-agent workflow with tiered permissions and decision gates
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`
- Contains: 10 agents (4 tiers), 3 commands, guards, hooks, skills, rules
- Depends on: Python hook scripts, skill templates
- Used by: OpenSpec workflow system

**OpenSpec Workflow Layer:**
- Purpose: Spec-driven development framework tracking change proposals, implementations, and architecture
- Location: `openspec/specs/` (spec definitions), `openspec/changes/` (active/archived changes)
- Contains: 30+ specifications, delta specs, change tracking
- Depends on: OpenSpec skills (apply, verify, sync, archive changes)
- Used by: Developers via skills and commands

**Documentation Generation Layer:**
- Purpose: Produce AI assistant guides (AGENTS.md, CLAUDE.md) and development documentation
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/` + `.claude/agents/`
- Contains: 88+ doc templates (backend, frontend, deployment, domain guides)
- Depends on: Model structure, helper methods
- Used by: Generated projects for agent context

## Data Flow

**Code Generation Flow:**

1. **Model Input** → ESM model file (model/mymodel.model)
2. **Generator Plugin** → judo-esm-generator-maven-plugin invoked during `generate-sources` phase
3. **Template Registry** → fullstack-project.yaml parsed; templates selected based on pathExpression
4. **Helper Methods** → EsmProjectHelper static methods called within templates (pathName, filePathName, etc.)
5. **Handlebars Rendering** → Templates rendered with model + parameters
6. **Output Structure** → Complete Maven project: pom.xml, src/, docs/, agent-docs/
7. **Deployed Project** → Generated to consumer's `target/classes/` or similar

**Spec-Driven Workflow Flow:**

1. **Research Phase** → Tier 1 agents (researchers) investigate topic, write to `research/*.md`
   - Model researcher → `research/model.md` (Bash + Write guards)
   - Backend researcher → `research/backend.md` (Bash + Write guards)
   - Frontend researcher → `research/frontend.md` (Bash + Write guards)

2. **Summarization** → Tier 2 agent (summarizer) combines research into `summary/analysis.md`
   - Reads all research files
   - No Edit tool (read-only analysis)
   - File-tracked Write output

3. **Planning** → Orchestrator creates plan: tasks, specs, implementation order
   - Loads relevant CODEBASE docs (STACK.md, ARCHITECTURE.md, etc.)
   - Structures tasks for tier 3 agents

4. **Implementation** → Tier 3 agents (developers, testers) execute tasks
   - Backend developer → Java backend code (Write/Edit tracked)
   - Frontend developer → React/TypeScript code (Write/Edit tracked)
   - Integration/E2E testers → Test implementations
   - Model designer → ESM mutations via CLI (Bash only, untracked)

5. **Completion** → Orchestrator applies changes to OpenSpec, commits code

6. **Archival** → Completed changes moved to `openspec/changes/archive/` for historical reference

**State Management:**

- **Phase Context** → `.planning/phases/*/context.md` tracks where in workflow agents are
- **File Tracking** → `.planning/phases/*/files.json` records all Write/Edit operations
- **OpenSpec State** → `openspec/state.md` documents agent tiers, permissions, implementation status
- **Settings** → `.claude/settings.json` (generated from template) controls permissions, timeouts, logging

## Key Abstractions

**Agent Tiers:**
- Purpose: Permission-based access control for different development stages
- Examples:
  - Tier 1 (Researchers): Read, Grep, Glob, guarded Bash+Write; disallow Edit
  - Tier 2 (Summarizer): Read, Write, Glob; disallow Edit, Task
  - Tier 3 (Developers): Read, Write, Edit, Grep, Glob, Bash (full file tracking)
  - Tier 4 (Infrastructure): Read, Bash; specialized agents like deployment
- Pattern: Each tier defines allowed/disallowed tools + specialized hooks

**Guard Hooks:**
- Purpose: Control tool execution before they run (PreToolUse gates)
- Examples: `guards/model-researcher-guard.py`, `guards/backend-researcher-guard.py`
- Pattern: Python script reads JSON from stdin (tool invocation details), exits 0 (allow) or 1 (deny)
- Usage: Restricts Bash to whitelisted commands + specific judo-cli operations; restricts Write to specific file patterns

**Decision Hooks:**
- Purpose: Gate agent lifecycle transitions (SubagentStop)
- Examples: `decisions/format-agent-decision.py`
- Pattern: Called when agent finishes; determines if workflow continues or escalates
- Usage: Prevents unintended task chains; enforces orchestrator coordination

**File-Tracking Hooks:**
- Purpose: Record all Write/Edit operations for phase context
- Examples: `registry/track_files.py` (PostToolUse on Write|Edit)
- Pattern: Appends file paths to `.planning/phases/*/files.json`
- Usage: Orchestrator knows what was changed by which agent for changesets

**Mermaid Hooks:**
- Purpose: Inject diagram generation + capture output invisibly
- Examples: `mermaid/inject.py` (PreToolUse), `mermaid/strip.py` (PostToolUse)
- Pattern: Injects `--mermaid` flag to judo-cli commands; captures diagrams to `VISUAL_CHANGELOG`
- Usage: Skills (judo-model-cli) generate diagrams without explicit user invocation

**OpenSpec Skills:**
- Purpose: Encapsulate domain-specific tasks (change management, spec sync, verification)
- Examples: openspec-new-change, openspec-apply-change, openspec-verify-change, openspec-sync-specs
- Pattern: Skill frontmatter + Python implementation; can spawn agents or run inline
- Usage: Developers apply changes via `/apply-change`, verify via `/verify-change`

**Template Helpers:**
- Purpose: Reusable string transformations for code generation
- Examples:
  - `plainName("Some.Input")` → `some_input`
  - `pathName("com::example::Entity")` → `com__example__entity`
  - `filePathName("com::example::Entity")` → `com/example/entity`
  - `packageName("com::example::Entity")` → `com.example`
- Pattern: Static methods in EsmProjectHelper; used in Handlebars via `{{ helperName arg }}`
- Usage: Generate consistent file paths, package names, variable names across project

## Entry Points

**Maven Generation Entry:**
- Location: Consumer's `pom.xml` declares `judo-esm-generator-maven-plugin` + `judo-esm-fullstack-project-template`
- Triggers: `mvn generate-sources`
- Responsibilities:
  1. Load template from archetype (this repo)
  2. Parse ESM model
  3. Apply fullstack-project.yaml registry
  4. Render each template with model + parameters
  5. Write generated project to target/

**Agent Command Entry:**
- Location: `.claude/commands/` (opsx command + Orchestrator entry points)
- Triggers: `/gsd:research`, `/gsd:plan-phase`, `/gsd:execute-phase`
- Responsibilities:
  1. Parse user task/topic
  2. Spawn research agents (Tier 1)
  3. Collect research
  4. Plan phase with orchestrator
  5. Execute via Tier 3 agents
  6. Apply changes to OpenSpec

**Agent Initialization Entry:**
- Location: `.claude/agents/{tier-agent}.md.hbs`
- Triggers: Subagent spawning from commands
- Responsibilities:
  1. Load skills (judo-model-docs, judo-backend-docs, etc.)
  2. Apply guard hooks (Bash|Write restrictions)
  3. Apply decision hooks (SubagentStop gates)
  4. Apply file tracking hooks (Write|Edit monitoring)
  5. Execute task from context

**OpenSpec Skills Entry:**
- Location: `.claude/skills/openspec-*/*.md` and `*.py`
- Triggers: User invokes via command (e.g., `/apply-change`)
- Responsibilities:
  1. Parse change proposal format
  2. Validate against openspec/specs/
  3. Apply/verify/sync change
  4. Move to archive/ when complete

## Error Handling

**Strategy:** Hierarchical with agent-level guards + orchestrator decision gates

**Patterns:**

**Bash Command Guard (PreToolUse):**
- All Bash calls from Tier 1 agents pass through guard hooks
- Guard validates: command in whitelist + path patterns match restrictions
- If denied: exits with code 1 + stderr message
- Agent sees error, should adjust or escalate

**Write File Guard (PreToolUse):**
- Researchers can only write to designated output files (e.g., `research/model.md`)
- Non-researchers have unrestricted Write access
- Guard checks pathExpression against allowed patterns
- If denied: exits with code 1

**Decision Gate (SubagentStop):**
- When agent finishes, `decisions/format-agent-decision.py` evaluates completion
- Checks: task context marker in output, phase status, no critical errors
- If incomplete: may return message to orchestrator for retry or escalation
- If critical error: sets `stop_on_critical_error: true` in settings.json

**Model File Immutability:**
- Model Designer agent (Tier 3) has unrestricted Bash for judo-cli mutations
- But Write/Edit tools are NOT disabled—architectural oversight (see openspec/state.md WIP #8)
- Model mutations tracked via Bash hook output, not Write/Edit hooks
- Normal code changes tracked via track_files.py (Write/Edit PostToolUse)

**Error Propagation:**
- Hooks return JSON to Claude: `{ "error": "message", "action": "escalate|retry" }`
- Agent reads error, may invoke helper agents or ask for clarification
- Critical errors trigger `stop_on_critical_error: true` in workflow settings

## Cross-Cutting Concerns

**Logging:**
- Configured in `.claude/settings.json`: `logging.directory: "judospec/.logs"`
- Hooks log to JSON files in judospec/.logs/
- Agent decisions logged with `format-agent-decision.py` output
- Skill execution logged by Python scripts

**Validation:**
- Template parameters validated during Maven generation (fullstack-project.yaml pathExpression)
- ESM model validated by judo-meta-esm during generation
- OpenSpec specs validated by openspec-verify-change skill before merge
- Guard hooks validate all Tier 1 tool usage

**Authentication:**
- Not directly in this archetype; consumed projects configure Keycloak
- Template parameter: `authenticationUrl` controls generated auth config
- Generated projects include authentication-guide.md (from agent-docs/backend/)

**Authorization:**
- Implemented as agent tool restrictions (permissionMode per agent)
- Guard hooks enforce authorization at tool invocation level
- Generated projects include authorization patterns (interceptors, DAOs with masks)

**Specification Compliance:**
- All changes tracked in openspec/specs/ with formal spec.md files
- Changes proposed in openspec/changes/proposal.md before acceptance
- Implemented via delta specs in openspec/changes/{id}/specs/
- Verified by openspec-verify-change before archival

**Environment Configuration:**
- Template parameters passed to generator: groupId, artifactId, version, sqlDialects, etc.
- Generated settings.json derived from template + .claude/settings.json.hbs
- Runtime env vars controlled via `judo.properties` (generated template)
- Agent-level config in `.claude/agents/*.md` frontmatter (tools, model, permissionMode)

---

*Architecture analysis: 2026-02-10*
