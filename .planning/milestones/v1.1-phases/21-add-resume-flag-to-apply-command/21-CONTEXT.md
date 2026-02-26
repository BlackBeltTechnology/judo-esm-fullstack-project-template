# Phase 21: Add --resume flag to apply command - Context

**Gathered:** 2026-02-24
**Status:** Ready for planning

<domain>
## Phase Boundary

Add a `--resume` flag to the judospec apply command that reads durable task state from `tasks.md` and only executes pending tasks. Simplify the resume command to a lightweight status viewer. Eliminate all ephemeral session storage dependencies (`get_tasks.py`, `~/.claude/tasks/` reads, session UUID in registry).

The detailed change request at `.planning/debug/CHANGE-REQUEST-apply-resume-mode.md` is the authoritative spec for this phase.

</domain>

<decisions>
## Implementation Decisions

### Failed task retry policy
- No `--retry-failed` flag — keep it simple: `--resume` skips failed tasks, normal mode retries everything from scratch
- Failure cascade is direct-only — only tasks that directly depend on a failed task get `_blocked_by_failure`, no transitive graph walk
- Flat list for cascade display — "Skipping T6, T7 (blocked by failed T5)" rather than tree-style dependency chains
- When zero pending tasks remain but failures exist: show failures + suggest normal mode ("All pending tasks completed. N task(s) failed: [ids]. Run normal apply to retry.")

### get_tasks.py and ephemeral session cleanup
- Delete `get_tasks.py.hbs` entirely (zero callers after this change) — do NOT deprecate with notice
- Remove session UUID storage from registry (the column that `register_change.py` writes to)
- Clean up `register_change.py` Stop hook to stop writing session UUID
- This is the complete elimination of all ephemeral `~/.claude/tasks/` dependencies
- Add as a separate plan step (step 5) after the CR's 4 implementation steps

### Change request fidelity
- Follow the CR's code snippets **verbatim** — the code in the change request document IS the spec
- Preserve all existing `apply.md.hbs` content byte-for-byte outside the sections the CR explicitly modifies
- No opportunistic cleanups, style fixes, or improvements to untouched sections

### Resume UX and output format
- Claude's Discretion — adapt resume summary formatting to match existing apply.md.hbs patterns

### Testing approach
- Script testing via `/doctester` skill — automated template generation and link validation
- Workflow testing in `~/webshop` consumer project — manual, by user
- Plan includes specific test commands for user to run in `~/webshop`
- **Key test fixture:** `~/webshop` currently has a half-done change in apply phase — `--resume` should work with this existing state
- Test tasks include the CR's testing checklist items with concrete `~/webshop` commands

</decisions>

<specifics>
## Specific Ideas

- The CR's implementation order is the plan order: parse_tasks.py -> apply.md.hbs -> resume.md.hbs -> get_tasks.py deletion -> registry cleanup
- `tasks.md` is the durable state store — the key architectural insight that makes this work
- `update_task_status.py` dual-write pattern already keeps tasks.md in sync (no changes needed to it)
- Existing `parse_tasks.py` callers (without `--pending-only`) must be completely unaffected
- The wave loop (Step 5+), verification, backpropagation, git commit, and summary are ALL unchanged
- `~/webshop` has an existing half-done change that serves as the real-world test case for `--resume`

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 21-add-resume-flag-to-apply-command*
*Context gathered: 2026-02-24*
