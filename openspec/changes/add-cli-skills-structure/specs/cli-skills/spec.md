## ADDED Requirements

### Requirement: Skill Structure via Folder Hierarchy

Skills SHALL use folder hierarchy for documentation, with SKILL.md as metadata only.

#### Scenario: SKILL.md contains metadata only
- **WHEN** any skill is defined
- **THEN** SKILL.md contains only YAML frontmatter with `name` and `description`
- **AND** SKILL.md does NOT contain actual documentation content
- **AND** the description explains when to invoke the skill

#### Scenario: Documentation files in skill folder
- **WHEN** a skill is invoked
- **THEN** documentation files in the skill folder are available
- **AND** files are loaded on-demand when referenced
- **AND** folder hierarchy is preserved (subfolders for organization)

### Requirement: Convert agent-docs to Skills

All `agent-docs/` folders SHALL be converted to skills under `.claude/skills/`.

#### Scenario: judo-backend skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-backend/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/backend/`

#### Scenario: judo-frontend skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-frontend/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/frontend/`
- **AND** it preserves the `hooks/` subfolder structure

#### Scenario: judo-model skill exists with CLI subfolders
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-model/` exists
- **AND** it contains `querying/` subfolder with CLI query documentation
- **AND** it contains `mutations/` subfolder with CLI mutation documentation
- **AND** it contains `tracing/` subfolder with CLI tracing documentation
- **AND** it contains `esm_metamodel/` subfolder

#### Scenario: judo-integration-testing skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-integration-testing/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/integration-testing/`

#### Scenario: judo-e2e-testing skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-e2e-testing/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/e2e-test/`

#### Scenario: judo-deployment skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-deployment/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/deployment/`

#### Scenario: judo-database skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-database/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/database/`

#### Scenario: judo-configuration skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-configuration/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/configuration/`

#### Scenario: judo-domain skill exists
- **WHEN** a project is generated
- **THEN** `.claude/skills/judo-domain/` exists
- **AND** it contains SKILL.md with metadata
- **AND** it contains documentation files from `agent-docs/domain/`

## REMOVED Requirements

### Requirement: agent-docs Folder

**Reason**: All documentation moves to skills for on-demand loading.

**Migration**: Convert each agent-docs subfolder to a skill.

#### Scenario: No agent-docs folder in generated project
- **WHEN** a project is generated
- **THEN** no `agent-docs/` folder exists
- **AND** all documentation is in `.claude/skills/`

### Requirement: Patterns Folder in judo-model-cli-operator

**Reason**: Patterns replaced by `judo-model` skill with subfolders.

**Migration**:
- `patterns/entity-structure.md` -> `judo-model/mutations/entity-operations.md`
- `patterns/relationships.md` -> `judo-model/mutations/relationship-operations.md`
- `patterns/queries.md` -> `judo-model/querying/README.md`
- `patterns/transformations.md` -> `judo-model/tracing/README.md`

#### Scenario: No patterns folder in generated project
- **WHEN** a project is generated
- **THEN** no `.claude/skills/judo-model-cli-operator/patterns/` folder exists
