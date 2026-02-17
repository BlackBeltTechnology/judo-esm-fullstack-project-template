## ADDED Requirements

### Requirement: Skill Stop hook generates whole-model diagram

When the judo-model-cli or judo-model-cli-readonly skill session ends, a Stop hook SHALL programmatically execute a concrete query to generate the whole-model diagram.

#### Scenario: Skill session completes
- **WHEN** the skill Stop hook fires
- **THEN** the hook SHALL execute the whole-model query against the JUDO CLI
- **AND** the hook SHALL NOT involve agent instructions or orchestration
- **AND** the hook SHALL be purely programmatic

### Requirement: Concrete whole-model query

The hook SHALL use a specific, hardcoded GraphQL query to extract the complete model structure.

#### Scenario: Query execution
- **WHEN** the hook executes
- **THEN** the hook SHALL run the following query with `--mermaid` flag:
```graphql
{
  esm {
    entitytypes { items { name _type attributes { items { name ... on ESM_DataMember { dataType { name } } } } } }
    transferobjecttypes { items { name _type attributes { items { name ... on ESM_DataMember { dataType { name } } } } } }
    enumerationtypes { items { name _type } }
    onewayrelationmembers { items { fqn name lower upper target { name _type } } }
    twowayrelationmembers { items { fqn name lower upper target { name _type } } }
  }
}
```

### Requirement: CLI path specification

The hook SHALL use the correct path to the JUDO CLI jar file.

#### Scenario: CLI invocation
- **WHEN** the hook needs to run the JUDO CLI
- **THEN** the hook SHALL use path `application/model/target/judo-cli.jar`
- **AND** the hook SHALL check for file existence before execution
- **AND** the hook SHALL fail gracefully with warning if CLI not built

### Requirement: Output file generation

The hook SHALL write the diagram to a model overview file.

#### Scenario: Active change exists
- **WHEN** the registry contains an active change
- **THEN** the hook SHALL write to `judospec/changes/<change_id>/MODEL_OVERVIEW.md`

#### Scenario: No active change
- **WHEN** no active change exists
- **THEN** the hook SHALL write to `judospec/MODEL_OVERVIEW.md` at project root

### Requirement: Idempotent execution

The hook SHALL avoid regenerating diagrams unnecessarily.

#### Scenario: Model unchanged
- **WHEN** the model files have not changed since last diagram generation
- **THEN** the hook MAY skip regeneration based on timestamp or hash check

#### Scenario: Model changed
- **WHEN** the model files have changed
- **THEN** the hook SHALL regenerate the diagram
