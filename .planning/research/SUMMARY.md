# Project Research Summary

**Project:** JUDOSPEC v1.1 XML Schema Additions & Agent Intelligence
**Domain:** Claude Code agent orchestration with structured XML output schemas
**Researched:** 2026-02-12
**Confidence:** HIGH

## Executive Summary

The v1.1 milestone adds structured XML output schemas across 14 JUDOSPEC agents, transforming the execution pipeline from convention-based communication to schema-validated machine-readable data exchange. The recommended approach uses a single schema registry (`agent-schemas.json`) as the single source of truth, with the `format-agent-decision.py` SubagentStop hook serving as the central validation enforcement point. This architecture preserves the existing 4-layer structure (Commands > Agents > Hooks > Infrastructure) while making three critical improvements: (1) agents produce self-describing XML with role-specific fields, (2) orchestrator commands parse structured data instead of pattern-matching text, and (3) model tier propagation enables cost/quality tradeoffs across the agent roster.

The primary risk is schema-agent XML mismatch, where three independent layers (agent templates, validation hooks, orchestrator parsing) define XML expectations that diverge over time. Prevention requires treating these three layers as a single atomic unit: when adding a new XML field, all three must be updated in the same commit. The second major risk is dual XML writer conflict (agent produces XML, hook produces XML), which can be eliminated by making agents the sole XML source and converting the hook to pure validation.

Based on the combined research, the optimal implementation order is: (1) schema foundation with two blocking agents first (verifier for `<gaps>`, model-designer for `<task_id>` and `<build>`), (2) hook intelligence upgrade for schema-aware validation, (3) remaining 12 agents in dependency order, (4) orchestrator schema awareness to consume structured fields. This sequence unblocks the apply pipeline's critical verification and task-tracking capabilities immediately, then scales to full schema coverage incrementally.

## Key Findings

### Recommended Stack

The v1.1 stack adds five new components to the existing v1.0 foundation: per-agent XML schemas, schema-aware validation, meta-agent routing, model tier propagation, and E2E testing integration.

**Core technologies:**
- **Python `xml.etree.ElementTree` (stdlib)**: XML parsing and validation in hooks — zero external dependencies, avoids `lxml` complexity that would require pip installation in Java/Maven projects
- **Custom schema registry (`agent-schemas.json`)**: Per-agent field definitions with types, required flags, and allowed values — single source of truth consumed by format-agent-decision.py and orchestrator documentation
- **Model tier propagation via `settings.json`**: Centralized quality/budget profiles (reasoning=opus, implementation=sonnet, utility=haiku) — enables cost optimization without sacrificing quality on critical agents like verifier and proposal-writer
- **Agent frontmatter `model:` field**: Per-agent model selection (official Claude Code v1.0.57+) — supports aliases (opus, sonnet, haiku, inherit) and full model names
- **SubagentStop hook input `agent_type` field**: Identifies which agent stopped — enables per-agent validation without passing CLI arguments

**Critical version compatibility:**
- `model:` in agent frontmatter requires Claude Code v1.0.57+
- `Task(agent_type)` restriction requires Claude Code v2.1+ (Jan 2026)
- All Python code uses stdlib only (xml.etree.ElementTree, json, pathlib) — no pip dependencies

### Expected Features

**Must have (table stakes):**
- **Per-agent XML schemas for 14 agents** — without customized output fields, orchestrator parses agent responses by hope and convention. Verifier cannot output `<gaps>`, backpropagator cannot output `<new_tasks>`, implementation agents have zero XML. Apply pipeline's wave loop is currently broken.
- **format-agent-decision.py `--output-fields` validation** — per-agent schemas are useless without validation. Hook must expand from 4 researcher agents to all 14 agents and validate against declared field lists.

**Should have (competitive):**
- **Model tier propagation from settings.json** — currently all agents inherit parent model (usually opus). Wastes budget on utility agents (git-manager, researchers) and under-serves reasoning agents (verifier, backpropagator). Tiered assignment saves 40-60% token cost per pipeline run.
- **Orchestrator schema awareness** — commands formulate agent requests with knowledge of what fields agents return. Enables precise XML parsing instead of regex-and-hope.
- **E2E testing integration** — wires the orphaned judo-e2e-testing agent into apply command's wave execution. Proposals can now include E2E test tasks.
- **Rich status display in `/judospec:resume`** — per-change dashboard showing phase, task progress X/Y, files touched, recent decisions, active blockers. Eliminates need for separate status command.

