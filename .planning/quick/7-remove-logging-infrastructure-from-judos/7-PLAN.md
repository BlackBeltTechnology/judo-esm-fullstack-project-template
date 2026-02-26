---
phase: quick-7
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  - judo-esm-fullstack-project-template-root/src/main/resources/gitignore
  - judo-esm-fullstack-project-template-root/src/main/resources/judospec/.logs/.gitkeep
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/strip.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/whole_model.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive_change.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase_complete.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/format_agent_decision.py.hbs
autonomous: true
requirements: [QUICK-7]

must_haves:
  truths:
    - "No file-based logging exists in any JUDOSPEC template"
    - "judospec/.logs/ folder is not created by the template"
    - "Mermaid hooks still use try/except and report errors to stderr"
    - "Python logging module is not imported in hooks that only used it for settings-driven log levels"
    - "judospec_registry.py logger is replaced with stderr prints for retry debugging"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/strip.py.hbs"
      provides: "Mermaid stripping without file logging"
      contains: "print.*file=sys.stderr"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/whole_model.py.hbs"
      provides: "Whole model diagram generation without file logging"
      contains: "print.*file=sys.stderr"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs"
      provides: "Registry module without Python logging module"
  key_links:
    - from: "judospec_registry.py.hbs DEFAULT_SETTINGS"
      to: "load_settings() consumers"
      via: "deep merge"
      pattern: "workflow.*max_concurrent"
---

<objective>
Remove all project logging infrastructure from JUDOSPEC templates.

Purpose: The user has their own monitoring tool for mermaid hooks. File-based logging to judospec/.logs/ is unnecessary overhead. Python logging module usage in hooks that configure it from settings but never use a FileHandler is dead weight.
Output: Clean templates with errors going to stderr instead of log files, no judospec/.logs/ folder creation.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@.planning/STATE.md
</context>

<tasks>

<task type="auto">
  <name>Task 1: Remove file-based logging from mermaid hooks and registry module</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/strip.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/whole_model.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs
  </files>
  <action>
    **strip.py.hbs:**
    1. Delete the entire `log_error()` function (lines 51-60) which writes to `judospec/.logs/mermaid-hooks.log`
    2. Replace ALL `log_error(...)` calls with `print(..., file=sys.stderr)` -- there are calls at lines 178, 218, 239, 241, 260, 315, 326, 337, 386. Keep the same message strings.
    3. Remove `from datetime import datetime` ONLY if no other code uses it (it IS used by `append_to_visual_changelog` for timestamps, so KEEP it)
    4. Remove `from pathlib import Path` ONLY if no other code uses it (it IS used elsewhere, so KEEP it)
    5. The `main()` try/except already prints to stderr on line 327 -- keep that pattern. Just remove the `log_error` call on line 326

    **whole_model.py.hbs:**
    1. Delete the entire `log_error()` function (lines 44-53) which writes to `judospec/.logs/mermaid-hooks.log`
    2. Replace ALL `log_error(...)` calls with `print(..., file=sys.stderr)` -- there are calls at lines 204, 209, 214, 217, 248, 280, 285, 295, 306. Keep the same message strings.
    3. Remove `from datetime import datetime` ONLY if no other code uses it (it IS used by `write_model_overview` for timestamps, so KEEP it)
    4. The `main()` try/except already prints to stderr on line 249 -- keep that pattern. Just remove the `log_error` call on line 248
    5. Remove the `traceback` import ONLY if no longer used -- check: it's used in `main()` for `traceback.format_exc()` in the stderr print, so KEEP it

    **judospec_registry.py.hbs:**
    1. Remove `import logging` (line 17)
    2. Remove the 3-line `logging.basicConfig(...)` block (lines 27-29)
    3. Remove `logger = logging.getLogger(__name__)` (line 30)
    4. Remove the `"logging"` dict from `DEFAULT_SETTINGS` (lines 48-51 -- the `"logging": {"level": "info", "directory": "judospec/.logs"}` entry). Keep the `"workflow"` entry intact. Remove trailing comma if needed for valid Python.
    5. Replace ALL `logger.xxx(...)` calls with `print(..., file=sys.stderr)`:
       - `logger.warning(...)` -> `print(f"Warning: ...", file=sys.stderr)` (lines 84, 86, 148, 259)
       - `logger.error(...)` -> `print(f"Error: ...", file=sys.stderr)` (lines 156, 267)
       - `logger.debug(...)` -> remove entirely (lines 143, 194, 226, 383, 400) -- debug messages are noise for stderr
       - `logger.info(...)` -> `print(..., file=sys.stderr)` (lines 222, 355, 458, 481, 555, 588) -- keep informational messages as they provide useful operational feedback
    6. The `load_settings()` function stays (still needed for workflow settings by other consumers). Only the logging defaults and logger references are removed.
  </action>
  <verify>
    Grep for `log_error`, `import logging`, `logger\.`, `judospec/.logs` in the 3 modified files -- zero matches expected (except `judospec/.logs` may still appear as a comment or string if I missed one -- verify).
    Grep for `file=sys.stderr` to confirm stderr pattern is used.
    Verify `DEFAULT_SETTINGS` still has `workflow` key but no `logging` key.
  </verify>
  <done>
    strip.py.hbs and whole_model.py.hbs have no log_error() function and no file-based logging -- all errors go to stderr.
    judospec_registry.py.hbs has no Python logging module usage and no logging settings in DEFAULT_SETTINGS.
    All three files still function correctly: try/except patterns preserved, timestamps preserved where needed.
  </done>
