---
phase: 16-cross-cutting-reference-fixes-traceability-update
verified: 2026-02-19T10:30:00Z
status: passed
score: 13/13 must-haves verified
re_verification: false
---

# Phase 16: Cross-Cutting Reference Fixes + Traceability Update — Verification Report

**Phase Goal:** Fix 3 wiring bugs (script name mismatch, E2E guard, @-reference suffix), migrate all guard hooks to XML denial format, consolidate scan_active_change.py into manage_registry.py, and add formal requirement IDs with traceability for Phase 16 and Phase 17
**Verified:** 2026-02-19T10:30:00Z
**Status:** PASSED
**Re-verification:** No — initial verification

---

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | `research.md.hbs` calls `add_spec.py` (underscore) not `add-spec.py` (hyphen) | VERIFIED | Line 185: `python3 .claude/scripts/add_spec.py \` — grep for `add-spec.py` returns 0 results |
| 2 | `judo-e2e-testing.md.hbs` has `guard_model_query.py` as a separate Bash-only PreToolUse hook after `guard_model_read.py` | VERIFIED | Lines 10-17 of agent frontmatter show both matchers in correct order |
| 3 | `resume.md.hbs` @-reference uses `@.claude/rules/xml-rule.md` without `.hbs` suffix | VERIFIED | Line 24: `@.claude/rules/xml-rule.md` — grep for `xml-rule.md.hbs` returns 0 results |
| 4 | `block_response()` in `guard_common.py.hbs` auto-wraps all denial messages in XML `<denial>` format | VERIFIED | `_escape_xml()` at line 121, `block_response()` at line 131 wraps in `<denial>` XML, `sys.exit(2)` |
| 5 | `verify-retry-limit.py.hbs` passes raw text to `block_response()` (no pre-constructed XML) | VERIFIED | Line 125 comment "Plain text reason -- block_response() handles XML wrapping"; no `xml_denial` variable; `block_response(` at line 127 |
| 6 | All 11 non-common guard files import `block_response` from `guard_common` | VERIFIED | All 11 guard hook files confirmed importing `from guard_common import` |
| 7 | `manage_registry.py.hbs` has `--scan-active` and `--scan-active-fallback` CLI options with dispatch logic | VERIFIED | Lines 186, 191 (argparse), lines 202-205 (dispatch), functions `scan_meta_json_fallback()` and `scan_active()` present |
| 8 | `apply.md.hbs` calls `manage_registry.py --scan-active-fallback` (not `scan_active_change.py`) | VERIFIED | Line 186: `CHANGE_ID=$(python3 .claude/scripts/manage_registry.py --scan-active-fallback)` |
| 9 | `proposal.md.hbs` calls `manage_registry.py --scan-active-fallback` (not `scan_active_change.py`) | VERIFIED | Line 127: `CHANGE_ID=$(python3 .claude/scripts/manage_registry.py --scan-active-fallback)` |
| 10 | `scan_active_change.py.hbs` deleted and zero references remain in codebase | VERIFIED | File absent; grep over entire resources dir returns 0 matches for `scan_active_change` |
| 11 | `REQUIREMENTS.md` has new sections for FIX-01/02/03, DENY-01, CONSOL-01/02, REG-01/02, SUP-01 with traceability table rows | VERIFIED | Lines 79-98 (sections), lines 174-182 (traceability rows), 9 new IDs present |
| 12 | `ROADMAP.md` Phase 16 has expanded Goal (8 success criteria) and Phase 17 stub with REG-01/02, SUP-01, CONSOL-02 | VERIFIED | Phase 16 at line 249 with 8 SC; Phase 17 stub at line 270 |
| 13 | CONSOL-02 formally deferred to Phase 17 in both REQUIREMENTS.md and ROADMAP.md | VERIFIED | REQUIREMENTS.md line 92: `[ ] CONSOL-02 (Deferred to Phase 17)`; ROADMAP Phase 17 Requirements includes CONSOL-02 |

**Score:** 13/13 truths verified

---

## Required Artifacts

### Plan 01 Artifacts (FIX-01, FIX-02, FIX-03)

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `research.md.hbs` | Contains `add_spec.py` | VERIFIED | Line 185 confirmed |
| `judo-e2e-testing.md.hbs` | Contains `guard_model_query.py` | VERIFIED | Line 17 confirmed |
| `resume.md.hbs` | Contains `@.claude/rules/xml-rule.md` (no .hbs) | VERIFIED | Line 24 confirmed |

### Plan 02 Artifacts (DENY-01)

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `guard_common.py.hbs` | Contains `_escape_xml` function and XML-wrapping `block_response()` | VERIFIED | `_escape_xml` at line 121, `block_response` wraps at lines 143-150 |
| `verify-retry-limit.py.hbs` | Contains `block_response(` with raw text (no pre-constructed XML) | VERIFIED | Comment at line 125, call at line 127; no `xml_denial` variable |

### Plan 03 Artifacts (CONSOL-01)

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `manage_registry.py.hbs` | Contains `--scan-active`, `scan_meta_json_fallback()`, `scan_active()` | VERIFIED | All present; argparse at lines 186/191, dispatch at 202-205 |
| `apply.md.hbs` | Calls `manage_registry.py --scan-active-fallback` | VERIFIED | Line 186 confirmed |
| `proposal.md.hbs` | Calls `manage_registry.py --scan-active-fallback` | VERIFIED | Line 127 confirmed |
| `scan_active_change.py.hbs` | DELETED | VERIFIED | File absent, 0 codebase references |
| `fullstack-project.yaml` | No `scan_active_change` registration | VERIFIED | grep returns 0 matches |

### Plan 04 Artifacts (FIX-01/02/03, DENY-01, CONSOL-01/02 traceability)

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `.planning/REQUIREMENTS.md` | Contains `FIX-01`, all 9 new sections/rows | VERIFIED | 4 new sections, 9 traceability rows, coverage updated to 48 total |
| `.planning/ROADMAP.md` | Contains `Phase 17` stub | VERIFIED | Phase 17 present with Goal, Requirements, Success Criteria, Plans: TBD |

---

## Key Link Verification

### Plan 01 Key Links

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `research.md.hbs` | `add_spec.py` (registered) | `python3 .claude/scripts/` call | WIRED | Line 185 uses `add_spec.py` (underscore); fullstack-project.yaml has matching registration |
| `judo-e2e-testing.md.hbs` | `guard_model_query.py` | Bash PreToolUse matcher hook | WIRED | Separate `matcher: "Bash"` block at lines 14-17 after read guard |

### Plan 02 Key Links

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `guard_common.py.hbs block_response()` | All 11 guard files | `from guard_common import block_response` | WIRED | 11/11 guard files confirmed importing |
| `verify-retry-limit.py.hbs` | `guard_common.py.hbs block_response()` | import and call | WIRED | Line 26: `from guard_common import`, line 127: `block_response(` with plain text |

### Plan 03 Key Links

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `apply.md.hbs` | `manage_registry.py --scan-active-fallback` | Bash command substitution `$()` | WIRED | Line 186 confirmed |
| `proposal.md.hbs` | `manage_registry.py --scan-active-fallback` | Bash command substitution `$()` | WIRED | Line 127 confirmed |

### Plan 04 Key Links

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `REQUIREMENTS.md traceability table` | `ROADMAP.md phase definitions` | Phase number mapping | WIRED | All Phase 16/17 IDs (FIX-01/02/03, DENY-01, CONSOL-01/02, REG-01/02, SUP-01) present in both documents |

---

## Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
|-------------|-------------|-------------|--------|----------|
| FIX-01 | 16-01, 16-04 | `research.md.hbs` calls `add_spec.py` (underscore) | SATISFIED | Line 185 of research.md.hbs; commit 496e551 |
| FIX-02 | 16-01, 16-04 | `judo-e2e-testing.md.hbs` has `guard_model_query.py` Bash hook | SATISFIED | Lines 14-17 of agent frontmatter; commit 496e551 |
| FIX-03 | 16-01, 16-04 | `resume.md.hbs` @-reference has no `.hbs` suffix | SATISFIED | Line 24 of resume.md.hbs; commit 7c8b06b |
| DENY-01 | 16-02, 16-04 | All guard hooks use XML `<denial>` via centralized `block_response()` | SATISFIED | `_escape_xml` + XML-wrapping `block_response()` in guard_common.py.hbs; commit 2a0dd53 |
| CONSOL-01 | 16-03, 16-04 | `scan_active_change.py` merged into `manage_registry.py` | SATISFIED | Functions present, file deleted, YAML cleared; commits 2e054c0 + bd089b1 |
| CONSOL-02 | 16-04 | `update_state.py` elimination (deferred) | DEFERRED | Formally deferred to Phase 17 in REQUIREMENTS.md line 92 and ROADMAP Phase 17 Requirements |

All 6 requirement IDs from PLAN frontmatter accounted for. CONSOL-02 is intentionally deferred (not a gap — the deferral itself was the deliverable for Phase 16).

---

## Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| `guard_common.py.hbs` | 287 | `return {}  # unreachable, but satisfies type checkers` | Info | Not a stub — unreachable code path with explicit comment; type annotation artifact |
| `research.md.hbs` | 208 | `placeholder` in prose documentation | Info | Text describing user behavior ("create a placeholder research.md"), not a code stub |

No blocker or warning anti-patterns found.

---

## Human Verification Required

None — all phase deliverables are verifiable through static file analysis. The fixes are:
- Script name string matches (grep-verifiable)
- Hook frontmatter wiring (grep-verifiable)
- Python function content (read-verifiable)
- File deletion (filesystem check)
- Documentation updates (read-verifiable)

---

## Commit Verification

All 8 task commits confirmed present in git log:

| Commit | Plan | Description |
|--------|------|-------------|
| `496e551` | 16-01 Task 1 | fix: correct script name and add query guard hook wiring |
| `7c8b06b` | 16-01 Task 2 | fix: remove .hbs suffix from resume.md.hbs @-reference |
| `2a0dd53` | 16-02 Task 1 | feat: add XML denial wrapping to block_response() in guard_common.py |
| `9e8d6ef` | 16-02 Task 2 | fix: pass raw text to block_response() in verify-retry-limit.py |
| `2e054c0` | 16-03 Task 1 | feat: add --scan-active and --scan-active-fallback to manage_registry.py |
| `bd089b1` | 16-03 Task 2 | chore: delete scan_active_change.py.hbs and remove YAML registration |
| `4898dd5` | 16-04 Task 1 | docs: add Phase 16 and Phase 17 requirement IDs to REQUIREMENTS.md |
| `cf2a482` | 16-04 Task 2 | docs: expand Phase 16 scope and add Phase 17 stub to ROADMAP.md |

---

## Notable Observations

**ROADMAP.md progress table formatting:** Phase 16 row is missing the `v1.1` Milestone column value. The row reads `| 16. Reference fixes + traceability | 4/4 | Complete   | 2026-02-19 | 2026-02-19 |` where `4/4` occupies the Milestone column rather than `v1.1`. This is a cosmetic table column shift — all data is present but misaligned by one column. It does not affect goal achievement (the Phase 17 row correctly has `v1.1`).

**Guard file count:** The plan anticipated 43 `block_response()` calls across 12 guard files. The actual count in the SUMMARY is 45 calls across 11 files (guard_common.py itself is the 12th file but doesn't call its own block_response via import). Both counts are consistent with the implementation — centralized wrapping works regardless of exact call count.

---

## Gaps Summary

No gaps. All phase deliverables verified against the codebase.

---

_Verified: 2026-02-19T10:30:00Z_
_Verifier: Claude (gsd-verifier)_
