## 1. XML Delegation Rule

- [x] 1.1 Create `.claude/rules/xml-rule.md.hbs` with XML `<agent_result>` format specification
- [x] 1.2 Document `delegate_to` element for orchestrator routing
- [x] 1.3 Document status codes: `complete`, `blocked`, `error`
- [x] 1.4 Document artifacts list format
- [x] 1.5 Include examples for researcher agent completion

## 2. Research Skill

- [x] 2.1 Create `.claude/skills/judospec-research/SKILL.md.hbs` with frontmatter:
  - `description`: Research JUDO codebase for spec-driven development
  - `argument-hint`: `[topic]`
  - `disable-model-invocation: true`
  - `user-invocable: true`
- [x] 2.2 Embed `@.claude/rules/xml-rule.md` in SKILL.md for delegation protocol
- [x] 2.3 Implement flag parsing in SKILL.md instructions (`--global`, `--new-change`, `--change <id>`)
- [x] 2.4 Implement state.md reading to get current active change
- [x] 2.5 Implement destination resolution (flag → state → prompt)
- [x] 2.6 Implement user prompt when no active change and no flag (offer "Create new change" or "Global research")
- [x] 2.7 Implement project content detection (model files, backend customizations, frontend customizations)
- [x] 2.8 Implement empty project handling (prompt user for functional spec path)
- [x] 2.9 Implement conditional researcher spawning (only spawn for domains with content)
- [x] 2.10 Implement parallel spawning of applicable researchers using Task tool
- [x] 2.11 Implement wait-for-all logic before aggregation
- [x] 2.12 Implement skill-level aggregation (create research.md with links to domain files)
- [x] 2.13 Implement append mode prompt for existing research (append, merge, or replace)
- [x] 2.14 Add topic argument handling (prompt if missing)
- [x] 2.15 Add state tracking integration (update state.md with destination and progress)

## 3. Research Script

- [x] 3.1 Create `.claude/skills/judospec-research/script.py.hbs` with argument parsing:
  - `--global` for global research output
  - `--change-id <id>` for existing change
  - `--new-change` for auto-generated change ID (human-readable slug from topic)
  - `--topic <topic>` for research topic
- [x] 3.2 Implement directory creation (`judospec/research/` or `judospec/changes/<id>/research/`)
- [x] 3.3 Implement research.md scaffold generation with section headers
- [x] 3.4 Implement domain file scaffolds (`research/model.md`, `research/backend.md`, `research/frontend.md`)
- [x] 3.5 Add error handling for existing directories (respect append mode)

## 4. Researcher Agents

- [x] 4.1 Create `.claude/agents/judo-model-researcher.md.hbs` with:
  - `model: sonnet`
  - `skills: [judo-model-docs, judo-model-cli-readonly]`
  - `disallowedTools: [Edit]`
  - `hooks.pre_tool_use` referencing `model-researcher-guard.py`
  - Embed `@.claude/rules/xml-rule.md`
- [x] 4.2 Create `.claude/agents/judo-backend-researcher.md.hbs` with:
  - `model: sonnet`
  - `skills: [judo-backend-docs, judo-model-cli-readonly]`
  - `disallowedTools: [Edit]`
  - `hooks.pre_tool_use` referencing `backend-researcher-guard.py`
  - Embed `@.claude/rules/xml-rule.md`
- [x] 4.3 Create `.claude/agents/judo-frontend-researcher.md.hbs` with:
  - `model: sonnet`
  - `skills: [judo-frontend-docs, judo-model-cli-readonly]`
  - `disallowedTools: [Edit]`
  - `hooks.pre_tool_use` referencing `frontend-researcher-guard.py`
  - Embed `@.claude/rules/xml-rule.md`
- [x] 4.4 Verify each agent outputs to correct file path (`research/model.md`, `research/backend.md`, `research/frontend.md`)

## 5. Per-Agent Guard Hooks

- [x] 5.1 Create `.claude/hooks/guards/model-researcher-guard.py.hbs` PreToolUse hook:
  - Allow Read, Grep, Glob immediately (exit 0)
  - Block Edit always with guidance message
  - Allow Write only if path ends with `research/model.md` (relative suffix match)
  - Block other Write paths with JIT message explaining allowed path
