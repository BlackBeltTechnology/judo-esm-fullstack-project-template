## 1. Add PostToolUse Logging Hook to Researchers

- [x] 1.1 Add `PostToolUse` hook section to `judo-model-researcher.md.hbs` frontmatter with matcher `"*"` and command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/logging/agent-logger.py"`
- [x] 1.2 Add `PostToolUse` hook section to `judo-backend-researcher.md.hbs` frontmatter with matcher `"*"` and command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/logging/agent-logger.py"`
- [x] 1.3 Add `PostToolUse` hook section to `judo-frontend-researcher.md.hbs` frontmatter with matcher `"*"` and command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/logging/agent-logger.py"`

## 2. Add SubagentStop Decision Hook to Researchers

- [x] 2.1 Add `SubagentStop` hook section to `judo-model-researcher.md.hbs` frontmatter with command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"`
- [x] 2.2 Add `SubagentStop` hook section to `judo-backend-researcher.md.hbs` frontmatter with command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"`
- [x] 2.3 Add `SubagentStop` hook section to `judo-frontend-researcher.md.hbs` frontmatter with command `python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"`

## 3. Verification

- [x] 3.1 Build the template project with `mvn clean install` to verify templates generate correctly
- [x] 3.2 Verify generated agent files have all three hook types (PreToolUse, PostToolUse, SubagentStop) in frontmatter
