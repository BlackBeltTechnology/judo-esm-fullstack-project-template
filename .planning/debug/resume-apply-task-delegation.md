---
status: diagnosed
trigger: "Investigate architectural gap: resume command vs apply command task delegation"
created: 2026-02-24T00:00:00Z
updated: 2026-02-24T00:00:00Z
---

## Current Focus

hypothesis: CONFIRMED -- resume hydrates task state but contains zero execution logic; apply has ~500 lines of wave loop, agent dispatch, verification, and backpropagation that resume cannot invoke
test: Read both command implementations in full and compared control flow
expecting: Clear structural gap between resume (context restoration) and apply (orchestration engine)
next_action: Report analysis with design contemplation

## Symptoms

expected: The resume command should be able to pick up where apply left off, including driving task delegation to subagents and running verification loops
actual: Resume loads tasks into context but then waits for a change ID -- it doesn't have the apply command's task execution logic
errors: No errors -- architectural/design gap exploration
reproduction: Use resume after pausing mid-apply
started: Ongoing design concern

## Eliminated

## Evidence

- timestamp: 2026-02-24T00:01:00Z
  checked: apply.md.hbs (764 lines) -- full orchestrator instructions
  found: |
    Apply has a massive orchestration engine with these key sections:
    1. Steps 1-4: Argument parsing, change resolution, settings, task parsing + TaskCreate
    2. Step 5: Wave loop (~150 lines) -- the core execution engine
       - TaskList polling, deadlock detection, unblocked task finding
       - Agent dispatch with max_concurrent, serial model-designer enforcement
       - agent_result XML parsing, dual-write to tasks.md
       - Cascade failure propagation
       - T-VERIFY-MODEL special handling (mid-pipeline fix loop with backpropagator)
    3. Step 5b: E2E auto-detection and dispatch
    4. Step 6: End-pipeline verification (judo-verifier dispatch)
    5. Step 7: Backpropagation loop (gap comparison, circular detection)
    6. Steps 8-10: Git commit, summary display, change summary generation

    Apply's allowed-tools include Task(judo-model-designer, judo-backend-developer, judo-frontend-developer, etc.)
    Apply has PreToolUse hook for inject_change_context.py
  implication: The apply command IS the orchestration engine. The wave loop, dispatch protocol, verification, and backpropagation are all inline in this one command file.

- timestamp: 2026-02-24T00:02:00Z
  checked: resume.md.hbs (478 lines) -- full orchestrator instructions
  found: |
    Resume has a completely different architecture:
    1. Step 1: Status dashboard (judospec_registry.py status)
    2. Step 2: Ask user to resume or just check status
    3. Step 3: Change selection menu
    4. Step 4: Fetch tasks from previous session (get_tasks.py)
    5. Step 5: Clone & Hydrate -- recreate tasks in current session via TaskCreate/TaskUpdate
    6. Step 6: Inject phase context (display message: "Resume execution of pending tasks as if the command was just issued")
    7. Step 7: Display completion summary

    Resume's allowed-tools: Bash, AskUserQuestion, TaskCreate, TaskUpdate, TaskList
    Resume does NOT have Task() for spawning subagents
    Resume does NOT have PreToolUse hook for inject_change_context.py
    Resume does NOT have Glob, Grep, Read, or Write tools
  implication: Resume is purely a state restoration tool. It recreates task entries in the session but has no capability to dispatch agents, run the wave loop, verify, or backpropagate.

- timestamp: 2026-02-24T00:03:00Z
  checked: resume.md.hbs Step 6 -- what happens after hydration
  found: |
    Step 6 outputs this message:
    "Resume execution of pending tasks as if the command was just issued."

    And Step 7 says:
    "Next Steps:
      1. Call TaskList to see hydrated tasks
      2. Continue execution of pending tasks
      3. The <active_phase> phase protocol is now active"

    This is telling the USER (or the session) to "continue execution" but the resume command
    itself has no mechanism to do so. It ends after displaying the summary.
  implication: Resume relies on the USER to re-invoke the appropriate command (e.g., /judospec:apply) after hydration. It does not chain into the apply execution engine.

