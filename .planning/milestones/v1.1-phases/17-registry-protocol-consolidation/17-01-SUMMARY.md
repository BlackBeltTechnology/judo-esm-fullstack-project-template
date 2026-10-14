# Plan 17-01 Summary: Eliminate meta.json + consolidate manage_registry.py

## Status: Complete

## What was built
- Added 5 new CLI subcommands to `judospec_registry.py`: `get-active`, `get-active-json`, `list-active`, `delete`, `update-phase`
- Deleted `manage_registry.py.hbs` — all functionality absorbed into `judospec_registry.py`
- Removed `write_meta_json()` from `register_change.py` — meta.json is no longer produced
- Replaced meta.json scan in `inject-change-context.py` with registry query via `get_active_changes()`
- Migrated all 4 commands (apply, proposal, resume, help) from `manage_registry.py` calls to `judospec_registry.py` subcommands
- Removed supervision signal from `register_change.py` (cleanup for Plan 17-03)

## Key decisions
- `get-active` prints just the change_id (for Bash command substitution); `get-active-json` provides the full record
- `list-active` always exits 0 (empty array if none); `get-active` exits 1 if no active change
- `inject-change-context.py` still has Strategy 1 (state.md read) — will be removed in Plan 17-02

## Verification
- `grep -r "meta\.json\|meta_json" ...resources/` → zero matches
- `grep -r "manage_registry" ...resources/` → zero matches
- `manage_registry.py.hbs` file deleted
- `fullstack-project.yaml` has no manage_registry entry

## Commit
- `6c79970` — feat(17-01): eliminate meta.json + consolidate manage_registry.py into judospec_registry.py

## key-files
### created
(none)

### modified
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/help.md.hbs
- judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

### deleted
- judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/manage_registry.py.hbs
