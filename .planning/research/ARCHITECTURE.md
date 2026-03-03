# Architecture Patterns

**Domain:** JUDOSPEC v1.1 -- Structured Agent Intelligence (XML Schema Additions)
**Researched:** 2026-02-12
**Confidence:** HIGH (based on direct examination of existing source templates and design documents)

## Executive Summary

The v1.1 milestone introduces structured XML output schemas across 14 agents, a schema-aware validation hook (`format-agent-decision.py`), model tier propagation from settings, and orchestrator schema awareness. All 6 architectural concerns integrate cleanly into the existing 4-layer architecture (Command > Agent > Hook > Infrastructure) because the changes are primarily **data-shape changes** (what XML agents produce) and **hook intelligence changes** (what `format-agent-decision.py` validates), not structural changes to the pipeline topology.

The single most important architectural insight: **`format-agent-decision.py` becomes the central schema enforcement point**. Today it is a simple convention-based artifact mapper that only handles 7 agents via `AGENT_ARTIFACTS`. After v1.1 it becomes a per-agent XML schema validator that reads field lists from a new schema registry. This is the keystone component -- everything else (agent templates, orchestrator parsing, model tier propagation) depends on it working correctly.

---

## Current 4-Layer Architecture (unchanged topology)

```
Layer 1: COMMANDS (orchestrator sandboxes)
   apply.md.hbs, research.md.hbs, proposal.md.hbs
   - Never read/write directly, only spawn via Task
   - Parse <agent_result> XML from subagent responses
   - Use TaskCreate/TaskUpdate for wave execution

Layer 2: AGENTS (domain specialists)
   14 agents with frontmatter: name, model, tools, hooks, skills
   - Output <agent_result> XML to stdout
   - Constrained by guards and validators

Layer 3: HOOKS (behavioral enforcement)
   Guards (PreToolUse, exit 2) - fail-closed blockers
   Validators (PostToolUse, exit 0) - fail-open feedback
   Decisions (SubagentStop) - format-agent-decision.py
   Context (PreToolUse on Task) - inject-change-context.py

Layer 4: INFRASTRUCTURE (shared services)
   Scripts: judospec_registry.py, add-spec.py, get_tasks.py
   Rules: xml-rule.md.hbs
   Config: settings.json.hbs
   Registry: fullstack-project.yaml
```

**v1.1 does NOT change this topology.** Every new component fits into an existing layer. No new layers or communication patterns are introduced.

---

## Concern-by-Concern Integration Analysis

### Concern 1: Per-Agent XML Schemas

**Where schema definitions live:**
New file at Layer 4 (Infrastructure): `.claude/hooks/judospec/schemas/agent-schemas.json.hbs`

This single JSON file consolidates the `FIELD_SCHEMA` dict and per-agent `--output-fields` mappings from design.md into a machine-readable registry. It is the single source of truth for what fields each agent should output.

```json
{
  "field_definitions": {
    "agent":           { "type": "string", "required": true },
    "status":          { "type": "enum", "required": true, "values": ["complete","blocked","error"] },
    "reason":          { "type": "string", "required": true },
    "task_id":         { "type": "string" },
    "files_modified":  { "type": "list", "child": "file", "attrs": ["action"] },
    "build":           { "type": "container", "children": ["phase","exit_code","log_tail","log_path"] },
    "gaps":            { "type": "list", "child": "gap", "attrs": ["criterion","severity"] },
    "new_tasks":       { "type": "list", "child": "task", "attrs": ["id","agent","blockedBy"] },
    "test_results":    { "type": "container", "children": ["total","passed","failed","skipped"] },
    "failures":        { "type": "list", "child": "failure", "attrs": ["type","test"] },
    "commit":          { "type": "container", "children": ["hash","branch","files_committed","message"] },
    "proposal":        { "type": "container", "children": ["approach","task_count","has_finalize","domains"] },
    "domain":          { "type": "enum", "values": ["model","backend","frontend"] },
    "domains_synthesized": { "type": "string" },
    "affected_models": { "type": "list", "child": "model", "attrs": ["name","action"] },
    "verification_results": { "type": "container", "children": ["total","passed","failed"] }
  },
  "agent_fields": {
    "judo-model-designer":        ["agent","status","task_id","artifacts","files_modified","reason","build","affected_models"],
    "judo-backend-developer":     ["agent","status","task_id","artifacts","files_modified","reason"],
    "judo-frontend-developer":    ["agent","status","task_id","artifacts","files_modified","reason"],
    "judo-verifier":              ["agent","status","artifacts","reason","gaps","verification_results"],
    "judo-change-backpropagator": ["agent","status","artifacts","reason","new_tasks"],
    "judo-proposal-writer":       ["agent","status","artifacts","reason","proposal"],
    "judo-model-researcher":      ["agent","status","artifacts","reason","domain"],
    "judo-backend-researcher":    ["agent","status","artifacts","reason","domain"],
    "judo-frontend-researcher":   ["agent","status","artifacts","reason","domain"],
    "judo-research-summarizer":   ["agent","status","artifacts","reason","domains_synthesized"],
    "judo-integration-testing":   ["agent","status","artifacts","reason","test_results","failures"],
    "judo-e2e-testing":           ["agent","status","artifacts","reason","test_results","failures"],
    "judo-git-manager":           ["agent","status","reason","commit"],
    "judo-deployment":            ["agent","status","reason","build"]
  }
}
```

