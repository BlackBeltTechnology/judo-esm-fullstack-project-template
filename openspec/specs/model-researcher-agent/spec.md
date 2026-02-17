## ADDED Requirements

### Requirement: Agent definition with correct model
The `judo-model-researcher` agent SHALL use the sonnet model for cost-effective exploration.

#### Scenario: Agent uses sonnet model
- **WHEN** the agent definition is loaded
- **THEN** the `model` frontmatter field SHALL be set to `sonnet`

### Requirement: Preloaded skills for model research
The agent SHALL have domain-specific skills preloaded in its frontmatter.

#### Scenario: Skills are preloaded
- **WHEN** the agent is spawned
- **THEN** the `skills` frontmatter field SHALL include `judo-model-docs` and `judo-model-cli-readonly`
- **THEN** the agent SHALL have access to JUDO model documentation and CLI query patterns

### Requirement: Read-only access enforcement
The agent SHALL be prevented from making mutations to the codebase.

#### Scenario: Edit tool is disallowed
- **WHEN** the agent definition is loaded
- **THEN** the `disallowedTools` frontmatter field SHALL include `Edit`

### Requirement: Domain-specific focus
The agent SHALL focus exclusively on JUDO model files and structures.

#### Scenario: Agent investigates model files
- **WHEN** the agent receives a research topic
- **THEN** the agent SHALL investigate files matching `model/*.model` patterns
- **THEN** the agent SHALL document entities, relations, enums, and operations found

### Requirement: Output file production
The agent SHALL produce its findings in a structured markdown file.

#### Scenario: Model research output created
- **WHEN** the agent completes its research
- **THEN** the agent SHALL write findings to `research/model.md`
- **THEN** the output SHALL include sections for Entities, Relations, Enums, and Operations discovered

### Requirement: CLI query capability
The agent SHALL be able to query the JUDO model using CLI patterns from its preloaded skill.

#### Scenario: Agent uses CLI for model queries
- **WHEN** the agent needs to understand model structure
- **THEN** the agent SHALL use query patterns documented in `judo-model-cli-readonly` skill
- **THEN** the agent SHALL NOT use CLI commands that mutate the model
