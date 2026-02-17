---
name: openspec-apply-change
description: Implement tasks from an OpenSpec change. Use when the user wants to start implementing, continue implementation, or work through tasks.
license: MIT
compatibility: Requires openspec CLI.
metadata:
  author: openspec
  version: "2.0"
  generatedBy: "1.1.1"
---

Implement tasks from an OpenSpec change using Claude's native Task tracking for progress management and parallel subagent execution.

**Input**: Optionally specify a change name. If omitted, check if it can be inferred from conversation context. If vague or ambiguous you MUST prompt for available changes.

**Steps**

1. **Select the change**

   If a name is provided, use it. Otherwise:
   - Infer from conversation context if the user mentioned a change
   - Auto-select if only one active change exists
   - If ambiguous, run `openspec list --json` to get available changes and use the **AskUserQuestion tool** to let the user select

   Always announce: "Using change: <name>" and how to override (e.g., `/opsx:apply <other>`).

2. **Check status to understand the schema**
   ```bash
   openspec status --change "<name>" --json
   ```
   Parse the JSON to understand:
   - `schemaName`: The workflow being used (e.g., "spec-driven")
   - Which artifact contains the tasks (typically "tasks" for spec-driven, check status for others)

3. **Get apply instructions**

   ```bash
   openspec instructions apply --change "<name>" --json
   ```

   This returns:
   - Context file paths (varies by schema - could be proposal/specs/design/tasks or spec/tests/implementation/docs)
   - Progress (total, complete, remaining)
   - Task list with status
   - Dynamic instruction based on current state

   **Handle states:**
   - If `state: "blocked"` (missing artifacts): show message, suggest using openspec-continue-change
   - If `state: "all_done"`: congratulate, suggest archive
   - Otherwise: proceed to task hydration

4. **Read context files**

   Read the files listed in `contextFiles` from the apply instructions output.
   The files depend on the schema being used:
   - **spec-driven**: proposal, specs, design, tasks
   - Other schemas: follow the contextFiles from CLI output

5. **Hydrate tasks into Task tracking system**

   Parse the tasks.md file and create Claude Task objects:

   **5.1 Parse task structure:**
   - Sections are marked with `## N. Section Name` (e.g., `## 1. Registry Infrastructure`)
   - Tasks are marked with `- [ ] N.M Task description` (pending) or `- [x] N.M Task description` (complete)
   - Task ID format: `<section>.<task>` (e.g., `1.1`, `2.3`, `5.10`)

   **5.2 Create tasks using TaskCreate:**

   For each pending task (- [ ]), call TaskCreate:
   ```
   TaskCreate {
     subject: "1.1: Create state directory structure",
     description: "From openspec/changes/<change>/tasks.md section '1. Registry Infrastructure':\n\nCreate `~/.claude/judospec/state/` directory structure\n\nContext files:\n- Proposal: openspec/changes/<change>/proposal.md\n- Design: openspec/changes/<change>/design.md",
     activeForm: "Creating state directory structure"
   }
   ```

   **5.3 Set up dependencies using TaskUpdate:**

   After creating all tasks, establish blocking relationships:
   - Tasks in section N are blocked by the **last task** of section N-1
   - Example: Tasks 2.1-2.8 are all blockedBy task 1.6 (last task in section 1)

   ```
   TaskUpdate {
     taskId: "<id-of-task-2.1>",
     addBlockedBy: ["<id-of-task-1.6>"]
   }
   ```

   **5.4 Skip completed tasks:**
   - Tasks marked `- [x]` in tasks.md should NOT be created
   - They're already done - only hydrate pending tasks

6. **Show current progress**

   Use **TaskList** to display the hydrated task state:
   - Total tasks pending
   - Blocked vs. ready tasks
   - Section breakdown

   ```
   ## Implementing: <change-name> (schema: <schema-name>)

   **Tasks hydrated:** 45 pending (9 sections)
   **Ready to execute:** Section 1 (6 tasks)
   **Blocked:** Sections 2-9 (awaiting Section 1 completion)
   ```

