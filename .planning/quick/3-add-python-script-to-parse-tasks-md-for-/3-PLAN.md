---
phase: quick-3
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
autonomous: true
must_haves:
  truths:
    - "parse_tasks.py script parses tasks.md YAML and outputs structured JSON for TaskCreate/TaskUpdate"
    - "apply.md Step 4 calls the external script instead of inline Python"
    - "Script is registered in fullstack-project.yaml with conditionExpression shouldGenerateAgentCli()"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs"
      provides: "Standalone tasks.md YAML parser"
      exports: ["main"]
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"
      provides: "Template registration for parse_tasks.py"
      contains: "parse_tasks.py"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"
      provides: "Updated Step 4 calling external script"
      contains: "parse_tasks.py"
  key_links:
    - from: "apply.md.hbs Step 4"
      to: "parse_tasks.py.hbs"
      via: "python3 $CLAUDE_PROJECT_DIR/.claude/scripts/parse_tasks.py --change <change-id>"
      pattern: "parse_tasks\\.py.*--change"
---

<objective>
Extract the inline Python YAML parser from apply.md.hbs Step 4 into a standalone `parse_tasks.py.hbs` script, register it in fullstack-project.yaml, and update apply.md.hbs to call the external script.

Purpose: The inline Python in Step 4 is fragile, hard to test, and duplicates logic. Moving it to a proper script follows the pattern established by get_tasks.py, add-spec.py, and judospec_registry.py. The external script can also be reused by other skills (resume, backpropagation) that need to parse tasks.md.

Output: New parse_tasks.py.hbs script, updated fullstack-project.yaml registration, updated apply.md.hbs Step 4.
</objective>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/get_tasks.py.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
</context>

<tasks>

<task type="auto">
  <name>Task 1: Create parse_tasks.py.hbs script</name>
  <files>judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs</files>
  <action>
Create a new Python script template at `.claude/scripts/parse_tasks.py.hbs` following the established pattern from `get_tasks.py.hbs` and `add-spec.py.hbs`.

**Script interface:**
- CLI: `python3 parse_tasks.py --change <change-id>`
- Reads `judospec/changes/<change-id>/tasks.md` relative to CWD
- Outputs JSON to stdout, errors to stderr with JSON error format (matching get_tasks.py pattern)

**Parsing logic (extract and improve from apply.md.hbs Step 4 lines 216-251):**
1. Read tasks.md file content
2. Extract YAML from markdown code fence: regex `\`\`\`ya?ml\n(.*?)\`\`\`` with re.DOTALL
3. If no code fence found, use entire content as YAML text
4. Parse task entries using line-based YAML parser (same approach as current inline code):
   - `- id:` starts a new task entry
   - Parse `subject`, `agent`, `description`, `blockedBy` fields
   - `blockedBy: []` -> empty list; `blockedBy: [T1, T2]` -> list of strings
5. Detect `has_finalize` flag: `any(t['id'] == 'T-FINALIZE' for t in tasks)`

**activeForm derivation** (new feature not in inline code):
For each task, derive an `activeForm` from the `subject` field for use in TaskCreate calls:
- If subject starts with a verb (Implement, Add, Create, Update, Remove, Fix, Configure, Migrate, Refactor, Extend, Write, Design, Build, Test, Validate, Deploy, Set up, Define, Integrate, Enable, Disable), convert to gerund form:
  - "Implement X" -> "Implementing X"
  - "Add X" -> "Adding X"
  - "Create X" -> "Creating X"
  - "Set up X" -> "Setting up X"
  - etc.
- If no recognized verb prefix, prepend "Working on " to the subject
- Store as `activeForm` field in each task dict

**Output JSON format:**
```json
{
  "tasks": [
    {
      "id": "T1",
      "subject": "Add Customer entity",
      "agent": "judo-model-designer",
      "description": "...",
      "blockedBy": [],
      "activeForm": "Adding Customer entity"
    }
  ],
  "has_finalize": true,
  "task_count": 3
}
```

**Error JSON format (to stderr, exit 1):**
```json
{
  "error": "tasks_not_found",
  "message": "tasks.md not found at judospec/changes/<change-id>/tasks.md",
  "change_id": "<change-id>"
}
```

**Template header:**
Use `{{model.name}}` in the docstring (same pattern as get_tasks.py.hbs line 29: `Project: {{model.name}}`).

