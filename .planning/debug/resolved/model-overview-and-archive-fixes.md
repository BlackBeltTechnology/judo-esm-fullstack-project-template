---
status: resolved
trigger: "Fix MODEL_OVERVIEW.md redundancy (per-change -> project-level only) + fix archive destination to judospec/archived-changes/"
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:02:00Z
---

## Current Focus

hypothesis: CONFIRMED and FIXED - Two root causes identified and resolved
test: Code review of changes
expecting: N/A
next_action: Archive debug session

## Symptoms

expected: MODEL_OVERVIEW.md exists only at judospec/MODEL_OVERVIEW.md (project-level). Archived changes go to judospec/archived-changes/<id>/
actual: MODEL_OVERVIEW.md generated redundantly per-change directory. Archive destination is not judospec/archived-changes/
errors: No errors, this is a design fix
reproduction: Generate a change and observe MODEL_OVERVIEW.md in the change directory. Run archive and observe where files go.
started: Current behavior since implementation

## Eliminated

## Evidence

- timestamp: 2026-02-20T00:01:00Z
  checked: whole_model.py.hbs get_output_path() function (lines 102-123)
  found: When registry has an active change for the session, it writes to judospec/changes/<change-id>/MODEL_OVERVIEW.md. Only falls back to judospec/MODEL_OVERVIEW.md when no active change is found.
  implication: This is the direct cause of per-change MODEL_OVERVIEW.md generation. Fix: always write to judospec/MODEL_OVERVIEW.md regardless of active change.

- timestamp: 2026-02-20T00:01:00Z
  checked: archive.md.hbs (entire file)
  found: Archive command only updates registry status via `judospec_registry.py update-phase --phase archived --status archived`. It does NOT move the change folder at all.
  implication: Need to add a bash command to move judospec/changes/<change-id>/ to judospec/archived-changes/<change-id>/

## Resolution

root_cause: |
  Issue 1: whole_model.py.hbs get_output_path() prioritizes per-change directory when active change exists (line 116: `return change_dir / "MODEL_OVERVIEW.md", change_id`). Should always write to project-level judospec/MODEL_OVERVIEW.md.
  Issue 2: archive.md.hbs only updates registry status, does not physically move the change folder to judospec/archived-changes/<change-id>/.
fix: |
  Issue 1: Simplified get_output_path() to always return judospec/MODEL_OVERVIEW.md. Kept change_id lookup for content headers and registry update, but removed its use for path determination.
  Issue 2: Added Step 3 to archive.md.hbs that creates judospec/archived-changes/ and moves the change folder there. Step numbering adjusted (old Step 3 Confirm -> Step 4).
verification: |
  Code review confirms:
  - get_output_path() now always returns judospec/MODEL_OVERVIEW.md regardless of active change
  - change_id still resolved for content header ("for change: **{change_id}**") and registry phase_summary_path update
  - Archive command now has mkdir -p + mv step before confirmation
  - Archive confirmation output updated to show both registry status and folder destination
files_changed:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/whole_model.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
