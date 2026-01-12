## Why

Subagents should use the `skills:` metadata header to auto-load relevant skills instead of containing inline documentation or relying on manual skill loading. This approach:
- **Reduces subagent size** - Subagents contain only system prompts, not documentation
- **Enables composition** - Each subagent declares exactly which skills it needs
- **Improves maintainability** - Documentation lives in skills, subagents reference them
- **Security** - CLI-specific subagents can be restricted to only CLI commands via Bash permission rules

Additionally, with model interrogator removed (Phase 1) and CLI skills created (Phase 2), we can:
- Remove all `{{#if enableModelCli}}` conditionals
- Remove the `enableModelCli` configuration flag entirely

## What Changes

### Subagent Metadata Format Reference

All subagents MUST use this metadata header format:

```yaml
---
name: your-sub-agent-name
description: Description of when this subagent should be invoked
tools: tool1, tool2, tool3  # Optional - inherits all tools if omitted
model: sonnet  # Optional - specify model alias or 'inherit'
permissionMode: default  # Optional - permission mode for the subagent
skills: skill1, skill2  # Optional - skills to auto-load
---

Your subagent's system prompt goes here. This can be multiple paragraphs
and should clearly define the subagent's role, capabilities, and approach
to solving problems.

Include specific instructions, best practices, and any constraints
the subagent should follow.
```

**Configuration Fields:**

| Field | Required | Description |
|-------|----------|-------------|
| `name` | Yes | Unique identifier using lowercase letters and hyphens |
| `description` | Yes | Natural language description of the subagent's purpose |
| `tools` | No | Comma-separated list of specific tools. If omitted, inherits all tools from the main thread |
| `model` | No | Model to use: `sonnet`, `opus`, `haiku`, or `inherit`. Defaults to configured subagent model |
| `permissionMode` | No | Permission mode: `default`, `acceptEdits`, `dontAsk`, `bypassPermissions`, `plan`, `ignore` |
| `skills` | No | Comma-separated list of skill names to auto-load. Subagents do NOT inherit skills from parent |
| `hooks` | No | Define hooks scoped to this subagent's lifecycle (PreToolUse, PostToolUse, Stop) |

### CLI Agent with Restricted Bash Permissions

The `judo-model-cli-operator` subagent MUST be restricted to only CLI-specific Bash commands. The subagent body contains a brief CLI cheatsheet (not a separate skill):

```yaml
---
name: judo-model-cli-operator
description: Query and mutate JUDO models using the CLI. Use when working with ESM model queries, creating entities, or tracing transformations.
tools: Read, Grep, Glob, Bash
model: sonnet
permissionMode: default
skills: judo-model
---

You are a CLI operator for JUDO models. Use CLI commands exclusively - never edit .model files directly.

## CLI Quick Reference

| Task | Command |
|------|---------|
| List entities | `judo_cli query esm EntityType --select fqn,name` |
| Create entity | `judo_cli create -t EntityType --ns namespace::entities -n Name` |
| Add attribute | `judo_cli create -t DataMember --ns namespace::entities::Entity -n fieldName` |
| Save changes | `judo_cli save` |
| Discard changes | `judo_cli discard --force` |
| Dry-run | Add `--dry-run` to any mutation |

## Workflow

1. `source ./judo.sh` to set up CLI
2. Query existing model structure
3. Dry-run mutations first
4. Execute mutations
5. Save or discard

For detailed patterns, see the judo-model skill (querying/, mutations/, tracing/).
```

**Note**: There is no separate `judo-model-cli-operator` skill - the CLI cheatsheet lives in the subagent body. Advanced patterns are in the `judo-model` skill.

**Bash Permission Rules** (in `.claude/settings.local.json` or hooks):

```json
{
  "permissions": {
    "allow": [
      "Bash(source ./judo.sh)",
      "Bash(java -jar */judo-model-cli-*.jar *)",
      "Bash(./judo.sh *)"
    ],
    "deny": []
  }
}
```

**Permission Pattern Reference:**

| Pattern | Matches |
|---------|---------|
| `Bash(npm run build)` | Exact command `npm run build` |
| `Bash(npm run test:*)` | Commands starting with `npm run test` |
| `Bash(npm *)` | Any command starting with `npm` |
| `Bash(* install)` | Any command ending with `install` |
| `Bash(git * main)` | Commands like `git checkout main`, `git merge main` |

**Security Note**: The `:*` wildcard only works at the end for prefix matching. The `*` wildcard can appear anywhere. Shell operators like `&&` are handled - `Bash(safe-cmd:*)` won't match `safe-cmd && other-cmd`.

