## ADDED Requirements

### Requirement: PreToolUse hook registration
The `researcher-guard.py` hook SHALL be registered as a PreToolUse hook for researcher agents.

#### Scenario: Hook is registered correctly
- **WHEN** a researcher agent makes a tool call
- **THEN** the `researcher-guard.py` hook SHALL be invoked before tool execution
- **THEN** the hook SHALL receive tool name and arguments as input

### Requirement: Edit tool blocking
The hook SHALL block Edit tool invocations for researcher agents.

#### Scenario: Edit tool is blocked
- **WHEN** a researcher agent attempts to use the Edit tool
- **THEN** the hook SHALL output a block decision to stderr
- **THEN** the hook SHALL exit with non-zero status to prevent execution

### Requirement: Block decision XML format
The hook SHALL output structured XML when blocking a tool call.

#### Scenario: Block decision includes delegation hint
- **WHEN** the hook blocks an Edit tool call
- **THEN** the stderr output SHALL contain XML in format:
  ```xml
  <hook_response>
    <decision>block</decision>
    <reason>Edit not allowed for researcher - document findings instead</reason>
    <delegate_to>judo-domain-researcher</delegate_to>
  </hook_response>
  ```
- **THEN** the `delegate_to` field SHALL suggest another researcher, NOT an architect or designer

### Requirement: Allow pass-through for permitted tools
The hook SHALL allow execution of non-Edit tools without interference.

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

### Requirement: Minimal performance overhead
The hook SHALL minimize latency by using simple pattern matching.

#### Scenario: Quick exit for allowed tools
- **WHEN** the tool name is not in the blocked list
- **THEN** the hook SHALL exit immediately without complex processing
