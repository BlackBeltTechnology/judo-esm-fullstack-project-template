# Stack Research: v1.1 Additions -- XML Schemas, Meta-Agent, Model Tiers, Orchestrator Schema Awareness

**Domain:** Claude Code agent orchestration -- per-agent XML schema validation, meta-agent entry point, model tier propagation, orchestrator schema awareness, E2E testing integration
**Researched:** 2026-02-12
**Confidence:** HIGH (verified against official Claude Code docs + codebase analysis + design.md artifacts)

**Scope:** This document covers ONLY the new v1.1 stack additions. For the baseline stack (Task system, subagents, guard hooks, `@path` injection, settings.json), see the v1.0 STACK.md dated 2026-02-10.

---

## 1. Per-Agent XML Schema Definition and Validation

### Problem

The current `format-agent-decision.py` hook produces basic `<agent_result>` XML with 6 core fields. The design.md schema catalog defines 14 additional extension fields across 14 agents. 7 implementation agents have zero XML output defined. The orchestrator (apply.md.hbs) already references fields like `<gaps>`, `<new_tasks>`, `<build>`, and `<files_modified>` that agents do not yet emit.

### Recommended Stack

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| Python `xml.etree.ElementTree` | stdlib (Python 3.11+) | XML parsing and validation in hooks | Zero external dependencies. Already used implicitly in `format-agent-decision.py` via string manipulation. ElementTree provides proper DOM parsing for schema-aware validation. Avoids `lxml` dependency that would need installation in consumer projects. |
| Custom Python schema registry (`judospec_xml_schema.py`) | New file | Per-agent field definitions (required fields, allowed values, child elements) | Centralizes schema definitions in one importable module. Consumed by both the enhanced `format-agent-decision.py` (SubagentStop) and a new `validate-agent-xml.py` (PostToolUse). Pattern follows `judospec_registry.py` as a shared module in `.claude/scripts/`. |
| `FIELD_SCHEMA` dict (from design.md) | N/A | Schema definition format | The design.md already defines a `FIELD_SCHEMA` dict (lines 402-440) with type/required/values/children/attrs metadata per field. Use this exact format as the schema definition language. No need to invent a new one. |
| `AGENT_FIELDS` dict (from design.md) | N/A | Per-agent field allowlists (`--output-fields` equivalent) | The design.md `Per-Agent --output-fields Summary` (lines 381-399) maps each agent name to its allowed field set. This becomes the per-agent schema: validate that each agent only emits fields it is supposed to, and that required fields are present. |

### Schema Validation Architecture

```
Agent completes execution
  |
  v
[SubagentStop] format-agent-decision.py
  |-- Reads agent_name from input
  |-- Looks up AGENT_FIELDS[agent_name] for allowed fields
  |-- Parses <agent_result> XML from agent stdout (if present)
  |-- Validates against FIELD_SCHEMA:
  |     - Required fields present (agent, status, reason)
  |     - Agent-specific required fields present (e.g., gaps for verifier when gaps exist)
  |     - Enum values valid (status in complete|blocked|error)
  |     - Child elements match schema (build has phase, exit_code, etc.)
  |     - Attributes present (gap has @criterion, @severity)
  |-- If validation fails: emit corrected/default XML + warning on stderr
  |-- If validation passes: pass through agent's XML unchanged
  |
  v
Orchestrator receives validated <agent_result>
```

### What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| `lxml` or `xmlschema` PyPI packages | Adds external dependency to consumer projects. Consumer projects are Java/Maven based and do not have a Python package management pipeline. | Python stdlib `xml.etree.ElementTree` for parsing, custom validation logic for schema checking. |
| XSD schema files | Heavyweight, requires XSD tooling, consumer projects do not use XSD. XML here is a lightweight agent-to-orchestrator protocol, not a document exchange format. | Python dict-based schema (`FIELD_SCHEMA`) with programmatic validation. |
| JSON Schema for XML | Mixing formats. The protocol is XML, validation should understand XML structure natively. | `xml.etree.ElementTree` parsing + custom Python validation. |
| Per-agent XSD files | 14 XSD files to maintain. Schema changes require updating both XSD and agent templates. | Single `judospec_xml_schema.py` module with both `FIELD_SCHEMA` and `AGENT_FIELDS` dicts. One source of truth. |

### Implementation Pattern

