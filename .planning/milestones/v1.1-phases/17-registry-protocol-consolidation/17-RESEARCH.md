# Phase 17: Registry & Protocol Consolidation - Research

**Researched:** 2026-02-19
**Domain:** JUDOSPEC registry consolidation, script elimination, supervision removal, loop detection
**Confidence:** HIGH

## Summary

Phase 17 is a consolidation phase that eliminates three redundant data sources (`meta.json`, `state.md`, `supervision_level` settings) and two redundant scripts (`update_state.py`, `manage_registry.py`) by migrating all consumers to `registry.db` via `judospec_registry.py`. It also replaces counter-based retry limits with intelligent gap comparison loop detection, and audits all guard hooks for consistent XML denial format.

This is an internal template refactoring -- no new libraries, no new external dependencies. The entire scope involves editing existing `.hbs` template files and Python scripts within the `judo-esm-fullstack-project-template-root/src/main/resources/` tree. The codebase is well-structured with clear patterns from Phases 15-16 (XML deny protocol, script consolidation) that Phase 17 extends.

**Primary recommendation:** Execute the four plans sequentially in the order: (A) meta.json elimination, (B) state.md elimination, (C) supervision + retry removal + gap comparison, (D) guard audit. Each plan is independently testable.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**state.md elimination:**
- `judospec/state.md` is eliminated entirely from consumer projects -- template stops generating it
- All 6 JUDOSPEC commands and 2+ hooks that currently read state.md migrate to registry.db queries via `judospec_registry.py` subcommands
- `update_state.py` script is deleted -- registry handles all state tracking
- Commands should NEVER read files (Read is not in their allowed tools) -- current instructions that say "Read state.md" are already broken and must be replaced with Bash calls to registry scripts
- Active change resolution simplifies to: (1) argument, (2) registry query, (3) prompt user -- no file-based fallbacks
- Hooks (inject-change-context.py, phase-complete.py) also simplify to registry-only queries -- no state.md or meta.json fallback chains
- Quick CLI status query added as `judospec_registry.py status` subcommand -- AGENTS.md references this for status checks instead of "check state.md"
- Registry stores change directory paths so commands get both change ID and directory from one query, then only Glob if discovering unexpected files

**meta.json elimination:**
- `meta.json` is completely eliminated from template generation -- no creation, no reading, no scanning
- `register_change.py` stops writing meta.json anchor files to change directories
- `manage_registry.py` scan subcommands (--scan-active, --scan-active-fallback) are removed
- `manage_registry.py` remaining functionality merged into `judospec_registry.py` -- single registry script for all operations
- New consumer projects never see meta.json; existing meta.json files in old projects become inert artifacts

**supervision_level elimination:**
- `supervision_level` removed entirely from: settings.json, guard_common.py, apply.md.hbs, register_change.py, update_settings.py
- `--user-check` flag removed from apply command
- guard_common.py retains model file protection and shared infrastructure (block_response, parse_hook_input, etc.) -- only supervision code stripped
- Change registration always proceeds automatically (no supervision gating)

**retry settings and loop detection:**
- All retry settings removed from settings.json: `model_verify_max_retries`, `acceptance_verify_max_retries`, `max_iterations`
- `verify-retry-limit.py` hook deleted -- no more counter-based retry limits
- Registry schema simplified: drop `model_verify_retries` column, rename `acceptance_verify_retries` to `verify_retries` (single counter)
- `reset-retry-counters.py` hook deleted (nothing to reset)
- Model verification (T-VERIFY-MODEL mid-pipeline) has NO retry limit -- loops freely as part of normal pipeline operation
- Apply backpropagation loop replaces counter with **gap comparison**: compare current verification gaps to previous round's gaps; if same gaps reappear after fix attempt, pipeline detects circular behavior and exits gracefully
- Console-only summary on exit (no persistent summary file) -- verification.md already captures persistent error state
- Remaining workflow settings after cleanup: `max_concurrent`, `auto_commit`

**Guard audit:**
- Audit ALL guard hooks to verify they use `block_response()` from guard_common.py consistently for XML `<denial>` format
- Ensure no hook constructs its own XML manually (prevents double-wrapping issue from Phase 16)

