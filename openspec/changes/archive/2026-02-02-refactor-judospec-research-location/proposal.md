## Why

The current `skills/judospec-research/` architecture doesn't follow the convention-based command naming pattern. Moving to `commands/judospec/research.md` enables automatic command name parsing from the path (`judospec:research`) and aligns with the emerging command organization structure where all judospec commands live in `commands/judospec/`.

## What Changes

- **Move skill location**: `skills/judospec-research/` → `commands/judospec/` (as `research.md`)
- **Rename script**: `script.py.hbs` → `scripts/add-spec.py` (moved to central scripts location)
- **Update frontmatter**: Change to `name: research` (parent path provides namespace)
- **Update template registry**: Update `fullstack-project.yaml` with new paths
- **Remove old location**: Delete `skills/judospec-research/` directory from template

## Capabilities

### New Capabilities

None - this is a pure location/naming refactoring.

### Modified Capabilities

- `research-command`: Location and naming convention changes (path-based command naming instead of explicit frontmatter configuration)

## Impact

- **Template files**:
  - Move `.claude/skills/judospec-research/SKILL.md.hbs` → `.claude/commands/judospec/research.md.hbs`
  - Move `.claude/skills/judospec-research/script.py.hbs` → `.claude/scripts/add-spec.py.hbs`
- **Registry**: `fullstack-project.yaml` needs path updates for both templates
- **Consumer projects**: After regeneration, commands will be at new location (non-breaking - same command name `judospec:research`)
- **No behavioral changes**: Command functionality remains identical