**How agents reference their schemas:**
Agents do NOT reference schemas directly. The schema enforcement is external -- the `format-agent-decision.py` SubagentStop hook loads the schema registry, looks up the agent name from the `agent_type` field in the SubagentStop input JSON, finds the expected field list, and validates. This keeps agent templates clean and validation logic centralized.

**Components affected:**
- NEW: `.claude/hooks/judospec/schemas/agent-schemas.json.hbs`
- MODIFIED: `format-agent-decision.py.hbs` (reads schema registry, validates per-agent)
- MODIFIED: Each of 14 agent `.md.hbs` files (add XML output examples matching their field list)
- MODIFIED: `xml-rule.md.hbs` (document extension fields alongside core fields)
- MODIFIED: `fullstack-project.yaml` (register schema registry file)

---

### Concern 2: format-agent-decision.py and `--output-fields`

**How frontmatter passes per-agent field lists to the hook:**

It does NOT use `--output-fields` as a CLI flag passed from frontmatter. Claude Code hook commands are fixed strings in frontmatter -- there is no per-invocation parameterization mechanism. The hook discovers which agent it is validating via the SubagentStop input JSON.

**Verified via Claude Code documentation:** The SubagentStop input JSON includes:

```json
{
  "agent_type": "judo-verifier",
  "agent_id": "def456",
  "agent_transcript_path": "~/.claude/projects/.../subagents/agent-def456.jsonl"
}
```

The `agent_type` field identifies which agent stopped. The hook uses this to look up the expected fields from the schema registry.

**Data flow:**

```
Agent completes execution
  |
  v
SubagentStop fires
  | stdin JSON includes: { "agent_type": "judo-verifier", ... }
  |
  v
format-agent-decision.py
  |-- reads agent_type from stdin JSON
  |-- loads .claude/hooks/judospec/schemas/agent-schemas.json
  |-- looks up agent_fields["judo-verifier"]
  |     --> ["agent","status","artifacts","reason","gaps","verification_results"]
  |-- reads agent transcript to find <agent_result> XML in agent output
  |-- validates: required fields present? types correct?
  |-- if agent didn't output XML: generates fallback from AGENT_ARTIFACTS + field defaults
  |-- prints validated/generated XML to stdout
  |
  v
Orchestrator (apply.md.hbs) receives response containing XML
```

**Why NOT use CLI args like `--output-fields "agent,status,gaps"`:**
1. Claude Code hook `command` field is a static string -- no per-invocation parameterization
2. Would duplicate the schema (once in every frontmatter, once in registry)
3. `agent_type` in SubagentStop input already identifies the agent
4. Single source of truth remains in `agent-schemas.json`

**Optional debug override:** The `--output-fields` parameter CAN be supported as an optional CLI override for manual testing:

```python
# format-agent-decision.py (pseudocode for backward-compatible upgrade)
import argparse
parser = argparse.ArgumentParser()
parser.add_argument('--output-fields', help='Override: comma-separated field list')
args, _ = parser.parse_known_args()

if args.output_fields:
    expected_fields = args.output_fields.split(',')
else:
    agent_name = input_data.get('agent_type') or os.environ.get('CLAUDE_AGENT_NAME')
    schema = load_schema_registry()
    expected_fields = schema['agent_fields'].get(agent_name, [])
```

**Components affected:**
- MODIFIED: `format-agent-decision.py.hbs` (add schema lookup, field validation, transcript reading)
- Reads: `agent-schemas.json` (from Concern 1)

---

### Concern 3: AGENTS.md.hbs Meta-Agent

**Recommendation: Do NOT create a standalone meta-agent.** The existing command orchestrators (apply.md.hbs, research.md.hbs, proposal.md.hbs) already serve as the "meta" layer. They parse `<agent_result>` XML from subagents and make routing decisions. A separate meta-agent would violate the architectural principle that commands are the orchestration layer and agents are the execution layer.

