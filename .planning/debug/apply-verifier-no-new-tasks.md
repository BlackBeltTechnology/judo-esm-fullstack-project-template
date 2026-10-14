---
status: diagnosed
trigger: "When the verifier fails during the apply command, the orchestrator reruns the model designer in a loop instead of adding new tasks to the task list"
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:05:00Z
---

## Current Focus

hypothesis: CONFIRMED -- The mid-pipeline T-VERIFY-MODEL fix loop (Step 5g) dispatches the backpropagator and parses <new_tasks>, BUT it then resets T-VERIFY-MODEL to pending and continues the wave loop. Because the NEW fix tasks (T-MODEL-FIX-*) have agent "judo-model-designer" and no blockedBy, the wave loop dispatches model-designer for them. This is CORRECT behavior -- model-designer IS the expected agent for model fix tasks. The REAL issue is that the orchestrator (LLM) is likely NOT following Step 5g sub-steps 1-2 (dispatch backpropagator, parse new_tasks, call TaskCreate) and instead is skipping straight to resetting T-VERIFY-MODEL or re-dispatching model-designer directly. Two structural root causes identified.

test: N/A -- root cause analysis complete
expecting: N/A
next_action: Report diagnosis

## Symptoms

expected: When verifier reports gaps/failures, new fix tasks should be added to the task list (tasks.md)
actual: The apply command just reruns the model designer in a loop without creating new tasks
errors: None -- logic flow issue in orchestrator template
reproduction: Run judospec:apply, have verifier find gaps, observe it loops back to model designer without writing tasks
started: Current behavior

## Eliminated

- hypothesis: "The backpropagator agent doesn't output new_tasks XML"
  evidence: judo-change-backpropagator.md.hbs Output Schema (lines 150-179) clearly defines <new_tasks> with <task> children containing id, description, severity, agent, source. The SubagentStop hook validates these fields.
  timestamp: 2026-02-20T00:03:00Z

- hypothesis: "The end-pipeline path (Step 7) is missing backpropagator dispatch"
  evidence: Step 7 (lines 573-681) has detailed backpropagator dispatch at sub-step 4, <new_tasks> parsing at sub-step 5-6, and TaskCreate + wave loop re-entry at sub-steps 6-7. The instructions are present.
  timestamp: 2026-02-20T00:04:00Z

- hypothesis: "The format_agent_decision.py hook strips or transforms the new_tasks data"
  evidence: The hook (format_agent_decision.py.hbs) only validates field presence and emits warnings. It exits 0 always and never modifies the agent output. It's a read-only validator.
  timestamp: 2026-02-20T00:04:30Z

## Evidence

- timestamp: 2026-02-20T00:01:00Z
  checked: apply.md.hbs full content (777 lines)
  found: Two verification failure paths exist - mid-pipeline (Step 5g, lines 348-404) and end-pipeline (Step 6-7, lines 499-681)
  implication: Need to analyze both paths for the reported looping behavior

- timestamp: 2026-02-20T00:02:00Z
  checked: judo-change-backpropagator.md.hbs agent definition
  found: Backpropagator outputs <new_tasks> XML with task details, writes to proposal.md and tasks.md directly
  implication: The backpropagator DOES write tasks to tasks.md itself (file-level), and ALSO returns <new_tasks> XML for the orchestrator to create TaskCreate entries

- timestamp: 2026-02-20T00:03:00Z
  checked: judo-verifier.md.hbs agent definition
  found: Verifier outputs <gaps> element when criteria fail, absence of <gaps> means pass
  implication: The orchestrator needs to correctly detect <gaps> presence and route to backpropagator

- timestamp: 2026-02-20T00:04:00Z
  checked: Step 5g mid-pipeline fix loop structure (lines 348-404)
  found: |
    Step 5g is INSIDE the wave loop (Step 5, which runs as a numbered item 1-8 inside a code block).
    The structure is: wave loop item 6 dispatches tasks -> item 6.g handles T-VERIFY-MODEL special case.
    Sub-steps of 5g: (1) dispatch backpropagator, (2) parse new_tasks + TaskCreate, (3) reset T-VERIFY-MODEL to pending, (4) continue wave loop.
    CRITICAL FINDING: Step 5g sub-step 1 says "Dispatch judo-change-backpropagator via Task" with the prompt "Fix MODEL VERIFICATION gaps".
    The dispatch prompt tells backpropagator to "Create fix tasks with naming convention: T-MODEL-FIX-{N}. Fix task agent: judo-model-designer."
    This means the backpropagator creates tasks with agent=judo-model-designer.
    When the wave loop re-enters, it finds these new fix tasks, and dispatches model-designer for them.
    THIS IS THE INTENDED BEHAVIOR for mid-pipeline model verification gaps.
  implication: |
    For mid-pipeline (T-VERIFY-MODEL) failures, the flow IS:
    verifier fails -> backpropagator creates fix tasks -> fix tasks have agent=judo-model-designer -> wave loop dispatches model-designer.
    The user sees "model designer in a loop" but actually model-designer is the CORRECT agent for model fix tasks.
    The REAL question is: are the new tasks actually being created via TaskCreate, or is the orchestrator skipping that step?

