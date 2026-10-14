# Project Research Summary

**Project:** JUDOSPEC v2.0 -- Blueprint Catalog Integration (Domain Intelligence Milestone)
**Domain:** AI agent pipeline enrichment -- wiring a curated domain knowledge catalog into an existing code-generation planning pipeline
**Researched:** 2026-03-05
**Confidence:** HIGH

## Executive Summary

This milestone adds blueprint catalog access to the JUDOSPEC proposal pipeline by wiring the existing judo-blueprint repository (78 model blueprints + 222 best practices across model/backend/frontend domains) into the proposal-writer agent's workflow. The integration follows a clone-query-embed data flow: the proposal command ensures the catalog is locally available via a shallow git clone to `.claude/judo-blueprint/`, the proposal-writer queries it selectively using a shipped `query_catalog.py` script (list-then-get pattern), and embeds relevant blueprint creation mutations and best-practice conventions directly into proposal.md and tasks.md. No new agents, commands, or pipeline layers are required -- the integration is purely additive modifications to existing components. The catalog already exists in judo-blueprint. The pipeline already exists in JUDOSPEC. The work is the bridge.

The recommended implementation uses an orchestrator-pre-fetch architecture (Option A): the proposal command runs `ensure_blueprint_catalog.sh` to ensure catalog availability, then passes the catalog path in the proposal-writer's dispatch prompt. The proposal-writer queries the catalog directly via Bash using a shipped `query_catalog.py` script with a narrow guard whitelist. This preserves the clean separation between infrastructure concerns (orchestrator ensures catalog is present) and domain knowledge work (agent selects and embeds relevant content). An alternative where the orchestrator pre-fetches and injects catalog content directly into the Task prompt (Option A strict) avoids any guard changes but reduces the proposal-writer's ability to do iterative relevance selection.

The highest risk is context window overflow in the proposal-writer, which already handles the most complex context in the pipeline (6 research files plus multi-mode dispatch logic). The two-phase list-then-get query pattern with a max-entries cap (default 8 full items) is the primary mitigation -- the compact list is ~48KB, full content of 8-10 selected items adds ~20-40KB, well within budget. The second critical risk is silent clone failure causing proposals to be generated without catalog enrichment with no visible signal. Requiring explicit catalog-status reporting in the proposal completion summary and a non-fatal degradation path that produces standard v1.2-quality proposals addresses this.

---

## Key Findings

### Recommended Stack

The integration requires zero new external dependencies. All technologies are already present in consumer projects: git (for shallow clone), bash (for the clone script, matching the existing judo.sh pattern), python3 (for the query script, matching all existing JUDOSPEC hook and infrastructure scripts), and Python stdlib only (os, re, sys, argparse -- no pip installs). The query script is shipped as a `.hbs` template into the consumer project, following the established pattern of 11 existing `.py.hbs` scripts.

**Core technologies:**
- `git clone --depth 1 --sparse` (git 2.25+): Shallow sparse clone of judo-blueprint repo -- avoids 95MB judo-cli.jar and full git history, fetches only the ~2MB catalog content from `best-practices/` and `model-blueprints/`
- `ensure_blueprint_catalog.sh` (bash shell script): Idempotent clone/update orchestration delivered as `.hbs` template -- follows the existing judo.sh pattern, runs from orchestrator Bash calls before proposal-writer dispatch, returns exit code 0 on success / 1 on failure
- `query_catalog.py` (Python 3.11+, stdlib only): List/get interface for catalog entries with `--base-dir`, `--type`, `--domain`, `--category` flags -- based on the existing judo-blueprint script with minimal modifications for consumer-side use
- `.catalog-version` (plain text SHA tracking): Single-line commit SHA file for freshness checks and reproducibility -- enables fast no-op path on subsequent runs
- `fullstack-project.yaml` registrations: Both new scripts gated on `#shouldGenerateAgentCli()`, with `permission: rwxrwx---`, following all 11 existing script registration entries

### Expected Features