**Migration ordering:**
- Plan ordering: (A) meta.json elimination -> (B) state.md elimination -> (C) supervision + retry removal + gap comparison loop -> (D) guard audit
- A and B are separate plans (independently testable)
- C is a single plan (removal + replacement are tightly coupled)
- D is a standalone plan (focused audit scope)

### Claude's Discretion

- Exact `judospec_registry.py` subcommand naming for new operations (get-active, set-active, status, etc.)
- Gap comparison algorithm details (exact text matching vs semantic similarity)
- How to handle the transition for `update_settings.py --read` mode consumers after settings fields are removed
- Registry schema migration approach (ALTER TABLE vs recreate)

### Deferred Ideas (OUT OF SCOPE)

- Model-transform dedicated subagent (splitting T-VERIFY-MODEL into its own agent with judo-model-cli-readonly) -- considered and rewound during discussion. Could be a future optimization phase.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| REG-01 | All meta.json data moved to registry.db; meta.json file eliminated from change lifecycle | Plan A: register_change.py stops writing meta.json, manage_registry.py scan subcommands removed and remaining ops merged into judospec_registry.py, help.md/inject-change-context.py meta.json fallbacks removed |
| REG-02 | All state.md parsing eliminated; update_state.py eliminated (absorbs CONSOL-02) | Plan B: 6 commands and 3+ hooks migrated from state.md reads to registry Bash calls, update_state.py deleted, state.md.hbs + YAML registration removed |
| SUP-01 | supervision_level unified with XML deny protocol | Plan C: supervision_level removed from settings.json/guard_common.py/apply.md.hbs/update_settings.py/register_change.py, --user-check flag removed, check_supervision deleted from all 8 guard hooks |
| CONSOL-02 | update_state.py elimination (absorbed into REG-02) | Plan B: update_state.py script deleted, YAML registration removed, all 4 callers (apply, proposal, research, archive) migrated to registry operations |
</phase_requirements>

## Standard Stack

### Core

This phase uses no external libraries. All changes are within the existing template stack:

| Technology | Purpose | Why Standard |
|------------|---------|--------------|
| Python 3 (stdlib) | Script and hook implementation | Already used by all existing scripts |
| SQLite 3 (via Python sqlite3) | Registry database | Already the registry backend |
| Handlebars (.hbs) templates | Template source format | Project template engine |

### Supporting

| Tool | Purpose | When to Use |
|------|---------|-------------|
| `judospec_registry.py` | Single registry script -- all DB operations | Every consumer that needs change state |
| `guard_common.py` | Shared guard utilities -- block_response, model protection | Every guard hook's denial path |
| `fullstack-project.yaml` | Template registration | Adding/removing template files |

### Alternatives Considered

N/A -- this is internal consolidation, no technology choices needed.

## Architecture Patterns

### Current Architecture (Before Phase 17)

```
State Sources (3 redundant):
  state.md ------> 6 commands, 3 hooks read it
  meta.json -----> manage_registry.py scans it, inject-change-context.py falls back to it
  registry.db ---> judospec_registry.py (canonical source)

Scripts (3, should be 1):
  judospec_registry.py   -- core registry module (Python library + CLI)
  manage_registry.py     -- wrapper: --list-active, --delete, --scan-active, --scan-active-fallback
  update_state.py        -- writes judospec/state.md file

Supervision:
  settings.json.supervision_level -> guard_common.py.check_supervision() -> 8 guard hooks
  apply.md.hbs reads supervision_level, has --user-check flag, inline if/else blocks

Retry:
  settings.json: model_verify_max_retries, acceptance_verify_max_retries, max_iterations
  registry.db: model_verify_retries, acceptance_verify_retries columns
  verify-retry-limit.py: PreToolUse hook increments counter, blocks at limit
  reset-retry-counters.py: PreToolUse hook resets on /judospec:apply invocation
```

### Target Architecture (After Phase 17)

```
State Source (1, canonical):
  registry.db ---> judospec_registry.py subcommands (only source of truth)

Script (1):
  judospec_registry.py   -- all registry operations as subcommands
                            (list, get, status, get-active, delete, update-phase, ...)

Supervision:
  REMOVED entirely. All hooks auto-proceed. No --user-check flag.

Retry / Loop Detection:
  REMOVED counter-based limits.
  T-VERIFY-MODEL: loops freely (no limit)
  End-pipeline backpropagation: gap comparison detects circular behavior
  verify-retry-limit.py: DELETED
  reset-retry-counters.py: DELETED
  Registry columns: drop model_verify_retries, rename acceptance_verify_retries to verify_retries (single counter for tracking, not limiting)
```

