## ADDED Requirements

### Requirement: Agent definition with correct model
The `judo-backend-researcher` agent SHALL use the sonnet model for cost-effective exploration.

#### Scenario: Agent uses sonnet model
- **WHEN** the agent definition is loaded
- **THEN** the `model` frontmatter field SHALL be set to `sonnet`

### Requirement: Preloaded skills for backend research
The agent SHALL have domain-specific skills preloaded in its frontmatter.

#### Scenario: Skills are preloaded
- **WHEN** the agent is spawned
- **THEN** the `skills` frontmatter field SHALL include `judo-backend-docs` and `judo-model-cli-readonly`
- **THEN** the agent SHALL have access to JUDO backend documentation and CLI query patterns

### Requirement: Read-only access enforcement
The agent SHALL be prevented from making mutations to the codebase.

#### Scenario: Edit tool is disallowed
- **WHEN** the agent definition is loaded
- **THEN** the `disallowedTools` frontmatter field SHALL include `Edit`

### Requirement: Domain-specific focus
The agent SHALL focus exclusively on JUDO backend code and patterns.

#### Scenario: Agent investigates backend files
- **WHEN** the agent receives a research topic
- **THEN** the agent SHALL investigate files in the `application/` directory
- **THEN** the agent SHALL document interceptors, services, and custom operations found

### Requirement: Output file production
The agent SHALL produce its findings in a structured markdown file.

#### Scenario: Backend research output created
- **WHEN** the agent completes its research
- **THEN** the agent SHALL write findings to `research/backend.md`
- **THEN** the output SHALL include sections for Interceptors, Services, Custom Operations, and DI patterns discovered

### Requirement: Model CLI access for context
The agent SHALL be able to query the JUDO model to understand backend-model relationships.

#### Scenario: Agent uses CLI for model context
- **WHEN** the agent needs to understand how backend code relates to model entities
- **THEN** the agent SHALL use query patterns from `judo-model-cli-readonly` skill
- **THEN** the agent SHALL document model-backend relationships discovered
