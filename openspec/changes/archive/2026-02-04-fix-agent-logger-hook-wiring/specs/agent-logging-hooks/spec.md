## ADDED Requirements

### Requirement: Hook registration location in frontmatter
PostToolUse hooks SHALL be registered in the YAML frontmatter of agent `.md` files, not in `settings.json`.

#### Scenario: Agent frontmatter contains hooks section
- **WHEN** an agent needs to log tool uses
- **THEN** the agent's `.md` file SHALL include a `hooks:` section in its YAML frontmatter
- **THEN** the `PostToolUse` hook SHALL be registered within that section

#### Scenario: Hook command uses project-relative path
- **WHEN** the hook is registered in frontmatter
- **THEN** the command SHALL use `$CLAUDE_PROJECT_DIR` environment variable
- **THEN** the format SHALL be: `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/logging/agent-logger.py"`

#### Scenario: Matcher pattern for comprehensive logging
- **WHEN** logging all tool uses for an agent
- **THEN** the `matcher` SHALL be set to `"*"` to capture all tool invocations

### Requirement: Researcher agents get logging hooks
The three researcher agents (model, backend, frontend) SHALL have PostToolUse logging registered.

#### Scenario: Model researcher has logging
- **WHEN** `judo-model-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include PostToolUse hook for `agent-logger.py`

#### Scenario: Backend researcher has logging
- **WHEN** `judo-backend-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include PostToolUse hook for `agent-logger.py`

#### Scenario: Frontend researcher has logging
- **WHEN** `judo-frontend-researcher.md.hbs` is generated
- **THEN** its frontmatter SHALL include PostToolUse hook for `agent-logger.py`
