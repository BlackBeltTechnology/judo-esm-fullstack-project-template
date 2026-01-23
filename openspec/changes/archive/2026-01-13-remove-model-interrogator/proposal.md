## Why

The Python model interrogator is redundant. The JUDO Model CLI provides all its functionality plus:
- **Mutations**: create, update, delete operations
- **Tracing**: forward and backward transformation tracing
- **Server**: daemon architecture with session management
- **Multi-model**: queries across ESM, PSM, ASM, RDBMS, UI

Maintaining two tools creates unnecessary complexity and documentation overhead.

## What Changes

### Delete Model Interrogator Files

**Template files to delete:**
- `agent-docs/model/model_interrogator.py.hbs`
- `agent-docs/model/model-interrogator-tool.md.hbs`
- `agent-docs/model/tests/__init__.py.hbs`
- `agent-docs/model/tests/QUICK_START.md.hbs`
- `agent-docs/model/tests/README.md.hbs`
- `agent-docs/model/tests/example_usage.py.hbs`
- `agent-docs/model/tests/run_tests.sh.hbs`
- `agent-docs/model/tests/test_model_interrogator.py.hbs`
- `agent-docs/model/tests/.gitignore.hbs`
- `.claude/skills/model-interrogator/SKILL.md.hbs`

### Update Template Registry

Remove from `fullstack-project.yaml`:
- All entries with `conditionExpression: "!#shouldEnableModelCli()"`

## Impact

- Affected specs: `model-tooling`
- Affected code:
  - `judo-esm-fullstack-project-template-root/src/main/resources/` - Delete 10 template files
  - `fullstack-project.yaml` - Remove ~10 registry entries

### Dependencies

- **Depends on**: None (first phase)
- **Blocks**: `add-cli-skills-structure`, `update-subagent-skill-loading`

### Verification

1. `mvn clean install` succeeds
2. No `model_interrogator` references in `fullstack-project.yaml`
3. Generated projects have no Python interrogator files
