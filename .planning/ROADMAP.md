# Roadmap: JUDOSPEC Workflow Completion

## Milestones

- ✅ **v1.0 JUDOSPEC Execution Pipeline** -- Phases 1-5 (shipped 2026-02-11)
- ✅ **v1.1 Structured Agent Intelligence** -- Phases 6-22 (shipped 2026-02-26)
- ✅ **v1.2 Minor-Fixes** -- Phases 23-28 (shipped 2026-03-05)
- [ ] **v2.0 Domain Intelligence** -- Phases 29-35

## Phases

<details>
<summary>✅ v1.0 JUDOSPEC Execution Pipeline (Phases 1-5) -- SHIPPED 2026-02-11</summary>

- [x] Phase 1: Guard Hardening (1/1 plan) -- completed 2026-02-10
- [x] Phase 2: Agent Creation (5/5 plans) -- completed 2026-02-10
- [x] Phase 3: Proposal Command (1/1 plan) -- completed 2026-02-10
- [x] Phase 4: Apply Execution Engine (5/5 plans) -- completed 2026-02-10
- [x] Phase 5: Output Format Validation (2/2 plans) -- completed 2026-02-10

See: `.planning/milestones/v1.0-ROADMAP.md` for full details.

</details>

<details>
<summary>✅ v1.1 Structured Agent Intelligence (Phases 6-22) -- SHIPPED 2026-02-26</summary>

- [x] Phase 6: Schema Foundation & Validation Hook (3/3 plans) -- completed 2026-02-13
- [x] Phase 7: Critical Blocker Agents (2/2 plans) -- completed 2026-02-13
- [x] Phase 8: Pipeline Agent Schemas (4/4 plans) -- completed 2026-02-13
- [x] Phase 9: Orchestrator Schema Awareness & E2E (3/3 plans) -- completed 2026-02-13
- [x] Phase 10: Meta-Agent & Model Tiers (3/3 plans) -- completed 2026-02-13
- [x] Phase 11: Resume Enhancement & Pipeline Cleanup (3/3 plans) -- completed 2026-02-16
- [x] Phase 12: Migrate disallowedTools to allowed-tools (4/4 plans) -- completed 2026-02-17
- [x] Phase 13: Consumer testing fixes (6/6 plans) -- completed 2026-02-17
- [x] Phase 14: Serial designer + verifier validation (5/5 plans) -- completed 2026-02-18
- [x] Phase 15: Apply inline Python + retry fix (3/3 plans) -- completed 2026-02-18
- [x] Phase 16: Reference fixes + traceability (4/4 plans) -- completed 2026-02-19
- [x] Phase 17: Registry & protocol consolidation (4/4 plans) -- completed 2026-02-19
- [x] Phase 18: Archive + Changelog (5/5 plans) -- completed 2026-02-23
- [x] Phase 19: Orchestrator DRY refactoring (3/3 plans) -- completed 2026-02-23
- [x] Phase 20: File lifecycle manager (3/3 plans) -- completed 2026-02-23
- [x] Phase 21: Add --resume flag to apply command (5/5 plans) -- completed 2026-02-24
- [x] Phase 22: Pipeline correction commands (5/5 plans) -- completed 2026-02-24

See: `.planning/milestones/v1.1-ROADMAP.md` for full details.

</details>

<details>
<summary>✅ v1.2 Minor-Fixes (Phases 23-28) -- SHIPPED 2026-03-05</summary>

- [x] Phase 23: Build Delegation (2/2 plans) -- completed 2026-03-03
- [x] Phase 24: CLI Autodetect & Config Streamlining (2/2 plans) -- completed 2026-03-03
- [x] Phase 25: Web Researcher (2/2 plans) -- completed 2026-03-03
- [x] Phase 26: Research Incrementality (2/2 plans) -- completed 2026-03-03
- [x] Phase 27: Discuss Auto-Research (2/2 plans) -- completed 2026-03-03
- [x] Phase 28: External Developer Agent (2/2 plans) -- completed 2026-03-05

See: `.planning/milestones/v1.2-ROADMAP.md` for full details.

</details>

### v2.0 Domain Intelligence

