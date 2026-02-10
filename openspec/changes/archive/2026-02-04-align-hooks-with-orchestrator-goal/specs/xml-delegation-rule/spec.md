## ADDED Requirements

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