All 7 table-stakes features (TS-1 through TS-7) are required for v2.0. The dependency chain is strictly sequential: TS-1 (infrastructure) must precede TS-2 (querying) which must precede TS-3 (relevance matching) which enables TS-4/TS-5 (embedding) and TS-7 (transparency). TS-6 (empty handling) is designed in parallel with TS-1 as the fallback path.

**Must have (table stakes):**
- TS-1: Catalog access infrastructure -- `query_catalog.py` as template + judo-blueprint shallow clone at `.claude/judo-blueprint/`; the foundation dependency that everything else requires
- TS-2: List-then-get querying -- orchestrator ensures catalog availability and provides path; proposal-writer queries via Bash using compact list then selective get
- TS-3: Relevance matching -- domain filtering (model/backend/frontend) + score-based top-N ranking + LLM semantic selection from filtered compact list; avoids loading 300-entry catalog into context
- TS-4: Model blueprint embedding -- creation mutations and entity descriptions embedded in model-designer task descriptions as `## Blueprint Reference` sections; gives model-designer concrete CLI mutation sequences
- TS-5: Best-practice embedding -- code patterns and conventions embedded in developer task descriptions as `## Conventions` sections; 2-4 practices per task to avoid information overload
- TS-6: Empty catalog handling -- graceful degradation when catalog unavailable or no matches found; produces standard v1.2-quality proposals without breaking existing workflows; backward compatibility is mandatory
- TS-7: Catalog reference transparency -- `## Catalog References` table in proposal.md listing all used items with IDs, scores, and selection rationale; required for user trust and proposal auditability

**Should have (deferred to v2.x):**
- DF-1: Two-phase dispatch -- proposal-writer reads compact list, outputs selected IDs in XML, orchestrator fetches full content and re-dispatches; improves relevance accuracy over coarse filtering; implement only if coarse domain filtering proves insufficient
- DF-4: Category-aware grouping -- groups multiple related best practices into single conventions block; reduces task description bloat when many practices match one category
- DF-5: Discuss integration for catalog override -- review and modify selected catalog items before finalization; requires TS-7 transparency features as prerequisite

**Defer (v3+):**
- DF-2: Detection query pre-check (verifies entity not already present before embedding blueprint); complex, requires model CLI from orchestrator context
- DF-3: Usage feedback loop (records which catalog items produced successful implementations); requires archiver extension and registry schema changes

### Architecture Approach

The integration is a pure extension of the existing 4-layer architecture (Command > Agent > Hook > Infrastructure) with no topology changes. Two new infrastructure scripts land in Layer 4, three existing components receive targeted modifications, and the `fullstack-project.yaml` registration file is updated. The apply command and all developer agents are unchanged -- enriched task descriptions flow through naturally because the apply command already passes full task content to agents regardless of schema additions.

**Major components:**
1. `ensure_blueprint_catalog.sh` (NEW, Layer 4 Infrastructure) -- idempotent git sparse clone/pull of judo-blueprint to `.claude/judo-blueprint/`; exit 0 on success with `.catalog-version` SHA file written; exit 1 on failure with structured error to stderr; called by proposal command before dispatch
2. `query_catalog.py` (NEW, Layer 4 Infrastructure) -- list/get interface to the cloned catalog; `list` returns compact table (id + title + score/usage_count), `get` returns full markdown content; `--base-dir` flag points to `.claude/judo-blueprint/`; called by proposal-writer via Bash
3. `judo-proposal-writer.md.hbs` (MODIFIED, Layer 2 Agent) -- gains Bash tool + `## Blueprint Catalog Integration` instructions; queries catalog via list-then-get; writes enriched proposal.md with `## Catalog References` section and enriched tasks.md with `## Blueprint Reference` and `## Conventions` blocks in task descriptions
4. `proposal.md.hbs` (MODIFIED, Layer 1 Command) -- gains Step 2.5 (ensure catalog via `ensure_blueprint_catalog.sh`) between research validation and revise-mode detection; passes catalog path or unavailability flag to proposal-writer dispatch prompt
5. `proposal_writer_guard.py` (MODIFIED, Layer 3 Hook) -- adds Bash matcher with narrow whitelist restricted to `python3 .claude/scripts/query_catalog.py` invocations; follows the `external_developer_guard.py` Bash whitelist pattern