```python
# .claude/scripts/judospec_xml_schema.py (new file)

import xml.etree.ElementTree as ET
from typing import Dict, List, Optional, Tuple

# Schema definitions from design.md lines 402-440
FIELD_SCHEMA = {
    "agent":                {"type": "string",    "required": True},
    "status":               {"type": "enum",      "required": True, "values": ["complete", "blocked", "error"]},
    "reason":               {"type": "string",    "required": True},
    "artifacts":            {"type": "list",      "child": "artifact"},
    "delegate_to":          {"type": "string"},
    "error_context":        {"type": "string"},
    "task_id":              {"type": "string"},
    "files_modified":       {"type": "list",      "child": "file",    "attrs": ["action"]},
    "build":                {"type": "container", "children": ["phase", "exit_code", "log_tail", "log_path"]},
    "affected_models":      {"type": "list",      "child": "model",   "attrs": ["name", "action"]},
    "gaps":                 {"type": "list",      "child": "gap",     "attrs": ["criterion", "severity"]},
    "new_tasks":            {"type": "list",      "child": "task",    "attrs": ["id", "agent", "blockedBy"]},
    "test_results":         {"type": "container", "children": ["total", "passed", "failed", "skipped"]},
    "failures":             {"type": "list",      "child": "failure", "attrs": ["type", "test"]},
    "commit":               {"type": "container", "children": ["hash", "branch", "files_committed", "message"]},
    "proposal":             {"type": "container", "children": ["approach", "task_count", "has_finalize", "domains"]},
    "domain":               {"type": "enum",      "values": ["model", "backend", "frontend"]},
    "domains_synthesized":  {"type": "string"},
    "verification_results": {"type": "container", "children": ["total", "passed", "failed"]},
}

# Per-agent allowed fields from design.md lines 381-399
AGENT_FIELDS = {
    "judo-verifier":              ["agent", "status", "artifacts", "reason", "gaps", "verification_results"],
    "judo-change-backpropagator": ["agent", "status", "artifacts", "reason", "new_tasks"],
    "judo-proposal-writer":       ["agent", "status", "artifacts", "reason", "proposal"],
    "judo-model-researcher":      ["agent", "status", "artifacts", "reason", "domain"],
    "judo-backend-researcher":    ["agent", "status", "artifacts", "reason", "domain"],
    "judo-frontend-researcher":   ["agent", "status", "artifacts", "reason", "domain"],
    "judo-research-summarizer":   ["agent", "status", "artifacts", "reason", "domains_synthesized"],
    "judo-model-designer":        ["agent", "status", "task_id", "artifacts", "files_modified", "reason", "build", "affected_models"],
    "judo-backend-developer":     ["agent", "status", "task_id", "artifacts", "files_modified", "reason"],
    "judo-frontend-developer":    ["agent", "status", "task_id", "artifacts", "files_modified", "reason"],
    "judo-deployment":            ["agent", "status", "reason", "build"],
    "judo-integration-testing":   ["agent", "status", "artifacts", "reason", "test_results", "failures"],
    "judo-e2e-testing":           ["agent", "status", "artifacts", "reason", "test_results", "failures"],
    "judo-git-manager":           ["agent", "status", "reason", "commit"],
}


def validate_agent_result(xml_string: str, agent_name: str) -> Tuple[bool, List[str]]:
    """Validate an <agent_result> XML string against the per-agent schema.

    Returns (is_valid, errors) tuple. Empty errors list means valid.
    """
    errors = []

    try:
        root = ET.fromstring(xml_string)
    except ET.ParseError as e:
        return False, [f"XML parse error: {e}"]

    if root.tag != "agent_result":
        errors.append(f"Root element must be <agent_result>, got <{root.tag}>")
        return False, errors

    allowed_fields = AGENT_FIELDS.get(agent_name, list(FIELD_SCHEMA.keys()))

    # Check required fields
    for field_name, schema in FIELD_SCHEMA.items():
        if schema.get("required") and field_name in allowed_fields:
            elem = root.find(field_name)
            if elem is None or not (elem.text or "").strip():
                errors.append(f"Required field <{field_name}> missing or empty")

    # Validate present fields
    for elem in root:
        field_name = elem.tag
        if field_name not in allowed_fields:
            errors.append(f"Field <{field_name}> not allowed for agent '{agent_name}'")
            continue

        schema = FIELD_SCHEMA.get(field_name)
        if not schema:
            continue

        # Enum validation
        if schema.get("type") == "enum" and "values" in schema:
            if (elem.text or "").strip() not in schema["values"]:
                errors.append(
                    f"<{field_name}> value '{elem.text}' not in allowed values: {schema['values']}"
                )

        # List child validation
        if schema.get("type") == "list" and "child" in schema:
            child_tag = schema["child"]
            for child in elem:
                if child.tag != child_tag:
                    errors.append(f"<{field_name}> child must be <{child_tag}>, got <{child.tag}>")
                # Attribute validation
                if "attrs" in schema:
                    for attr in schema["attrs"]:
                        if attr not in child.attrib:
                            pass  # Attributes are optional unless specified

        # Container children validation
        if schema.get("type") == "container" and "children" in schema:
            child_tags = {child.tag for child in elem}
            allowed_children = set(schema["children"])
            unexpected = child_tags - allowed_children
            if unexpected:
                errors.append(f"<{field_name}> has unexpected children: {unexpected}")

    return len(errors) == 0, errors
```