- timestamp: 2026-02-20T00:04:30Z
  checked: Step 5g instruction clarity and structural issues
  found: |
    ROOT CAUSE 1 -- AMBIGUOUS STEP NUMBERING:
    The wave loop is written as items 1-8 inside a code block (lines 264-405).
    Item 7 inside the code block is "After each wave of dispatched tasks completes, display cumulative progress" (line 383).
    But OUTSIDE the code block, "### Step 7: Handle Backpropagation" (line 573) is the end-pipeline backpropagation.
    The inner item 7 and outer Step 7 create NAMING COLLISION. An LLM orchestrator could confuse
    "item 7" (wave progress display) with "Step 7" (backpropagation).

    ROOT CAUSE 2 -- STEP 5g IS DEEPLY NESTED AND EASY TO SKIP:
    Step 5g is nested 4 levels deep:
      Step 5 (wave loop) -> item 6 (dispatch) -> sub-item g (T-VERIFY-MODEL) -> sub-sub-steps 1-4.
    The orchestrator LLM must:
    (a) recognize T-VERIFY-MODEL completed
    (b) parse gaps from the verifier result
    (c) dispatch backpropagator
    (d) parse new_tasks from backpropagator result
    (e) call TaskCreate for each new task
    (f) reset T-VERIFY-MODEL to pending
    All of this is in deeply nested prose inside a code block. The LLM likely shortcuts
    from "T-VERIFY-MODEL failed" directly to "reset T-VERIFY-MODEL to pending" or even
    "re-dispatch model-designer" -- skipping the backpropagator entirely.

    ROOT CAUSE 3 -- NO EXPLICIT "WRITE TO TASKS.MD" INSTRUCTION IN STEP 5g:
    Step 5g sub-step 2 says "For each new task: call TaskCreate, add to ID mapping table"
    but does NOT say "dual-write to tasks.md" like Step 5.6.e does for completed tasks.
    The backpropagator agent writes to tasks.md itself (it has Write tool + tasks.md guard),
    but the orchestrator doesn't know this -- it just sees the XML output.
    The TaskCreate calls create SESSION tasks but the file-level tasks.md update relies
    entirely on the backpropagator having already written them.
    For end-pipeline (Step 7.6), the instructions similarly only mention TaskCreate,
    not dual-write to tasks.md. However, the backpropagator's own instructions say
    "Add fix task entries to tasks.md" -- so this is handled agent-side, not orchestrator-side.

- timestamp: 2026-02-20T00:05:00Z
  checked: Step 7 end-pipeline backpropagation structure (lines 573-681)
  found: |
    Step 7 is better structured than Step 5g -- it's a top-level step with clear sub-steps.
    However, same issue: the instructions are complex prose with 8 sub-steps inside a code block.
    Sub-step 4 dispatches backpropagator, sub-step 5 parses result, sub-step 6 calls TaskCreate,
    sub-step 7 re-enters wave loop, sub-step 8 re-runs verification.

    KEY DIFFERENCE between mid-pipeline and end-pipeline:
    - Mid-pipeline (5g): backpropagator always creates agent=judo-model-designer tasks (correct)
    - End-pipeline (7): backpropagator can create tasks for ANY agent (model, backend, frontend)

    If the user sees "model designer in a loop" during END-PIPELINE, it means:
    - Either the backpropagator is only creating model-designer tasks (possible if gaps are model-only)
    - OR the orchestrator is skipping Step 7 entirely and somehow looping the wave loop

    The user symptom "reruns model designer in a loop without creating new tasks" most likely
    means the orchestrator is NOT entering Step 7 at all, and instead is somehow
    re-dispatching model-designer tasks from the original wave loop.

    WAIT -- re-reading the symptom: "orchestrator reruns the model designer in a loop
    instead of adding new tasks". This suggests the orchestrator IS dispatching model-designer
    but NOT via new fix tasks -- it's re-dispatching the ORIGINAL model tasks.

    This points to: the orchestrator might be resetting ORIGINAL model tasks to pending
    instead of creating NEW fix tasks via backpropagator.

## Resolution

root_cause: |
  TWO STRUCTURAL ISSUES in apply.md.hbs cause the orchestrator LLM to skip backpropagator dispatch and task creation:

  1. **Step 5g is too deeply nested and procedurally complex**: The T-VERIFY-MODEL fix loop
     is nested 4 levels deep inside the wave loop code block (Step 5 -> item 6 -> sub-item g ->
     sub-sub-steps 1-4). The orchestrator LLM must follow a complex sequence: detect T-VERIFY-MODEL
     completion -> check for gaps -> dispatch backpropagator -> parse new_tasks XML -> call TaskCreate
     for each task -> reset T-VERIFY-MODEL to pending -> continue wave loop. This is too many steps
     at too deep a nesting level for reliable LLM instruction-following. The LLM shortcuts from
     "verification failed" to either re-dispatching model-designer directly or resetting
     T-VERIFY-MODEL without creating fix tasks.

  2. **No enforcement or explicit checkpoint between verification failure and task creation**:
     The instructions say to dispatch backpropagator and then parse its output, but there's no
     structural forcing function (like a required TaskUpdate status or a mandatory log line) that
     ensures the orchestrator actually performs the TaskCreate calls before continuing. Compare
     with Step 5.6.e which has explicit dual-write instructions -- Step 5g.2 just says
     "call TaskCreate, add to ID mapping table" without the same rigor.

  3. **Ambiguous step numbering**: The wave loop contains inner items numbered 1-8, while the
     outer orchestrator has Steps 1-9. Inner item 7 (wave progress) vs outer Step 7
     (backpropagation) creates potential confusion, though this is a minor contributor.

  NET EFFECT: When T-VERIFY-MODEL (or end-pipeline verification) finds gaps, the orchestrator
  skips or shortcircuits the backpropagator dispatch and TaskCreate sequence, and instead
  falls through to the wave loop continuation, which re-dispatches existing model-designer
  tasks or the T-VERIFY-MODEL itself.

fix:
verification:
files_changed: []
