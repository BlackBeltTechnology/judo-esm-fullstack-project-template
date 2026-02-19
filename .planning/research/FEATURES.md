# Feature Landscape: v1.1 XML Schema Additions & Agent Intelligence

**Domain:** Structured agent intelligence layer for JUDOSPEC execution pipeline -- per-agent XML schemas, dynamic validation, intelligent routing, model tier propagation, and pipeline hardening
**Researched:** 2026-02-12
**Confidence:** HIGH (all features have design documents in openspec/changes/xml-schema-additions/)

## Context: v1.0 Foundation vs v1.1 Intelligence Layer

The v1.0 milestone delivered the execution pipeline skeleton: proposal command, apply with wave execution, verification, backpropagation, git delegation, resume, and archive. Agents exist with frontmatter, prompts, hooks, and guard rails.

v1.1 makes agents **self-describing** via per-agent XML schemas, makes the pipeline **aware of its own schema language** via orchestrator schema knowledge, and adds **operational intelligence** via model tier propagation and rich status tracking.

The 8 target features below are assessed against this context. Each feature is evaluated for: what it does, why it matters, implementation effort, risk, and prerequisite dependencies.

---

## Table Stakes

Features that the v1.1 milestone requires to deliver its core value proposition: agents must produce structured, validated XML that orchestrators can consume programmatically.

| # | Feature | Why Expected | Complexity | Risk | Prerequisites |
|---|---------|--------------|------------|------|--------------|
| TS-1 | **Per-agent XML schemas (14 agents)** | Without customized output fields, the orchestrator parses agent responses by hope and convention. The verifier cannot output `<gaps>`, the backpropagator cannot output `<new_tasks>`, and implementation agents have zero XML. The apply command's wave loop, verification step, and backpropagation loop all parse XML that does not yet exist in agent templates. | HIGH | MEDIUM -- 14 agents, each with different field sets. Risk of XML bloat overwhelming agent context windows. | v1.0 agents exist; design documents specify exact fields per agent. |
| TS-2 | **format-agent-decision.py `--output-fields` validation** | Per-agent schemas are useless without validation. The current hook does basic XML generation for 4 researcher agents only. It must expand to validate 14 agents against their declared output fields. Without this, agents can silently produce malformed XML that the orchestrator cannot parse. | MEDIUM | LOW -- the FIELD_SCHEMA dict and per-agent field lists are fully specified in design.md. Implementation is mechanical. | TS-1 (schemas must exist to validate against). |

### TS-1: Per-Agent XML Schemas -- Detailed Assessment

**What it does:** Each of the 14 agents gets customized `<agent_result>` XML output instructions in its `.md.hbs` template. The fields vary by agent role:

- **Research agents** (3): Add `<domain>model|backend|frontend</domain>` -- single field, one-line change per agent
- **Summarizer** (1): Add `<domains_synthesized>model,backend,frontend</domains_synthesized>` -- single field
- **Proposal writer** (1): Add `<proposal>` container with approach, task_count, has_finalize, domains
- **Implementation agents** (3: model-designer, backend-developer, frontend-developer): Add `<task_id>`, `<files_modified>`, and agent-specific extensions (`<build>`, `<affected_models>`, `<services>`, `<tests>`)
- **Verifier** (1): Add `<gaps>` list with criterion, severity, evidence -- **critical blocker** (apply Step 7 requires this)
- **Backpropagator** (1): Add `<new_tasks>` list with id, agent, blockedBy -- **critical blocker** (apply Step 8 requires this)
- **Testing agents** (2): Add `<test_results>` counts and `<failures>` list with structured error details
- **Git manager** (1): Add `<commit>` container with hash, branch, files_committed, message
- **Deployment** (1): Add `<build>` container -- dead agent, lowest priority

**Why table stakes:** Two agents are **critical blockers** per the design gap analysis:
1. `judo-verifier` has zero `<gaps>` XML -- apply.md Step 7 (line 518) expects it for pass/fail decisions
2. `judo-model-designer` has zero XML output -- the wave loop cannot track task completion or extract build results

Seven additional agents have NO XML at all (implementation agents), meaning the wave loop's agent dispatch has no structured response to parse.

**Complexity breakdown:**