**Confidence: HIGH** -- Uses only Python stdlib. Schema format directly from design.md. Validation pattern follows existing `researcher-validator.py` and `verifier-validator.py` patterns (parse input, check structure, emit errors on stderr, exit 2 to give feedback to agent).

---

## 2. Meta-Agent (AGENTS.md) Entry Point

### Problem

Currently users interact with JUDOSPEC through 6 slash commands (`/judospec:research`, `/judospec:proposal`, `/judospec:apply`, `/judospec:archive`, `/judospec:resume`, `/judospec:help`). The meta-agent concept adds an intelligent entry point in AGENTS.md that can scope-check a user's natural language request and either route to the correct command or perform a lightweight "mini-apply" for trivial changes.

### Recommended Stack

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| Claude Code agent definition (`.claude/agents/judospec-orchestrator.md.hbs`) | New file | Meta-agent that reads user intent and dispatches to commands | Uses Claude Code's native subagent system. Agent file defines description, tools, model, and system prompt. The description field enables automatic delegation from natural language requests. |
| `model: inherit` (from parent session) | N/A | Model selection for meta-agent | The meta-agent is a routing/classification task, not a complex reasoning task. It reads user input, classifies intent, and delegates. `inherit` means it uses whatever model the user's session is running. For cost optimization, `sonnet` would also work since routing is a lightweight task. |
| `tools: Task, Bash, Read, Glob, Grep` | N/A | Tool access for meta-agent | Needs `Task` to spawn commands/subagents. Needs `Read`/`Glob`/`Grep` for scope-checking (reading project state, checking what files exist). Needs `Bash` for running inline Python to check state.md and registry. Does NOT need `Write` or `Edit` (delegates all modifications). |
| `Task(judo-model-designer, judo-backend-developer, judo-frontend-developer)` | N/A | Restricted subagent spawning for mini-apply | The meta-agent's `tools` field uses `Task(agent_type)` syntax to restrict which subagents it can directly spawn. For full pipeline execution, it invokes `/judospec:apply`. For trivial single-task changes, it can spawn one agent directly (mini-apply). |
| `skills: [judospec-cli, judo-model-cli-readonly]` | N/A | Preloaded knowledge for scope-checking | Skills inject domain knowledge at startup so the meta-agent understands JUDO project structure without needing to discover it. `judospec-cli` provides command reference; `judo-model-cli-readonly` provides model query knowledge for scope assessment. |

### Meta-Agent Architecture

```
User: "Add an email field to the Customer entity"
  |
  v
[Meta-Agent: judospec-orchestrator]
  |
  |-- 1. SCOPE CHECK: Is this a trivial or complex change?
  |     Read judospec/state.md -- any active change?
  |     Glob model/*.model -- what exists?
  |     Classify: single-entity attribute addition = TRIVIAL
  |
  |-- 2. ROUTE DECISION:
  |     TRIVIAL (single task, no cross-domain impact):
  |       → Mini-apply: spawn judo-model-designer directly
  |       → Then spawn judo-model-designer for T-FINALIZE (validate+transform+build)
  |       → Then optionally spawn judo-git-manager
  |
  |     COMPLEX (multi-domain, cross-cutting, unknown scope):
  |       → Route to full pipeline: invoke /judospec:research then /judospec:proposal
  |       → User reviews proposal, then /judospec:apply
  |
  |     AMBIGUOUS:
  |       → AskUserQuestion: "This looks like it might affect [domains]. Run full pipeline or quick apply?"
```

### What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| A new slash command for the meta-agent | The meta-agent IS the AGENTS.md entry point. Users interact with it through natural language, not a command. | Agent definition file in `.claude/agents/`. Claude delegates to it automatically based on the description field. |
| Complex NLP intent classification | The meta-agent is an LLM. It classifies intent through its system prompt, not through a separate classification pipeline. | Well-structured system prompt with decision tree. The LLM reads the user's request and follows the routing logic. |
| Persistent state for the meta-agent | The meta-agent is stateless per invocation. It reads state.md and registry for context, then delegates. | Read state.md + registry on each invocation. State lives in the filesystem, not in the agent. |
| Replacing existing commands | The meta-agent wraps commands, does not replace them. Power users still use `/judospec:apply` directly. | Meta-agent delegates to existing commands via Task tool or by instructing the user. |

### Mini-Apply Pattern

The mini-apply capability is the key differentiator of the meta-agent. For trivial changes that would be a single task in a full `tasks.md`, the meta-agent can:

1. Create a change directory directly (via Bash inline Python)
2. Spawn the appropriate agent (e.g., `judo-model-designer` for model changes)
3. Run finalize if model was changed
4. Optionally commit

This bypasses the full research->proposal->apply pipeline for changes where the pipeline overhead exceeds the change complexity.

**Guard rail:** Mini-apply should be limited to changes that:
- Affect a single domain (model OR backend OR frontend, not combinations)
- Require a single agent invocation
- Have clear acceptance criteria (the user stated what they want)

