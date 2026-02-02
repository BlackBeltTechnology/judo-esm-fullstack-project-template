## Context

This design implements the `/judospec:research` command as the first phase of the JUDOSPEC pipeline. The command follows the **Two-Phase Pattern** documented in the JUDOSPEC architecture: research is iterative exploration that can run multiple times before commitment.

**Current State:** The template generates JUDO applications but lacks AI-assisted development workflows. Users must manually explore codebases.

**Key Insight: We Know JUDO Project Structure**

Unlike generic codebase exploration, we are targeting **JUDO framework projects exclusively**. This means:
- We know exactly where model files live (`model/*.model`)
- We know where backend code lives (`application/`, interceptors, services)
- We know where frontend code lives (`frontend/`, React components, hooks)
- We know what skills/docs apply to each domain

This enables **domain-specific researchers** with preloaded knowledge, not generic exploration.

**Constraints:**
- Claude Code subagents cannot spawn other subagents—only the orchestrator (command) can spawn
- Context is finite (quality degrades above 50% fill); agents need fresh 200k context each
- Hooks enforce permissions at tool-use time, not at agent spawn time
- Template files use Handlebars (`.hbs`) and must integrate with existing `fullstack-project.yaml` registry

**Stakeholders:**
- Template maintainers (add/modify template files)
- Consumer project developers (use the research command)
- JUDOSPEC workflow (produces `research.md` consumed by proposal phase)

## Goals / Non-Goals

**Goals:**
- Implement `/judospec:research` command that orchestrates domain-specific researchers
- Enable parallel research across model, backend, and frontend domains
- Produce aggregated `research.md` with links to domain-specific findings
- Use skills for domain knowledge (no delegation to other agent types during research)
- Enforce read-only access patterns through guard hooks
- Stay within research phase—blocked operations delegate to other researchers, not other phases

**Non-Goals:**
- Implementing `/judospec:proposal`, `/judospec:apply`, or `/judospec:archive` commands (future changes)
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
| `judo-domain-researcher` | `judo-model-cli-readonly` | `research.md` (aggregate) | Coordinates and links to domain files |

**Rationale:**
- We **know** JUDO project structure—leverage this instead of generic exploration
- Each researcher has domain-specific docs preloaded (no skill loading overhead)
- Parallel research: orchestrator spawns multiple domain researchers concurrently
- Aggregation: coordinating researcher creates unified `research.md` with links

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

### Decision 4: Blocked Edit → Delegate to Another Researcher

**Choice:** When a researcher is blocked on Edit, it delegates to another researcher (stays in research phase), NOT to `judo-change-architect`.

```python
# researcher-guard.py outputs to stderr when Edit blocked
<hook_response>
  <decision>block</decision>
  <reason>Edit not allowed for researcher - document findings instead</reason>
  <delegate_to>judo-domain-researcher</delegate_to>
</hook_response>
```

**Rationale:**
- Research phase must complete before moving to proposal phase
- If a researcher can't edit, it should document the finding for another researcher to investigate
- Delegating to architect would prematurely exit research
- "Stay in your lane": researchers research, architects design

**Alternatives Considered:**
- Delegate to judo-change-architect → Rejected: breaks phase boundaries
- No delegation, just block → Rejected: loses context about what needs documenting

### Decision 5: Aggregated Research with Domain Links

**Choice:** Research output is split into domain files, then aggregated with links.

```
judospec/changes/<id>/
├── research.md          # Aggregate with links to domain files
└── research/
    ├── model.md         # judo-model-researcher output
    ├── backend.md       # judo-backend-researcher output
    └── frontend.md      # judo-frontend-researcher output
```

**Aggregate research.md structure:**
```markdown
## Summary
[High-level overview from coordinating researcher]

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
See detailed findings: [research/frontend.md](research/frontend.md)
- Component patterns: Uses MUI components
- Hook patterns: useCustomer, useValidation
```

**Rationale:**
- Parallel research: domain researchers write concurrently without conflicts
- Link-based aggregation: keeps aggregate small, details accessible
- Downstream agents can read aggregate OR drill into specific domains
- Aligns with "context is finite" principle—don't dump everything into one file

**Alternatives Considered:**
- Single monolithic research.md → Rejected: too large, blocks parallel research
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
  <delegate_to>judo-domain-researcher</delegate_to>
  <reason>Frontend research complete, aggregate findings</reason>
</agent_result>
```

**Rationale:**
- Structured format enables deterministic routing decisions
- `delegate_to` suggests next researcher (orchestrator decides)
- Artifacts list tracks which files were produced
- Status codes (complete/blocked/error) drive orchestrator behavior

**Alternatives Considered:**
- JSON format → Rejected: XML is Claude Code's native hook output format
- Unstructured text → Rejected: unreliable parsing

### Decision 7: Two-Layer Permission Model

**Choice:** Permissions enforced via `disallowedTools` (enforcement) + guard hooks (guidance).

**Enforcement Layer:**
```yaml
# In agent frontmatter
disallowedTools: [Edit]
```

**Guidance Layer:**
```python
# researcher-guard.py outputs to stderr
<hook_response>
  <decision>block</decision>
  <reason>Edit not allowed for researcher - document findings instead</reason>
  <delegate_to>judo-domain-researcher</delegate_to>
</hook_response>
```

**Rationale:**
- `disallowedTools` is a hard block at Claude Code level
- Guard hooks provide helpful delegation hints (to other researchers)
- Separation: enforcement blocks, guidance explains what to do instead

### Decision 8: Hook Output via stderr

**Choice:** Hooks write XML signals to stderr, not stdout.

**Rationale:**
- Separates hook signals from agent regular output
- Orchestrator captures stderr separately for clean parsing
- Prevents signal corruption from agent logs or debug output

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
**Risk:** Coordinating researcher may struggle to create coherent aggregate.

**Mitigation:**
- Domain files use consistent structure (same sections)
- Aggregation is link-based, not content duplication
- Coordinator has full context from all domain files

### Risk 4: Guard Hook Performance
**Risk:** PreToolUse hooks add latency to every tool call.

**Mitigation:**
- Guards use simple regex matching (no heavy computation)
- Exit immediately on allow (exit 0) to minimize overhead

## Migration Plan

**No migration required**—this is a new feature addition.

**Rollout Steps:**
1. Add template files to `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Register templates in `fullstack-project.yaml`
3. Build template: `mvn clean install`
4. Consumer projects regenerate to pick up new command
5. Users run `/judospec:research` with topic to start exploring

**Rollback:**
- Remove template registrations from `fullstack-project.yaml`
- Consumer projects regenerate without JUDOSPEC files

## Open Questions

1. **Parallel vs Sequential**: Should domain researchers run in parallel (faster) or sequential (simpler orchestration)?
   - *Decision:* Parallel—orchestrator spawns all domain researchers, waits for all, then spawns coordinator.

2. **Custom Hook Detection**: How does orchestrator know if project has custom hooks/interceptors to research?
   - *Decision:* Always spawn all domain researchers—they report "no findings" if domain is empty.

3. **Research Refinement**: If user runs `/judospec:research` again with new topic, append or replace?
   - *Decision:* Append—research is iterative. Clear with new change ID.