### Pattern 1: Registry CLI Subcommand for Active Change Resolution

**What:** Replace all `state.md` reads and `manage_registry.py --scan-active-fallback` calls with a single `judospec_registry.py get-active` subcommand.

**When to use:** Every command's "Resolve Active Change" step (apply, proposal, research, archive, help, resume).

**Example:**

```python
# In judospec_registry.py CLI -- new "get-active" subcommand
elif args.command == "get-active":
    changes = get_active_changes()
    if changes:
        # Output just the change_id for easy Bash capture
        print(changes[0]["change_id"])
    else:
        print("", file=sys.stderr)
        sys.exit(1)
```

```markdown
# In commands (apply.md.hbs, proposal.md.hbs, etc.) -- replacement for state.md read
CHANGE_ID=$(python3 .claude/scripts/judospec_registry.py get-active)
```

**Recommendation:** Name the subcommand `get-active` (prints just the change_id). Also add `get-active-json` for cases needing full record (change_id + directory + phase).

### Pattern 2: Registry CLI for Phase Updates (Replaces update_state.py)

**What:** Replace `update_state.py --change-id X --phase Y --status Z` calls with `judospec_registry.py update-phase`.

**When to use:** Every command's state registration step (apply Step 2, proposal Step 2, research Step 2, archive Step 2).

**Example:**

```python
# In judospec_registry.py CLI -- new "update-phase" subcommand
elif args.command == "update-phase":
    conn = ensure_registry()
    try:
        execute_with_retry(conn,
            "UPDATE changes SET active_phase = ?, last_updated = CURRENT_TIMESTAMP WHERE change_id = ?",
            (args.phase, args.change_id))
    finally:
        conn.close()
    print(f"Phase updated: {args.change_id} -> {args.phase}")
```

```markdown
# In commands -- replacement for update_state.py
python3 .claude/scripts/judospec_registry.py update-phase --change-id "<change-id>" --phase apply
```

### Pattern 3: Gap Comparison Loop Detection

**What:** Replace counter-based MAX_RETRIES with gap text comparison to detect circular fix attempts.

**When to use:** Apply command Step 7 backpropagation loop.

**Algorithm recommendation (exact text matching):**

```
previous_gaps = ""

LOOP:
  1. Run verification -> extract <gaps> XML text
  2. If no gaps: SUCCESS, exit loop
  3. current_gaps = normalize(gap_text)  # sort gap items, strip whitespace
  4. If current_gaps == previous_gaps:
       CIRCULAR DETECTED -- same gaps after fix attempt
       Display console summary, EXIT loop gracefully
  5. previous_gaps = current_gaps
  6. Run backpropagation + fix tasks
  7. GOTO 1
```

