## Why

Documentation should live in skills that are loaded on demand, not in static `agent-docs/` files. This approach:
- **Reduces context loading** - SKILL.md is metadata only; files loaded on-demand
- **Enables skill composition** - Subagents declare which skills they need via `skills:` metadata
- **Improves maintainability** - Documentation organized by feature with folder hierarchies
- **Eliminates duplication** - Single source of truth per domain area

## What Changes

### Skill Structure (Folder Hierarchy)

Skills work via folder hierarchy - the SKILL.md is metadata only, actual documentation lives in files:

```
.claude/skills/judo-backend/
├── SKILL.md                    # Metadata only: name, description (when to invoke)
├── README.md                   # Overview (loaded when skill invoked)
├── data-access-guide.md        # Loaded on-demand when referenced
├── authentication-guide.md
├── custom-operations.md
├── error-handling-guide.md
├── interceptors.md
├── patterns-and-best-practices.md
└── testing-guide.md
```

**SKILL.md format** (metadata only):
```yaml
---
name: judo-backend
description: Backend development patterns, custom operations, data access, authentication, and testing. Use when implementing backend logic.
---
```

The SKILL.md itself won't be loaded into context - it's just metadata for Claude to know when to invoke the skill. The actual documentation files are loaded as hierarchies on-demand.

### Convert All agent-docs to Skills

| agent-docs/ folder | Skill name | Description |
|-------------------|------------|-------------|
| `backend/` | `judo-backend` | Backend patterns, custom operations, data access |
| `frontend/` | `judo-frontend` | Frontend development, theming, hooks, i18n |
| `model/` | `judo-model` | ESM model development (includes CLI querying/mutations/tracing) |
| `integration-testing/` | `judo-integration-testing` | Integration test patterns and best practices |
| `e2e-test/` | `judo-e2e-testing` | E2E test patterns, helpers, troubleshooting |
| `deployment/` | `judo-deployment` | Build process, local dev, production deployment |
| `database/` | `judo-database` | Schema evolution, database patterns |
| `configuration/` | `judo-configuration` | Application configuration |
| `domain/` | `judo-domain` | Domain documentation generation |

### CLI Documentation as Subfolders

CLI documentation becomes subfolders within `judo-model` skill:

```
.claude/skills/judo-model/
├── SKILL.md                    # Metadata only
├── README.md                   # Model development overview
├── querying/                   # CLI querying docs
│   ├── README.md               # Query overview
│   ├── esm-queries.md          # 64+ ESM element types
│   ├── cross-model-queries.md  # PSM, ASM, RDBMS, UI
│   └── filtering.md            # where, first, offset
├── mutations/                  # CLI mutations docs
│   ├── README.md               # Mutation overview
│   ├── entity-operations.md    # Create, update, delete
│   ├── attribute-operations.md # DataMember CRUD
│   ├── relationship-operations.md
│   └── save-discard.md         # Workflow
├── tracing/                    # CLI tracing docs
│   ├── README.md               # Tracing overview
│   ├── backward-tracing.md     # chain() decomposition
│   └── forward-tracing.md      # fromEsm(), forward()
└── esm_metamodel/              # ESM metamodel reference
    └── ...
```

### Delete agent-docs Folder

After migration, remove `agent-docs/` entirely. All documentation lives in skills.

### Update Template Registry

- Add all new skill templates to `fullstack-project.yaml`
- Remove all `agent-docs/` entries
- Remove old patterns entries from `judo-model-cli-operator`

## Impact

- Affected specs: `cli-skills`
- Affected code:
  - `.claude/skills/` - All documentation moves here
  - `fullstack-project.yaml` - Registry updates
  - Delete `agent-docs/` folder entirely
  - Delete old `patterns/` folder

### Dependencies

- **Depends on**: `remove-model-interrogator` (Phase 1)
- **Blocks**: `update-subagent-skill-loading` (Phase 3)

### Verification

1. `mvn clean install` succeeds
2. Generated projects have all skills: `judo-backend/`, `judo-frontend/`, `judo-model/`, etc.
3. No `agent-docs/` folder in generated projects
4. Each skill has SKILL.md with metadata only
5. Documentation files preserved with folder hierarchy
6. CLI documentation in `judo-model/querying/`, `judo-model/mutations/`, `judo-model/tracing/`
