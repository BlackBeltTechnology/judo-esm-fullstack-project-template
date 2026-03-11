# Requirements: JUDOSPEC v2.0 Domain Intelligence

**Defined:** 2026-03-05 (revised 2026-03-11)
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

### Zero-Direct-Access Enforcement

- [x] **ACCESS-01**: `query-catalog.py` has a `describe <id>` subcommand that returns BLUEPRINT.md frontmatter + body text for one or more blueprints (no layer files) -- replaces searcher's direct BLUEPRINT.md Read
- [x] **ACCESS-02**: `query-catalog.py` has a `search <pattern>` subcommand that greps across all BLUEPRINT.md files for a case-insensitive regex pattern, returning matching blueprint IDs with context snippets -- replaces searcher's direct Grep
- [x] **ACCESS-03**: `guard_common.py.hbs` provides `check_blueprint_cache_access(tool_name, tool_input)` shared function that blocks Read, Grep, and Glob of any path containing `.blueprint-cache/`, called by every guard before allowing these tools
- [x] **ACCESS-04**: `guard_common.py.hbs` provides `check_catalog_bash_access(command, allowed_subcommands, allowed_layers, agent_name)` shared function that validates `query-catalog.py` Bash commands against per-agent policy -- replaces duplicated `validate_catalog_command` functions across guards
- [x] **ACCESS-05**: All 16 per-agent guard hooks call the two shared functions with per-agent parameters matching the access tier table: searcher (list/describe/search), developers (get+list per domain), verifier/proposal-writer (get all layers), researchers/testing/backpropagator (zero access)
- [x] **ACCESS-06**: Blueprint-searcher agent definition has Grep removed from tools and hook matcher, 3-pass strategy uses `describe` and `search` commands instead of direct Read/Grep
- [x] **ACCESS-07**: External developer agent definition has `## Blueprint Access` section with backend+frontend tier, `@.claude/rules/blueprint-rule.md` reference, and guard hook matcher updated to include Grep and Glob
- [x] **ACCESS-08**: Proposal command searcher dispatch prompt references `describe` and `search` instead of Read BLUEPRINT.md and Grep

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
| ACCESS-01 | Phase 35 | Complete |
| ACCESS-02 | Phase 35 | Complete |
| ACCESS-03 | Phase 35 | Complete |
| ACCESS-04 | Phase 35 | Complete |
| ACCESS-05 | Phase 35 | Complete |
| ACCESS-06 | Phase 35 | Complete |
| ACCESS-07 | Phase 35 | Complete |
| ACCESS-08 | Phase 35 | Complete |

**Coverage:**
- v2.0 requirements: 29 total (SCRIPT: 4, SEARCH: 5, PROP: 3, DEV: 4, VER: 4, SUM: 2, LAZY: 4, ACCESS: 8)
- Mapped to phases: 29 (100%)
- Unmapped: 0

---
*Requirements defined: 2026-03-05*
*Last updated: 2026-03-11 after Phase 35 planning (added ACCESS-01 through ACCESS-08 for zero-direct-access enforcement)*
