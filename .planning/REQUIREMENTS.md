# Requirements: JUDOSPEC v2.0 Domain Intelligence

**Defined:** 2026-03-05 (revised 2026-03-10)
**Core Value:** Structured, safe agent orchestration -- sandboxed commands coordinate domain-specific agents with guard hooks, output validators, and context injection

## v2.0 Requirements

Requirements for wiring judo-blueprint catalog into the JUDOSPEC agent pipeline. Layered access model: planners see descriptions only, developers see implementation per domain, verifiers see detection queries + implementation.

### Catalog Script Infrastructure

- [x] **SCRIPT-01**: `judo.sh.hbs` generate-root profile includes an inline bash function that sparse-clones judo-blueprint `develop` branch (SSH: `git@github.com:BlackBeltTechnology/judo-blueprint.git`) into `judospec/.blueprint-cache/`, pulling `query-catalog.py`, all `model-blueprints/` content, and all `best-practices/` content via allowlist sparse-checkout
- [x] **SCRIPT-02**: The sparse-clone mirrors exact judo-blueprint directory structure inside `judospec/.blueprint-cache/` — includes BLUEPRINT.md, layer files (model.md, backend.md, frontend.md), best-practice .md files, and query-catalog.py; excludes tests/, pom.xml, .github/, agent-docs/, README.md, PROGRESS.md
- [x] **SCRIPT-03**: Static `.gitignore` file includes `judospec/.blueprint-cache/` entry so cached content is never committed (no .hbs conversion needed)
- [x] **SCRIPT-04**: `query-catalog.py` (pulled from judo-blueprint as-is) accepts `--base-dir <path>` parameter to operate against the cache directory; provides `list` and `get <id> --layer <domain>` commands; missing cache directory or missing layer file returns error with guidance (exit 1)

### Blueprint Searcher Agent

- [x] **SEARCH-01**: New `judo-blueprint-searcher` agent registered in `resolve_tier.py` AGENT_TIERS
- [x] **SEARCH-02**: Proposal command dispatches blueprint-searcher before proposal-writer, XML output validated by PostToolUse hook
- [x] **SEARCH-03**: Searcher reads ONLY descriptions + scores from BLUEPRINT.md frontmatter and best-practice frontmatter (never implementation files)
- [x] **SEARCH-04**: Searcher pattern-matches against change proposal to select relevant blueprints/best-practices, scores by relevance x catalog score
- [x] **SEARCH-05**: Searcher returns selected blueprint names + descriptions + relevance scores via structured XML for the proposal command to pass to proposal-writer

### Proposal Writer Enhancement

- [x] **PROP-01**: Proposal-writer receives blueprint searcher XML results and wires blueprint identifiers (names) into model-designer task descriptions
- [ ] **PROP-02**: Proposal-writer wires best-practice identifiers into backend/frontend developer task descriptions
- [x] **PROP-03**: Proposal-writer does NOT access implementation details -- only names + descriptions from searcher output

### Developer Agent Enhancement

- [x] **DEV-01**: Model-designer can query `model.md` layer for blueprints mentioned in their tasks via query-catalog.py
- [x] **DEV-02**: Backend-developer can query `backend.md` layer for blueprints mentioned in their tasks via query-catalog.py
- [x] **DEV-03**: Frontend-developer can query `frontend.md` layer for blueprints mentioned in their tasks via query-catalog.py
- [x] **DEV-04**: Developer agents have best-practices available as a pattern-matching reference -- auto-query when work matches a best-practice pattern name

### Verifier Enhancement

- [x] **VER-01**: Verifier can query detection queries from blueprints (model.md detection section)
- [x] **VER-02**: Verifier can query implementation details per domain to verify correctness against blueprint
- [x] **VER-03**: Verifier signals which specific blueprint was not correctly implemented in verification.md
- [x] **VER-04**: Backpropagator receives blueprint error signal from verifier and instructs developer to re-read the specific blueprint implementation

### Summary Blueprint Tracking

- [x] **SUM-01**: Summarizer agent extracts blueprint identifiers referenced in tasks.md and includes a `## Blueprints Used` section in the change summary
- [x] **SUM-02**: Summary frontmatter includes `blueprints-used:` list with blueprint IDs and their domains for traceability

