## Why

The existing `docwriter` skill has placeholder content (`qqq`) and lacks the sophisticated template-based generation capability needed to create properly structured Claude Code commands and subagents. Agents need a reliable way to generate skills, commands, and subagents from natural language descriptions while ensuring all outputs conform to established templates and patterns (including the new Task Management Protocol for orchestrator commands).

## What Changes

- **BREAKING**: Complete rewrite of `.claude/skills/docwriter/SKILL.md` with full implementation
- **NEW**: Create `command-template.md` with complete command structure including Task Management Protocol and Orchestrator Instructions sections
- **NEW**: Create `agent-template.md` with complete subagent structure including frontmatter hooks
- **NEW**: Create `validator.py` hook script that validates generated files match templates
- **NEW**: Skill uses `@` references to auto-load templates into context
- **NEW**: Skill prompts users to specify: skill vs command vs subagent
- **NEW**: Skill prompts users to configure hooks (PreToolUse, PostToolUse, Stop) with matchers and commands
- **NEW**: All file references in generated output use `@` syntax with relative paths from project root
- **NEW**: PostToolUse hook on Write tool to validate command files in `.claude/commands/` directory

## Capabilities

### New Capabilities

- `docwriter-skill-core`: Main SKILL.md with frontmatter (including PostToolUse validation hook), natural language processing for skills/commands/agents, user prompting for artifact type and hooks configuration
- `docwriter-command-template`: Complete command template with frontmatter reference, Task Management Protocol section (headers only, tasks to be filled), Orchestrator Instructions structure, all using `@` references
- `docwriter-agent-template`: Complete subagent template with detailed description in frontmatter, PreToolUse/PostToolUse/Stop hooks structure, domain-specific sections
- `docwriter-validation-hook`: Python validator script that runs on PostToolUse Write for `.claude/commands/**/*.md` files, validates all required sections exist and are properly formatted

### Modified Capabilities

- `orchestrator-task-protocol`: Add requirement that docwriter-generated commands must include the Task Management Protocol template with placeholder tasks

## Impact

**Files affected:**
- `.claude/skills/docwriter/SKILL.md` - Complete rewrite
- `.claude/skills/docwriter/command-template.md` - Complete rewrite with new structure
- `.claude/skills/docwriter/agent-template.md` - Complete rewrite with new structure
- `.claude/skills/docwriter/validator.py` - New file (hook script)

**Dependencies:**
- Existing command example: `@.claude/commands/judospec/research.md` (reference for command structure)
- Existing agent example: `@.claude/agents/judo-backend-researcher.md` (reference for agent structure)
- Existing rule: `@.claude/rules/xml-rule.md` (for delegation protocol reference)

**Integration points:**
- Hook validation triggers on: `PostToolUse` with matcher `Write` when file path matches `.claude/commands/**/*.md`
- Templates auto-loaded via `@` syntax in SKILL.md frontmatter or content

**Key structural differences between artifact types:**

| Aspect | Skill | Command | Subagent |
|--------|-------|---------|----------|
| Location | `.claude/skills/<name>/SKILL.md` | `.claude/commands/<path>/<name>.md` | `.claude/agents/<name>.md` |
| Subdirectories | NO | YES (e.g., `judospec/research.md`) | NO |
| Task Protocol | NO | YES (mandatory) | NO |
| Orchestrator Instructions | NO | YES (with Steps) | NO |
| Frontmatter hooks | Optional | Sometimes (SubagentStop) | YES (3 main hooks) |
| Can have scripts | YES (next to SKILL.md) | NO | NO |
| Description detail | Brief in frontmatter | Brief in frontmatter | Detailed in frontmatter |