**Build order is dependency-driven:**
- Phase A: Catalog infrastructure (`ensure_blueprint_catalog.sh.hbs` + `query_catalog.py.hbs` + YAML registration + gitignore update)
- Phase B: Proposal-writer extension (agent template + guard Bash whitelist + parse_tasks.py description field handling)
- Phase C: Proposal command integration (Step 2.5 + dispatch prompt enrichment + apply command verification)

### Critical Pitfalls

1. **Context window overflow in proposal-writer** -- The proposal-writer already handles the heaviest context load in the pipeline (6 research files + multi-mode dispatch logic). Adding catalog content without capping risks silent output failures: dropped T-VERIFY-MODEL wiring, vague task descriptions, Gap Marker Protocol violations. Prevention: two-phase list-then-get with hard `--max-entries 8` cap; catalog content positioned AFTER research context and BEFORE output format rules; test with worst-case 5+ entity change spanning all three domains.

2. **Guard blocks proposal-writer Bash -- catalog queries silently fail** -- The proposal-writer guard is fail-closed and currently has no Bash handling; any Bash call hits the final `block_response("Unknown tool 'Bash'...")` path. Prevention: explicitly add Bash to proposal-writer tools list AND update `proposal_writer_guard.py` with Bash matcher and `python3.*query_catalog\.py` whitelist pattern; every guard change must be tested with a non-whitelisted Bash command to verify it is still blocked.

3. **Silent clone failure causes undetected quality regression** -- If catalog clone fails silently, proposals are generated without blueprint enrichment and nobody notices until implementations lack domain-specific patterns. Prevention: explicit `Catalog: enriched (12 items)` vs `Catalog: unavailable` status line in proposal completion summary; structured error categories in clone script (network failure, SSH auth, disk full, git missing); `.catalog-version` marker file required before querying; clone runs before proposal-time not during.

4. **Template registration gap** -- New `.hbs` files created but not registered in `fullstack-project.yaml` causes runtime `FileNotFoundError` in consumer projects while `mvn clean install` succeeds. Prevention: explicit YAML registration checklist in every implementation plan; consider recreating `validate-claude-entries.py` to cross-reference `.hbs` files against YAML entries.

5. **Stale catalog data from point-in-time clone** -- The cloned catalog persists across sessions without updates; upstream judo-blueprint adds new blueprints and fixes mutation sequences; proposals reference outdated patterns. Prevention: `git pull --ff-only` best-effort before each query session; freshness marker with 24h/7d thresholds; `.claude/judo-blueprint/` explicitly added to `.gitignore.hbs` template to prevent accidental commits of the entire catalog to consumer repos.

---

## Implications for Roadmap

Based on combined research, the dependency chain (infrastructure -> agent extension -> command integration) maps directly to a 3-phase implementation structure. Each phase has a clean test checkpoint where correctness can be verified independently of downstream phases. The architectural Option A vs Option B decision (orchestrator pre-fetches vs agent queries) must be locked before Phase 2 begins.

### Phase 1: Catalog Infrastructure Foundation

**Rationale:** TS-1 is the hard foundation dependency -- nothing else in the integration works without the catalog scripts being present in consumer projects. This phase has zero dependencies on other v2.0 work and can be built and verified independently. All four of the pitfalls that manifest at the infrastructure layer (clone failure, stale data, gitignore conflict, registration gap) must be addressed here before any agent-level work begins.

**Delivers:** Two new template files (`ensure_blueprint_catalog.sh.hbs` and `query_catalog.py.hbs`), YAML registrations in `fullstack-project.yaml`, `.gitignore.hbs` update adding `.claude/judo-blueprint/`, and a standalone verification procedure (run clone script, confirm `.catalog-version` written, run `list` query, confirm compact output, run `get` for one entry, confirm full content).

