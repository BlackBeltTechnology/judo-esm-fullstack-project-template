## ADDED Requirements

### Requirement: PostToolUse hook captures mermaid output

The hook SHALL intercept Bash tool responses containing mermaid diagram output and write the diagram to VISUAL_CHANGELOG.md.

#### Scenario: Mermaid output detected
- **WHEN** a Bash tool response contains the delimiter `[INFO] Mermaid diagram:`
- **THEN** the hook SHALL extract the mermaid section from the output
- **AND** the hook SHALL append the diagram to `VISUAL_CHANGELOG.md`

#### Scenario: No mermaid output
- **WHEN** a Bash tool response does NOT contain the mermaid delimiter
- **THEN** the hook SHALL exit without writing any file

### Requirement: VISUAL_CHANGELOG routing via registry

The hook SHALL determine the correct VISUAL_CHANGELOG.md location based on the active change in the session registry.

#### Scenario: Active change exists
- **WHEN** the registry contains an active change for the current session
- **THEN** the hook SHALL write to `judospec/changes/<change_id>/VISUAL_CHANGELOG.md`

#### Scenario: No active change
- **WHEN** the registry does NOT contain an active change
- **THEN** the hook SHALL write to `.claude/results/YYYY-MM-DD-visual-log.md` as fallback

### Requirement: VISUAL_CHANGELOG entry format

Each entry in VISUAL_CHANGELOG.md SHALL follow a consistent format with timestamp, query description, and diagram.

#### Scenario: Entry written
- **WHEN** a mermaid diagram is captured
- **THEN** the entry SHALL include ISO8601 timestamp
- **AND** the entry SHALL include the original query command
- **AND** the entry SHALL include the mermaid diagram in a fenced code block
- **AND** the entry SHALL include the JSON response in a collapsed details section

### Requirement: Hook placement on skill frontmatter

The mermaid stripping hook SHALL be placed in the frontmatter of `judo-model-cli` and `judo-model-cli-readonly` skill files.

#### Scenario: Skill frontmatter configuration
- **WHEN** the skill file is loaded
- **THEN** the frontmatter SHALL contain a PostToolUse hook with matcher `"Bash"`
- **AND** the hook type SHALL be `command`
- **AND** the command SHALL point to `$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/strip.py`
