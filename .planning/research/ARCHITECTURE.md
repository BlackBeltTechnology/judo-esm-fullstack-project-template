# Architecture: Blueprint Catalog Integration into JUDOSPEC Pipeline

**Domain:** JUDOSPEC v2.0 -- Domain Intelligence (Blueprint Catalog Access + Proposal Enrichment)
**Researched:** 2026-03-05
**Confidence:** HIGH (based on direct examination of judo-blueprint repo structure, existing JUDOSPEC components, and all integration points)

## Executive Summary

The v2.0 milestone wires the judo-blueprint catalog (300 entries across model-blueprints, best-practices/model, best-practices/backend, best-practices/frontend) into the existing JUDOSPEC proposal pipeline. The integration follows a **clone-query-embed** data flow: a new `ensure_blueprint_catalog.py` script clones/updates the judo-blueprint repo into `.claude/judo-blueprint/`, a shipped `query_catalog.py` script provides list/get access to catalog entries, and the `judo-proposal-writer` agent uses these tools during proposal creation to match change requirements against catalog patterns and embed relevant blueprints directly into proposal.md and tasks.md.

The key architectural insight is that **no new agents or commands are needed**. The entire integration happens through three modifications: (1) a new infrastructure script for catalog access, (2) proposal-writer agent template extended with catalog querying instructions and Bash tool access, and (3) model-designer task descriptions enriched with blueprint creation mutations. The 4-layer architecture (Command > Agent > Hook > Infrastructure) is preserved. The proposal command gains a catalog-availability check step. The apply command is unchanged -- it already dispatches tasks from tasks.md regardless of whether they contain blueprint content.

The build order is dependency-driven: catalog infrastructure first (clone script + query script), then proposal-writer extension (depends on both scripts being available), then downstream enrichment patterns (model-designer mutations, developer best-practice references). This mirrors the data flow and ensures each layer can be tested independently.

---

## Current Architecture (v1.2 Baseline)

```
Layer 1: COMMANDS (orchestrator sandboxes)
   research.md.hbs, proposal.md.hbs, apply.md.hbs, discuss.md.hbs, ...
   - Delegate via Task tool, never read/write directly
   - Parse <agent_result> XML from subagent responses
   - Use TaskCreate/TaskUpdate for dependency-driven execution

Layer 2: AGENTS (domain specialists)
   19 agents: 3 domain researchers, 1 web researcher, summarizer,
   model-designer, backend-developer, frontend-developer,
   external-developer, integration-testing, e2e-testing,
   proposal-writer, verifier, backpropagator, git-manager,
   archiver, summarizer (archive)
   - Output <agent_result> XML validated by SubagentStop hook
   - Constrained by guards (fail-closed) and validators (fail-open)

Layer 3: HOOKS (behavioral enforcement)
   Guards (PreToolUse, exit 2): command_file_guard, model_designer_guard,
     proposal_writer_guard, external_developer_guard, ...
   Validators (PostToolUse, exit 0): proposal_writer_validator, ...
   Decisions (SubagentStop): format_agent_decision.py --output-fields
   Context (PreToolUse): context_files.py (@ reference injection)
   Registry: track_files.py, register_change.py

Layer 4: INFRASTRUCTURE (shared services)
   Scripts: judospec_registry.py, template_manager.py, context_files.py,
     research_delta.py, parse_tasks.py, resolve_tier.py, ...
   Rules: xml-rule.md, task-protocol.md, templating-rule.md
   Config: settings.json
   Registry: fullstack-project.yaml
```

**v2.0 does NOT change this topology.** Every new component fits into an existing layer.

---

## Integration Points

### Integration Point 1: Catalog Clone/Update (Infrastructure Layer)

**What:** A new script `ensure_blueprint_catalog.py` clones or pulls the judo-blueprint repository to `.claude/judo-blueprint/` in the consumer project. This directory is gitignored and persistent across sessions.

**Where it fits:** Layer 4 (Infrastructure Scripts), alongside `judospec_registry.py` and `template_manager.py`.

**Who calls it:** The proposal command orchestrator (proposal.md.hbs) calls it in a new step before dispatching the proposal-writer. The research command may optionally call it to make catalog available during research.