**Addresses:** TS-1 (catalog access infrastructure), TS-6 (graceful degradation path designed at this layer -- the fallback when catalog is unavailable)

**Avoids:**
- Pitfall 3 (silent clone failure) -- explicit error categories, `.catalog-version` marker file, structured exit codes
- Pitfall 4 (stale catalog) -- pull-before-query pattern with freshness tracking
- Pitfall 7 (registration gap) -- explicit YAML registration checklist task in plan
- Pitfall 8 (gitignore conflict) -- `.claude/judo-blueprint/` added to gitignore template

**Research flag:** Standard patterns -- git sparse clone, shell script delivery via .hbs template, YAML registration with `#shouldGenerateAgentCli()` and `permission: rwxrwx---`. No phase-level research needed; implementation follows existing patterns exactly (11 existing script templates as models).

---

### Phase 2: Proposal-Writer Catalog Integration

**Rationale:** Depends on Phase 1 (scripts must exist in consumer project before agent can call them). This is the core intelligence phase where the proposal-writer gains the ability to discover and select relevant catalog content. The Option A vs Option B architectural decision must be locked at the start of this phase. Pitfalls 1, 2, and 5 are primarily in this phase.

**Delivers:** Modified `judo-proposal-writer.md.hbs` with Bash tool added, `## Blueprint Catalog Integration` section with list-then-get protocol, and enriched output format (`## Blueprint Reference` in model tasks, `## Conventions` in developer tasks, `## Catalog References` in proposal.md); modified `proposal_writer_guard.py` with Bash matcher and `query_catalog.py` whitelist; `parse_tasks.py` updated to handle optional `description` field in task YAML; concrete output format specification for proposal.md and tasks.md enrichment.

**Addresses:** TS-2 (list-then-get querying), TS-3 (relevance matching via domain filter + score rank + LLM semantic selection), TS-4 (model blueprint embedding with creation mutations), TS-5 (best-practice embedding with code examples), TS-7 (catalog reference transparency via `## Catalog References` table in proposal.md)

**Avoids:**
- Pitfall 1 (context overflow) -- two-phase query, max-entries cap, content ordering (research first, catalog second, format rules last)
- Pitfall 2 (guard blocks Bash) -- explicit Bash matcher + `query_catalog.py`-only whitelist in `proposal_writer_guard.py`
- Pitfall 5 (proposal-writer complexity explosion) -- catalog instructions isolated in single `## Blueprint Catalog Integration` section; no new modes; template must stay under 600 lines; catalog querying happens only in create mode
- Pitfall 9 (XML schema extension) -- minimize new XML output fields; embed catalog metadata in existing `<reason>` field text rather than adding new XML elements

**Research flag:** Needs phase-level research. Specifically: (a) measure current proposal-writer template line count and realistic context budget with typical research files to establish the headroom available for catalog content, (b) verify exactly how `apply.md.hbs` passes task content to agents to confirm whether the new optional `description` field flows through automatically, (c) read `parse_tasks.py` fully to assess what changes the optional `description` field requires, (d) confirm whether Option A (orchestrator pre-fetches) or Option B (agent Bash) is the better fit given current orchestrator prompt construction patterns.

---

### Phase 3: Proposal Command Integration and End-to-End Verification

**Rationale:** Depends on Phase 2 (the proposal-writer must be capable of consuming catalog content before command-level integration is testable end-to-end). This phase wires the orchestrator entry point, updates the apply command if the `description` field needs explicit passthrough handling, and validates the complete pipeline on real changes.

**Delivers:** Modified `proposal.md.hbs` with Step 2.5 (`bash .claude/scripts/ensure_blueprint_catalog.sh`) and catalog path injection in the proposal-writer dispatch prompt; updated completion summary with catalog-status line; `apply.md.hbs` updates if task `description` field passthrough requires explicit handling (may be a no-op if the field flows through automatically); end-to-end test results on at least one real change with enriched proposal.md and tasks.md; verified graceful degradation test (catalog clone blocked, proposal still succeeds as v1.2-quality).

