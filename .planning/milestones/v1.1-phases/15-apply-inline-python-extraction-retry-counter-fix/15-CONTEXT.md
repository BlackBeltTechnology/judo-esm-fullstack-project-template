# Phase 15: Apply inline Python extraction + retry counter fix - Context

**Gathered:** 2026-02-18
**Status:** Ready for planning

<domain>
## Phase Boundary

Extract all 4 inline `python3 -c` blocks from apply.md.hbs by making retry counter management fully hook-driven, fix the broken retry limit recovery flow, introduce XML deny format in xml-rule.md, and add retry counter columns to registry.db. Zero inline Python in apply.md.hbs when done.

</domain>

<decisions>
## Implementation Decisions

### Registry as state authority
- **Never parse state.md** for state-related lookups -- all state goes through registry.db
- Agents never know file paths for metadata or state handling -- scripts handle that
- `verify-retry-limit.py` must be fixed to use registry (via `judospec_registry.py`) instead of duplicating `state.md` parsing + meta.json scan
- Retry counters stored in registry.db as new columns (schema migration via `judospec_registry.py`)
- Meta.json still exists for now -- retry counters are read/written from registry.db, meta.json untouched by retry logic
- Full meta.json elimination deferred to future phase

### Hook-driven retry management (zero apply inline Python)
- **PreToolUse:Skill hook** (matcher: `Skill`): Fires when `/judospec:apply` is invoked via `tool_input.skill == "judospec:apply"`. Resets retry counters to 0 in registry for the active change.
- **PreToolUse:Task hook** (existing `verify-retry-limit.py`, enhanced): Fires when verifier is dispatched. Checks retry limit AND increments counter in the same call (if under limit: increment + allow; if over limit: XML deny with `<delegate_to>user</delegate_to>`).
- **apply.md.hbs** has zero retry logic -- all 4 inline Python blocks are deleted, not replaced
- Counter increment happens on verifier DISPATCH (PreToolUse), not on completion (SubagentStop)

### PreToolUse:Skill hook behavior (counter reset)
- Parse `tool_input.args` for explicit change-id -- reset that change's counters
- If no args + one active change in registry -- default to it, reset its counters
- If no args + multiple active changes -- ALLOW the Skill (never deny orchestrator) but output `hookSpecificOutput.additionalContext` JSON with `<delegate_to>user</delegate_to>` XML and change options; orchestrator uses AskUserQuestion to let user select. NOTE: Raw XML stdout is discarded by Claude Code for PreToolUse hooks — must use additionalContext JSON format.
- If no args + no active changes -- allow silently, nothing to reset
- **CRITICAL: Never deny the orchestrator's Skill call** -- if Skill is denied, nothing starts

### XML deny protocol (new in xml-rule.md)
- Hook denials use XML format: `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`
- Reuses same elements as agent_result XML (`<status>`, `<reason>`, `<delegate_to>`) -- no new concepts
- `<delegate_to>user</delegate_to>` is the signal -- no separate `<user_review_required>` (redundant)
- `<delegate_to>user</delegate_to>` means "involve the user" -- orchestrator decides HOW:
  - AskUserQuestion for choices (which change, approve/reject)
  - Stop + report for terminal situations (retry limit reached)
- Protocol signals INTENT, not mechanism -- orchestrator has discretion
- `verify-retry-limit.py` is the first hook to produce XML denials
- All other hooks migrating to XML deny format is deferred

### Deny messages (context-appropriate)
- Model verification retry limit: different message than acceptance verification retry limit
- Model: "Check model research and entity definitions" guidance
- Acceptance: "Check test failures and integration issues" guidance
- Both include escalation guidance: "The model may need manual intervention"

### Orchestrator denial handling (apply.md.hbs)
- Generic handler for ALL `<delegate_to>user</delegate_to>` signals (from any hook or stdout context)
- When triggered: orchestrator presents deny reason + completed work summary (tasks done, files modified, wave progress)
- Orchestrator generates the report inline from its own state (no script call)
- Report includes context-aware next steps based on denial type
- Supervision_level gating should also use `<delegate_to>user</delegate_to>` (deferred -- currently uses if/else blocks)

### Claude's Discretion
- Registry fail behavior when registry.db is unavailable (corrupted/locked/missing) -- choose fail-open or fail-closed based on existing hook conventions
- Exact XML deny schema naming (`<denial>` vs `<hook_result>` vs other root element name)
- Report formatting and level of detail in completed work summary
- How apply.md.hbs detects XML in stdout context vs plain text

</decisions>

<specifics>
## Specific Ideas

- PreToolUse:Skill fires with `tool_input.skill` containing exact command name (e.g., "judospec:apply") and `tool_input.args` for arguments -- confirmed from debug logs
- `judospec_registry.py` already has `_migrate_schema()` pattern for adding columns -- use same approach for retry counter columns
- `manage_registry.py` may need new CLI operations for retry counter management (if any script needs to call it from bash)
- The deny XML format should be documented in xml-rule.md as a new "Hook Denial Protocol" section, parallel to the existing "Agent Output Protocol"
- `<delegate_to>user</delegate_to>` via `hookSpecificOutput.additionalContext` JSON (not raw stdout!) is how PreToolUse exit-0 hooks provide context without blocking -- raw text/XML stdout is silently discarded by Claude Code for PreToolUse events

</specifics>

<deferred>
## Deferred Ideas

- **Phase 17: Registry consolidation + meta.json elimination** -- Move all meta.json data into registry.db, eliminate meta.json entirely, fix all consumers (register_change.py, inject-change-context.py, scan_active_change.py, verify-retry-limit.py, help.md.hbs) to use registry exclusively, remove `state.md` parsing everywhere
- **Migrate ALL hooks to XML deny format** -- Currently all guard hooks use plain text denials. After Phase 15 introduces the XML deny protocol, migrate all guards (backend-researcher, frontend-researcher, model-designer, model-researcher, verifier, proposal-writer, backpropagator, git-manager, guard_common.py check_supervision) to use XML `<denial>` format
- **Unify supervision_level with XML deny protocol** -- Currently supervision_level uses if/else blocks in apply.md.hbs (levels 0-3). Should produce `<delegate_to>user</delegate_to>` signals through the same XML protocol, making the orchestrator handling generic
- **Consolidate redundant scripts** -- `scan_active_change.py` could become a `manage_registry.py` subcommand; `update_state.py` may be redundant if state.md is eliminated

</deferred>

---

*Phase: 15-apply-inline-python-extraction-retry-counter-fix*
*Context gathered: 2026-02-18*
