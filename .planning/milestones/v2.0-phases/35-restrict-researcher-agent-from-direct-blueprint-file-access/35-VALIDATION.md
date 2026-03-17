---
phase: 35
slug: restrict-researcher-agent-from-direct-blueprint-file-access
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-11
---

# Phase 35 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven build (template compilation) + manual inspection |
| **Config file** | `pom.xml` |
| **Quick run command** | `mvn clean install -f judo-esm-fullstack-project-template-root/pom.xml` |
| **Full suite command** | `mvn clean install` |
| **Estimated runtime** | ~60 seconds |

---

## Sampling Rate

- **After every task commit:** Run `mvn clean install -f judo-esm-fullstack-project-template-root/pom.xml`
- **After every plan wave:** Run `mvn clean install`
- **Before `/gsd:verify-work`:** Full suite must be green
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|-----------|-------------------|-------------|--------|
| 35-01-01 | 01 | 1 | guard_common shared functions | build | `mvn clean install` | N/A | ⬜ pending |
| 35-01-02 | 01 | 1 | All guards import shared functions | build | `mvn clean install` | N/A | ⬜ pending |
| 35-02-01 | 02 | 1 | query-catalog.py describe command | manual | N/A (upstream repo) | N/A | ⬜ pending |
| 35-02-02 | 02 | 1 | query-catalog.py search command | manual | N/A (upstream repo) | N/A | ⬜ pending |
| 35-03-01 | 03 | 2 | Searcher agent has no Grep tool | manual | Inspect generated file | N/A | ⬜ pending |
| 35-03-02 | 03 | 2 | External developer Blueprint Access section | manual | Inspect generated file | N/A | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

*Existing infrastructure covers all phase requirements.* Maven build validates template compilation. Guard hooks are validated at template render time and at consumer project runtime.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| query-catalog.py `describe` command | Upstream change | Runs in judo-blueprint repo, not this template | Run `python3 query-catalog.py describe <id>` in judo-blueprint repo |
| query-catalog.py `search` command | Upstream change | Runs in judo-blueprint repo, not this template | Run `python3 query-catalog.py search <pattern>` in judo-blueprint repo |
| Searcher 3-pass strategy works end-to-end | Agent behavior | Requires running agent in consumer project | Deploy consumer project, invoke searcher agent |
| Guard blocks .blueprint-cache Read/Grep/Glob | Guard enforcement | Requires PreToolUse hook execution context | Test in consumer project with agent invocations |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