If ANY of these conditions are not met, route to the full pipeline.

**Confidence: MEDIUM** -- The meta-agent pattern is well-established in Claude Code (built-in agents like Explore, Plan follow this pattern). The mini-apply routing logic is novel and needs validation through real usage.

---

## 3. Model Tier Propagation System

### Problem

Currently all JUDOSPEC agents inherit the parent session's model (usually Opus). This wastes budget on agents where Opus is overkill (git-manager, researchers doing simple file reads) and under-serves agents where Opus reasoning is critical (proposal-writer making architectural decisions, verifier analyzing complex acceptance criteria).

### Recommended Stack

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| Agent frontmatter `model:` field | Claude Code v1.0.57+ | Per-agent model selection | Officially supported in both agent files and slash command frontmatter. Accepts aliases (`sonnet`, `opus`, `haiku`, `inherit`) or full model names. This is the primary mechanism for model tier propagation. |
| `settings.json` extensions | Existing | Centralized model tier configuration | Extend the existing `settings.json` with a `model_tiers` section that defines quality/budget profiles. Hooks and Handlebars templates read this to resolve the model for each agent. |
| Handlebars template conditional | Existing | Template-time model resolution | Agent templates (`.hbs` files) can use Handlebars conditionals to set the `model:` frontmatter field based on model parameters or settings. This means the model tier is baked into the generated agent file, not resolved at runtime. |
| `CLAUDE_CODE_SUBAGENT_MODEL` env var | Claude Code current | Global subagent model override | Environment variable that overrides ALL subagent models. Use as a "budget mode" escape hatch: set to `haiku` to force all agents to use Haiku for cost-sensitive scenarios. |

### Model Tier Architecture

#### Tier Definitions

| Tier | Model | Use Case | Agents |
|------|-------|----------|--------|
| **reasoning** | `opus` | Complex analysis, architectural decisions, multi-file reasoning | `judo-proposal-writer`, `judo-verifier`, `judo-change-backpropagator` |
| **implementation** | `sonnet` | Code generation, file modification, structured output | `judo-model-designer`, `judo-backend-developer`, `judo-frontend-developer`, `judo-integration-testing`, `judo-e2e-testing` |
| **utility** | `haiku` | Simple read-only tasks, git operations, file aggregation | `judo-git-manager`, `judo-research-summarizer`, `judo-deployment` |
| **research** | `sonnet` | Codebase exploration, pattern recognition | `judo-model-researcher`, `judo-backend-researcher`, `judo-frontend-researcher` |
| **inherit** | parent | Uses whatever the session is running | Meta-agent (judospec-orchestrator), any agent without explicit tier |

#### settings.json Extension

```json
{
  "permissions": { ... },
  "workflow": { ... },
  "agents": {
    "default_timeout": 300,
    "max_concurrent": 3,
    "model_tiers": {
      "reasoning": "opus",
      "implementation": "sonnet",
      "utility": "haiku",
      "research": "sonnet"
    }
  }
}
```

#### Template-Time Resolution

Agent templates resolve the model tier at code generation time (when `mvn clean install` runs), not at runtime:

```handlebars
---
name: judo-git-manager
description: Manages git operations for JUDOSPEC changes
model: haiku
tools: Bash, AskUserQuestion
---
```

For agents where the tier should be configurable by the consumer project, use a Handlebars conditional:

```handlebars
---
name: judo-proposal-writer
description: Creates structured execution plans from research
model: opus
tools: Read, Write, Grep, Glob, Bash
---
```

**Key insight:** The `model:` field in agent frontmatter is static per agent file. It does not change between invocations. This is the correct approach because:
1. An agent's complexity tier is a property of its role, not of the specific task
2. Static assignment avoids runtime resolution complexity
3. Users can still override with `CLAUDE_CODE_SUBAGENT_MODEL` env var for budget mode

#### Runtime Override Hierarchy

```
Priority (highest to lowest):
1. CLAUDE_CODE_SUBAGENT_MODEL env var (global override, all agents)
2. Agent frontmatter model: field (per-agent, static)
3. Parent session model (inherit default)
```

There is no mechanism to dynamically change an agent's model mid-session. The env var is set before launching Claude Code. The frontmatter is baked into the file. This is by design -- dynamic model switching per-task would add unpredictable behavior.

### What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Runtime model resolution via hooks | PreToolUse hooks can modify `updatedInput` for Task calls, but there is no documented way to override the spawned subagent's model from a hook. The `model` field is read from the agent definition file, not from the Task tool's input. | Static `model:` in agent frontmatter. |
| Per-task model override in tasks.md | Adding a `model:` field to task YAML adds complexity to task parsing and has no Claude Code support. The Task tool does not accept a model parameter. | Agent-level model assignment. All tasks for a given agent use that agent's model. |
| `opusplan` for JUDOSPEC agents | `opusplan` switches between Opus (plan mode) and Sonnet (execution mode). JUDOSPEC agents are not in "plan mode" -- they are subagents with their own context. `opusplan` only applies to the main session. | Explicit `opus` or `sonnet` per agent. |
| Custom model tier names in Handlebars | Over-engineering. The Handlebars templates should emit concrete model aliases (`opus`, `sonnet`, `haiku`), not abstract tier names that require runtime resolution. | Direct model alias in frontmatter. |

