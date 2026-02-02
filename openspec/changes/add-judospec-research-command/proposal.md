## Why

The JUDO ESM fullstack template needs to support the JUDOSPEC spec-driven development workflow. The `/judospec:research` command is the first phase of this pipeline—it enables users to explore existing JUDO codebases, understand model structures, and document findings before committing to changes. Unlike generic exploration, we **know JUDO project structure** and can leverage domain-specific researchers with preloaded knowledge.

## What Changes

- **New command**: `/judospec:research` slash command for iterative codebase exploration
- **New agents**: Domain-specific researcher agents (model, backend, frontend) plus coordinating researcher
- **New hooks**: Guard hooks (`researcher-guard.py`), logging hooks (`agent-logger.py`), and decision capture hooks (`format-agent-decision.py`)
- **Skill integration**: Domain-specific skills preloaded per researcher (e.g., `judo-frontend-docs` for frontend researcher)
- **State management**: Integration with `judospec/state.md` for tracking research phase
- **Output artifacts**: Domain-specific `.md` files aggregated into `research.md` with links
- **Delegation protocol**: XML `<agent_result>` format for orchestrator-researcher coordination (within research phase only)

## Capabilities

### New Capabilities

- `research-command`: The `/judospec:research` slash command definition, including orchestrator logic for spawning domain researchers in parallel, waiting for completion, then spawning coordinator to aggregate

- `model-researcher-agent`: The `judo-model-researcher` agent (sonnet model) with `judo-model-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/model.md`

- `backend-researcher-agent`: The `judo-backend-researcher` agent (sonnet model) with `judo-backend-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/backend.md`

- `frontend-researcher-agent`: The `judo-frontend-researcher` agent (sonnet model) with `judo-frontend-docs` and `judo-model-cli-readonly` skills preloaded, outputs to `research/frontend.md`

- `domain-researcher-agent`: The `judo-domain-researcher` coordinating agent (sonnet model) with `judo-model-cli-readonly` skill, creates aggregate `research.md` with links to domain files

- `researcher-guard-hooks`: PreToolUse guard hooks that enforce read-only access patterns and delegate to other researchers (not other phases) when blocked

- `agent-logging-hooks`: PostToolUse logging hooks for capturing agent activity to `.claude/logs/` with session ID grouping

- `agent-decision-hooks`: SubagentStop hooks that format agent completion decisions as XML for orchestrator parsing

- `research-artifact-format`: The `research.md` and domain-specific output format specification including required sections (Affected Domains, Findings, Options, Knowledge References, Spec References, Model Queries)

### Modified Capabilities

*(No existing capabilities are being modified—this is a new feature addition)*

## Impact

**Template Files Affected:**
- New templates in `judo-esm-fullstack-project-template-root/src/main/resources/`:
  - `.claude/commands/judospec/research.md.hbs`
  - `.claude/agents/judo-model-researcher.md.hbs`
  - `.claude/agents/judo-backend-researcher.md.hbs`
  - `.claude/agents/judo-frontend-researcher.md.hbs`
  - `.claude/agents/judo-domain-researcher.md.hbs`
  - `.claude/hooks/guards/researcher-guard.py.hbs`
  - `.claude/hooks/logging/agent-logger.py.hbs`
  - `.claude/hooks/decisions/format-agent-decision.py.hbs`
  - `.claude/skills/judo-model-cli-readonly.yaml.hbs`
  - `.claude/skills/judo-model-docs.yaml.hbs`
  - `.claude/skills/judo-backend-docs.yaml.hbs`
  - `.claude/skills/judo-frontend-docs.yaml.hbs`
  - `judospec/state.md.hbs` (initial state template)

**Template Registry:**
- Update `fullstack-project.yaml` to register new template files

**Dependencies:**
- Claude Code hook system (PreToolUse, PostToolUse, SubagentStop events)
- Claude Code skill loading via frontmatter `skills:` field
- Claude Code Task tool for spawning subagents

**Consumer Projects:**
- After regeneration, consumer projects will have the `/judospec:research` command available
- Requires Claude Code with hook support enabled
