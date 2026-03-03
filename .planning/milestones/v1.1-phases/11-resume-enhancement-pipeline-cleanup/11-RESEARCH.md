# Phase 11: Resume Enhancement & Pipeline Cleanup - Research

**Researched:** 2026-02-16
**Domain:** JUDOSPEC registry, CLI dashboard, hook wiring, phase state machine
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Dashboard display
- New `status` subcommand in `judospec_registry.py` — the single script that does all formatting and printing
- Dashboard calls `get_tasks.py` internally to show task progress (X/Y) per change
- Pre-formatted text output with ANSI terminal colors (green=active, yellow=in-progress, dim=complete)
- Active changes only — no archived changes shown
- Two separate sections: **Full Pipeline Changes** and **Quick Changes** (mini-apply)
- Each change entry shows: change_id, active_phase, task progress, files touched count, last_updated
- Per-change next-step hint at the bottom (e.g., "Next: /judospec:apply add-customer-feature")

#### Phase state granularity
- Started/complete pairs for every pipeline phase:
  - `research` / `research-complete`
  - `proposal` / `proposal-complete`
  - `apply` / `apply-complete` (apply-complete already exists)
  - `verify` / `verify-complete`
- Mini-apply states: `mini-apply` / `mini-apply-complete`
- Existing states preserved: `idle`, `archived`

#### Quick-status flow
- Resume command shows the dashboard FIRST (calls `judospec_registry.py status`), then offers: "Resume a change?" with Yes/No
- "Just checking" = select No, clean exit after seeing the dashboard — purely read-only, no registry side effects
- AGENTS.md STATUS/RESEARCH routing updated: status queries route directly to `judospec_registry.py status` (not just through resume)
- Dashboard output includes per-change next-step guidance based on active_phase

#### Hook wiring for phase states
- `register_change.py` (SubagentStop hook) sets the **started** state (e.g., `apply` when judospec:apply spawns)
- Command Stop hooks set the **complete** state (e.g., `apply-complete` when judospec:apply finishes)
- Clean separation: SubagentStop = started, command Stop = complete
- Same pattern for all phases: research, proposal, apply, verify

#### Mini-apply registry tracking
- AGENTS.md mini-apply steps call `judospec_registry.py` directly via Bash to register/update quick changes
- Mini-apply Step 1 (or early) registers the quick change with state `mini-apply`
- Mini-apply Step 6/7 updates state to `mini-apply-complete`

#### Scope narrowing
- Dead code removal (judo-deployment) deferred to Phase 12
- Settings consumption audit deferred to Phase 12
- ROADMAP.md success criteria to be updated to reflect narrowed scope

### Claude's Discretion
- Exact ANSI color scheme and Unicode symbols for the dashboard
- Dashboard column widths and alignment formatting
- How `judospec_registry.py status` is imported/called by resume command vs AGENTS.md
- Error handling for missing get_tasks.py data (graceful degradation)

### Deferred Ideas (OUT OF SCOPE)
- **Lifecycle git delegation** — phase-complete.py and archive-change.py should delegate git ops to judo-git-manager via XML delegation pattern, gated by settings.json. Deferred to Phase 12.
- **Dead code removal** — judo-deployment agent removal (template, yaml registration, AGENTS.md reference). Deferred to Phase 12.
- **Settings consumption audit** — verifying commands/hooks that reference settings.json actually read from it. Deferred to Phase 12.
- **last_viewed column** — tracking when user last checked status without modifying last_updated. Decided against.
</user_constraints>

## Summary

Phase 11 enhances the `/judospec:resume` command with a rich status dashboard, adds granular phase state tracking (started/complete pairs for every pipeline phase), wires hooks for state transitions, and enables mini-apply registry tracking. The scope has been narrowed from the original ROADMAP.md -- CLEAN-01, CLEAN-02, and CLEAN-03 are deferred to Phase 12.

The implementation touches four interconnected systems: (1) the `judospec_registry.py` script gains a `status` subcommand with ANSI-formatted dashboard output, (2) `register_change.py` continues to set "started" phase states, (3) new per-command Stop hooks (or a generalized `phase-complete.py`) set "complete" phase states, (4) the resume command and AGENTS.md become thin callers of the dashboard script.