### Lazy Blueprint Cache Fetch

- [x] **LAZY-01**: `judo.sh.hbs` is reverted to the develop branch version — no `fetch_blueprint_cache` function, no blueprint-related code in generate-root (supersedes SCRIPT-01 eager fetch with lazy approach)
- [x] **LAZY-02**: A new `ensure_blueprint_cache.py.hbs` template in `.claude/scripts/` handles sparse-cloning judo-blueprint into `judospec/.blueprint-cache/` on first invocation (lazy fetch), registered in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- [x] **LAZY-03**: All agents and commands that use `query-catalog.py` call the ensure script before querying — blueprint-rule.md has a Cache Prerequisite section (covers developer agents + verifier), proposal.md Step 3a calls ensure before dispatching searcher
- [x] **LAZY-04**: The ensure script is idempotent: if `.blueprint-cache/` exists, exits 0 immediately (no network call); `--refresh` flag wipes and re-clones; clone failure exits non-zero with stderr warning

## v2.x Requirements

Deferred to future release. Tracked but not in current roadmap.

### Differentiators

- **DF-01**: Two-phase dispatch -- proposal-writer outputs selected IDs in XML, orchestrator fetches full content and re-dispatches for improved relevance
- **DF-02**: Detection query pre-check -- verify entity not already present in model before embedding blueprint
- **DF-03**: Usage feedback loop -- record which catalog items produced successful implementations via archiver extension (partially addressed by SUM-01/SUM-02)
- **DF-04**: Category-aware grouping -- group multiple related best practices into single conventions block
- **DF-05**: Discuss integration -- review and modify selected catalog items before finalization

## Out of Scope

| Feature | Reason |
|---------|--------|
| Full catalog dump into prompt | Context overflow -- 300 entries at ~3KB each = ~900KB |
| Vector embeddings for semantic search | Over-engineered -- domain filtering + score ranking sufficient for 300 entries |
| Auto-catalog-updates (webhook/CI) | Complexity for marginal freshness gain -- pull-before-query sufficient |
| Baked-in catalog content in agent templates | Stale at template-generation time -- live clone preferred |
| Developers seeing ALL catalog content | Information asymmetry by design -- only relevant items per domain |
| Planners seeing implementation details | Separation of concerns -- planners wire names, developers read implementation |

## Traceability

Which phases cover which requirements. Updated during roadmap creation.

| Requirement | Phase | Status |
|-------------|-------|--------|
| SCRIPT-01 | Phase 29 | Complete (superseded by LAZY-01) |
| SCRIPT-02 | Phase 29 | Complete |
| SCRIPT-03 | Phase 29 | Complete |
| SCRIPT-04 | Phase 29 | Complete |
| SEARCH-01 | Phase 30 | Complete |
| SEARCH-02 | Phase 30 | Complete |
| SEARCH-03 | Phase 30 | Complete |
| SEARCH-04 | Phase 30 | Complete |
| SEARCH-05 | Phase 30 | Complete |
| PROP-01 | Phase 31 | Complete |
| PROP-02 | Phase 31 | Pending |
| PROP-03 | Phase 31 | Complete |
| DEV-01 | Phase 32 | Complete |
| DEV-02 | Phase 32 | Complete |
| DEV-03 | Phase 32 | Complete |
| DEV-04 | Phase 32 | Complete |
| VER-01 | Phase 33 | Complete |
| VER-02 | Phase 33 | Complete |
| VER-03 | Phase 33 | Complete |
| VER-04 | Phase 33 | Complete |
| SUM-01 | Phase 33 | Complete |
| SUM-02 | Phase 33 | Complete |
| LAZY-01 | Phase 34 | Complete |
| LAZY-02 | Phase 34 | Complete |
| LAZY-03 | Phase 34 | Complete |
| LAZY-04 | Phase 34 | Complete |

**Coverage:**
- v2.0 requirements: 21 total (SCRIPT: 4, SEARCH: 5, PROP: 3, DEV: 4, VER: 4, SUM: 2, LAZY: 4)
- Mapped to phases: 21 (100%)
- Unmapped: 0

---
*Requirements defined: 2026-03-05*
*Last updated: 2026-03-10 after Phase 34 planning (added LAZY-01 through LAZY-04 for lazy blueprint cache fetch)*
