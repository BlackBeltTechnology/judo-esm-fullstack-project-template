## ADDED Requirements

### Requirement: Command template file location
The command template SHALL be located at `.claude/skills/docwriter/command-template.md` (not .hbs, as it's a reference template, not generated output).

#### Scenario: Template file exists
- **WHEN** the docwriter skill is installed
- **THEN** `.claude/skills/docwriter/command-template.md` SHALL exist
- **THEN** it SHALL be auto-loadable via `@command-template.md` from SKILL.md.hbs
- **THEN** it SHALL document that generated commands use `.md.hbs` extension

### Requirement: Command frontmatter structure
The template SHALL define the standard frontmatter fields for all commands.

#### Scenario: Required frontmatter fields
- **WHEN** the template is used
- **THEN** it SHALL include `description` field (to be filled)
- **THEN** it SHALL include `argument-hint` field (to be filled)
- **THEN** it SHALL include `disable-model-invocation: true`
- **THEN** it SHALL include `user-invocable: true`

#### Scenario: Optional hook frontmatter
- **WHEN** command needs SubagentStop hooks
- **THEN** template SHALL show hooks section with SubagentStop example
- **THEN** hooks section SHALL be marked as optional

### Requirement: Handlebars template guidance
The template SHALL document that generated commands are Handlebars templates.

#### Scenario: Handlebars documentation
- **WHEN** the template is used as reference
- **THEN** it SHALL note that generated files use `.md.hbs` extension
- **THEN** it SHALL note that `{{model.name}}` is the only available Handlebars variable
- **THEN** it SHALL show where `{{model.name}}` can be used (e.g., in descriptions referencing the project)

### Requirement: XML rule reference inclusion
The template SHALL include the XML delegation rule reference.

#### Scenario: XML rule reference
- **WHEN** a command is generated from template
- **THEN** it SHALL include `@.claude/rules/xml-rule.md.hbs` after the intro paragraph
- **THEN** reference SHALL use relative path from project root

### Requirement: Task Management Protocol section
The template SHALL include the complete Task Management Protocol structure with placeholder tasks.

#### Scenario: Protocol header
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Task Management Protocol` section
- **THEN** it SHALL include the CRITICAL orchestrator warning blockquote

#### Scenario: Initialization requirement section
- **WHEN** the template is rendered
- **THEN** it SHALL include `### Initialization Requirement` subsection
- **THEN** it SHALL include instruction to call `TaskCreate` before any execution
- **THEN** it SHALL include placeholder task list structure with numbered items
- **THEN** each placeholder task SHALL show `subject`, `description`, and `activeForm` fields

#### Scenario: State management rules section
- **WHEN** the template is rendered
- **THEN** it SHALL include `### State Management Rules` subsection
- **THEN** it SHALL include the 4 standard rules:
  1. Starting a task: `TaskUpdate` with `status: "in_progress"`
  2. Completing a task: `TaskUpdate` with `status: "completed"` after verification
  3. Blocked tasks: keep as `in_progress`, note blocker
  4. Context refresh: call `TaskList` periodically

#### Scenario: Completion requirement section
- **WHEN** the template is rendered
- **THEN** it SHALL include `### Completion Requirement` subsection
- **THEN** it SHALL include "DO NOT STOP until ALL tasks are marked as completed"
- **THEN** it SHALL include the loop pattern: TaskList → find pending → continue

### Requirement: Usage section structure
The template SHALL include a Usage section for command invocation documentation.

#### Scenario: Usage section content
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Usage` section
- **THEN** it SHALL include placeholder for command syntax
- **THEN** it SHALL include placeholder for flags table
- **THEN** it SHALL include placeholder for examples

### Requirement: Orchestrator Instructions section
The template SHALL include the Orchestrator Instructions section with step-based structure.

#### Scenario: Instructions header
- **WHEN** the template is rendered
- **THEN** it SHALL include `## Orchestrator Instructions` section
- **THEN** it SHALL include intro text: "When this skill is invoked, follow these steps:"

#### Scenario: Step structure
- **WHEN** the template shows steps
- **THEN** each step SHALL use `### Step N: <Step Name>` format
- **THEN** each step SHALL have placeholder for instructions
- **THEN** template SHALL show at least 3 example steps as placeholders

### Requirement: Task list derived from steps
The Task Management Protocol task list SHALL correspond to Orchestrator Instructions steps.

#### Scenario: Task-step correspondence
- **WHEN** a command is generated
- **THEN** each Step in Orchestrator Instructions SHALL have a corresponding task
- **THEN** task `subject` SHALL match step name
- **THEN** task `description` SHALL summarize step instructions
- **THEN** task `activeForm` SHALL be present-continuous form of step name