**Important:** Use `#!/usr/bin/env python3` shebang. Only stdlib imports (json, re, sys, argparse, pathlib). No external dependencies. Include type hints. Follow the defensive parsing style of get_tasks.py.hbs.
  </action>
  <verify>
Visually verify the script has: argparse with --change, YAML parsing from code fence, activeForm derivation, JSON output with tasks/has_finalize/task_count, error handling with JSON error output. Verify it only uses stdlib imports.
  </verify>
  <done>parse_tasks.py.hbs exists with --change CLI, parses tasks.md YAML from code fences, derives activeForm from subject verbs, outputs structured JSON matching the specified format, handles errors with JSON error responses.</done>
</task>

<task type="auto">
  <name>Task 2: Register script in fullstack-project.yaml and update apply.md.hbs Step 4</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
  </files>
  <action>
**Part A: Register in fullstack-project.yaml**

Add a new entry in the `# JUDOSPEC - Scripts` section (after the existing `get_tasks.py` entry at ~line 1239-1244), following the exact same pattern:

```yaml
  - name: .claude/scripts/parse_tasks.py
    pathExpression: "'.claude/scripts/parse_tasks.py'"
    templateName: .claude/scripts/parse_tasks.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

**Part B: Update apply.md.hbs Step 4**

Replace the inline Python block in Step 4 (lines 215-251, the entire ```bash python3 -c "..." ``` block) with a call to the external script:

```bash
python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/parse_tasks.py" --change <change-id>
```

Keep the surrounding prose text about "Replace `<change-id>` with the actual resolved change ID from Step 2."

Keep the instructions that follow the parsing (lines 257-264 about TaskCreate calls and wiring blockedBy via TaskUpdate) but update them to reference the new JSON output format:
- Each task in the output now includes `activeForm` directly -- use it in TaskCreate calls instead of deriving it manually.
- The `has_finalize` and `task_count` fields are at the top level of the JSON output.

Also update the Step 4 heading description at line 211 from "Parse tasks.md and Create Task Entries" to keep the same heading (it still does both), but update the prose to mention the script call.

Update the TaskCreate instruction (around line 257-261) to say:
"For each task in the parsed output:
1. Call `TaskCreate` with:
   - `subject`: from the task's `subject` field
   - `description`: Include the `agent` name and any task-specific context from the `description` field
   - `activeForm`: from the task's `activeForm` field (pre-computed by the parser script)"

This removes the old manual "(e.g., "Implementing customer entity" for "Implement customer entity")" guidance since the script now handles it.
  </action>
  <verify>
1. Verify fullstack-project.yaml has the parse_tasks.py entry with conditionExpression: "#shouldGenerateAgentCli()"
2. Verify apply.md.hbs Step 4 references `parse_tasks.py --change` instead of inline `python3 -c "..."`
3. Verify the inline Python block (the ~35-line python3 -c block) is fully removed from apply.md.hbs
4. Verify the TaskCreate instructions reference `activeForm` from parsed output
  </verify>
  <done>parse_tasks.py registered in fullstack-project.yaml with correct conditionExpression. apply.md.hbs Step 4 calls external script via `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/parse_tasks.py" --change <change-id>`. No inline Python YAML parser remains in Step 4. TaskCreate instructions reference activeForm from parsed JSON.</done>
</task>

</tasks>

<verification>
1. `parse_tasks.py.hbs` exists at `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs`
2. `fullstack-project.yaml` contains a `parse_tasks.py` entry with `conditionExpression: "#shouldGenerateAgentCli()"`
3. `apply.md.hbs` Step 4 uses `parse_tasks.py --change` instead of inline Python
4. No `python3 -c "` block remains in Step 4 of apply.md.hbs (the inline YAML parser is gone)
5. `mvn clean install` from the project root succeeds (templates compile)
</verification>

<success_criteria>
- parse_tasks.py.hbs is a proper standalone script following established patterns (get_tasks.py.hbs style)
- Script accepts --change argument, parses tasks.md YAML, outputs JSON with tasks/has_finalize/task_count/activeForm
- Script is registered in fullstack-project.yaml with correct conditionExpression
- apply.md.hbs Step 4 delegates to the external script instead of inline Python
- Maven build passes
</success_criteria>