- [x] 5.2 Create `.claude/hooks/guards/backend-researcher-guard.py.hbs` PreToolUse hook:
  - Same pattern as model, allow Write only to `research/backend.md`
- [x] 5.3 Create `.claude/hooks/guards/frontend-researcher-guard.py.hbs` PreToolUse hook:
  - Same pattern as model, allow Write only to `research/frontend.md`
- [x] 5.4 Verify hooks use proper Python shebang and exit codes
- [x] 5.5 Test guard hooks block Write to disallowed paths with contextual message
- [x] 5.6 Test guard hooks allow Write to allowed research paths

## 6. Shared Hooks

### 6.1 Agent Logger Hook (PostToolUse)

- [x] 6.1.1 Create `.claude/hooks/logging/agent-logger.py.hbs` PostToolUse hook
- [x] 6.1.2 Implement session file discovery from `~/.claude/projects/<mangled-path>/chat_*.jsonl`
- [x] 6.1.3 Generate log filename: `session-<first-message-slugified>.md` (max 50 chars, lowercase, hyphens)
- [x] 6.1.4 Implement fallback to `session-unknown-<timestamp>.md` if session not found
- [x] 6.1.5 Write logs to `.claude/logs/<computed-filename>`
- [x] 6.1.6 Implement markdown log format with session header:
  ```
  ================================================================================
  SESSION: <session-uuid>
  AGENT: <agent-name>
  STARTED: <ISO-8601-timestamp>
  ================================================================================
  PROMPT:
  <first user message>
  --------------------------------------------------------------------------------
  ```
- [x] 6.1.7 Implement tool call entry format:
  ```
  [<ISO-8601-timestamp>] TOOL: <tool-name>
  INPUT: <tool-arguments>
  OUTPUT:
  <tool-result>
  --------------------------------------------------------------------------------
  ```
- [x] 6.1.8 Implement session footer on Stop event:
  ```
  ================================================================================
  SESSION: <session-uuid>
  ENDED: <ISO-8601-timestamp>
  STATUS: <complete|error|interrupted>
  ================================================================================
  ```
- [x] 6.1.9 Truncate OUTPUT over 2000 chars with `... [truncated, 2000/N chars shown]`
- [x] 6.1.10 Truncate INPUT over 500 chars with `... [truncated]`
- [x] 6.1.11 Implement silent failure (exit 0 even on error, log to stderr)

### 6.2 Filename Caching in state.md

- [x] 6.2.1 On first invocation, write log filename to `judospec/state.md` under `## Active Log Sessions`
- [x] 6.2.2 Use markdown table format: `| <session-uuid> | <log-filename> | <first-message-preview> |`
- [x] 6.2.3 Truncate first-message-preview to 30 characters
- [x] 6.2.4 On subsequent invocations, look up cached filename by session UUID
- [x] 6.2.5 Support multiple parallel sessions (each with own entry keyed by UUID)
- [x] 6.2.6 Support session resumption (read existing filename, append to existing log)
- [x] 6.2.7 Implement cleanup of stale entries older than 7 days (keep log files, remove state entries)

### 6.3 Command Summary Hook (Stop event)

- [x] 6.3.1 Create `.claude/hooks/summary/command-summary.py.hbs` Stop hook
- [x] 6.3.2 Implement base summary format:
  ```
  ============================================================
  JudoSpec Command Summary
  ============================================================

  What happened:
    <command-specific message>
    <output file locations>

  Files changed:
    + <newly_created_file>
    ~ <modified_file>
    - <deleted_file>

  Logs:
    <log-file-path>

  Current state:
    Phase: <phase-name>
    Change: <change-id>

  Next steps:
    <phase-aware guidance>

  Completed at <ISO-8601-timestamp>
  ============================================================
  ```
- [x] 6.3.3 Implement file change tracking with notation: `+` (created), `~` (modified), `-` (deleted)

### 6.4 Phase-Aware Next Step Guidance

