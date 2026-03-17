---
phase: 31
slug: proposal-writer-enhancement
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 31 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven (mvn clean install) — no unit test framework for Python hooks |
| **Config file** | pom.xml at project root |
| **Quick run command** | `mvn clean install -pl judo-esm-fullstack-project-template-root` |
| **Full suite command** | `mvn clean install` |
| **Estimated runtime** | ~30 seconds (quick), ~60 seconds (full) |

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
| TBD | 01 | 1 | PROP-01 | code review | Read `judo-blueprint-searcher.md.hbs` — verify `<domains>` in output schema | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | PROP-01 | code review | Read `judo-proposal-writer.md.hbs` — verify Blueprint Wiring section | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | PROP-01 | code review | Read `proposal_writer_validator.py.hbs` — verify `blueprints:` accepted | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | PROP-03 | code review | Read `proposal_writer_guard.py.hbs` — verify `get` allowed, `list` blocked | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | PROP-03 | build | `mvn clean install` — verify generated guard has Bash whitelist | Wave 0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Modification of `judo-blueprint-searcher.md.hbs` — extend XML output schema with `<domains>` (PROP-01 prerequisite)
- [ ] Modification of `judo-proposal-writer.md.hbs` — add Bash to tools, add Blueprint Wiring section (PROP-01, PROP-03)
- [ ] Modification of `proposal_writer_guard.py.hbs` — add Bash handler + update matcher regex (PROP-03)
- [ ] Modification of `proposal_writer_validator.py.hbs` — accept optional `blueprints:` field (PROP-01)
- [ ] Modification of `proposal.md.hbs` — inject searcher XML in proposal-writer prompt (PROP-01)

*No new test infrastructure needed. All validation is template compilation + code review.*

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Proposal-writer wires blueprint IDs into tasks.md | PROP-01 | Requires agent execution in consumer project | Run `/judospec:proposal` in a generated project; verify tasks.md has `blueprints:` field |
| Guard blocks `query-catalog.py list` | PROP-03 | Requires Claude Code hook dispatch | Attempt `list` command in agent context; verify block |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
