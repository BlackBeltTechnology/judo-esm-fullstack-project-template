# JUDOSPEC Workflow Completion

## What This Is

A Claude Code agent orchestration system ("JUDOSPEC") for JUDO ESM fullstack projects. It provides a structured pipeline — research, proposal, apply, verify, archive — where sandboxed orchestrator commands coordinate specialized subagents (researchers, developers, testers) with guard hooks, context injection, file tracking, and XML-validated output. The system is embedded as Handlebars templates (`.hbs`) in the JUDO ESM Fullstack Project Template and generated into consumer projects.

As of v2.0, agents are self-describing via per-agent XML schemas with `--output-fields` validation, orchestrators parse structured XML instead of pattern-matching text, and an intelligent meta-agent (AGENTS.md) routes requests by scope — mini-apply for small changes, full pipeline for large. The system includes 8 commands (`research`, `proposal`, `apply`, `resume`, `archive`, `config`, `discuss`, `help`), 20 pipeline agents (including blueprint searcher, web researcher, and external developer), and a consolidated registry.db backend with no file-based state. Research supports incremental append mode with delta tracking, the discuss command uses priority-based question flow with single finalization dispatch, and the full blueprint catalog pipeline provides domain intelligence with layered access control.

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
- ✓ Per-agent XML schemas — 15 agents with `--output-fields` and `## Output Schema` sections — v1.1
- ✓ Generic XML validator — `format-agent-decision.py` as pure validator with `--output-fields` CLI — v1.1
- ✓ Schema-aware orchestrators — apply/research/proposal parse structured XML fields inline — v1.1
- ✓ AGENTS.md meta-agent — intelligent entry point with scope routing and mini-apply — v1.1
- ✓ Model tier propagation — 3-tier system (reasoning/implementation/utility) with settings.json — v1.1
- ✓ Enhanced resume — rich per-change status dashboard with "just checking" exit option — v1.1
- ✓ E2E testing integration — `judo-e2e-testing` in apply roster with backend pre-flight — v1.1
- ✓ Permission migration — `allowed-tools:` replaces `disallowedTools` across all commands/agents — v1.1
- ✓ Dead code cleanup — `judo-deployment` removed, settings audit complete, lifecycle hooks standardized — v1.1
- ✓ Guard hook standardization — XML `<denial>` format via centralized `block_response()` — v1.1
- ✓ Registry consolidation — meta.json/state.md eliminated, unified on registry.db — v1.1
- ✓ Archive enhancement — judo-archiver/summarizer agents, keep-a-changelog format — v1.1
- ✓ Orchestrator DRY refactoring — shared rule files (task-protocol, xml-rule dispatch) — v1.1
- ✓ File lifecycle management — `template_manager.py` with MANIFEST, validate/scaffold, FILL markers — v1.1
- ✓ Apply `--resume` flag — durable task state, pending-only execution, resume simplified to status viewer — v1.1
- ✓ Pipeline correction — `/judospec:discuss` for design Q&A, backpropagation-on-resume, proposal scaffolding — v1.1
- ~✓ Runtime model override — TIER-03 modified: build-time frontmatter + resolve_tier.py (Task tool `model` parameter broken in Claude Code) — v1.1
- ✓ Build delegation — only judo-verifier builds; all developer guards block `./judo.sh build`; apply orchestrator dispatches verifier before E2E — v1.2
- ✓ CLI autodetect — model-designer detects missing CLI jar with user guidance; config command 2-call flow with multiSelect — v1.2
- ✓ Web researcher agent — judo-web-researcher with WebFetch/WebSearch, fail-closed guard, prefix-based validator, integrated into research pipeline with auto-detect-confirm-dispatch pattern — v1.2
- ✓ Research incrementality — append-only mode with delta script (files_touched + git changes), targeted domain selection via multiSelect, ## Files Analyzed in all researchers — v1.2
- ✓ Discuss auto-research — priority-based question flow (high/low), single finalization dispatch with proposal-writer self-answers, Source attribution, override gate — v1.2
- ✓ External developer agent — judo-external-developer with Bash whitelist guard, JUDO blocklist, context_files.py directory suffix glob, pipeline integration (proposal-writer gate rule, backpropagator mapping, YAML registry) — v1.2
- ✓ Blueprint catalog infrastructure — sparse-clone fetch via ensure_blueprint_cache.py lazy-fetch, query-catalog.py with list/get/describe/search, .blueprint-cache/ gitignored — v2.0
- ✓ Blueprint searcher agent — judo-blueprint-searcher with 3-pass strategy, proposal command dispatch, structured XML with per-blueprint domains — v2.0
- ✓ Proposal-writer blueprint wiring — guarded Bash for query-catalog.py get, per-blueprint sequential workflow, optional blueprints: field in tasks.md — v2.0
- ✓ Developer blueprint access — domain-specific layer querying (model/backend/frontend), best-practices auto-discovery, shared blueprint-rule.md — v2.0
- ✓ Verifier + summary blueprint tracking — 5-column verification table, backpropagator re-read commands, generate_summary.py blueprint extraction into frontmatter — v2.0
- ✓ Zero-direct-file-access enforcement — shared guard functions in guard_common.py, all 16 guards enforce .blueprint-cache/ block, describe/search replace Read/Grep — v2.0

