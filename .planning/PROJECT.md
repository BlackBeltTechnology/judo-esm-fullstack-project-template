# JUDOSPEC Workflow Completion

## What This Is

A Claude Code agent orchestration system ("JUDOSPEC") for JUDO ESM fullstack projects. It provides a structured pipeline — research, proposal, apply, verify, archive — where sandboxed orchestrator commands coordinate specialized subagents (researchers, developers, testers) with guard hooks, context injection, file tracking, and output format validation. The system is embedded as Handlebars templates (`.hbs`) in the JUDO ESM Fullstack Project Template and generated into consumer projects.

As of v1.0, the full execution pipeline is functional: `/judospec:proposal` produces execution plans from research, `/judospec:apply` runs wave execution with model finalization, verification (4 supervision levels), backpropagation retry (3x max), and git delegation.

## Core Value

Structured, safe agent orchestration — sandboxed commands coordinate domain-specific agents with guard hooks (fail-closed), output validators, and context injection, ensuring changes flow reliably from research through implementation and verification.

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
- ✓ Guard hook hardening — All guards fail closed with sys.exit(2), convention documented — v1.0
- ✓ `/judospec:proposal` command — Orchestrator sandbox delegating to proposal-writer with research gate — v1.0
- ✓ `judo-proposal-writer` agent — Produces proposal.md + tasks.md (YAML) with T-FINALIZE sentinel — v1.0
- ✓ `judo-verifier` agent — Reads acceptance criteria, queries model/build state, writes verification.md — v1.0
- ✓ `judo-change-backpropagator` agent — Appends fix tasks to tasks.md, gap fixes to proposal.md — v1.0
- ✓ `judo-git-manager` agent — Branch-aware commit delegation with policy enforcement — v1.0
- ✓ Model-designer guard — Blocks Write/Edit, allows Bash for CLI mutation — v1.0
- ✓ `/judospec:apply` command — Wave execution, model finalize, verification, backpropagation, git delegation — v1.0
- ✓ Model finalize sequence — T-FINALIZE sentinel triggers validate/transform/save/build with cascade failure — v1.0
- ✓ Verification supervision levels — 0=auto, 1=errors-only, 2=phase-boundary, 3=debug/manual — v1.0
- ✓ Backpropagation retry cap — 3x max with escalation, supervision-gated — v1.0
- ✓ Pipeline output format validators — 5 PostToolUse hooks for all pipeline agents — v1.0
- ✓ Template registration — All 23 templates registered in fullstack-project.yaml — v1.0

### Active

- [ ] Per-agent XML schemas with verbose field descriptions (Phase 6, deferred from v1.0)
- [ ] Dynamic format-agent-decision.py validation via `--output-fields` frontmatter attribute
- [ ] @-path command integration for piping agent XML output downstream
- [ ] Enhance `/judospec:resume` with rich per-change status display
- [ ] Rename `judo-help` → `judospec:help` with workflow guidance
- [ ] Wire `judo-e2e-testing` agent into apply command's agent roster
- [ ] Remove `judo-deployment` agent — dead code
- [ ] Decide on unassigned utility skills (`judo-domain-docs`, `judo-agent-documenter`)
- [ ] Settings consumption — commands document max_concurrent/max_iterations but don't read settings.json
- [ ] Lifecycle hook git-manager integration (WIP #14 in phase-complete.py and archive-change.py)

### Out of Scope

- Consumer-side runtime features — this project is template-level only
- New agent domains — focus on completing existing pipeline, not adding new agent types
- UI/dashboard for pipeline status — CLI output is sufficient
- Multi-model orchestration — single model profile per session is enough
- Offline mode — agent orchestration requires Claude API connectivity
- Automatic branch creation by git-manager — human-intent decision, agent only commits on existing branches
- Full pipeline replay — expensive, wasteful; individual phase re-entry preferred

## Context

Shipped v1.0 with 28 commits across 39 files (+4,589 / -1,114 lines).
Tech stack: Handlebars templates (.hbs), Python hooks, YAML configuration (fullstack-project.yaml).
All implementation under `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`.

**Agent inventory (v1.0):**
- 7 pipeline agents: 3 researchers, model-designer, backend-developer, frontend-developer, integration-testing
- 4 new agents: proposal-writer, verifier, backpropagator, git-manager
- 8 guard hooks (fail-closed), 7 validator hooks (fail-open), context injection, file tracking, decision formatting

**Known tech debt:** Settings documentation mismatch (commands reference settings they don't read), lifecycle hook WIP #14 comments (git-manager integration deferred).

## Constraints

- **Tech stack**: Handlebars templates (.hbs), Python hooks, YAML configuration — must match existing patterns
- **Architecture**: Command Orchestrator Sandbox — new commands MUST follow the established pattern (no Read/Write/Edit in commands)
- **Testing**: Template changes require `mvn clean install` build + consumer project testing
- **Compatibility**: Templates must generate valid Claude Code configuration (agents, commands, skills, hooks)
- **Hook API**: `agents.default_timeout` has no hook API for enforcement — aspirational only

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Command Orchestrator Sandbox | Commands coordinate, never read/write — clean separation | ✓ Good — all 4 commands (research, proposal, apply, resume) follow pattern consistently |
| sys.exit(2) for guard blocking | Simpler than JSON permissionDecision, officially documented | ✓ Good — all 8 guards use this, no compatibility issues |
| Verification as subagent (not command) | User never runs verify directly; it's part of the apply loop | ✓ Good — tight coupling to apply context avoids data passing overhead |
| Task-based wave execution for apply | Claude Code's TaskCreate/blockedBy already supports parallel deps | ✓ Good — native dependency resolution, no custom scheduler needed |
| Backpropagator with 3-retry cap | Prevents infinite loops on architectural gaps | ✓ Good — clean escalation to user after max retries |
| judo-git-manager for commits | Smart branch-aware delegation replaces direct auto-commit | ✓ Good — branch policy enforcement prevents accidental main commits |
| Option A for apply: full orchestration body | Apply becomes the execution engine for the entire pipeline | ✓ Good — single command handles all 10 steps, no fragmentation |
| Validators fail open (exit 0 on parse error) | Unlike guards, validators shouldn't waste tokens on unhelpful errors | ✓ Good — agents get immediate feedback on format issues, no false blocks |
| T-FINALIZE sentinel for model finalize | Native TaskCreate dependency resolution triggers finalize at correct time | ✓ Good — no custom scheduling, cascade failure works naturally |
| Phase 6 deferred to v2 | XML schemas enhance output quality but aren't needed for pipeline function | — Pending (v2) |

---
*Last updated: 2026-02-11 after v1.0 milestone*
