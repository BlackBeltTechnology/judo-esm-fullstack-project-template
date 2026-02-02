## REMOVED Requirements

### Requirement: judo-backend-operation command
The template SHALL NOT include a `/judo-backend-operation` command for backend operations.

**Reason**: Redundant with direct backend development workflows and judo-backend-developer agent.
**Migration**: Use `/judo-implement-feature` for guided implementation or work directly with the codebase.

#### Scenario: Command not available
- **WHEN** user runs `/judo-backend-operation`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-debug-backend command
The template SHALL NOT include a `/judo-debug-backend` command for backend debugging.

**Reason**: Low usage; debugging can be done manually or through standard IDE tools.
**Migration**: Use standard debugging approaches or ask Claude directly for help debugging.

#### Scenario: Command not available
- **WHEN** user runs `/judo-debug-backend`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-debug-frontend command
The template SHALL NOT include a `/judo-debug-frontend` command for frontend debugging.

**Reason**: Low usage; debugging can be done manually or through browser dev tools.
**Migration**: Use browser developer tools or ask Claude directly for help debugging.

#### Scenario: Command not available
- **WHEN** user runs `/judo-debug-frontend`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-deploy command
The template SHALL NOT include a `/judo-deploy` command for deployment.

**Reason**: Deployment configurations vary significantly per project and environment.
**Migration**: Create project-specific deployment scripts or use judo-deployment agent.

#### Scenario: Command not available
- **WHEN** user runs `/judo-deploy`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-e2e-test command
The template SHALL NOT include a `/judo-e2e-test` command for E2E testing.

**Reason**: Covered by judo-e2e-testing agent which provides more comprehensive workflows.
**Migration**: Use judo-e2e-testing agent or run E2E tests directly via npm/maven commands.

#### Scenario: Command not available
- **WHEN** user runs `/judo-e2e-test`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-extract-ui command
The template SHALL NOT include a `/judo-extract-ui` command for UI extraction.

**Reason**: Experimental feature that was rarely used.
**Migration**: Use standard approaches to analyze or document UI components.

#### Scenario: Command not available
- **WHEN** user runs `/judo-extract-ui`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-frontend-hook command
The template SHALL NOT include a `/judo-frontend-hook` command for frontend hooks.

**Reason**: Redundant with direct frontend development workflows.
**Migration**: Create React hooks directly or use `/judo-implement-feature` for guided development.

#### Scenario: Command not available
- **WHEN** user runs `/judo-frontend-hook`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-integration-test command
The template SHALL NOT include a `/judo-integration-test` command for integration testing.

**Reason**: Covered by judo-integration-testing agent.
**Migration**: Use judo-integration-testing agent or run integration tests directly.

#### Scenario: Command not available
- **WHEN** user runs `/judo-integration-test`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-model-entity command
The template SHALL NOT include a `/judo-model-entity` command for entity operations.

**Reason**: Redundant with judo-model-cli skill which provides richer model interaction.
**Migration**: Use `/judo-model-cli` skill for all model-related operations.

#### Scenario: Command not available
- **WHEN** user runs `/judo-model-entity`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-parallel-implement command
The template SHALL NOT include a `/judo-parallel-implement` command.

**Reason**: Complex orchestration that rarely worked as intended in practice.
**Migration**: Use `/judo-implement-feature` for sequential implementation or manually orchestrate parallel work.

#### Scenario: Command not available
- **WHEN** user runs `/judo-parallel-implement`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-query-model command
The template SHALL NOT include a `/judo-query-model` command for model queries.

**Reason**: Superseded by judo-model-cli skill which provides interactive model querying.
**Migration**: Use `/judo-model-cli` skill for model queries.

#### Scenario: Command not available
- **WHEN** user runs `/judo-query-model`
- **THEN** the command SHALL NOT exist in generated projects

### Requirement: judo-validate-implementation command
The template SHALL NOT include a `/judo-validate-implementation` standalone command.

**Reason**: Rarely used as standalone; validation is typically part of broader workflows.
**Migration**: Use `/judo-implement-feature` which includes validation, or validate manually.

#### Scenario: Command not available
- **WHEN** user runs `/judo-validate-implementation`
- **THEN** the command SHALL NOT exist in generated projects