### Active

### Out of Scope

- Consumer-side runtime features — this project is template-level only
- UI/dashboard for pipeline status — CLI output is sufficient
- Offline mode — agent orchestration requires Claude API connectivity
- Automatic branch creation by git-manager — human-intent decision, agent only commits on existing branches
- Full pipeline replay — expensive, wasteful; `--resume` enables individual re-entry
- Full E2E schema extensions (10 fields per test agent) — core test_results + failures sufficient; battle-test E2E agent first
- Agent-to-agent direct communication — breaks orchestrator sandbox; commands must mediate
- XML schema versioning — single template version generates all components; schema changes are template changes
- Dynamic model tier switching at runtime — Task tool model parameter broken in Claude Code; build-time frontmatter sufficient
- Automatic schema migration tooling — single-use meta-tool; manual updates guided by design documents

## Context

Shipped v2.0 with 21 feat commits across 84 files (+11,918 / -161 lines).
Tech stack: Handlebars templates (.hbs), Python hooks/scripts, YAML configuration (fullstack-project.yaml).
All implementation under `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`.

**Agent inventory (v2.0):**
- 20 pipeline agents: 3 domain researchers + 1 web researcher, summarizer, model-designer, backend-developer, frontend-developer, external-developer, blueprint-searcher, integration-testing, e2e-testing, proposal-writer, verifier, backpropagator, git-manager, summarizer (archive), archiver
- 8 orchestrator commands: research, proposal, apply, resume, archive, config, discuss, help
- 16 per-agent guard hooks (fail-closed) with shared guard_common.py functions, generic XML validator (fail-open), context injection, file tracking
- Consolidated registry.db backend (no meta.json, no state.md)
- Shared rule files: task-protocol.md, xml-rule.md (agent dispatch protocol), templating-rule.md, blueprint-rule.md
- Template lifecycle: template_manager.py with MANIFEST, validate/scaffold/probe, FILL markers
- Research delta tracking: research_delta.py with prefix-based domain classification
- Context injection: context_files.py with directory suffix glob convention for dynamic file sets
- Blueprint catalog: query-catalog.py (list/get/describe/search), ensure_blueprint_cache.py (lazy sparse-clone), layered access model enforced by guards

**Known tech debt:**
- TIER-03: Task tool model parameter workaround (build-time frontmatter instead of runtime override)
- DRY-02/DRY-04: arg-resolution.md and file-validation.md deleted post-v1.1 (content inlined back)
- template_manager.py scaffold() not tested end-to-end at runtime (indirect validation via Phase 22 usage)

## Constraints