**What "schema awareness" means for orchestrators:**
The orchestrator commands learn about schema fields through their **natural language instructions** -- the step-by-step markdown body of each command. When apply.md.hbs Step 7 says "Check for `<gaps>` element presence to determine pass/fail," that IS schema awareness. It doesn't need to load the JSON schema file.

**The schema registry (agent-schemas.json) serves the HOOK layer, not the COMMAND layer.** Commands describe parsing in prose. Hooks validate structure in code. This is the correct separation:

```
apply.md.hbs (prose):
  "Parse <agent_result>. If <gaps> present, verification FAILED."

format-agent-decision.py (code):
  if "gaps" in expected_fields and "gaps" not in found_fields:
      log.warning("judo-verifier missing required <gaps> element")
```

**If a scope-check utility IS needed** (e.g., "does this change touch model? backend? frontend?"), it should be a script in Layer 4, not a meta-agent:

```python
# .claude/scripts/scope-check.py (Layer 4: Infrastructure)
# Reads tasks.md, determines which domains are affected
# Returns JSON: {"model": true, "backend": true, "frontend": false, "has_finalize": true}
```

The apply orchestrator can call this via Bash in Step 4 (Parse tasks.md), which already uses inline Python to extract task data.

**Components affected:**
- MODIFIED: `apply.md.hbs` (update XML parsing instructions in Steps 5-10)
- MODIFIED: `research.md.hbs` (use `<domain>` field for researcher completion tracking)
- MODIFIED: `proposal.md.hbs` (use `<proposal>` field for summary display)
- NO NEW meta-agent

---

### Concern 4: Model Tier Propagation

**Current state of model assignments:**

| Agent | Current `model:` | Category |
|-------|------------------|----------|
| judo-model-designer | `inherit` | Developer (needs capability) |
| judo-backend-developer | `inherit` | Developer |
| judo-frontend-developer | `inherit` | Developer |
| judo-e2e-testing | `inherit` | Developer |
| judo-integration-testing | `inherit` | Developer |
| judo-verifier | `sonnet` | Analyst |
| judo-proposal-writer | `sonnet` | Analyst |
| judo-model-researcher | `sonnet` | Researcher |
| judo-backend-researcher | `sonnet` | Researcher |
| judo-frontend-researcher | `sonnet` | Researcher |
| judo-research-summarizer | `sonnet` | Analyst |
| judo-change-backpropagator | `sonnet` | Analyst |
| judo-deployment | `sonnet` | Utility |
| judo-git-manager | `haiku` | Utility |

**The key constraint:** Agent frontmatter `model:` is a static YAML field parsed at session start. It cannot read from settings.json at runtime. Handlebars templates are processed at Maven build time, not at Claude Code runtime.

**Recommended approach: Two-tier propagation.**

**Tier 1 (build-time defaults via Handlebars):**
Agent templates already use `.hbs` extension. The `model:` field can use a Handlebars expression for generation-time configuration:

```yaml
model: {{ agentModelTier 'researcher' }}
```

This requires a new helper in `EsmProjectHelper.java` that reads from a template variable or `generator-parameter.properties`:

```properties
# generator-parameter.properties
agentModel.researcher=sonnet
agentModel.developer=inherit
agentModel.analyst=sonnet
agentModel.utility=haiku
```

**Tier 2 (runtime override via Task tool):**
The apply orchestrator (apply.md.hbs) reads model tier settings from settings.json in Step 3, then passes the `model` field when dispatching agents in Step 5:

```json
// settings.json addition
{
  "agents": {
    "model_tiers": {
      "researcher": "sonnet",
      "developer": "inherit",
      "analyst": "sonnet",
      "utility": "haiku"
    }
  }
}
```

The Task tool accepts a `model` parameter (confirmed via Claude Code docs: `tool_input` for Task includes optional `model` field). The orchestrator can pass this override:

```
Task { prompt: "...", subagent_type: "judo-verifier", model: "sonnet" }
```

The agent frontmatter `model:` serves as the DEFAULT. The orchestrator Task `model:` serves as the RUNTIME OVERRIDE.

**Components affected:**
- MODIFIED: `settings.json.hbs` (add `agents.model_tiers` section)
- MODIFIED: `apply.md.hbs` (read model tiers in Step 3, pass to Task dispatches in Step 5)
- OPTIONALLY MODIFIED: `EsmProjectHelper.java` (add `agentModelTier` helper for build-time defaults)
- OPTIONALLY MODIFIED: Agent `.md.hbs` files (use Handlebars for generation-time defaults)

