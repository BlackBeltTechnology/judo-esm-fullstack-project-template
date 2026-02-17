## MODIFIED Requirements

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
- **THEN** orchestrators SHALL be able to capture and parse this XML from stdout

## ADDED Requirements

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