### Skill Structure (3 Levels)

Skills should follow the three-level loading pattern:

**Level 1: Metadata (loaded at startup)**
```yaml
---
name: cli-querying
description: Query JUDO models using GraphQL. Use when inspecting entities, attributes, relationships, or model structure.
---
```
Claude loads this at startup - lightweight, no context penalty.

**Level 2: Instructions (loaded when triggered)**
```markdown
# CLI Querying

## Quick Start

```bash
source ./judo.sh
judo_cli graphql '{ esm { entitytypes { items { name } } } }'
```

For advanced filtering, see [FILTERING.md](FILTERING.md).
```
Loaded only when the skill is triggered - enters context window then.

**Level 3: Resources (loaded as needed)**
```
cli-querying/
├── SKILL.md           # Main instructions
├── FILTERING.md       # Advanced filtering guide
├── INTROSPECTION.md   # Schema introspection reference
└── examples/
    └── common-queries.md
```
Additional files loaded only when explicitly referenced.

### Subagent Skill Mappings

| Subagent | Skills to Auto-Load | Bash Restrictions |
|----------|---------------------|-------------------|
| `judo-model-cli-operator` | judo-model | CLI commands only |
| `judo-model-development` | judo-model | None (general purpose) |
| `judo-backend-development` | judo-backend, judo-model | None |
| `judo-integration-testing` | judo-integration-testing, judo-model | None |
| `judo-frontend-development` | judo-frontend | N/A |
| `judo-e2e-testing` | judo-e2e-testing | N/A |
| `judo-deployment` | judo-deployment | N/A |

**Note**: CLI documentation lives in `judo-model/querying/`, `judo-model/mutations/`, and `judo-model/tracing/` subfolders.

### Example: Model Development Subagent

```yaml
---
name: judo-model-development
description: Expert in JUDO ESM model design and development. Invoke for model changes, entity design, relationship planning, or understanding model architecture.
tools: Read, Grep, Glob, Bash
model: opus
skills: judo-model
---

You are an expert in JUDO ESM (Editor Specific Model) development.

## Core Competencies

- Entity Design: Attributes, data types, CRUD flags, constraints
- Relationships: Cardinality (0..1, 1..1, 0..*, 1..*), aggregation vs composition
- Transformation Pipeline: ESM → PSM → ASM → Generated Code

## Key Principles

1. NEVER edit model XML directly - Use CLI for mutations
2. Always dry-run first: Add `--dry-run` to any mutation
3. Save or discard changes: `judo_cli save` or `judo_cli discard --force`

## Workflow

1. Understand business requirement
2. Query existing entities for similar patterns (see judo-model/querying/)
3. Design entity with attributes and relationships
4. Use CLI for mutations (see judo-model/mutations/)
5. After CLI: save then build

For transformation tracing, see judo-model/tracing/.
```

### Remove Conditional Blocks

Remove `{{#if enableModelCli}}` from:
- `.claude/agents/judo-model-development.md.hbs`
- `.claude/commands/judo-query-model.md.hbs`
- `.claude/commands/judo-model-entity.md.hbs`
- `.claude/commands/judo-get-element.md.hbs`
- `.claude/commands/judo-list-entities.md.hbs`
- `agent-docs/model/README.md.hbs`
- `agent-docs/tooling-guide.md.hbs`
- `AGENTS.md.hbs`

### Remove enableModelCli Configuration

- Remove from `generator-parameter.properties.hbs`
- Remove `shouldEnableModelCli()` from `EsmProjectHelper.java`
- Remove `conditionExpression: "#shouldEnableModelCli()"` from `fullstack-project.yaml`

## Impact

- Affected specs: `subagent-skills`
- Affected code:
  - `.claude/agents/*.md.hbs` - Update metadata headers
  - `.claude/commands/*.md.hbs` - Remove conditionals
  - `agent-docs/*.md.hbs` - Remove conditionals
  - `generator-parameter.properties.hbs` - Remove flag
  - `EsmProjectHelper.java` - Remove helper method
  - `fullstack-project.yaml` - Remove conditional entries

### Dependencies

- **Depends on**: `remove-model-interrogator` (Phase 1), `add-cli-skills-structure` (Phase 2)
- **Blocks**: None (final phase)

### Verification

1. `mvn clean install` succeeds
2. Each subagent has proper metadata header with all required fields
3. CLI-operator subagent has Bash restrictions defined
4. Skills follow 3-level structure (metadata, instructions, resources)
5. No `{{#if enableModelCli}}` in any template
6. No `enableModelCli` configuration references remain
7. Subagents are lightweight (system prompt only, no inline docs)