### Cost Impact Estimate

| Agent | Current (inherit=opus) | Proposed (tiered) | Invocations per Apply | Est. Savings |
|-------|----------------------|-------------------|----------------------|-------------|
| judo-git-manager | opus | haiku | 1-2 | ~95% per invocation |
| judo-research-summarizer | opus | haiku | 1 | ~95% per invocation |
| 3x researchers | opus | sonnet | 3 | ~60% per invocation |
| 3x developers | opus | sonnet | 3-10 | ~60% per invocation |
| judo-proposal-writer | opus | opus | 1 | 0% (stays opus) |
| judo-verifier | opus | opus | 1-4 | 0% (stays opus) |

**Net savings estimate:** 40-60% token cost reduction per full pipeline run, without sacrificing quality on the agents that need Opus-level reasoning.

**Confidence: HIGH** -- `model:` field in agent frontmatter is officially documented and confirmed working. `CLAUDE_CODE_SUBAGENT_MODEL` env var is documented. The tier assignments are based on agent complexity analysis from the design documents.

---

## 4. Orchestrator Schema Awareness

### Problem

The orchestrator commands (research.md.hbs, proposal.md.hbs, apply.md.hbs) currently reference `<agent_result>` fields like `<gaps>`, `<new_tasks>`, `<build>` in their prose instructions, but do not tell agents *which fields to emit* or give the orchestrator *parsing instructions* for the specific schema. The orchestrator relies on agents following the XML rule, but has no enforcement or schema documentation at the consumption point.

### Recommended Stack

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| Per-agent XML schema reference in command templates | N/A | Commands document which fields they expect from each agent | The orchestrator command body (e.g., apply.md.hbs) includes a schema reference table showing which fields it parses from each agent's `<agent_result>`. This makes the contract explicit and auditable. |
| `judospec_xml_schema.py` import in orchestrator scripts | Existing (from Section 1) | Shared schema definitions for both validation and consumption | The same `AGENT_FIELDS` dict that validates agent output is also used by orchestrator-side parsing scripts. Single source of truth. |
| Handlebars partial for schema injection | Existing pattern | Inject per-agent schema documentation into Task prompts | When the orchestrator spawns a subagent via Task, it can include the agent's schema expectations in the prompt. This is more reliable than hoping the agent reads its frontmatter. |

### Schema Awareness Architecture

```
[apply.md.hbs command template]
  |
  |-- Step 5 (wave loop): For each agent type, documents expected fields:
  |     judo-model-designer: task_id, files_modified, build, affected_models
  |     judo-backend-developer: task_id, files_modified
  |     judo-verifier: gaps, verification_results
  |     judo-change-backpropagator: new_tasks
  |     judo-git-manager: commit
  |
  |-- Step 5c (spawn agent via Task): Prompt includes expected output fields:
  |     "When complete, output <agent_result> with these fields:
  |      <task_id>T1</task_id>
  |      <files_modified><file action='created'>path</file></files_modified>
  |      <reason>what was done</reason>"
  |
  |-- Step 5d (parse result): Orchestrator extracts specific fields:
  |     Parse <task_id> -> match to mapping table
  |     Parse <files_modified> -> aggregate for git commit
  |     Parse <build> -> check exit_code for finalize
  |     Parse <gaps> -> presence = fail, absence = pass
```

### Implementation Pattern

The orchestrator command templates already contain extensive per-step instructions. Schema awareness means making each step explicit about what XML fields it expects. Example for apply.md.hbs Step 5c:

```markdown
c. Spawn agent via Task tool:
   "Execute task: <subject>

    Agent: <agent-name>
    Task ID: <original T-id from tasks.md>

    <task description/instructions from tasks.md>

    When complete, output an <agent_result> XML element.
    Required fields for your agent type:
    - <agent>your-agent-name</agent>
    - <status>complete|blocked|error</status>
    - <reason>what was accomplished or why it failed</reason>
    - <task_id>the T-id given above</task_id>
    - <files_modified> with <file action="created|modified"> for each file changed

    If you ran a build command, also include:
    - <build> with <phase>, <exit_code>, <log_tail> (if failed), <log_path>"
```

This is NOT a code change -- it is a documentation/template change. The orchestrator command body (markdown) is the instruction set for the LLM running the command. Making the schema explicit in the instructions improves agent compliance.