**Data flow:**
```
proposal.md.hbs (Step 2.5: Ensure catalog)
  |
  v
Bash: python3 .claude/scripts/ensure_blueprint_catalog.py
  |-- Check: does .claude/judo-blueprint/ exist?
  |-- If missing: git clone --depth 1 git@github.com:BlackBeltTechnology/judo-blueprint.git .claude/judo-blueprint/
  |-- If exists: git -C .claude/judo-blueprint/ pull --ff-only (best-effort, non-blocking on failure)
  |-- stdout: JSON { "status": "ready"|"cloned"|"error", "path": ".claude/judo-blueprint/", "entry_count": N }
  |
  v
Orchestrator stores CATALOG_AVAILABLE=true/false
  |-- If error: warn user, proceed without catalog (graceful degradation)
  |-- If ready: pass catalog path to proposal-writer prompt
```

**Why this approach:**
- Single script, not a command -- no new orchestrator needed
- Persistent clone avoids repeated SSH auth on every `/judospec:proposal` run
- `--depth 1` keeps clone fast (catalog is ~300 files, no deep history needed)
- Pull is best-effort -- stale catalog is better than no catalog
- JSON output follows established script output patterns (template_manager.py, research_delta.py)

### Integration Point 2: Catalog Query Script (Infrastructure Layer)

**What:** A `query_catalog.py` script shipped as a template into the consumer project. Provides `list` and `get` subcommands with `--base-dir`, `--type`, `--domain`, `--category` flags. The script is a near-copy of the one in judo-blueprint repo, adapted for consumer-side use with a `--base-dir` flag pointing to `.claude/judo-blueprint/`.

**Where it fits:** Layer 4 (Infrastructure Scripts), registered in fullstack-project.yaml.

**Who calls it:** The proposal-writer agent calls it via Bash during proposal creation (list-then-get workflow). Potentially called by researchers during research phase.

**Data flow:**
```
judo-proposal-writer (via Bash tool)
  |
  v
python3 .claude/scripts/query_catalog.py list --base-dir .claude/judo-blueprint/ --type blueprint
  |-- Scans model-blueprints/ directory
  |-- Parses YAML frontmatter from each .md file
  |-- stdout: compact listing (id, title, usage_count)
  |
  v
Proposal-writer selects relevant IDs based on change requirements
  |
  v
python3 .claude/scripts/query_catalog.py get audit-log-entity active-inactive-status-enum --base-dir .claude/judo-blueprint/
  |-- Reads full content of specified files
  |-- stdout: full markdown content with frontmatter
  |
  v
Proposal-writer embeds creation mutations into model-designer task descriptions
Proposal-writer embeds best-practice references into developer task descriptions
```

**Why shipped as template (not read from clone):**
- The query script is a stable interface -- its API doesn't change with catalog content updates
- Shipping as template means it's available even if clone fails
- Template version is tested with `mvn clean install` as part of the build cycle
- The clone provides the data; the template provides the access logic

### Integration Point 3: Proposal-Writer Extension (Agent Layer)

**What:** The `judo-proposal-writer.md.hbs` agent gains catalog querying capability. It receives the catalog path in its dispatch prompt, lists relevant entries, fetches matching blueprints/practices, and embeds their content directly into proposal.md and tasks.md.

**What changes in the agent:**
1. **Tool addition:** Add `Bash` to `tools:` list (currently: Read, Write, Grep, Glob, AskUserQuestion). Bash is needed to invoke `query_catalog.py`.
2. **Guard update:** The `proposal_writer_guard.py` must allow Bash execution of `query_catalog.py` specifically (whitelist pattern).
3. **New instructions section:** `## Blueprint Catalog Integration` describing the list-then-get workflow.
4. **Enriched task output:** Model-designer tasks include `## Blueprint Reference` with creation mutations. Developer tasks include `## Best Practices` with relevant patterns.

**Data flow through proposal-writer:**

