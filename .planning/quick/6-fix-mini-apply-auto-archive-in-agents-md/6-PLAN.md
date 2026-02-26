---
phase: quick-6
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
autonomous: true

must_haves:
  truths:
    - "Completed mini-apply changes do not appear in the resume command's active changes list"
    - "Completed mini-apply changes have status='archived' in the registry"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs"
      provides: "Mini-apply completion step with auto-archive"
      contains: "status = 'archived'"
  key_links:
    - from: "AGENTS.md.hbs Step 7 completion UPDATE"
      to: "judospec_registry.py get_active_changes()"
      via: "status column value"
      pattern: "status = 'archived'"
---

<objective>
Fix mini-apply auto-archive in AGENTS.md.hbs: add `status='archived'` to the mini-apply completion UPDATE statement so completed quick changes are excluded from the resume command's active changes query.

Purpose: The `get_active_changes()` function in judospec_registry.py queries `WHERE status = 'active'`. Currently, mini-apply Step 7 only sets `active_phase = 'mini-apply-complete'` but leaves `status` as `'active'`. This causes `/judospec:resume` to offer completed mini-apply changes that can never be meaningfully resumed (they have no task storage). Adding `status = 'archived'` to the completion UPDATE closes this gap.

Output: Updated AGENTS.md.hbs with the fix applied.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@.planning/STATE.md
@judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Add status='archived' to mini-apply completion UPDATE in AGENTS.md.hbs</name>
  <files>judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs</files>
  <action>
In `AGENTS.md.hbs`, locate the Step 7 completion code block (around lines 183-198). The current UPDATE statement is:

```sql
UPDATE changes
SET active_phase = 'mini-apply-complete',
    last_updated = CURRENT_TIMESTAMP
WHERE change_id = ? AND status = 'active'
```

Change it to also set `status = 'archived'`:

```sql
UPDATE changes
SET active_phase = 'mini-apply-complete',
    status = 'archived',
    last_updated = CURRENT_TIMESTAMP
WHERE change_id = ? AND status = 'active'
```

This is a single-line addition. Do NOT change:
- The `upsert_change()` call in Step 2 (registration) -- that correctly sets `status='active'`
- The import path or function names
- The WHERE clause
- Any other part of AGENTS.md.hbs
  </action>
  <verify>
Grep the file to confirm `status = 'archived'` appears in the Step 7 UPDATE block:
```bash
grep -A5 "mini-apply-complete" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
```
Expected: The UPDATE SET clause includes both `active_phase = 'mini-apply-complete'` and `status = 'archived'`.

Also verify the Step 2 registration still uses `status='active'`:
```bash
grep -B2 -A5 "upsert_change" judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
```
Expected: The upsert_change call still has `status='active'`.
  </verify>
  <done>The mini-apply completion UPDATE in AGENTS.md.hbs Step 7 sets both `active_phase = 'mini-apply-complete'` and `status = 'archived'`, while the Step 2 registration upsert still sets `status = 'active'`.</done>
</task>

</tasks>

<verification>
1. The UPDATE statement in Step 7 includes `status = 'archived'` in the SET clause
2. The Step 2 upsert_change registration still uses `status='active'`
3. No other sections of AGENTS.md.hbs are modified
</verification>

<success_criteria>
Completed mini-apply changes will have `status='archived'` in the registry, causing `get_active_changes()` (which queries `WHERE status = 'active'`) to exclude them from the resume command's list.
</success_criteria>

<output>
After completion, create `.planning/quick/6-fix-mini-apply-auto-archive-in-agents-md/6-SUMMARY.md`
</output>
