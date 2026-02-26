---
phase: quick-8
plan: 1
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scaffold_mini_apply.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_quick_state.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
autonomous: true
requirements: [QUICK-8]

must_haves:
  truths:
    - "Mini-apply Step 1 calls scaffold_mini_apply.py instead of inline mkdir + python3 -c"
    - "Mini-apply Step 2 references scaffold_mini_apply.py output (proposal.md) instead of inline content template"
    - "Mini-apply Step 6 calls update_quick_state.py instead of inline file creation"
    - "Mini-apply Step 7 calls update_quick_state.py --archive instead of inline python3 -c for registry UPDATE"
    - "Both new scripts are registered in fullstack-project.yaml with conditionExpression"
  artifacts:
    - path: ".claude/scripts/scaffold_mini_apply.py"
      provides: "Directory creation, registry registration, proposal.md template generation"
      exports: ["main"]
    - path: ".claude/scripts/update_quick_state.py"
      provides: "Quick-state.md row append and archive registry update"
      exports: ["main"]
  key_links:
    - from: "AGENTS.md.hbs"
      to: ".claude/scripts/scaffold_mini_apply.py"
      via: "python3 .claude/scripts/scaffold_mini_apply.py --slug <slug> --title <title>"
      pattern: "scaffold_mini_apply\\.py"
    - from: "AGENTS.md.hbs"
      to: ".claude/scripts/update_quick_state.py"
      via: "python3 .claude/scripts/update_quick_state.py --slug <slug>"
      pattern: "update_quick_state\\.py"
---

<objective>
Extract all inline file creation and Python one-liners from the AGENTS.md.hbs mini-apply section into two standalone scripts, enforcing the zero-inline-Python convention.

Purpose: Three mini-apply steps (1, 2, 6) plus the archive step (7) contain inline Python and file creation that violates the established convention. Extracting to scripts makes them testable, consistent with the rest of the codebase, and reduces AGENTS.md.hbs complexity.

Output: Two new .hbs scripts + updated AGENTS.md.hbs + YAML registration
</objective>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_task_status.py.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/add_spec.py.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Create scaffold_mini_apply.py.hbs and update_quick_state.py.hbs scripts</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scaffold_mini_apply.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_quick_state.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  </files>
  <action>
Create two new Python scripts following the exact patterns of existing scripts (update_task_status.py.hbs, add_spec.py.hbs):

**scaffold_mini_apply.py.hbs:**
- Docstring with `Project: {{model.name}}` template variable (same as other .hbs scripts)
- `#!/usr/bin/env python3`
- argparse CLI with `--slug` (required), `--title` (required), `--description` (optional, for proposal scope line)
- Imports: `argparse, sys, os, pathlib.Path, datetime`
- Import from judospec_registry: `from judospec_registry import upsert_change` using the standard sys.path.insert pattern (see update_task_status.py.hbs -- it does NOT import from registry, but add_spec.py.hbs style: look at how other scripts that need judospec_registry do the import). Actually, use the approach from the AGENTS.md.hbs inline code: `sys.path.insert(0, os.path.join(os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd()), '.claude', 'scripts'))` then `from judospec_registry import upsert_change`
- Step 1: Create directory `judospec/quick/<slug>/` via `Path.mkdir(parents=True, exist_ok=True)`
- Step 2: Call `upsert_change(change_id=slug, session_uuid=f'mini-apply-{slug}', active_phase='mini-apply', last_command='mini-apply', status='active')`
- Step 3: Write `judospec/quick/<slug>/proposal.md` with the template content currently in AGENTS.md.hbs Step 2 (the markdown template with Tasks table, Acceptance Criteria section). Use f-string with `{title}`, `{description}`, ISO-8601 date from `datetime.date.today().isoformat()`. Leave task rows and acceptance criteria as placeholders (`<task description>`, `<agent-name>`, `<criterion 1>`, `<criterion 2>`) -- the LLM fills these in after the script runs.
- Print summary: "Scaffolded mini-apply: <slug>" with directory path and files created
- Return 0 on success, 1 on error

