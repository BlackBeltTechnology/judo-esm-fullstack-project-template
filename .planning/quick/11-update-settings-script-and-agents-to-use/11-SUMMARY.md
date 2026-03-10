---
phase: quick-11
plan: 01
subsystem: judospec-config
tags: [config-separation, settings, template]
dependency_graph:
  requires: []
  provides: [judospec-config-decoupled]
  affects: [update_settings.py, resolve_tier.py, apply-command, archive-command, task-protocol, fullstack-project.yaml]
tech_stack:
  added: []
  patterns: [config-file-separation]
key_files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/judospec/config.json.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_settings.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/task-protocol.md.hbs
decisions:
  - Decouple JUDOSPEC dynamic config from Claude Code platform config into separate file
metrics:
  duration: 402s
  completed: 2026-03-09
---

# Quick Task 11: Migrate JUDOSPEC Config to Separate File Summary

Decouple dynamic JUDOSPEC configuration (workflow + model_tiers) from Claude Code platform settings into a new `.claude/judospec/config.json` file, eliminating risk of scripts corrupting permissions/hooks during JSON round-trips.

## Task Results

| Task | Name | Commit | Key Changes |
|------|------|--------|-------------|
| 1 | Create new config file and strip settings.json | 726acf3 | New config.json.hbs with workflow+model_tiers; settings.json.hbs stripped to permissions+hooks only; registry entry added |
| 2 | Update Python scripts to use new config path | e04f3ed | Renamed get_settings_path to get_config_path; path changed to .claude/judospec/config.json in both scripts; all docstrings updated |
| 3 | Update command orchestrators and rules | 97f7d48 | apply.md.hbs Step 3 prose and TaskCreate updated; task-protocol.md.hbs Settings-Driven Limits updated |

## Verification Results

All 7 verification points passed:

1. `settings.json.hbs` contains ONLY permissions + hooks (0 workflow/model_tiers references)
2. `judospec/config.json.hbs` contains workflow + model_tiers
3. `fullstack-project.yaml` has new entry with `conditionExpression: "#shouldGenerateAgentCli()"`
4. `update_settings.py.hbs` -- zero occurrences of `settings.json`
5. `resolve_tier.py.hbs` -- zero occurrences of `settings.json`
6. All command/rule `.hbs` files -- zero occurrences of `settings.json` for JUDOSPEC config
7. `mvn clean install` succeeded

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Additional docstring references in update_settings.py.hbs**
- **Found during:** Task 2
- **Issue:** Two function docstrings (`write_setting` and `write_workflow_setting`) still referenced "settings.json" but were not listed in the plan's explicit change list
- **Fix:** Updated both docstrings to reference "judospec/config.json"
- **Files modified:** update_settings.py.hbs
- **Commit:** e04f3ed

### Skipped Files (no changes needed)

- `config.md.hbs` -- had zero references to `settings.json` (calls scripts only, which handle the path)
- `archive.md.hbs` -- had zero references to `settings.json` (calls scripts only)

## Self-Check: PASSED
