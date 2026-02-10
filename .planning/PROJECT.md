# JUDOSPEC Workflow Completion

## What This Is

A Claude Code agent orchestration system ("JUDOSPEC") for JUDO ESM fullstack projects. It provides a structured pipeline — research, proposal, apply, verify, archive — where sandboxed orchestrator commands coordinate specialized subagents (researchers, developers, testers) with guard hooks, context injection, and file tracking. The system is embedded as Handlebars templates (`.hbs`) in the JUDO ESM Fullstack Project Template and generated into consumer projects.

## Core Value

Complete the JUDOSPEC execution pipeline so changes flow from research through proposal, apply (wave execution), verification, and archive — making the full agent-driven development workflow functional end-to-end.

## Requirements

### Validated

- ✓ Research pipeline — 3 parallel researchers + summarizer with guard hooks, context injection — existing
- ✓ Session resume — Clone & Hydrate task restoration with Task unblocked — existing
- ✓ Session registry — Schema, self-healing, concurrent writes — existing
- ✓ File tracking — PostToolUse hook on developer agents + summarizer — existing
- ✓ Context injection — PreToolUse hook auto-injects @path refs for active change — existing
- ✓ Researcher guard hooks — Bash whitelist + write path enforcement on all 3 researchers — existing
- ✓ Mermaid diagram pipeline — inject/strip/whole-model hooks on CLI skills — existing
- ✓ Agent decision formatting — SubagentStop XML output for JUDOSPEC agents — existing
- ✓ Workflow settings — settings.json consumed by hooks and commands — existing
- ✓ Orchestrator sandbox pattern — Commands delegate via Task, never read/write directly — existing
- ✓ Phase context tracking — Registry columns + resume context injection — existing
- ✓ Task fetcher script — Registry lookup, native storage parsing, topological sort — existing

### Active

- [ ] `/judospec:apply` command body — wave execution + verify + fix loop (WIP #4, P1)
- [ ] `/judospec:proposal` command + judo-proposal-writer agent (WIP #5, P2)
- [ ] `judo-verifier` agent — spawned by apply for verification (WIP #3, P2)
- [ ] `judo-change-backpropagator` agent — fix loop after verification failure (WIP #19, P2)
- [ ] `judo-git-manager` agent — smart commit delegation with branch policy (WIP #14, P2)
- [ ] Model finalize sequence within apply (WIP #20, P2)
- [ ] Guard hook for `judo-model-designer` — block Write/Edit (WIP #8, P2)
- [ ] Track model-designer CLI mutations in registry (WIP #9, P2)
- [ ] `get_change_artifacts.py` script (WIP #2, P2)
- [ ] Enhance `/judospec:resume` with rich status display (WIP #15, P2)
- [ ] Rename `judo-help` → `judospec:help` with workflow guidance (WIP #18, P2)
- [ ] Wire `judo-e2e-testing` agent into a command (WIP #16, P3)
- [ ] Remove `judo-deployment` agent — dead code (WIP #7, P3)
- [ ] Decide on unassigned utility skills (WIP #17, P3)

### Out of Scope

- Consumer-side runtime features — this project is template-level only
- New agent domains — focus on completing existing pipeline, not adding new agent types
- UI/dashboard for pipeline status — CLI output is sufficient
- Multi-model orchestration — single model profile per session is enough

## Context

- All implementation lives in `.hbs` Handlebars templates under `judo-esm-fullstack-project-template-root/src/main/resources/`
- New templates must be registered in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- Guard hooks are Python scripts that read JSON from stdin, exit 0 to allow, exit 1 to block
- Agent frontmatter `matcher:` uses regex — `"Bash|Write"` fires for both tools
- The Command Orchestrator Sandbox pattern is established: commands use `disallowedTools: [Read, Write, Edit]` and delegate via `Task` with `@path` injection
- Existing codebase map available at `.planning/codebase/`
- OpenSpec state document tracks all WIP items with detailed design notes

## Constraints

- **Tech stack**: Handlebars templates (.hbs), Python hooks, YAML configuration — must match existing patterns
- **Architecture**: Command Orchestrator Sandbox — new commands MUST follow the established pattern (no Read/Write/Edit in commands)
- **Testing**: Template changes require `mvn clean install` build + consumer project testing
- **Compatibility**: Templates must generate valid Claude Code configuration (agents, commands, skills, hooks)
- **Hook API**: `agents.default_timeout` has no hook API for enforcement — aspirational only

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Command Orchestrator Sandbox | Commands coordinate, never read/write — clean separation | ✓ Good |
| Verification as subagent (not command) | User never runs verify directly; it's part of the apply loop | — Pending |
| Task-based wave execution for apply | Claude Code's TaskCreate/blockedBy already supports parallel deps | — Pending |
| Backpropagator with 3-retry cap | Prevents infinite loops on architectural gaps | — Pending |
| judo-git-manager for commits | Smart branch-aware delegation replaces direct auto-commit | — Pending |
| Option A for apply: full orchestration body | Apply becomes the execution engine for the entire pipeline | — Pending |

---
*Last updated: 2026-02-10 after initialization*