---

### Concern 5: Orchestrator Schema Awareness

**How commands learn schema definitions for @-path formulation:**

Commands do NOT need to "learn" schemas. The existing patterns already handle this:

1. **@-path injection:** The `inject-change-context.py` hook discovers files on disk and injects `@path` references. This is file-based, not schema-based. No changes needed.

2. **XML parsing in commands:** The orchestrator instructions in apply.md.hbs describe XML fields in natural language prose. The v1.1 change makes these instructions more specific:

**Before (v1.0 apply.md.hbs Step 5):**
```
Parse <agent_result> from the agent response
On SUCCESS: TaskUpdate(taskId: <id>, status: "completed")
```

**After (v1.1 apply.md.hbs Step 5):**
```
Parse <agent_result> from the agent response:
  - Extract <task_id> to match against mapping table
  - Extract <files_modified> for git commit aggregation in Step 9
  - If <build> present and exit_code != 0: treat as failure, include <log_tail> in cascade-fail reason
  - Accumulate all <files_modified> across wave tasks for Step 9 commit
On SUCCESS: TaskUpdate(taskId: mapping[<task_id>], status: "completed")
```

**Step-by-step parsing updates needed in apply.md.hbs:**

| Step | Current Parsing | v1.1 Enhanced Parsing |
|------|----------------|----------------------|
| Step 5 (wave loop) | Generic `<agent_result>` with status | + `<task_id>` for mapping, `<files_modified>` accumulation |
| Step 6 (T-FINALIZE) | Build success/failure from text | + `<build>` element with `exit_code`, `log_tail`, `log_path`; + `<affected_models>` for selective retry |
| Step 7 (verification) | Status pass/fail from text | + `<gaps>` presence/absence for pass/fail decision; + `<verification_results>` for summary counts |
| Step 8 (backpropagation) | Parse new tasks from text | + `<new_tasks>` XML with structured id/agent/blockedBy attributes |
| Step 9 (git commit) | Registry files_touched | + Aggregated `<files_modified>` from all agents; `<commit>` from git-manager |
| Step 10 (summary) | Basic counts | + Structured data from all above for rich summary |

**For research.md.hbs:**
| Step | Current | v1.1 |
|------|---------|------|
| Step 7 (researcher completion) | Parse generic `<agent_result>` | + `<domain>` field tracks which domains completed |
| Step 8 (summarizer) | Only include researchers that ran | + Use `<domains_synthesized>` for completion display |

**Components affected:**
- MODIFIED: `apply.md.hbs` (Steps 5-10 instruction updates)
- MODIFIED: `research.md.hbs` (Steps 7-9 instruction updates)
- MODIFIED: `proposal.md.hbs` (Step 5 summary instruction updates)
- NO new components

---

### Concern 6: E2E Testing Integration

**Where in the apply pipeline judo-e2e-testing fits:**

E2E testing already has a slot. The `judo-e2e-testing` agent is listed as a valid `agent:` assignment in the proposal-writer's documentation (judo-proposal-writer.md.hbs line 130). The wave execution loop (Step 5) dispatches it like any other agent.

**Pipeline position:**

```
Wave 1: T1, T2 (judo-model-designer)          -- model changes
Wave 2: T-FINALIZE (judo-model-designer)       -- validate + build
Wave 3: T3 (judo-backend-developer), T4 (judo-frontend-developer)  -- code
Wave 4: T5 (judo-integration-testing), T6 (judo-e2e-testing)       -- tests
```

**E2E testing requires:**
1. Backend running (`./judo.sh start`)
2. Full build completed (`./judo.sh build`)
3. E2E generation enabled (`generateE2eModule=true` in generator-parameter.properties)

**These prerequisites are satisfied by task dependencies:** E2E tasks `blockedBy` T-FINALIZE (which includes the build step) and all code tasks. The proposal-writer already documents this wiring pattern.

**Current gap:** The judo-e2e-testing agent lacks a SubagentStop hook. All other pipeline agents (researchers, summarizer, proposal-writer, verifier, backpropagator) have one. The e2e-testing agent needs this added to its frontmatter:

```yaml
hooks:
  PostToolUse:
    - matcher: "Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
  SubagentStop:    # NEW: missing from current template
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
```

**v1.1 XML additions for E2E:**
The `<test_results>` and `<failures>` elements give the orchestrator structured test output. Per the design documents, the extended failure attributes (`assertion_type`, `is_flaky`, `retry_count`) would help the backpropagator route fixes, but these are optional enhancements (the core test_results/failures structure is sufficient for Phase 1).

