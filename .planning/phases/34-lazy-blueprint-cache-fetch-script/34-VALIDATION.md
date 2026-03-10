---
phase: 34
slug: lazy-blueprint-cache-fetch-script
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-03-10
---

# Phase 34 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | bash + manual verification (template project — no unit test runner) |
| **Config file** | none — validation via mvn build + file inspection |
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
| *To be filled by planner* | | | | | | | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

*Existing infrastructure covers all phase requirements.*

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| judo.sh.hbs matches develop | SC-1 | Template diff requires git comparison | `git diff develop -- judo-esm-fullstack-project-template-root/src/main/resources/.claude/judo.sh.hbs` |
| ensure script sparse-clones correctly | SC-2 | Requires network + git SSH access | Generate project, run `python3 .claude/scripts/ensure_blueprint_cache.py`, verify `judospec/.blueprint-cache/` contents |
| Agents call ensure before query | SC-3 | Requires reading generated agent files | Inspect generated blueprint-rule.md and proposal.md for ensure calls |
| Idempotent re-run | SC-4 | Requires running script twice | Run ensure script twice, verify second run is instant no-op |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
