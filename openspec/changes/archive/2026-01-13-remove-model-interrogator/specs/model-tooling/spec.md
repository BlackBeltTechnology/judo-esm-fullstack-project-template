## REMOVED Requirements

### Requirement: Python Model Interrogator Support

**Reason**: The JUDO Model CLI provides all interrogator functionality plus mutations, tracing, and server management. Maintaining two tools creates unnecessary complexity.

**Migration**: Use JUDO Model CLI for all model queries:
- Replace `python model_interrogator.py query esm:structure:EntityType --select name`
- With `judo_cli graphql '{ esm { entitytypes { items { name } } } }'`

#### Scenario: No Python interrogator in generated projects
- **WHEN** a project is generated from the template
- **THEN** no `model_interrogator.py` file exists
- **AND** no `agent-docs/model/tests/` directory exists
- **AND** no `.claude/skills/model-interrogator/` directory exists

#### Scenario: No conditional interrogator entries in registry
- **WHEN** `fullstack-project.yaml` is inspected
- **THEN** no entries with `conditionExpression: "!#shouldEnableModelCli()"` exist
