## Context

This design implements the `/judospec:research` skill as the first phase of the JUDOSPEC pipeline. The skill follows the **Two-Phase Pattern** documented in the JUDOSPEC architecture: research is iterative exploration that can run multiple times before commitment.

**Current State:** The template generates JUDO applications but lacks AI-assisted development workflows. Users must manually explore codebases.

**Key Insight: We Know JUDO Project Structure**

Unlike generic codebase exploration, we are targeting **JUDO framework projects exclusively**. This means:
- We know exactly where model files live (`model/*.model`)
- We know where backend code lives (`application/`, interceptors, services)
- We know where frontend code lives (`frontend/`, React components, hooks)
- We know what skills/docs apply to each domain

This enables **domain-specific researchers** with preloaded knowledge, not generic exploration.

**Architecture: Skills with Scripts**

The research "command" is implemented as a **skill** (`.claude/skills/judospec-research/`):
- `SKILL.md` — Skill definition with `disable-model-invocation: true` and `user-invocable: true`
- `script.py` — Python script that creates directories and file scaffolds
- Embeds `@.claude/rules/xml-rule.md` for the XML delegation protocol

**Per-Agent Guard Hooks**

Instead of one smart hook that detects agent identity, each researcher has its own dedicated guard hook:
- `model-researcher-guard.py` — Allows writes to `**/research/model.md` only
- `backend-researcher-guard.py` — Allows writes to `**/research/backend.md` only
- `frontend-researcher-guard.py` — Allows writes to `**/research/frontend.md` only

This eliminates the need for agent identity detection—each hook knows exactly which agent it serves.

**Constraints:**
- Claude Code subagents cannot spawn other subagents—only the orchestrator (skill) can spawn
- Context is finite (quality degrades above 50% fill); agents need fresh 200k context each
- Per-agent hooks enforce permissions at tool-use time with hardcoded allowed paths
- Template files use Handlebars (`.hbs`) and must integrate with existing `fullstack-project.yaml` registry

**Stakeholders:**
- Template maintainers (add/modify template files)
- Consumer project developers (use the research skill)
- JUDOSPEC workflow (produces `research.md` consumed by proposal phase)

## Goals / Non-Goals

**Goals:**
- Implement `/judospec:research` skill that orchestrates domain-specific researchers
- Enable parallel research across model, backend, and frontend domains
- Produce aggregated `research.md` with links to domain-specific findings
- Use skills for domain knowledge (no delegation to other agent types during research)
- Enforce read-only access patterns through per-agent guard hooks
- Define reusable XML delegation protocol in `.claude/rules/xml-rule.md`
- Stay within research phase—blocked operations document findings, not mutate code

**Non-Goals:**
- Implementing `/judospec:proposal`, `/judospec:apply`, or `/judospec:archive` skills (future changes)
- Delegating to `judo-model-designer` or `judo-change-architect` (research uses skills, not agent delegation outside research)
- Real-time collaboration or multi-user workflows
- Supporting non-JUDO-framework projects

## Decisions

### Decision 1: Domain-Specific Researchers with Preloaded Skills

**Choice:** Instead of a single generic researcher, use domain-specific researchers that know JUDO project structure:

| Researcher | Skills Preloaded | Output File | Domain Knowledge |
|------------|------------------|-------------|------------------|
| `judo-model-researcher` | `judo-model-docs`, `judo-model-cli-readonly` | `research/model.md` | ESM entities, relations, enums, operations |
| `judo-backend-researcher` | `judo-backend-docs`, `judo-model-cli-readonly` | `research/backend.md` | Interceptors, services, custom operations |
| `judo-frontend-researcher` | `judo-frontend-docs`, `judo-model-cli-readonly` | `research/frontend.md` | React hooks, components, theming, i18n |

**Rationale:**
- We **know** JUDO project structure—leverage this instead of generic exploration
- Each researcher has domain-specific docs preloaded (no skill loading overhead)
- Parallel research: orchestrator spawns applicable domain researchers concurrently
- Aggregation: command (not a separate agent) creates unified `research.md` with links

**Alternatives Considered:**
- Single generic researcher → Rejected: misses opportunity to leverage known structure
- Delegation to judo-model-designer for queries → Rejected: use `judo-model-cli-readonly` skill instead

### Decision 2: Skills Replace Agent Delegation for CLI Queries

**Choice:** Researchers use the `judo-model-cli-readonly` skill for model queries instead of delegating to `judo-model-designer`.

```yaml
---
name: judo-model-researcher
model: sonnet
skills: [judo-model-docs, judo-model-cli-readonly]
disallowedTools: [Edit]
---
```

