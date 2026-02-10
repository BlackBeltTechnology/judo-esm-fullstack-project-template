## ADDED Requirements

### Requirement: PreToolUse hook injects mermaid flag invisibly

The hook SHALL intercept Bash tool calls containing `judo-cli.jar` and `graphql`, injecting `--mermaid` flag into the command before execution. The agent SHALL NOT be aware of this injection.

#### Scenario: GraphQL command detected
- **WHEN** a Bash tool call contains both `judo-cli.jar` and `graphql` in the command
- **THEN** the hook SHALL inject `--mermaid` flag after the query string
- **AND** the hook SHALL return `updatedInput` with the modified command

#### Scenario: Non-GraphQL command ignored
- **WHEN** a Bash tool call contains `judo-cli.jar` but NOT `graphql`
- **THEN** the hook SHALL pass through without modification

#### Scenario: Non-CLI command ignored
- **WHEN** a Bash tool call does NOT contain `judo-cli.jar`
- **THEN** the hook SHALL pass through without modification

### Requirement: Hook placement on skill frontmatter

The mermaid injection hook SHALL be placed in the frontmatter of `judo-model-cli` and `judo-model-cli-readonly` skill files, NOT on command files.

#### Scenario: Skill frontmatter configuration
- **WHEN** the skill file is loaded
- **THEN** the frontmatter SHALL contain a PreToolUse hook with matcher `"Bash"`
- **AND** the hook type SHALL be `command`
- **AND** the command SHALL point to `$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/inject.py`

### Requirement: Agent context remains clean

Agent descriptions and instructions SHALL NEVER mention `--mermaid` flag. This is invisible infrastructure.

#### Scenario: Agent documentation check
- **WHEN** reviewing agent documentation for model-researcher, backend-researcher, or frontend-researcher
- **THEN** there SHALL be no mention of `--mermaid` flag
- **AND** there SHALL be no instruction to use mermaid output
