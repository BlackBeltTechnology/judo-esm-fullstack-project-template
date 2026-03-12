---
phase: 29
slug: catalog-script-infrastructure
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 29 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven + manual verification (no automated unit test for template output) |
| **Config file** | `judo-esm-fullstack-project-template-test/pom.xml` |
| **Quick run command** | `mvn clean install -DskipTests` |
| **Full suite command** | `mvn clean install` |
| **Estimated runtime** | ~60 seconds |

---

## Sampling Rate

- **After every task commit:** Run `mvn clean install -DskipTests`
- **After every plan wave:** Run `mvn clean install` + inspect generated output
- **Before `/gsd:verify-work`:** Full suite must be green + manual verification in consumer project
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|-----------|-------------------|-------------|--------|
| 29-01-01 | 01 | 1 | SCRIPT-03 | automated | `grep -q "judospec/.blueprint-cache/" judo-esm-fullstack-project-template-root/src/main/resources/gitignore` | ✅ | ⬜ pending |
| 29-01-01 | 01 | 1 | SCRIPT-01 | automated | `grep -q "fetch_blueprint_cache" judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` | ✅ | ⬜ pending |
| 29-01-01 | 01 | 1 | SCRIPT-02 | automated | `grep -q "sparse-checkout" judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` | ✅ | ⬜ pending |
| 29-01-01 | 01 | 1 | SCRIPT-04 | manual | Run `query-catalog.py --base-dir judospec/.blueprint-cache/ list` in consumer project | N/A | ⬜ pending |
| 29-01-02 | 01 | 1 | ALL | automated | `mvn clean install` | ✅ | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

Existing infrastructure covers all phase requirements. Maven build validates template syntax and packaging. Content verification uses grep on source files.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Sparse-clone produces correct directory structure | SCRIPT-02 | Requires SSH access to judo-blueprint repo + consumer project context | 1. Generate consumer project with `generateAgentCli=true` 2. Run `judo.sh generate-root` 3. Verify `ls judospec/.blueprint-cache/` shows model-blueprints/, best-practices/, query-catalog.py |
| query-catalog.py works from cache | SCRIPT-04 | Requires populated cache from live sparse-clone | 1. After generate-root, run `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list` 2. Verify catalog entries returned 3. Run `get <id> --layer domain` and verify content |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
