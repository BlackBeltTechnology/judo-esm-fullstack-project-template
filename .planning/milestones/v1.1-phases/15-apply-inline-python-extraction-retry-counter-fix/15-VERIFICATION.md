---
phase: 15-apply-inline-python-extraction-retry-counter-fix
verified: 2026-02-18T13:00:00Z
status: passed
score: 8/8 must-haves verified
re_verification: false
---

# Phase 15: Apply Inline Python Extraction + Retry Counter Fix — Verification Report

**Phase Goal:** Restore zero inline Python convention in apply.md.hbs by making retry counter management fully hook-driven via registry.db, introduce XML deny protocol in xml-rule.md, and fix the broken retry limit recovery flow
**Verified:** 2026-02-18T13:00:00Z
**Status:** passed
**Re-verification:** No — initial verification

---

## Requirement IDs Note

Plans 15-01, 15-02, 15-03 declare requirement IDs `Integration-1`, `Integration-2`, `Flow-1`. These IDs do **not** appear as formal `**REQ-ID**` entries in `.planning/REQUIREMENTS.md`. They are informal audit gap labels referenced in ROADMAP.md:

> **Gap Closure**: Closes audit gaps — Integration #1 (inline Python regression), Integration #2 (--reset-retries not implemented), Flow #1 (retry limit recovery)

REQUIREMENTS.md does not have a traceability section for these IDs. This is expected: Phase 16 is explicitly tasked with bookkeeping (`REQUIREMENTS.md traceability update`). The gap labels map directly to the 8 ROADMAP success criteria, which are fully verified below. No orphaned formal requirements are blocked.

---

## Goal Achievement

### Observable Truths (from ROADMAP Success Criteria)

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | `judospec_registry.py` has `model_verify_retries` and `acceptance_verify_retries` INTEGER DEFAULT 0 columns + `get_retry_counters()`, `increment_retry_counter()`, `reset_retry_counters()` functions | VERIFIED | All 3 functions found at lines 411, 441, 481; columns at lines 218-219 in `_migrate_schema()` |
| 2 | All 4 inline `python3 -c` blocks in apply.md.hbs deleted — hooks handle all retry counter management | VERIFIED | Grep for `python3 -c` returns 0 matches in apply.md.hbs |
| 3 | New PreToolUse:Skill hook (`reset-retry-counters.py`) resets retry counters to 0 and NEVER denies the Skill call | VERIFIED | File exists; grep for `sys.exit(2)` and `block_response` return 0 matches; all paths exit 0 |
| 4 | `verify-retry-limit.py` uses registry (no state.md/meta.json), atomically increments + checks limit, emits XML `<denial>` with `<delegate_to>user</delegate_to>` when limit exceeded | VERIFIED | grep for `state.md`/`meta.json` returns 0 matches; `increment_retry_counter` import + call confirmed; `<denial>` and `delegate_to>user` both present |
| 5 | `verify-retry-limit.py` error message: "Re-run /judospec:apply to start fresh" with context-appropriate guidance | VERIFIED | All 3 strings confirmed: `Re-run /judospec:apply`, `Check model research and entity definitions.`, `Check test failures and integration issues.` |
| 6 | `xml-rule.md` has "Hook Denial Protocol" section with `<denial>` XML format, `<status>`, `<reason>`, `<delegate_to>` elements | VERIFIED | Section at line 64; elements table at line 79; full format documented |
| 7 | `apply.md.hbs` has generic orchestrator denial handler for `<delegate_to>user</delegate_to>` signals and PreToolUse:Skill hook in frontmatter | VERIFIED | Skill matcher at frontmatter line 18; `Handling Hook Denials` section at line 151; `delegate_to>user` detected |
| 8 | `reset-retry-counters.py` registered in fullstack-project.yaml with `conditionExpression: "#shouldGenerateAgentCli()"` | VERIFIED | Entry confirmed at lines 1148-1154 of fullstack-project.yaml |

**Score:** 8/8 truths verified

---

## Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` | Retry counter schema migration + 3 new functions | VERIFIED | `reset_retry_counters`, `increment_retry_counter`, `get_retry_counters` all present; `model_verify_retries INTEGER DEFAULT 0` in `_migrate_schema()` |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/xml-rule.md.hbs` | Hook Denial Protocol documentation | VERIFIED | "## Hook Denial Protocol" section present with `<denial>` format, elements table, output channel guidance, orchestrator handling |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs` | PreToolUse:Skill utility hook for counter reset | VERIFIED | File exists; imports `reset_retry_counters`; handles all 7 behavior matrix cases; never denies (no exit 2 or block_response) |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` | Enhanced PreToolUse:Task guard with increment + XML deny | VERIFIED | Imports `increment_retry_counter`; atomic increment-then-check pattern; `<denial>` XML with `<delegate_to>user</delegate_to>` on limit exceeded |
| `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` | Registration for reset-retry-counters.py | VERIFIED | Entry with `conditionExpression: "#shouldGenerateAgentCli()"` confirmed |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` | Zero inline Python, Skill hook, denial handler | VERIFIED | 0 occurrences of `python3 -c`; Skill matcher in frontmatter; "Handling Hook Denials" section present |

---

## Key Link Verification

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `judospec_registry.py.hbs _migrate_schema()` | `changes` table | `ALTER TABLE ADD COLUMN model_verify_retries INTEGER DEFAULT 0` | WIRED | Line 218: `("model_verify_retries", "INTEGER DEFAULT 0")` confirmed |
| `judospec_registry.py.hbs increment_retry_counter()` | `changes` table | `UPDATE with COALESCE(col, 0) + 1` | WIRED | Line 467: `f"UPDATE changes SET {counter_type} = COALESCE({counter_type}, 0) + 1..."` confirmed |
| `reset-retry-counters.py.hbs` | `judospec_registry.py reset_retry_counters()` | `from judospec_registry import get_active_changes, reset_retry_counters` | WIRED | Line 23 import confirmed; call at line 82 confirmed |
| `verify-retry-limit.py.hbs` | `judospec_registry.py increment_retry_counter()` | `from judospec_registry import get_active_changes, increment_retry_counter, load_settings` | WIRED | Line 35 import confirmed; call at line 119 confirmed |
| `verify-retry-limit.py.hbs` | XML deny output | `<denial><status>blocked</status>...<delegate_to>user</delegate_to>` | WIRED | Lines 127-135: full XML denial format with context-appropriate message |
| `apply.md.hbs frontmatter` | `reset-retry-counters.py` | `PreToolUse:Skill` matcher entry | WIRED | `matcher: "Skill"` with command path confirmed in frontmatter |
| `apply.md.hbs denial handler` | `xml-rule.md Hook Denial Protocol` | Orchestrator instructions reference `<denial>` XML with `<delegate_to>user</delegate_to>` | WIRED | "Handling Hook Denials" section correctly describes blocked (terminal) and ambiguous (AskUserQuestion) handling |
| `apply.md.hbs frontmatter` | Existing Task hooks preserved | Task matcher unchanged | WIRED | inject-change-context.py, verify-retry-limit.py, register_change.py, phase-complete.py all present |

---

## Requirements Coverage

The plan frontmatter declares `Integration-1`, `Integration-2`, `Flow-1` as requirement IDs. These are informal audit gap labels from the ROADMAP, not formal entries in REQUIREMENTS.md. Status:

| Informal ID | ROADMAP Description | Evidence | Status |
|-------------|---------------------|----------|--------|
| Integration-1 | Inline Python regression in apply.md.hbs introduced by Phase 14 | `python3 -c` returns 0 matches in apply.md.hbs | SATISFIED |
| Integration-2 | `--reset-retries` flag referenced but never implemented | No `--reset-retries` in verify-retry-limit.py; recovery message uses `/judospec:apply` re-run instead | SATISFIED |
| Flow-1 | Retry limit recovery flow broken (increment missing, recovery message wrong) | Atomic increment-then-check in verify-retry-limit.py; "Re-run /judospec:apply to start fresh" message confirmed | SATISFIED |

No formal REQUIREMENTS.md entries are associated with Phase 15 in the current state of that file. Phase 16 is tasked with adding traceability — this is expected and not a gap for Phase 15.

---

## Anti-Patterns Found

None detected.

| File | Pattern Checked | Result |
|------|-----------------|--------|
| `judospec_registry.py.hbs` | TODO/placeholder comments, empty implementations | Clean |
| `xml-rule.md.hbs` | Missing content, placeholder sections | Clean |
| `reset-retry-counters.py.hbs` | `sys.exit(2)`, `block_response`, raw XML stdout | None found — all 3 checks pass |
| `verify-retry-limit.py.hbs` | `state.md`, `meta.json`, `--reset-retries` | None found |
| `apply.md.hbs` | `python3 -c`, `meta.json` (retry-related), `--reset-retries` | Only one `meta.json` reference remains, in a task description for change ID resolution (not retry logic) — correct |
| `fullstack-project.yaml` | Missing `shouldGenerateAgentCli` condition | Condition present |

---

## Human Verification Required

None. All success criteria are mechanically verifiable via file inspection and pattern matching. No visual UI, real-time behavior, or external service integration is involved.

---

## Gaps Summary

No gaps. All 8 ROADMAP success criteria are satisfied by actual code in the codebase. All commits documented in SUMMARYs exist in git history (bc22c4a, 9688d98, 92c960c, 9fe4c2f, 280dd17, d71656f confirmed). All artifacts are substantive (not stubs) and fully wired.

The `meta.json` reference remaining in apply.md.hbs (task description for change ID resolution) is not a gap — it describes the fallback scan for resolving change identity, not retry counter management. This feature was not in scope for Phase 15.

---

_Verified: 2026-02-18T13:00:00Z_
_Verifier: Claude (gsd-verifier)_
