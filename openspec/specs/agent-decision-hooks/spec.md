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
- **THEN** the hook SHALL output to **stdout** (not stderr):
  ```xml
  <agent_result>
    <agent>judo-frontend-researcher</agent>
    <status>complete</status>
    <artifacts>
      <artifact>research/frontend.md</artifact>
    </artifacts>
    <reason>Frontend research complete</reason>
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

### Requirement: Research completion signal
The hook SHALL signal completion without delegation since command handles aggregation.

#### Scenario: Domain researcher completes
- **WHEN** a domain researcher (model/backend/frontend) completes
- **THEN** the `<reason>` element SHALL describe what was researched
- **THEN** no `<delegate_to>` element SHALL be included (command handles next steps)

### Requirement: Research summarizer hook registration
The hook SHALL recognize and format output for the `judo-research-summarizer` agent.

#### Scenario: Research summarizer recognized
- **WHEN** the `judo-research-summarizer` agent completes
- **THEN** the hook SHALL output XML with `<agent>judo-research-summarizer</agent>`
- **THEN** the `<artifacts>` element SHALL list `research.md` (the aggregated file)

#### Scenario: AGENT_ARTIFACTS map includes summarizer
- **WHEN** the hook determines artifacts for an agent
- **THEN** the AGENT_ARTIFACTS mapping SHALL include:
  ```python
  "judo-research-summarizer": "research.md"
  ```
