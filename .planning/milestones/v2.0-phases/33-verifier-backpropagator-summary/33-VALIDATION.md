---
phase: 33
slug: verifier-backpropagator-summary
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 33 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven (mvn clean install) |
| **Config file** | pom.xml at project root |
| **Quick run command** | `mvn clean test -pl judo-esm-fullstack-project-template-common` |
| **Full suite command** | `mvn clean install` |
| **Estimated runtime** | ~30 seconds (quick), ~60 seconds (full) |

---

## Sampling Rate

- **After every task commit:** Run `mvn clean test -pl judo-esm-fullstack-project-template-common`
- **After every plan wave:** Run `mvn clean install`
- **Before `/gsd:verify-work`:** Full suite must be green + manual verification in generated project
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|-----------|-------------------|-------------|--------|
| TBD | 01 | 1 | VER-01 | manual-only | N/A — requires Claude Code hook execution | N/A | ⬜ pending |
| TBD | 01 | 1 | VER-02 | manual-only | N/A — requires agent execution | N/A | ⬜ pending |
| TBD | 01 | 1 | VER-03 | manual-only | N/A — requires agent execution | N/A | ⬜ pending |
| TBD | 01 | 1 | VER-04 | manual-only | N/A — requires agent execution | N/A | ⬜ pending |
| TBD | 02 | 1 | SUM-01 | code review | Read `generate_summary.py.hbs` — verify `## Blueprints Used` table generation | Wave 0 | ⬜ pending |
| TBD | 02 | 1 | SUM-02 | code review | Read `generate_summary.py.hbs` — verify `blueprints-used:` frontmatter generation | Wave 0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Modification of `verifier_guard.py.hbs` — add query-catalog.py whitelist for all three domains (VER-01, VER-02)
- [ ] Modification of `judo-verifier.md.hbs` — add Blueprint Verification section (VER-01..03)
- [ ] Modification of `judo-change-backpropagator.md.hbs` — add blueprint-aware fix task format (VER-04)
- [ ] Modification of `generate_summary.py.hbs` — add blueprint extraction and frontmatter (SUM-01, SUM-02)

*No new test framework needed. Behavioral validation is manual (agent execution in generated project).*

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Verifier queries blueprint detection queries | VER-01 | Requires Claude Code hook + agent execution | Run verify step with blueprint-tagged tasks; check verification.md |
| Verifier checks all domain layers | VER-02 | Requires agent execution + catalog | Verify verification.md shows multi-domain checks |
| verification.md has Blueprint column | VER-03 | Requires agent output | Inspect verification.md after verify step |
| Backpropagator creates blueprint-aware fix tasks | VER-04 | Requires agent execution with failed blueprint check | Trigger blueprint failure; verify fix task has re-read command |
| Guard blocks cross-domain or list access | VER-01..02 | Requires Claude Code hook dispatch | Attempt disallowed commands in verifier context |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