**Backend pre-flight check:** The apply orchestrator should verify backend is running before dispatching E2E tasks. This can be handled by either:
- A check in the apply command's wave dispatch logic (recommended: simple `./judo.sh status` before spawning)
- A new guard hook for judo-e2e-testing (more complex, less necessary)

**Components affected:**
- MODIFIED: `judo-e2e-testing.md.hbs` (add SubagentStop hook + XML output section)
- MODIFIED: `judo-integration-testing.md.hbs` (add SubagentStop hook + XML output section)
- MODIFIED: `format-agent-decision.py.hbs` (add both testing agents to AGENT_ARTIFACTS)
- MODIFIED: `apply.md.hbs` (add E2E-specific parsing in Step 5, optional backend pre-flight)

---

## Component Boundaries Summary

### NEW Components (1 file)

| Component | Layer | Path | Purpose |
|-----------|-------|------|---------|
| Schema Registry | Infrastructure | `.claude/hooks/judospec/schemas/agent-schemas.json.hbs` | Single source of truth for per-agent XML field lists and type definitions |

### MODIFIED Components (22 files)

| Component | Layer | What Changes |
|-----------|-------|-------------|
| `format-agent-decision.py.hbs` | Hook (Decision) | Load schema registry, validate per-agent fields, read agent transcripts |
| `xml-rule.md.hbs` | Infrastructure (Rules) | Document all extension fields alongside core fields |
| `settings.json.hbs` | Infrastructure (Config) | Add `agents.model_tiers` section |
| `fullstack-project.yaml` | Infrastructure (Registry) | Register schema registry file |
| `apply.md.hbs` | Command | Update Steps 5-10 parsing instructions for new XML fields |
| `research.md.hbs` | Command | Use `<domain>` field for researcher completion tracking |
| `proposal.md.hbs` | Command | Use `<proposal>` field for summary display |
| `judo-model-designer.md.hbs` | Agent | Add XML output (task_id, build, affected_models, files_modified) |
| `judo-backend-developer.md.hbs` | Agent | Add XML output (task_id, files_modified) |
| `judo-frontend-developer.md.hbs` | Agent | Add XML output (task_id, files_modified) |
| `judo-verifier.md.hbs` | Agent | Add `<gaps>` and `<verification_results>` to XML |
| `judo-change-backpropagator.md.hbs` | Agent | Add `<new_tasks>` to XML |
| `judo-proposal-writer.md.hbs` | Agent | Add `<proposal>` to XML |
| `judo-model-researcher.md.hbs` | Agent | Add `<domain>model</domain>` to XML |
| `judo-backend-researcher.md.hbs` | Agent | Add `<domain>backend</domain>` to XML |
| `judo-frontend-researcher.md.hbs` | Agent | Add `<domain>frontend</domain>` to XML |
| `judo-research-summarizer.md.hbs` | Agent | Add `<domains_synthesized>` to XML |
| `judo-integration-testing.md.hbs` | Agent | Add SubagentStop hook + XML output (test_results, failures) |
| `judo-e2e-testing.md.hbs` | Agent | Add SubagentStop hook + XML output (test_results, failures) |
| `judo-git-manager.md.hbs` | Agent | Add `<commit>` to XML output |
| `judo-deployment.md.hbs` | Agent | Add `<build>` to XML output |

### UNCHANGED Components

| Component | Why Unchanged |
|-----------|--------------|
| Guard hooks (8 files) | Guards enforce tool access, not XML structure -- orthogonal |
| Validator hooks (5 files) | Validators check markdown output, not XML -- orthogonal |
| `inject-change-context.py` | Context injection is file-based (@paths), not XML-based |
| `track_files.py` | Supplemented by `<files_modified>` XML, not replaced |
| `judospec_registry.py` | SQLite registry unchanged |
| `add-spec.py`, `get_tasks.py` | Scaffolding/task parsing unchanged |

---

## Data Flow: Schema Propagation (Definition to Validation to Consumption)

