# Requirements: JUDOSPEC v2.0 Domain Intelligence

**Defined:** 2026-03-05
**Core Value:** Structured, safe agent orchestration -- sandboxed commands coordinate domain-specific agents with guard hooks, output validators, and context injection

## v2.0 Requirements

Requirements for wiring judo-blueprint catalog into the JUDOSPEC proposal pipeline. Each maps to roadmap phases.

### Catalog Infrastructure

- [ ] **INFRA-01**: Consumer project can clone judo-blueprint repo to `.claude/judo-blueprint/` via an idempotent shell script with sparse checkout (best-practices/ + model-blueprints/ only)
- [ ] **INFRA-02**: Consumer project has `query_catalog.py` shipped as .hbs template with `list` and `get` subcommands, registered in fullstack-project.yaml
- [ ] **INFRA-03**: Clone script tracks catalog version via `.catalog-version` SHA file and does pull-before-query for freshness
- [ ] **INFRA-04**: Pipeline produces standard v1.2-quality proposals when catalog is unavailable (graceful degradation, no errors)
- [ ] **INFRA-05**: `.claude/judo-blueprint/` is added to `.gitignore.hbs` template to prevent accidental commits

### Proposal Enrichment

- [ ] **ENRICH-01**: Proposal-writer can query catalog via Bash using list-then-get pattern with domain filtering and score-based ranking
- [ ] **ENRICH-02**: Proposal-writer guard allows Bash restricted to `query_catalog.py` invocations only (narrow whitelist, fail-closed for all other Bash)
- [ ] **ENRICH-03**: Proposal-writer embeds relevant model blueprint content (creation mutations, entity descriptions) as `## Blueprint Reference` sections in model-designer task descriptions
- [ ] **ENRICH-04**: Proposal-writer embeds relevant best-practice content (code patterns, conventions) as `## Conventions` sections in backend/frontend developer task descriptions
- [ ] **ENRICH-05**: Proposal-writer writes `## Catalog References` table in proposal.md listing all selected items with IDs, scores, and selection rationale
- [ ] **ENRICH-06**: Max entries cap (default 8) prevents context window overflow in proposal-writer

### Command Integration

- [ ] **CMD-01**: Proposal command runs `ensure_blueprint_catalog.sh` before dispatching proposal-writer and passes catalog path or unavailability flag
- [ ] **CMD-02**: Proposal completion summary includes catalog status line (`Catalog: enriched (N items)` vs `Catalog: unavailable (reason)`)

## v2.x Requirements

Deferred to future release. Tracked but not in current roadmap.

### Differentiators

- **DF-01**: Two-phase dispatch -- proposal-writer outputs selected IDs in XML, orchestrator fetches full content and re-dispatches for improved relevance
- **DF-02**: Detection query pre-check -- verify entity not already present in model before embedding blueprint
- **DF-03**: Usage feedback loop -- record which catalog items produced successful implementations via archiver extension
- **DF-04**: Category-aware grouping -- group multiple related best practices into single conventions block
- **DF-05**: Discuss integration -- review and modify selected catalog items before finalization

## Out of Scope

| Feature | Reason |
|---------|--------|
| Full catalog dump into prompt | Context overflow -- 300 entries at ~3KB each = ~900KB |
| Vector embeddings for semantic search | Over-engineered -- domain filtering + score ranking sufficient for 300 entries |
| JIT catalog queries at apply time by developers | Decision: planner reads all details and bakes them in |
| Auto-catalog-updates (webhook/CI) | Complexity for marginal freshness gain -- pull-before-query sufficient |
| Baked-in catalog content in agent templates | Stale at template-generation time -- live clone preferred |
| New agents or commands | Extends proposal-writer, no new pipeline components |

## Traceability

Which phases cover which requirements. Updated during roadmap creation.

| Requirement | Phase | Status |
|-------------|-------|--------|
| INFRA-01 | Phase 29 | Pending |
| INFRA-02 | Phase 29 | Pending |
| INFRA-03 | Phase 29 | Pending |
| INFRA-04 | Phase 29 | Pending |
| INFRA-05 | Phase 29 | Pending |
| ENRICH-01 | Phase 30 | Pending |
| ENRICH-02 | Phase 30 | Pending |
| ENRICH-03 | Phase 30 | Pending |
| ENRICH-04 | Phase 30 | Pending |
| ENRICH-05 | Phase 30 | Pending |
| ENRICH-06 | Phase 30 | Pending |
| CMD-01 | Phase 31 | Pending |
| CMD-02 | Phase 31 | Pending |

**Coverage:**
- v2.0 requirements: 13 total
- Mapped to phases: 13
- Unmapped: 0

---
*Requirements defined: 2026-03-05*
*Last updated: 2026-03-05 after roadmap creation*
