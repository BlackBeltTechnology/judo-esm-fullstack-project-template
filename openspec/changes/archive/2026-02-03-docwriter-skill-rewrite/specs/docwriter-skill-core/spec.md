## ADDED Requirements

### Requirement: Skill file location and structure
The docwriter skill SHALL be located at `.claude/skills/docwriter/SKILL.md.hbs` with supporting template files in the same directory.

#### Scenario: Skill directory contents
- **WHEN** the docwriter skill is installed
- **THEN** `.claude/skills/docwriter/SKILL.md.hbs` SHALL exist
- **THEN** `.claude/skills/docwriter/command-template.md` SHALL exist
- **THEN** `.claude/skills/docwriter/agent-template.md` SHALL exist
- **THEN** `.claude/skills/docwriter/validator.py` SHALL exist

### Requirement: Skill frontmatter configuration
The SKILL.md SHALL include properly configured YAML frontmatter for skill behavior and hooks.

#### Scenario: Required frontmatter fields
- **WHEN** SKILL.md is parsed
- **THEN** frontmatter SHALL include `name: docwriter`
- **THEN** frontmatter SHALL include `description` explaining the skill purpose
- **THEN** frontmatter SHALL include `user-invocable: true`
- **THEN** frontmatter SHALL include `disable-model-invocation: false`

#### Scenario: Validation hook in frontmatter
- **WHEN** SKILL.md frontmatter is parsed
- **THEN** it SHALL include a `PostToolUse` hook with matcher `Write`
- **THEN** the hook command SHALL invoke `validator.py` using `$CLAUDE_PROJECT_DIR`

### Requirement: Template auto-loading via @ references
The SKILL.md SHALL use `@` syntax to auto-load template files into context.

#### Scenario: Template references in content
- **WHEN** the skill content is processed
- **THEN** it SHALL include `@command-template.md` reference
- **THEN** it SHALL include `@agent-template.md` reference
- **THEN** Claude Code SHALL auto-load these files into the skill context

### Requirement: Artifact type selection prompting
The skill SHALL prompt users to select the type of artifact they want to create.

#### Scenario: Initial artifact type prompt
- **WHEN** the skill is invoked
- **THEN** it SHALL use `AskUserQuestion` tool to prompt for artifact type
- **THEN** options SHALL include: "Skill", "Command", "Subagent"
- **THEN** each option SHALL include a description of what it creates

#### Scenario: Skill selection
- **WHEN** user selects "Skill"
- **THEN** skill SHALL prompt for skill name (kebab-case)
- **THEN** skill SHALL create `.claude/skills/<name>/SKILL.md.hbs`
- **THEN** skill SHALL NOT include Task Management Protocol in output

#### Scenario: Command selection
- **WHEN** user selects "Command"
- **THEN** skill SHALL prompt for command path (e.g., `judospec/research`)
- **THEN** skill SHALL create `.claude/commands/<path>.md.hbs`
- **THEN** skill SHALL include Task Management Protocol with placeholder tasks

#### Scenario: Subagent selection
- **WHEN** user selects "Subagent"
- **THEN** skill SHALL prompt for agent name (kebab-case)
- **THEN** skill SHALL create `.claude/agents/<name>.md.hbs`
- **THEN** skill SHALL include the three main hooks in frontmatter

### Requirement: Hook configuration prompting
The skill SHALL prompt users to configure hooks for commands and subagents.

#### Scenario: Hook configuration for subagents
- **WHEN** user is creating a subagent
- **THEN** skill SHALL prompt for PreToolUse hook configuration (matcher, command)
- **THEN** skill SHALL prompt for PostToolUse hook configuration (matcher, command)
- **THEN** skill SHALL prompt for Stop hook configuration (command)
- **THEN** user MAY skip any hook by selecting "None"

#### Scenario: Hook configuration for commands
- **WHEN** user is creating a command
- **THEN** skill SHALL prompt whether command needs SubagentStop hook
- **THEN** if yes, skill SHALL prompt for agent name matcher

### Requirement: Natural language description processing
The skill SHALL accept natural language descriptions and convert them to structured artifact content.

#### Scenario: Description input
- **WHEN** artifact type and configuration are complete
- **THEN** skill SHALL prompt: "Describe what this [skill/command/agent] should do"
- **THEN** user input SHALL be processed into appropriate template sections

#### Scenario: Generated content structure
- **WHEN** processing natural language input for a command
- **THEN** output SHALL include populated Usage section
- **THEN** output SHALL include populated Orchestrator Instructions with Steps
- **THEN** output SHALL include Task Management Protocol with task placeholders derived from Steps

### Requirement: Handlebars template format
All generated artifacts SHALL be Handlebars templates with `.md.hbs` extension.

