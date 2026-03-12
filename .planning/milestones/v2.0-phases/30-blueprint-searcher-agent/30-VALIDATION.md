---
phase: 30
slug: blueprint-searcher-agent
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 30 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven (mvn clean install) — no unit test framework for Python hooks |
| **Config file** | pom.xml at project root |
| **Quick run command** | `mvn clean install -pl judo-esm-fullstack-project-template-root` |
| **Full suite command** | `mvn clean install` |
| **Estimated runtime** | ~60 seconds |

---

## Sampling Rate

- **After every task commit:** Run `mvn clean install -pl judo-esm-fullstack-project-template-root`
- **After every plan wave:** Run `mvn clean install`
- **Before `/gsd:verify-work`:** Full suite must be green
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|-----------|-------------------|-------------|--------|
| 30-01-01 | 01 | 1 | SEARCH-01 | build | `mvn clean install` + verify `.claude/agents/judo-blueprint-searcher.md` in output | ❌ W0 | ⬜ pending |
| 30-01-02 | 01 | 1 | SEARCH-03 | code review | Read `blueprint_searcher_guard.py.hbs` — verify `validate_read_path` blocks layer files | ❌ W0 | ⬜ pending |
| 30-01-03 | 01 | 1 | SEARCH-01 | build | `mvn clean install` — verify `resolve_tier.py.hbs` includes `judo-blueprint-searcher` | ✅ | ⬜ pending |
| 30-01-04 | 01 | 1 | SEARCH-02 | build | `mvn clean install` — verify `context_files.py.hbs` includes searcher entry | ✅ | ⬜ pending |
| 30-01-05 | 01 | 1 | SEARCH-02 | code review | Inspect `proposal.md.hbs` for `Task(judo-blueprint-searcher)` in allowed-tools + Step 3a | ✅ | ⬜ pending |
| 30-01-06 | 01 | 1 | SEARCH-01 | build | `mvn clean install` — verify YAML registration generates files | ❌ W0 | ⬜ pending |
| 30-01-07 | 01 | 1 | SEARCH-04, SEARCH-05 | code review | Verify three-pass strategy + XML schema in agent instructions | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `.claude/agents/judo-blueprint-searcher.md.hbs` — agent template for SEARCH-01, SEARCH-04, SEARCH-05
- [ ] `.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs` — guard hook for SEARCH-03
- [ ] Registration in `fullstack-project.yaml` — two entries for SEARCH-01

*Existing infrastructure covers resolve_tier.py, context_files.py, and proposal.md.hbs — modifications only.*

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Guard blocks model.md/backend.md/frontend.md | SEARCH-03 | No Python test framework for hooks; template generates consumer files | Read guard source, verify blocked file list and path normalization |
| Three-pass search strategy documented in agent | SEARCH-04 | Agent behavior is defined by instructions, not testable in template build | Review agent .hbs instructions section for Pass 1/2/3 |
| XML schema validated by SubagentStop | SEARCH-05 | SubagentStop runs at Claude Code runtime, not template build | Verify `format_agent_decision.py` invocation with correct `--output-fields` |
| Proposal dispatches searcher before writer | SEARCH-02 | Dispatch flow is command orchestration, tested in consumer project | Read proposal.md.hbs Step 3a instructions and allowed-tools list |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
