## 1. Command Template

- [x] 1.1 Rewrite `command-template.md` with complete frontmatter structure (description, argument-hint, disable-model-invocation, user-invocable)
- [x] 1.2 Add note that generated commands use `.md.hbs` extension (Handlebars templates)
- [x] 1.3 Document `{{model.name}}` as the only available Handlebars variable
- [x] 1.4 Add `@.claude/rules/xml-rule.md.hbs` reference after intro paragraph
- [x] 1.5 Add Task Management Protocol section with CRITICAL orchestrator warning blockquote
- [x] 1.6 Add Initialization Requirement subsection with placeholder task list format (subject, description, activeForm)
- [x] 1.7 Add State Management Rules subsection with 4 standard rules
- [x] 1.8 Add Completion Requirement subsection with "DO NOT STOP" instruction and loop pattern
- [x] 1.9 Add Usage section with placeholder for flags table and examples
- [x] 1.10 Add Orchestrator Instructions section with Step template structure

## 2. Agent Template

- [x] 2.1 Rewrite `agent-template.md` with complete frontmatter structure (name, description, tools, model, permissionMode)
- [x] 2.2 Add note that generated agents use `.md.hbs` extension (Handlebars templates)
- [x] 2.3 Document `{{model.name}}` as the only available Handlebars variable
- [x] 2.4 Add detailed description field guidance (full sentence/paragraph, not brief)
- [x] 2.5 Add PreToolUse hook section with matcher and command placeholders
- [x] 2.6 Add PostToolUse hook section with matcher and command placeholders
- [x] 2.7 Add Stop hook section with command placeholder (no matcher)
- [x] 2.8 Add `@.claude/rules/xml-rule.md.hbs` reference after role description
- [x] 2.9 Add role description section with "You are the **[role]**..." template
- [x] 2.10 Add Your Domain section with focus areas and file patterns
- [x] 2.11 Add Output File section with path pattern guidance
- [x] 2.12 Add Research Process section with numbered workflow list
- [x] 2.13 Add Output Format section with markdown template
- [x] 2.14 Add Constraints section with limitations bullet list

## 3. Validation Hook Script

- [x] 3.1 Create `validator.py` with JSON stdin parsing for hook input
- [x] 3.2 Implement path matching logic for `.claude/commands/**/*.md.hbs` pattern
- [x] 3.3 Implement frontmatter validation (check for `---` markers, required fields)
- [x] 3.4 Implement Task Management Protocol section detection (`## Task Management Protocol`)
- [x] 3.5 Implement Protocol subsection detection (Initialization, State Management, Completion)
- [x] 3.6 Implement Orchestrator Instructions section detection (`## Orchestrator Instructions`)
- [x] 3.7 Implement Step structure validation (at least one `### Step`)
- [x] 3.8 Implement absolute path detection (reject `/home/`, `/Users/` paths)
- [x] 3.9 Implement exit code behavior (0 = allow, 2 = block with stderr message)
- [x] 3.10 Implement comprehensive error message format with all failures listed
- [x] 3.11 Make script executable (chmod +x)

## 4. Main Skill File

- [x] 4.1 Rewrite `SKILL.md.hbs` frontmatter with name, description, user-invocable, disable-model-invocation
- [x] 4.2 Add PostToolUse hook in frontmatter with Write matcher calling validator.py
- [x] 4.3 Add `@command-template.md` reference for auto-loading
- [x] 4.4 Add `@agent-template.md` reference for auto-loading
- [x] 4.5 Add artifact type selection logic using AskUserQuestion (Skill/Command/Subagent)
- [x] 4.6 Add skill creation flow (prompt name, create SKILL.md.hbs, no Task Protocol)
- [x] 4.7 Add command creation flow (prompt path, include Task Protocol, create `.md.hbs` in commands/)
- [x] 4.8 Add subagent creation flow (prompt name, include 3 hooks, create `.md.hbs` in agents/)
- [x] 4.9 Add hook configuration prompting for commands (SubagentStop option)
- [x] 4.10 Add hook configuration prompting for subagents (PreToolUse, PostToolUse, Stop)
- [x] 4.11 Add natural language description input prompt
- [x] 4.12 Add content generation logic mapping description to template sections
- [x] 4.13 Ensure all generated files use `.md.hbs` extension
- [x] 4.14 Ensure `{{model.name}}` is used where project name is needed
- [x] 4.15 Ensure all generated file references use `@.claude/...` format

## 5. Additional Artifact Prompting

- [x] 5.1 Add post-generation prompt: "Do you also need any of these?"
- [x] 5.2 Add option for "Rule (mixin for common instructions, like xml-rule.md)"
- [x] 5.3 Add option for "Script (helper script in scripts/, like add-spec.py)"
- [x] 5.4 Add option for "None" to skip additional artifacts
- [x] 5.5 Support multi-select for rules and scripts together

## 6. Rules Generation

- [x] 6.1 Add rule name prompt (kebab-case validation)
- [x] 6.2 Add rule description/purpose prompt
- [x] 6.3 Implement rule file creation at `.claude/rules/<name>.md.hbs`
- [x] 6.4 Add standard rule structure (focused mixin instructions)
- [x] 6.5 Suggest adding `@.claude/rules/<name>.md.hbs` to the primary artifact
- [x] 6.6 Document common rule patterns (delegation, validation, output format, error handling)

## 7. Scripts Generation

- [x] 7.1 Add script name and purpose prompt
- [x] 7.2 Add script language selection (Python default, shell option)
- [x] 7.3 Implement script file creation at `.claude/scripts/<name>.py`
- [x] 7.4 Add argparse boilerplate with --help documentation
- [x] 7.5 Make script executable (chmod +x)
- [x] 7.6 Generate invocation pattern using `$CLAUDE_PROJECT_DIR/.claude/scripts/<name>`
- [x] 7.7 Add invocation example to primary artifact if relevant

## 8. Self-Updating Templates

- [x] 8.1 Add pattern recognition logic to detect new patterns not in templates
- [x] 8.2 Add prompt: "This introduces a new pattern. Update the template?"
- [x] 8.3 Implement command-template.md update preserving existing sections
- [x] 8.4 Implement agent-template.md update preserving existing sections
- [x] 8.5 Support explicit template update requests ("add this pattern to the template")
- [x] 8.6 Add confirmation message after template update

## 9. Testing & Verification

- [x] 9.1 Test command template generation produces valid structure
- [x] 9.2 Test agent template generation produces valid structure
- [x] 9.3 Test validator rejects command missing Task Management Protocol
- [x] 9.4 Test validator rejects command missing Orchestrator Instructions
- [x] 9.5 Test validator rejects absolute paths in generated content
- [x] 9.6 Test validator passes valid command structure
- [x] 9.7 Test skill creation flow (no Task Protocol added)
- [x] 9.8 Test hook configuration prompts appear for subagents
- [x] 9.9 Test additional artifact prompt appears after primary generation
- [x] 9.10 Test rule generation creates valid `.claude/rules/<name>.md.hbs`
- [x] 9.14 Test generated files use `{{model.name}}` for project references
- [x] 9.11 Test script generation creates executable with argparse
- [x] 9.12 Test template self-update preserves existing sections
- [x] 9.13 Test multi-select works for rules + scripts together
