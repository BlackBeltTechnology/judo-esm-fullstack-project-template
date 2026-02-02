## ADDED Requirements

### Requirement: Domain research file structure
Each domain research file SHALL follow a consistent section structure.

#### Scenario: Model research file sections
- **WHEN** `judo-model-researcher` writes `research/model.md`
- **THEN** the file SHALL include sections: Summary, Entities, Relations, Enums, Operations, Model Queries Used

#### Scenario: Backend research file sections
- **WHEN** `judo-backend-researcher` writes `research/backend.md`
- **THEN** the file SHALL include sections: Summary, Interceptors, Services, Custom Operations, DI Patterns, Model Queries Used

#### Scenario: Frontend research file sections
- **WHEN** `judo-frontend-researcher` writes `research/frontend.md`
- **THEN** the file SHALL include sections: Summary, Components, Hooks, Theming, I18n, Model Queries Used

### Requirement: Aggregate research.md structure
The aggregate `research.md` SHALL provide a unified view with links to details.

#### Scenario: Aggregate file structure
- **WHEN** `judo-domain-researcher` creates `research.md`
- **THEN** the file SHALL include sections:
  - Summary (high-level overview)
  - Domain Research (with links to domain files)
  - Cross-Domain Relationships
  - Knowledge References (skills/docs used)
  - Spec References (existing specs consulted)

### Requirement: Link-based aggregation
The aggregate file SHALL link to domain files rather than duplicating content.

#### Scenario: Domain links in aggregate
- **WHEN** the aggregate includes model findings
- **THEN** it SHALL include a link: `See detailed findings: [research/model.md](research/model.md)`
- **THEN** it SHALL include only key highlights, not full content

### Requirement: Model Queries Used section
Each domain file SHALL document the CLI queries used during research.

#### Scenario: CLI queries documented
- **WHEN** a researcher uses `judo-model-cli-readonly` queries
- **THEN** the "Model Queries Used" section SHALL list each query and its purpose
- **THEN** this provides reproducibility for future research iterations

### Requirement: Knowledge References section
The aggregate SHALL document which skills and docs were consulted.

#### Scenario: Skills referenced
- **WHEN** the aggregate is created
- **THEN** the "Knowledge References" section SHALL list skills used by each researcher
- **THEN** format: `- judo-model-researcher: judo-model-docs, judo-model-cli-readonly`

### Requirement: Spec References section
The aggregate SHALL document which existing specs were consulted.

#### Scenario: Existing specs referenced
- **WHEN** researchers consult existing specs during research
- **THEN** the "Spec References" section SHALL list relevant specs from `openspec/specs/`
- **THEN** this enables traceability from research to specifications

### Requirement: Affected Domains clarity
The aggregate SHALL clearly indicate which domains are affected by the research topic.

#### Scenario: Affected domains listed
- **WHEN** research finds relevant content in model and frontend but not backend
- **THEN** the "Affected Domains" SHALL indicate: Model (affected), Backend (not affected), Frontend (affected)
- **THEN** this guides downstream phases on scope
