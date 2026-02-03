---
name: docwriter
description: Generate Claude Code artifacts (skills, commands, subagents) from natural language descriptions. Creates properly structured files with frontmatter, hooks, and required sections.
argument-hint: "[description of what to create]"
user-invocable: true
disable-model-invocation: false
hooks:
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: "python3 \"$CLAUDE_PROJECT_DIR/.claude/skills/docwriter/validator.py\""
---

# Docwriter

Generate Claude Code artifacts from natural language descriptions.

**Templates loaded automatically:**
- @command-template.md
- @agent-template.md

## Workflow

### Step 1: Determine Artifact Type

Use the **AskUserQuestion** tool to ask what type of artifact to create:

**Question:** "What type of Claude Code artifact do you want to create?"

**Options:**
1. **Skill** - A standalone capability with its own directory (e.g., `docwriter/SKILL.md.hbs`). Skills do NOT use Task Management Protocol.
2. **Command** - An orchestrator that manages multi-step workflows (e.g., `opsx/new.md.hbs`). Commands MUST include Task Management Protocol.
3. **Subagent** - A specialized agent for focused tasks (e.g., `backend-researcher.md.hbs`). Subagents include hook configurations.

### Step 2: Gather Details Based on Type

#### For Skills:
- Ask for skill name (kebab-case)
- Ask for description of what the skill does
- File will be created at: `.claude/skills/<name>/SKILL.md.hbs`

#### For Commands:
- Ask for command path (e.g., `judospec/research` or `mycommand`)
- Ask for description of what the command does
- Ask: "Does this command spawn subagents that need to be tracked?"
  - If yes, ask for agent name pattern for SubagentStop hook
- File will be created at: `.claude/commands/<path>.md.hbs`

#### For Subagents:
- Ask for agent name (kebab-case)
- Ask for detailed description (full sentence/paragraph)
- Ask about hook configuration:
  - "Do you need a PreToolUse hook?" → If yes, ask for matcher and command
  - "Do you need a PostToolUse hook?" → If yes, ask for matcher and command
  - "Do you need a Stop hook?" → If yes, ask for command
- File will be created at: `.claude/agents/<name>.md.hbs`

### Step 3: Get Natural Language Description

Prompt: "Describe what this [skill/command/agent] should do. Be specific about its purpose, workflow steps, and any constraints."

### Step 4: Generate the Artifact

Based on the artifact type and description, generate the file:

**For Skills:**
- Create YAML frontmatter with name, description, user-invocable
- Create content sections appropriate to the skill's purpose
- Do NOT include Task Management Protocol

**For Commands:**
- Create YAML frontmatter (see @command-template.md)
- Include `@.claude/rules/xml-rule.md.hbs` reference
- Include complete Task Management Protocol section with tasks derived from steps
- Include Usage section
- Include Orchestrator Instructions with numbered Steps
- Each Step should have a corresponding task in the Initialization Requirement

**For Subagents:**
- Create YAML frontmatter with detailed description (see @agent-template.md)
- Include configured hooks (PreToolUse, PostToolUse, Stop)
- Include `@.claude/rules/xml-rule.md.hbs` reference
- Include: Your Domain, Output File, Research Process, Output Format, Constraints sections

**Important:**
- All generated files use `.md.hbs` extension
- Use `{{model.name}}` where the project name is needed
- All file references use `@.claude/...` format (never absolute paths)

### Step 5: Prompt for Additional Artifacts

After creating the primary artifact, ask: "Do you also need any of these?"

**Options (multi-select):**
1. **Rule** - A mixin for common instructions (like `xml-rule.md.hbs`)
2. **Script** - A helper script (like `validator.py`)
3. **None** - Skip additional artifacts

#### If Rule selected:
- Ask for rule name (kebab-case)
- Ask for rule purpose/description
- Create at `.claude/rules/<name>.md.hbs`
- Suggest adding `@.claude/rules/<name>.md.hbs` to the primary artifact

#### If Script selected:
- Ask for script name and purpose
- Ask for language (Python default, shell option)
- Create at `.claude/scripts/<name>.py` (or `.sh`)
- Include argparse boilerplate for Python scripts
- Make script executable
- Provide invocation pattern: `$CLAUDE_PROJECT_DIR/.claude/scripts/<name>`

### Step 6: Check for Template Updates

If the generated artifact introduces a pattern not in the current templates:
- Ask: "This introduces a new pattern. Would you like to update the template?"
- If yes, update the appropriate template file (command-template.md or agent-template.md)
- Preserve existing sections when updating

## Output Summary

After generation, summarize:
- File(s) created with paths
- Key sections included
- Any additional artifacts created
- How to invoke (for skills/commands)

## Notes

- Commands ALWAYS need Task Management Protocol (validated by hook)
- Skills NEVER need Task Management Protocol
- Subagents need detailed descriptions in frontmatter
- Use `{{model.name}}` for project-specific references
- Never use absolute paths - always use `@.claude/...` syntax
