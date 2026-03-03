# Phase 21: Add --resume flag to apply command - Research

**Researched:** 2026-02-24
**Domain:** JUDOSPEC command template modification (Handlebars templates, Python scripts)
**Confidence:** HIGH

## Summary

This phase implements a `--resume` flag for the apply command that reads durable task state from `tasks.md` and only executes pending tasks. The key architectural insight is that `tasks.md` is already a durable state store kept in sync by `update_task_status.py`'s dual-write pattern. No new external dependencies, libraries, or architectural patterns are needed.

The change request at `.planning/debug/CHANGE-REQUEST-apply-resume-mode.md` is the authoritative specification with verbatim code snippets.

**Primary recommendation:** Follow the CR's implementation order exactly: parse_tasks.py -> apply.md.hbs -> resume.md.hbs -> delete get_tasks.py -> registry cleanup.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- No `--retry-failed` flag -- keep it simple: `--resume` skips failed tasks, normal mode retries everything from scratch
- Failure cascade is direct-only -- only tasks that directly depend on a failed task get `_blocked_by_failure`, no transitive graph walk
- Flat list for cascade display -- "Skipping T6, T7 (blocked by failed T5)" rather than tree-style dependency chains
- When zero pending tasks remain but failures exist: show failures + suggest normal mode
- Delete `get_tasks.py.hbs` entirely (zero callers after this change) -- do NOT deprecate with notice
- Remove session UUID storage from registry (the column that `register_change.py` writes to)
- Clean up `register_change.py` Stop hook to stop writing session UUID
- Follow the CR's code snippets **verbatim** -- the code in the change request document IS the spec
- Preserve all existing `apply.md.hbs` content byte-for-byte outside the sections the CR explicitly modifies
- No opportunistic cleanups, style fixes, or improvements to untouched sections

### Claude's Discretion
- Adapt resume summary formatting to match existing apply.md.hbs patterns

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

<phase_requirements>
## Phase Requirements

Phase 21 has no formal requirement IDs in REQUIREMENTS.md yet. The CR serves as the requirements document.

| ID | Description | Research Support |
|----|-------------|-----------------|
| CR-1 | parse_tasks.py extended with --pending-only flag | Existing parse_tasks.py is 289 lines, line-based YAML parser. Changes are additive. |
| CR-2 | apply.md.hbs adds --resume flag with branched Step 4 | Existing apply.md.hbs is 765 lines. Step 4 is the branching point. |
| CR-3 | resume.md.hbs simplified to status viewer | Existing resume.md.hbs is 478 lines with Clone & Hydrate pattern. Complete rewrite. |
| CR-4 | get_tasks.py.hbs deleted entirely | File at scripts/get_tasks.py.hbs, also referenced by judospec_registry.py dashboard. |
| CR-5 | Registry session UUID cleanup | register_change.py writes session_uuid. Dashboard uses get_tasks.py via session_uuid. |
</phase_requirements>

## Standard Stack

### Core
| Component | Version | Purpose | Why Standard |
|-----------|---------|---------|--------------|
| Python 3 | System | Script modifications (parse_tasks.py, register_change.py) | Existing convention for all judospec scripts |
| Handlebars (.hbs) | Template engine | Command template modifications (apply.md.hbs, resume.md.hbs) | Template language for all JUDOSPEC commands |
| SQLite | 3.x | Registry database | Existing registry storage via judospec_registry.py |

No new dependencies. All work uses existing patterns and libraries.

## Architecture Patterns

### Existing Pattern: Dual-Write Task Status
The `update_task_status.py` script already keeps `tasks.md` in sync during apply execution:
1. `TaskUpdate(status: "completed")` -- updates Claude Code's in-memory task list
2. `python3 update_task_status.py --change-id <id> --task-id <tid> --status completed` -- updates tasks.md on disk

This means `tasks.md` always has accurate `status:` fields. Resume reads from this durable store.

### Existing Pattern: parse_tasks.py Line-Based Parser
The parser at `.claude/scripts/parse_tasks.py.hbs` (289 lines) uses a line-based YAML parser:
- Recognizes entries starting with `- id:`
- Parses `subject`, `agent`, `description`, `blockedBy` fields
- Does NOT currently parse `status:` field (this is what we add)
- Currently accepts only: `("subject", "agent", "description")` in the elif check at line 211