- [x] 6.4.1 Implement research command next steps:
  ```
  Next steps:
    1. Read: judospec/changes/<id>/research.md
    2. Decision: Are you satisfied with the research?
       → Yes: Run /judospec:proposal to create a frozen proposal
       → No:  Run /judospec:research '<missing topic>' to explore more
  ```
- [x] 6.4.2 Implement proposal command next steps:
  ```
  Next steps:
    1. Read: judospec/changes/<id>/proposal.md
    2. Decision: Is the proposal acceptable?
       → Yes: Run /judospec:apply to execute the tasks
       → No:  Run /judospec:research, then /judospec:proposal again
  ```
- [x] 6.4.3 Implement apply command next steps:
  ```
  Next steps:
    1. Read: judospec/changes/<id>/verification.md
    2. Decision: Did verification pass?
       → Yes: Run /judospec:archive to complete the change
       → No:  Wait for backpropagation or fix manually
  ```
- [x] 6.4.4 Implement archive command next steps with git guidance:
  ```
  Files to stage:
    model/<affected-model>.model
    docs/JUDO-SPEC.md

  Recommended commands:
    git add <files>
    git commit -m "<ticket-id> <change-description>"

  Next steps:
    Change complete! You can now:
    → Start a new change with /judospec:research '<new topic>'
    → Check status with /judospec:status
  ```

### 6.5 Status Command Lifecycle Guidance

- [x] 6.5.1 Implement phase-specific status messages:
  | Phase | Message |
  |-------|---------|
  | idle | "No active change. Run /judospec:research '<topic>' to start." |
  | research | "Read research.md, then run /judospec:proposal" |
  | proposal | "Read proposal.md, then run /judospec:apply" |
  | apply | "Wait for execution or check verification.md" |
  | verified | "Run /judospec:archive to complete the change" |

### 6.6 Error Recovery Guidance

- [x] 6.6.1 Implement non-retryable error guidance:
  ```
  ⚠️ Error: <error-description>

  Recovery steps:
    1. Read: judospec/state.md for error details
    2. Fix the issue manually
    3. Run /judospec:apply to continue
  ```
- [x] 6.6.2 Implement build failure guidance:
  ```
  ⚠️ Build failed

  Recovery steps:
    1. Check build output above for errors
    2. Wait for backpropagation (system will attempt fix)
    3. Or fix manually and run /judospec:apply again
  ```
- [x] 6.6.3 Implement verification gap guidance:
  ```
  ⚠️ Verification found gaps

  What happens next:
    System will attempt to fix gaps and re-run verification.
    If issues persist, manual intervention may be needed.
  ```

### 6.7 User Question Formatting

- [x] 6.7.1 Implement multiple choice question format:
  ```
  Question 1 of N: <question-title>
  ══════════════════════════════════════════
  <context if needed>

  Options:
    [1] <option-1-description>
    [2] <option-2-description>
    [3] Need more research

  Your choice: _
  ```
- [x] 6.7.2 Implement "Need more research" escape: guidance to run `/judospec:research '<relevant topic>'`

### 6.8 Agent Decision Hook (SubagentStop)

- [x] 6.8.1 Create `.claude/hooks/decisions/format-agent-decision.py.hbs` SubagentStop hook
- [x] 6.8.2 Output XML `<agent_result>` format to stderr
- [x] 6.8.3 Implement convention-based artifact mapping:
  - `judo-model-researcher` → `research/model.md`
  - `judo-backend-researcher` → `research/backend.md`
  - `judo-frontend-researcher` → `research/frontend.md`
- [x] 6.8.4 Include `delegate_to` and error details on failure for auto-retry

## 7. State Template

- [x] 7.1 Create `judospec/state.md.hbs` initial state template with phase tracking structure
- [x] 7.2 Define state fields: current change ID, phase, status, progress, decisions, validation errors
- [x] 7.3 Add `## Active Log Sessions` section with markdown table structure:
  ```
  ## Active Log Sessions

  | Session UUID | Log File | First Message | Started |
  |--------------|----------|---------------|---------|
  ```
- [x] 7.4 Document session entry lifecycle (created on first tool use, cleaned after 7 days)

## 8. Template Registry