**update_quick_state.py.hbs:**
- Docstring with `Project: {{model.name}}`
- `#!/usr/bin/env python3`
- argparse CLI with `--slug` (required), `--description` (required), `--status` (required, choices: complete/failed), `--archive` (optional flag -- when present, also updates registry to archived status)
- Import from judospec_registry: `ensure_registry, execute_with_retry` (same sys.path.insert pattern)
- Read `judospec/quick-state.md`: if file does not exist, create it with the header (# Quick Changes table header with columns: #, Slug, Description, Date, Status, Directory)
- Parse existing rows to find the next row number (count existing data rows + 1)
- Append a new row: `| {next_num} | {slug} | {description} | {date} | {status} | [{slug}](./quick/{slug}/) |`
- If `--archive` flag is set, also execute the registry UPDATE to set `active_phase='mini-apply-complete'`, `status='archived'` for the change matching `change_id=slug AND status='active'` -- same SQL as currently in AGENTS.md.hbs Step 7 inline Python
- Print result: "Updated quick-state.md: <slug> -> <status>"
- Return 0 on success, 1 on error

**fullstack-project.yaml:**
Add two new entries in the "JUDOSPEC - Scripts" section (after the existing `update_settings.py` entry, around line 1211), following the exact same pattern as other script entries:

```yaml
  - name: .claude/scripts/scaffold_mini_apply.py
    pathExpression: "'.claude/scripts/scaffold_mini_apply.py'"
    templateName: .claude/scripts/scaffold_mini_apply.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

  - name: .claude/scripts/update_quick_state.py
    pathExpression: "'.claude/scripts/update_quick_state.py'"
    templateName: .claude/scripts/update_quick_state.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```
  </action>
  <verify>
Verify both files exist and have correct structure:
- `grep -c "argparse" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scaffold_mini_apply.py.hbs` returns 1+
- `grep -c "argparse" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_quick_state.py.hbs` returns 1+
- `grep -c "scaffold_mini_apply" judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` returns 2+ (name + templateName)
- `grep -c "update_quick_state" judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` returns 2+
- `grep "model.name" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scaffold_mini_apply.py.hbs` confirms Handlebars template variable present
  </verify>
  <done>Both scripts exist with argparse CLI, judospec_registry imports, and correct functionality. Both registered in fullstack-project.yaml with conditionExpression.</done>
</task>

<task type="auto">
  <name>Task 2: Update AGENTS.md.hbs mini-apply to call scripts instead of inline code</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
  </files>
  <action>
Replace four inline code blocks in the Mini-Apply Execution section of AGENTS.md.hbs:

**Step 1 (lines ~78-103):** Replace the entire `mkdir -p` command AND the `python3 -c "..."` inline registry block with a single script call:

```bash
python3 .claude/scripts/scaffold_mini_apply.py --slug <slug> --title "<title>" --description "<1-2 sentence scope>"
```

Where `<slug>` is the kebab-case identifier, `<title>` is the human-readable change title, and `<description>` is the scope line. Update the surrounding prose to explain that this script creates the directory, registers in the registry, AND generates the proposal.md template.

**Step 2 (lines ~105-131):** Remove the entire "Create `judospec/quick/<slug>/proposal.md` with the following format:" section and the inline markdown template. Replace with instructions to:
1. Open `judospec/quick/<slug>/proposal.md` (created by scaffold_mini_apply.py in Step 1)
2. Fill in the task table rows and acceptance criteria based on the user's request
3. Keep the Constraints list (max 2 tasks, single agent per task, verifiable criteria)

The proposal.md template content now lives in scaffold_mini_apply.py, not in AGENTS.md.hbs.

**Step 6 (lines ~165-177):** Replace the entire inline "create if it does not exist" file format block with:

```bash
python3 .claude/scripts/update_quick_state.py --slug <slug> --description "<short description>" --status <complete/failed>
```

Remove the inline markdown format template entirely. The script handles file creation, header generation, and row appending.

**Step 7 (lines ~183-199):** Replace the inline `python3 -c "..."` registry UPDATE block with:

```bash
python3 .claude/scripts/update_quick_state.py --slug <slug> --description "<short description>" --status complete --archive
```

This combines the quick-state update AND archive registry update into one call. Actually, since Step 6 already called update_quick_state.py without --archive, Step 7 should ONLY do the archive part. Better approach: Remove the Step 6 call entirely and make Step 7 the single call with --archive. OR: keep them separate -- Step 6 updates quick-state.md, Step 7 archives. Let me reconsider:

The cleanest approach: Step 6 calls `update_quick_state.py --slug <slug> --description "<desc>" --status <status>` (updates quick-state.md). Step 7 calls `python3 .claude/scripts/update_quick_state.py --slug <slug> --archive` for the registry archive only. But that requires --description and --status to be optional when --archive is used alone.

Simplest approach (preferred): Merge Step 6 quick-state.md update + Step 7 registry archive into a single Step 7 call:
```bash
python3 .claude/scripts/update_quick_state.py --slug <slug> --description "<short description>" --status <complete/failed> --archive
```
This does both: appends to quick-state.md AND archives in registry. Step 6 heading changes to just say "Display Completion Summary" or merges into Step 7. Keep the existing step numbering but move the quick-state update into Step 7.

Actually, preserve the existing step structure. Step 6 heading says "Update Quick State" and calls the script. Step 7 heading says "Display Completion Summary" and calls the script with --archive. Make --description and --status optional when --archive is given alone (defaults to looking up from quick-state.md or just doing the archive).

FINAL DECISION: Keep it simple. Step 6 calls `update_quick_state.py --slug <slug> --description "<desc>" --status <status>`. Step 7 inline python3 -c block is replaced with a simpler one-line call: `python3 -c "..."` that just does the archive UPDATE. Wait, that violates the convention again.

CLEANEST: Make update_quick_state.py handle both in one invocation. Step 6 AND Step 7 merge into Step 6 with `--archive` flag. Step 7 becomes just the completion summary output (the text display part that has no Python). Renumber if needed or just combine.

IMPLEMENTATION:
- Step 6 calls: `python3 .claude/scripts/update_quick_state.py --slug <slug> --description "<short description>" --status <complete/failed> --archive`
- This writes the quick-state.md row AND updates the registry to archived
- Step 7 becomes ONLY the completion summary display (no Python, just the text template the LLM outputs)
- Delete the inline `python3 -c "..."` block from Step 7 entirely

Preserve all other prose and constraints unchanged. Do NOT modify anything outside the Mini-Apply Execution section.
  </action>
  <verify>
Run these checks on the updated AGENTS.md.hbs:
- `grep -c "python3 -c" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` should return 0 (zero inline Python one-liners remain)
- `grep -c "scaffold_mini_apply.py" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` returns 1+
- `grep -c "update_quick_state.py" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` returns 1+
- `grep -c "mkdir -p" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` returns 0 (no raw mkdir)
- The 7-step structure is preserved (Step 1 through Step 7 headings still exist)
- Mini-Apply Constraints section is unchanged
  </verify>
  <done>AGENTS.md.hbs mini-apply section contains zero inline Python and zero inline file templates. All file creation and registry operations delegate to scaffold_mini_apply.py and update_quick_state.py. Step structure (1-7) preserved.</done>
</task>

</tasks>

<verification>
1. Zero inline Python in mini-apply: `grep -c "python3 -c" AGENTS.md.hbs` = 0
2. Zero inline mkdir: `grep -c "mkdir -p" AGENTS.md.hbs` = 0
3. Both scripts registered in YAML: `grep "scaffold_mini_apply\|update_quick_state" fullstack-project.yaml` shows 4+ lines
4. Both scripts have Handlebars template variable: `grep "model.name" .claude/scripts/scaffold_mini_apply.py.hbs .claude/scripts/update_quick_state.py.hbs`
5. Scripts import from judospec_registry: `grep "judospec_registry" .claude/scripts/scaffold_mini_apply.py.hbs .claude/scripts/update_quick_state.py.hbs`
6. Maven build succeeds: `mvn clean install` (if build environment available)
</verification>

<success_criteria>
- AGENTS.md.hbs mini-apply section has zero `python3 -c` inline blocks
- AGENTS.md.hbs mini-apply section has zero inline file content templates (no proposal.md markdown, no quick-state.md markdown)
- scaffold_mini_apply.py.hbs exists with argparse CLI handling directory creation + registry registration + proposal.md generation
- update_quick_state.py.hbs exists with argparse CLI handling quick-state.md append + optional registry archive
- Both scripts registered in fullstack-project.yaml with conditionExpression: "#shouldGenerateAgentCli()"
- Mini-apply 7-step structure preserved in AGENTS.md.hbs
</success_criteria>

<output>
After completion, create `.planning/quick/8-mini-apply-new-script-inside-claude-scri/8-SUMMARY.md`
</output>
