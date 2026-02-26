---
status: resolved
trigger: "research command's file generator script overwrites previously-generated research files even in append mode"
created: 2026-02-19T00:00:00Z
updated: 2026-02-19T00:02:00Z
---

## Current Focus

hypothesis: CONFIRMED and FIXED
test: All three modes tested with real Python execution
expecting: N/A - fix verified
next_action: Archive session

## Symptoms

expected: Three distinct research file behaviors - MERGE (no script call), REPLACE (overwrite as-is), APPEND (add timestamped section preserving old content)
actual: Script always overwrites files, destroying previous research
errors: No error messages - silent overwrite
reproduction: Run /judospec:research on project with existing research files
started: Design gap - always been this way

## Eliminated

## Evidence

- timestamp: 2026-02-19T00:00:30Z
  checked: add_spec.py.hbs (lines 243-248, 278-283)
  found: Script has --append flag but it only SKIPS files that exist (write_if_new). It does NOT append content. The "append" mode just means "don't touch existing files" which is wrong - it should add a new timestamped section.
  implication: The append behavior is completely missing from the script.

- timestamp: 2026-02-19T00:00:45Z
  checked: research.md.hbs Step 3 (lines 172-178) and Step 4 (lines 182-188)
  found: The orchestrator instructions mention append/merge/replace choice (Step 3) but Step 4 only has an --append flag. There is no --mode flag. The merge mode (where script should NOT be called at all) is not implemented. The replace mode (no flag, just overwrite) works by default but isn't explicitly documented as such.
  implication: The command template describes three modes but the script only partially implements one of them (append = skip existing, which is wrong behavior).

- timestamp: 2026-02-19T00:00:50Z
  checked: researcher agents (judo-model-researcher.md.hbs, judo-research-summarizer.md.hbs)
  found: Agents use Write tool to produce their output files. They always overwrite. They have no awareness of append mode - they don't know to read existing content and add a new section.
  implication: The agents need to be told about append mode so they add sections rather than replace the whole file. But the scaffold script is the first thing that runs, so it sets the stage.

## Resolution

root_cause: |
  Two files needed changes:
  1. add_spec.py.hbs: The --append flag only skipped existing files (write_if_new) instead of appending a new timestamped section. No --mode flag existed to distinguish merge/replace/append.
  2. research.md.hbs: The orchestrator Step 3 described three modes but Step 4 didn't implement them. For MERGE mode, the script should not be called. For APPEND mode, the script should append a timestamped section. For REPLACE mode, the script overwrites.
fix: |
  1. add_spec.py.hbs: Added --mode {replace|append|merge} flag with full implementation:
     - replace: Overwrites all files with fresh scaffolds (default, current behavior preserved)
     - append: Reads existing file, appends SECTION_SEPARATOR ("---") + new timestamped section template; creates fresh if file doesn't exist
     - merge: Exits gracefully with a message (orchestrator should not call the script in this mode)
     - Added append-section generators for all 4 file types (research.md, model.md, backend.md, frontend.md)
     - Kept backward compatibility with --append flag (maps to --mode append)
  2. research.md.hbs: Updated Step 3 and Step 4:
     - Step 3: Now explicitly checks for existing files with Glob, stores user choice as research_mode
     - Step 4: Conditional execution table - replace/append call script with --mode flag, merge skips script entirely
     - Added bash snippet for viewing the last research entry in a file (grep for last --- separator)
     - Step 7: Added Write mode field and mode-specific instruction table for researcher prompts
     - Step 8: Added Write mode field and mode-specific instruction table for summarizer prompt
verification: |
  Tested all three modes with real Python execution in /tmp:
  - replace: Creates 4 files with fresh scaffolds (research.md=41 lines, model.md=38 lines)
  - append (first time): model.md grows from 38 to 79 lines with --- separator and new timestamped section
  - append (second time): model.md gets a second --- separator and Research Run section (now has 3 sections total)
  - merge: Exits immediately without touching any files (line count unchanged)
  - backward compat: --append flag correctly maps to --mode append
  - fresh append: Creates files normally when they don't exist yet
  - bash snippet: Correctly extracts only the last section (after last ---) from multi-section files
files_changed:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/add_spec.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