**Defer (v2+):**
- **AGENTS.md.hbs meta-agent** — intelligent entry point that scope-checks requests and routes to full pipeline vs mini-apply. Adds value but pipeline works without it. Complexity is high due to scope detection heuristics.
- **Full E2E schema extensions** — design document identifies 10 additional fields (assertion_type, screenshots, browser metadata, API traces). Core `<test_results>` and `<failures>` are sufficient for v1.1.
- **Backpropagator extensions** — 5 gaps identified (retry metadata, gap-to-fix mapping, dependency validation, fix confidence, model change detection). Implement core `<new_tasks>` only; defer extensions until backpropagator is battle-tested.
- **Pipeline cleanup** — remove judo-deployment dead agent, settings consumption audit, lifecycle hook standardization. Improves maintainability but not blocking.

### Architecture Approach

The v1.1 architecture preserves the existing 4-layer structure (Commands > Agents > Hooks > Infrastructure) because changes are primarily data-shape changes (what XML agents produce) and hook intelligence changes (what format-agent-decision.py validates), not structural changes to pipeline topology.

**Major components:**
1. **Schema Registry (Infrastructure layer)** — `.claude/hooks/judospec/schemas/agent-schemas.json.hbs` consolidates field definitions and per-agent allowlists. Single source of truth consumed by hooks and referenced by orchestrator instructions.
2. **Enhanced format-agent-decision.py (Hook layer)** — upgrades from convention-based artifact mapper to schema-aware XML validator. Reads agent_type from SubagentStop input, loads schema registry, validates XML structure, generates fallback for missing fields. Fails open (exit 0) with warnings, never blocks (exit 2).
3. **Schema-extended agents (Agent layer)** — 14 agent templates add XML output examples matching their field lists. Agents are sole XML source; hooks validate but never generate.
4. **Schema-aware orchestrators (Command layer)** — apply.md.hbs, research.md.hbs, proposal.md.hbs update parsing instructions to extract structured fields (task_id, files_modified, gaps, new_tasks, build, test_results, commit).

**Key architectural decisions:**
- **Single Python module for schema definitions** — one `agent-schemas.json` file contains both field definitions and per-agent allowlists. Follows the `judospec_registry.py` precedent for shared infrastructure modules.
- **Static model assignment over dynamic resolution** — agent `model:` field is hardcoded at template generation time, not resolved at runtime. Runtime override available via `CLAUDE_CODE_SUBAGENT_MODEL` env var for budget mode.
- **xml.etree.ElementTree over lxml/xmlschema** — use Python stdlib to avoid external dependencies in Java/Maven consumer projects. Custom validation logic more maintainable than XSD files.
- **Agents as sole XML source** — convert format-agent-decision.py from generator to pure validator. Eliminates dual XML writer conflict. Agents produce complete XML; hook validates and exits 0 or 2.

### Critical Pitfalls

1. **Schema-Agent XML Mismatch (Validation vs Generation Asymmetry)** — three independent layers (agent templates, validation hooks, orchestrator parsing) define XML expectations that diverge. Prevention: treat as atomic unit, update all three in same commit. Create schema registry first as single source of truth.

2. **Dual XML Writer Problem (Agent + SubagentStop Hook Both Produce XML)** — both agent and format-agent-decision.py produce `<agent_result>` XML. Orchestrator receives duplicate blocks and may parse the wrong one. Prevention: choose ONE strategy (agents are sole XML source), convert hook to pure validator that exits 2 with feedback when XML is malformed.

3. **Handlebars Double-Escaping in Python Hook Templates** — Python hooks use `{}` for dicts/f-strings/JSON, Handlebars interprets as template expressions. Adding `FIELD_SCHEMA` dict to format-agent-decision.py risks escaping hell. Prevention: define schema as JSON file loaded at runtime, never as Python literal in .hbs template. Use json.dumps() for all dict construction, never string templates with literal braces.