**Rationale:**
- Skills are preloaded documentation—they don't require spawning another agent
- `judo-model-cli-readonly` provides query patterns without mutation capability
- Keeps research self-contained within researcher agents
- `judo-model-designer` is for **mutations** during apply phase, not research

**Alternatives Considered:**
- Delegate to judo-model-designer → Rejected: designer is for mutations, not research queries
- No CLI access → Rejected: researchers need to query model structure

### Decision 3: Research Model = Sonnet

**Choice:** All researcher agents use **sonnet** model, not opus.

```yaml
---
name: judo-frontend-researcher
model: sonnet
---
```

**Rationale:**
- Research is exploration and documentation—doesn't require complex reasoning
- Sonnet is faster and more cost-effective for read-heavy tasks
- Opus reserved for complex design decisions (architect) and mutation planning (model-designer)
- Aligns with JUDOSPEC model rationale: "Sonnet = mechanical execution"

**Alternatives Considered:**
- Opus → Rejected: overkill for research; reserve for complex reasoning tasks
- Haiku → Rejected: may miss nuances in larger codebases; sonnet is balanced

### Decision 4: Blocked Edit → Document Finding

**Choice:** When a researcher is blocked on Edit, it documents the finding instead of attempting mutation.

```python
# researcher-guard.py outputs to stderr when Edit blocked
<hook_response>
  <decision>block</decision>
  <reason>Edit not allowed for researcher - document findings instead</reason>
</hook_response>
```

**Rationale:**
- Research phase must complete before moving to proposal phase
- If a researcher can't edit, it should document the finding in its research output
- Delegating to architect would prematurely exit research
- "Stay in your lane": researchers research, architects design

**Alternatives Considered:**
- Delegate to judo-change-architect → Rejected: breaks phase boundaries
- Silent block → Rejected: loses context about what the researcher attempted

### Decision 5: Command-Level Aggregation with Domain Links

**Choice:** Research output is split into domain files (by researchers), then aggregated by the command itself.

```
judospec/changes/<id>/
├── research.md          # Aggregate created by command
└── research/
    ├── model.md         # judo-model-researcher output (if spawned)
    ├── backend.md       # judo-backend-researcher output (if spawned)
    └── frontend.md      # judo-frontend-researcher output (if spawned)
```

**Aggregate research.md structure:**
```markdown
## Summary
[High-level overview created by command after all researchers complete]

## Domain Research

### Model Layer
See detailed findings: [research/model.md](research/model.md)
- Key entities discovered: Customer, Order, Address
- Relations: Customer → Address (composition)

### Backend Layer
See detailed findings: [research/backend.md](research/backend.md)
- Custom interceptors: CustomerInterceptor, ValidationInterceptor
- Service patterns: Uses Guice DI

### Frontend Layer
*(No customizations detected - skipped)*
```

**Rationale:**
- Parallel research: domain researchers write concurrently without conflicts
- Link-based aggregation: keeps aggregate small, details accessible
- Command does aggregation—no need for separate coordinating agent
- Notes which domains were skipped for transparency

**Alternatives Considered:**
- Separate coordinating agent → Rejected: adds complexity; command can aggregate after waiting for researchers
- No aggregation → Rejected: downstream agents need unified view

### Decision 6: XML Agent Result Format

**Choice:** Agents return structured XML via `<agent_result>` for orchestrator parsing.

```xml
<agent_result>
  <agent>judo-frontend-researcher</agent>
  <status>complete</status>
  <artifacts>
    <artifact>research/frontend.md</artifact>
  </artifacts>
  <reason>Frontend research complete</reason>
</agent_result>
```

**Rationale:**
- Structured format enables deterministic routing decisions
- Artifacts list tracks which files were produced
- Status codes (complete/blocked/error) drive orchestrator behavior
- Command waits for all researchers then aggregates (no delegation needed)

**Alternatives Considered:**
- JSON format → Rejected: XML is Claude Code's native hook output format
- Unstructured text → Rejected: unreliable parsing

### Decision 7: Per-Agent Guard Hooks (Not Identity Detection)

**Choice:** Each researcher agent has its own dedicated guard hook with hardcoded allowed paths, rather than one smart hook that detects agent identity.

**Per-Agent Hooks:**
```
.claude/hooks/guards/
├── model-researcher-guard.py      # Allows **/research/model.md
├── backend-researcher-guard.py    # Allows **/research/backend.md
└── frontend-researcher-guard.py   # Allows **/research/frontend.md
```

**Agent Frontmatter:**
```yaml
---
name: judo-model-researcher
hooks:
  pre_tool_use:
    - path: .claude/hooks/guards/model-researcher-guard.py
---
```