**Why exact text matching over semantic similarity:** The verifier produces structured XML `<gaps>` elements. The same gaps will produce the same XML text. Semantic comparison adds complexity for no benefit in this context -- if the gap text is different, the fix attempt made progress (even if it didn't fully resolve). If identical, the fix was ineffective.

**Normalization strategy:** Sort `<gap>` child elements alphabetically by their text content, strip leading/trailing whitespace. This handles ordering differences while catching true duplicates.

### Anti-Patterns to Avoid

- **Partial migration:** Do not leave some commands reading state.md and others using registry. Either all use registry or the migration is incomplete.
- **Silent fallback chains:** Do not add "try registry, fall back to state.md" -- the decision is to eliminate state.md entirely. Fallbacks create invisible dependencies.
- **Reusing supervision_level for something else:** The decision is to remove it completely, not repurpose the settings field.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Active change resolution | Custom file parsing in each command | `judospec_registry.py get-active` subcommand | Single source of truth, one implementation to maintain |
| Phase state updates | File writes to state.md | `judospec_registry.py update-phase` subcommand | Atomic, concurrent-safe via SQLite |
| Loop detection | Counter-based limits with settings | Gap text comparison in apply.md.hbs | No configuration needed, detects actual circular behavior |
| XML denial format | Manual XML construction in hooks | `block_response()` from guard_common.py | Centralized escaping, consistent format |

**Key insight:** Every "don't hand-roll" item is already partially implemented. The task is to finish the consolidation by removing the old implementations, not to build new ones.

## Common Pitfalls

### Pitfall 1: Missing Consumer During state.md Elimination

**What goes wrong:** A command or hook still references state.md after migration, causing silent failures in consumer projects.
**Why it happens:** state.md is referenced in 10+ locations across commands, hooks, and docs. Easy to miss one.
**How to avoid:** Use the complete consumer inventory (below). After implementation, `grep -r "state\.md"` in the template resources directory must return zero results (excluding only the RESEARCH.md itself).
**Warning signs:** Any reference to `judospec/state.md` or `update_state.py` in generated output.

### Pitfall 2: manage_registry.py Callers Left Behind

**What goes wrong:** Commands still call `python3 .claude/scripts/manage_registry.py` after the script is deleted.
**Why it happens:** manage_registry.py is used in resume.md.hbs (--list-active, --delete) and apply/proposal (--scan-active-fallback).
**How to avoid:** Every `manage_registry.py` call must be replaced with equivalent `judospec_registry.py` subcommand. Search for `manage_registry` across all templates.
**Warning signs:** "ModuleNotFoundError" or "No such file" errors in consumer projects.

### Pitfall 3: fullstack-project.yaml Registration Orphans

**What goes wrong:** YAML still registers deleted files (update_state.py, state.md, manage_registry.py, verify-retry-limit.py, reset-retry-counters.py), or new files are not registered.
**Why it happens:** YAML registration is separate from template file changes.
**How to avoid:** For each deleted file, also delete its YAML entry. For modified files (judospec_registry.py), verify the existing entry.
**Warning signs:** Build generates files that should not exist, or fails to generate files that should.

### Pitfall 4: Schema Migration Breaking Existing Registries

**What goes wrong:** Existing consumer projects with registry.db crash when the schema changes (dropping/renaming columns).
**Why it happens:** SQLite does not support DROP COLUMN before version 3.35.0. ALTER TABLE RENAME COLUMN requires 3.25.0.
**How to avoid:** Use the existing migration pattern in `_migrate_schema()` -- ADD columns, handle "duplicate column" errors. For dropping columns, do nothing (old columns become inert). For renaming, add the new column and let old column go unused.
**Warning signs:** `sqlite3.OperationalError` during ensure_registry() in consumer projects.

### Pitfall 5: Hook check_supervision Imports After Removal

**What goes wrong:** Guard hooks still import `check_supervision` from guard_common.py after it's removed.
**Why it happens:** 8 guard hooks import and call `check_supervision`. Must remove both the import and the call.
**How to avoid:** For each of the 8 guards that import check_supervision, remove it from the import line AND remove the `check_supervision(tool_name, AGENT_NAME)` call.
**Warning signs:** ImportError in guard hooks at runtime.

### Pitfall 6: reset-retry-counters.py Manual XML Construction

**What goes wrong:** The guard audit misses `reset-retry-counters.py` because it's in `lifecycle/` not `guards/`.
**Why it happens:** The file constructs `<denial>` XML manually (line 63) instead of using `block_response()`.
**How to avoid:** Since this hook is being deleted entirely (per retry settings decision), this is automatically resolved. But the guard audit should still check non-guard hooks.
**Warning signs:** N/A (file is deleted in Plan C).

## Code Examples

### Example 1: judospec_registry.py New Subcommands

The existing CLI already has `init`, `list`, `get`, `status`. New subcommands needed:

```python
# get-active: Print just the active change ID (for Bash capture in commands)
get_active_parser = subparsers.add_parser("get-active", help="Print active change ID")

# get-active-json: Print full active change record as JSON
get_active_json_parser = subparsers.add_parser("get-active-json", help="Print active change as JSON")

# update-phase: Update active_phase for a change
update_phase_parser = subparsers.add_parser("update-phase", help="Update change phase")
update_phase_parser.add_argument("--change-id", required=True)
update_phase_parser.add_argument("--phase", required=True)

# list-active: Print all active changes as JSON (replaces manage_registry.py --list-active)
list_active_parser = subparsers.add_parser("list-active", help="List active changes as JSON")

# delete: Delete a change entry (replaces manage_registry.py --delete)
delete_parser = subparsers.add_parser("delete", help="Delete change entry")
delete_parser.add_argument("change_id", help="Change ID to delete")
```

### Example 2: Command Active Change Resolution (Simplified)

Before (apply.md.hbs Step 2):
```markdown
1. If a `change-id` argument was provided -> use that
2. Read `judospec/state.md` -> look for `ID:` line in `## Current Change` section
3. CHANGE_ID=$(python3 .claude/scripts/manage_registry.py --scan-active-fallback)
4. Prompt user
```

After:
```markdown
1. If a `change-id` argument was provided -> use that
2. CHANGE_ID=$(python3 .claude/scripts/judospec_registry.py get-active)
3. If still no change found -> prompt user with AskUserQuestion
```

### Example 3: guard_common.py After Supervision Removal

```python
# REMOVED: _load_supervision_level(), get_supervision_level(), check_supervision()
# REMOVED: MUTATING_TOOLS, SUPERVISION_PHASE_BOUNDARY, SUPERVISION_DEBUG constants

# RETAINED: block_response(), allow_response(), _escape_xml()
# RETAINED: has_protected_extension(), check_model_file_access()
# RETAINED: check_read_model_file(), check_grep_model_file(), check_write_model_file()
# RETAINED: reject_shell_metacharacters(), check_bash_model_access()
# RETAINED: parse_hook_input(), validate_required_fields()
```

### Example 4: Gap Comparison Loop Detection in apply.md.hbs Step 7

```markdown
**Loop detection (replaces counter-based MAX_RETRIES):**

previous_gap_text = ""

while verification_status == fail:

  1. Extract <gaps> text from verifier result, normalize (sort gap items, strip whitespace)

  2. If normalized gap text == previous_gap_text:
     CIRCULAR BEHAVIOR DETECTED. Display:
     > Backpropagation detected circular behavior -- same gaps reappeared after fix attempt.
     > Remaining gaps: see judospec/changes/<change-id>/verification.md
     > Re-run /judospec:apply to try fresh, or fix gaps manually.
     Break loop.

  3. previous_gap_text = normalized gap text

  4. [existing backpropagation + fix task + re-verify logic]
```

### Example 5: update_settings.py --read After Cleanup

```python
# Before: outputs supervision_level, max_concurrent, max_iterations, auto_commit
# After: outputs max_concurrent, auto_commit only

result = {
    "max_concurrent": agents.get("max_concurrent", 3),
    "auto_commit": version_control.get("auto_commit", True),
}
```

## Detailed Consumer Inventory

### state.md Consumers (All Must Migrate)

| # | File | Usage | Replacement |
|---|------|-------|-------------|
| 1 | `apply.md.hbs` (Step 2, line 183) | Reads state.md for active change ID | `judospec_registry.py get-active` |
| 2 | `apply.md.hbs` (Step 2, line 209) | Calls `update_state.py` to register change | `judospec_registry.py update-phase` |
| 3 | `proposal.md.hbs` (Step 2, line 124) | Reads state.md for active change ID | `judospec_registry.py get-active` |
| 4 | `proposal.md.hbs` (Step 2, line 138) | Calls `update_state.py` to register change | `judospec_registry.py update-phase` |
| 5 | `research.md.hbs` (Step 2, lines 119/153) | Reads state.md for active change ID | `judospec_registry.py get-active` |
| 6 | `research.md.hbs` (Step 2, line 166) | Calls `update_state.py` to register change | `judospec_registry.py update-phase` |
| 7 | `archive.md.hbs` (Step 1, line 31) | Reads state.md for active change ID | `judospec_registry.py get-active` |
| 8 | `archive.md.hbs` (Step 2, line 38) | Calls `update_state.py` to reset state | `judospec_registry.py update-phase --phase idle` or just let archive-change.py hook handle it |
| 9 | `help.md.hbs` (lines 24, 131, 248, 265, 308) | References state.md for status checks and routing | Replace with `judospec_registry.py status` and `get-active` |
| 10 | `resume.md.hbs` (no direct state.md read) | Uses `manage_registry.py --list-active` (indirectly) | `judospec_registry.py list-active` |
| 11 | `inject-change-context.py.hbs` (lines 61-76) | Strategy 1: reads state.md for change ID | Registry query via `get_active_changes()` |
| 12 | `phase-complete.py.hbs` (lines 58-81) | Reads state.md for change ID fallback | Registry query only |
| 13 | `archive-change.py.hbs` (lines 47-70) | Reads state.md for change ID fallback | Registry query only |
| 14 | `register_change.py.hbs` (lines 131-145) | Reads state.md for change ID | Registry query only |
| 15 | `AGENTS.md.hbs` (line 227) | "Check state.md" for routing | Replace with `judospec_registry.py status` |
| 16 | `state.md.hbs` template file | The file itself | DELETE template + YAML entry |
| 17 | `update_state.py.hbs` script | The script itself | DELETE template + YAML entry |

### meta.json Consumers (All Must Migrate)

| # | File | Usage | Replacement |
|---|------|-------|-------------|
| 1 | `register_change.py.hbs` (lines 220-285) | `write_meta_json()` function + call on line 369 | Delete function and call |
| 2 | `manage_registry.py.hbs` (lines 97-126) | `scan_meta_json_fallback()` function | Delete function (and entire file) |
| 3 | `manage_registry.py.hbs` (lines 129-159) | `scan_active()` with meta.json fallback | Delete (merged into judospec_registry.py get-active) |
| 4 | `inject-change-context.py.hbs` (lines 78-98) | Strategy 2: scans meta.json files | Delete fallback strategy |
| 5 | `help.md.hbs` (lines 24, 249, 264, 307) | References meta.json for status checks | Replace with registry queries |
| 6 | `apply.md.hbs` (Step 2, line 59 task desc) | Task description mentions meta.json | Update description text |
| 7 | `proposal.md.hbs` (Step 2, line 50 task desc) | Task description mentions meta.json | Update description text |

### manage_registry.py Consumers (All Must Migrate)

| # | File | Usage | Replacement |
|---|------|-------|-------------|
| 1 | `resume.md.hbs` (line 175) | `--list-active` for change selection menu | `judospec_registry.py list-active` |
| 2 | `resume.md.hbs` (line 480) | `--delete` for orphan cleanup | `judospec_registry.py delete <id>` |
| 3 | `apply.md.hbs` (line 186) | `--scan-active-fallback` for change resolution | `judospec_registry.py get-active` |
| 4 | `proposal.md.hbs` (line 127) | `--scan-active-fallback` for change resolution | `judospec_registry.py get-active` |

### supervision_level Consumers (All Must Be Stripped)

| # | File | Usage | Action |
|---|------|-------|--------|
| 1 | `settings.json.hbs` (line 24) | `supervision_level: 0` field | Remove field |
| 2 | `guard_common.py.hbs` (lines 49-118) | `MUTATING_TOOLS`, `SUPERVISION_*` constants, `_load_supervision_level()`, `get_supervision_level()`, `check_supervision()` | Delete all supervision code |
| 3 | `apply.md.hbs` (30+ lines) | `--user-check` flag, supervision_level checks in Steps 1/3/6/7 | Remove flag + all supervision if/else blocks |
| 4 | `update_settings.py.hbs` (line 100) | Outputs `supervision_level` in `--read` mode | Remove from output |
| 5 | `judospec_registry.py.hbs` (line 41) | `DEFAULT_SETTINGS` includes `supervision_level` | Remove from defaults |
| 6 | `register_change.py.hbs` (lines 363-366) | Phase boundary supervision signal | Remove if block |
| 7 | `model-designer-guard.py.hbs` (lines 25, 61) | Imports and calls `check_supervision` | Remove import + call |
| 8 | `verifier-guard.py.hbs` (lines 25, 95) | Imports and calls `check_supervision` | Remove import + call |
| 9 | `backend-researcher-guard.py.hbs` (lines 25, 88) | Imports and calls `check_supervision` | Remove import + call |
| 10 | `backpropagator-guard.py.hbs` (lines 24, 41) | Imports and calls `check_supervision` | Remove import + call |
| 11 | `git-manager-guard.py.hbs` (lines 25, 105) | Imports and calls `check_supervision` | Remove import + call |
| 12 | `proposal-writer-guard.py.hbs` (lines 25, 42) | Imports and calls `check_supervision` | Remove import + call |
| 13 | `frontend-researcher-guard.py.hbs` (lines 25, 88) | Imports and calls `check_supervision` | Remove import + call |
| 14 | `model-researcher-guard.py.hbs` (lines 25, 85) | Imports and calls `check_supervision` | Remove import + call |
| 15 | `help.md.hbs` (line 180) | Documents `--user-check` flag | Remove flag documentation |
| 16 | `AGENTS.md.hbs` (line 333) | References supervision levels in settings docs | Simplify settings description |
| 17 | `research.md.hbs` (line 88) | References `max_iterations` in settings-driven limits | Remove `max_iterations` reference |
| 18 | `proposal.md.hbs` (line 75) | References `max_iterations` in settings-driven limits | Remove `max_iterations` reference |
| 19 | `resume.md.hbs` (line 76) | References `max_iterations` in settings-driven limits | Remove `max_iterations` reference |

### Retry System Consumers (All Must Be Modified or Deleted)

| # | File | Usage | Action |
|---|------|-------|--------|
| 1 | `settings.json.hbs` (lines 25-27) | `max_iterations`, `model_verify_max_retries`, `acceptance_verify_max_retries` | Remove all three |
| 2 | `verify-retry-limit.py.hbs` | PreToolUse hook, counter-based blocking | DELETE entirely + YAML entry |
| 3 | `reset-retry-counters.py.hbs` | PreToolUse hook, resets counters | DELETE entirely + YAML entry |
| 4 | `apply.md.hbs` (frontmatter lines 19-21) | Registers `reset-retry-counters.py` hook | Remove hook registration |
| 5 | `apply.md.hbs` (frontmatter lines 26-28) | Registers `verify-retry-limit.py` hook | Remove hook registration |
| 6 | `apply.md.hbs` (Step 3, lines 222-228) | Reads `supervision_level`, `max_iterations` from settings | Simplify to `max_concurrent` + `auto_commit` only |
| 7 | `apply.md.hbs` (Step 7, lines 629-695) | Counter-based retry loop with MAX_RETRIES=3 | Replace with gap comparison loop |
| 8 | `judospec_registry.py.hbs` (lines 218-219) | Schema migration adds `model_verify_retries`, `acceptance_verify_retries` | Modify migration: add `verify_retries` instead |
| 9 | `judospec_registry.py.hbs` (lines 411-505) | `get_retry_counters()`, `increment_retry_counter()`, `reset_retry_counters()` | Remove `get_retry_counters` and `reset_retry_counters`, simplify `increment_retry_counter` to single `verify_retries` column |

### Files to DELETE (Template + YAML Registration)

| # | Template File | YAML Lines | Why |
|---|---------------|------------|-----|
| 1 | `update_state.py.hbs` | 1215-1220 | Script eliminated (REG-02) |
| 2 | `manage_registry.py.hbs` | 1229-1234 | Merged into judospec_registry.py (REG-01) |
| 3 | `judospec/state.md.hbs` | 1264-1268 | File eliminated (REG-02) |
| 4 | `verify-retry-limit.py.hbs` | 1052-1057 | Hook eliminated (retry removal) |
| 5 | `reset-retry-counters.py.hbs` | 1149-1154 | Hook eliminated (retry removal) |

### Guard Audit Findings (Plan D)

All 8 agent guard hooks correctly use `block_response()` from guard_common.py for denials. No guard constructs XML manually.

Non-guard hooks that use exit(2) or construct XML:

| # | File | Issue | Action |
|---|------|-------|--------|
| 1 | `reset-retry-counters.py.hbs` (line 63) | Constructs `<denial>` XML manually | N/A -- file deleted in Plan C |
| 2 | 5 validator hooks | Use `sys.exit(2)` with plain text | These are **validators** (PostToolUse:Write), not guards. They tell agents to fix output format, not deny tool calls. Plain text is correct for validators -- they should NOT use `<denial>` XML since their errors are agent-facing, not orchestrator-facing. |
| 3 | `guard_common.py.hbs` `check_supervision()` | Uses `block_response()` but with supervision-specific messages | N/A -- function deleted in Plan C |

**Guard audit conclusion:** All guards are already compliant after Phase 16's DENY-01 work. The only non-compliant file (`reset-retry-counters.py`) is being deleted. Validators are correctly excluded from the denial format requirement.

## Schema Migration Recommendations

### Approach: ADD New Column + Leave Old Columns Inert

SQLite limitations:
- `DROP COLUMN` requires SQLite 3.35.0+ (Ubuntu 22.04 ships 3.37, but 20.04 ships 3.31)
- `ALTER TABLE RENAME COLUMN` requires SQLite 3.25.0+ (safe on most modern systems)

**Recommendation:** Use the existing `_migrate_schema()` pattern:
1. ADD new `verify_retries INTEGER DEFAULT 0` column
2. Do NOT drop `model_verify_retries` or `acceptance_verify_retries` -- they become inert
3. New code uses only `verify_retries` column
4. Old columns remain in schema but are never read/written

This is the safest approach:
- No risk of SQLite version incompatibility
- Existing registries with data in old columns are unaffected
- No data migration needed (counters start fresh each apply run anyway)

### update_settings.py --read Transition

After removing `supervision_level`, `max_iterations`, `model_verify_max_retries`, and `acceptance_verify_max_retries` from settings.json, the `--read` output changes from:

```json
{"supervision_level": 0, "max_concurrent": 3, "max_iterations": 20, "auto_commit": true}
```

To:

```json
{"max_concurrent": 3, "auto_commit": true}
```

Consumers of `--read`:
- `apply.md.hbs` Step 3: reads all 4 fields -- must update to read only 2
- No other command uses `update_settings.py --read`

This is a clean transition since the only consumer is also being modified in the same plan.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| state.md file for change tracking | registry.db for all state | Phase 17 | Atomic, concurrent-safe, queryable |
| meta.json anchor files per change | registry.db stores change metadata | Phase 17 | No file-based fallbacks, single source |
| supervision_level gating | Removed entirely | Phase 17 | Simpler hooks, no conditional paths |
| Counter-based retry limits | Gap comparison loop detection | Phase 17 | Detects actual circular behavior |
| 3 separate registry scripts | 1 unified judospec_registry.py | Phase 17 | Single entry point, fewer imports |

## Open Questions

1. **`max_iterations` removal scope**
   - What we know: `max_iterations` is referenced in apply, research, proposal, and resume command docs as a settings-driven limit.
   - What's unclear: Should the *concept* of iteration limits be removed from command docs, or just the specific `max_iterations` setting? The setting is removed from settings.json, but commands may still want a hardcoded safety limit.
   - Recommendation: Remove the `max_iterations` setting and its references from "Settings-Driven Limits" sections. The apply command's gap comparison loop provides a natural termination condition. For other commands, the existing Task Management Protocol already has completion requirements.

2. **AGENTS.md.hbs inline Python for mini-apply registry**
   - What we know: AGENTS.md.hbs (lines 88-99, 184-198) has inline Python for mini-apply registry operations. Phase 15 established the zero-inline-Python convention for apply.md.hbs.
   - What's unclear: Should these be extracted to scripts in Phase 17, or is that a separate concern?
   - Recommendation: Out of scope for Phase 17 (not in any requirement). Note as a future cleanup item if desired.

3. **Registry `change_dir` column**
   - What we know: Context decision says "Registry stores change directory paths so commands get both change ID and directory from one query." The current schema does not have a `change_dir` column.
   - What's unclear: Is adding this column required, or is the convention `judospec/changes/<change_id>/` sufficient?
   - Recommendation: The convention is sufficient and already universal. Adding a column would duplicate derivable information. Commands can derive the path from `change_id`. Skip adding this column -- it adds schema complexity without value since the path is always `judospec/changes/<change_id>/`.

## Sources

### Primary (HIGH confidence)
- Direct codebase analysis of all template files in `judo-esm-fullstack-project-template-root/src/main/resources/`
- Phase 15 and Phase 16 plan files (XML deny protocol, script consolidation patterns)
- Current REQUIREMENTS.md and ROADMAP.md for requirement definitions

### Secondary (MEDIUM confidence)
- SQLite documentation for ALTER TABLE limitations (verified against Python sqlite3 module)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- no external dependencies, pure internal refactoring
- Architecture: HIGH -- patterns verified against existing code, all consumers inventoried
- Pitfalls: HIGH -- each pitfall documented from specific code locations found during research
- Consumer inventory: HIGH -- comprehensive grep searches across all template files with line numbers

**Research date:** 2026-02-19
**Valid until:** 2026-03-19 (stable -- internal template, no external dependency drift)
