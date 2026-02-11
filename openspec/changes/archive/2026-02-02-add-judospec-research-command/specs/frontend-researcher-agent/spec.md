## ADDED Requirements

### Requirement: Agent definition with correct model
The `judo-frontend-researcher` agent SHALL use the sonnet model for cost-effective exploration.

#### Scenario: Agent uses sonnet model
- **WHEN** the agent definition is loaded
- **THEN** the `model` frontmatter field SHALL be set to `sonnet`

### Requirement: Preloaded skills for frontend research
The agent SHALL have domain-specific skills preloaded in its frontmatter.

#### Scenario: Skills are preloaded
- **WHEN** the agent is spawned
- **THEN** the `skills` frontmatter field SHALL include `judo-frontend-docs` and `judo-model-cli-readonly`
- **THEN** the agent SHALL have access to JUDO frontend documentation and CLI query patterns

### Requirement: Read-only access enforcement
The agent SHALL be prevented from making mutations to the codebase.

#### Scenario: Edit tool is disallowed
- **WHEN** the agent definition is loaded
- **THEN** the `disallowedTools` frontmatter field SHALL include `Edit`

### Requirement: Domain-specific focus
The agent SHALL focus exclusively on JUDO frontend code and patterns.

#### Scenario: Agent investigates frontend files
- **WHEN** the agent receives a research topic
- **THEN** the agent SHALL investigate files in the `frontend/` directory
- **THEN** the agent SHALL document React components, hooks, theming, and i18n patterns found

### Requirement: Output file production
The agent SHALL produce its findings in a structured markdown file.

#### Scenario: Frontend research output created
- **WHEN** the agent completes its research
- **THEN** the agent SHALL write findings to `research/frontend.md`
- **THEN** the output SHALL include sections for Components, Hooks, Theming, and I18n discovered

### Requirement: Model CLI access for context
The agent SHALL be able to query the JUDO model to understand frontend-model relationships.

#### Scenario: Agent uses CLI for model context
- **WHEN** the agent needs to understand how frontend components relate to model entities
- **THEN** the agent SHALL use query patterns from `judo-model-cli-readonly` skill
- **THEN** the agent SHALL document model-frontend data binding patterns discovered
