## ADDED Requirements

### Requirement: Agent definition
The `judo-research-summarizer` agent SHALL be created to aggregate domain research files into a unified summary.

#### Scenario: Agent file location
- **WHEN** the template is generated
- **THEN** `.claude/agents/judo-research-summarizer.md` SHALL exist

#### Scenario: Agent frontmatter
- **WHEN** the agent file is loaded
- **THEN** frontmatter SHALL include:
  - `name: judo-research-summarizer`
  - `description: Aggregates domain research files (model, backend, frontend) into a unified research.md summary`
  - `tools: Read, Write, Glob`
  - `model: sonnet`
  - `disallowedTools: [Edit, Task]`
- **THEN** the agent SHALL be able to read domain files but NOT spawn subagents

### Requirement: Hook configuration
The agent SHALL have appropriate hooks for logging and decision capture.

#### Scenario: PostToolUse logging hook
- **WHEN** the agent makes a tool call
- **THEN** the `agent-logger.py` hook SHALL be invoked
- **THEN** tool usage SHALL be logged to `.claude/logs/`

#### Scenario: SubagentStop decision hook
- **WHEN** the agent completes execution
- **THEN** the `format-agent-decision.py` hook SHALL be invoked
- **THEN** the hook SHALL output `<agent_result>` XML to stdout

### Requirement: Input via file references
The agent SHALL receive domain research files via `@` reference syntax in its prompt.

#### Scenario: Agent prompt includes file references
- **WHEN** the orchestrator spawns the summarizer
- **THEN** the prompt SHALL include `@` references to domain files:
  ```
  Research files to synthesize:
  @<path>/research/model.md
  @<path>/research/backend.md
  @<path>/research/frontend.md
  ```
- **THEN** only files from researchers that actually ran SHALL be included
- **THEN** no extraneous files or topic details SHALL be included

### Requirement: Output file generation
The agent SHALL create a unified research.md file.

#### Scenario: Research.md structure
- **WHEN** the agent creates research.md
- **THEN** it SHALL include:
  - Summary section with high-level overview
  - Affected Domains table showing which domains were researched
  - Domain Research section with links to individual files
  - Cross-Domain Relationships section
  - Knowledge References section
- **THEN** the file SHALL be written to the destination path provided in the prompt

### Requirement: XML output on completion
The agent SHALL output `<agent_result>` XML when finished.

#### Scenario: Successful completion
- **WHEN** the agent finishes creating research.md
- **THEN** it SHALL output:
  ```xml
  <agent_result>
    <agent>judo-research-summarizer</agent>
    <status>complete</status>
    <artifacts>
      <artifact>research.md</artifact>
    </artifacts>
    <reason>Research aggregation complete. Synthesized findings from N domain files.</reason>
  </agent_result>
  ```

#### Scenario: Error during aggregation
- **WHEN** the agent encounters an error
- **THEN** it SHALL output:
  ```xml
  <agent_result>
    <agent>judo-research-summarizer</agent>
    <status>error</status>
    <reason>[error description]</reason>
    <error_context>[error details]</error_context>
    <delegate_to>judo-research-summarizer</delegate_to>
  </agent_result>
  ```

### Requirement: Constraints
The agent SHALL operate within defined boundaries.

#### Scenario: No subagent spawning
- **WHEN** the agent executes
- **THEN** it SHALL NOT use the Task tool (blocked by disallowedTools)
- **THEN** it SHALL NOT delegate work to other agents

#### Scenario: No file editing
- **WHEN** the agent executes
- **THEN** it SHALL NOT use the Edit tool (blocked by disallowedTools)
- **THEN** it SHALL only Write new files, not modify existing ones

### Requirement: Creation via docwriter skill
The agent SHALL be created using the `/docwriter` skill.

#### Scenario: Apply uses docwriter for agent creation
- **WHEN** implementing this spec during `/opsx:apply`
- **THEN** the implementer SHALL invoke `/docwriter` skill
- **THEN** the docwriter SHALL be told to create a "Subagent" type artifact
- **THEN** the docwriter SHALL receive this spec's requirements as the description