- [x] **Phase 29: Catalog Script Infrastructure** -- Template-generated fetch script, sparse clone to judospec/.blueprint-cache/, gitignore entry, query-catalog.py with --base-dir and list/get commands (completed 2026-03-10)
- [x] **Phase 30: Blueprint Searcher Agent** -- New judo-blueprint-searcher agent, proposal command dispatch, description-only read, relevance scoring, XML output (completed 2026-03-10)
- [x] **Phase 31: Proposal-Writer Enhancement** -- Searcher XML extended with domains, proposal-writer gains guarded Bash for query-catalog.py get, wires blueprint IDs into tasks.md via per-blueprint sequential workflow (PROP-02 deferred to Phase 32) (completed 2026-03-10)
- [x] **Phase 32: Developer Agent Enhancement** -- Model/backend/frontend developers query their domain layer via query-catalog.py, best-practices as pattern-matching reference (completed 2026-03-10)
- [x] **Phase 33: Verifier, Backpropagator & Summary** -- Verifier queries detection + implementation layers, signals blueprint failures, backpropagator re-dispatches fix, summarizer extracts blueprint IDs for tracking (completed 2026-03-10)
- [x] **Phase 34: Lazy Blueprint Cache Fetch Script** -- Revert judo.sh.hbs fetch_blueprint_cache to develop; create a lazy-fetch script in .claude/scripts/ that sparse-clones judo-blueprint on first use; agents/commands call this script when .blueprint-cache/ is missing (completed 2026-03-10)
- [x] **Phase 35: Restrict Agent Blueprint File Access** -- Zero-direct-file-access model: add describe/search commands to query-catalog.py, shared guard functions in guard_common.py, update all 16 guards + agent definitions (completed 2026-03-11)

## Phase Details

### Phase 29: Catalog Script Infrastructure
**Goal**: Consumer projects have the scripts needed to fetch and query the judo-blueprint catalog, with cached content kept out of version control
**Depends on**: Nothing (foundation phase)
**Requirements**: SCRIPT-01, SCRIPT-02, SCRIPT-03, SCRIPT-04
**Success Criteria** (what must be TRUE):
  1. A consumer project contains a template-generated catalog-fetch script in `.claude/scripts/` that pulls `query-catalog.py` from the judo-blueprint develop branch at the version pinned in `judo-version.properties`
  2. Running the catalog-fetch script sparse-clones only `BLUEPRINT.md` files from `model-blueprints/` and best-practice `.md` files from `best-practices/` into `judospec/.blueprint-cache/` — no other blueprint repo content is present
  3. The generated `.gitignore` contains an entry for `judospec/.blueprint-cache/*` so cached catalog content is never committed to a consumer repo
  4. `query-catalog.py --base-dir judospec/.blueprint-cache/ list` returns catalog entries and `query-catalog.py --base-dir judospec/.blueprint-cache/ get <id> --layer <domain>` returns the implementation content for that domain layer
**Plans:** 1/1 plans complete
Plans:
- [ ] 29-01-PLAN.md -- Gitignore cache entry + judo.sh sparse-clone fetch function + build verification

### Phase 30: Blueprint Searcher Agent
**Goal**: A new blueprint-searcher agent exists, is dispatched by the proposal command before proposal-writer runs, and returns relevant blueprint selections via structured XML
**Depends on**: Phase 29 (searcher calls query-catalog.py which must exist)
**Requirements**: SEARCH-01, SEARCH-02, SEARCH-03, SEARCH-04, SEARCH-05
**Success Criteria** (what must be TRUE):
  1. `judo-blueprint-searcher` is registered in `resolve_tier.py` AGENT_TIERS and has a template-generated agent file under `.claude/agents/`
  2. The proposal command dispatches blueprint-searcher before proposal-writer, and a PostToolUse hook validates the searcher's XML output fields
  3. The searcher reads only descriptions and scores from BLUEPRINT.md frontmatter and best-practice frontmatter — it never reads implementation layers (model.md, backend.md, frontend.md)
  4. The searcher's XML output contains selected blueprint names, descriptions, and relevance scores that the proposal command passes verbatim to proposal-writer
**Plans:** 2/2 plans complete
Plans:
- [ ] 30-01-PLAN.md -- Agent template + guard hook + tier/context/yaml registrations
- [ ] 30-02-PLAN.md -- Proposal command dispatch wiring + build verification

### Phase 31: Proposal-Writer Enhancement
**Goal**: Proposal-writer receives searcher output (extended with domain metadata) and wires blueprint identifiers into task descriptions via guarded query-catalog.py access; PROP-02 (best-practice wiring) deferred to Phase 32
**Depends on**: Phase 30 (proposal-writer input now includes searcher XML)
**Requirements**: PROP-01, PROP-02, PROP-03
**Success Criteria** (what must be TRUE):
  1. Searcher XML output includes `<domains>` element per blueprint entry (model, backend, frontend from Layers column)
  2. Model-designer, backend-developer, and frontend-developer task descriptions in tasks.md contain blueprint identifiers (names) via optional `blueprints:` field sourced from the searcher's XML output
  3. Proposal-writer can call `query-catalog.py get` (guarded Bash) for blueprints in the searcher XML; guard blocks `list` and all non-catalog Bash commands
  4. Best-practice wiring (PROP-02) is NOT implemented in this phase -- deferred to Phase 32 DEV-04 (developer agents auto-detect at runtime)