```
Orchestrator dispatches judo-proposal-writer with prompt:
  "...
   Blueprint catalog available: .claude/judo-blueprint/
   ..."
  |
  v
Proposal-writer reads research artifacts (existing flow)
  |
  v
NEW: Catalog query phase
  |-- Bash: python3 .claude/scripts/query_catalog.py list --base-dir .claude/judo-blueprint/ --type blueprint
  |-- Analyze: which blueprints match entities/patterns in the change?
  |-- Bash: python3 .claude/scripts/query_catalog.py get <matched-ids> --base-dir .claude/judo-blueprint/
  |-- Bash: python3 .claude/scripts/query_catalog.py list --base-dir .claude/judo-blueprint/ --type best-practice --domain model
  |-- Bash: python3 .claude/scripts/query_catalog.py list --base-dir .claude/judo-blueprint/ --type best-practice --domain backend
  |-- Bash: python3 .claude/scripts/query_catalog.py list --base-dir .claude/judo-blueprint/ --type best-practice --domain frontend
  |-- Analyze: which best practices are relevant to this change?
  |-- Bash: python3 .claude/scripts/query_catalog.py get <matched-practice-ids> --base-dir .claude/judo-blueprint/
  |
  v
Write enriched proposal.md (existing flow + blueprint references)
Write enriched tasks.md (existing flow + mutations/practices in task descriptions)
```

**Why Bash instead of Read for catalog access:**
- `query_catalog.py list` returns compact output (id + title + score) -- much cheaper than reading 300 files via Read tool
- `query_catalog.py get` returns only relevant entries -- selective rather than exhaustive
- The list-then-get pattern minimizes context window usage
- Read would require the agent to know catalog directory structure; query_catalog.py abstracts it

### Integration Point 4: Proposal Command Extension (Command Layer)

**What:** The `proposal.md.hbs` command gains a catalog-availability step between research validation and proposal-writer dispatch.

**Where:** New Step 2.5 between current Step 2 (Validate Research) and Step 3b (Detect Revise Mode).

**What changes:**
```
### Step 2.5: Ensure Blueprint Catalog

Check if the blueprint catalog is available:

\```bash
CATALOG_STATUS=$(python3 .claude/scripts/ensure_blueprint_catalog.py)
\```

Parse JSON output:
- If "status": "ready" or "cloned": CATALOG_AVAILABLE=true, CATALOG_PATH from output
- If "status": "error": CATALOG_AVAILABLE=false, log warning, proceed without catalog

Include catalog availability in proposal-writer dispatch prompt (Step 4):
- If CATALOG_AVAILABLE: add "Blueprint catalog available: <CATALOG_PATH>" to Task prompt
- If not available: add "Blueprint catalog unavailable -- proceed without catalog enrichment"
```

**Why a command step (not an agent concern):**
- Clone/pull is a side effect (network I/O, filesystem mutation) -- commands own side effects
- Graceful degradation (proceed without catalog) is an orchestration decision
- The proposal-writer should not be responsible for infrastructure provisioning

### Integration Point 5: Context Files Extension (Hook Layer)

**What:** The `context_files.py` AGENT_CONTEXT mapping for `judo-proposal-writer` gains an entry for the catalog directory, enabling future @ reference injection if needed.

**Current mapping:**
```python
"judo-proposal-writer": [
    "description.md",
    "research.md",
    "research/model.md",
    "research/backend.md",
    "research/frontend.md",
    "design.md",
],
```

**Assessment:** No change needed for v2.0. The proposal-writer accesses the catalog via Bash (query_catalog.py), not via @ file references. The catalog lives in `.claude/judo-blueprint/`, which is outside the `judospec/changes/<id>/` directory that context_files.py manages. Adding catalog @ references would inject 300 files -- exactly what the list-then-get pattern avoids.

**If future phases need catalog context injection** (e.g., researcher agents), a separate mechanism would be warranted -- perhaps an `--include-catalog` flag on query_catalog.py that dumps relevant entries based on domain.

### Integration Point 6: Guard Update for Proposal-Writer (Hook Layer)

**What:** The `proposal_writer_guard.py` currently restricts the proposal-writer's file access. With the addition of Bash to the tool list, the guard must allow `python3 .claude/scripts/query_catalog.py` invocations while blocking other Bash usage.