</task>

<task type="auto">
  <name>Task 2: Remove logging configuration from lifecycle/registry hooks and format_agent_decision</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/archive_change.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/lifecycle/phase_complete.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/register_change.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/format_agent_decision.py.hbs
  </files>
  <action>
    **archive_change.py.hbs:**
    1. Remove `import logging` (line 20)
    2. Remove `load_settings` from the import line (line 33): change `from judospec_registry import archive_change, load_settings` to `from judospec_registry import archive_change`
    3. Remove the entire logging configuration block in `main()` (lines 79-84):
       ```python
       # Load settings and configure logging
       settings = None
       if REGISTRY_AVAILABLE:
           settings = load_settings()
           log_level = settings["logging"]["level"].upper()
           logging.getLogger().setLevel(getattr(logging, log_level, logging.INFO))
       ```
       Delete all 5 lines (the comment + settings = None + if block). The `settings` variable is not used anywhere else in this file.

    **phase_complete.py.hbs:**
    1. Remove `import logging` (line 22)
    2. Remove `load_settings` from the import line (line 36): change `from judospec_registry import ensure_registry, execute_with_retry, load_settings` to `from judospec_registry import ensure_registry, execute_with_retry`
    3. Remove the entire logging configuration block in `main()` (lines 128-133):
       ```python
       # Load settings and configure logging
       settings = None
       if REGISTRY_AVAILABLE:
           settings = load_settings()
           log_level = settings["logging"]["level"].upper()
           logging.getLogger().setLevel(getattr(logging, log_level, logging.INFO))
       ```
       Delete all 5 lines. The `settings` variable is not used anywhere else in this file.

    **register_change.py.hbs:**
    1. Remove `load_settings` from the import line (line 42): change `from judospec_registry import ensure_registry, load_settings, upsert_change` to `from judospec_registry import ensure_registry, upsert_change`
    2. Remove the `import logging` (line 229 -- inside main())
    3. Remove the 3 lines that load settings and configure logging (lines 231-233):
       ```python
       settings = load_settings()
       log_level = settings["logging"]["level"].upper()
       logging.getLogger().setLevel(getattr(logging, log_level, logging.INFO))
       ```

    **format_agent_decision.py.hbs:**
    1. Remove `import logging` (line 16)
    2. Remove `logging.basicConfig(level=logging.INFO, format='%(levelname)s: %(message)s')` (line 23)
    3. Remove `log = logging.getLogger(__name__)` (line 24)
    4. Replace `log.warning(...)` on line 48 with `print("Warning: Transcript unreadable: %s" % e, file=sys.stderr)`
    5. Replace `log.info(...)` on line 143 with `print(f"No transcript path for {agent_type}, skipping validation", file=sys.stderr)`
    6. Replace `log.info(...)` on line 161 with `print(f"Validation warnings for {agent_type}: {warnings}", file=sys.stderr)`
  </action>
  <verify>
    Grep for `import logging`, `load_settings`, `log_level`, `logger`, `log\.` across all 4 modified files -- zero matches expected.
    Grep for `settings\["logging"\]` across the entire .claude/ tree -- zero matches expected.
  </verify>
  <done>
    archive_change.py.hbs, phase_complete.py.hbs, register_change.py.hbs: no Python logging import, no load_settings import (for the hooks that only used it for logging), no settings-driven log level configuration.
    format_agent_decision.py.hbs: no Python logging module, uses stderr prints for warnings/info.
    All hooks still function correctly: try/except patterns preserved, registry operations unchanged.
  </done>
