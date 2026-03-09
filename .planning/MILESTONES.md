# Milestones

## v1.2 Minor-Fixes (Shipped: 2026-03-05)

**Phases completed:** 6 phases (23-28), 12 plans, 21 tasks
**Timeline:** 3 days (2026-03-03 → 2026-03-05)
**Feat commits:** 21
**Files:** 81 modified, +8,554 / -1,770 lines
**Git range:** feat(23-02)..feat(28-02)
**Requirements:** 24 total (24 complete)

**Delivered:** Pipeline hardening and new agent capabilities — build delegation enforcement, CLI autodetection, web research pipeline, incremental research with delta tracking, priority-based discuss flow, and external developer agent for non-JUDO features.

**Key accomplishments:**
- Build delegation — only judo-verifier runs builds; developer guards block `./judo.sh build`; apply orchestrator dispatches verifier before E2E (Phase 23)
- CLI autodetect + config UX — shared `check_cli_jar_exists()` in guard_common; config command streamlined from 5+ to exactly 2 AskUserQuestion calls (Phase 24)
- Web researcher agent — `judo-web-researcher` with WebFetch/WebSearch, fail-closed guard, prefix-based validator, auto-detect-confirm-dispatch pattern in research command (Phase 25)
- Research incrementality — `research_delta.py` for append-only mode with delta file tracking; unified domain + web topic multiSelect; `## Files Analyzed` section in all 4 researchers (Phase 26)
- Discuss auto-research — priority-based question flow (high/low), single finalization dispatch (2 vs N+1), override gate, Source attribution on self-answers (Phase 27)
- External developer agent — `judo-external-developer` with 14-command Bash whitelist, JUDO blocklist guard, `research/web/` directory suffix glob convention, full pipeline integration (Phase 28)

---

## v1.0 JUDOSPEC Execution Pipeline (Shipped: 2026-02-11)

**Phases completed:** 5 phases, 14 plans, 28 commits
**Timeline:** 2 days (2026-02-10 → 2026-02-11), 0.63 hours execution time
**Files:** 39 modified, +4,589 / -1,114 lines
**Git range:** feat(01-01)..feat(05-02)

**Delivered:** Complete JUDOSPEC execution pipeline — research through proposal, apply (wave execution), verification, backpropagation, and git delegation — making the full agent-driven development workflow functional end-to-end.

**Key accomplishments:**
- Guard hooks hardened to fail closed with sys.exit(2), establishing security convention for all hooks
- 4 new agent templates (proposal-writer, verifier, backpropagator, git-manager) with fail-closed guards
- `/judospec:proposal` orchestrator command with research validation gate
- `/judospec:apply` execution engine with wave execution, model finalize (T-FINALIZE), verification with 4 supervision levels, backpropagation retry loop (3x max), git delegation
- 5 PostToolUse validator hooks for all pipeline agents (researchers, summarizer, proposal-writer, verifier, backpropagator)
- Complete E2E pipeline verified: Research → Proposal → Apply → Verify → Archive

---


## v1.1 Structured Agent Intelligence (Shipped: 2026-02-26)

**Phases completed:** 17 phases (6-22), 65 plans, 116 tasks
**Timeline:** 12 days (2026-02-13 → 2026-02-24)
**Commits:** 156 (+ 18 quick task commits)
**Files:** 465 unique files modified, +86,867 / -23,605 lines
**Templates:** 91 .hbs files, 19,266 LOC
**Git range:** feat(06-01)..docs(22-05)
**Requirements:** 68 total (67 complete, 1 modified)

**Delivered:** Structured agent intelligence — every agent self-describing via XML schemas, orchestrators schema-aware, intelligent meta-agent entry point with mini-apply, 3-tier model propagation, consolidated registry (no meta.json/state.md), archive with changelog, and pipeline error recovery with `/judospec:discuss` and `--resume`.

**Key accomplishments:**
- Per-agent XML schemas with generic validation hook — all 15 agents produce self-describing XML via `--output-fields`, validated by `format-agent-decision.py` (Phases 6-8)
- Schema-aware orchestrators and E2E testing — apply, research, proposal commands parse structured XML; `judo-e2e-testing` wired into apply pipeline with backend pre-flight (Phase 9)
- Intelligent meta-agent entry point — AGENTS.md.hbs routes by scope (mini-apply for small changes, full pipeline for large); 3-tier model system (reasoning/implementation/utility) (Phase 10)
- Registry consolidation — eliminated meta.json and state.md, unified on registry.db; removed supervision_level; gap-comparison replaces counter-based retry detection (Phases 15-17)
- Archive enhancement and DRY refactoring — judo-archiver/summarizer agents, keep-a-changelog format, shared rule files for orchestrator patterns, centralized template_manager.py (Phases 18-20)
- Pipeline correction and resume — `--resume` flag for partial execution recovery, `/judospec:discuss` for design Q&A, backpropagation-on-resume for interrupted executions (Phases 21-22)

**Tech debt carried forward:**
- TIER-03: Task tool model parameter workaround (build-time frontmatter instead of runtime override)
- DRY-02/DRY-04: arg-resolution.md and file-validation.md deleted post-milestone (content inlined back)
- template_manager.py scaffold() function not tested end-to-end at runtime (indirect validation via Phase 22)

---

