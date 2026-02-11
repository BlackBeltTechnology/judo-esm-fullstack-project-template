## Why

Currently, `AGENTS.md.hbs` contains command documentation, but this isn't formalized in the specs. When new commands are added or modified, there's no spec-driven requirement to update AGENTS.md.hbs. This leads to documentation drift and makes it unclear that AGENTS.md.hbs is the canonical source for command usage documentation.

## What Changes

- Establish `AGENTS.md.hbs` as the **canonical documentation** for all commands
- Add a requirement that any change affecting commands MUST include an AGENTS.md.hbs update task
- Document the expected sections and format for command documentation in AGENTS.md.hbs
- Ensure the OpenSpec workflow surfaces this requirement for relevant changes

## Capabilities

### New Capabilities

- `agents-md-command-reference`: Specification for AGENTS.md.hbs as the canonical command documentation. Defines required sections (Available Commands table, Command Patterns by category, Command Structure YAML format), update requirements when commands change, and integration with OpenSpec workflow.

### Modified Capabilities

- `agent-documentation`: Add requirement that AGENTS.md.hbs MUST be updated when commands are added, modified, or removed. This ensures the OpenSpec workflow includes AGENTS.md update tasks.

## Impact

- **AGENTS.md.hbs**: Will be validated against the spec for required sections
- **OpenSpec workflow**: Future command-related changes will automatically include AGENTS.md.hbs update tasks
- **Existing commands**: Documentation already exists, no changes needed to actual command files
- **Future changes**: Any `/opsx:new` affecting commands will know to include AGENTS.md.hbs updates