```
DEFINITION (build time):
  agent-schemas.json.hbs ----[Maven build]----> .claude/hooks/judospec/schemas/agent-schemas.json
                                                  |
                                                  | Contains:
                                                  | - field_definitions: type schema for each XML element
                                                  | - agent_fields: per-agent expected field lists
                                                  |
VALIDATION (runtime, SubagentStop event):         |
  Agent outputs <agent_result> XML to stdout      |
    |                                             |
    v                                             |
  format-agent-decision.py fires                  |
    |                                             |
    +-- reads agent_type from SubagentStop JSON   |
    +-- loads agent-schemas.json <-----------------+
    +-- looks up expected fields for this agent
    +-- reads agent_transcript_path to find agent's XML output
    +-- validates XML: required fields present? types correct?
    +-- if agent didn't output XML: generates fallback from AGENT_ARTIFACTS + field defaults
    +-- prints validated/generated XML to stdout (visible to orchestrator)
    |
CONSUMPTION (runtime, orchestrator parses response):
  Command (apply.md.hbs) receives subagent response
    |
    +-- Step 5: Parses <task_id> for TaskUpdate mapping
    +-- Step 5: Accumulates <files_modified> for Step 9
    +-- Step 6: Reads <build> exit_code for T-FINALIZE pass/fail
    +-- Step 6: Reads <affected_models> for selective retry optimization
    +-- Step 7: Checks <gaps> presence for verification pass/fail
    +-- Step 7: Reads <verification_results> for summary counts
    +-- Step 8: Parses <new_tasks> for fix task creation (TaskCreate + blockedBy)
    +-- Step 9: Aggregates file lists for git commit; reads <commit> from git-manager
    +-- Step 10: Uses all structured fields for completion summary
```

### Model Tier Propagation Flow

```
BUILD TIME:
  settings.json.hbs ---[Maven build]---> .claude/settings.json
    {
      "agents": {
        "model_tiers": {
          "researcher": "sonnet",
          "developer": "inherit",
          "analyst": "sonnet",
          "utility": "haiku"
        }
      }
    }

  Agent frontmatter model: field = build-time default
    (e.g., model: sonnet for researchers, model: inherit for developers)

RUNTIME (apply orchestrator):
  Step 3: Read settings.json via Bash inline Python
    |-- Extract agents.model_tiers
    |
  Step 5: Dispatch agents via Task tool
    |-- For each task, look up agent category in model_tiers
    |-- Pass model override in Task invocation:
    |     Task { prompt: "...", subagent_type: "judo-verifier", model: "sonnet" }
    |
  Agent frontmatter model: = DEFAULT
  Orchestrator Task model: = RUNTIME OVERRIDE (takes precedence)
```

---

## Patterns to Follow

### Pattern 1: Schema-Validated Agent Output

**What:** Every agent outputs `<agent_result>` XML with fields specific to its role. The SubagentStop hook validates against the schema registry before the orchestrator sees the result.

**When:** Every agent completion in the JUDOSPEC pipeline.

**Example (judo-verifier with v1.1 schema):**

```xml
<agent_result>
  <agent>judo-verifier</agent>
  <status>complete</status>
  <artifacts>
    <artifact>verification.md</artifact>
  </artifacts>
  <reason>Verification complete: 3/5 criteria passed, 2 gaps found</reason>
  <verification_results>
    <total>5</total>
    <passed>3</passed>
    <failed>2</failed>
  </verification_results>
  <gaps>
    <gap criterion="Customer entity exists" severity="high">
      GraphQL query returned totalCount: 0. Entity not found in ESM.
    </gap>
  </gaps>
</agent_result>
```

### Pattern 2: Additive Extension (Never Remove Core Fields)

**What:** Extension fields are ALWAYS optional additions to the core `<agent_result>` format defined in xml-rule.md. Core fields (`agent`, `status`, `reason`) are never modified or removed. Orchestrators handle absent extension fields gracefully.

**When:** Adding any new XML element to an agent's output schema.

**Example (graceful handling in apply.md.hbs):**
```
For each agent result:
  - ALWAYS parse: agent, status, reason (required core fields)
  - IF task_id present: use for TaskUpdate mapping
  - IF files_modified present: accumulate for Step 9
  - IF build present: check exit_code for pass/fail
  - IF absent: fall back to convention (AGENT_ARTIFACTS dict)
```

### Pattern 3: Fail-Open Validation in Decision Hook

**What:** `format-agent-decision.py` validates XML structure but NEVER blocks agent completion (exit 2). It always exits 0, logs warnings for missing/invalid fields, and generates best-effort XML.

**When:** Every SubagentStop event for a JUDOSPEC agent.

**Why:** SubagentStop with exit 2 prevents the subagent from stopping, which would force the agent to continue looping -- the wrong behavior for malformed XML. The orchestrator should receive the best available data and make its own decisions.

