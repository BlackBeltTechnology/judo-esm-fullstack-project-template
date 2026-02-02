## ADDED Requirements

### Requirement: Agent definition with correct model
The `judo-domain-researcher` coordinating agent SHALL use the sonnet model for aggregation tasks.

#### Scenario: Agent uses sonnet model
- **WHEN** the agent definition is loaded
- **THEN** the `model` frontmatter field SHALL be set to `sonnet`

### Requirement: Minimal skill set for coordination
The agent SHALL have only the CLI skill preloaded since it coordinates rather than explores.

#### Scenario: Skills are preloaded
- **WHEN** the agent is spawned
- **THEN** the `skills` frontmatter field SHALL include only `judo-model-cli-readonly`
- **THEN** the agent SHALL NOT have domain-specific doc skills (those belong to domain researchers)

### Requirement: Read-only access enforcement
The agent SHALL be prevented from making mutations to the codebase.

#### Scenario: Edit tool is disallowed
- **WHEN** the agent definition is loaded
- **THEN** the `disallowedTools` frontmatter field SHALL include `Edit`

### Requirement: Domain file aggregation
The agent SHALL read all domain research files and create a unified aggregate.

#### Scenario: Agent reads domain files
- **WHEN** the agent starts coordination
- **THEN** the agent SHALL read `research/model.md`, `research/backend.md`, and `research/frontend.md`
- **THEN** the agent SHALL extract key findings from each domain file

### Requirement: Aggregate output with links
The agent SHALL produce an aggregate research.md with links to domain files.

#### Scenario: Aggregate file created with links
- **WHEN** the agent completes aggregation
- **THEN** the agent SHALL write to `research.md` in the change directory
- **THEN** the output SHALL include a Summary section and links to each domain file
- **THEN** the output SHALL include key findings extracted from each domain (not full content)

### Requirement: Cross-domain relationship identification
The agent SHALL identify and document relationships that span multiple domains.

#### Scenario: Cross-domain relationships documented
- **WHEN** the agent reads domain files
- **THEN** the agent SHALL identify patterns that connect model-backend-frontend
- **THEN** the output SHALL include a Cross-Domain Relationships section documenting data flow
