## Why

The JUDO ESM fullstack template needs to support the JUDOSPEC spec-driven development workflow. The `/judospec:research` skill is the first phase of this pipeline—it enables users to explore existing JUDO codebases, understand model structures, and document findings before committing to changes. Unlike generic exploration, we **know JUDO project structure** and can leverage domain-specific researchers with preloaded knowledge.

## What Changes

- **New skill**: `/judospec:research` skill with `SKILL.md` + `script.py` for iterative codebase exploration
- **New agents**: Domain-specific researcher agents (model, backend, frontend) spawned conditionally based on project content
- **New hooks**: Per-agent guard hooks, logging hooks (`agent-logger.py`), and decision capture hooks (`format-agent-decision.py`)
- **New rule**: `.claude/rules/xml-rule.md` defining the XML delegation protocol (embeddable via `@.claude/rules/xml-rule.md`)
- **Skill integration**: Domain-specific skills preloaded per researcher (e.g., `judo-frontend-docs` for frontend researcher)
- **State management**: Integration with `judospec/state.md` for tracking research phase
- **Output artifacts**: Domain-specific `.md` files aggregated into `research.md` with links
- **Delegation protocol**: XML `<agent_result>` format for orchestrator-researcher coordination (defined in `xml-rule.md`)

## Capabilities

### New Capabilities

- `research-skill`: The `/judospec:research` skill definition (`SKILL.md` + `script.py`), including orchestrator logic for detecting project content, conditionally spawning domain researchers in parallel, and aggregating results. Handles empty projects by prompting user for functional spec path.

- `xml-delegation-rule`: The `.claude/rules/xml-rule.md` rule defining the XML `<agent_result>` format and delegation protocol. Embeddable by any skill/agent via `@.claude/rules/xml-rule.md`.

- `model-researcher-agent`: The `judo-model-researcher` agent (sonnet model) with `judo-model-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/model.md`

- `backend-researcher-agent`: The `judo-backend-researcher` agent (sonnet model) with `judo-backend-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/backend.md`

- `frontend-researcher-agent`: The `judo-frontend-researcher` agent (sonnet model) with `judo-frontend-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/frontend.md`

- `researcher-guard-hooks`: Per-agent PreToolUse guard hooks (`model-researcher-guard.py`, `backend-researcher-guard.py`, `frontend-researcher-guard.py`) that enforce read-only access patterns using relative suffix path matching

- `agent-logging-hooks`: PostToolUse logging hooks for capturing agent activity to `.claude/logs/` with session ID grouping

- `agent-decision-hooks`: SubagentStop hooks that format agent completion decisions as XML for orchestrator parsing

- `research-artifact-format`: The `research.md` and domain-specific output format specification including required sections (Affected Domains, Findings, Options, Knowledge References, Spec References, Model Queries)

### Modified Capabilities

*(No existing capabilities are being modified—this is a new feature addition)*

## Impact

**Template Files Affected:**
- New templates in `judo-esm-fullstack-project-template-root/src/main/resources/`:
  - `.claude/skills/judospec-research/SKILL.md.hbs` (skill definition with frontmatter)
  - `.claude/skills/judospec-research/script.py.hbs` (generates directory + scaffold)
  - `.claude/rules/xml-rule.md.hbs` (XML delegation protocol rule)
  - `.claude/agents/judo-model-researcher.md.hbs`
  - `.claude/agents/judo-backend-researcher.md.hbs`
  - `.claude/agents/judo-frontend-researcher.md.hbs`
  - `.claude/hooks/guards/model-researcher-guard.py.hbs`
  - `.claude/hooks/guards/backend-researcher-guard.py.hbs`
  - `.claude/hooks/guards/frontend-researcher-guard.py.hbs`
  - `.claude/hooks/logging/agent-logger.py.hbs`
  - `.claude/hooks/decisions/format-agent-decision.py.hbs`
  - `judospec/state.md.hbs` (initial state template)

**Template Registry:**
- Update `fullstack-project.yaml` to register new template files

**Dependencies:**
- Claude Code hook system (PreToolUse, PostToolUse, SubagentStop events)
- Claude Code skill loading via frontmatter `skills:` field
- Claude Code Task tool for spawning subagents
- Claude Code rule embedding via `@.claude/rules/` syntax

**Consumer Projects:**
- After regeneration, consumer projects will have the `/judospec:research` skill available
- Requires Claude Code with hook support enabled
