## MODIFIED Requirements

### Requirement: PostToolUse hook configuration
The system SHALL implement a PostToolUse hook in the `judo-model-cli` AND `judo-model-cli-readonly` skill frontmatter, matching `Bash` tool, that invokes `mermaid/strip.py`.

#### Scenario: Hook triggers on Bash commands
- **WHEN** any Bash tool completes execution
- **THEN** the hook script receives the tool_input and tool_response in its payload
- **AND** the script filters for JUDO CLI commands containing `judo-cli.jar`

#### Scenario: Hook frontmatter structure
- **WHEN** the judo-model-cli or judo-model-cli-readonly skill is defined
- **THEN** its frontmatter includes a PostToolUse hook entry with:
  - `matcher: "Bash"` to filter for Bash tool calls
  - `type: command` handler type
  - `command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/strip.py"`

#### Scenario: Non-JUDO commands ignored
- **WHEN** a Bash command does not contain `judo-cli.jar` in its command string
- **THEN** the hook exits immediately with code 0
- **AND** no output files are modified

#### Scenario: Hook also on readonly skill
- **WHEN** the judo-model-cli-readonly skill is defined
- **THEN** it SHALL have the same PostToolUse hook configuration
- **AND** researchers using the readonly skill get visual changelog capture

## ADDED Requirements

### Requirement: PreToolUse hook for mermaid injection
The system SHALL implement a PreToolUse hook in the skill frontmatter that injects `--mermaid` flag into graphql commands.

#### Scenario: PreToolUse hook configuration
- **WHEN** the judo-model-cli or judo-model-cli-readonly skill is defined
- **THEN** its frontmatter includes a PreToolUse hook entry with:
  - `matcher: "Bash"` to filter for Bash tool calls
  - `type: command` handler type
  - `command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/inject.py"`

#### Scenario: Injection is invisible to agent
- **WHEN** the PreToolUse hook injects `--mermaid`
- **THEN** the agent's original command is not modified in its view
- **AND** only the actual executed command contains `--mermaid`
