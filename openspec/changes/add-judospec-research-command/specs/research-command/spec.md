## ADDED Requirements

### Requirement: Command invocation with topic
The `/judospec:research` command SHALL accept a topic argument specifying what aspect of the codebase to research.

#### Scenario: User invokes research with topic
- **WHEN** user runs `/judospec:research customer-entity-relationships`
- **THEN** the orchestrator SHALL start researching "customer-entity-relationships" across all domains

#### Scenario: User invokes research without topic
- **WHEN** user runs `/judospec:research` without a topic argument
- **THEN** the orchestrator SHALL prompt the user to provide a research topic

### Requirement: Parallel domain researcher spawning
The command orchestrator SHALL spawn domain-specific researchers (model, backend, frontend) in parallel using the Task tool.

#### Scenario: Orchestrator spawns domain researchers
- **WHEN** the research command starts with a valid topic
- **THEN** the orchestrator SHALL spawn `judo-model-researcher`, `judo-backend-researcher`, and `judo-frontend-researcher` agents concurrently
- **THEN** all three agents SHALL receive the same research topic

#### Scenario: Wait for all domain researchers
- **WHEN** domain researchers are spawned in parallel
- **THEN** the orchestrator SHALL wait for all three researchers to complete before proceeding

### Requirement: Coordinator spawning after domain research
The command orchestrator SHALL spawn the coordinating researcher after all domain researchers complete.

#### Scenario: Spawn coordinator after domain completion
- **WHEN** all domain researchers (model, backend, frontend) have completed
- **THEN** the orchestrator SHALL spawn `judo-domain-researcher` to aggregate findings
- **THEN** the coordinator SHALL have access to all domain research output files

### Requirement: Research output location
The command SHALL produce research artifacts in the current change directory under `research/`.

#### Scenario: Research files created in correct location
- **WHEN** research completes successfully
- **THEN** domain files SHALL exist at `judospec/changes/<id>/research/model.md`, `research/backend.md`, `research/frontend.md`
- **THEN** aggregate file SHALL exist at `judospec/changes/<id>/research.md`

### Requirement: State tracking integration
The command SHALL update the JUDOSPEC state to reflect research phase progress.

#### Scenario: State updated on research start
- **WHEN** research command begins execution
- **THEN** `judospec/state.md` SHALL be updated to indicate research phase is in progress

#### Scenario: State updated on research completion
- **WHEN** all research agents complete and aggregation is done
- **THEN** `judospec/state.md` SHALL be updated to indicate research phase is complete
