---
status: investigating
trigger: "register-change-archive-race: register_change.py Stop hook fires on ALL judospec commands including /judospec:archive, causing data corruption"
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:00:00Z
---

## Current Focus

hypothesis: register_change.py Stop hook fires after archive_change.py on /judospec:archive, overwriting targeted archive state with stale session data
test: Read both hooks line-by-line, trace execution order, compare SQL operations
expecting: Confirm that upsert_change() does INSERT OR REPLACE (full row overwrite) while archive_change() does targeted UPDATE
next_action: Read all relevant template source files

## Symptoms

expected: After `/judospec:archive <change-id>`, the registry entry should have `status='archived'`, `active_phase='archived'`, and its own `files_touched`/`session_uuid` preserved.
actual: Registry shows active_phase='apply' (not 'archived'), all entries share same session_uuid and files_touched, last_command is null for all entries.
errors: No Python errors - hooks execute successfully but produce wrong data.
reproduction: Run `/judospec:archive` multiple times in one session. Each archive invocation triggers register_change.py which overwrites the previous archive's data.
started: Present since the registry was introduced.

## Eliminated

## Evidence

## Resolution

root_cause:
fix:
verification:
files_changed: []