**Primary recommendation:** Build bottom-up -- first extend the registry with the `status` subcommand and phase-state logic, then wire the hooks for all commands, then update resume.md.hbs and AGENTS.md.hbs as thin callers.

## Standard Stack

### Core
| Component | Location | Purpose | Current State |
|-----------|----------|---------|---------------|
| `judospec_registry.py.hbs` | `.claude/scripts/` | SQLite registry with CLI subcommands | Has `init`, `list`, `get` -- needs `status` |
| `register_change.py.hbs` | `.claude/hooks/judospec/registry/` | SubagentStop/Stop hook setting active_phase | Sets started state (e.g., `apply`) |
| `phase-complete.py.hbs` | `.claude/hooks/judospec/lifecycle/` | Stop hook setting phase-complete state | Only exists for apply (`apply-complete`) |
| `get_tasks.py.hbs` | `.claude/scripts/` | Fetches tasks from Claude Code native storage | Returns task list with status fields |
| `resume.md.hbs` | `.claude/commands/judospec/` | Resume command orchestrator | Full Clone & Hydrate -- needs dashboard-first flow |
| `AGENTS.md.hbs` | Root template | Meta-agent entry point with routing | STATUS/RESEARCH routing needs update |

### Supporting
| Component | Location | Purpose | Needs Change |
|-----------|----------|---------|--------------|
| `archive-change.py.hbs` | `.claude/hooks/judospec/lifecycle/` | Stop hook for archive command | No changes needed (already sets `archived`) |
| `fullstack-project.yaml` | Root template resources | Template registration | No new templates expected (existing files are modified) |
| `settings.json.hbs` | `.claude/` | Workflow settings | No changes needed |
| `hook-conventions.md.hbs` | `.claude/docs/` | Documents hook behavior | Update to reflect new phase-complete hooks |

## Architecture Patterns

### Current Hook Wiring Pattern

```
Commands (Stop hooks):
  apply.md.hbs:      register_change.py  ->  phase-complete.py (sets apply-complete)
  research.md.hbs:   register_change.py  (no phase-complete hook)
  proposal.md.hbs:   register_change.py  (no phase-complete hook)
  archive.md.hbs:    register_change.py  ->  archive-change.py (sets archived)
  resume.md.hbs:     register_change.py  (no phase-complete hook)

Agents (SubagentStop hooks):
  All 14 agents:     format-agent-decision.py  (XML output formatting)
```

### Target Hook Wiring Pattern (After Phase 11)

```
Commands (Stop hooks):
  apply.md.hbs:      register_change.py  ->  phase-complete.py (sets apply-complete)
  research.md.hbs:   register_change.py  ->  phase-complete.py (sets research-complete)
  proposal.md.hbs:   register_change.py  ->  phase-complete.py (sets proposal-complete)
  archive.md.hbs:    register_change.py  ->  archive-change.py (sets archived)
  resume.md.hbs:     register_change.py  (no phase-complete -- resume is read-only)

Agents (SubagentStop hooks):
  All 14 agents:     format-agent-decision.py  (unchanged)
```

### Pattern 1: Hook Execution Order for Phase State Machine

**What:** Command Stop hooks fire sequentially. `register_change.py` fires first and sets the "started" phase (e.g., `research`). Then `phase-complete.py` fires second and overwrites to "complete" (e.g., `research-complete`). The "started" state is visible during command execution because neither Stop hook has fired yet -- the registry still shows whatever the previous command left.

**When to use:** Every pipeline command that has a phase (research, proposal, apply, verify).

**Key insight:** The "started" state is not set at command start -- it is the state that was left by the *previous* command's `register_change.py`. The flow is:

```
State Machine (example full pipeline):
  idle                    -- initial state
  research                -- set by register_change.py when research command Stop fires
  research-complete       -- set by phase-complete.py when research command Stop fires (immediately after)
  proposal                -- set by register_change.py when proposal command Stop fires
  proposal-complete       -- set by phase-complete.py when proposal command Stop fires
  apply                   -- set by register_change.py when apply command Stop fires
  apply-complete          -- set by phase-complete.py when apply command Stop fires
  archived                -- set by archive-change.py when archive command Stop fires
```

