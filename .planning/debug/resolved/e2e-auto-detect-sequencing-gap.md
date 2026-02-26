---
status: resolved
trigger: "E2E auto-detection in apply.md.hbs runs before backpropagation fixes the build, causing E2E tests to be permanently skipped when backpropagation is needed."
created: 2026-02-25T00:00:00Z
updated: 2026-02-25T00:02:00Z
---

## Current Focus

hypothesis: CONFIRMED -- root cause identified and fix applied.
test: Verify the fix by tracing the two failure scenarios through the updated template.
expecting: Both Scenario A and Scenario B should now result in E2E re-evaluation during backpropagation.
next_action: Trace both scenarios through the updated template to verify correctness.

## Symptoms

expected: E2E auto-detection should re-evaluate after backpropagation succeeds (Step 7), so frontend changes get E2E tests run against a green build.
actual: E2E auto-detection (Step 5b) runs once, immediately after the wave loop exits. If the build is broken at that point, E2E is skipped. Even after backpropagation fixes the build, E2E is never re-evaluated.
errors: No errors per se -- the E2E auto-detection correctly determines the build is broken and skips. The issue is it never gets a second chance.
reproduction: Run /judospec:apply on a change with frontend modifications where the initial build fails (e.g., checksum errors) but backpropagation fixes the build. E2E tests will be skipped despite the build eventually succeeding.
started: Structural gap -- has always been this way.

## Eliminated

- hypothesis: "E2E auto-detection checks build status and skips when build is broken"
  evidence: Step 5b does NOT check build status. It checks (1) whether explicit E2E tasks existed in tasks.md, and (2) whether any judo-frontend-developer tasks completed. The "build is broken" framing was inaccurate -- the E2E agent itself owns its preflight (build/start). The actual gap is about sequencing, not build-status checking.
  timestamp: 2026-02-25T00:01:00Z

## Evidence

- timestamp: 2026-02-25T00:00:30Z
  checked: Full template pipeline sequencing in apply.md.hbs
  found: |
    Actual pipeline order (steps as numbered in template):
    Step 5:  Wave Loop (execute tasks)
    Step 5b: E2E Auto-Detection and Dispatch -- runs ONCE after wave loop exits
    Step 6:  End-Pipeline Verification (judo-verifier)
    Step 7:  Backpropagation (if verification finds gaps)
      - sub-step 7: Re-enter wave loop (Step 5 logic)
      - sub-step 8: Re-run verification (Step 6 logic)
      - loops back to sub-step 1 if gaps persist
    Step 8:  Commit
    Step 9:  Summary
    Step 10: Change summary (judo-summarizer)
  implication: Step 5b is a one-shot operation. The backpropagation loop in Step 7 explicitly re-enters "Step 5 logic" and re-runs "Step 6 logic" but does NOT mention re-running "Step 5b logic".

- timestamp: 2026-02-25T00:00:45Z
  checked: Step 5b conditions and E2E agent contract
  found: |
    Step 5b has three gates:
    1. Skip if explicit judo-e2e-testing tasks exist in tasks.md (already handled in wave loop)
    2. Skip if no judo-frontend-developer tasks completed successfully
    3. Otherwise: auto-create E2E task and dispatch
    The E2E agent (judo-e2e-testing) owns its own preflight -- it runs build/start itself.
    The E2E agent can report: complete (pass/gaps), error, or blocked.
    If E2E finds gaps, it routes to "Step 7 (backpropagation)" per line 570.
  implication: |
    Step 5b's skip conditions are purely about frontend task completion, not build status.
    The real scenario is: (a) frontend tasks complete, (b) E2E runs and finds issues,
    (c) E2E routes to backpropagation, (d) backpropagation fixes things and re-runs
    verification, but E2E is never re-run to confirm the fix actually resolved the E2E
    failures. OR: (a) frontend tasks fail initially, (b) E2E skipped (no completed
    frontend tasks), (c) backpropagation fixes frontend tasks and they complete, but
    E2E never re-evaluates.

- timestamp: 2026-02-25T00:01:00Z
  checked: Backpropagation loop (Step 7) internal structure
  found: |
    The backpropagation loop has exactly these sub-steps per iteration:
    1-3: Gap comparison / circular detection
    4: Dispatch backpropagator agent
    5: Parse result
    6: Create fix tasks
    7: Re-enter wave loop (Step 5 logic)
    8: Re-run verification (Step 6 logic)
    There is NO sub-step for "re-run E2E auto-detection (Step 5b logic)".
  implication: This confirms the gap. Backpropagation re-does wave execution and verification but skips E2E entirely.

