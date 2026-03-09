---
phase: quick-11
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/judospec/config.json.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/task-protocol.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
autonomous: true
must_haves:
  truths:
    - "settings.json contains ONLY permissions and hooks (static platform config)"
    - "judospec/config.json contains workflow and model_tiers (dynamic JUDOSPEC config)"
    - "update_settings.py reads/writes .claude/judospec/config.json instead of .claude/settings.json"
    - "resolve_tier.py reads .claude/judospec/config.json instead of .claude/settings.json"
    - "All command orchestrators reference the config through scripts (no direct path changes needed in apply/archive)"
    - "New template is registered in fullstack-project.yaml with conditionExpression"
  artifacts:
    - path: ".claude/judospec/config.json.hbs"
      provides: "New JUDOSPEC config template with workflow + model_tiers"
    - path: ".claude/settings.json.hbs"
      provides: "Stripped settings with only permissions + hooks"
  key_links:
    - from: "update_settings.py.hbs"
      to: ".claude/judospec/config.json"
      via: "get_settings_path() returns new path"
    - from: "resolve_tier.py.hbs"
      to: ".claude/judospec/config.json"
      via: "load_settings() reads new path"
---

<objective>
Migrate dynamic JUDOSPEC configuration (workflow + model_tiers) from `.claude/settings.json` to a new `.claude/judospec/config.json` file.

Purpose: Decouple JUDOSPEC runtime config from Claude Code platform config, eliminating the risk of scripts corrupting permissions/hooks during JSON round-trips.

Output: Updated template files that produce a clean separation -- settings.json for platform-level static config, judospec/config.json for dynamic orchestration config.
</objective>

<context>
@.planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md
</context>

<tasks>

<task type="auto">
  <name>Task 1: Create new config file and strip settings.json</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/judospec/config.json.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  </files>
  <action>
1. Create the NEW file `.claude/judospec/config.json.hbs` with this exact content (no Handlebars expressions needed -- these are static defaults):

```json
{
  "workflow": {
    "max_concurrent": 3,
    "auto_commit": true
  },
  "model_tiers": {
    "reasoning": "opus",
    "implementation": "sonnet",
    "utility": "sonnet"
  }
}
```

2. Strip `.claude/settings.json.hbs` to keep ONLY `permissions` and `hooks`. Remove the `workflow` and `model_tiers` sections. The result should be:

```json
{
  "permissions": {
        "allow": [
        "Read",
        "Write",
        "Edit",
        "Bash(source ./judo.sh)",
        "Bash(*java -jar */judo-cli.jar *)",
        "Bash(./judo.sh *)"
    ],
    "deny": []
  },
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Write|Edit",
        "hooks": [
          {
            "type": "command",
            "command": "python3 \"$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py\""
          }
        ]
      }
    ]
  }
}
```

3. Register the new template in `fullstack-project.yaml`. Insert a new entry IMMEDIATELY AFTER the existing `.claude/settings.json` entry (after line 90). Use the existing settings.json entry as the pattern:

```yaml
  - name: .claude/judospec/config.json
    pathExpression: "'.claude/judospec/config.json'"
    templateName: .claude/judospec/config.json.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

Keep the comment above settings.json entry updated: change `# JUDOSPEC - Settings configuration` to `# JUDOSPEC - Platform settings (only when enableAgentCli=true)`. Add a comment above the new entry: `# JUDOSPEC - Dynamic config (only when enableAgentCli=true)`.
  </action>
  <verify>
    <automated>grep -c "workflow" judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs | grep -q "^0$" && grep -c "model_tiers" judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs | grep -q "^0$" && test -f judo-esm-fullstack-project-template-root/src/main/resources/.claude/judospec/config.json.hbs && grep -q "judospec/config.json" judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml && echo "PASS" || echo "FAIL"</automated>
  </verify>
  <done>settings.json.hbs has no workflow/model_tiers, new config.json.hbs exists with both sections, registry entry added</done>
</task>

<task type="auto">
  <name>Task 2: Update Python scripts to use new config path</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs
  </files>
  <action>
**update_settings.py.hbs changes:**

1. Update the module docstring: change "Read and write .claude/settings.json" to "Read and write .claude/judospec/config.json" and update all references to settings.json in the docstring to judospec/config.json.

2. Rename `get_settings_path()` to `get_config_path()` and change the path from `Path(project_dir) / ".claude" / "settings.json"` to `Path(project_dir) / ".claude" / "judospec" / "config.json"`.

3. Update `load_settings()` and `save_settings()` to call `get_config_path()` instead of `get_settings_path()`. The logic stays identical -- load full JSON, modify section, write back. But now it only round-trips workflow + model_tiers (no risk of corrupting permissions/hooks).

