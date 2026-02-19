## MODIFIED Requirements

### Requirement: Session file discovery
The hook SHALL discover the first user message from Claude Code's session storage.

#### Scenario: Find session from Claude Code storage
- **WHEN** the hook needs to determine the log filename
- **THEN** it SHALL look for session files in `~/.claude/projects/<mangled-project-path>/`
- **THEN** the mangled path converts `/path/to/project` to `-path-to-project`
- **THEN** session files matching `*.jsonl` pattern SHALL be discovered (not limited to `chat_*.jsonl`)

#### Scenario: Session file glob pattern
- **WHEN** the hook searches for session files
- **THEN** it SHALL use glob pattern `*.jsonl` instead of `chat_*.jsonl`
- **THEN** this ensures compatibility with Claude Code's evolving session file naming conventions
- **THEN** the most recently modified matching file SHALL be selected
