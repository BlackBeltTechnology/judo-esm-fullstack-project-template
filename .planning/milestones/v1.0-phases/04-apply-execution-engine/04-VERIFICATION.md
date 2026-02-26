---
phase: 04-apply-execution-engine
verified: 2026-02-10T19:30:00Z
status: passed
score: 5/5 must-haves verified
re_verification: false
---

# Phase 04: Apply Execution Engine Verification Report

**Phase Goal:** Users can run `/judospec:apply` to execute a proposal's task plan end-to-end -- spawning agents in dependency order, running model finalization, verifying results, auto-fixing gaps, and committing changes

**Verified:** 2026-02-10T19:30:00Z
**Status:** passed
**Re-verification:** No - initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | `/judospec:apply` reads `tasks.md`, creates TaskCreate entries with blockedBy dependencies, and executes waves by polling TaskList and spawning domain-specific agents for unblocked tasks (respecting max_concurrent from settings.json) | ✓ VERIFIED | Step 4 parses tasks.md via Bash inline Python, creates TaskCreate entries with ID mapping, wires blockedBy dependencies via TaskUpdate. Step 5 wave loop polls TaskList, finds unblocked tasks, dispatches agents up to max_concurrent. Lines 211-361 in apply.md.hbs |
| 2 | Failed tasks cascade-fail to all dependent tasks, and deadlock detection triggers after 3 consecutive identical TaskList results | ✓ VERIFIED | Step 5 implements stale_count deadlock detection (lines 280-287), CASCADE FAIL logic for transitive dependents (lines 344-351). Cascade failure also in Step 6 for T-FINALIZE (lines 430-433) |
| 3 | Model finalize sequence runs after all model-designer tasks complete (triggered by T-FINALIZE sentinel): validate ESM, transform, validate derived, save, build -- with build output captured to log file and only exit code + last 20 lines returned; finalize failure blocks all dependent code tasks | ✓ VERIFIED | Step 6 (lines 362-441) detects T-FINALIZE via has_finalize flag, spawns judo-model-designer with 5-step CLI sequence. Build redirects to logs/build.log with tail -20 truncation (lines 399-405). Failure triggers cascade to all T-FINALIZE dependents (lines 430-433) |
| 4 | Verification respects supervision levels (0=auto, 1=errors-only, 2=phase-boundary, 3=debug/manual), with `--user-check` forcing level 3 and `--skip-verify` bypassing verification entirely | ✓ VERIFIED | Step 1 parses --user-check and --skip-verify flags (lines 139-146). Step 3 loads supervision_level, overrides to 3 if --user-check set (lines 209). Step 7 implements priority chain: --skip-verify > level 3 > level 2 (AskUserQuestion) > level 0-1 (auto) (lines 448-486) |
| 5 | Backpropagation retries are capped at 3 per session with escalation to user after max retries, respecting supervision level for auto vs approval-required behavior | ✓ VERIFIED | Step 8 (lines 532-652) implements retry loop with MAX_RETRIES=3 (line 555). Supervision-level gating: level 3 skips, level 2 asks per-retry, level 0-1 auto (lines 536-548). Escalation message on MAX_RETRIES exceeded with 3 user options (lines 625-644) |

**Score:** 5/5 truths verified

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` | Complete orchestrator command with 10 steps | ✓ VERIFIED | 745 lines, all 10 steps present (Steps 1-10), frontmatter has disable-model-invocation + PreToolUse Task hook, 10-task protocol, usage docs |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs` | tasks.md in CONTEXT_FILES | ✓ VERIFIED | Line 32 contains "tasks.md" in CONTEXT_FILES list after "proposal.md" |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase-complete.py.hbs` | Registry-only, no auto_commit | ✓ VERIFIED | 0 matches for "auto_commit" or "subprocess", WIP #14 comment present |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive-change.py.hbs` | Registry-only, no run_auto_commit | ✓ VERIFIED | 0 matches for "run_auto_commit" or "subprocess", WIP #14 comment present |

### Key Link Verification

