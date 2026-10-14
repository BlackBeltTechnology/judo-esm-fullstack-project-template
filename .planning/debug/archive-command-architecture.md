---
status: resolved
trigger: "Understand how /judospec:archive command works — full flow, hooks, scripts, end result"
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:00:00Z
---

## Current Focus

hypothesis: Architecture fully mapped
test: N/A
expecting: N/A
next_action: Report complete

## Symptoms

expected: A clear understanding of the archive command's full flow
actual: Fully mapped below
errors: N/A
reproduction: N/A
started: N/A

## Eliminated

(none)

## Evidence

- timestamp: 2026-02-20
  checked: archive.md.hbs command template
  found: Minimal command body with 2 Stop hooks; uses Bash + AskUserQuestion tools only
  implication: The command itself does almost nothing -- the hooks do the real work

- timestamp: 2026-02-20
  checked: archive_change.py.hbs (Stop hook)
  found: Calls `archive_change(change_id)` from judospec_registry, sets status='archived', active_phase='archived'
  implication: Pure registry update, no filesystem operations

- timestamp: 2026-02-20
  checked: register_change.py.hbs (Stop hook)
  found: Also fires on Stop, derives phase='archived' from COMMAND_PHASE_MAP, sets status='archived'
  implication: Double-writes archive status (both hooks update registry independently)

- timestamp: 2026-02-20
  checked: judospec_registry.py archive_change() function
  found: Simple UPDATE SET status='archived', active_phase='archived' WHERE change_id=?
  implication: No filesystem moves, no directory archival, no file deletion

- timestamp: 2026-02-20
  checked: Consumer project ~/webshop/judospec/
  found: No archive/ directory. Changes stay in judospec/changes/ after archival. Registry DB confirms 3 archived entries.
  implication: Archive is purely a registry status change, not a filesystem operation

- timestamp: 2026-02-20
  checked: archive_change.py line 105-106
  found: Comment says "Git delegation handled by orchestrator command body (judo-git-manager agent)" and "Auto-commit removed per WIP #14"
  implication: No git operations in the hooks. Git commit responsibility is delegated but NOT implemented in the command body either.

- timestamp: 2026-02-20
  checked: fullstack-project.yaml registration
  found: Both archive.md and archive_change.py registered with conditionExpression="#shouldGenerateAgentCli()"
  implication: Standard conditional generation, nothing special

## Resolution

root_cause: N/A -- exploration task
fix: N/A
verification: N/A
files_changed: []

---

# Architecture Report: /judospec:archive Command

## 1. Step-by-Step Flow

```
User invokes: /judospec:archive <change-id>
          |
          v
+------------------------------------------+
| COMMAND BODY (archive.md)                |
| allowed-tools: Bash, AskUserQuestion     |
+------------------------------------------+
| Step 1: Resolve change-id               |
|   - If arg provided, use it             |
|   - Else: python3 judospec_registry.py  |
|           get-active                     |
|   - Else: prompt user                   |
|                                          |
| Step 2: Output confirmation              |
|   "Archived change: <change-id>"        |
|   "State reset to idle."                |
+------------------------------------------+
          |
          | (command completes -> Stop hooks fire)
          v
+------------------------------------------+
| STOP HOOK 1: register_change.py         |
| (fires for ALL judospec commands)         |
+------------------------------------------+
| 1. Read JSON from stdin (session data)   |
| 2. Extract change_id from context        |
| 3. Derive phase from command pattern     |
|    "judospec:archive" -> "archived"      |
| 4. upsert_change() with:                |
|    - active_phase = "archived"           |
|    - status = "archived"                 |
|    - session_uuid, native_log_dir, etc.  |
+------------------------------------------+
          |
          v
+------------------------------------------+
| STOP HOOK 2: archive_change.py          |
| (archive-specific lifecycle hook)         |
+------------------------------------------+
| 1. Read JSON from stdin                  |
| 2. Extract change_id from:              |
|    a. Command arguments                  |
|    b. JUDOSPEC_CHANGE_ID env var         |
|    c. Registry get_active_changes()      |
| 3. archive_change(change_id) ->         |
|    UPDATE changes                        |
|    SET status='archived',               |
|        active_phase='archived'           |
|    WHERE change_id=?                     |
+------------------------------------------+
          |
          v
      [DONE - No further action]
```

