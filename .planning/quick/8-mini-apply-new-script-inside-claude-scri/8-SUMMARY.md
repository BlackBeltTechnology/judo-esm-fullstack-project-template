---
phase: quick-8
plan: 1
subsystem: judospec-mini-apply
tags: [scripts, mini-apply, zero-inline-python, refactoring]
dependency-graph:
  requires: []
  provides: [scaffold_mini_apply.py, update_quick_state.py]
  affects: [AGENTS.md.hbs, fullstack-project.yaml]
tech-stack:
  added: []
  patterns: [argparse-cli, judospec-registry-import]
key-files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/scaffold_mini_apply.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_quick_state.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
decisions:
  - Step 6 and Step 7 merged into single update_quick_state.py --archive call in Step 6; Step 7 becomes display-only
metrics:
  duration: 2.2min
  completed: 2026-02-20
---

# Quick Task 8: Extract mini-apply inline Python into standalone scripts

Two new scripts (scaffold_mini_apply.py, update_quick_state.py) replace all inline Python and file templates in AGENTS.md.hbs mini-apply section, enforcing the zero-inline-Python convention.

## What Changed

### Task 1: Create scaffold_mini_apply.py.hbs and update_quick_state.py.hbs

**scaffold_mini_apply.py.hbs:**
- argparse CLI with `--slug`, `--title`, `--description` arguments
- Creates `judospec/quick/<slug>/` directory
- Registers change in JUDOSPEC registry via `upsert_change()`
- Generates `proposal.md` template with task table and acceptance criteria placeholders

**update_quick_state.py.hbs:**
- argparse CLI with `--slug`, `--description`, `--status`, `--archive` arguments
- Creates or appends to `judospec/quick-state.md` with completion rows
- `--archive` flag updates registry to `status='archived'`, `active_phase='mini-apply-complete'`

Both registered in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`.

**Commit:** a125739

### Task 2: Update AGENTS.md.hbs mini-apply to call scripts

- Step 1: `mkdir -p` + `python3 -c` registry block replaced with `scaffold_mini_apply.py` call
- Step 2: Inline proposal.md template removed; now references file created by Step 1
- Step 6: Inline file format template replaced with `update_quick_state.py --archive` call
- Step 7: Inline `python3 -c` archive block removed (merged into Step 6 --archive flag)
- Net reduction: 70 lines removed, 12 lines added

**Commit:** bb7f9c4

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing functionality] Step 6 + Step 7 merge**
- **Found during:** Task 2
- **Issue:** Plan discussed multiple approaches for Step 6/7 split. The cleanest approach was to merge registry archive into Step 6 via `--archive` flag, making Step 7 purely display-only.
- **Fix:** Implemented the "IMPLEMENTATION" approach from the plan: Step 6 calls `update_quick_state.py --archive`, Step 7 becomes only the summary text template.
- **Files modified:** AGENTS.md.hbs

## Verification Results

| Check | Result |
|-------|--------|
| Zero `python3 -c` in mini-apply | PASS (0 occurrences) |
| Zero `mkdir -p` in mini-apply | PASS (0 occurrences) |
| Both scripts in YAML | PASS (6 matching lines) |
| Handlebars `model.name` in both scripts | PASS |
| `judospec_registry` imports in both scripts | PASS |
| 7-step structure preserved | PASS (Step 1-7 headings present) |
| Mini-Apply Constraints unchanged | PASS |

## Commits

| Task | Commit | Description |
|------|--------|-------------|
| 1 | a125739 | feat(quick-8): add scaffold_mini_apply.py and update_quick_state.py scripts |
| 2 | bb7f9c4 | feat(quick-8): replace inline Python in AGENTS.md.hbs mini-apply with script calls |

## Self-Check: PASSED

All files found. All commits found.