- timestamp: 2026-02-24T00:04:00Z
  checked: Shared rules between apply and resume
  found: |
    Both commands reference:
    - @.claude/rules/xml-rule.md (apply for parsing agent_result, resume doesn't really need it)
    - @.claude/rules/task-protocol.md (shared orchestrator task tracking protocol)

    The task-protocol.md defines:
    - Orchestrator role, TaskCreate initialization, state management (in_progress/completed)
    - Settings-driven concurrency (max_concurrent)
    - Completion requirement ("DO NOT STOP until ALL tasks completed")
    - Registry phase transitions

    Apply also references:
    - @.claude/rules/templating-rule.md
    - @.claude/rules/arg-resolution.md (resume explicitly does NOT use this)

    Neither command references a "wave-loop" or "agent-dispatch" rule -- this logic is fully inline in apply.md.hbs.
  implication: The task-protocol.md is the only shared orchestration rule. It defines WHAT to track but not HOW to execute. The wave loop, dispatch protocol, verification loop, and backpropagation are all apply-specific inline instructions.

- timestamp: 2026-02-24T00:05:00Z
  checked: Tool permissions gap
  found: |
    apply allowed-tools:
      Task(judo-model-designer, judo-backend-developer, judo-frontend-developer, judo-integration-testing, judo-e2e-testing, judo-verifier, judo-change-backpropagator, judo-git-manager, judo-summarizer)
      Bash, Glob, Grep, AskUserQuestion, TaskCreate, TaskUpdate, TaskList

    resume allowed-tools:
      Bash, AskUserQuestion, TaskCreate, TaskUpdate, TaskList

    Resume CANNOT spawn subagents (no Task tool).
    Resume CANNOT search codebase (no Glob, Grep).
    Resume CANNOT read files (no Read -- though it has Bash so could cat).
  implication: Even if resume had the wave loop instructions, it physically cannot dispatch agents because it lacks Task tool permission. This is a deliberate design -- resume is meant to be a lightweight context restorer, not an executor.

- timestamp: 2026-02-24T00:06:00Z
  checked: How help.md.hbs describes the resume-after-apply flow
  found: |
    Help command's State-Aware Routing table says:
    "Apply in progress (interrupted) | Resume the session | /judospec:resume [change-id]"

    And the intent table says:
    "My session expired | /judospec:resume [change-id] | Hydrate previous session tasks"
    "I came back after a break | /judospec:resume [change-id] | Same as session expired"
  implication: The documented user flow is: resume hydrates, then the user runs apply again. But this is not explicit -- there's no "after resume, run /judospec:apply" in resume's output.

- timestamp: 2026-02-24T00:07:00Z
  checked: Previous debug session (apply-verifier-no-new-tasks.md)
  found: |
    A previous diagnosis found that apply's wave loop is already too complex for reliable
    LLM instruction-following. Step 5g (T-VERIFY-MODEL fix loop) is nested 4 levels deep
    and the orchestrator frequently shortcuts or skips the backpropagator dispatch.

    Root causes identified: (1) too-deep nesting, (2) no enforcement checkpoints,
    (3) ambiguous step numbering (inner items 1-8 vs outer Steps 1-9).
  implication: If the wave loop is already fragile inside apply.md.hbs (where it was designed to live), extracting it to a shared rule that both apply and resume load would face the same reliability challenges PLUS additional complexity of being context-loaded rather than inline.

## Resolution

root_cause: |
  ARCHITECTURAL GAP CONFIRMED: The resume command and the apply command have fundamentally different roles with no bridging mechanism.

  **Apply** is a full orchestration engine (~500 lines of wave loop, agent dispatch, verification, backpropagation)
  with Task tool permissions for 9 agent types and PreToolUse context injection hooks.

  **Resume** is a lightweight state restorer (~478 lines of dashboard, menu, Clone & Hydrate, context injection)
  with only Bash/AskUserQuestion/TaskCreate/TaskUpdate/TaskList permissions and no agent dispatch capability.

  The gap manifests as:
  1. Resume hydrates tasks (pending/in_progress/completed) into the new session
  2. Resume tells the user to "continue execution of pending tasks"
  3. But resume itself cannot execute those tasks (no Task tool, no wave loop logic)
  4. The user must manually invoke /judospec:apply to re-enter the execution engine
  5. And when they do, apply starts from Step 1 (argument parsing) -- it doesn't detect hydrated tasks

  The wave loop, dispatch protocol, verification, and backpropagation are all fully inline
  in apply.md.hbs. There is no shared "execution-engine" rule that both commands could load.

fix:
verification:
files_changed: []