7. **Execute tasks in parallel waves**

   **7.1 Identify ready tasks:**
   Use TaskList to find tasks where `blockedBy` is empty and `status` is `pending`.

   **7.2 Execute independent tasks in parallel using subagents:**

   For tasks within the same section that have no inter-dependencies, launch parallel subagents.

   **For `.claude/` artifacts** (commands, agents, skills, hooks, scripts), use `/docwriter` skill:
   ```
   Task {
     subagent_type: "general-purpose",
     description: "Implement task 1.1",
     prompt: "Use /docwriter to create this .claude/ artifact:\n\n**Task:** 1.1: Create register_change.py hook\n**Type:** Hook (PostToolUse)\n**Path:** .claude/hooks/register_change.py\n\n**Context:** Read openspec/changes/<change>/design.md for specifications."
   }
   ```

   **For other code changes**, use general implementation:
   ```
   Task {
     subagent_type: "general-purpose",
     description: "Implement task 1.1",
     prompt: "Implement this specific task from the openspec change:\n\n**Task:** 1.1: Create state directory structure\n\n**Full context:**\n- Change: <change-name>\n- Tasks file: openspec/changes/<change>/tasks.md (line 3)\n- Proposal: openspec/changes/<change>/proposal.md\n- Design: openspec/changes/<change>/design.md\n\n**Instructions:**\n1. Read the proposal and design files for context\n2. Implement ONLY this specific task\n3. Keep changes minimal and focused\n4. Report what you created/modified\n\n**Do NOT:**\n- Work on other tasks\n- Make unrelated changes\n- Mark the task complete (orchestrator will do this)"
   }
   ```

   **7.3 Mark tasks complete:**
   After each subagent completes successfully:
   ```
   TaskUpdate { taskId: "<id>", status: "completed" }
   ```

   Also update the tasks.md file: `- [ ]` → `- [x]`

   **7.4 Unlock next wave:**
   When all tasks in a section complete, tasks in the next section become unblocked.
   Use TaskList to find newly ready tasks and repeat.

8. **Handle parallel execution limits**

   - Launch up to **3-4 subagents in parallel** per wave
   - Wait for all to complete before launching next batch
   - If a task fails, mark it for retry and continue with others

   Example parallel launch:
   ```
   // Single message with multiple Task tool calls
   Task { subagent_type: "general-purpose", prompt: "Task 1.1: ..." }
   Task { subagent_type: "general-purpose", prompt: "Task 1.2: ..." }
   Task { subagent_type: "general-purpose", prompt: "Task 1.3: ..." }
   ```

9. **Handle blocking and errors**

   **Pause if:**
   - Task implementation fails → mark task, ask user
   - Task is unclear → use AskUserQuestion for clarification
   - Design issue discovered → suggest updating artifacts
   - User interrupts

   **On blocker:**
   ```
   TaskUpdate { taskId: "<id>", status: "pending", description: "BLOCKED: <reason>" }
   ```

10. **On completion or pause, show status**

    Use TaskList to generate final report:
    ```
    ## Implementation Progress

    **Change:** <change-name>
    **Schema:** <schema-name>

    ### Completed This Session
    - [x] 1.1: Create state directory structure
    - [x] 1.2: Implement ensure_registry() helper
    - [x] 1.3: Create registry.db SQLite schema

    ### Remaining
    - [ ] 1.4: Implement SQLite retry logic (ready)
    - [ ] 2.1: Create get_tasks.py script (blocked by 1.6)

    **Progress:** 3/45 tasks complete
    ```

**Task Description Template**

When creating tasks with TaskCreate, use this description format for full traceability:

```
From openspec/changes/<change>/tasks.md section '<section-name>' (line <N>):

<original task text from tasks.md>

**Context files:**
- Proposal: openspec/changes/<change>/proposal.md
- Design: openspec/changes/<change>/design.md (if exists)
- Specs: openspec/changes/<change>/specs/<name>/spec.md (if referenced)

**Dependencies:** Blocked by tasks <list> OR No dependencies (can start immediately)
```

**Subagent Prompt Template**

When launching subagents for task execution:

```
You are implementing a specific task from an OpenSpec change.

## Your Task
**ID:** <task-id>
**Subject:** <task subject>
**Source:** openspec/changes/<change>/tasks.md line <N>

## Context
Read these files for understanding:
1. `openspec/changes/<change>/proposal.md` - What we're building and why
2. `openspec/changes/<change>/design.md` - Technical approach
3. `openspec/changes/<change>/tasks.md` - Full task list for context

## Instructions
1. Read the context files first
2. Implement ONLY task <task-id>
3. Keep changes minimal and scoped
4. Report files created/modified

## Constraints
- Do NOT work on other tasks
- Do NOT make unrelated improvements
- Do NOT mark the task complete (orchestrator handles this)
- If blocked or unclear, report the issue and stop
```

**Guardrails**

- Always hydrate tasks.md into Task tracking before executing
- Set up blockedBy relationships to enforce section ordering
- Execute independent tasks in parallel (3-4 max concurrent)
- Each subagent works on exactly ONE task
- **Route `.claude/` artifact tasks to `/docwriter` skill** for proper structure
- Mark tasks complete in BOTH Task tracking AND tasks.md file
- On errors, mark task as blocked and surface to user
- Never guess at unclear requirements - ask first
- Subagents should NOT mark tasks complete - only the orchestrator does

**Fluid Workflow Integration**

This skill supports the "actions on a change" model:

- **Can be invoked anytime**: Before all artifacts are done (if tasks exist), after partial implementation, interleaved with other actions
- **Allows artifact updates**: If implementation reveals design issues, suggest updating artifacts - not phase-locked, work fluidly
- **Resumes cleanly**: TaskList shows current state, picks up where left off
- **Parallel acceleration**: Independent tasks execute concurrently for faster completion
