## ADDED Requirements

### Requirement: SubagentStop hook registration
The `format-agent-decision.py` hook SHALL be registered as a SubagentStop hook for JUDOSPEC agents.

#### Scenario: Hook is registered correctly
- **WHEN** a JUDOSPEC agent completes execution
- **THEN** the `format-agent-decision.py` hook SHALL be invoked
- **THEN** the hook SHALL receive agent name and completion status as input

### Requirement: XML output format for orchestrator
The hook SHALL format agent completion as XML for orchestrator parsing.

#### Scenario: Agent completion formatted as XML
- **WHEN** a researcher agent completes successfully
- **THEN** the hook SHALL output to stderr:
  ```xml
  <agent_result>
    <agent>judo-frontend-researcher</agent>
    <status>complete</status>
    <artifacts>
      <artifact>research/frontend.md</artifact>
    </artifacts>
    <delegate_to>judo-domain-researcher</delegate_to>
    <reason>Frontend research complete, aggregate findings</reason>
  </agent_result>
  ```

### Requirement: Status codes
The hook SHALL report meaningful status codes.

#### Scenario: Complete status
- **WHEN** an agent finishes its task successfully
- **THEN** the `<status>` element SHALL contain `complete`

#### Scenario: Blocked status
- **WHEN** an agent is blocked by a guard hook
- **THEN** the `<status>` element SHALL contain `blocked`
- **THEN** the `<reason>` element SHALL explain what blocked the agent

#### Scenario: Error status
- **WHEN** an agent encounters an error
- **THEN** the `<status>` element SHALL contain `error`
- **THEN** the `<reason>` element SHALL contain the error message

### Requirement: Artifact tracking
The hook SHALL list artifacts produced by the agent.

#### Scenario: Single artifact produced
- **WHEN** a domain researcher completes
- **THEN** the `<artifacts>` element SHALL list the research file produced

#### Scenario: Multiple artifacts produced
- **WHEN** an agent produces multiple files
- **THEN** the `<artifacts>` element SHALL contain multiple `<artifact>` child elements

### Requirement: Delegation suggestion
The hook SHALL suggest next researcher when appropriate.

#### Scenario: Domain researcher suggests coordinator
- **WHEN** a domain researcher (model/backend/frontend) completes
- **THEN** the `<delegate_to>` element SHALL suggest `judo-domain-researcher`

#### Scenario: Coordinator completes research phase
- **WHEN** the `judo-domain-researcher` completes aggregation
- **THEN** the `<delegate_to>` element SHALL be empty or omitted
- **THEN** the `<reason>` element SHALL indicate research phase is complete
