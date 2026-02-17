## Why

The `.claude/settings.json` file exists in generated projects with workflow configuration (supervision_level, auto_commit, logging, max_iterations, max_concurrent) but **no hook or script reads these values**. The file is purely decorative. This undermines user trust — developers see settings they can configure but changing them has no effect. As the highest-priority WIP item (#1), making settings functional is foundational for all future workflow behavior.

## What Changes

- **Add `load_settings()` utility** to `judospec_registry.py.hbs` — a shared function all hooks can import to read and cache settings with safe defaults
- **Wire `format-agent-decision.py.hbs`** to read `supervision_level` and `stop_on_critical_error` — appends `<supervision>` element to XML output so orchestrators can react to supervision level
- **Wire `register_change.py.hbs`** to read `supervision_level` — outputs phase boundary pause signal to stderr when supervision_level >= 2
- **Wire `phase-complete.py.hbs`** to read `auto_commit` — runs `git commit` on phase completion when enabled
- **Wire `archive-change.py.hbs`** to read `auto_commit` — runs `git commit` on archive when enabled
- **Wire all hooks** to read `logging.level` — configure Python logging level from settings instead of hardcoded DEBUG
- **Update command templates** (research.md.hbs, resume.md.hbs) — reference `max_iterations` and `max_concurrent` from settings in their Task Management Protocol sections
- **Mark `agents.default_timeout` as aspirational** in settings.json — add a comment noting it cannot be hook-enforced (Claude Code doesn't expose timeout control to hooks)

## Capabilities

### New Capabilities
- `settings-consumption`: Covers the `load_settings()` utility, hook wiring for all setting values, and default fallback behavior when settings.json is missing or incomplete

### Modified Capabilities
- `workflow-settings-config`: Existing spec needs updates — mark `agents.default_timeout` as aspirational, add requirement that hooks SHALL read settings, define the `<supervision>` XML element format

## Impact

- **Templates affected**: 7 `.hbs` files (1 script, 4 hooks, 2 command templates)
- **Behavioral change**: Moderate. Hooks will now respect settings values. Auto-commit on phase-complete/archive is the most visible change. Supervision level output changes orchestrator XML format (additive — new element, no breaking changes).
- **Risk**: Low-medium. `load_settings()` fails gracefully with defaults if settings.json is missing or malformed. Auto-commit uses a safe `git commit` (not force push). Logging level change from DEBUG to configured level may reduce verbose output (improvement).
- **Closes**: WIP #1 from `openspec/state.md`
