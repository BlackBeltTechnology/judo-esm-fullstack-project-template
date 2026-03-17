# Project Retrospective

*A living document updated after each milestone. Lessons feed forward into future planning.*

## Milestone: v1.2 — Minor-Fixes

**Shipped:** 2026-03-05
**Phases:** 6 | **Plans:** 12 | **Tasks:** 21

### What Was Built
- Build delegation enforcement — verifier-only build policy with guard enforcement across all developer agents
- CLI autodetection + config UX — graceful missing-jar handling, 2-call config flow
- Web research pipeline — new web researcher agent with fail-closed guard, integrated into research command
- Research incrementality — delta tracking via research_delta.py, per-domain multiSelect, Files Analyzed sections
- Priority-based discuss flow — high/low question batching, single finalization dispatch, override gate
- External developer agent — judo-external-developer with Bash whitelist guard, JUDO blocklist, full pipeline integration

### What Worked
- Parallel plan execution within waves — both Phase 28 plans ran simultaneously with no conflicts (different files)
- Consistent patterns across phases — each new agent (web-researcher, external-developer) followed the established guard/validator/YAML-registration template, reducing planning effort
- Incremental complexity — Phase 25 (web researcher) laid groundwork that Phase 26 (incrementality) and Phase 28 (external developer) built on cleanly
- Phase verification caught the EXTDEV traceability gap in REQUIREMENTS.md (still showed "Planned") — automated spot-checks work

### What Was Inefficient
- Summary one-liner extraction returned null — summary-extract tool didn't parse accomplishment lines from SUMMARY.md files, requiring manual grep fallback
- Some ROADMAP.md tracking inconsistencies accumulated (Phase 28 plan checkboxes still unchecked, Phase 28 missing milestone column in progress table) — these are cosmetic but suggest the progress-update tooling could be more thorough
- No milestone audit was run — proceeding without an audit is faster but skips cross-phase integration verification

### Patterns Established
- Directory suffix glob convention — entries ending with `/` in AGENT_CONTEXT dicts trigger `*.md` glob at runtime (enables dynamic file sets like `research/web/`)
- Whitelist-first Bash enforcement — external developer guard uses explicit command whitelist (14 commands) instead of blocklist-only for defense-in-depth
- SDD alternative subtext at research time only — suggest alternatives early (research), don't nag during execution (proposal/apply)
- Gate rules for conditional agent assignment — proposal-writer checks for prerequisite artifacts (research/web/) before assigning specialized agents

### Key Lessons
1. Phase dependencies create a natural complexity ramp — web researcher (25) -> incrementality (26) -> discuss auto-research (27) -> external developer (28) each built on the previous, making later phases easier to plan
2. Guard hooks are the primary safety mechanism — every new agent needs a dedicated guard that blocks infrastructure access, not just documentation warnings
3. Pipeline integration is always a separate plan — creating an agent (plan 01) and wiring it into the pipeline (plan 02) are naturally parallel but conceptually distinct work items

### Cost Observations
- Model mix: ~70% sonnet (executor agents), ~20% sonnet (verifier), ~10% orchestrator (inherit/opus)
- Sessions: 3 sessions across 3 days
- Notable: Phase 28 completed in ~12 minutes (2 parallel agents, ~6 min each) — parallel execution halves wall-clock time for independent plans

---

## Cross-Milestone Trends

### Process Evolution

| Milestone | Phases | Plans | Tasks | Timeline | Key Change |
|-----------|--------|-------|-------|----------|------------|
| v1.0 | 5 | 14 | 28 | 2 days | Initial pipeline — research through apply |
| v1.1 | 17 | 65 | 116 | 12 days | Schema-aware agents, registry consolidation, resume |
| v1.2 | 6 | 12 | 21 | 3 days | Pipeline hardening, new agents, incremental research |

### Top Lessons (Verified Across Milestones)

1. Guard hooks fail-closed (sys.exit(2)) is the correct default — established v1.0, reinforced v1.1 (XML denial protocol), extended v1.2 (whitelist-first for external developer)
2. One agent = one guard + one YAML entry + pipeline wiring — established v1.0 (5 agents), scaled v1.1 (15 agents), confirmed v1.2 (2 new agents follow identical pattern)
3. Parallel plan execution within waves saves significant time — confirmed v1.2 Phase 28 (2 plans, 0 file conflicts, ~6 min vs ~12 min sequential)
