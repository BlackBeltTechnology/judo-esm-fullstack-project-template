## Why

The current template includes many command files that are either redundant, experimental, or not aligned with the new CLI-driven agent architecture. These commands add cognitive overhead for users and clutter the `/judo:help` output without providing significant value. Removing them simplifies the template and focuses on the core, well-tested workflows.

## What Changes

- **BREAKING** Remove 12 command templates from `.claude/commands/`:
  - `judo-backend-operation.md.hbs` - Redundant with direct backend development workflows
  - `judo-debug-backend.md.hbs` - Low usage, can be done manually
  - `judo-debug-frontend.md.hbs` - Low usage, can be done manually
  - `judo-deploy.md.hbs` - Deployment varies too much per project
  - `judo-e2e-test.md.hbs` - Covered by agents/integration testing
  - `judo-extract-ui.md.hbs` - Experimental, rarely used
  - `judo-frontend-hook.md.hbs` - Redundant with direct development
  - `judo-integration-test.md.hbs` - Covered by agents
  - `judo-model-entity.md.hbs` - Redundant with model-cli skills
  - `judo-parallel-implement.md.hbs` - Complex, rarely used as intended
  - `judo-query-model.md.hbs` - Covered by judo-model-cli skill
  - `judo-validate-implementation.md.hbs` - Rarely used standalone
- Remove corresponding entries from `fullstack-project.yaml` template registry
- Update `judo-help.md.hbs` to remove references to deleted commands

## Capabilities

### New Capabilities

None - this is a removal/cleanup change.

### Modified Capabilities

- `command-frontmatters`: The help command's list of available commands will shrink

## Impact

- **Template files**: 12 `.hbs` files deleted from `commands/`
- **Template registry**: `fullstack-project.yaml` updated to remove 12 entries
- **Help command**: `judo-help.md.hbs` updated to reflect fewer commands
- **Consumer projects**: Existing projects will have orphaned command files after regeneration (users may need to manually delete old commands)
- **Documentation**: Any documentation referencing these commands needs updating
