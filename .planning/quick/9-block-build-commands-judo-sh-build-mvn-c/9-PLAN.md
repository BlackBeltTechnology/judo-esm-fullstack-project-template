---
phase: quick-9
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_researcher_guard.py.hbs
autonomous: true
requirements: [QUICK-9]
must_haves:
  truths:
    - "Build commands (mvn, judo.sh) are explicitly blocked with a clear error message before reaching the whitelist check"
    - "Docstrings in both guard hooks mention build command blocking"
    - "Existing whitelist behavior is unchanged for allowed commands"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs"
      provides: "Frontend researcher guard with explicit build blocking"
      contains: "BUILD_COMMANDS"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_researcher_guard.py.hbs"
      provides: "Backend researcher guard with explicit build blocking"
      contains: "BUILD_COMMANDS"
  key_links:
    - from: "validate_bash_command()"
      to: "BUILD_COMMANDS tuple"
      via: "early return block before whitelist check"
      pattern: "BUILD_COMMANDS"
---

<objective>
Add explicit build command blocking to frontend and backend researcher guard hooks.

Purpose: Currently `mvn` and `judo.sh` are implicitly blocked by not being in the whitelist, but there is no clear error message explaining why build commands are forbidden. Adding an explicit early check with a descriptive block message makes the guard behavior self-documenting and gives researchers a clear explanation when build commands are attempted.

Output: Updated guard hooks with explicit build blocking and updated docstrings.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_researcher_guard.py.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Add explicit build command blocking to both researcher guard hooks</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_researcher_guard.py.hbs
  </files>
  <action>
In BOTH files, make two changes:

1. **Update the docstring** (lines 2-15): Add a bullet point after the existing list:
   `- Blocks build commands (mvn, judo.sh build) with explicit error message`

2. **Add a BUILD_COMMANDS tuple** as a module-level constant, placed right after ALLOWED_BASH_PREFIXES:
   ```python
   # Build commands that must never run in researcher agents
   BUILD_COMMANDS = ("mvn", "judo.sh", "./judo.sh")
   ```

3. **Add an explicit build command check** inside `validate_bash_command()`, AFTER the `check_bash_model_access(command)` call and BEFORE the pipe-splitting logic (i.e., insert between current line 55 and line 57 in both files). The check should:
   - Get the first word of the raw command (split on whitespace)
   - Strip any path prefix (rsplit on "/")
   - Check if the first word is in BUILD_COMMANDS OR if the command contains "judo.sh"
   - If matched, call `block_response("Build commands are not allowed in researcher agents. Researchers are read-only and must not trigger builds. {GUIDANCE}")`

The check needs to handle: `mvn clean install`, `./judo.sh build`, `judo.sh build`, `/path/to/judo.sh build`.

Keep all other logic untouched. The whitelist check after this point still works as a fallback for any other non-whitelisted command.
  </action>
  <verify>
    Visually confirm both files have:
    - Updated docstring mentioning build command blocking
    - BUILD_COMMANDS tuple defined
    - Early block check in validate_bash_command() before pipe splitting
    - Existing whitelist logic unchanged

    Run: `python3 -c "import ast; ast.parse(open('judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_researcher_guard.py.hbs').read()); print('frontend OK')"` and same for backend to confirm valid Python syntax.
  </verify>
  <done>
    Both guard hooks explicitly block mvn and judo.sh commands with a clear "Build commands are not allowed in researcher agents" message, triggered before reaching the whitelist fallback. Docstrings document this behavior.
  </done>
</task>

</tasks>

<verification>
- Both files parse as valid Python (ast.parse succeeds)
- BUILD_COMMANDS tuple present in both files
- Docstring updated in both files
- validate_bash_command() has explicit build check before whitelist logic
- Existing ALLOWED_BASH_PREFIXES and judo-cli.jar logic unchanged
</verification>

<success_criteria>
- `mvn clean install` would be blocked with explicit "Build commands are not allowed" message
- `./judo.sh build` would be blocked with explicit "Build commands are not allowed" message
- `ls`, `cat`, `grep` and other whitelisted commands still pass through normally
- `java -jar judo-cli.jar` commands still work as before
</success_criteria>

<output>
After completion, create `.planning/quick/9-block-build-commands-judo-sh-build-mvn-c/9-SUMMARY.md`
</output>