**Plans:** 2/2 plans complete
Plans:
- [ ] 31-01-PLAN.md -- Searcher XML domains extension + proposal command deferral note removal
- [ ] 31-02-PLAN.md -- Proposal-writer agent Bash tool + Blueprint Wiring workflow + guard + validator

### Phase 32: Developer Agent Enhancement
**Goal**: Model-designer, backend-developer, and frontend-developer can each query their domain-specific implementation layer for blueprints and best-practices mentioned in their tasks
**Depends on**: Phase 29 (query-catalog.py must exist); Phase 31 recommended (tasks contain blueprint names to query)
**Requirements**: DEV-01, DEV-02, DEV-03, DEV-04
**Success Criteria** (what must be TRUE):
  1. Model-designer can run `query-catalog.py get <id> --layer model` to retrieve the model.md implementation layer for a blueprint mentioned in its task
  2. Backend-developer can run `query-catalog.py get <id> --layer backend` to retrieve the backend.md implementation layer for a blueprint mentioned in its task
  3. Frontend-developer can run `query-catalog.py get <id> --layer frontend` to retrieve the frontend.md implementation layer for a blueprint mentioned in its task
  4. All three developer agents have best-practices available as a pattern-matching reference and are instructed to auto-query when their work matches a best-practice pattern name
**Plans:** 2/2 plans complete
Plans:
- [ ] 32-01-PLAN.md -- Blueprint-rule.md + guard hook catalog whitelists + yaml registration
- [ ] 32-02-PLAN.md -- Agent file Blueprint Access sections + build verification

### Phase 33: Verifier, Backpropagator & Summary
**Goal**: Verifier can check implementations against blueprint detection queries and implementation content, signals specific blueprint failures for backpropagation, and the summarizer tracks which blueprints were used in each change
**Depends on**: Phase 32 (verifier checks what developers produce); Phase 31 (summarizer reads tasks.md which has blueprint IDs after proposal-writer wires them)
**Requirements**: VER-01, VER-02, VER-03, VER-04, SUM-01, SUM-02
**Success Criteria** (what must be TRUE):
  1. Verifier can run `query-catalog.py get <id> --layer model` to retrieve detection queries and verify correctness of a blueprint implementation against its specified detection logic
  2. Verifier can query implementation details per domain layer and compare against what developers produced
  3. verification.md names the specific blueprint that was not correctly implemented when a blueprint-related failure is detected
  4. Backpropagator receives the blueprint failure signal from verifier and includes an instruction in the fix task for the developer to re-read the specific blueprint's implementation layer
  5. The change summary produced by the summarizer contains a `## Blueprints Used` section listing blueprint IDs extracted from tasks.md, and the summary frontmatter includes a `blueprints-used:` list with blueprint IDs and their domains
**Plans:** 2/2 plans complete
Plans:
- [ ] 33-01-PLAN.md -- Verifier guard whitelist + verifier Blueprint Verification section + backpropagator blueprint-aware fix tasks
- [ ] 33-02-PLAN.md -- Summary generator blueprint extraction + frontmatter + build verification

### Phase 34: Lazy Blueprint Cache Fetch Script
**Goal**: Remove fetch_blueprint_cache from judo.sh.hbs (revert to develop), create a dedicated lazy-fetch script in .claude/scripts/ that sparse-clones judo-blueprint on first use, and update all agents/commands to call this script when .blueprint-cache/ is missing
**Depends on**: Phase 29 (reverts its judo.sh changes), Phase 30-33 (agents reference .blueprint-cache/)
**Requirements**: LAZY-01, LAZY-02, LAZY-03, LAZY-04
**Success Criteria** (what must be TRUE):
  1. judo.sh.hbs is reverted to the develop branch version — no fetch_blueprint_cache function, no blueprint-related code in generate-root
  2. A new template-generated script in `.claude/scripts/` handles sparse-cloning judo-blueprint into `judospec/.blueprint-cache/` on first invocation (lazy fetch)
  3. All agents and commands that use query-catalog.py call the fetch script (or check for its output) before querying — no agent fails due to missing cache without attempting to fetch first
  4. The fetch script is idempotent: if `.blueprint-cache/` already exists, it does nothing (or optionally refreshes)
**Plans:** 1/1 plans complete

Plans:
- [ ] 34-01-PLAN.md -- Revert judo.sh.hbs + create ensure_blueprint_cache.py.hbs + wire blueprint-rule.md and proposal.md