```python
# format-agent-decision.py validation approach
def validate_agent_output(agent_name, xml_output, schema):
    expected = schema['agent_fields'].get(agent_name, [])
    warnings = []

    for field_name in expected:
        field_def = schema['field_definitions'].get(field_name, {})
        if field_def.get('required') and field_name not in found_fields:
            warnings.append(f"Missing required field: {field_name}")

    if warnings:
        for w in warnings:
            logging.warning(w)

    # Always exit 0, never exit 2
    # Print best-effort XML to stdout
    sys.exit(0)
```

---

## Anti-Patterns to Avoid

### Anti-Pattern 1: Schema Definition in Each Agent Frontmatter

**What:** Defining the expected XML field list inside each agent's frontmatter YAML.
**Why bad:** Duplicates the schema across 14 agents. Changes require updating 14 files. The hook cannot read frontmatter at runtime (it only receives SubagentStop JSON).
**Instead:** Single schema registry file that the hook reads.

### Anti-Pattern 2: Orchestrator Reads Schema Registry

**What:** Having apply.md.hbs read the agent-schemas.json file to understand what XML to expect.
**Why bad:** Commands are orchestrator sandboxes that NEVER read/write directly. Adding file reads violates the architectural boundary.
**Instead:** Orchestrator instructions describe XML fields in natural language prose. Validation happens in the hook layer.

### Anti-Pattern 3: Runtime Model Field in Agent Templates

**What:** Using JavaScript or Handlebars logic inside `.md.hbs` agent files to read settings.json at runtime and set the `model:` field.
**Why bad:** Handlebars templates are processed at Maven build time, not at Claude Code session startup. The `model:` YAML field is static once rendered.
**Instead:** Use the Task tool's `model` parameter from the orchestrator, which CAN vary at runtime.

### Anti-Pattern 4: SubagentStop Blocking (exit 2) for XML Validation

**What:** Making format-agent-decision.py exit with code 2 to block agent completion when XML is malformed.
**Why bad:** SubagentStop exit 2 prevents the subagent from stopping, forcing it to continue indefinitely trying to produce correct XML. This creates infinite loops.
**Instead:** Always exit 0, log warnings, generate fallback XML.

### Anti-Pattern 5: Creating a Meta-Agent for Schema Dispatch

**What:** Creating a new agent (.md.hbs) that reads schemas and dispatches other agents.
**Why bad:** Agents cannot spawn other agents (Claude Code constraint: subagents cannot use Task). Only commands can dispatch agents. A "meta-agent" that needs to dispatch would need to be a command, not an agent.
**Instead:** Enhance existing commands with richer XML parsing instructions.

---

## Build Order (Dependency-Driven)

### Phase 1: Foundation (no dependencies)

| # | Component | Type | Path |
|---|-----------|------|------|
| 1 | Schema Registry | NEW | `.claude/hooks/judospec/schemas/agent-schemas.json.hbs` |
| 2 | XML Rule Documentation | MODIFY | `.claude/rules/xml-rule.md.hbs` |

**Rationale:** The schema registry is the single source of truth that everything else reads. xml-rule.md documents the fields agents must know about. Neither depends on other v1.1 changes.

### Phase 2: Hook Intelligence (depends on Phase 1)

| # | Component | Type | Path |
|---|-----------|------|------|
| 3 | format-agent-decision.py | MODIFY | `.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` |

**Rationale:** The decision hook must be upgraded before agent templates are modified, because the hook needs to handle BOTH old (v1.0 core-only XML) and new (v1.1 extended XML) output gracefully during the transition period. It reads from the schema registry (Phase 1).

**Backward compatibility requirement:** When an agent outputs v1.0 XML (core fields only, no extensions), the hook must validate core fields and skip extension validation.

### Phase 3A: Critical Blocker Agents (depends on Phase 2)

| # | Component | Type | Severity | Reason |
|---|-----------|------|----------|--------|
| 4 | judo-model-designer.md.hbs | MODIFY | CRITICAL | Has ZERO XML output -- wave loop cannot track task completion |
| 5 | judo-verifier.md.hbs | MODIFY | CRITICAL | Missing `<gaps>` -- verification/backpropagation loop broken |

**Rationale:** These are the two critical blockers identified in design.md. The apply pipeline cannot function correctly without them.

### Phase 3B: High-Impact Agents (depends on Phase 2, parallel with 3A)

| # | Component | Type | Impact |
|---|-----------|------|--------|
| 6 | judo-backend-developer.md.hbs | MODIFY | HIGH -- wave loop needs task_id + files_modified |
| 7 | judo-frontend-developer.md.hbs | MODIFY | HIGH -- wave loop needs task_id + files_modified |
| 8 | judo-change-backpropagator.md.hbs | MODIFY | HIGH -- backpropagation needs `<new_tasks>` |