- timestamp: 2026-02-25T00:02:00Z
  checked: Fix applied -- 6 edits to apply.md.hbs
  found: |
    Changes made:
    1. Task list (line 70): Updated E2E task description to mention re-evaluation during backpropagation
    2. Task list (line 78): Updated backpropagation task description to mention E2E gaps trigger
    3. Step 5b (line 522): Added note that step can be re-invoked during backpropagation sub-step 7b
    4. Step 5b (line 572): Changed E2E-gaps routing from "Proceed to Step 7" to "Set e2e_had_gaps=true. Proceed to Step 6, then Step 7" -- ensures verification still runs even when E2E finds gaps
    5. Step 7 entry condition (line 634): Now triggers on verification gaps OR e2e_had_gaps
    6. Step 7 loop condition (line 641): while verification_status == fail OR e2e_had_gaps
    7. Step 7 sub-step 7b (line 706): NEW -- re-run E2E auto-detection between wave loop and verification
    8. Step 7 sub-step 8 (line 716-717): Loop exit now requires BOTH verification pass AND E2E pass
  implication: The backpropagation loop now mirrors the main pipeline sequence (wave -> E2E -> verify) on each iteration.

## Resolution

root_cause: |
  Step 5b (E2E auto-detection) is a one-shot step that runs between the wave loop
  (Step 5) and verification (Step 6). The backpropagation loop in Step 7 re-enters
  the wave loop (sub-step 7) and re-runs verification (sub-step 8) but never re-runs
  E2E auto-detection (Step 5b). This creates two scenarios where E2E tests are missed:

  Scenario A: Frontend tasks complete in wave loop, E2E runs in Step 5b and finds
  issues, routes to backpropagation (Step 7). Backpropagation fixes the issues and
  re-runs verification, but E2E is never re-run to confirm the E2E failures are
  actually resolved.

  Scenario B: Frontend tasks fail in wave loop (build broken, etc.), E2E is skipped
  in Step 5b (no completed frontend tasks), backpropagation eventually fixes things
  including frontend tasks, but E2E never re-evaluates.

fix: |
  Added E2E re-evaluation as sub-step 7b in the backpropagation loop (Step 7),
  between wave loop re-entry (sub-step 7) and verification re-run (sub-step 8).
  This mirrors the main pipeline's Step 5 -> Step 5b -> Step 6 ordering within
  each backpropagation iteration.

  Also fixed a secondary issue: E2E-gaps-to-backpropagation routing previously
  skipped verification (Step 6) entirely. Now E2E gaps set a flag (e2e_had_gaps)
  and still proceed through verification before entering backpropagation. The
  backpropagation loop condition and exit criteria now account for both verification
  and E2E gaps.

verification: |
  Scenario A trace (post-fix):
  1. Wave loop completes with frontend tasks
  2. Step 5b: E2E detects frontend changes, dispatches E2E agent
  3. E2E finds gaps -> sets e2e_had_gaps=true, proceeds to Step 6
  4. Step 6: Verification runs (may pass or find additional gaps)
  5. Step 7 enters (e2e_had_gaps is true)
  6. Backpropagator creates fix tasks
  7. Sub-step 7: Wave loop executes fix tasks
  8. Sub-step 7b: E2E re-evaluated -- re-runs against fixed code
  9. Sub-step 8: Verification re-runs
  10. If both pass -> loop exits (success)
  CORRECT: E2E is re-evaluated after fixes.

  Scenario B trace (post-fix):
  1. Wave loop completes, some frontend tasks failed
  2. Step 5b: No completed frontend tasks -> E2E skipped
  3. Step 6: Verification finds gaps (failed tasks)
  4. Step 7 enters (verification gaps)
  5. Backpropagator creates fix tasks including frontend fixes
  6. Sub-step 7: Wave loop executes fix tasks (frontend tasks now succeed)
  7. Sub-step 7b: E2E re-evaluated -- now detects completed frontend tasks, dispatches E2E
  8. Sub-step 8: Verification re-runs
  9. If both pass -> loop exits (success)
  CORRECT: E2E is evaluated post-backpropagation even though initial run was skipped.

files_changed:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