**Rationale:**
- Eliminates need for agent identity detection (no `CLAUDE_AGENT_NAME` env var required)
- Each hook is simple and single-purpose
- Relative suffix matching (`path.endswith('research/model.md')`) works for both global and change-specific output
- Follows Unix philosophy: do one thing well

**Alternatives Considered:**
- Single hook with identity detection → Rejected: adds complexity, requires env var that may not exist
- No write restrictions → Rejected: researchers should only write to their designated output files

### Decision 8: Two-Layer Permission Model

**Choice:** Permissions enforced via `disallowedTools` (enforcement) + guard hooks (guidance).

**Enforcement Layer:**
```yaml
# In agent frontmatter
disallowedTools: [Edit]
```

**Guidance Layer:**
```python
# Per-agent guard hook outputs to stderr
<hook_response>
  <decision>block</decision>
  <reason>Write blocked: can only write to paths ending with research/model.md</reason>
</hook_response>
```

**Rationale:**
- `disallowedTools` is a hard block at Claude Code level
- Guard hooks provide helpful guidance on what to do instead
- Separation: enforcement blocks, guidance explains the reason

### Decision 9: State-Driven Output Location

**Choice:** Research command reads `state.md` to determine output destination, with flags to override.

**Resolution Order:**
1. If `--global` flag → output to `judospec/research/`
2. If `--new-change` flag → create new change, output to `judospec/changes/<new-id>/`
3. If `--change <id>` flag → output to `judospec/changes/<id>/`
4. If `state.md` has active change → output to that change's directory
5. Otherwise → prompt user: "Create new change" or "Global research"

**Output Locations:**
| Destination | Path | Use Case |
|-------------|------|----------|
| Global | `judospec/research/` | Exploratory research not tied to a specific change |
| Change-specific | `judospec/changes/<id>/research/` | Research for a planned change |

**Rationale:**
- State-driven default reduces friction for active changes
- Flags allow automation (CI/scripts) without prompts
- Global research supports exploration before committing to a change
- Prompting when ambiguous ensures user intent is captured

**Alternatives Considered:**
- Always require flag → Rejected: adds friction for common case (active change)
- Always create new change → Rejected: global research is a valid workflow

### Decision 10: Smart Delegation Based on Project Content

**Choice:** Command detects project content before spawning researchers, only delegating to domains with actual content.

**Content Detection:**
| Domain | Detection Patterns | Spawn Researcher If Found |
|--------|-------------------|---------------------------|
| Model | `model/*.model` | `judo-model-researcher` |
| Backend | `application/**/interceptors/`, `application/**/services/`, `application/**/hooks/` | `judo-backend-researcher` |
| Frontend | `frontend/src/components/`, `frontend/src/hooks/` | `judo-frontend-researcher` |

**Empty Project Behavior:**
- If no content detected in any domain → Read functional spec directly
- Produce research.md summarizing the functional specification
- No researchers spawned

**Rationale:**
- Avoids wasting resources spawning researchers for empty domains
- Empty projects still get useful output (functional spec summary)
- Detection is fast (glob patterns, no file reading)
- Researchers focus on domains with actual code to explore

**Alternatives Considered:**
- Always spawn all researchers → Rejected: wasteful for sparse projects
- Spawn one generic researcher → Rejected: loses domain-specific knowledge

### Decision 11: Hook Output via stderr

**Choice:** Hooks write XML signals to stderr, not stdout.

**Rationale:**
- Separates hook signals from agent regular output
- Orchestrator captures stderr separately for clean parsing
- Prevents signal corruption from agent logs or debug output

### Decision 12: XML Delegation Protocol as Embeddable Rule

**Choice:** The XML `<agent_result>` format is defined in `.claude/rules/xml-rule.md`, embeddable via `@.claude/rules/xml-rule.md`.

**Rule Structure:**
```markdown
# XML Delegation Protocol

## agent_result Format
<agent_result>
  <agent>agent-name</agent>
  <status>complete|blocked|error</status>
  <artifacts>...</artifacts>
  <delegate_to>next-agent-hint</delegate_to>
  <reason>explanation</reason>
</agent_result>
```

**Rationale:**
- Reusable across all JUDOSPEC skills and agents
- Single source of truth for protocol definition
- Skills/agents embed it via `@.claude/rules/xml-rule.md` syntax
- Not tied to state.md—usable by non-JUDOSPEC workflows too

**Alternatives Considered:**
- AGENTS.md at project root → Rejected: too monolithic, may be referenced incorrectly
- Inline in each skill/agent → Rejected: duplication, drift risk