4. Update `save_settings()` to create the `.claude/judospec` directory: change `settings_path.parent.mkdir(parents=True, exist_ok=True)` -- this already works correctly since `parent` of `.claude/judospec/config.json` is `.claude/judospec/`.

5. Update any print/error messages that reference "settings.json" to say "judospec/config.json".

**resolve_tier.py.hbs changes:**

1. Update the module docstring: change "settings.json" references to "judospec/config.json". Specifically:
   - "Synchronize agent model: frontmatter with settings.json tier configuration" -> "...with judospec/config.json tier configuration"
   - "Reads model_tiers from .claude/settings.json" -> "Reads model_tiers from .claude/judospec/config.json"

2. Update `load_settings()` function: change the path from `os.path.join(project_dir, ".claude", "settings.json")` to `os.path.join(project_dir, ".claude", "judospec", "config.json")`.

3. Update `show_mapping()` display header if it references settings.json: change "from settings.json" references to "from judospec/config.json".

4. Update the sync completion message: change "All agents are already in sync with settings.json." to "All agents are already in sync with judospec/config.json."
  </action>
  <verify>
    <automated>grep -c "settings\.json" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs | xargs test 0 -eq && grep -c "settings\.json" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs | xargs test 0 -eq && grep -q "judospec/config.json" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs && grep -q "judospec/config.json" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs && echo "PASS" || echo "FAIL"</automated>
  </verify>
  <done>Both Python scripts read/write .claude/judospec/config.json, zero references to settings.json remain in either script</done>
</task>

<task type="auto">
  <name>Task 3: Update command orchestrators and rules with path references</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/task-protocol.md.hbs
  </files>
  <action>
The commands call scripts (not files directly), so most changes are documentation/comment updates. However, there ARE a few inline references to `.claude/settings.json` in the prose that need updating.

**config.md.hbs:**
- No code changes needed (it calls scripts, scripts handle the path).
- BUT: scan for any prose/comments that mention "settings.json" and update to "judospec/config.json". The guard description in the docstring area mentions "settings.json" -- update those references.

**apply.md.hbs:**
- Step 3 prose says "Read orchestration settings from `.claude/settings.json`" -- change to "Read orchestration settings from `.claude/judospec/config.json`".
- The TaskCreate list item 3 description says "Load max_concurrent and auto_commit from .claude/settings.json via update_settings.py script." -- change "from .claude/settings.json" to "from .claude/judospec/config.json".
- Any other prose references to settings.json in this file -> update to judospec/config.json.

**archive.md.hbs:**
- Scan for prose references to settings.json. The script calls are fine (scripts handle path), but if any commentary says "settings.json", update to "judospec/config.json".

**task-protocol.md.hbs:**
- Line 26: Change `from \`.claude/settings.json\`` to `from \`.claude/judospec/config.json\``.
- Line 32: Change "If the settings file is missing" -- this phrasing is fine as-is (generic), but update if it specifically says "settings.json".
  </action>
  <verify>
    <automated>cd /home/botond/judo-ng/template/judo-esm-fullstack-project-template && for f in judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/task-protocol.md.hbs; do count=$(grep -c "settings\.json" "$f" 2>/dev/null || echo 0); if [ "$count" -gt 0 ]; then echo "FAIL: $f has $count references to settings.json"; exit 1; fi; done && echo "PASS"</automated>
  </verify>
  <done>All command and rule templates reference judospec/config.json instead of settings.json for JUDOSPEC config. settings.json references remain ONLY where they refer to the Claude Code platform file (permissions/hooks) -- but none of these files reference the platform config.</done>
</task>

</tasks>

<verification>
1. `settings.json.hbs` contains ONLY permissions + hooks (no workflow, no model_tiers)
2. `judospec/config.json.hbs` contains workflow + model_tiers
3. `fullstack-project.yaml` has a new entry for `.claude/judospec/config.json` with `conditionExpression: "#shouldGenerateAgentCli()"`
4. `update_settings.py.hbs` references `.claude/judospec/config.json` (zero occurrences of `settings.json`)
5. `resolve_tier.py.hbs` references `.claude/judospec/config.json` (zero occurrences of `settings.json`)
6. All four command/rule `.hbs` files reference `judospec/config.json` where they previously said `settings.json`
7. `mvn clean install` succeeds (template builds)
</verification>

<success_criteria>
- Dynamic JUDOSPEC config fully decoupled from Claude Code platform config
- All 9 template files updated consistently
- Zero stale references to settings.json for JUDOSPEC config in any modified file
- Template builds successfully with mvn clean install
</success_criteria>

<output>
After completion, create `.planning/quick/11-update-settings-script-and-agents-to-use/11-SUMMARY.md`
</output>