4. **Context Window Exhaustion from @-Path Injection Scaling** — inject-change-context.py auto-injects ALL context files into every Task prompt. V1.1 adds verification.md, grows to 1600+ lines per Task. Prevention: add agent-type filtering so agents receive only role-relevant files (backpropagator gets verification.md, model-designer does not).

5. **Breaking Changes to Downstream Consumers via Template Regeneration** — this is a template repository. Changes to settings.json schema, format-agent-decision.py behavior, agent templates break consumers who regenerate without update. Prevention: schema evolution must be backward-compatible, new fields have defaults, use `.get("field", default)` never `["field"]`, test with consumer project after each change.

**Existing v1.0 pitfalls still critical:**
- Wave execution zombie tasks on partial failure (add cascade-fail logic)
- Model finalize sequence runs too early or skips (explicit gate task after ALL model tasks)
- Verification loop becomes infinite retry spiral (track attempt history, progressive escalation)
- Parallel agents create file conflicts (partition file ownership by agent type)

## Implications for Roadmap

Based on research, the optimal implementation order follows a dependency-driven build sequence starting with the schema foundation, then hook intelligence, then critical blocking agents, finally orchestrator updates.

### Phase 1: Schema Foundation & Hook Intelligence
**Rationale:** Schema registry must exist before any agent XML can be validated. The format-agent-decision.py upgrade must happen before agent templates are modified, because the hook needs to handle both old (v1.0 core-only) and new (v1.1 extended) XML gracefully during transition.

**Delivers:**
- Schema registry file (`agent-schemas.json.hbs`) with field definitions and per-agent allowlists
- Enhanced `format-agent-decision.py` that reads schema registry, validates per-agent, and fails open with warnings
- Updated `xml-rule.md.hbs` documenting extension fields
- Build-time validation (py_compile check on generated hooks)

**Addresses:** Pitfall #5 (schema-agent XML mismatch), Pitfall #6 (dual XML writer), Pitfall #7 (Handlebars escaping)

**Research flag:** Standard pattern. Schema definition format specified in design.md lines 402-440. Hook validation pattern follows existing validator hooks.

### Phase 2: Critical Blocker Agents
**Rationale:** Two agents are identified in design documents as CRITICAL blockers preventing apply pipeline from functioning: judo-verifier (missing `<gaps>` breaks verification step) and judo-model-designer (zero XML output breaks wave loop task tracking and finalize).

**Delivers:**
- `judo-verifier.md.hbs` with `<gaps>` and `<verification_results>` XML output
- `judo-model-designer.md.hbs` with `<task_id>`, `<files_modified>`, `<build>`, `<affected_models>` XML output
- Both agents validated by format-agent-decision.py schema registry

**Addresses:** FEATURES.md TS-1 (per-agent XML schemas) for the two highest-priority agents

**Avoids:** Pitfall #2 (model finalize timing), Pitfall #3 (verification infinite retry)

**Research flag:** Medium research needed for model-designer build output parsing. Verifier gap extraction from verification.md is straightforward.

### Phase 3: High-Impact Pipeline Agents
**Rationale:** Wave loop needs task_id and files_modified from implementation agents. Backpropagator needs `<new_tasks>` for fix task creation. These are high-impact but not as critical as Phase 2 blockers.

**Delivers:**
- `judo-backend-developer.md.hbs` and `judo-frontend-developer.md.hbs` with task_id and files_modified XML
- `judo-change-backpropagator.md.hbs` with `<new_tasks>` XML
- Wave loop can now track all task completions and aggregate files for commit

**Addresses:** FEATURES.md TS-1 continuation

**Avoids:** Pitfall #1 (zombie tasks), Pitfall #4 (file conflicts with ownership tracking)

**Research flag:** Standard pattern. Task_id and files_modified are straightforward string/list fields.

### Phase 4: Remaining Agents & Orchestrator Updates
**Rationale:** Once critical path is unblocked, remaining agents can be updated in parallel. Orchestrator updates depend on all agent XML being available.

**Delivers:**
- 9 remaining agent templates with XML output (proposal-writer, researchers, summarizer, testing agents, git-manager, deployment)
- `apply.md.hbs` Steps 5-10 updated for structured XML parsing
- `research.md.hbs` and `proposal.md.hbs` using domain/proposal fields
- Context injection filtering (agent-type aware)

