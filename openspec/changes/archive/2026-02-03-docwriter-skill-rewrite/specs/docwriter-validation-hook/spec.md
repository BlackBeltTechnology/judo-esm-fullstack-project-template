## ADDED Requirements

### Requirement: Validator script file location
The validator script SHALL be located at `.claude/skills/docwriter/validator.py`.

#### Scenario: Script file exists
- **WHEN** the docwriter skill is installed
- **THEN** `.claude/skills/docwriter/validator.py` SHALL exist
- **THEN** it SHALL be executable (chmod +x)

### Requirement: Hook trigger configuration
The validator SHALL be triggered via PostToolUse hook on Write tool.

#### Scenario: Hook invocation
- **WHEN** the Write tool is used while docwriter skill is active
- **THEN** validator.py SHALL receive JSON on stdin
- **THEN** JSON SHALL include `tool_input.file_path` field

### Requirement: Path matching for command files
The validator SHALL only validate Handlebars template files in the commands directory.

#### Scenario: Command file detection
- **WHEN** validator receives a file path
- **THEN** it SHALL check if path matches `.claude/commands/**/*.md.hbs` pattern
- **THEN** if path does NOT match, validator SHALL exit 0 (allow)

#### Scenario: Non-command file passthrough
- **WHEN** validator receives path like `.claude/skills/foo/SKILL.md.hbs`
- **THEN** validator SHALL exit 0 without validation
- **WHEN** validator receives path like `.claude/agents/bar.md.hbs`
- **THEN** validator SHALL exit 0 without validation

### Requirement: Frontmatter validation
The validator SHALL check for required frontmatter in command files.

#### Scenario: Frontmatter presence
- **WHEN** validating a command file
- **THEN** validator SHALL check for YAML frontmatter between `---` markers
- **THEN** if frontmatter is missing, validator SHALL exit 2 with error

#### Scenario: Required frontmatter fields
- **WHEN** validating frontmatter
- **THEN** validator SHALL check for `description` field
- **THEN** validator SHALL check for `user-invocable` field
- **THEN** if required fields are missing, validator SHALL exit 2 with error listing missing fields

### Requirement: Task Management Protocol section validation
The validator SHALL check for Task Management Protocol section in command files.

#### Scenario: Protocol section presence
- **WHEN** validating a command file
- **THEN** validator SHALL check for `## Task Management Protocol` header
- **THEN** if section is missing, validator SHALL exit 2 with error

#### Scenario: Protocol subsections presence
- **WHEN** Task Management Protocol section exists
- **THEN** validator SHALL check for `### Initialization Requirement` subsection
- **THEN** validator SHALL check for `### State Management Rules` subsection
- **THEN** validator SHALL check for `### Completion Requirement` subsection
- **THEN** if any subsection is missing, validator SHALL exit 2 listing missing subsections

### Requirement: Orchestrator Instructions section validation
The validator SHALL check for Orchestrator Instructions section in command files.

#### Scenario: Instructions section presence
- **WHEN** validating a command file
- **THEN** validator SHALL check for `## Orchestrator Instructions` header
- **THEN** if section is missing, validator SHALL exit 2 with error

#### Scenario: Step structure validation
- **WHEN** Orchestrator Instructions section exists
- **THEN** validator SHALL check for at least one `### Step` subsection
- **THEN** if no steps found, validator SHALL exit 2 with error

### Requirement: File reference format validation
The validator SHALL check that all file references use @ syntax with relative paths.

#### Scenario: Absolute path detection
- **WHEN** validating a command file
- **THEN** validator SHALL scan for paths starting with `/home/` or `/Users/`
- **THEN** if absolute paths found, validator SHALL exit 2 listing offending lines

#### Scenario: Correct @ reference format
- **WHEN** validating file references
- **THEN** references like `@.claude/rules/xml-rule.md.hbs` SHALL pass
- **THEN** references like `/home/user/.claude/rules/xml-rule.md.hbs` SHALL fail

### Requirement: Exit code behavior
The validator SHALL use standard hook exit codes.

#### Scenario: Validation success
- **WHEN** all validations pass
- **THEN** validator SHALL exit 0 (allow the write)

#### Scenario: Validation failure
- **WHEN** any validation fails
- **THEN** validator SHALL exit 2 (block the write)
- **THEN** validator SHALL write error message to stderr
- **THEN** error message SHALL list all validation failures found

### Requirement: Error message format
Validation error messages SHALL be clear and actionable.

#### Scenario: Error message content
- **WHEN** validation fails
- **THEN** error message SHALL start with "Validation failed for <filepath>:"
- **THEN** error message SHALL list each failure as a bullet point
- **THEN** error message SHALL suggest how to fix each issue

#### Scenario: Multiple errors
- **WHEN** multiple validations fail
- **THEN** validator SHALL report ALL failures, not just the first one
- **THEN** user can fix all issues in one edit cycle

### Requirement: JSON input parsing
The validator SHALL correctly parse the hook input JSON.

#### Scenario: JSON parsing
- **WHEN** validator receives stdin
- **THEN** it SHALL parse JSON using Python's json module
- **THEN** it SHALL extract `tool_input.file_path` safely
- **THEN** if JSON parsing fails, validator SHALL exit 0 (allow, don't block on parse error)