- **Tech stack**: Handlebars templates (.hbs), Python hooks, YAML configuration — must match existing patterns
- **Architecture**: Command Orchestrator Sandbox — new commands MUST follow the established pattern (no Read/Write/Edit in commands)
- **Testing**: Template changes require `mvn clean install` build + consumer project testing
- **Compatibility**: Templates must generate valid Claude Code configuration (agents, commands, skills, hooks)
- **Hook API**: `agents.default_timeout` has no hook API for enforcement — aspirational only
- **Zero inline Python**: All commands must delegate Python logic to `.claude/scripts/` (convention established Phase 13)

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Command Orchestrator Sandbox | Commands coordinate, never read/write — clean separation | ✓ Good — all 8 commands follow pattern consistently |
| sys.exit(2) for guard blocking | Simpler than JSON permissionDecision, officially documented | ✓ Good — all 17+ guards use this, no compatibility issues |
| Verification as subagent (not command) | User never runs verify directly; it's part of the apply loop | ✓ Good — tight coupling to apply context avoids data passing overhead |
| Task-based wave execution for apply | Claude Code's TaskCreate/blockedBy already supports parallel deps | ✓ Good — native dependency resolution, no custom scheduler needed |
| Gap-comparison loop detection | Replaced counter-based retry cap with normalized gap text comparison | ✓ Good — detects semantic stalls, not just iteration count |
| judo-git-manager for commits | Smart branch-aware delegation replaces direct auto-commit | ✓ Good — branch policy enforcement prevents accidental main commits |
| Option A for apply: full orchestration body | Apply becomes the execution engine for the entire pipeline | ✓ Good — single command handles all steps, no fragmentation |
| Validators fail open (exit 0 on parse error) | Unlike guards, validators shouldn't waste tokens on unhelpful errors | ✓ Good — agents get immediate feedback on format issues, no false blocks |
| T-FINALIZE sentinel for model finalize | Native TaskCreate dependency resolution triggers finalize at correct time | ✓ Good — no custom scheduling, cascade failure works naturally |
| Decentralized XML schemas (--output-fields) | Each agent declares its own fields; no centralized registry | ✓ Good — scales naturally, no coordination overhead |
| AGENTS.md as main entry point | Single intelligent triage point replaces separate help; scope-checks before routing | ✓ Good — routes small changes to mini-apply, large to full pipeline |
| Build-time model tiers (not runtime) | Task tool model parameter broken in Claude Code; frontmatter is source of truth | ⚠️ Revisit — workaround; watch for Claude Code Task tool model fix |
| Registry.db as single source of truth | Eliminated meta.json and state.md; all state in SQLite | ✓ Good — atomic operations, no file-based race conditions |
| XML denial protocol for hook communication | Guards emit structured `<denial>` with `<delegate_to>` for orchestrator handling | ✓ Good — consistent, parseable hook-to-command communication |
| Shared rule files for orchestrator patterns | task-protocol.md and xml-rule.md dispatch section reduce duplication | ✓ Good — new commands get boilerplate via @ references |
| Template lifecycle via template_manager.py | Single script with MANIFEST for validate/scaffold; FILL markers for LLM | ✓ Good — consistent file creation across 7+ callers |
| /judospec:discuss for design Q&A | Pre-proposal and post-proposal modes for interactive clarification | ✓ Good — fills GAP markers, prevents proposal assumptions |
| Build-only-verifier policy | All developer agents blocked from builds by guards; verifier builds before E2E | ✓ Good — consistent enforcement, no agent confusion about build responsibility |
| Prefix-based validator matching | Web research files have dynamic slugs; prefix check before endswith loop | ✓ Good — handles dynamic filenames without hardcoded patterns |
| Auto-detect-confirm-dispatch for web research | Scan topic text, AskUserQuestion multiSelect, spawn per-topic in parallel | ✓ Good — user controls which external topics get researched |
| Glob-based web file probe | Skip web MANIFEST entries (have {slug}), glob web-*.md instead | ✓ Good — avoids slug enumeration at probe time |
| Prefix-based delta classification | research_delta.py maps paths by prefix (model/, application/, frontend/src/) | ✓ Good — deterministic domain routing, no ambiguity |
| Files Analyzed section in researchers | Append-safe section heading (## for replace, ### for append) enables delta tracking | ✓ Good — future deltas compare against explicit file lists |
| Unified domain+web multiSelect | Single AskUserQuestion merges domain researchers and web topics | ✓ Good — one interaction for all research dispatch decisions |
| Priority-based question flow in discuss | High-priority first (architecture, entity, data-flow), low-priority batch delegation | ✓ Good — users answer what matters, delegate cosmetic choices |
| Single finalization dispatch | Replaces per-category iteration; 2 dispatches vs N+1 | ✓ Good — fewer LLM calls, all decisions in one context |
| Override gate for Claude's decisions | multiSelect review after finalization; re-dispatch on override | ✓ Good — user retains control without answering everything upfront |
| External developer Bash whitelist | 14-command whitelist + JUDO blocklist (defense-in-depth vs blocklist-only) | ✓ Good — fail-closed by default, explicit allow for safe commands |
| Directory suffix glob convention | context_files.py entries ending with `/` glob `*.md` at runtime | ✓ Good — dynamic file sets without hardcoded names |
| External developer gate rule | Proposal-writer only assigns judo-external-developer when research/web/ exists | ✓ Good — autonomous dispatch, no user confirmation at task creation |
| SDD alternative subtext at research time only | Research command web options show /opsx and /gsd alternatives; no repeat at proposal/apply | ✓ Good — early guidance without nagging during execution |
| Layered access model for blueprints | Planners see descriptions, developers see domain layer, verifiers see detection+implementation | ✓ Good — information asymmetry by design prevents context overflow |
| Blueprint-searcher as separate agent | Clean separation: searcher selects, proposal-writer wires, developers implement | ✓ Good — each agent has a focused responsibility |
| Lazy-fetch via ensure_blueprint_cache.py | Idempotent Python script replaces judo.sh bash function; no network cost if cache exists | ✓ Good — decoupled from build system, agents call when needed |
| Zero-direct-file-access for .blueprint-cache/ | Shared guard functions block Read/Grep/Glob; agents use query-catalog.py commands | ✓ Good — universal enforcement across all 16 guards |
| PROP-02 deferred to DEV-04 runtime discovery | Developers auto-query best-practices instead of proposal-writer pre-wiring | ✓ Good — simpler proposal, developers discover relevant practices in context |
| SSH URL hardcoded for judo-blueprint fetch | No HTTPS fallback; developers have SSH keys configured | — Pending — may need HTTPS for CI environments |

---
*Last updated: 2026-03-12 after v2.0 milestone shipped*