**Addresses:** FEATURES.md D-3 (orchestrator schema awareness), D-5 (E2E testing integration)

**Avoids:** Pitfall #10 (context exhaustion), Pitfall #11 (orchestrator prompt bloat)

**Research flag:** Low. All patterns established in earlier phases.

### Phase 5: Model Tier Propagation & Polish
**Rationale:** Model tier propagation is independent of XML schema work and can proceed in parallel or after core schema work completes. Resume enhancement and pipeline cleanup are polish items.

**Delivers:**
- `settings.json.hbs` with `agents.model_tiers` section
- Agent frontmatter `model:` fields set appropriately (opus for reasoning, sonnet for implementation, haiku for utility)
- Enhanced `/judospec:resume` with rich status display
- Pipeline cleanup (remove judo-deployment, settings audit, lifecycle standardization)

**Addresses:** FEATURES.md D-2 (model tier propagation), D-4 (resume enhancement), D-6 (pipeline cleanup)

**Avoids:** Cost overruns (estimated 40-60% savings per pipeline run with tiered models)

**Research flag:** None. Model tier assignments specified in design documents. Resume is UI enhancement only.

### Phase Ordering Rationale

- **Schema foundation first** prevents all schema-agent XML mismatch issues. Cannot add XML to agents until validation exists.
- **Critical blockers immediately after** unblocks apply pipeline's most broken components (verification and task tracking).
- **High-impact agents before others** maximizes value per implementation effort. Backend/frontend developers and backpropagator are used in every apply run.
- **Orchestrator updates last** ensures commands never reference fields agents don't yet produce. Prevents "expecting structured XML, receiving text" failures.
- **Model tier propagation independent** can run parallel to schema work or after, doesn't interact with XML changes.

### Research Flags

**Phases likely needing deeper research during planning:**
- **Phase 2 (model-designer):** Complex interaction between ESM validation output, build log parsing, and affected_models detection. Design document specifies fields but extraction logic needs validation.
- **Phase 4 (E2E testing):** Backend lifecycle management (start/stop around E2E tasks) is novel in orchestrator context. Needs validation that `./judo.sh start` is reliable enough for automated test execution.

**Phases with standard patterns (skip research-phase):**
- **Phase 1:** Schema format directly from design.md FIELD_SCHEMA specification. Validation pattern matches existing validator hooks.
- **Phase 3:** task_id and files_modified are simple string/list fields with established patterns in track_files.py and wave loop.
- **Phase 4 (researchers/summarizer):** Trivial one-line XML additions (domain field).
- **Phase 5:** Model assignments fully specified. Resume is UI enhancement only.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | All technologies verified against official Claude Code docs + codebase analysis. Python stdlib approach avoids external dependency hell. Model tier propagation confirmed via frontmatter `model:` field documentation. |
| Features | HIGH | All 8 features have complete design documents in openspec/changes/xml-schema-additions/. Table stakes vs differentiators clear from gap analysis showing 2 critical blockers (verifier, model-designer). |
| Architecture | HIGH | Direct examination of existing 14 agent templates, 3 command templates, format-agent-decision.py, inject-change-context.py. Schema registry pattern follows judospec_registry.py precedent. 4-layer structure preserved. |
| Pitfalls | HIGH | 7 new v1.1 pitfalls identified from codebase evidence (dual XML writer, Handlebars escaping, context exhaustion). 4 v1.0 critical pitfalls remain valid. All have concrete prevention strategies from design documents and hook-conventions.md. |

**Overall confidence:** HIGH

### Gaps to Address

**Schema validation implementation details:**
- format-agent-decision.py enhancement requires reading agent transcript to find XML output (SubagentStop input includes `agent_transcript_path`). Pattern exists in verifier-validator.py but needs adaptation for XML extraction vs markdown parsing.
- Decision on fail-open vs fail-closed for schema validation: recommendation is fail-open (exit 0 with warnings) to avoid blocking agents on validation bugs, but needs validation during implementation.

