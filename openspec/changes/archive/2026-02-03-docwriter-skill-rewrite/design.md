## Context

The docwriter skill needs to transform natural language descriptions into properly structured Claude Code artifacts (skills, commands, subagents). Currently, the skill directory contains placeholder files with `qqq` content.

**Current state:**
- `.claude/skills/docwriter/SKILL.md` - Placeholder frontmatter and content
- `.claude/skills/docwriter/command-template.md` - Basic placeholder structure
- `.claude/skills/docwriter/agent-template.md` - Basic placeholder structure

**Constraints:**
- Commands MUST include Task Management Protocol for orchestrator enforcement
- All file references MUST use `@` syntax with relative paths from project root
- Validation hook MUST catch malformed commands before they're used
- Templates are auto-loaded via `@` references in SKILL.md

**Reference implementations:**
- `@.claude/commands/judospec/research.md.hbs` - Gold standard for command structure
- `@.claude/agents/judo-backend-researcher.md.hbs` - Gold standard for agent structure

## Goals / Non-Goals

**Goals:**
- Enable natural language → structured artifact generation for skills, commands, and subagents
- Enforce template compliance through PostToolUse validation hooks
- Auto-load templates into context using `@` references
- Prompt users for artifact type selection and hook configuration
- Ensure all commands include Task Management Protocol (headers + placeholder tasks)
- Use consistent `@` relative path references in all generated output

**Non-Goals:**
- Generating the actual task list content (tasks are workflow-specific, just headers provided)
- Validating semantic correctness of generated content (only structural validation)
- Supporting arbitrary custom templates beyond the three types (skill/command/agent)
- Generating scripts or additional files for skills (user creates separately if needed)

## Decisions

### Decision 1: Template Auto-Loading via `@` References

**Choice:** Reference templates with `@command-template.md` and `@agent-template.md` directly in SKILL.md content

**Alternatives considered:**
- A) Embed full templates inline in SKILL.md → Rejected: Hard to maintain, duplicates content
- B) Use Handlebars includes → Rejected: Not supported in skills, only in template generation
- C) Use `@` references → **Selected**: Claude Code auto-loads referenced files into context

**Rationale:** The `@` syntax is native to Claude Code skills and ensures templates are always available without manual loading.

### Decision 2: Validation Hook Architecture

**Choice:** Python script (`validator.py`) invoked via PostToolUse hook on Write tool

**Hook configuration in SKILL.md frontmatter:**
```yaml
hooks:
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: "python3 \"$CLAUDE_PROJECT_DIR/.claude/skills/docwriter/validator.py\""
```

**Validation approach:**
1. Hook receives JSON on stdin with `tool_input.file_path`
2. Script checks if path matches `.claude/commands/**/*.md`
3. If match, validates required sections exist:
   - For commands: Frontmatter, Task Management Protocol, Orchestrator Instructions
   - Validates `@` references use relative paths (no absolute paths)
4. Exit 0 to allow, Exit 2 to block with error message

**Alternatives considered:**
- A) Prompt-based hook → Rejected: Can't reliably parse markdown structure
- B) Agent-based hook → Rejected: Overkill for structural validation
- C) Command hook with Python → **Selected**: Deterministic, fast, can parse markdown

### Decision 3: User Prompting Flow

**Choice:** AskUserQuestion tool with structured options

**Flow:**
```
1. Artifact Type Selection:
   - "Skill" (creates SKILL.md in skills/<name>/)
   - "Command" (creates <name>.md in commands/<path>/)
   - "Subagent" (creates <name>.md in agents/)

2. If Command or Subagent, Hook Configuration:
   - "Do you need PreToolUse hooks?" → matcher, command
   - "Do you need PostToolUse hooks?" → matcher, command
   - "Do you need Stop hooks?" → command

3. Natural Language Input:
   - "Describe what this [skill/command/agent] should do"
```

**Alternatives considered:**
- A) Free-form text parsing → Rejected: Unreliable, hard to extract hooks config
- B) Structured JSON input → Rejected: Poor UX for users
- C) Multi-step AskUserQuestion → **Selected**: Clear, validates each choice

### Decision 4: Command Template Structure

**Choice:** Three-section structure with clear separation

```markdown
---
[Frontmatter - uniform for all commands]
---

# [Command Name]

[Brief description]

@.claude/rules/xml-rule.md  ← Always include for delegation

## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR...**

### Initialization Requirement
[TaskCreate instruction with placeholder task list]

### State Management Rules
[Standard 4 rules]

### Completion Requirement
[DO NOT STOP instruction]

---

## Usage
[Flags, examples]

## Orchestrator Instructions

### Step 1: [First Step]
[Instructions]

### Step 2: [Second Step]
...
```

**Rationale:** Mirrors the proven structure from `@.claude/commands/judospec/research.md.hbs`

### Decision 5: Path Reference Format

**Choice:** Always use `@` with relative paths from `.claude/` directory

**Examples:**
- `@.claude/rules/xml-rule.md` ✓
- `@.claude/commands/judospec/research.md` ✓
- `/home/user/project/.claude/rules/xml-rule.md` ✗ (absolute - rejected by validator)

**Validation rule:** Any path starting with `/` or containing `/home/` triggers validation error.

## Risks / Trade-offs

### Risk 1: Validation Hook Blocks Valid Content
**Risk:** False positives in validation blocking legitimate commands
**Mitigation:** Validator checks for section presence, not content quality. Users can fix and retry. Clear error messages guide correction.

### Risk 2: Template Drift
**Risk:** Templates become outdated as command/agent patterns evolve
**Mitigation:** Templates reference live examples (`@.claude/commands/judospec/research.md.hbs`) as authoritative source. Regular sync reviews.

### Risk 3: Context Size with Large Templates
**Risk:** Auto-loading templates via `@` may consume significant context
**Mitigation:** Templates are documentation, not code. Size is manageable (~500 lines total). Could split if needed.

### Risk 4: User Skips Hook Configuration
**Risk:** Users select "no hooks" when hooks are actually needed
**Mitigation:** Provide sensible defaults in prompts. Commands default to needing SubagentStop for researcher management.

## Open Questions

1. **Should validator also check agent files?** Currently scoped to `.claude/commands/**/*.md` only. Could extend to `.claude/agents/**/*.md` with different rules.

2. **How to handle template versioning?** If Task Management Protocol evolves, existing commands may become outdated. Consider version marker in templates?

3. **Should skill support updating existing files?** Current design is create-only. Update mode would need diff/merge logic.
