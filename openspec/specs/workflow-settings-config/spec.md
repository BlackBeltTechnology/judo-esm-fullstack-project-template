# workflow-settings-config Specification

## Purpose

Defines the structure and behavior of `.claude/settings.json` for workflow control, agent management, logging configuration, and integration settings in generated JUDO projects.

## Requirements

### Requirement: Settings file location
The settings file SHALL be located at `.claude/settings.json` in the project root.

#### Scenario: Settings file exists
- **WHEN** the project contains `.claude/settings.json`
- **THEN** hooks and commands SHALL read configuration from this file

#### Scenario: Settings file does not exist
- **WHEN** the project does not contain `.claude/settings.json`
- **THEN** all settings SHALL use default values
- **THEN** no error SHALL be raised

### Requirement: Workflow section
The settings file SHALL include a `workflow` section controlling execution behavior.

#### Scenario: Complete workflow section
- **WHEN** the settings file contains:
  ```json
  {
    "workflow": {
      "supervision_level": 1,
      "max_iterations": 20,
      "stop_on_critical_error": true
    }
  }
  ```
- **THEN** all workflow settings SHALL be applied

#### Scenario: Supervision level 0 - Auto
- **WHEN** `workflow.supervision_level` is `0`
- **THEN** the workflow SHALL NOT pause
- **THEN** all delegations SHALL proceed automatically

#### Scenario: Supervision level 1 - Errors Only
- **WHEN** `workflow.supervision_level` is `1`
- **THEN** the workflow SHALL pause only on critical errors
- **THEN** normal completions SHALL proceed automatically

#### Scenario: Supervision level 2 - Phase Boundaries
- **WHEN** `workflow.supervision_level` is `2`
- **THEN** the workflow SHALL pause at phase boundaries
- **THEN** within-phase delegations SHALL proceed automatically

#### Scenario: Supervision level 3 - Debug
- **WHEN** `workflow.supervision_level` is `3`
- **THEN** the workflow SHALL pause after every agent completion

#### Scenario: Max iterations safety
- **WHEN** `workflow.max_iterations` is reached
- **THEN** the workflow SHALL pause and warn the user
- **THEN** this prevents infinite loops

#### Scenario: Stop on critical error
- **WHEN** `workflow.stop_on_critical_error` is `true`
- **WHEN** a non-retryable error occurs
- **THEN** the workflow SHALL pause for user intervention

### Requirement: Agents section
The settings file SHALL include an `agents` section for resource control.

#### Scenario: Agent timeout
- **WHEN** `agents.default_timeout` is set (e.g., `300` seconds)
- **THEN** agents SHALL be terminated if they exceed this duration

#### Scenario: Max concurrent agents
- **WHEN** `agents.max_concurrent` is set (e.g., `3`)
- **THEN** no more than this many agents SHALL run in parallel
- **THEN** additional agents SHALL queue until a slot is available

### Requirement: Logging section
The settings file SHALL include a `logging` section (moved from state.md).

#### Scenario: Log level
- **WHEN** `logging.level` is set to `"debug"`, `"info"`, `"warn"`, or `"error"`
- **THEN** hooks SHALL filter log output accordingly

#### Scenario: Log directory
- **WHEN** `logging.directory` is set (e.g., `"judospec/.logs"`)
- **THEN** PostToolUse hooks SHALL write logs to this directory

#### Scenario: Logging defaults
- **WHEN** logging section is missing
- **THEN** `level` SHALL default to `"info"`
- **THEN** `directory` SHALL default to `"judospec/.logs"`

### Requirement: Per-session log files
Log files SHALL use session ID for per-session isolation.

#### Scenario: Log file naming
- **WHEN** an agent logs activity
- **THEN** the log file SHALL be named `<agent-name>-<session-id>.log`
- **THEN** example: `judospec/.logs/judo-model-researcher-abc123.log`

#### Scenario: Session ID passed via command-line
- **WHEN** PostToolUse hooks are configured
- **THEN** session ID SHALL be passed via `--session-id ${CLAUDE_SESSION_ID}`
- **THEN** example configuration:
  ```yaml
  PostToolUse:
    - matcher: "*"
      hooks:
        - type: command
          command: "python3 .claude/hooks/logging/agent-logger.py --session-id ${CLAUDE_SESSION_ID}"
  ```

### Requirement: Integration section
The settings file SHALL include an `integration` section for external tool behavior.

#### Scenario: Auto commit enabled
- **WHEN** `integration.version_control.auto_commit` is `true`
- **THEN** completed work SHALL be automatically committed
- **THEN** this prevents work loss

#### Scenario: Auto commit disabled
- **WHEN** `integration.version_control.auto_commit` is `false`
- **THEN** commits SHALL require manual user action

### Requirement: SubagentStop hook pattern
Commands SHALL use `SubagentStop` hooks to handle subagent completions.

#### Scenario: Hook receives agent_type
- **WHEN** a subagent completes
- **THEN** the `SubagentStop` hook SHALL receive JSON via stdin
- **THEN** the JSON SHALL include `agent_type` identifying the agent

#### Scenario: Hook reads settings
- **WHEN** a `SubagentStop` hook executes
- **THEN** it SHALL read `.claude/settings.json`
- **THEN** it SHALL apply `workflow.supervision_level` to determine delegation

### Requirement: XML output format
The SubagentStop hook SHALL output `<agent_result>` XML to stderr.

#### Scenario: Basic XML structure
- **WHEN** a subagent completes
- **THEN** the hook SHALL output XML to stderr with structure:
  ```xml
  <agent_result>
    <agent>{agent_type}</agent>
    <status>complete|error|blocked</status>
    <delegate_to>{next-agent-or-user}</delegate_to>
    <reason>{explanation}</reason>
  </agent_result>
  ```

### Requirement: Documentation in xml-rules.md
The settings and hook behavior SHALL be documented in xml-rules.md.

#### Scenario: xml-rules.md content
- **WHEN** the template is generated
- **THEN** `xml-rules.md` SHALL document:
  - Complete settings.json schema with all sections
  - Supervision level behaviors (0-3)
  - SubagentStop hook pattern with `agent_type`
  - XML schema for `<agent_result>`
  - Session ID passing pattern with `${CLAUDE_SESSION_ID}`
  - Per-session log file naming convention