**Addresses:** Completes the full TS-1 through TS-7 chain by connecting orchestrator infrastructure to agent capabilities; produces validated enriched proposals with visible catalog attribution; TS-6 fallback tested end-to-end.

**Avoids:**
- Pitfall 3 mitigation surfaced at command layer: catalog-status reporting (`Catalog: enriched (N items)` vs `Catalog: unavailable (reason)`) in proposal completion summary
- Pitfall 6 (zero matches) -- orchestrator-side domain pre-filtering via `--domain` flag before dispatch reduces the miss rate; proposal-writer handles no-match gracefully

**Research flag:** Mostly standard patterns. One specific verification needed: read `apply.md.hbs` lines 425-474 to confirm how task content (subject, description) is passed to agent dispatch prompts; determines whether Phase 3 is a simple proposal command update or also requires an apply command change.

---

### Phase Ordering Rationale

- Infrastructure before agent because the scripts must be physically present in the consumer project before the agent can execute them -- this is a hard dependency, not a preference. Building the agent extension before Phase 1 scripts are registered would produce an agent that calls scripts that do not exist.
- Agent before command because the orchestrator's Step 2.5 is only meaningful if the proposal-writer it dispatches can actually use the catalog path it receives. Building the command entry point before the agent is ready would create dead infrastructure that silently passes a catalog path no one uses.
- Graceful degradation (TS-6) is designed in Phase 1 at the infrastructure level and tested end-to-end in Phase 3 -- at every phase boundary, the pipeline should produce standard v1.2-quality proposals when the catalog is unavailable.
- The Option A vs Option B decision (orchestrator queries vs agent queries via Bash) must be made before Phase 2 begins because it determines whether `proposal_writer_guard.py` needs Bash handling, which is one of the more risky guard modifications (fail-closed guard, any mistake silently blocks the agent). Research recommends Option B (agent queries with narrow guard whitelist) as the right balance -- it preserves the planning-only principle by having the agent do intelligent catalog selection while keeping side effects in the orchestrator.

### Research Flags

Phases needing deeper research during planning:
- **Phase 2 (Proposal-Writer Integration):** Requires concrete analysis of the existing proposal-writer template's actual context budget (line count + typical research file sizes), `parse_tasks.py` optional field handling, and `apply.md.hbs` task dispatch mechanics. These are internal codebase details that shape the Phase 2 implementation scope significantly -- specifically whether the optional `description` field in tasks.md requires any apply command changes.

Phases with standard patterns (skip research-phase):
- **Phase 1 (Catalog Infrastructure):** Git sparse clone, bash script delivery via .hbs, YAML registration with established patterns, gitignore template update -- all follow documented existing patterns with zero novel decisions.
- **Phase 3 (Command Integration):** Proposal command step addition follows existing step patterns; the main unknown (apply command task passthrough) is resolvable with a targeted read of 50 lines in `apply.md.hbs`, not a full research phase.

---

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Direct filesystem analysis of judo-blueprint repo; verified catalog sizes (best-practices=1.2MB, model-blueprints=688KB); confirmed all technologies already present in consumer projects; git 2.25+ version not verified per individual consumer but broadly available since 2020 |
| Features | HIGH | Verified against judo-blueprint query-catalog.py source (254 lines), sample model blueprint (audit-log-entity.md), sample best practice (action-delegation-workflow.md), and existing pipeline contracts (proposal-writer output format, apply dispatch, parse_tasks.py) |
| Architecture | HIGH | Based on direct examination of all 6 integration points: judo-proposal-writer.md.hbs (509 lines), proposal.md.hbs (302 lines), context_files.py.hbs (233 lines), external_developer_guard.py Bash whitelist pattern, fullstack-project.yaml registration patterns, apply.md.hbs lines 425-474 |
| Pitfalls | HIGH | All 12 pitfalls are grounded in codebase analysis of the actual v1.2 implementation -- not speculation; codebase evidence from 20+ source files cited in PITFALLS.md |

**Overall confidence:** HIGH

### Gaps to Address