### Existing Pattern: Registry Session Tracking
- `register_change.py` Stop hook writes `session_uuid`, `native_log_dir`, `last_command` to registry
- `judospec_registry.py` schema has `session_uuid TEXT NOT NULL` column
- Dashboard (`display_status_dashboard`) imports `get_tasks.py` to show task progress
- `get_session_uuid()` function exists but will have no callers after this change

### Existing Pattern: apply.md.hbs Flag Detection
- `--skip-verify` flag already exists in apply.md.hbs Step 1
- `argument-hint` in frontmatter shows available flags
- Flags table in Usage section documents each flag

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Task state parsing | Custom file reader | parse_tasks.py --pending-only | Existing parser handles YAML edge cases |
| Change discovery | Scanning file system | judospec_registry.py list-active | Registry is source of truth for change state |

## Common Pitfalls

### Pitfall 1: Modifying Existing Behavior
**What goes wrong:** Changing parse_tasks.py output format breaks existing callers
**Why it happens:** `--pending-only` filter modifies the output structure
**How to avoid:** Without `--pending-only`, output is IDENTICAL to current behavior. CR specifies this explicitly.
**Warning signs:** Any change to the `result` dict in the `else` branch

### Pitfall 2: Session UUID Column Constraint
**What goes wrong:** `session_uuid TEXT NOT NULL` constraint prevents INSERT when session UUID is removed
**Why it happens:** Schema migration doesn't update NOT NULL constraint
**How to avoid:** The column should be changed to allow NULL or use a placeholder. Note: `register_change.py` only UPDATEs existing rows, but `upsert_change()` does INSERT OR REPLACE with session_uuid as a required parameter.
**Warning signs:** SQLite constraint violations on registry operations

### Pitfall 3: Dashboard Import of get_tasks.py
**What goes wrong:** After deleting get_tasks.py, the dashboard crashes on `from get_tasks import get_tasks_for_session`
**Why it happens:** The import is in a try/except but the feature degrades to "N/A" task progress
**How to avoid:** The dashboard's try/except already handles ImportError gracefully (line 658-661 in registry). Task progress will show "N/A" which is acceptable since session-based task tracking is being eliminated.

### Pitfall 4: fullstack-project.yaml Registration
**What goes wrong:** get_tasks.py.hbs deletion must also remove its YAML registration
**Why it happens:** Template files are registered in fullstack-project.yaml
**How to avoid:** Search YAML file for get_tasks.py entry and remove it

## Code Examples

### parse_tasks.py - Adding status field parsing (from CR)
```python
# In parse_task_entries(), add 'status' to accepted keys:
elif key in ("subject", "agent", "description", "status"):
    current[key] = val
```

### parse_tasks.py - filter_pending_tasks function (from CR)
```python
def filter_pending_tasks(tasks: List[Dict[str, Any]]) -> Dict[str, Any]:
    completed_ids = []
    failed_ids = []
    pending = []
    for task in tasks:
        status = task.get("status", "pending")
        if status == "completed":
            completed_ids.append(task["id"])
        elif status == "failed":
            failed_ids.append(task["id"])
        else:
            pending.append(task)
    return {
        "pending_tasks": pending,
        "completed_ids": completed_ids,
        "failed_ids": failed_ids,
        "completed_count": len(completed_ids),
        "failed_count": len(failed_ids),
    }
```

## Open Questions

None. The CR is comprehensive and all edge cases are documented.

## Sources

### Primary (HIGH confidence)
- `.planning/debug/CHANGE-REQUEST-apply-resume-mode.md` -- Authoritative spec with verbatim code
- Existing source files read directly: `parse_tasks.py.hbs`, `apply.md.hbs`, `resume.md.hbs`, `register_change.py.hbs`, `judospec_registry.py.hbs`

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - all existing technologies, no new dependencies
- Architecture: HIGH - extends existing dual-write pattern, CR provides exact code
- Pitfalls: HIGH - identified from reading actual source code

**Research date:** 2026-02-24
**Valid until:** 2026-03-24 (stable internal tooling)