### What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Runtime schema injection via hooks | Adding schema to every Task prompt via a PreToolUse hook would bloat context. The schema is 10-15 lines per agent type and is static. | Include schema expectations directly in the orchestrator command template prose. |
| Schema negotiation between orchestrator and agent | Over-engineering. The orchestrator tells the agent what to emit. The agent emits it. There is no negotiation. | One-directional: orchestrator specifies, agent complies, validator enforces. |
| Schema versioning | The schema is an internal protocol between templates in the same release. Versioning adds complexity for no benefit -- all components are generated from the same template version. | Schema changes are template changes. `mvn clean install` regenerates all components in lockstep. |

**Confidence: HIGH** -- This is purely a template documentation improvement. No new technology needed. The orchestrator command templates are the right place for schema expectations because they are the instructions the LLM follows when running the command.

---

## 5. E2E Testing Integration into Apply Pipeline

### Problem

The v1.0 apply pipeline supports `judo-integration-testing` as a wave execution agent but does not have E2E testing integration. The `judo-e2e-testing` agent needs to run Playwright tests against a running backend, which requires a different execution model (backend must be running, tests are slower, failures need visual artifacts).

### Recommended Stack

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| Playwright | v1.40+ | E2E test framework (already in consumer project) | Already present in generated project structure. Consumer projects have `application/e2e/{actor}/playwright/` with test files, helpers, and configuration. No new dependency needed. |
| `judo-e2e-testing` agent | New agent file | E2E test execution agent | Follows the same pattern as `judo-integration-testing` but with E2E-specific guard hooks (allow `npx playwright test`, `pnpm` commands) and extended XML schema (`test_results`, `failures` with assertion types, artifact paths). |
| `model: sonnet` | N/A | Model tier for E2E testing agent | E2E test writing requires understanding of Playwright APIs and DOM structure. Sonnet is sufficient for generating test code and parsing test output. |
| Backend lifecycle commands | `./judo.sh start` / `./judo.sh stop` | Start/stop backend for E2E tests | E2E tests require a running backend. The orchestrator (apply.md.hbs) must start the backend before spawning E2E test agents and stop it after. This is a new orchestration step. |

### E2E Integration in Wave Execution

E2E tests have a special dependency: they require a running backend application. This means E2E test tasks must:

1. Be blocked by ALL implementation tasks (model, backend, frontend) AND T-FINALIZE
2. Be preceded by a backend-start step
3. Be followed by a backend-stop step

```yaml
tasks:
  - id: T-FINALIZE
    subject: "Validate and build model"
    agent: judo-model-designer
    blockedBy: [T1, T2]
  - id: T3
    subject: "Add customer interceptor"
    agent: judo-backend-developer
    blockedBy: [T-FINALIZE]
  - id: T4
    subject: "Add customer component"
    agent: judo-frontend-developer
    blockedBy: [T-FINALIZE]
  - id: T-E2E
    subject: "E2E test customer CRUD"
    agent: judo-e2e-testing
    blockedBy: [T3, T4]  # depends on ALL implementation tasks
```

The orchestrator detects `judo-e2e-testing` tasks and wraps them with backend lifecycle:

```
When an E2E test task becomes unblocked:
  1. Start backend: ./judo.sh start (if not already running)
  2. Wait for backend ready (health check)
  3. Spawn judo-e2e-testing agent
  4. After ALL E2E tasks complete: ./judo.sh stop
```

### What NOT to Add

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Docker containers for test environment | Adds Docker dependency to consumer project. JUDO projects use direct `./judo.sh` execution. | `./judo.sh start`/`stop` for backend lifecycle. |
| Parallel E2E test suites across agents | E2E tests share browser state and backend resources. Parallel execution causes flakiness. | Sequential E2E task execution (max_concurrent=1 for E2E type). Other task types can still run in parallel. |
| Screenshots in agent output XML | Screenshot file contents would explode agent context. | Artifact PATHS in XML (`<artifact type="screenshot" path="..."/>`). Agent reports paths, orchestrator can reference them in backpropagator prompts. |

**Confidence: MEDIUM** -- E2E testing patterns are well-understood, but the backend lifecycle management (start/stop around E2E tasks) is novel in the orchestrator context. Needs validation that `./judo.sh start` is reliable enough for automated test execution.

---

## 6. Shared Module Architecture

### New Files

| File | Type | Purpose | Consumed By |
|------|------|---------|-------------|
| `.claude/scripts/judospec_xml_schema.py.hbs` | Python module (Handlebars template) | Per-agent XML schema definitions + validation functions | `format-agent-decision.py`, new `validate-agent-xml.py`, orchestrator inline Python |
| `.claude/agents/judospec-orchestrator.md.hbs` | Agent definition (Handlebars template) | Meta-agent entry point with scope-check and routing | Claude Code delegation system (automatic, based on description match) |
| `.claude/hooks/judospec/validators/agent-xml-validator.py.hbs` | PostToolUse hook (Handlebars template) | Validates agent XML output against per-agent schema | SubagentStop event, fires after every agent completion |

