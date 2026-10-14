---
status: resolved
trigger: "Many command templates (.hbs files) are missing argument-hint in their frontmatter"
created: 2026-02-19T00:00:00Z
updated: 2026-02-19T00:00:00Z
---

## Current Focus

hypothesis: Some command templates have incomplete argument-hints that don't show all accepted flags
test: Read all 9 command template frontmatters and bodies
expecting: Commands with flags not shown in argument-hint
next_action: N/A - resolved

## Symptoms

expected: All command templates that accept arguments or flags should have an argument-hint field showing what the user can pass
actual: All 9 commands already had argument-hint, but 3 had incomplete hints that didn't show all accepted flags/options
errors: No errors - just missing UI affordance in the autocomplete palette
reproduction: Type / in Claude Code and see commands with incomplete argument hints
started: Design gap - argument-hints were present but not comprehensive

## Eliminated

- hypothesis: "Many commands are completely missing argument-hint"
  evidence: All 9 command templates already had argument-hint in their frontmatter
  timestamp: 2026-02-19

## Evidence

- timestamp: 2026-02-19
  checked: All 9 command .hbs files under commands/ directory
  found: Every command already has argument-hint, but 3 are incomplete
  implication: Issue is about quality/completeness of hints, not missing hints

- timestamp: 2026-02-19
  checked: judospec/apply.md.hbs - had "<change-id>" but accepts --user-check, --skip-verify flags
  found: argument-hint missing 2 flags documented in Usage section
  implication: Users won't know about flags from autocomplete

- timestamp: 2026-02-19
  checked: judospec/research.md.hbs - had "[topic]" but accepts --global, --new-change, --change <id> flags
  found: argument-hint missing 3 flags documented in Usage section
  implication: Users won't discover output destination flags from autocomplete

- timestamp: 2026-02-19
  checked: judo-model-documentation.md.hbs - had "[type]" but valid types are diagram, entity-docs, all
  found: argument-hint doesn't enumerate the valid type values
  implication: Users must read docs to know valid values

## Resolution

root_cause: Three commands had argument-hints that were technically present but incomplete - they omitted flags (apply, research) or didn't enumerate valid values (model-documentation).

fix: Updated argument-hint in 3 command template files:
  - apply.md.hbs: "<change-id>" -> "[change-id] [--user-check] [--skip-verify]"
  - research.md.hbs: "[topic]" -> "[--global | --new-change | --change <id>] <topic>"
  - judo-model-documentation.md.hbs: "[type]" -> "[diagram | entity-docs | all]"

verification: Read back all 3 modified files and confirmed frontmatter is valid YAML with correct argument-hint values.

files_changed:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-model-documentation.md.hbs
