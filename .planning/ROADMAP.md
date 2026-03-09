# Roadmap: JUDOSPEC Workflow Completion

## Milestones

- ✅ **v1.0 JUDOSPEC Execution Pipeline** -- Phases 1-5 (shipped 2026-02-11)
- ✅ **v1.1 Structured Agent Intelligence** -- Phases 6-22 (shipped 2026-02-26)
- ✅ **v1.2 Minor-Fixes** -- Phases 23-28 (shipped 2026-03-05)
- [ ] **v2.0 Domain Intelligence** -- Phases 29-31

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

- [ ] **Phase 29: Catalog Infrastructure** -- Clone script, query script, YAML registration, gitignore, graceful degradation
- [ ] **Phase 30: Proposal-Writer Catalog Integration** -- Guard extension, list-then-get querying, blueprint and best-practice embedding, reference transparency, max-entries cap
- [ ] **Phase 31: Command Integration and End-to-End** -- Proposal command wiring, catalog status reporting, full pipeline verification

## Phase Details

### Phase 29: Catalog Infrastructure
**Goal**: Consumer projects have idempotent access to the judo-blueprint catalog via shipped scripts that clone, version-track, and query catalog content
**Depends on**: Nothing (foundation phase)
**Requirements**: INFRA-01, INFRA-02, INFRA-03, INFRA-04, INFRA-05
**Success Criteria** (what must be TRUE):
  1. Running `ensure_blueprint_catalog.sh` in a consumer project clones judo-blueprint to `.claude/judo-blueprint/` with only `best-practices/` and `model-blueprints/` content (sparse checkout), and re-running it is a no-op when already current
  2. Running `query_catalog.py list --type model-blueprint` returns a compact table of catalog entries, and `query_catalog.py get <id>` returns full markdown content for a specific entry
  3. A `.catalog-version` file containing the current commit SHA exists after clone, and the script does a `git pull` for freshness before queries
  4. When the catalog is unavailable (no git, no network, clone fails), scripts exit with structured error codes and the pipeline can detect this to proceed without catalog enrichment
  5. `.claude/judo-blueprint/` appears in the generated `.gitignore` so catalog content is never committed to consumer repos
**Plans**: TBD

### Phase 30: Proposal-Writer Catalog Integration
**Goal**: Proposal-writer queries the catalog, selects relevant entries by domain, and embeds blueprint references and best-practice conventions directly into proposal.md and tasks.md
**Depends on**: Phase 29 (scripts must exist before agent can call them)
**Requirements**: ENRICH-01, ENRICH-02, ENRICH-03, ENRICH-04, ENRICH-05, ENRICH-06
**Success Criteria** (what must be TRUE):
  1. Proposal-writer uses Bash to run `query_catalog.py` with list-then-get pattern, filtering by domain (model/backend/frontend) and ranking by score to select relevant entries
  2. Proposal-writer guard allows Bash calls restricted to `query_catalog.py` invocations only and blocks all other Bash commands (fail-closed)
  3. Model-designer tasks in tasks.md contain `## Blueprint Reference` sections with creation mutations and entity descriptions from matched model blueprints
  4. Backend/frontend developer tasks in tasks.md contain `## Conventions` sections with relevant code patterns and conventions from matched best practices
  5. proposal.md contains a `## Catalog References` table listing all selected catalog items with IDs, scores, and selection rationale
**Plans**: TBD

### Phase 31: Command Integration and End-to-End
**Goal**: The proposal command orchestrates catalog availability before dispatch, reports catalog status on completion, and the full pipeline produces enriched proposals verified end-to-end
**Depends on**: Phase 30 (proposal-writer must be capable of consuming catalog before command wiring is testable)
**Requirements**: CMD-01, CMD-02
**Success Criteria** (what must be TRUE):
  1. Running `/judospec:proposal` executes `ensure_blueprint_catalog.sh` before dispatching the proposal-writer and passes the catalog path (or unavailability flag) to the agent
  2. Proposal completion summary includes a catalog status line showing either `Catalog: enriched (N items)` or `Catalog: unavailable (reason)`
  3. When catalog is unavailable, the full proposal pipeline still produces standard v1.2-quality proposals with no errors (graceful degradation verified end-to-end)
**Plans**: TBD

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
| 29. Catalog Infrastructure | v2.0 | 0/? | Not started | - |
| 30. Proposal-Writer Catalog Integration | v2.0 | 0/? | Not started | - |
| 31. Command Integration & E2E | v2.0 | 0/? | Not started | - |