| Agent Category | Count | Effort per Agent | Total Effort | Blocking? |
|---------------|-------|-----------------|--------------|-----------|
| Research agents (add `<domain>`) | 3 | Trivial (1 line) | Very Low | No |
| Summarizer (add `<domains_synthesized>`) | 1 | Trivial (1 line) | Very Low | No |
| Proposal writer (add `<proposal>`) | 1 | Low (5 fields) | Low | No |
| Model designer (add full schema) | 1 | High (task_id + files_modified + build + affected_models) | High | YES -- wave loop broken |
| Backend developer (add full schema) | 1 | Medium (task_id + files_modified + optional build/services) | Medium | Build tracking |
| Frontend developer (add full schema) | 1 | Low (task_id + files_modified sufficient) | Low | No |
| Verifier (add `<gaps>`) | 1 | High (must parse verification.md to extract gap data) | High | YES -- verify step broken |
| Backpropagator (add `<new_tasks>`) | 1 | Medium (structured task list) | Medium | YES -- fix loop broken |
| Testing agents | 2 | Medium (test_results + failures) | Medium | No (not wired yet) |
| Git manager (add `<commit>`) | 1 | Low (4-6 fields from git output) | Low | No |
| Deployment (add `<build>`) | 1 | N/A -- dead agent | None | N/A |

**Implementation strategy:** Prioritize the 3 blockers (model-designer, verifier, backpropagator), then researchers/summarizer (trivial), then remaining agents.

### TS-2: format-agent-decision.py `--output-fields` Validation -- Detailed Assessment

**What it does:** The existing SubagentStop hook (`format-agent-decision.py`) currently:
1. Only processes 4 agents (3 researchers + summarizer) in its `AGENT_ARTIFACTS` dict
2. Generates fallback XML if agent exits without XML
3. Does NOT validate XML structure against expected fields

The enhancement adds:
1. Expand `AGENT_ARTIFACTS` to cover all 14 agents
2. Accept `--output-fields` argument (per-agent field list from design.md)
3. Validate that returned XML contains required fields for that specific agent
4. Report validation failures via stderr (fail-open -- do not block agent completion)

**Why table stakes:** Without validation, there is no feedback loop when agents produce malformed XML. An agent that forgets `<task_id>` in its response silently breaks the wave loop's task tracking. Validation catches these at the boundary.

**Implementation approach:** The `FIELD_SCHEMA` dict is fully specified in design.md (lines 403-441). The per-agent `--output-fields` strings are specified (lines 381-398). This is a mechanical translation from specification to Python code.

**Risk:** LOW. The validation is fail-open (stderr warning, not blocking). Even if validation has bugs, it does not break the pipeline.

---

## Differentiators

Features that elevate v1.1 from "agents produce XML" to "the system is self-aware and intelligent."

| # | Feature | Value Proposition | Complexity | Risk | Prerequisites |
|---|---------|-------------------|------------|------|--------------|
| D-1 | **AGENTS.md.hbs meta-agent** | Main entry point for user interaction. Scope-checks requests, routes small changes to `judospec:quick` (mini-apply), routes large changes to `judospec:proposal`. Eliminates user confusion about which command to run. | HIGH | MEDIUM -- scope detection is heuristic, not deterministic. | TS-1 (agents must be self-describing for routing). |
| D-2 | **settings.json model tier propagation** | Quality/budget toggle that scales agent model assignments across the entire roster. "Budget mode" drops researchers to haiku, implementation agents to sonnet. "Quality mode" promotes to opus where beneficial. Currently each agent has a hardcoded model. | MEDIUM | LOW -- model field in frontmatter already exists; propagation is template-level. | None (independent of XML schemas). |
| D-3 | **Orchestrator schema awareness** | Commands formulate agent requests with knowledge of what fields the agent will return. Apply command Step 5 knows that model-designer returns `<build>` and verifier returns `<gaps>`. Enables precise XML parsing instead of regex-and-hope. | MEDIUM | LOW -- schema catalog is static, defined in design.md. | TS-1 (schemas must exist). TS-2 (validation confirms compliance). |
| D-4 | **`/judospec:resume` enhancement with rich status** | Per-change status display (phase, task progress X/Y, files touched, recent decisions, active blockers) before selection. "Just checking" exit option. Doubles as pipeline dashboard. | MEDIUM | LOW -- extends existing resume infrastructure. | None (builds on v1.0 resume). |
| D-5 | **E2E testing agent integration into apply roster** | Wire the orphaned `judo-e2e-testing` agent into the apply command's wave execution. Proposals can now include E2E test tasks assigned to this agent. | LOW | LOW -- agent exists with full tools and skills. Just needs to be spawnable by apply. | TS-1 (e2e-testing needs XML schema for test_results/failures). |
| D-6 | **Pipeline cleanup (dead code, settings, lifecycle)** | Remove judo-deployment dead agent, ensure all hooks consume settings.json consistently, standardize lifecycle hook patterns. Reduces template surface area and eliminates confusion. | LOW | LOW -- purely subtractive changes plus consistency fixes. | None. |