- [x] 8.1 Register XML rule template in `fullstack-project.yaml`
- [x] 8.2 Register skill templates (SKILL.md, script.py) in `fullstack-project.yaml`
- [x] 8.3 Register agent templates in `fullstack-project.yaml`
- [x] 8.4 Register per-agent guard hook templates in `fullstack-project.yaml`
- [x] 8.5 Register shared hook templates in `fullstack-project.yaml`:
  - `agent-logger.py.hbs` (PostToolUse)
  - `command-summary.py.hbs` (Stop event)
  - `format-agent-decision.py.hbs` (SubagentStop)
- [x] 8.6 Register state template in `fullstack-project.yaml`

## 9. Build and Verification

### 9.1 Build

- [x] 9.1.1 Run `mvn clean install` to build the template
- [x] 9.1.2 Verify generated files exist in consumer project after regeneration

### 9.2 Research Command Tests

- [x] 9.2.1 Test `/judospec:research --global <topic>` (should output to `judospec/research/`)
- [x] 9.2.2 Test `/judospec:research --new-change <topic>` (should create change with slug ID and output there)
- [x] 9.2.3 Test `/judospec:research --change <id> <topic>` (should output to existing change)
- [x] 9.2.4 Test `/judospec:research` with active change in state.md (should use that change)
- [x] 9.2.5 Test `/judospec:research` with no active change and no flag (should prompt user)
- [x] 9.2.6 Test with empty project (should prompt for functional spec path)
- [x] 9.2.7 Test with partial content (should spawn only applicable researchers)
- [x] 9.2.8 Test append mode prompt on existing research (should offer append, merge, replace)
- [x] 9.2.9 Test researcher failure handling (should return XML with delegate_to and error for auto-retry)

### 9.3 Logging Tests

- [x] 9.3.1 Verify log files created in `.claude/logs/` with `.md` extension
- [x] 9.3.2 Verify log filename derived from first user message (slugified, max 50 chars)
- [x] 9.3.3 Verify markdown log format with session header (SESSION, AGENT, STARTED, PROMPT)
- [x] 9.3.4 Verify tool call entries with timestamp, TOOL, INPUT, OUTPUT
- [x] 9.3.5 Verify session footer on completion (ENDED, STATUS)
- [x] 9.3.6 Verify OUTPUT truncation at 2000 chars with indicator
- [x] 9.3.7 Verify INPUT truncation at 500 chars with indicator
- [x] 9.3.8 Verify silent failure (hook errors don't block agent)

### 9.4 Session State Tests

- [x] 9.4.1 Verify session entry created in `judospec/state.md` under `## Active Log Sessions`
- [x] 9.4.2 Verify markdown table format with UUID, filename, preview, timestamp
- [x] 9.4.3 Test multiple parallel sessions (each gets own entry and log file)
- [x] 9.4.4 Test session resumption (reopened session appends to existing log)
- [x] 9.4.5 Test stale entry cleanup (entries older than 7 days removed, logs preserved)

### 9.5 Command Summary Tests

- [x] 9.5.1 Verify command summary displayed on Stop event with standard format
- [x] 9.5.2 Verify file change notation: `+` created, `~` modified, `-` deleted
- [x] 9.5.3 Verify Logs section shows path to session log file

### 9.6 Next Step Guidance Tests

- [x] 9.6.1 Test research completion shows decision tree (satisfied? → proposal / research more)
- [x] 9.6.2 Test proposal completion shows decision tree (acceptable? → apply / go back)
- [x] 9.6.3 Test apply completion shows decision tree (passed? → archive / wait/fix)
- [x] 9.6.4 Test archive completion shows git commands and next options
- [x] 9.6.5 Test `/judospec:status` shows phase-specific next step message

### 9.7 Error Guidance Tests

- [x] 9.7.1 Test non-retryable error shows recovery steps (read state.md, fix, re-run)
- [x] 9.7.2 Test build failure shows recovery steps (check output, backprop, manual fix)
- [x] 9.7.3 Test verification gaps shows what happens next

### 9.8 User Question Tests

- [x] 9.8.1 Test question format with title, options, "Need more research" escape
- [x] 9.8.2 Test "Need more research" option guides to `/judospec:research`