**Approach:** Add Bash whitelist entries to `proposal_writer_guard.py` following the pattern established by `external_developer_guard.py` (14-command whitelist + blocklist). For the proposal-writer, the whitelist is narrow:

```python
# Allowed Bash commands for proposal-writer
BASH_WHITELIST = [
    r"python3\s+.*query_catalog\.py",           # Catalog queries
    r"python3\s+.*ensure_blueprint_catalog\.py", # Catalog availability (if agent calls it)
]
```

**Why not rely on the existing guard:**
- The current `proposal_writer_guard.py` does not handle Bash at all (matcher is `Read|Write|Grep`)
- Adding Bash to the tool list without a guard update would give the proposal-writer unrestricted shell access
- Fail-closed principle: new capabilities must be explicitly whitelisted

---

## New vs Modified Components

### NEW Components (2 files + 1 YAML registration)

| Component | Layer | Template Path | Consumer Path | Purpose |
|-----------|-------|---------------|---------------|---------|
| `ensure_blueprint_catalog.py` | Infrastructure | `.claude/scripts/ensure_blueprint_catalog.py.hbs` | `.claude/scripts/ensure_blueprint_catalog.py` | Clone/update judo-blueprint to `.claude/judo-blueprint/` |
| `query_catalog.py` | Infrastructure | `.claude/scripts/query_catalog.py.hbs` | `.claude/scripts/query_catalog.py` | List/get catalog entries with `--base-dir` flag |

### MODIFIED Components (3 files)

| Component | Layer | Template Path | What Changes |
|-----------|-------|---------------|-------------|
| `judo-proposal-writer.md.hbs` | Agent | `.claude/agents/judo-proposal-writer.md.hbs` | Add Bash to tools, add `## Blueprint Catalog Integration` section, enrich task output format with blueprint/practice references |
| `proposal.md.hbs` | Command | `.claude/commands/judospec/proposal.md.hbs` | Add Step 2.5 (ensure catalog), pass catalog path to proposal-writer dispatch |
| `proposal_writer_guard.py` | Hook (Guard) | `.claude/hooks/judospec/guards/proposal_writer_guard.py` | Add Bash matcher, whitelist `query_catalog.py` invocations |

### REGISTRATION (1 file modified)

| Component | What Changes |
|-----------|-------------|
| `fullstack-project.yaml` | Register `ensure_blueprint_catalog.py.hbs` and `query_catalog.py.hbs` with `conditionExpression: "#shouldGenerateAgentCli()"` |

### UNCHANGED Components

| Component | Why Unchanged |
|-----------|--------------|
| `apply.md.hbs` | Already dispatches tasks from tasks.md regardless of content -- enriched tasks flow through without changes |
| `research.md.hbs` | Research pipeline is independent; catalog access during research is a future enhancement |
| `discuss.md.hbs` | Discuss operates on proposal.md GAP markers -- enriched content is transparent |
| All developer agents | Receive enriched task descriptions via tasks.md -- no agent changes needed to consume blueprint content |
| `context_files.py` | Catalog accessed via Bash, not @ references |
| `format_agent_decision.py` | No new XML fields -- proposal-writer `--output-fields` unchanged |
| `template_manager.py` | No new MANIFEST entries needed for catalog files |
| All guard hooks (except proposal_writer_guard) | Orthogonal to catalog access |
| `judospec_registry.py` | No schema changes |

---

## Data Flow: Clone -> Query -> Embed -> Task Output

### End-to-End Flow