### D-1: AGENTS.md.hbs Meta-Agent -- Detailed Assessment

**What it does:** Transforms AGENTS.md from a static documentation file into the **primary entry point** for user interaction with the JUDOSPEC system. When a user asks Claude Code to do something in a JUDO project, this meta-agent:

1. **Scope-checks the request:** Is this a small change (single file, single domain) or a large change (cross-domain, multiple entities)?
2. **Routes to the right command:**
   - Small, well-scoped changes -> `judospec:quick` (mini-apply, no research/proposal overhead)
   - Large, cross-domain changes -> `judospec:research` -> `judospec:proposal` -> `judospec:apply`
   - Status/info requests -> `judospec:help` or `judospec:resume`
3. **Provides agent awareness:** Knows which agents exist, their capabilities, their XML schemas, and which commands spawn them
4. **Acts as a mini-apply for trivial requests:** For changes so small they do not need the full pipeline (fix a typo, add a translation key), executes directly

**Why differentiator (not table stakes):** The pipeline works without a meta-agent -- users can manually invoke `/judospec:research`, `/judospec:proposal`, etc. The meta-agent eliminates the "which command do I run?" confusion and provides intelligent routing.

**Complexity factors:**
- Scope detection heuristics (small vs large) are inherently fuzzy -- a change to "add a field to Customer entity" could be trivial (ESM only) or large (requires interceptor + test + UI hook)
- Mini-apply functionality overlaps with `judospec:quick` -- need clear delineation
- AGENTS.md is already a Handlebars template that generates into consumer projects -- adding routing logic increases template complexity

**Risk:** The main risk is the scope-check producing false positives (routing a large change through quick) or false negatives (sending a trivial change through the full pipeline). Both are inconvenient but not destructive -- quick has its own scope guard that escalates, and the full pipeline just has more overhead.

**Implementation approach:**
- AGENTS.md.hbs becomes the "system prompt" -- always loaded by Claude Code as the project's AI guide
- Add a routing decision tree in the prompt: "When user asks for a change, evaluate scope..."
- Reference agent XML schemas so the meta-agent knows what each agent can report
- Keep mini-apply very narrow: only single-domain, single-file changes

### D-2: settings.json Model Tier Propagation -- Detailed Assessment

**What it does:** Adds a `quality_tier` setting to settings.json that cascades model assignments across all agents:

```json
{
  "agents": {
    "quality_tier": "balanced",
    "default_timeout": 300,
    "max_concurrent": 3
  }
}
```

| Tier | Researchers | Summarizer | Implementation | Verifier | Backpropagator | Git Manager |
|------|------------|-----------|----------------|----------|----------------|-------------|
| `budget` | haiku | haiku | sonnet | sonnet | sonnet | haiku |
| `balanced` (default) | sonnet | sonnet | inherit (opus) | sonnet | sonnet | haiku |
| `quality` | opus | sonnet | opus | opus | opus | sonnet |

**Why differentiator:** Currently, model assignments are hardcoded in agent frontmatter (`model: sonnet`, `model: inherit`, `model: haiku`). Users cannot adjust the cost/quality tradeoff without editing template source. Model tier propagation makes this a single settings change.

**Implementation approach:** Handlebars template conditional in agent `.md.hbs` files:
```handlebars
model: {{#if (eq qualityTier "budget")}}haiku{{else if (eq qualityTier "quality")}}opus{{else}}sonnet{{/if}}
```

Or, more likely, a helper function in `EsmProjectHelper.java`:
```java
@TemplateHelper
public static String agentModel(String agentRole, String qualityTier) {
    // Returns model ID based on role and tier
}
```

**Risk:** LOW. Model assignments are already template-resolved at build time. Adding a tier variable is a straightforward Handlebars pattern. The only risk is that `inherit` (which means "use the parent conversation's model") may not behave as expected in all tiers.

**Note on settings consumption:** This feature has a dependency path through template generation (build time) not runtime hooks. The `quality_tier` must be available when Maven builds the consumer project, not when hooks execute. This is different from other settings.json values which are read at runtime by Python hooks.