### Decision 13: Skill with Script for Directory/Scaffold Creation

**Choice:** Research is implemented as a skill (`SKILL.md` + `script.py`) rather than a command.

**Skill Structure:**
```
.claude/skills/judospec-research/
├── SKILL.md      # Frontmatter + orchestrator instructions
└── script.py     # Creates directories and file scaffolds
```

**Script Arguments:**
```bash
python script.py --global --topic "customer entities"
python script.py --change-id customer-research --topic "customer entities"
python script.py --new-change --topic "customer entities"
```

**Rationale:**
- Skills and commands are merged in Claude Code—skills add optional features
- Script handles directory creation and scaffold generation
- `disable-model-invocation: true` ensures manual invocation only
- Change IDs are human-readable slugs (e.g., `customer-entity-research`)

### Decision 14: Append Mode Prompt for Existing Research

**Choice:** When research already exists at target destination, prompt user for append mode.

**Options:**
- **Append** — Add new timestamped section (ISO 8601 format)
- **Merge** — Integrate new findings into existing sections
- **Replace** — Overwrite existing research entirely

**Rationale:**
- Research is iterative—users may want to build on previous findings
- Explicit choice prevents accidental data loss
- Timestamps (ISO 8601) provide audit trail for append mode

## Risks / Trade-offs

### Risk 1: Domain Researcher Scope Overlap
**Risk:** Multiple researchers may investigate the same code areas.

**Mitigation:**
- Clear domain boundaries in researcher instructions
- Model = `.model` files only
- Backend = `application/` Java code only
- Frontend = `frontend/` TypeScript/React only
- Overlap is acceptable—aggregation deduplicates

### Risk 2: Skill Loading Failures
**Risk:** Missing or malformed skill files cause agent spawn failures.

**Mitigation:**
- Template generation validates skill file existence
- Skills use defensive defaults (empty content = no-op)
- Error messages include skill path for debugging

### Risk 3: Aggregation Complexity
**Risk:** Command aggregation logic may struggle to create coherent aggregate.

**Mitigation:**
- Domain files use consistent structure (same sections)
- Aggregation is link-based, not content duplication
- Command reads all domain files before creating aggregate

### Risk 4: Guard Hook Performance
**Risk:** PreToolUse hooks add latency to every tool call.

**Mitigation:**
- Guards use simple regex matching (no heavy computation)
- Exit immediately on allow (exit 0) to minimize overhead

## Migration Plan

**No migration required**—this is a new feature addition.

**Rollout Steps:**
1. Add template files to `judo-esm-fullstack-project-template-root/src/main/resources/`:
   - `.claude/skills/judospec-research/SKILL.md.hbs`
   - `.claude/skills/judospec-research/script.py.hbs`
   - `.claude/rules/xml-rule.md.hbs`
   - `.claude/agents/judo-*-researcher.md.hbs` (3 agents)
   - `.claude/hooks/guards/*-researcher-guard.py.hbs` (3 hooks)
   - `.claude/hooks/logging/agent-logger.py.hbs`
   - `.claude/hooks/decisions/format-agent-decision.py.hbs`
   - `judospec/state.md.hbs`
2. Register templates in `fullstack-project.yaml`
3. Build template: `mvn clean install`
4. Consumer projects regenerate to pick up new skill
5. Users run `/judospec:research` with topic to start exploring

**Rollback:**
- Remove template registrations from `fullstack-project.yaml`
- Consumer projects regenerate without JUDOSPEC files

## Open Questions

1. **Parallel vs Sequential**: Should domain researchers run in parallel (faster) or sequential (simpler orchestration)?
   - *Decision:* Parallel—orchestrator spawns applicable domain researchers, waits for all, then aggregates.

2. **Content Detection**: How does orchestrator know which domains have content worth researching?
   - *Decision:* Skill detects project content before spawning. Only spawn researchers for domains with content.

3. **Research Refinement**: If user runs `/judospec:research` again with new topic, append or replace?
   - *Decision:* Prompt user—offer append, merge, or replace options.

4. **Empty Project Handling**: What happens when a project has no model, backend, or frontend customizations?
   - *Decision:* Skill prompts user for functional spec path and produces research.md summarizing the spec. No researchers spawned.

5. **Agent Identity Detection**: How do guard hooks know which agent is calling them?
   - *Decision:* Not needed—per-agent hooks eliminate identity detection. Each hook has hardcoded allowed paths.

6. **Partial Failure**: What happens if some researchers succeed and others fail?
   - *Decision:* Proceed with successful results, note failures in research.md, print errors for visibility. Failed agents may include `delegate_to` self for auto-retry.