```
USER: /judospec:proposal my-change
  |
  v
proposal.md.hbs (Command Layer)
  |
  |-- Step 1: Resolve change ID
  |-- Step 2: Validate research artifacts exist
  |
  |-- Step 2.5 [NEW]: Ensure blueprint catalog
  |     |
  |     v
  |   Bash: python3 .claude/scripts/ensure_blueprint_catalog.py
  |     |-- git clone/pull judo-blueprint to .claude/judo-blueprint/
  |     |-- stdout: { "status": "ready", "path": "...", "entry_count": 300 }
  |     |
  |   Store: CATALOG_AVAILABLE=true, CATALOG_PATH=".claude/judo-blueprint/"
  |
  |-- Step 3b: Detect mode (create/revise)
  |-- Step 3c: Scaffold (create mode only)
  |
  |-- Step 4: Dispatch judo-proposal-writer
  |     |
  |     v
  |   Task prompt includes:
  |     - @research.md, @research/model.md, @research/backend.md, @research/frontend.md (existing)
  |     - "Blueprint catalog available: .claude/judo-blueprint/" [NEW]
  |
  v
judo-proposal-writer (Agent Layer)
  |
  |-- Phase 1: Read research artifacts (existing)
  |
  |-- Phase 2 [NEW]: Catalog query
  |     |
  |     |-- Bash: query_catalog.py list --type blueprint --base-dir ...
  |     |     stdout: id=audit-log-entity, title="Audit Log Entity", usage=1
  |     |             id=active-inactive-status-enum, title="...", usage=5
  |     |             ... (78 blueprints)
  |     |
  |     |-- MATCH: Compare blueprint titles against entities in research
  |     |   Example: Research mentions "AuditLog entity" -> matches "audit-log-entity"
  |     |
  |     |-- Bash: query_catalog.py get audit-log-entity --base-dir ...
  |     |     stdout: Full blueprint with detection queries + creation mutations
  |     |
  |     |-- Bash: query_catalog.py list --type best-practice --domain model --base-dir ...
  |     |     stdout: id=audit-event-entity, title="...", score=110
  |     |             id=collection-lower-bound-zero, title="...", score=85
  |     |             ... (71 model practices)
  |     |
  |     |-- MATCH: Compare practice titles against patterns in research
  |     |
  |     |-- Bash: query_catalog.py get <matched-practice-ids> --base-dir ...
  |     |     stdout: Full practice content with structure/examples
  |     |
  |     |-- Repeat for --domain backend (74 practices) and --domain frontend (77 practices)
  |
  |-- Phase 3: Write enriched proposal.md
  |     |-- Existing sections (Approach, Model Requirements, Acceptance Criteria)
  |     |-- NEW: ## Blueprint References section listing matched blueprints
  |     |-- NEW: ## Applicable Best Practices section listing matched practices
  |
  |-- Phase 4: Write enriched tasks.md
  |     |
  |     |-- Model tasks include:
  |     |   ```yaml
  |     |   - id: T1
  |     |     subject: "Create AuditLog entity with timestamp and action type"
  |     |     agent: judo-model-designer
  |     |     blockedBy: []
  |     |     blueprint: audit-log-entity          # NEW field
  |     |     mutations: |                          # NEW field
  |     |       mutation { create(input: { entityType: { ... } }) { success fqn } }
  |     |       mutation { create(input: { dataMember: { ... } }) { success fqn } }
  |     |   ```
  |     |
  |     |-- Developer tasks include:
  |     |   ```yaml
  |     |   - id: T3
  |     |     subject: "Implement audit event creation interceptors"
  |     |     agent: judo-backend-developer
  |     |     blockedBy: [T-VERIFY-MODEL]
  |     |     practices: [audit-event-trail, custom-operation-osgi-component]  # NEW field
  |     |   ```
  |
  |-- Phase 5: Return <agent_result> XML (unchanged format)
  |
  v
proposal.md.hbs (Command Layer)
  |-- Step 5: Display completion summary (existing, no changes)
```

### Graceful Degradation Flow

```
Catalog unavailable (clone fails, repo unreachable):
  |
  proposal.md.hbs Step 2.5:
  |-- ensure_blueprint_catalog.py returns { "status": "error", "reason": "SSH auth failed" }
  |-- CATALOG_AVAILABLE=false
  |
  proposal.md.hbs Step 4:
  |-- Task prompt includes: "Blueprint catalog unavailable -- proceed without catalog enrichment"
  |
  judo-proposal-writer:
  |-- Skips Phase 2 (catalog query)
  |-- Produces standard proposal.md and tasks.md (no blueprint/practice fields)
  |-- Pipeline continues normally (identical to v1.2 behavior)
```

---

## Patterns to Follow

### Pattern 1: List-Then-Get Catalog Access

