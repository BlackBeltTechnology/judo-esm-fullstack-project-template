## ADDED Requirements

### Requirement: Per-agent guard hook architecture
Each researcher agent SHALL have its own dedicated guard hook with hardcoded allowed paths.

#### Scenario: Model researcher guard hook
- **WHEN** the template is generated
- **THEN** `.claude/hooks/judospec/guards/model-researcher-guard.py` SHALL exist
- **THEN** this hook SHALL be registered in `judo-model-researcher` agent frontmatter

#### Scenario: Backend researcher guard hook
- **WHEN** the template is generated
- **THEN** `.claude/hooks/judospec/guards/backend-researcher-guard.py` SHALL exist
- **THEN** this hook SHALL be registered in `judo-backend-researcher` agent frontmatter

#### Scenario: Frontend researcher guard hook
- **WHEN** the template is generated
- **THEN** `.claude/hooks/judospec/guards/frontend-researcher-guard.py` SHALL exist
- **THEN** this hook SHALL be registered in `judo-frontend-researcher` agent frontmatter

### Requirement: PreToolUse hook registration
Each guard hook SHALL be registered as a PreToolUse hook for its specific researcher agent.

#### Scenario: Hook is registered in agent frontmatter
- **WHEN** an agent definition includes the hook
- **THEN** the frontmatter SHALL include:
  ```yaml
  hooks:
    pre_tool_use:
      - path: .claude/hooks/judospec/guards/<agent>-researcher-guard.py
  ```
- **THEN** the hook SHALL be invoked before tool execution for that agent only

### Requirement: Tool input JSON parsing
Each hook SHALL parse the tool use JSON to extract tool name and arguments.

#### Scenario: Parse Write tool input
- **WHEN** the hook receives a Write tool call
- **THEN** it SHALL extract `file_path` from `input.file_path`
- **THEN** it SHALL use the file path for path-based filtering

#### Scenario: Parse Edit tool input
- **WHEN** the hook receives an Edit tool call
- **THEN** it SHALL extract `file_path` from `input.file_path`
- **THEN** it SHALL block the Edit tool (researchers cannot edit)

### Requirement: Edit tool blocking
Each hook SHALL block all Edit tool invocations.

#### Scenario: Edit tool is blocked
- **WHEN** a researcher agent attempts to use the Edit tool
- **THEN** the hook SHALL output a block decision to stderr
- **THEN** the block message SHALL guide: "Document findings instead of modifying source files"
- **THEN** the hook SHALL exit with non-zero status to prevent execution

### Requirement: Relative suffix path matching for Write tool
Each hook SHALL allow Write tool only to its designated research output path using relative suffix matching.

#### Scenario: Model researcher writes to allowed path
- **WHEN** `judo-model-researcher` attempts to Write to any path ending with `research/model.md`
- **THEN** `model-researcher-guard.py` SHALL exit with status 0 (allow)

#### Scenario: Backend researcher writes to allowed path
- **WHEN** `judo-backend-researcher` attempts to Write to any path ending with `research/backend.md`
- **THEN** `backend-researcher-guard.py` SHALL exit with status 0 (allow)

#### Scenario: Frontend researcher writes to allowed path
- **WHEN** `judo-frontend-researcher` attempts to Write to any path ending with `research/frontend.md`
- **THEN** `frontend-researcher-guard.py` SHALL exit with status 0 (allow)

#### Scenario: Researcher writes to disallowed path
- **WHEN** a researcher agent attempts to Write to a path NOT ending with its allowed suffix
- **THEN** the hook SHALL block the tool call
- **THEN** the hook SHALL output a JIT block message explaining the restriction

### Requirement: JIT block messages with domain context
Each hook SHALL provide contextual block messages that guide the agent.

#### Scenario: Model researcher blocked from non-research write
- **WHEN** `judo-model-researcher` attempts to Write to `src/model.js`
- **THEN** the stderr output SHALL contain:
  ```xml
  <hook_response>
    <decision>block</decision>
    <reason>Write blocked: judo-model-researcher can only write to paths ending with research/model.md. Document your findings about model entities, relations, and operations there instead of modifying source files.</reason>
    <allowed_paths>**/research/model.md</allowed_paths>
  </hook_response>
  ```