- **Option A vs Option B architectural decision:** Research documents both paths but recommends Option B (agent queries catalog via Bash with narrow guard whitelist). This must be formally confirmed before Phase 2 planning begins. If Option A (orchestrator pre-fetches) is chosen instead, `proposal_writer_guard.py` needs no changes but the orchestrator must implement the coarse filtering and relevance selection logic the FEATURES research suggests is better done by the LLM agent.

- **apply.md.hbs task description passthrough:** FEATURES.md identifies that `apply.md.hbs` may need updates to pass the new optional `description` field from tasks.md to agent prompts. Lines 425-474 must be read during Phase 2 planning to confirm whether the field flows through automatically (no change needed) or requires explicit `description` field extraction and injection.

- **parse_tasks.py optional field handling:** The `description` field in tasks.md is new and optional. Current parsing handles `id`, `subject`, `agent`, `blockedBy`, `generator_ignore`. Whether adding `description` requires code changes or is handled by existing YAML parsing (e.g., if the field is passed through as-is) needs verification in Phase 2 planning.

- **Proposal-writer context budget headroom:** The current template is 509 lines. The max-entries cap of 8 and the 600-line template ceiling are estimates. Phase 2 planning should measure the actual token count of a typical proposal-writer dispatch (research files + agent template) to validate these ceilings. If headroom is tighter than expected, the max-entries cap should be reduced or catalog content should be summarized before injection.

- **Two-phase dispatch (DF-1) trigger threshold:** FEATURES.md recommends starting with orchestrator coarse filtering (domain + top-N by score) and adding DF-1 two-phase dispatch only if coarse filtering proves insufficient during consumer testing. Phase 3 should capture data on how often the coarse-filtered list contains irrelevant items versus relevant items to inform whether DF-1 is worth the added round-trip cost.

---

## Sources

### Primary (HIGH confidence)

- **judo-blueprint repository** (`/home/botond/judo-blueprint/`) -- direct filesystem analysis: directory structure, catalog sizes, `query-catalog.py` source (254 lines), YAML frontmatter schema, blueprint format (`## Description`, `## Detection Query`, `## Creation Mutations`), best-practice format (`## Description`, `## Structure`, `## Examples`), CONVENTIONS.md
- **judo-proposal-writer.md.hbs** -- direct read: 509 lines, 4 modes (create/revise/gap-analysis/finalization), 6 context files via context_files.py, current tool list (Read, Write, Grep, Glob, AskUserQuestion)
- **proposal.md.hbs** -- direct read: 302 lines, 4 steps, Task delegation pattern, revise-mode detection
- **context_files.py.hbs** -- direct read: 233 lines, AGENT_CONTEXT mapping, directory suffix glob pattern
- **external_developer_guard.py** -- direct read: Bash whitelist pattern (14-command allowlist + blocklist, fail-closed default)
- **proposal_writer_guard.py.hbs** -- direct read: fail-closed, no Bash handling, current matcher is `Read|Write|Grep`
- **fullstack-project.yaml** -- direct read: template registration patterns with conditionExpression, permission, pathExpression
- **apply.md.hbs** -- direct read: wave execution, task dispatch format (lines 425-474)
- **PROJECT.md** -- direct read: v2.0 milestone definition, constraints (no new agents, no new commands), key decisions

### Secondary (MEDIUM confidence)

- **Git sparse-checkout (git 2.25+)** -- available since January 2020; consumer projects broadly meet this requirement but individual git version not verified per-consumer
- **Catalog entry counts** -- verified via directory listing: 78 blueprints, 71 model practices, 74 backend practices, 77 frontend practices as of 2026-03-05; counts may increase as judo-blueprint is updated

### Tertiary (LOW confidence)

- **Two-phase dispatch effectiveness (DF-1)** -- research recommends starting with coarse domain filtering and adding two-phase dispatch only if needed; no empirical data on whether coarse domain filtering plus score ranking provides sufficient relevance accuracy for this catalog; validated only through analysis, not testing

---
*Research completed: 2026-03-05*
*Ready for roadmap: yes*