**What:** Always list catalog entries first (compact: id + title + score), select relevant IDs, then get full content for only those IDs. Never read the entire catalog.

**When:** Any agent or script accessing the blueprint catalog.

**Why:** The catalog has 300 entries totaling ~600KB. Loading everything into context wastes tokens. The list output is compact (~30KB for all entries) and enables intelligent selection before full content retrieval.

**Example:**
```bash
# Step 1: List (compact, ~30KB)
python3 .claude/scripts/query_catalog.py list --type blueprint --base-dir .claude/judo-blueprint/

# Step 2: Select relevant IDs based on research context
# (agent reasoning, not script logic)

# Step 3: Get (full content, only selected entries)
python3 .claude/scripts/query_catalog.py get audit-log-entity notification-entity --base-dir .claude/judo-blueprint/
```

### Pattern 2: Infrastructure Script with JSON Output

**What:** New scripts return JSON to stdout with a `status` field. Orchestrators parse the JSON and branch on status. Follows `template_manager.py` and `research_delta.py` patterns.

**When:** Adding any new infrastructure script that orchestrators call.

**Example:**
```python
# ensure_blueprint_catalog.py output contract
import json
result = {
    "status": "ready",        # "ready" | "cloned" | "updated" | "error"
    "path": ".claude/judo-blueprint/",
    "entry_count": 300,
    "reason": ""               # populated on error
}
print(json.dumps(result))
```

### Pattern 3: Agent Tool Extension with Guard Whitelist

**What:** When adding a new tool to an agent, the guard hook must be updated to whitelist the specific commands that tool is allowed to run. Never add a tool without updating the guard.

**When:** Any agent tool list change.

**Example (proposal-writer gaining Bash):**
1. Add `Bash` to `tools:` in frontmatter
2. Add `matcher: "Bash"` to guard hook in frontmatter
3. Update `proposal_writer_guard.py` with Bash whitelist
4. Test: verify Bash commands outside whitelist are blocked

### Pattern 4: Enriched Task Fields (Additive, Optional)

**What:** New fields in tasks.md YAML (`blueprint`, `mutations`, `practices`) are optional -- the apply command and developer agents process them if present, ignore if absent. This ensures backward compatibility with existing proposals.

**When:** Adding domain knowledge to task descriptions.

**Why:** Existing proposals (pre-v2.0) have no blueprint fields. The apply command's wave execution dispatches tasks based on `id`, `agent`, `blockedBy` -- it passes the full task `subject` and description to agents. Adding optional fields to YAML is transparent to the dispatcher.

---

## Anti-Patterns to Avoid

### Anti-Pattern 1: Catalog Access via @ References

**What:** Adding `.claude/judo-blueprint/` entries to context_files.py so catalog files get injected via @ references.
**Why bad:** Injects 300 files into agent context, exhausting context window. The list-then-get pattern exists specifically to avoid this.
**Instead:** Use `query_catalog.py` via Bash for selective access.

### Anti-Pattern 2: New Agent for Catalog Queries

**What:** Creating a `judo-catalog-researcher` agent that queries the catalog and passes results to the proposal-writer.
**Why bad:** Agents cannot communicate directly (orchestrator sandbox principle). Adding an intermediate agent doubles the dispatch overhead and complicates the data flow for marginal benefit.
**Instead:** Give the proposal-writer Bash access to query_catalog.py directly.

### Anti-Pattern 3: Embedding Full Catalog in Proposal-Writer Prompt

**What:** Having the orchestrator read the entire catalog and paste it into the proposal-writer's Task prompt.
**Why bad:** 300 entries at ~2KB each = ~600KB. Exceeds reasonable prompt size. Most entries are irrelevant to any given change.
**Instead:** Pass only the catalog path. The agent queries selectively.

### Anti-Pattern 4: Cloning Blueprint Repo Inside Agent Execution

**What:** Having the proposal-writer clone judo-blueprint via Bash during its execution.
**Why bad:** Clone is a side effect that belongs in the orchestrator layer. Clone failures should be handled by the command (graceful degradation), not by the agent (which would error out).
**Instead:** Command ensures catalog availability; agent assumes it's present.

