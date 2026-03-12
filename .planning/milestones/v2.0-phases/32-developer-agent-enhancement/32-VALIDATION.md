---
phase: 32
slug: developer-agent-enhancement
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 32 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | Maven (mvn clean install) — no Python unit test framework |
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
| TBD | 01 | 1 | DEV-01 | code review | Read `model_designer_guard.py.hbs` — verify model layer allowed, cross-layer blocked | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | DEV-02 | code review | Read `backend_developer_guard.py.hbs` — verify backend layer allowed | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | DEV-03 | code review | Read `frontend_developer_guard.py.hbs` — verify frontend layer allowed | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | DEV-04 | code review | Read each guard — verify best-practice list whitelist present | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | DEV-04 | code review | Read `blueprint-rule.md.hbs` — verify list + get workflow documented | Wave 0 | ⬜ pending |
| TBD | 01 | 1 | DEV-01..04 | build | `mvn clean install` — verify blueprint-rule.md in generated output | Wave 0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Create `blueprint-rule.md.hbs` — covers DEV-04 documentation
- [ ] Modification of `model_designer_guard.py.hbs` — covers DEV-01
- [ ] Modification of `backend_developer_guard.py.hbs` — covers DEV-02
- [ ] Modification of `frontend_developer_guard.py.hbs` — covers DEV-03
- [ ] Modification of `judo-model-designer.md.hbs`, `judo-backend-developer.md.hbs`, `judo-frontend-developer.md.hbs` — agent documentation
- [ ] Registration of `blueprint-rule.md.hbs` in `fullstack-project.yaml`

*No new test framework needed. All validation is template compilation + code review.*

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Developer agents query blueprint layers during task execution | DEV-01..03 | Requires agent execution in consumer project | Run `/judospec:apply` with blueprint-tagged tasks; verify agents query correct layers |
| Best-practice proactive discovery | DEV-04 | Requires agent execution + catalog | Run developer agent task; verify it lists and queries best-practices |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