### D-3: Orchestrator Schema Awareness -- Detailed Assessment

**What it does:** The orchestrator commands (apply, proposal, research) gain explicit knowledge of each agent's XML schema. Instead of:

```
"When complete, output an <agent_result> XML element with status and artifacts"
```

The orchestrator says:

```
"When complete, output an <agent_result> XML element with:
 --output-fields: agent,status,task_id,artifacts,files_modified,reason,build,affected_models

 Required fields: agent, status, task_id, reason
 Optional fields: artifacts, files_modified, build, affected_models"
```

And the orchestrator's XML parsing logic knows exactly which fields to extract:

```
Parse <agent_result>:
  - Extract <task_id> -> map to wave loop task tracker
  - Extract <build><exit_code> -> if non-zero, cascade-fail dependents
  - Extract <files_modified> -> aggregate for git commit
  - Extract <affected_models> -> optimize selective re-validation on retry
```

**Why differentiator:** Makes the contract between orchestrator and agent explicit and machine-readable. The orchestrator can generate more precise prompts, and the validation hook (`format-agent-decision.py --output-fields`) can enforce the contract.

**Implementation approach:**
- In apply.md.hbs Step 5, the agent dispatch prompt includes `--output-fields` for the target agent
- In apply.md.hbs Steps 6-8, XML parsing logic references specific fields from the schema catalog
- The schema catalog is a static mapping (from design.md) embedded in the command template

**Risk:** LOW. The schema catalog is already fully specified. The orchestrator command templates just need to reference it.

### D-4: `/judospec:resume` Enhancement -- Detailed Assessment

**What it does:** Enhances the change selection display from a slim list to a rich status dashboard:

**Before (v1.0):**
```
1. add-customer-feature  |  Phase: apply  |  Files: 5  |  Last updated: 2026-02-05
2. refactor-auth-flow    |  Phase: proposal  |  Files: 2  |  Last updated: 2026-02-04
```

**After (v1.1):**
```
1. add-customer-feature
   Phase: apply (wave 2/3 complete)
   Tasks: 5/8 completed, 1 failed (cascade), 2 pending
   Files: 12 touched (5 model, 4 backend, 3 frontend)
   Last: /judospec:apply add-customer-feature (3 hours ago)
   Status: T-FINALIZE passed, verification pending

2. refactor-auth-flow
   Phase: proposal
   Tasks: 0/0
   Files: 2 touched (research artifacts)
   Last: /judospec:proposal refactor-auth-flow (yesterday)
   Status: Proposal written, awaiting apply
```

Plus a "Just checking -- don't restore" exit option.

**Why differentiator:** Users currently have no way to see pipeline status without restoring a session. This makes resume double as a dashboard, eliminating the need for a separate `/judospec:status` command.

**Implementation approach:**
- Add `get_tasks.py --change <id> --summary` mode returning task counts instead of full task list
- Enhance resume.md.hbs Step 2 display format
- Add "View status only" option to AskUserQuestion

**Risk:** LOW. Extends existing infrastructure. No new hooks or agents needed.

### D-5: E2E Testing Agent Integration -- Detailed Assessment

**What it does:** Connects the orphaned `judo-e2e-testing` agent to the apply command's wave execution. Currently:
- Agent exists with full tools (Read, Write, Edit, Grep, Glob, Bash)
- Agent has `judo-e2e-testing-docs` skill loaded
- Agent has `permissionMode: default` and PostToolUse `track_files` hook
- **No command spawns it** -- it is dead code at the usage level

After this feature, the proposal writer can include E2E test tasks:
```yaml
- id: T5
  subject: "Write E2E tests for customer CRUD"
  agent: judo-e2e-testing
  blockedBy: [T3, T4]
```

And the apply command's wave loop dispatches `judo-e2e-testing` as a first-class agent.

**Why differentiator (not table stakes):** The pipeline functions without E2E testing -- integration testing via `judo-integration-testing` covers most verification needs. E2E testing adds UI-level confidence but is not blocking.

**Implementation approach:**
- Apply command already dispatches any agent named in tasks.md `agent` field -- no apply changes needed
- Proposal writer needs to know judo-e2e-testing exists and when to include E2E tasks
- E2E testing agent needs TS-1 XML schema (test_results + failures) for structured reporting
- The e2e-testing design document identifies 10 missing XML fields at 40% sufficiency -- for v1.1, the core `<test_results>` + `<failures>` with `type` and `test` attributes is sufficient