| From | To | Via | Status | Details |
|------|----|----|--------|---------|
| apply.md.hbs frontmatter | inject-change-context.py | PreToolUse matcher on Task | ✓ WIRED | Line 12: `matcher: "Task"`, line 15: inject-change-context.py path |
| apply.md.hbs Step 4-5 | TaskCreate/TaskList/TaskUpdate | Task Management Protocol | ✓ WIRED | TaskCreate calls in protocol (lines 40-81), Step 4 creates entries (lines 256-265), Step 5 polls TaskList (line 276), TaskUpdate for status (line 299) |
| apply.md.hbs Step 5 | domain agents | Task tool spawn | ✓ WIRED | Lines 304-320: Task tool spawn with agent name, inject-change-context.py auto-adds @path references |
| apply.md.hbs Step 6 | judo-model-designer | Task tool spawn for finalize | ✓ WIRED | Lines 375-408: judo-model-designer spawn with 5-step CLI sequence |
| apply.md.hbs Step 6 | build.log | Output redirection | ✓ WIRED | Line 399: `./judo.sh build > judospec/changes/<change-id>/logs/build.log 2>&1`, line 402: `tail -20` |
| apply.md.hbs Step 7 | judo-verifier | Task tool spawn | ✓ WIRED | Lines 493-505: judo-verifier spawn with output destination verification.md |
| apply.md.hbs Step 8 | judo-change-backpropagator | Task tool spawn | ✓ WIRED | Lines 560-578: backpropagator spawn with gap context and fix task creation |
| apply.md.hbs Step 8 | Step 5 wave loop | Re-entry for fix tasks | ✓ WIRED | Lines 592-599: re-enter wave loop logic with TaskList poll, dispatch, dual-write, cascade-fail |
| apply.md.hbs Step 9 | judo-git-manager | Task tool spawn | ✓ WIRED | Lines 688-700: git-manager spawn with files_touched registry query |
| inject-change-context.py CONTEXT_FILES | tasks.md | @path injection | ✓ WIRED | Line 32: "tasks.md" in CONTEXT_FILES, auto-injected into all Task spawns |

### Requirements Coverage

All 18 requirements (APPLY-01 through INTEG-03) are satisfied by the verified truths and artifacts. No requirement mapping needed as all success criteria verified.

### Anti-Patterns Found

No blockers or warnings found. File is substantive with complete implementation of all 10 orchestrator steps.

### Human Verification Required

None. All verification can be performed programmatically via codebase checks. End-to-end execution testing is out of scope for this verification (would require a consumer project with actual proposals/tasks).

---

## Summary

Phase 04 goal **ACHIEVED**. All 5 success criteria verified against the codebase:

1. **Wave execution engine (Success Criterion 1)**: Steps 1-5 implement tasks.md parsing, TaskCreate with ID mapping, blockedBy wiring, wave loop with TaskList polling, agent dispatch respecting max_concurrent
2. **Failure handling (Success Criterion 2)**: CASCADE FAIL logic for transitive dependents, stale_count deadlock detection after 3 identical snapshots
3. **Model finalize (Success Criterion 3)**: Step 6 T-FINALIZE sentinel triggers 5-step CLI sequence via judo-model-designer, build log captured to file with tail -20 truncation, cascade failure to code tasks on finalize failure
4. **Verification (Success Criterion 4)**: Step 7 supervision-level priority chain (--skip-verify > level 3 > level 2 > level 0-1), --user-check overrides to level 3, AskUserQuestion for level 2
5. **Backpropagation (Success Criterion 5)**: Step 8 retry loop with MAX_RETRIES=3, supervision-level gating (level 3 skips, level 2 asks, level 0-1 auto), escalation message with 3 user options

**Artifacts verified:**
- apply.md.hbs: 745 lines, complete 10-step orchestrator with frontmatter, protocol, and all conditional steps
- inject-change-context.py.hbs: tasks.md added to CONTEXT_FILES for subagent injection
- phase-complete.py.hbs: refactored to registry-only (auto_commit removed)
- archive-change.py.hbs: refactored to registry-only (run_auto_commit removed)

**All 7 commits verified in git log:**
- 6575c1d: feat(04-01) apply command frontmatter, task protocol, steps 1-5
- f21d05c: feat(04-01) tasks.md context injection
- 8b78eef: feat(04-02) model finalize T-FINALIZE sentinel
- 415965b: feat(04-03) verification supervision levels
- fe3c2bd: feat(04-04) backpropagation retry loop
- 6b97e0c: feat(04-05) git delegation steps 9-10
- 8e5c021: refactor(04-05) lifecycle hooks registry-only

Phase is **complete and ready** for Phase 05 (Pipeline output format validation hooks).

---

_Verified: 2026-02-10T19:30:00Z_
_Verifier: Claude (gsd-verifier)_