### Anti-Pattern 5: Modifying Apply Command for Blueprint Awareness

**What:** Adding blueprint-specific logic to apply.md.hbs (e.g., "if task has mutations field, pass mutations to model-designer").
**Why bad:** Apply already passes full task descriptions to agents. Enriched descriptions flow through naturally. Adding apply-side logic couples the apply command to proposal format changes.
**Instead:** Enrichment happens at proposal time. Apply is transparent.

---

## Component Boundaries

| Component | Responsibility | Communicates With |
|-----------|---------------|-------------------|
| `ensure_blueprint_catalog.py` | Clone/update judo-blueprint repo, report status | Called by proposal.md.hbs; reads/writes `.claude/judo-blueprint/` |
| `query_catalog.py` | List/get catalog entries with filtering | Called by judo-proposal-writer (Bash); reads `.claude/judo-blueprint/` |
| `judo-proposal-writer.md.hbs` (modified) | Query catalog, embed blueprints/practices into proposals | Calls query_catalog.py via Bash; writes proposal.md, tasks.md |
| `proposal.md.hbs` (modified) | Ensure catalog availability before dispatch | Calls ensure_blueprint_catalog.py; passes catalog path to proposal-writer |
| `proposal_writer_guard.py` (modified) | Whitelist Bash commands for catalog access | Reads Bash command from PreToolUse input; allows/blocks |
| `fullstack-project.yaml` (modified) | Register new template files | Read by Maven build; generates consumer project files |

---

## Build Order (Dependency-Driven)

### Phase A: Catalog Infrastructure (no dependencies)

| # | Component | Type | Path | Rationale |
|---|-----------|------|------|-----------|
| 1 | `ensure_blueprint_catalog.py.hbs` | NEW | `.claude/scripts/` | Must exist before any catalog access |
| 2 | `query_catalog.py.hbs` | NEW | `.claude/scripts/` | Must exist before proposal-writer can query |
| 3 | `fullstack-project.yaml` | MODIFY | Root | Register both new scripts |

**Test checkpoint:** Build with `mvn clean install`. Verify scripts appear in consumer project. Run `ensure_blueprint_catalog.py` manually to confirm clone. Run `query_catalog.py list` to confirm catalog access.

### Phase B: Proposal-Writer Extension (depends on Phase A)

| # | Component | Type | Path | Rationale |
|---|-----------|------|------|-----------|
| 4 | `judo-proposal-writer.md.hbs` | MODIFY | `.claude/agents/` | Add Bash tool, catalog query instructions, enriched task format |
| 5 | `proposal_writer_guard.py` | MODIFY | `.claude/hooks/judospec/guards/` | Whitelist query_catalog.py for Bash |

**Test checkpoint:** Deploy to consumer project. Run `/judospec:proposal` on a change with research. Verify proposal-writer queries catalog and produces enriched output. Verify non-whitelisted Bash commands are blocked by guard.

### Phase C: Proposal Command Integration (depends on Phase B)

| # | Component | Type | Path | Rationale |
|---|-----------|------|------|-----------|
| 6 | `proposal.md.hbs` | MODIFY | `.claude/commands/judospec/` | Add Step 2.5 (ensure catalog), pass path to dispatch |

**Test checkpoint:** Run `/judospec:proposal` end-to-end. Verify catalog is cloned on first run, pulled on subsequent runs. Verify graceful degradation when catalog unavailable.

### Dependency Graph

```
Phase A: Catalog Infrastructure
  |-- ensure_blueprint_catalog.py (NEW)
  |-- query_catalog.py (NEW)
  |-- fullstack-project.yaml (register)
  |
  v
Phase B: Proposal-Writer Extension
  |-- judo-proposal-writer.md.hbs (add Bash + catalog instructions)
  |-- proposal_writer_guard.py (Bash whitelist)
  |
  v
Phase C: Proposal Command Integration
  |-- proposal.md.hbs (Step 2.5 + dispatch enrichment)
```

**Total: 2 NEW + 4 MODIFIED = 6 files**

---

## Enrichment Content Strategy

### Model Blueprint Embedding