## 2. Files Involved and Their Roles

### Template Sources (in template repo)

| File | Role |
|------|------|
| `.claude/commands/judospec/archive.md.hbs` | Command definition: frontmatter (tools, hooks), orchestrator instructions |
| `.claude/hooks/judospec/lifecycle/archive_change.py.hbs` | Stop hook: archive-specific registry update |
| `.claude/hooks/judospec/registry/register_change.py.hbs` | Stop hook: generic registry indexer (fires for all judospec commands) |
| `.claude/scripts/judospec_registry.py.hbs` | Shared module: SQLite registry CRUD operations |
| `fullstack-project.yaml` | Template registry: registers all above files for generation |

### Generated Files (in consumer project)

| File | Path in Consumer |
|------|-----------------|
| Command | `.claude/commands/judospec/archive.md` |
| Archive hook | `.claude/hooks/judospec/lifecycle/archive_change.py` |
| Register hook | `.claude/hooks/judospec/registry/register_change.py` |
| Registry module | `.claude/scripts/judospec_registry.py` |

### Runtime Data

| Location | Purpose |
|----------|---------|
| `~/.claude/judospec/state/registry.db` | SQLite database storing all change records |
| `judospec/changes/<change-id>/` | Change artifacts directory (NOT moved on archive) |

## 3. Registry State Transitions

```
Before archive:
  status = 'active'
  active_phase = 'apply-complete' | 'verify-complete' | any phase

After archive:
  status = 'archived'
  active_phase = 'archived'
  last_updated = CURRENT_TIMESTAMP
```

The `archive_change()` function in `judospec_registry.py` (lines 422-449) executes:
```sql
UPDATE changes
SET status = 'archived', active_phase = 'archived',
    last_updated = CURRENT_TIMESTAMP
WHERE change_id = ?
```

Note: Both Stop hooks independently set the archived state:
- `register_change.py` does it via `upsert_change(status="archived", active_phase="archived")`
- `archive_change.py` does it via `archive_change(change_id)` which runs the UPDATE above

This is a **redundant double-write** -- both hooks achieve the same end state. The register hook fires first (listed first in frontmatter), then the archive hook confirms it.

## 4. Filesystem Changes

**None.** The archive command performs ZERO filesystem operations:
- No directory moves (no `judospec/archive/` directory exists or is created)
- No file deletion
- No file renaming
- No git commits (explicitly removed per WIP #14, comment on line 105-106)
- Change artifacts remain in `judospec/changes/<change-id>/` indefinitely

The ONLY effect is the SQLite registry state update.

## 5. What Triggers Archive

**User-invoked only.** The command has `user-invocable: true` in frontmatter.

Typical trigger points (from help.md):
- After `/judospec:apply` completes successfully (apply-complete phase)
- After verification passes (verify-complete phase)
- When user decides they are done with a change

The archive command is the **terminal state** of the judospec workflow:
```
research -> proposal -> apply -> archive
                                   ^
                          (lifecycle ends here)
```

## 6. Notable Design Observations

1. **Hook redundancy:** Two Stop hooks both set archived status independently. `register_change.py` is a generic hook that fires for ALL judospec commands and derives phase from the command name. `archive_change.py` is a dedicated archive hook. Both achieve the same result.

2. **No git integration:** The comment in `archive_change.py` says "Git delegation handled by orchestrator command body (judo-git-manager agent)" but the command body does NOT actually invoke any git operations. Git commits are expected to have already happened during the `/judospec:apply` phase.

3. **No filesystem archival:** Despite the name "archive", there is no physical archival (moving files to an archive directory). It is purely a status flag in the SQLite registry. The change directory and all its artifacts remain in place.

4. **Change ID resolution:** Falls through 3 strategies: (a) explicit argument, (b) `JUDOSPEC_CHANGE_ID` env var, (c) query registry for active change. Both hooks implement this independently.

5. **Consumer DB evidence:** The webshop project has 3 archived entries in the registry DB. One (`add-backend-and-frontend-for-the-webshop-model`) has `active_phase='apply'` (not 'archived'), suggesting it was archived via `register_change.py`'s upsert (which set status='archived') but the `archive_change.py` hook may have failed to overwrite `active_phase` to 'archived', OR it was set by a different mechanism. The other two have `active_phase='archived'` as expected.