#### Scenario: File extension
- **WHEN** skill generates any artifact (skill, command, agent, rule)
- **THEN** the file SHALL have `.md.hbs` extension
- **THEN** the file SHALL be valid Handlebars template syntax

#### Scenario: Handlebars variable usage
- **WHEN** skill generates content that needs project-specific values
- **THEN** it SHALL use `{{model.name}}` for the project/model name
- **THEN** it SHALL NOT use any other Handlebars variables (only `{{model.name}}` is available)

### Requirement: File reference format
All generated file references SHALL use `@` syntax with relative paths.

#### Scenario: Reference format in generated output
- **WHEN** skill generates any file reference
- **THEN** it SHALL use `@.claude/...` format (relative from project root)
- **THEN** it SHALL NOT use absolute paths starting with `/`
- **THEN** it SHALL NOT use paths containing `/home/`

#### Scenario: Common references included
- **WHEN** skill generates a command or agent
- **THEN** it SHALL include `@.claude/rules/xml-rule.md.hbs` reference for delegation protocol

### Requirement: Additional artifact prompting
The skill SHALL always prompt users whether they need additional supporting artifacts.

#### Scenario: Post-generation prompt for additional artifacts
- **WHEN** the primary artifact (skill/command/agent) is generated
- **THEN** skill SHALL prompt: "Do you also need any of these?"
- **THEN** options SHALL include:
  - "Rule (mixin for common instructions, like xml-rule.md)"
  - "Script (helper script in scripts/, like add-spec.py)"
  - "None"
- **THEN** user MAY select multiple options

#### Scenario: Rule generation
- **WHEN** user selects "Rule"
- **THEN** skill SHALL prompt for rule name (kebab-case)
- **THEN** skill SHALL prompt for rule description
- **THEN** skill SHALL create `.claude/rules/<name>.md.hbs` with mixin instructions
- **THEN** skill SHALL suggest adding `@.claude/rules/<name>.md.hbs` to the primary artifact

#### Scenario: Script generation
- **WHEN** user selects "Script"
- **THEN** skill SHALL prompt for script name and purpose
- **THEN** skill SHALL create `.claude/scripts/<name>.py` (or appropriate extension)
- **THEN** script SHALL include argparse for CLI usage
- **THEN** skill SHALL suggest how to invoke from the primary artifact

### Requirement: Self-updating templates
The skill SHALL be able to update its own templates when new patterns are identified.

#### Scenario: Pattern recognition prompt
- **WHEN** the skill generates content with a pattern not in current templates
- **THEN** skill SHALL prompt: "This introduces a new pattern. Update the template?"
- **THEN** if user confirms, skill SHALL update the relevant template file

#### Scenario: Template update for command patterns
- **WHEN** user confirms template update for a command pattern
- **THEN** skill SHALL update `.claude/skills/docwriter/command-template.md`
- **THEN** update SHALL preserve existing sections and add new pattern

#### Scenario: Template update for agent patterns
- **WHEN** user confirms template update for an agent pattern
- **THEN** skill SHALL update `.claude/skills/docwriter/agent-template.md`
- **THEN** update SHALL preserve existing sections and add new pattern

#### Scenario: Manual template update request
- **WHEN** user explicitly requests template update (e.g., "add this pattern to the template")
- **THEN** skill SHALL update the appropriate template file
- **THEN** skill SHALL confirm the update was made

### Requirement: Rules as reusable mixins
Rules SHALL be designed as reusable instruction mixins that can be included in multiple artifacts.

#### Scenario: Rule file structure
- **WHEN** a rule is generated
- **THEN** it SHALL be placed in `.claude/rules/` directory
- **THEN** it SHALL have `.md.hbs` extension
- **THEN** it SHALL contain focused instructions for a specific concern
- **THEN** it SHALL be includable via `@.claude/rules/<name>.md.hbs` syntax

#### Scenario: Common rule patterns
- **WHEN** generating rules
- **THEN** skill SHALL recognize common patterns:
  - Delegation protocols (like xml-rule.md)
  - Validation rules
  - Output format rules
  - Error handling rules

### Requirement: Scripts as code generation helpers
Scripts SHALL automate repetitive code generation tasks that agents would otherwise do manually.

#### Scenario: Script file structure
- **WHEN** a script is generated
- **THEN** it SHALL be placed in `.claude/scripts/` directory
- **THEN** it SHALL be executable (chmod +x for shell/python)
- **THEN** it SHALL include `--help` documentation via argparse or equivalent

#### Scenario: Script invocation from artifacts
- **WHEN** an artifact needs to invoke a script
- **THEN** it SHALL use `$CLAUDE_PROJECT_DIR/.claude/scripts/<name>` path
- **THEN** skill SHALL document the invocation pattern in the artifact