When the proposal-writer finds a matching blueprint (e.g., "audit-log-entity" matches the change's need for audit logging):

**In proposal.md:**
```markdown
## Blueprint References

### AuditLog Entity (audit-log-entity)
Based on the `audit-log-entity` blueprint (usage: 1 project), this entity follows the
immutable audit record pattern with non-CRUD flags and denormalized user fields.
Detection query and creation mutations are included in model task T1.
```

**In tasks.md:**
```yaml
- id: T1
  subject: "Create AuditLog entity with timestamp, actionType, and user relation"
  agent: judo-model-designer
  blockedBy: []
  blueprint: audit-log-entity
  mutations: |
    mutation { create(input: { entityType: {
      container: "{{NAMESPACE}}", name: "AuditLog",
      createable: false, updateable: false, deleteable: false
    } }) { success fqn } }
    mutation { create(input: { dataMember: {
      container: "{{NAMESPACE}}::AuditLog", name: "timestamp"
    } }) { success fqn } }
    ...
```

The model-designer receives these mutations in its task context and uses them as the starting point for CLI execution, substituting `{{NAMESPACE}}` with the project's actual namespace.

### Best Practice Embedding

When the proposal-writer finds matching best practices:

**In proposal.md:**
```markdown
## Applicable Best Practices

### Backend
- **audit-event-trail** (score: 110, 7 projects): Immutable event entity for state tracking
- **custom-operation-osgi-component** (score: 85, 5 projects): OSGi service registration pattern

### Model
- **collection-lower-bound-zero** (score: 90, 6 projects): Always use lower=0 for collection relations
```

**In tasks.md (task description):**
```yaml
- id: T3
  subject: "Implement audit event creation in order interceptors"
  agent: judo-backend-developer
  blockedBy: [T-VERIFY-MODEL]
  practices: [audit-event-trail, custom-operation-osgi-component]
```

The developer agent receives these practice IDs in its task context. Since developers already have skills (`judo-backend-docs`, `judo-model-docs`) with comprehensive implementation guidance, the practice references serve as naming/pattern hints rather than full implementation guides.

---

## Scalability Considerations

| Concern | At 300 entries (current) | At 500 entries | At 1000 entries |
|---------|--------------------------|----------------|-----------------|
| Clone time | ~2s (shallow, SSH) | ~3s | ~5s (still shallow) |
| List query | ~1s (scan + frontmatter parse) | ~2s | ~3s -- may benefit from index caching |
| Get query | ~0.1s per entry | Same | Same |
| Proposal-writer context | ~50KB for matched entries | Same (selective) | Same (selective) |
| Catalog freshness | Pull on each proposal run | Same | Consider TTL-based freshness check |

The architecture scales well because:
1. List-then-get prevents full catalog loading regardless of size
2. Shallow clone scales linearly with file count, not history depth
3. Pull is incremental (only new commits)
4. Selection is agent-driven (intelligence scales with model capability, not data size)

---

## Sources

- **judo-blueprint repository** -- direct examination of `README.md`, `model-blueprints/`, `best-practices/`, `.claude/scripts/query-catalog.py` at `/home/botond/judo-blueprint/`
- **Existing JUDOSPEC components** -- direct examination of:
  - `judo-proposal-writer.md.hbs` (agent template, 509 lines)
  - `proposal.md.hbs` (command template, 302 lines)
  - `context_files.py.hbs` (hook script, 233 lines)
  - `external_developer_guard.py` pattern (Bash whitelist approach)
  - `fullstack-project.yaml` (template registration patterns)
- **Blueprint catalog structure** -- YAML frontmatter with `id`, `title`, `usage_count`, `score`, `domain`, `category` fields
- **Model blueprint format** -- `## Description`, `## Detection Query`, `## Creation Mutations` (GraphQL), `## Examples`
- **Best practice format** -- `## Description`, `## Structure`, `## Examples` with scored rankings
- **CONVENTIONS.md** -- mutation ordering rules, placeholder conventions (`{{NAMESPACE}}`, `{{ENTITY_NAME}}`)
- **PROJECT.md** -- v2.0 milestone definition, constraints, key decisions
