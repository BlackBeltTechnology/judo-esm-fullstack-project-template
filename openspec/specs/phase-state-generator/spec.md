## REMOVED Requirements

### Requirement: Stop hook configuration
**Reason**: The phase summary generation is being moved from the `/judospec:apply` command lifecycle to the `judo-model-cli` skill lifecycle. This ensures diagrams are generated whenever ANY agent finishes using the CLI skill, not just when the apply command completes.
**Migration**: Use the new `skill-diagram-generator` capability which places a Stop hook on the skill files instead of the command file.

### Requirement: Hook scope is skill-specific
**Reason**: Replaced by skill-level Stop hook that fires for all skill users.
**Migration**: The Stop hook now lives in `judo-model-cli/SKILL.md.hbs` frontmatter.

## MODIFIED Requirements

### Requirement: Registry-based change lookup
The hook SHALL query the session registry to identify the active change and phase context.

#### Scenario: Active change identified
- **WHEN** the hook queries with `session_uuid` from the payload
- **THEN** it retrieves the `change_id`, `active_phase`, and `files_touched` columns

#### Scenario: No active change found
- **WHEN** no change matches the session_uuid with status='active'
- **THEN** the hook writes to project-root `judospec/MODEL_OVERVIEW.md`
- **AND** does not fail or log warning

### Requirement: Whole-model diagram generation
The hook SHALL generate a complete entity-relationship diagram via JUDO CLI with `--mermaid` flag using a hardcoded query.

#### Scenario: Combined entity and relation query
- **WHEN** generating the model diagram
- **THEN** the hook executes the following GraphQL query:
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
- **AND** the CLI path is `application/model/target/judo-cli.jar`
- **AND** the `--mermaid` flag produces a classDiagram

#### Scenario: Programmatic execution
- **WHEN** the hook runs the query
- **THEN** it SHALL execute via subprocess, NOT via agent instruction
- **AND** no agent orchestration is involved

#### Scenario: CLI unavailable
- **WHEN** the JUDO CLI JAR is not found at `application/model/target/judo-cli.jar`
- **THEN** the hook exits gracefully
- **AND** logs a warning but does not fail