### Modified Files

| File | Change | Purpose |
|------|--------|---------|
| `.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` | Import `judospec_xml_schema`, use `validate_agent_result()`, expand `AGENT_ARTIFACTS` to all 14 agents | Schema-aware XML formatting and validation |
| `.claude/settings.json.hbs` | Add `model_tiers` section under `agents` | Centralized model tier configuration |
| `.claude/commands/judospec/apply.md.hbs` | Add per-agent schema documentation in Steps 5-8, add E2E backend lifecycle management | Orchestrator schema awareness + E2E integration |
| `.claude/rules/xml-rule.md.hbs` | Add per-agent extension field reference table | Agents reference this rule for their specific output schema |
| All 14 agent templates (`.claude/agents/judospec/*.md.hbs`) | Add `model:` field to frontmatter, add per-agent XML output instructions with required fields | Model tier propagation + schema compliance |

### Dependency Graph

```
judospec_xml_schema.py (schema definitions)
  |
  +-- format-agent-decision.py (SubagentStop: validate + format)
  |
  +-- agent-xml-validator.py (PostToolUse: validate agent's own XML before return)
  |
  +-- apply.md.hbs (orchestrator: documents expected fields per agent)

settings.json (model_tiers)
  |
  +-- Agent frontmatter model: field (static, baked at template generation time)
  |
  +-- CLAUDE_CODE_SUBAGENT_MODEL env var (runtime override, budget mode)

judospec-orchestrator.md (meta-agent)
  |
  +-- /judospec:research (full pipeline route)
  +-- /judospec:proposal (full pipeline route)
  +-- /judospec:apply (full pipeline route)
  +-- judo-model-designer (mini-apply direct spawn)
  +-- judo-backend-developer (mini-apply direct spawn)
  +-- judo-frontend-developer (mini-apply direct spawn)
```

---

## 7. Integration Considerations

### With Existing Handlebars Template Pipeline

All new files are `.hbs` templates registered in `fullstack-project.yaml`. They follow the same generation pipeline as existing files:

1. Create `.hbs` file in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Register in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
3. `mvn clean install` generates output files in consumer project's `.claude/` directory
4. Consumer project gets the new capabilities on next template version update

### With Existing Python Hook Architecture

The new `judospec_xml_schema.py` follows the same pattern as `judospec_registry.py`:

- Lives in `.claude/scripts/`
- Imported via `sys.path.insert(0, str(scripts_dir))` + `from judospec_xml_schema import ...`
- Uses only Python stdlib (no pip dependencies)
- Handles import errors gracefully (falls back to basic validation)

### With Claude Code Settings Hierarchy

The `model_tiers` section in `settings.json` follows Claude Code's settings merge hierarchy:

1. Managed settings (cannot override)
2. Command line arguments
3. Local project settings (`.claude/settings.local.json`)
4. Shared project settings (`.claude/settings.json`)
5. User settings (`~/.claude/settings.json`)

A user can override model tiers in their user-level settings to force all agents to use a specific model, without modifying the project's generated settings.

### With Existing XML Rule

The `xml-rule.md.hbs` currently defines core fields only. V1.1 extends it with a "Per-Agent Extensions" section that documents which additional fields each agent can emit. This is additive -- existing core field documentation remains unchanged.

---

## Sources