</task>

<task type="auto">
  <name>Task 3: Remove judospec/.logs/ folder creation and gitignore entries</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    judo-esm-fullstack-project-template-root/src/main/resources/gitignore
    judo-esm-fullstack-project-template-root/src/main/resources/judospec/.logs/.gitkeep
  </files>
  <action>
    **fullstack-project.yaml:**
    Remove the entire judospec/.logs/.gitkeep registration block (lines 1233-1239):
    ```yaml
      # JUDOSPEC - Log directory (only when enableAgentCli=true)
      - name: judospec/.logs/.gitkeep
        pathExpression: "'judospec/.logs/.gitkeep'"
        templateName: judospec/.logs/.gitkeep
        actorTypeBased: false
        copy: true
        conditionExpression: "#shouldGenerateAgentCli()"
    ```
    Remove all 7 lines (comment + 6 YAML fields). Ensure no blank line gap is left (or leave a single blank line to match surrounding formatting).

    **gitignore:**
    Remove lines 69-70:
    ```
    # JUDOSPEC agent logs (per-session log files)
    judospec/.logs/*.log
    ```
    Remove both the comment and the pattern line.

    **judospec/.logs/.gitkeep:**
    Delete this file entirely. It is the template source file that gets copied to consumer projects.
  </action>
  <verify>
    Grep for `.logs` across fullstack-project.yaml -- zero matches.
    Grep for `.logs` across gitignore -- zero matches.
    Verify the .gitkeep file no longer exists: `ls judo-esm-fullstack-project-template-root/src/main/resources/judospec/.logs/.gitkeep` should fail.
    Grep for `judospec/.logs` across the entire `src/main/resources/` tree -- zero matches expected (after Tasks 1+2+3 complete).
  </verify>
  <done>
    fullstack-project.yaml no longer registers judospec/.logs/.gitkeep.
    gitignore no longer has judospec/.logs/*.log pattern.
    The .gitkeep template file is deleted.
    Consumer projects generated from this template will not have a judospec/.logs/ directory.
  </done>
</task>

</tasks>

<verification>
After all 3 tasks complete:
1. `grep -r "judospec/.logs" judo-esm-fullstack-project-template-root/src/main/resources/` -- zero matches
2. `grep -r "log_error" judo-esm-fullstack-project-template-root/src/main/resources/` -- zero matches
3. `grep -r "import logging" judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/` -- zero matches
4. `grep -r "import logging" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` -- zero matches
5. `grep -r 'settings\["logging"\]' judo-esm-fullstack-project-template-root/src/main/resources/` -- zero matches
6. Verify format_agent_decision.py.hbs has no `import logging` or `log.` references
7. Verify judospec_registry.py.hbs DEFAULT_SETTINGS has `workflow` but not `logging`
8. Verify mermaid hooks still have `try/except` with `print(..., file=sys.stderr)` for error handling
</verification>

<success_criteria>
- Zero references to `judospec/.logs` anywhere in template sources
- Zero `log_error()` functions or calls
- Zero `import logging` in hooks (format_agent_decision, archive_change, phase_complete, register_change)
- Zero `import logging` or `logger` in judospec_registry.py.hbs
- Zero `settings["logging"]` references
- All error paths still report to stderr via `print(..., file=sys.stderr)`
- `load_settings()` function preserved in registry (still serves workflow settings)
- Mermaid hooks still wrap main in try/except with exit(0)
</success_criteria>

<output>
After completion, create `.planning/quick/7-remove-logging-infrastructure-from-judos/7-SUMMARY.md`
</output>
