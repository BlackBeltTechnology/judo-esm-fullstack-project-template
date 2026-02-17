## MODIFIED Requirements

### Requirement: Skill definition structure
The `/judospec:research` command SHALL be defined as a flat command file at `.claude/commands/judospec/research.md`.

#### Scenario: Command directory structure
- **WHEN** the template is generated
- **THEN** `.claude/commands/judospec/research.md` SHALL exist
- **THEN** `.claude/scripts/add-spec.py` SHALL exist

#### Scenario: Command frontmatter
- **WHEN** research.md is loaded
- **THEN** frontmatter SHALL include `name: research`
- **THEN** frontmatter SHALL include `disable-model-invocation: true`
- **THEN** frontmatter SHALL include `user-invocable: true`
- **THEN** frontmatter SHALL include `argument-hint: [topic]`

#### Scenario: Command embeds XML rule
- **WHEN** research.md content is loaded
- **THEN** it SHALL include `@.claude/rules/xml-rule.md` for delegation protocol

### Requirement: Script-based directory and scaffold creation
The command SHALL use add-spec.py script to create output directories and file scaffolds.

#### Scenario: Script invocation
- **WHEN** the command determines output destination
- **THEN** it SHALL invoke `.claude/scripts/add-spec.py` via Bash with appropriate flags
- **THEN** add-spec.py SHALL accept: `--global | --change-id <id> | --new-change` and `--topic <topic>`

#### Scenario: Script creates directory structure
- **WHEN** add-spec.py is invoked with `--change-id customer-research --topic "customer entities"`
- **THEN** add-spec.py SHALL create `judospec/changes/customer-research/` if not exists
- **THEN** add-spec.py SHALL create `judospec/changes/customer-research/research/` subdirectory

#### Scenario: Script creates file scaffolds
- **WHEN** add-spec.py creates directories
- **THEN** it SHALL create `research.md` with section headers (Summary, Domain Research, etc.)
- **THEN** it SHALL create `research/model.md`, `research/backend.md`, `research/frontend.md` with section headers

## RENAMED Requirements

### Requirement: Script-based directory and scaffold creation
- **FROM:** script.py
- **TO:** add-spec.py