#### Scenario: Backend researcher blocked from non-research write
- **WHEN** `judo-backend-researcher` attempts to Write to `application/Service.java`
- **THEN** the stderr output SHALL contain:
  ```xml
  <hook_response>
    <decision>block</decision>
    <reason>Write blocked: judo-backend-researcher can only write to paths ending with research/backend.md. Document your findings about interceptors, services, and custom operations there instead of modifying source files.</reason>
    <allowed_paths>**/research/backend.md</allowed_paths>
  </hook_response>
  ```

#### Scenario: Frontend researcher blocked from non-research write
- **WHEN** `judo-frontend-researcher` attempts to Write to `frontend/src/App.tsx`
- **THEN** the stderr output SHALL contain:
  ```xml
  <hook_response>
    <decision>block</decision>
    <reason>Write blocked: judo-frontend-researcher can only write to paths ending with research/frontend.md. Document your findings about components, hooks, and theming there instead of modifying source files.</reason>
    <allowed_paths>**/research/frontend.md</allowed_paths>
  </hook_response>
  ```

### Requirement: Allow pass-through for read-only tools
Each hook SHALL allow execution of read-only tools without interference.

#### Scenario: Read tool is allowed
- **WHEN** a researcher agent attempts to use the Read tool
- **THEN** the hook SHALL exit with status 0 immediately
- **THEN** no output SHALL be written to stderr

#### Scenario: Grep tool is allowed
- **WHEN** a researcher agent attempts to use the Grep tool
- **THEN** the hook SHALL exit with status 0 immediately

#### Scenario: Glob tool is allowed
- **WHEN** a researcher agent attempts to use the Glob tool
- **THEN** the hook SHALL exit with status 0 immediately

#### Scenario: Bash read-only commands allowed
- **WHEN** a researcher agent uses the Bash tool
- **THEN** the hook SHALL extract the first command word from the command string
- **AND** strip any path prefix (e.g., `/usr/bin/python3` → `python3`)
- **AND** check against whitelist: ls, cat, grep, find, head, tail, wc, python3, test, echo, stat, file, diff
- **AND** exit with status 0 (allow) if command is whitelisted

#### Scenario: JUDO CLI commands allowed with model file constraint
- **WHEN** a researcher uses Bash with `java -jar ... judo-cli.jar`
- **THEN** the hook SHALL verify the command references `model/` directory
- **AND** exit with status 0 (allow) if model file constraint is met
- **AND** block if CLI command does not reference model files

#### Scenario: Piped commands with allowed first segment
- **WHEN** a researcher uses Bash with piped commands (e.g., `java ... | jq ...`)
- **THEN** the hook SHALL validate the first pipe segment against the whitelist
- **AND** allow if the first segment is a permitted command

#### Scenario: Bash destructive commands blocked
- **WHEN** a researcher uses Bash with a non-whitelisted command (rm, mv, git, chmod, etc.)
- **THEN** the hook SHALL block with a message listing allowed commands and CLI pattern

#### Scenario: Guard hook registered for Bash and Write tools
- **WHEN** the agent frontmatter is generated
- **THEN** the PreToolUse matcher SHALL be `"Bash|Write"` (not just `Write`)
- **AND** the hook SHALL fire for both Bash and Write tool calls

### Requirement: Minimal performance overhead
Each hook SHALL minimize latency by using efficient filtering.

#### Scenario: Quick exit for read-only tools
- **WHEN** the tool name is in the allowed list (Read, Grep, Glob)
- **THEN** the hook SHALL exit immediately without parsing input

#### Scenario: Path check only for write tools
- **WHEN** the tool name is Write
- **THEN** the hook SHALL parse input and check path suffix
- **THEN** the hook SHALL exit quickly if path suffix matches