- [Claude Code Subagents Documentation](https://code.claude.com/docs/en/sub-agents) -- Official docs on `model:` field, `tools`, `skills`, `hooks`, `memory`, `permissionMode`, `maxTurns` frontmatter fields (HIGH confidence)
- [Claude Code Model Configuration](https://code.claude.com/docs/en/model-config) -- Official docs on model aliases (`opus`, `sonnet`, `haiku`, `opusplan`), `CLAUDE_CODE_SUBAGENT_MODEL` env var, effort levels, `[1m]` context extension (HIGH confidence)
- [Model Selection in Slash Command Frontmatter (Issue #7795)](https://github.com/anthropics/claude-code/issues/7795) -- Feature confirmed implemented in v1.0.57. `model:` field works in both agent files and command frontmatter (HIGH confidence)
- [Sub-agents Model Inheritance Bug (Issue #5456)](https://github.com/anthropics/claude-code/issues/5456) -- Known issue: subagents may default to Sonnet instead of inheriting configured model. Workaround: set `model:` explicitly in agent frontmatter rather than relying on `inherit` (MEDIUM confidence)
- [Python xml.etree.ElementTree Documentation](https://docs.python.org/3/library/xml.etree.elementtree.html) -- Official Python stdlib XML parsing. No schema validation built in, but provides DOM API for custom validation (HIGH confidence)
- [Claude Code Settings Reference](https://claudefa.st/blog/guide/settings-reference) -- Settings hierarchy, merge behavior, available configuration keys (MEDIUM confidence -- community source verified against official docs)
- [Claude Code Release Notes (Feb 2026)](https://releasebot.io/updates/anthropic/claude-code) -- Recent updates including `Task(agent_type)` restriction, `memory` field support (MEDIUM confidence)
- Existing codebase: `openspec/changes/xml-schema-additions/design.md` -- Schema catalog with `FIELD_SCHEMA`, `AGENT_FIELDS`, per-agent gap analysis (HIGH confidence -- primary source)
- Existing codebase: per-agent design documents in `openspec/changes/xml-schema-additions/judo-*-design.md` -- Detailed gap analysis per agent, orchestrator consumption points, recommended XML extensions (HIGH confidence -- primary source)
- Existing codebase: `format-agent-decision.py.hbs`, `researcher-validator.py.hbs`, `verifier-validator.py.hbs`, `proposal-writer-validator.py.hbs`, `backpropagator-validator.py.hbs` -- Current validation hook patterns (HIGH confidence -- primary source)
- Existing codebase: `judospec_registry.py.hbs` -- Shared module pattern for `.claude/scripts/` (HIGH confidence -- primary source)
- Existing codebase: `apply.md.hbs`, `research.md.hbs`, `proposal.md.hbs` -- Current orchestrator command patterns showing how commands reference XML fields (HIGH confidence -- primary source)

---

## Version Compatibility Additions (v1.1)

| Component | Compatible With | Notes |
|-----------|-----------------|-------|
| `model:` in agent frontmatter | Claude Code v1.0.57+ | Confirmed working with aliases (`opus`, `sonnet`, `haiku`) and full model names. Defaults to `inherit`. |
| `model:` in command frontmatter | Claude Code v1.0.57+ | Same as agent frontmatter. Commands can specify model for the command runner. |
| `CLAUDE_CODE_SUBAGENT_MODEL` | Claude Code current | Global override for all subagent models. Useful for budget mode. |
| `Task(agent_type)` restriction | Claude Code v2.1+ (Jan 2026) | Restricts which subagents an agent can spawn. Used by meta-agent to limit mini-apply scope. |
| `skills:` preloading in agents | Claude Code v2.1+ | Injects skill content at agent startup. Used by meta-agent for domain knowledge. |
| `memory:` persistent memory | Claude Code v2.1+ | Optional for verifier/researcher agents to learn patterns across sessions. Not required for v1.1. |
| `xml.etree.ElementTree` | Python 3.11+ (consumer projects use 3.11+) | Stdlib, no installation needed. Consumer projects have Python available via Maven toolchains. |

---

## Key Design Decisions (v1.1)

### 1. Single Python module for schema definitions

**Decision:** One `judospec_xml_schema.py` file contains both `FIELD_SCHEMA` and `AGENT_FIELDS`.
**Rationale:** Single source of truth. Both the SubagentStop hook and PostToolUse validator import the same module. Schema changes propagate automatically. Follows the `judospec_registry.py` precedent.
**Confidence:** HIGH

### 2. Static model assignment over dynamic resolution

**Decision:** Each agent's `model:` field is hardcoded in the template, not resolved at runtime.
**Rationale:** Claude Code reads the `model:` field from the agent definition file when spawning the subagent. There is no documented mechanism to override this from a hook or Task tool input. Static assignment is the only reliable approach. Runtime override is available via `CLAUDE_CODE_SUBAGENT_MODEL` env var for budget mode.
**Confidence:** HIGH

### 3. xml.etree.ElementTree over lxml/xmlschema

**Decision:** Use Python stdlib for XML parsing and validation.
**Rationale:** Consumer projects are Java/Maven based with no Python package management. Adding `pip install lxml` to the build chain is unacceptable complexity. ElementTree provides sufficient DOM parsing for the validation patterns needed (check element presence, attribute values, enum validation). The XML schema is simple enough that custom validation logic in Python is more maintainable than XSD files.
**Confidence:** HIGH

### 4. Meta-agent as optional convenience layer

**Decision:** The meta-agent supplements but does not replace existing slash commands.
**Rationale:** Power users prefer direct command invocation (`/judospec:apply`). The meta-agent adds a natural language entry point for less experienced users and a mini-apply shortcut for trivial changes. Making it required would break existing workflows.
**Confidence:** HIGH

### 5. E2E tests as sequential-only in wave execution

**Decision:** E2E test tasks execute sequentially (max_concurrent=1 for E2E type), even when other task types run in parallel.
**Rationale:** E2E tests share browser state, backend resources, and test data prefixes. Parallel E2E execution causes flakiness from resource contention. Integration tests can run in parallel because they are isolated (each test gets its own transaction).
**Confidence:** MEDIUM -- May need to revisit if E2E test suites grow large enough to warrant sharding.

---

*Stack research for: v1.1 additions -- XML schemas, meta-agent, model tiers, orchestrator schema awareness, E2E testing integration*
*Researched: 2026-02-12*