**Model tier propagation mechanism:**
- Handlebars templates are processed at Maven build time, but `model:` field in agent frontmatter is read at Claude Code session start. Investigated passing via Task tool's `model` parameter (orchestrator runtime override) vs build-time Handlebars conditionals. Both are valid; recommendation is build-time defaults with CLAUDE_CODE_SUBAGENT_MODEL env var for runtime budget mode.
- Exact model tier assignments may need tuning based on real-world token usage. Design documents specify reasoning=opus, implementation=sonnet, utility=haiku based on agent complexity analysis, but actual performance should inform final assignments.

**E2E testing prerequisites:**
- Backend must be running for E2E tests. Design suggests `./judo.sh start` before E2E tasks and `./judo.sh stop` after. Needs validation that this is reliable enough for automated execution or if health-check retry logic is needed.
- E2E test failures produce Playwright output (test_results, failures with assertion types). Design specifies 10 optional extension fields (screenshots, video paths, browser metadata). Phase 1 implements core fields only; extensions validated during Phase 4 E2E integration if needed.

**Template regeneration impact:**
- This is a template repository. Every .hbs change affects all consumer projects on next `mvn clean install`. Backward compatibility is critical but hard to test without real consumer projects. Recommendation: maintain a test consumer project in CI that regenerates after every template change.

## Sources

### Primary (HIGH confidence)
- [Claude Code Subagents Documentation](https://code.claude.com/docs/en/sub-agents) — official docs on `model:` field, `tools`, `skills`, `hooks`, `memory`, `permissionMode`, `maxTurns` frontmatter fields
- [Claude Code Model Configuration](https://code.claude.com/docs/en/model-config) — official docs on model aliases (opus, sonnet, haiku, opusplan), CLAUDE_CODE_SUBAGENT_MODEL env var, effort levels
- [Claude Code Hooks Reference](https://code.claude.com/docs/en/hooks) — official documentation for hook events, SubagentStop behavior, exit code semantics, agent_type in input JSON
- [Python xml.etree.ElementTree Documentation](https://docs.python.org/3/library/xml.etree.elementtree.html) — official stdlib XML parsing API
- Repository design documents:
  - `openspec/changes/xml-schema-additions/design.md` — master schema catalog with FIELD_SCHEMA dict (lines 402-440), AGENT_FIELDS mapping (lines 381-399), per-agent gap analysis
  - 14 per-agent design documents in `openspec/changes/xml-schema-additions/judo-*-design.md` — detailed gap analysis per agent, orchestrator consumption points, recommended XML extensions
  - `openspec/state.md` — WIP items, agent tool matrix, command graph, hook registry, architecture principles
- Existing codebase templates:
  - 14 agent templates in `.claude/agents/*.md.hbs`
  - 3 command templates in `.claude/commands/judospec/*.md.hbs`
  - format-agent-decision.py.hbs, inject-change-context.py.hbs, all guard/validator hooks
  - xml-rule.md.hbs, hook-conventions.md.hbs, settings.json.hbs

### Secondary (MEDIUM confidence)
- [Model Selection in Slash Command Frontmatter (Issue #7795)](https://github.com/anthropics/claude-code/issues/7795) — feature confirmed implemented in v1.0.57
- [Claude Code Settings Reference](https://claudefa.st/blog/guide/settings-reference) — settings hierarchy, merge behavior (community source verified against official docs)
- [Claude Code Release Notes (Feb 2026)](https://releasebot.io/updates/anthropic/claude-code) — Task(agent_type) restriction, memory field support
- [Claude Code Hook Production Patterns](https://www.marc0.dev/en/blog/claude-code-hooks-production-patterns-async-setup-guide-1770480024093) — SubagentStop limitations
- [Multi-agent orchestration for Claude Code](https://shipyard.build/blog/claude-code-multi-agent/) — orchestrator pattern pitfalls
- [Claude Code Agentic Loop Detection](https://github.com/anthropics/claude-code/issues/4277) — infinite loop detection patterns

### Tertiary (LOW confidence)
- [Sub-agents Model Inheritance Bug (Issue #5456)](https://github.com/anthropics/claude-code/issues/5456) — known issue about subagents defaulting to Sonnet instead of inheriting. Workaround: set model explicitly in frontmatter.

---
*Research completed: 2026-02-12*
*Ready for roadmap: yes*
