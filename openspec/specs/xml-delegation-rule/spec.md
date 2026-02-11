## ADDED Requirements

### Requirement: Rule file location and format
The XML delegation protocol SHALL be defined in a rule file that can be embedded by any skill or agent.

#### Scenario: Rule file exists at standard location
- **WHEN** the template is generated
- **THEN** `.claude/rules/xml-rule.md` SHALL exist
- **THEN** the file SHALL be embeddable via `@.claude/rules/xml-rule.md` syntax

### Requirement: agent_result XML format
The rule SHALL define the canonical `<agent_result>` XML format for agent-to-orchestrator communication.

#### Scenario: Complete agent result structure
- **WHEN** an agent completes execution
- **THEN** the XML output SHALL follow this structure:
  ```xml
  <agent_result>
    <agent>agent-name</agent>
    <status>complete|blocked|error</status>
    <artifacts>
      <artifact>path/to/file</artifact>
    </artifacts>
    <reason>explanation</reason>
    <delegate_to>next-agent-hint</delegate_to>
    <error_context>error details if status=error</error_context>
  </agent_result>
  ```

### Requirement: Status codes
The rule SHALL document the valid status codes and their meanings.

#### Scenario: Complete status
- **WHEN** an agent finishes its task successfully
- **THEN** the `<status>` element SHALL contain `complete`
- **THEN** the `<artifacts>` element SHALL list files produced

#### Scenario: Blocked status
- **WHEN** an agent is blocked by a guard hook or permission issue
- **THEN** the `<status>` element SHALL contain `blocked`
- **THEN** the `<reason>` element SHALL explain what blocked the agent
- **THEN** the `<delegate_to>` element MAY suggest an alternative agent

#### Scenario: Error status
- **WHEN** an agent encounters an error (timeout, crash, validation failure)
- **THEN** the `<status>` element SHALL contain `error`
- **THEN** the `<error_context>` element SHALL contain error details
- **THEN** the `<delegate_to>` element MAY indicate the same agent for retry

### Requirement: Delegation protocol
The rule SHALL document how orchestrators use `delegate_to` for routing.

#### Scenario: Orchestrator reads delegate_to
- **WHEN** an orchestrator receives an `<agent_result>` with `delegate_to`
- **THEN** the orchestrator MAY spawn the suggested agent
- **THEN** the orchestrator MAY print the error and retry the same agent
- **THEN** the `delegate_to` is a hint, not a command—orchestrator decides

#### Scenario: Auto-retry on error
- **WHEN** a researcher agent returns `status=error` with `delegate_to` pointing to itself
- **THEN** the orchestrator MAY automatically retry the researcher
- **THEN** the orchestrator SHALL print the error for user visibility

### Requirement: Artifacts list format
The rule SHALL document how artifacts are listed.

#### Scenario: Single artifact
- **WHEN** an agent produces one file
- **THEN** the `<artifacts>` element SHALL contain one `<artifact>` child
- **THEN** the path SHALL be relative to the project root

#### Scenario: Multiple artifacts
- **WHEN** an agent produces multiple files
- **THEN** the `<artifacts>` element SHALL contain multiple `<artifact>` children

#### Scenario: No artifacts
- **WHEN** an agent produces no files (e.g., blocked before writing)
- **THEN** the `<artifacts>` element SHALL be empty or omitted

### Requirement: Rule embedding
Skills and agents that need the delegation protocol SHALL embed the rule.

#### Scenario: Skill embeds rule
- **WHEN** a skill needs to parse agent results
- **THEN** the SKILL.md SHALL include `@.claude/rules/xml-rule.md`
- **THEN** Claude SHALL have the protocol documentation in context

#### Scenario: Agent embeds rule
- **WHEN** an agent needs to produce agent results
- **THEN** the agent definition SHALL include `@.claude/rules/xml-rule.md`
- **THEN** Claude SHALL know the expected output format

### Requirement: Agent XML output responsibility
The rule SHALL clarify that agents MUST output `<agent_result>` XML themselves; hooks are supplementary.

#### Scenario: Agent outputs XML on completion
- **WHEN** an agent completes its task
- **THEN** the agent itself SHALL output the `<agent_result>` XML block
- **THEN** the agent SHALL NOT rely solely on the SubagentStop hook to produce this output
- **THEN** the hook output is a backup/supplement, not the primary signal

#### Scenario: Rule documents agent responsibility
- **WHEN** the xml-rule.md file is generated
- **THEN** it SHALL include a section titled "Agent Responsibility"
- **THEN** this section SHALL state: "Agents MUST output `<agent_result>` XML themselves upon completion. The SubagentStop hook provides a backup signal, but agents should not depend on it."

### Requirement: Output stream specification
The rule SHALL specify that XML output goes to stdout for orchestrator parsing.

#### Scenario: stdout output requirement documented
- **WHEN** the xml-rule.md file describes the protocol
- **THEN** it SHALL specify that `<agent_result>` output goes to stdout
- **THEN** it SHALL explain that stderr is reserved for errors/warnings
- **THEN** it SHALL note that orchestrators capture stdout from subagent execution
