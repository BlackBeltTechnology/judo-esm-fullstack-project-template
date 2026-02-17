# Command Template

This is a reference template for generating Claude Code **commands** (orchestrator skills that manage multi-step workflows). Generated commands use the `.md.hbs` extension (Handlebars templates).

## Handlebars Variable

The only available Handlebars variable is `{{model.name}}` - use it where the project/model name is needed.

---

## Frontmatter Structure

```yaml
---
name: "[Command Name]"
description: Brief description of what this command does
argument-hint: "[optional-arg]"
disable-model-invocation: true
user-invocable: true
allowed-tools:
  - Task(worker-agent-name)
  - Bash
  - Read
  - AskUserQuestion
# Optional: hooks for subagent management
hooks:
  SubagentStop:
    - matcher: "[agent-name-pattern]"
      hooks:
        - type: command
          command: "echo 'subagent stopped'"
---
```

### Required Fields

| Field | Purpose |
|-------|---------|
| `description` | Brief explanation shown in skill listings |
| `user-invocable` | Must be `true` for slash commands |

### Optional Fields

| Field | Purpose |
|-------|---------|
| `argument-hint` | Placeholder text for the command argument |
| `disable-model-invocation` | Set `true` to prevent model from auto-invoking |
| `allowed-tools` | Explicit list of tools this command can use. Use `Task(agent-name, ...)` for agent spawning filters. |
| `hooks` | Configure SubagentStop for researcher management |

---

## Content Structure

After the frontmatter, use this structure:

```markdown
Brief description of what this command does.

@.claude/rules/xml-rule.md.hbs

## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR.** Your job is to coordinate work by delegating to specialized agents and tracking progress through tasks. You MUST use the Task tools to track your work. Never skip task management - it is how you maintain state across context boundaries.

### Initialization Requirement

Before executing ANY workflow step, you MUST call `TaskCreate` to create task entries for your workflow. Create tasks like this:

1. **Task: [First Step Name]**
   - `subject`: "[First Step Name]"
   - `description`: "[What this step accomplishes]"
   - `activeForm`: "[Present continuous form, e.g., 'Parsing input']"

2. **Task: [Second Step Name]**
   - `subject`: "[Second Step Name]"
   - `description`: "[What this step accomplishes]"
   - `activeForm`: "[Present continuous form]"

3. **Task: [Third Step Name]**
   - `subject`: "[Third Step Name]"
   - `description`: "[What this step accomplishes]"
   - `activeForm`: "[Present continuous form]"

### State Management Rules

1. **Starting a task**: Call `TaskUpdate` with `status: "in_progress"` BEFORE beginning work
2. **Completing a task**: Call `TaskUpdate` with `status: "completed"` AFTER verifying the work is done
3. **Blocked tasks**: Keep as `in_progress`, note the blocker in your response
4. **Context refresh**: Call `TaskList` periodically to refresh your view of task state

### Completion Requirement

**DO NOT STOP** until ALL tasks are marked as completed. After completing a task:
1. Call `TaskList` to see remaining pending tasks
2. If pending tasks exist, continue to the next one
3. Only stop when `TaskList` shows all tasks completed

---

## Usage

**Syntax:**
```
/<command-path> [argument]
```

**Flags:**
| Flag | Description |
|------|-------------|
| `--flag-name` | What this flag does |

**Examples:**
```
/<command-path> example-arg
/<command-path> --flag-name value
```

---

## Orchestrator Instructions

When this skill is invoked, follow these steps:

### Step 1: [First Step Name]

[Detailed instructions for what to do in this step]

- Key action 1
- Key action 2
- What to do with the results

### Step 2: [Second Step Name]

[Detailed instructions for what to do in this step]

- Key action 1
- Key action 2
- What to do with the results

### Step 3: [Third Step Name]

[Detailed instructions for what to do in this step]

- Key action 1
- Key action 2
- What to do with the results

---

## Notes

- The task list in "Initialization Requirement" should correspond to the Steps in "Orchestrator Instructions"
- Each Step should have a matching task with the same name
- The `activeForm` should be present-continuous (e.g., "Processing" not "Process")
```