### Phase 35: Restrict Agent Blueprint File Access
**Goal**: Lock down .blueprint-cache/ Read/Grep/Glob access across ALL agents so the layered access model is enforced end-to-end via shared guard functions and new query-catalog.py commands (describe, search)
**Depends on**: Phase 34 (agents reference .blueprint-cache/)
**Requirements**: ACCESS-01, ACCESS-02, ACCESS-03, ACCESS-04, ACCESS-05, ACCESS-06, ACCESS-07, ACCESS-08
**Success Criteria** (what must be TRUE):
  1. `query-catalog.py` has `describe <id>` and `search <pattern>` subcommands that replace direct BLUEPRINT.md Read/Grep access
  2. `guard_common.py.hbs` provides `check_blueprint_cache_access` and `check_catalog_bash_access` shared functions
  3. All 16 per-agent guard hooks call the shared functions with per-agent parameters matching the access tier table
  4. No agent can Read, Grep, or Glob files under `.blueprint-cache/` -- enforcement is universal
  5. Blueprint-searcher agent uses describe/search commands instead of direct Read/Grep, Grep tool removed
  6. External developer agent has blueprint integration (backend+frontend tier)
  7. Full Maven build passes after all changes
**Plans:** 3/3 plans complete

Plans:
- [ ] 35-01-PLAN.md -- Upstream query-catalog.py: add describe + search subcommands
- [ ] 35-02-PLAN.md -- guard_common.py shared functions + all 16 guard hook updates
- [ ] 35-03-PLAN.md -- Agent definition updates (searcher, external-dev) + proposal.md + build verification

## Progress

| Phase | Milestone | Plans Complete | Status | Completed |
|-------|-----------|----------------|--------|-----------|
| 1. Guard Hardening | v1.0 | 1/1 | Complete | 2026-02-10 |
| 2. Agent Creation | v1.0 | 5/5 | Complete | 2026-02-10 |
| 3. Proposal Command | v1.0 | 1/1 | Complete | 2026-02-10 |
| 4. Apply Execution Engine | v1.0 | 5/5 | Complete | 2026-02-10 |
| 5. Output Format Validation | v1.0 | 2/2 | Complete | 2026-02-10 |
| 6. Schema Foundation | v1.1 | 3/3 | Complete | 2026-02-13 |
| 7. Critical Blocker Agents | v1.1 | 2/2 | Complete | 2026-02-13 |
| 8. Pipeline Agent Schemas | v1.1 | 4/4 | Complete | 2026-02-13 |
| 9. Orchestrator & E2E | v1.1 | 3/3 | Complete | 2026-02-13 |
| 10. Meta-Agent & Tiers | v1.1 | 3/3 | Complete | 2026-02-13 |
| 11. Resume & Cleanup | v1.1 | 3/3 | Complete | 2026-02-16 |
| 12. Permission Migration | v1.1 | 4/4 | Complete | 2026-02-17 |
| 13. Consumer Testing Fixes | v1.1 | 6/6 | Complete | 2026-02-17 |
| 14. Serial Designer | v1.1 | 5/5 | Complete | 2026-02-18 |
| 15. Python Extraction + Retry | v1.1 | 3/3 | Complete | 2026-02-18 |
| 16. Reference + Traceability | v1.1 | 4/4 | Complete | 2026-02-19 |
| 17. Registry Consolidation | v1.1 | 4/4 | Complete | 2026-02-19 |
| 18. Archive + Changelog | v1.1 | 5/5 | Complete | 2026-02-23 |
| 19. DRY Refactoring | v1.1 | 3/3 | Complete | 2026-02-23 |
| 20. File Lifecycle | v1.1 | 3/3 | Complete | 2026-02-23 |
| 21. Apply --resume | v1.1 | 5/5 | Complete | 2026-02-24 |
| 22. Pipeline Correction | v1.1 | 5/5 | Complete | 2026-02-24 |
| 23. Build Delegation | v1.2 | 2/2 | Complete | 2026-03-03 |
| 24. CLI Autodetect & Config | v1.2 | 2/2 | Complete | 2026-03-03 |
| 25. Web Researcher | v1.2 | 2/2 | Complete | 2026-03-03 |
| 26. Research Incrementality | v1.2 | 2/2 | Complete | 2026-03-03 |
| 27. Discuss Auto-Research | v1.2 | 2/2 | Complete | 2026-03-03 |
| 28. External Developer | v1.2 | 2/2 | Complete | 2026-03-05 |
| 29. Catalog Script Infrastructure | v2.0 | 1/1 | Complete | 2026-03-10 |
| 30. Blueprint Searcher Agent | v2.0 | 2/2 | Complete | 2026-03-10 |
| 31. Proposal-Writer Enhancement | v2.0 | 2/2 | Complete | 2026-03-10 |
| 32. Developer Agent Enhancement | v2.0 | 2/2 | Complete | 2026-03-10 |
| 33. Verifier, Backpropagator & Summary | v2.0 | 2/2 | Complete | 2026-03-10 |
| 34. Lazy Blueprint Cache Fetch Script | v2.0 | 1/1 | Complete | 2026-03-10 |
| 35. Restrict Agent Blueprint File Access | 3/3 | Complete   | 2026-03-11 | - |
