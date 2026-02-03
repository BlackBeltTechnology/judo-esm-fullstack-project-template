## ADDED Requirements

### Requirement: Agent template file location
The agent template SHALL be located at `.claude/skills/docwriter/agent-template.md` (not .hbs, as it's a reference template, not generated output).

#### Scenario: Template file exists
- **WHEN** the docwriter skill is installed
- **THEN** `.claude/skills/docwriter/agent-template.md` SHALL exist
- **THEN** it SHALL be auto-loadable via `@agent-template.md` from SKILL.md.hbs
- **THEN** it SHALL document that generated agents use `.md.hbs` extension

### Requirement: Handlebars template guidance
The template SHALL document that generated agents are Handlebars templates.

#### Scenario: Handlebars documentation
- **WHEN** the template is used as reference
- **THEN** it SHALL note that generated files use `.md.hbs` extension
- **THEN** it SHALL note that `{{model.name}}` is the only available Handlebars variable
- **THEN** it SHALL show where `{{model.name}}` can be used (e.g., in descriptions referencing the project)

### Requirement: Agent frontmatter structure
The template SHALL define the standard frontmatter fields for all subagents.

#### Scenario: Required frontmatter fields
- **WHEN** the template is used
- **THEN** it SHALL include `name` field (to be filled)
- **THEN** it SHALL include `description` field (detailed, to be filled)
- **THEN** it SHALL include `tools` field with placeholder
- **THEN** it SHALL include `model` field (default: `sonnet`)
- **THEN** it SHALL include `permissionMode` field (default: `default`)

#### Scenario: Optional frontmatter fields
- **WHEN** the template is used
- **THEN** it MAY include `skills` field for preloaded skills
- **THEN** it MAY include `disallowedTools` field for restricted tools

### Requirement: Agent description detail
Agent frontmatter descriptions SHALL be detailed, unlike brief command descriptions.

#### Scenario: Description content
- **WHEN** an agent is generated from template
- **THEN** `description` field SHALL contain a full sentence or paragraph
- **THEN** description SHALL explain what the agent does and when to use it
- **THEN** description SHALL NOT be a short phrase like command descriptions

### Requirement: Three main hooks in frontmatter
The template SHALL include the three main hooks (PreToolUse, PostToolUse, Stop) in frontmatter.

#### Scenario: PreToolUse hook structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `PreToolUse` hook section in frontmatter
- **THEN** it SHALL show matcher field with placeholder (e.g., `"Bash"`)
- **THEN** it SHALL show command field with placeholder

#### Scenario: PostToolUse hook structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `PostToolUse` hook section in frontmatter
- **THEN** it SHALL show matcher field with placeholder (e.g., `"Edit|Write"`)
- **THEN** it SHALL show command field with placeholder

#### Scenario: Stop hook structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `Stop` hook section in frontmatter
- **THEN** it SHALL show command field with placeholder
- **THEN** Stop hook SHALL NOT have a matcher (fires on all stops)

### Requirement: XML rule reference inclusion
The template SHALL include the XML delegation rule reference.

#### Scenario: XML rule reference
- **WHEN** an agent is generated from template
- **THEN** it SHALL include `@.claude/rules/xml-rule.md.hbs` after the role description
- **THEN** reference SHALL use relative path from project root

### Requirement: Agent role description section
The template SHALL include a role description section after frontmatter.

#### Scenario: Role description content
- **WHEN** the template is rendered
- **THEN** it SHALL include a paragraph starting with "You are the **[role]**..."
- **THEN** it SHALL describe the agent's purpose and responsibilities

### Requirement: Domain section
The template SHALL include a section defining the agent's domain focus.

#### Scenario: Domain section structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Your Domain` section
- **THEN** it SHALL include bullet list of focus areas
- **THEN** it SHALL include relevant file patterns or directories

### Requirement: Output file section
The template SHALL include a section for output file specification.

#### Scenario: Output file section structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Output File` section
- **THEN** it SHALL explain where findings should be written
- **THEN** it SHALL note the expected file path pattern

### Requirement: Research/work process section
The template SHALL include a section describing the agent's workflow.

#### Scenario: Process section structure
- **WHEN** the template is rendered
- **THEN** it SHALL include a numbered workflow list
- **THEN** workflow SHALL end with "Signal Completion" step

### Requirement: Output format section
The template SHALL include a section defining the expected output structure.

#### Scenario: Output format section structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Output Format` section
- **THEN** it SHALL include markdown template with expected sections
- **THEN** sections SHALL be relevant to the agent's domain

### Requirement: Constraints section
The template SHALL include a section listing agent constraints.

#### Scenario: Constraints section structure
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Constraints` section
- **THEN** it SHALL include bullet list of limitations
- **THEN** it SHALL reference any `disallowedTools` from frontmatter