### Phase 3C: Pipeline Agents (depends on Phase 2, parallel with 3A/3B)

| # | Component | Type | Impact |
|---|-----------|------|--------|
| 9 | judo-proposal-writer.md.hbs | MODIFY | LOW -- adds `<proposal>` summary metadata |
| 10 | judo-model-researcher.md.hbs | MODIFY | LOW -- adds `<domain>model</domain>` (one line) |
| 11 | judo-backend-researcher.md.hbs | MODIFY | LOW -- adds `<domain>backend</domain>` |
| 12 | judo-frontend-researcher.md.hbs | MODIFY | LOW -- adds `<domain>frontend</domain>` |
| 13 | judo-research-summarizer.md.hbs | MODIFY | LOW -- adds `<domains_synthesized>` |
| 14 | judo-git-manager.md.hbs | MODIFY | LOW -- adds `<commit>` |
| 15 | judo-deployment.md.hbs | MODIFY | LOW -- adds `<build>` |

### Phase 3D: Testing Agents (depends on Phase 2, parallel with 3A/3B/3C)

| # | Component | Type | Notes |
|---|-----------|------|-------|
| 16 | judo-integration-testing.md.hbs | MODIFY | Add SubagentStop hook + test_results/failures XML |
| 17 | judo-e2e-testing.md.hbs | MODIFY | Add SubagentStop hook + test_results/failures XML |

### Phase 4: Orchestrator Updates (depends on ALL Phase 3)

| # | Component | Type | Notes |
|---|-----------|------|-------|
| 18 | apply.md.hbs | MODIFY | Update Steps 5-10 for structured XML parsing |
| 19 | research.md.hbs | MODIFY | Use `<domain>` for completion tracking |
| 20 | proposal.md.hbs | MODIFY | Use `<proposal>` for summary display |

**Rationale:** Commands must be updated AFTER agents, because command instructions reference the new XML fields. If commands are updated before agents, the orchestrator would expect fields agents don't yet produce.

### Phase 5: Configuration (depends on Phase 4)

| # | Component | Type | Notes |
|---|-----------|------|-------|
| 21 | settings.json.hbs | MODIFY | Add `agents.model_tiers` |
| 22 | fullstack-project.yaml | MODIFY | Register schema registry file |

### Dependency Graph

```
Phase 1: Schema Registry + xml-rule.md
    |
    v
Phase 2: format-agent-decision.py (schema-aware)
    |
    +-------+--------+--------+
    |       |        |        |
    v       v        v        v
Phase 3A  3B       3C       3D
Critical  High     Pipeline  Testing
(2)       (3)      (7)       (2)
    |       |        |        |
    +-------+--------+--------+
    |
    v
Phase 4: Orchestrator Commands (3)
    |
    v
Phase 5: Configuration (2)
```

**Total: 1 NEW + 21 MODIFIED = 22 files**

---

## Scalability Considerations

| Concern | At 14 agents (current) | At 25 agents | At 50 agents |
|---------|------------------------|--------------|--------------|
| Schema registry size | ~80 lines JSON | ~130 lines | ~300 lines -- still single file |
| Hook validation | Load schema + validate ~7 fields per agent | Same pattern | May benefit from caching loaded schema |
| Orchestrator parsing | Inline instructions in command MD | Same pattern | May need extracted inline Python helpers |
| Model tier config | 4 categories | Same 4 categories | May need per-agent override table |

The architecture scales well because:
1. Schema registry is declarative (add entries for new agents)
2. Hook validation is generic (one hook serves all agents via lookup)
3. Orchestrator parsing is instruction-based (update prose, not code)
4. Model tiers use categories, not per-agent lists

---

## Sources

- [Claude Code subagent documentation](https://code.claude.com/docs/en/sub-agents) -- frontmatter fields, model options, Task tool parameters
- [Claude Code hooks reference](https://code.claude.com/docs/en/hooks) -- SubagentStop input schema (`agent_type`, `agent_id`, `agent_transcript_path`), exit codes, JSON output format
- Direct examination of 14 agent templates in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/`
- Direct examination of commands in `.claude/commands/judospec/` (apply, research, proposal)
- Direct examination of hooks in `.claude/hooks/judospec/` (format-agent-decision.py, inject-change-context.py)
- Design documents: `openspec/changes/xml-schema-additions/design.md` (master schema catalog)
- Per-agent design analyses: `openspec/changes/xml-schema-additions/judo-*-design.md` (14 documents)
- `fullstack-project.yaml` template registry for registration patterns
- `settings.json.hbs` for configuration structure
