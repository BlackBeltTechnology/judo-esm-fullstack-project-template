## ADDED Requirements

### Requirement: SubagentStop hook registration location in frontmatter
SubagentStop hooks SHALL be registered in the YAML frontmatter of agent `.md` files.

#### Scenario: Agent frontmatter contains SubagentStop hook
- **WHEN** an agent needs to output XML results on completion
- **THEN** the agent's `.md` file SHALL include a `SubagentStop` entry in the `hooks:` section
- **THEN** the hook command SHALL be: `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"`

### Requirement: Researcher agents get decision hooks
The three researcher agents SHALL have SubagentStop hooks for XML result formatting.

#### Scenario: Model researcher has decision hook
- **WHEN** `judo-model-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include SubagentStop hook for `format-agent-decision.py`

#### Scenario: Backend researcher has decision hook
- **WHEN** `judo-backend-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include SubagentStop hook for `format-agent-decision.py`

#### Scenario: Frontend researcher has decision hook
- **WHEN** `judo-frontend-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include SubagentStop hook for `format-agent-decision.py`
