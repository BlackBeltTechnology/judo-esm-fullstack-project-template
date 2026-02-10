## 1. Add load_settings() utility to judospec_registry.py.hbs

- [x] 1.1 Add `load_settings()` function to `scripts/judospec_registry.py.hbs` that reads `.claude/settings.json`, merges over defaults, and returns a dict
- [x] 1.2 Define `DEFAULT_SETTINGS` dict with all default values (supervision_level=0, max_iterations=20, stop_on_critical_error=true, default_timeout=300, max_concurrent=3, logging.level="info", logging.directory="judospec/.logs", auto_commit=true)
- [x] 1.3 Add `_deep_merge(defaults, overrides)` helper for nested dict merging (workflow, agents, logging, integration sections)

## 2. Wire format-agent-decision.py.hbs to read settings

- [x] 2.1 Import `load_settings` from `judospec_registry` in `hooks/judospec/decisions/format-agent-decision.py.hbs`
- [x] 2.2 Call `load_settings()` in `main()` and extract `workflow.supervision_level` and `workflow.stop_on_critical_error`
- [x] 2.3 Add `<supervision level="N" stop_on_error="true|false"/>` element to `format_xml_result()` output
- [x] 2.4 Configure Python logging level from `settings["logging"]["level"]` at module startup

## 3. Wire register_change.py.hbs to read settings

- [x] 3.1 Import `load_settings` from `judospec_registry` in `hooks/judospec/registry/register_change.py.hbs`
- [x] 3.2 Call `load_settings()` in `main()` and extract `workflow.supervision_level`
- [x] 3.3 After registry upsert, if `supervision_level >= 2`, output `[JUDOSPEC] Phase boundary — review before continuing` to stderr
- [x] 3.4 Configure Python logging level from settings

## 4. Wire phase-complete.py.hbs to read auto_commit

- [x] 4.1 Import `load_settings` from `judospec_registry` in `hooks/judospec/lifecycle/phase-complete.py.hbs`
- [x] 4.2 Call `load_settings()` in `main()` and extract `integration.version_control.auto_commit`
- [x] 4.3 If `auto_commit` is true, execute `git add -A && git commit -m "judospec: phase complete — {change_id} ({phase})"` via `subprocess.run()` with error handling
- [x] 4.4 Log warning to stderr if git commit fails; never exit non-zero
- [x] 4.5 Configure Python logging level from settings

## 5. Wire archive-change.py.hbs to read auto_commit

- [x] 5.1 Import `load_settings` from `judospec_registry` in `hooks/judospec/lifecycle/archive-change.py.hbs`
- [x] 5.2 Call `load_settings()` in `main()` and extract `integration.version_control.auto_commit`
- [x] 5.3 If `auto_commit` is true, execute `git add -A && git commit -m "judospec: archived — {change_id}"` via `subprocess.run()` with error handling
- [x] 5.4 Log warning to stderr if git commit fails; never exit non-zero
- [x] 5.5 Configure Python logging level from settings

## 6. Update judospec_registry.py.hbs logging default

- [x] 6.1 Change `logging.basicConfig(level=logging.DEBUG)` to `logging.basicConfig(level=logging.INFO)` in `judospec_registry.py.hbs` (the actual level will be overridden by consumer hooks after calling `load_settings()`)

## 7. Update command templates to reference settings

- [x] 7.1 In `commands/judospec/research.md.hbs`, update the Task Management Protocol section to reference `max_iterations` and `max_concurrent` from `.claude/settings.json` with stated defaults
- [x] 7.2 In `commands/judospec/resume.md.hbs`, update the Task Management Protocol section with the same settings references

## 8. Update specs and state

- [x] 8.1 Mark WIP #1 as completed in `openspec/state.md`
- [x] 8.2 Update `workflow-settings-config` spec status from WIP to DONE in `openspec/state.md` Spec Status table (with note about `default_timeout` being aspirational)