**Risk:** LOW. The agent exists. The only work is ensuring the XML schema is in place (TS-1) and documenting the agent in the proposal writer's awareness.

### D-6: Pipeline Cleanup -- Detailed Assessment

**What it does:** Three cleanup tasks:

1. **Remove judo-deployment dead agent:** No command references it (state.md WIP #7). Remove agent template, fullstack-project.yaml registration, and judo-deployment-docs skill. Reduces template surface area by ~3 files.

2. **Settings consumption audit:** Ensure all hooks that should read settings.json actually do. Current state: `format-agent-decision.py`, `register_change.py`, `phase-complete.py`, and `archive-change.py` all load settings. Verify guards, validators, and context injection hooks handle settings consistently.

3. **Lifecycle hook standardization:** Ensure `phase-complete.py` and `archive-change.py` follow the same patterns for git delegation (either both use git-manager or both skip). Currently they hard-code `git add -A && git commit` -- needs refactoring to delegation pattern per WIP #14.

**Why differentiator (not table stakes):** Pipeline works with dead code present. Cleanup improves maintainability and reduces confusion for contributors.

**Risk:** LOW for removal, LOW for audit, MEDIUM for lifecycle refactoring (touches commit flow).

---

## Anti-Features

Features to explicitly NOT build in v1.1. Building these would add complexity without proportional value, or would conflict with architectural principles.

| Anti-Feature | Why Avoid | What to Do Instead |
|--------------|-----------|-------------------|
| **Full E2E schema (all 10 missing fields)** | The judo-e2e-testing design document identifies 10 missing fields (assertion_type, screenshots, video paths, browser metadata, API traces, retry markers, test data context, model-screen mappings, environment info, parallel execution metadata). Implementing all 10 in v1.1 is scope creep -- the agent is not even wired into commands yet. | Implement core `<test_results>` + `<failures>` with type/test attributes only. Defer the 10 extensions to a future milestone when E2E testing is battle-tested. |
| **Separate `/judospec:status` command** | Would duplicate the rich status display being added to `judospec:resume`. Two commands showing the same data creates confusion about which to use. | Enhance resume with "just checking" exit option (D-4). Resume becomes the status view. |
| **Runtime model tier switching** | Dynamically changing agent models mid-pipeline based on task complexity or cost tracking. Adds runtime complexity (hooks would need to intercept Task creation and modify agent model parameters). | Use build-time tier propagation via Handlebars templates (D-2). Users change the tier, rebuild, and get consistent model assignments. |
| **Agent-to-agent direct communication** | Having agents call each other directly (e.g., backend-developer spawning integration-testing). Breaks the orchestrator sandbox pattern where commands coordinate all agent interactions. | Maintain orchestrator-mediated communication. Agents return results to the command, which decides next steps. |
| **XML schema versioning** | Adding `version` attributes to `<agent_result>` for forward/backward compatibility across schema changes. Premature for a system that has not yet deployed its first schema version. | Use the simple flat schema from design.md. If schema changes are needed later, handle at the hook level (format-agent-decision.py can adapt based on which fields are present). |
| **Backpropagator extensions (all 5 gaps)** | The design document identifies 5 gaps: retry metadata, gap-to-fix mapping, dependency validation, fix confidence, model change detection. Implementing all 5 would make the backpropagator XML the largest in the system while the agent itself is not yet battle-tested. | Implement `<new_tasks>` (core) only. Add `<backpropagation_context>` for retry awareness (HIGH priority gap). Defer gap_analysis, dependency_check, model_impact, and attempt_summary to v1.2 after observing real backpropagation cycles. |
| **Per-failure child elements for E2E** | The E2E design proposes `<artifact>`, `<url>`, `<model_element>`, `<api_calls>`, `<test_data>` as children of each `<failure>`. This is deeply nested XML that agents will struggle to produce reliably. | Keep `<failure>` as a flat element with attributes (`type`, `test`) and text content. Richer structure deferred to v1.2. |
| **Automatic schema migration tooling** | Tools to migrate agent templates from v1.0 (no XML) to v1.1 (with XML) automatically. Would be a meta-tool building tool -- complex and single-use. | Manual template updates guided by the 14 design documents. Each agent update is a focused, reviewable change. |

---

## Feature Dependencies

```
D-2 (model tier propagation) -- independent, can ship anytime
D-6 (pipeline cleanup) -- independent, can ship anytime
D-4 (resume enhancement) -- independent, can ship anytime

TS-1 (per-agent XML schemas)
  |
  +-- TS-2 (format-agent-decision.py --output-fields validation)
  |     |
  |     +-- D-3 (orchestrator schema awareness)
  |
  +-- D-5 (E2E testing integration -- needs e2e XML schema from TS-1)
  |
  +-- D-1 (AGENTS.md meta-agent -- needs agent schema knowledge from TS-1)

D-6 (pipeline cleanup: lifecycle hook refactoring)
  |
  +-- requires WIP #14 (git-manager agent) from v1.0 to be complete
```

**Critical path:** TS-1 -> TS-2 -> D-3 forms the core dependency chain. Everything else can proceed in parallel.

---

## MVP Recommendation

Prioritize by blocking severity and dependency order:

### Phase 1: Schema Foundation (HIGH priority, blocking)

1. **TS-1: Per-agent XML schemas** -- Start with the 3 blockers (model-designer, verifier, backpropagator), then researchers/summarizer (trivial), then remaining agents. This is the largest single work item but unblocks everything else.

2. **TS-2: format-agent-decision.py `--output-fields`** -- Expand the hook to validate all 14 agents. Ship immediately after TS-1 since the FIELD_SCHEMA dict is pre-specified.

### Phase 2: Intelligence Layer (MEDIUM priority, differentiating)

3. **D-3: Orchestrator schema awareness** -- Update apply.md.hbs and research.md.hbs to use schema-aware agent dispatch and parsing.

4. **D-2: settings.json model tier propagation** -- Independent, can ship anytime. Low risk.

5. **D-4: Resume enhancement** -- Independent, can ship anytime. Improves UX immediately.

### Phase 3: Integration & Polish (LOWER priority)

6. **D-1: AGENTS.md.hbs meta-agent** -- Depends on TS-1 for schema knowledge. The most complex differentiator.

7. **D-5: E2E testing integration** -- Depends on TS-1 for e2e-testing XML schema.

8. **D-6: Pipeline cleanup** -- Can ship anytime. Do it when convenient.

### Defer to v1.2:

- Full E2E schema extensions (10 fields from design document)
- Backpropagator extensions (gap_analysis, dependency_check, model_impact, attempt_summary)
- Git manager enhanced commit schema (files_added/modified/deleted breakdown, branch_policy_enforced)
- Per-failure child elements for testing agents

---

## Complexity Budget

| Feature | Templates Changed | Hooks Changed | New Files | Lines of Code (est.) |
|---------|------------------|---------------|-----------|---------------------|
| TS-1 | 14 agent .md.hbs | 0 | 0 | ~500 (XML sections in prompts) |
| TS-2 | 0 | 1 (format-agent-decision.py) | 0 | ~200 (FIELD_SCHEMA expansion + validation logic) |
| D-1 | 1 (AGENTS.md.hbs) | 0 | 0 | ~300 (routing logic + schema references) |
| D-2 | 14 agent .md.hbs + settings.json | 0 | 0 | ~100 (Handlebars conditionals or helper) |
| D-3 | 3 command .md.hbs (apply, research, proposal) | 0 | 0 | ~200 (schema-aware dispatch prompts) |
| D-4 | 1 (resume.md.hbs) + 1 script | 0 | 0 | ~150 (enhanced display + summary mode) |
| D-5 | 0 | 0 | 0 | ~50 (documentation only -- agent exists) |
| D-6 | 2-3 (remove deployment, fix lifecycle) | 2 (phase-complete, archive-change) | 0 | ~-200 (net deletion) |
| **Total** | **~25 files** | **~3 hooks** | **0 new files** | **~1300 net lines** |

---

## Sources

All findings are derived from primary sources within the repository:

- `openspec/changes/xml-schema-additions/design.md` -- Master schema catalog with all 14 agent field specifications
- `openspec/changes/xml-schema-additions/judo-*-design.md` -- 14 per-agent gap analysis documents
- `openspec/state.md` -- WIP items, agent tool matrix, command graph, hook registry
- `.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` -- Current hook implementation
- `.claude/settings.json.hbs` -- Current settings structure
- `.claude/commands/judospec/apply.md.hbs` -- Apply command with Steps 5-10 referencing XML parsing
- `.claude/commands/judospec/resume.md.hbs` -- Resume command with change selection display
- `AGENTS.md.hbs` -- Current meta-agent documentation (static, no routing)
- Agent templates in `.claude/agents/*.md.hbs` -- Current agent frontmatter and prompts
