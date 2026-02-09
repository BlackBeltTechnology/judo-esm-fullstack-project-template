## Context

`.claude/settings.json` is generated into every JUDO project with 5 configuration sections (workflow, agents, logging, integration, permissions). Currently, **no hook or script reads these values** — they are decorative. The `judospec_registry.py` module is already imported by all hooks, making it the natural home for a shared `load_settings()` utility.

Key constraints:
- Hooks are Python scripts that execute as subprocesses — no persistent in-memory state between invocations
- Settings file may not exist (new projects before first build) — all reads must fail gracefully
- Hooks must exit 0 on success — settings failures must never block the workflow
- `agents.default_timeout` cannot be hook-enforced (Claude Code provides no timeout API to hooks)

## Goals / Non-Goals

**Goals:**
- Make every setting in `settings.json` either consumed or explicitly marked aspirational
- Add `load_settings()` to `judospec_registry.py.hbs` so all hooks share one loader
- Wire 4 hooks to read specific settings with safe defaults
- Wire 2 command templates to reference settings values in their prompt text
- Configure Python logging level from settings instead of hardcoded DEBUG

**Non-Goals:**
- Adding new settings keys (only consuming existing ones)
- Making `agents.default_timeout` functional (impossible with current Claude Code hook API)
- Building a settings validation or migration system
- Adding a settings UI or CLI editor

## Decisions

### D1: Settings loader location — `judospec_registry.py` vs new module

Add `load_settings()` to the existing `judospec_registry.py.hbs` module.

**Why not a separate `judospec_settings.py`?** Every hook already imports from `judospec_registry`. Adding to the existing module means zero import changes across 4 hooks. The function is ~20 lines — not enough to justify a new module.

### D2: Caching strategy — per-invocation read

Each hook invocation calls `load_settings()` which reads and parses `settings.json` once. No cross-invocation caching (hooks are subprocesses — no shared memory).

**Why acceptable?** Reading a <1KB JSON file from disk is ~0.1ms. Hooks fire at most once per tool use. The overhead is negligible.

### D3: `<supervision>` XML element format

`format-agent-decision.py` will append a `<supervision>` element to the existing `<agent_result>` XML:

```xml
<agent_result>
  <agent>judo-model-researcher</agent>
  <status>complete</status>
  ...
  <supervision level="0" stop_on_error="true"/>
</agent_result>
```

**Why as attribute instead of nested elements?** The supervision data is metadata about the result, not a separate entity. Attributes keep the XML compact. The orchestrator can check `level` to decide whether to pause.

### D4: Auto-commit implementation in phase-complete and archive hooks

Both hooks will call `git add -A && git commit -m "..."` via `subprocess.run()` when `integration.version_control.auto_commit` is `true`.

**Commit message format:**
- phase-complete: `judospec: phase complete — <change_id> (<phase>)`
- archive: `judospec: archived — <change_id>`

**Why `git add -A`?** Phase completion involves multiple files. Selective add would require the hook to know which files changed — the `files_touched` registry column tracks this, but it may be incomplete (e.g., model-designer CLI mutations). `git add -A` is safe because the hook only runs at explicit phase boundaries, and `.gitignore` protects unintended files.

**Safety:** If git fails (not a repo, nothing to commit), the hook logs a warning and continues. Auto-commit never blocks the workflow.

### D5: Logging level configuration

All hooks will call `load_settings()` at startup and configure Python's root logger level accordingly:

```python
settings = load_settings()
logging.getLogger().setLevel(getattr(logging, settings["logging"]["level"].upper(), logging.INFO))
```

Current hardcoded `logging.basicConfig(level=logging.DEBUG)` in `judospec_registry.py` will change to `logging.INFO` default, overridable by settings.

### D6: Command template references to max_iterations / max_concurrent

The `research.md.hbs` and `resume.md.hbs` Task Management Protocol sections will reference settings values in their prompt text:

```markdown
**Iteration limit:** Respect the configured max_iterations (default: 20) from .claude/settings.json
**Concurrency:** Spawn at most max_concurrent agents (default: 3) from .claude/settings.json
```

These are advisory — the command prompt instructs the orchestrating agent to read settings, but cannot enforce it. This is the best available mechanism since commands can't execute code before spawning agents.

### D7: Mark `agents.default_timeout` as aspirational

Add a JSON comment (not possible in JSON — use a companion `_comment` field) or document in the spec that this field is aspirational. Since JSON doesn't support comments, the spec will document it and the settings.json structure stays unchanged.

## Risks / Trade-offs

**[Risk: auto-commit captures unintended changes]** → Mitigated by `.gitignore` and explicit phase boundary timing. Users who set `auto_commit: true` opt into this behavior. If needed, they can set it to `false`.

**[Risk: logging level change hides useful debug output]** → Intentional. DEBUG is too verbose for production use. Users can set `logging.level: "debug"` to restore it. Default changes from DEBUG to INFO (or whatever settings.json says).

**[Risk: `<supervision>` element breaks existing orchestrator parsing]** → Low risk. The element is additive — existing parsers ignore unknown elements. The orchestrator's XML parsing uses regex, not strict XML parsing, so extra elements are harmless.