**Important:** During command execution (between invocation and Stop), the registry phase is whatever the previous completed command left. For example, while `/judospec:apply` is running, the registry shows `proposal-complete` (left by the proposal command's phase-complete.py). This is actually correct -- it means "proposal is complete, apply is in progress."

### Pattern 2: Generalized phase-complete.py

**What:** Currently `phase-complete.py` is hardcoded to set `apply-complete`. It needs to become generic -- deriving the phase from the command context (similar to how `register_change.py` derives phase from `agent_type`).

**Implementation approach:**
```python
# Current (hardcoded):
SET active_phase = 'apply-complete'

# New (generic):
phase = derive_phase_from_command(agent_type)  # e.g., "research"
SET active_phase = f'{phase}-complete'          # e.g., "research-complete"
```

**Alternative:** Create separate per-command hooks (research-complete.py, proposal-complete.py). This is worse because it duplicates logic. A single generic `phase-complete.py` with command-aware derivation is cleaner.

### Pattern 3: Dashboard Output as Script Responsibility

**What:** The `status` subcommand in `judospec_registry.py` handles ALL formatting. The resume command and AGENTS.md routing are thin callers that run the script and display its stdout.

**Call pattern:**
```bash
# From resume.md.hbs or AGENTS.md routing:
python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/judospec_registry.py" status
```

**Dashboard structure:**
```
=== JUDOSPEC Dashboard ===

Full Pipeline Changes:
  add-customer-feature    apply-complete   Tasks: 8/12   Files: 15   2026-02-16 10:30
    Next: /judospec:apply add-customer-feature (resume apply wave loop)

  refactor-auth-flow      proposal         Tasks: 3/3    Files: 2    2026-02-15 14:45
    Next: /judospec:apply refactor-auth-flow

Quick Changes:
  fix-customer-search     mini-apply-complete   Tasks: 1/1   Files: 1   2026-02-16 11:00
    Complete

No changes? Start with: /judospec:research <topic>
```

### Pattern 4: Mini-Apply Registry Integration

**What:** AGENTS.md mini-apply steps call `judospec_registry.py` directly via Bash to register and update quick changes. No hook wiring needed -- the meta-agent (AGENTS.md) executes inline Bash.

**Registration call (Step 1 of mini-apply):**
```bash
python3 -c "
import sys
sys.path.insert(0, '\$CLAUDE_PROJECT_DIR/.claude/scripts')
from judospec_registry import upsert_change
import os
upsert_change(
    change_id='<slug>',
    session_uuid=os.environ.get('CLAUDE_SESSION_ID', 'unknown'),
    active_phase='mini-apply',
    last_command='mini-apply',
    status='active'
)
print('Registered quick change: <slug>')
"
```

**Completion call (Step 6/7 of mini-apply):**
```bash
python3 -c "
import sys
sys.path.insert(0, '\$CLAUDE_PROJECT_DIR/.claude/scripts')
from judospec_registry import ensure_registry, execute_with_retry
conn = ensure_registry()
execute_with_retry(conn, '''
    UPDATE changes
    SET active_phase = 'mini-apply-complete',
        last_updated = CURRENT_TIMESTAMP
    WHERE change_id = ? AND status = 'active'
''', ('<slug>',))
conn.close()
print('Quick change complete: <slug>')
"
```

### Pattern 5: Next-Step Derivation Logic

**What:** The dashboard includes per-change next-step hints based on `active_phase`.

**Mapping:**
```python
NEXT_STEP_MAP = {
    'idle':               'Start with: /judospec:research {change_id}',
    'research':           'Research in progress...',
    'research-complete':  'Next: /judospec:proposal {change_id}',
    'proposal':           'Proposal in progress...',
    'proposal-complete':  'Next: /judospec:apply {change_id}',
    'apply':              'Apply in progress...',
    'apply-complete':     'Verify results in judospec/changes/{change_id}/verification.md',
    'verify':             'Verification in progress...',
    'verify-complete':    'Ready to archive: /judospec:archive {change_id}',
    'mini-apply':         'Mini-apply in progress...',
    'mini-apply-complete':'Complete',
}
```

### Anti-Patterns to Avoid
- **Agent does formatting:** The resume agent or AGENTS.md routing logic should NEVER format dashboard text. All formatting lives in the Python script. The agent only calls the script and prints stdout.
- **Registry writes on status check:** The `status` subcommand must be purely read-only. No `last_viewed` timestamp, no `last_updated` changes, no side effects.
- **Separate phase-complete scripts per command:** Use one generic `phase-complete.py` that derives the phase, not four separate scripts.
- **Adding register_change.py to agent SubagentStop hooks:** The decision text says "SubagentStop" but the practical implementation keeps `register_change.py` as a command Stop hook (first in chain). Adding it to all 14 agents would cause redundant writes and is not the intent.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| ANSI terminal colors | Custom escape code strings | Python constants or a tiny helper dict | Escape codes are error-prone; a COLOR dict is standard |
| Task progress counting | Custom task counting in dashboard | Call `get_tasks.py` programmatically | Already implemented with defensive parsing |
| Phase derivation | Hardcoded phase strings per hook | Shared `COMMAND_PHASE_MAP` dict (already in register_change.py) | Single source of truth for phase names |
| Registry CLI dispatch | If/elif chains for subcommands | argparse subparsers (already in place) | Standard Python CLI pattern |

**Key insight:** The `judospec_registry.py` CLI already uses argparse subparsers (`init`, `list`, `get`). Adding `status` follows the exact same pattern.

## Common Pitfalls

### Pitfall 1: Hook Execution Order Assumption
**What goes wrong:** Assuming `register_change.py` fires before `phase-complete.py` without verifying. If phase-complete fires first, the "started" state is never visible.
**Why it happens:** Claude Code Stop hooks are listed in frontmatter YAML arrays -- execution order matches array order.
**How to avoid:** In command frontmatter, always list `register_change.py` BEFORE `phase-complete.py` in the Stop hooks array.
**Warning signs:** The `active_phase` in the registry never shows "started" states (e.g., `research`), only "complete" states.

### Pitfall 2: Dashboard Blocks on Missing get_tasks.py Data
**What goes wrong:** Dashboard tries to call `get_tasks.py` for task progress, but session storage is missing (orphaned session). The entire dashboard crashes.
**Why it happens:** `get_tasks.py` exits with code 1 and outputs JSON error on session_not_found.
**How to avoid:** In the `status` subcommand, import and call `get_tasks_for_session()` directly (not via subprocess). Catch exceptions and show "N/A" for task progress when session data is unavailable.
**Warning signs:** Dashboard shows traceback instead of formatted output.

### Pitfall 3: Mini-Apply Changes Missing session_uuid
**What goes wrong:** Mini-apply runs inline (no command context), so `os.environ.get('CLAUDE_SESSION_ID')` might not be set. The upsert fails or creates orphaned entries.
**Why it happens:** AGENTS.md mini-apply runs as the meta-agent, not a separate command. Session ID environment variable may not be available.
**How to avoid:** Use a fallback session_uuid (e.g., `'mini-apply-' + slug`) that is deterministic and recoverable. Or use the session_id from the SubprocessResult if available.
**Warning signs:** Mini-apply changes appear in dashboard but with "N/A" task progress.

### Pitfall 4: Resume Command Becomes Dead Code
**What goes wrong:** After adding dashboard-first flow, the existing Clone & Hydrate logic in resume.md.hbs is never reached because users select "No" to resume.
**Why it happens:** The original resume command was designed around session restoration. The new flow makes "just checking" the primary use case.
**How to avoid:** Keep the Clone & Hydrate logic but restructure the flow: dashboard FIRST, then "Resume a change?" Yes/No, then existing hydration logic only if Yes.
**Warning signs:** Clone & Hydrate tasks are never created in any session.

### Pitfall 5: Schema Migration for New active_phase Values
**What goes wrong:** Existing registry entries have `active_phase` values like `apply`, `proposal` that don't match the new state machine expectations.
**Why it happens:** The new phase states (e.g., `research-complete`, `proposal-complete`) are string values -- the database schema doesn't need migration, but the dashboard's next-step logic needs to handle legacy values gracefully.
**How to avoid:** The next-step map should have a default/fallback for unknown phases. Existing `apply` values (without `-complete`) should still render correctly.
**Warning signs:** Dashboard shows blank or error next-step hints for existing changes.

## Code Examples

### Example 1: Adding `status` Subcommand to judospec_registry.py CLI

```python
# In the CLI section at the bottom of judospec_registry.py.hbs:
# After existing "get" subparser:

# status command
subparsers.add_parser("status", help="Display rich status dashboard")

# ...

elif args.command == "status":
    display_status_dashboard()
```

The `display_status_dashboard()` function would:
1. Call `get_active_changes()` to get all active changes
2. Separate full pipeline changes from quick changes (by active_phase prefix)
3. For each change, try to get task progress via `get_tasks_for_session()`
4. Format and print with ANSI colors

### Example 2: Generic phase-complete.py

```python
# Key change: derive phase from command context instead of hardcoding 'apply-complete'

COMMAND_PHASE_MAP = {
    r"judospec:proposal": "proposal",
    r"judospec:apply": "apply",
    r"judospec:research": "research",
    r"judospec:verify": "verify",
}

def derive_phase(input_data: dict) -> str:
    """Derive phase from the command that triggered this Stop hook."""
    agent_type = input_data.get("agent_type", "")
    for pattern, phase in COMMAND_PHASE_MAP.items():
        if re.search(pattern, agent_type, re.IGNORECASE):
            return phase
    return ""

def update_phase(change_id: str, phase: str) -> bool:
    conn = ensure_registry()
    try:
        cursor = execute_with_retry(
            conn,
            """UPDATE changes SET active_phase = ?, last_updated = CURRENT_TIMESTAMP
               WHERE change_id = ? AND status = 'active'""",
            (f'{phase}-complete', change_id)
        )
        return cursor.rowcount > 0
    finally:
        conn.close()
```

### Example 3: ANSI Color Helpers

```python
# Recommendation for Claude's Discretion (ANSI scheme):
class Colors:
    GREEN = '\033[32m'      # Active/current phase
    YELLOW = '\033[33m'     # In-progress
    DIM = '\033[2m'         # Completed
    CYAN = '\033[36m'       # Change ID
    BOLD = '\033[1m'        # Section headers
    RESET = '\033[0m'       # Reset

def colored(text: str, color: str) -> str:
    return f"{color}{text}{Colors.RESET}"
```

### Example 4: Resume Command Dashboard-First Flow

```markdown
### Step 1: Show Status Dashboard

Run the dashboard script:

\`\`\`bash
python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/judospec_registry.py" status
\`\`\`

Display the output directly to the user.

### Step 2: Ask to Resume

After displaying the dashboard, ask the user:

\`\`\`
Resume a change? (Select No for "just checking")
  1. Yes - resume a specific change
  2. No - exit (status-only)
\`\`\`

If the user selects No, stop the command immediately. No registry writes, no task hydration.

If the user selects Yes, proceed to existing Step 1 (Query Active Changes) but skip re-querying since the dashboard already showed the list.
```

### Example 5: AGENTS.md STATUS Routing Update

```markdown
**STATUS/RESEARCH signals** (route to status or research):
- Status phrasing: "what's the status", "show me progress", "dashboard", "list changes"
  -> Run: `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/judospec_registry.py" status`
  -> Display output and stop. No command needed.
- Investigation language: "research", "investigate", "understand", "analyze"
  -> Suggest: `/judospec:research <topic>`
```

## State of the Art

| Current Approach | New Approach | Impact |
|-----------------|--------------|--------|
| Only `apply-complete` state exists | All 4 phases get started/complete pairs | Dashboard can show precise phase for every change |
| `phase-complete.py` hardcoded for apply | Generic phase derivation from command context | One hook serves all commands |
| Resume command restores sessions first | Dashboard shown first, restoration optional | "Just checking" becomes zero-friction |
| Mini-apply changes untracked | Mini-apply calls registry directly | Dashboard shows all active work |
| Status requires `/judospec:resume` | AGENTS.md routes status queries to script directly | Status available without invoking a command |

## Open Questions

1. **Session ID for Mini-Apply**
   - What we know: Mini-apply runs inline from AGENTS.md (meta-agent context). The `CLAUDE_SESSION_ID` env var may or may not be available.
   - What's unclear: Whether the session ID in the meta-agent context can be used, or if a synthetic ID is needed for mini-apply registry entries.
   - Recommendation: Use a deterministic synthetic ID like `mini-apply-<slug>` so that mini-apply changes are always recoverable by slug. Task progress will show "N/A" since mini-apply does not use Claude's native task storage.

2. **Verify Command Existence**
   - What we know: The decision includes `verify` / `verify-complete` states and the phase map includes `judospec:verify`.
   - What's unclear: There is currently no `/judospec:verify` command in the codebase. The verify step runs inline within `/judospec:apply` (Step 7).
   - Recommendation: Include `verify` / `verify-complete` in the state machine and phase map, but do not add Stop hooks for it now. The verify states can be set by apply.md.hbs inline logic or a future standalone verify command. For now, these states are reserved but not wired.

3. **Register_change.py Naming vs Role**
   - What we know: The CONTEXT.md labels register_change.py as a "SubagentStop hook" but it is currently wired as a command Stop hook.
   - What's unclear: Whether the intent is to move register_change.py to agent SubagentStop hooks, or if "SubagentStop" in the CONTEXT.md is a loose naming.
   - Recommendation: Keep register_change.py as a command Stop hook (current behavior). The "started" state is effectively the phase left by register_change.py, and the "complete" state is set by phase-complete.py immediately after. During command execution, the registry shows the previous command's final state, which correctly indicates "that phase is done, this one is running." The CONTEXT.md terminology should be read as "the hook that sets the started-phase value" rather than a literal SubagentStop binding.

## Detailed File Change Inventory

### Files to MODIFY

| File | Change | Scope |
|------|--------|-------|
| `judospec_registry.py.hbs` | Add `status` subcommand, `display_status_dashboard()`, ANSI color helpers, next-step mapping, get_tasks integration | Major |
| `phase-complete.py.hbs` | Generalize from hardcoded `apply-complete` to generic `{phase}-complete` derivation | Medium |
| `resume.md.hbs` | Restructure flow: dashboard-first, then Yes/No resume prompt, existing hydration as fallback | Medium |
| `AGENTS.md.hbs` | Update STATUS/RESEARCH routing to call `judospec_registry.py status` directly, add mini-apply registry calls | Medium |
| `research.md.hbs` (frontmatter) | Add `phase-complete.py` to Stop hooks array | Small |
| `proposal.md.hbs` (frontmatter) | Add `phase-complete.py` to Stop hooks array | Small |
| `hook-conventions.md.hbs` | Update to document generalized phase-complete hook | Small |
| `ROADMAP.md` | Update Phase 11 success criteria to reflect narrowed scope | Small |
| `REQUIREMENTS.md` | Mark CLEAN-01/02/03 as deferred to Phase 12, update Phase 11 mapping | Small |

### Files NOT Changed
- `register_change.py.hbs` -- already sets started state correctly
- `archive-change.py.hbs` -- already sets archived correctly
- `get_tasks.py.hbs` -- no changes needed; dashboard calls it programmatically
- `fullstack-project.yaml` -- no new template files (existing files are modified)
- `settings.json.hbs` -- no new settings needed

## Sources

### Primary (HIGH confidence)
- Direct codebase inspection of all files listed in the change inventory
- `judospec_registry.py.hbs` -- existing CLI subcommand pattern (lines 569-613)
- `register_change.py.hbs` -- existing COMMAND_PHASE_MAP (lines 51-57)
- `phase-complete.py.hbs` -- existing hardcoded `apply-complete` logic (lines 86-99)
- Command frontmatter Stop hooks -- all 5 commands inspected for hook ordering
- Agent frontmatter SubagentStop hooks -- all 14 agents inspected (only format-agent-decision.py)

### Secondary (MEDIUM confidence)
- Phase 10 patterns for script conventions (resolve_tier.py as reference for CLI script structure)
- AGENTS.md.hbs routing logic (lines 36-50 for STATUS/RESEARCH routing)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all components are existing codebase files with known patterns
- Architecture: HIGH -- hook wiring pattern verified through direct inspection of all command/agent frontmatters
- Phase state machine: HIGH -- derived from existing COMMAND_PHASE_MAP and phase-complete.py behavior
- Dashboard implementation: HIGH -- follows existing CLI subcommand pattern in judospec_registry.py
- Mini-apply tracking: MEDIUM -- session ID availability in meta-agent context needs validation
- Verify command gap: MEDIUM -- no /judospec:verify exists, states are reserved

**Research date:** 2026-02-16
**Valid until:** 2026-03-16 (stable codebase, internal patterns)
