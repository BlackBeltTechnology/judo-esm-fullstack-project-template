# Phase 15: Apply inline Python extraction + retry counter fix - Research

**Researched:** 2026-02-18
**Domain:** Hook-driven retry management, SQLite registry schema migration, XML deny protocol
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Registry as state authority
- **Never parse state.md** for state-related lookups -- all state goes through registry.db
- Agents never know file paths for metadata or state handling -- scripts handle that
- `verify-retry-limit.py` must be fixed to use registry (via `judospec_registry.py`) instead of duplicating `state.md` parsing + meta.json scan
- Retry counters stored in registry.db as new columns (schema migration via `judospec_registry.py`)
- Meta.json still exists for now -- retry counters are read/written from registry.db, meta.json untouched by retry logic
- Full meta.json elimination deferred to future phase

#### Hook-driven retry management (zero apply inline Python)
- **PreToolUse:Skill hook** (matcher: `Skill`): Fires when `/judospec:apply` is invoked via `tool_input.skill == "judospec:apply"`. Resets retry counters to 0 in registry for the active change.
- **PreToolUse:Task hook** (existing `verify-retry-limit.py`, enhanced): Fires when verifier is dispatched. Checks retry limit AND increments counter in the same call (if under limit: increment + allow; if over limit: XML deny with `<delegate_to>user</delegate_to>`).
- **apply.md.hbs** has zero retry logic -- all 4 inline Python blocks are deleted, not replaced
- Counter increment happens on verifier DISPATCH (PreToolUse), not on completion (SubagentStop)

#### PreToolUse:Skill hook behavior (counter reset)
- Parse `tool_input.args` for explicit change-id -- reset that change's counters
- If no args + one active change in registry -- default to it, reset its counters
- If no args + multiple active changes -- ALLOW the Skill (never deny orchestrator) but output `hookSpecificOutput.additionalContext` JSON with `<delegate_to>user</delegate_to>` XML and change options; orchestrator uses AskUserQuestion to let user select. NOTE: Raw XML stdout is discarded by Claude Code for PreToolUse hooks — must use additionalContext JSON format.
- If no args + no active changes -- allow silently, nothing to reset
- **CRITICAL: Never deny the orchestrator's Skill call** -- if Skill is denied, nothing starts

#### XML deny protocol (new in xml-rule.md)
- Hook denials use XML format: `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`
- Reuses same elements as agent_result XML (`<status>`, `<reason>`, `<delegate_to>`) -- no new concepts
- `<delegate_to>user</delegate_to>` is the signal -- no separate `<user_review_required>` (redundant)
- `<delegate_to>user</delegate_to>` means "involve the user" -- orchestrator decides HOW:
  - AskUserQuestion for choices (which change, approve/reject)
  - Stop + report for terminal situations (retry limit reached)
- Protocol signals INTENT, not mechanism -- orchestrator has discretion
- `verify-retry-limit.py` is the first hook to produce XML denials
- All other hooks migrating to XML deny format is deferred

#### Deny messages (context-appropriate)
- Model verification retry limit: different message than acceptance verification retry limit
- Model: "Check model research and entity definitions" guidance
- Acceptance: "Check test failures and integration issues" guidance
- Both include escalation guidance: "The model may need manual intervention"

#### Orchestrator denial handling (apply.md.hbs)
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

### Deferred Ideas (OUT OF SCOPE)
- **Phase 17: Registry consolidation + meta.json elimination** -- Move all meta.json data into registry.db, eliminate meta.json entirely, fix all consumers (register_change.py, inject-change-context.py, scan_active_change.py, verify-retry-limit.py, help.md.hbs) to use registry exclusively, remove `state.md` parsing everywhere
- **Migrate ALL hooks to XML deny format** -- Currently all guard hooks use plain text denials. After Phase 15 introduces the XML deny protocol, migrate all guards (backend-researcher, frontend-researcher, model-designer, model-researcher, verifier, proposal-writer, backpropagator, git-manager, guard_common.py check_supervision) to use XML `<denial>` format
- **Unify supervision_level with XML deny protocol** -- Currently supervision_level uses if/else blocks in apply.md.hbs (levels 0-3). Should produce `<delegate_to>user</delegate_to>` signals through the same XML protocol, making the orchestrator handling generic
- **Consolidate redundant scripts** -- `scan_active_change.py` could become a `manage_registry.py` subcommand; `update_state.py` may be redundant if state.md is eliminated
</user_constraints>

## Summary

Phase 15 eliminates all 4 inline `python3 -c` blocks from `apply.md.hbs` by moving retry counter management entirely into hooks and the registry database. The current architecture has retry counters stored in meta.json files, with inline Python in the orchestrator template reading/writing them. This creates fragile coupling -- the orchestrator knows about file paths, JSON schemas, and Python idioms that should be abstracted behind scripts and hooks.

The fix has three pillars: (1) Add `model_verify_retries` and `acceptance_verify_retries` columns to registry.db via schema migration in `judospec_registry.py`, (2) Create a new PreToolUse:Skill hook that resets counters when `/judospec:apply` is invoked, (3) Enhance the existing `verify-retry-limit.py` PreToolUse:Task hook to both check limits AND increment counters atomically on verifier dispatch (eliminating the need for orchestrator-side counter management). Additionally, the XML deny protocol is introduced in `xml-rule.md` so hooks can signal `<delegate_to>user</delegate_to>` in a structured format that the orchestrator handles generically.

**Primary recommendation:** Implement in 5 ordered plans: (1) registry schema migration + new registry functions, (2) new PreToolUse:Skill reset hook, (3) enhanced verify-retry-limit.py with XML deny + counter increment, (4) xml-rule.md Hook Denial Protocol section, (5) apply.md.hbs cleanup (delete inline Python + add orchestrator denial handler + register new hook in frontmatter + register new hook in fullstack-project.yaml).

## Standard Stack

### Core

| Component | Location | Purpose | Why Standard |
|-----------|----------|---------|--------------|
| `judospec_registry.py` | `.claude/scripts/judospec_registry.py.hbs` | SQLite registry module with self-healing init, retry logic, schema migration | Central state authority per locked decision |
| `guard_common.py` | `.claude/hooks/judospec/guards/guard_common.py.hbs` | Shared guard utilities (block_response, allow_response, parse_hook_input) | All guard hooks import from this |
| `verify-retry-limit.py` | `.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` | PreToolUse:Task guard for retry limit enforcement | Existing hook, enhanced in this phase |
| `xml-rule.md` | `.claude/rules/xml-rule.md.hbs` | XML delegation protocol reference | Orchestrator loads this via `@.claude/rules/xml-rule.md` |
| `apply.md.hbs` | `.claude/commands/judospec/apply.md.hbs` | Apply command orchestrator template | The file being cleaned of inline Python |
| `fullstack-project.yaml` | Root template registry | Registers all generated files | New hook must be registered here |

### Supporting

| Component | Location | Purpose | When Used |
|-----------|----------|---------|-----------|
| `manage_registry.py` | `.claude/scripts/manage_registry.py.hbs` | CLI for registry operations | May need new subcommand for retry counter ops |
| `settings.json` | `.claude/settings.json.hbs` | Configuration with workflow.model_verify_max_retries / acceptance_verify_max_retries | Read by hooks for retry limits |
| `inject-change-context.py` | `.claude/hooks/judospec/context/inject-change-context.py.hbs` | Context injection PreToolUse:Task hook | Existing hook in apply frontmatter; new Skill hook is separate |

## Architecture Patterns

### Pattern 1: Claude Code Hook Protocol (PreToolUse)

**What:** PreToolUse hooks receive JSON on stdin with `tool_name` and `tool_input` fields. They decide allow/block/modify.

**Exit codes:**
- `sys.exit(0)` = allow (with optional JSON stdout for `updatedInput`)
- `sys.exit(2)` = block (stderr message fed to Claude)
- `sys.exit(1)` = non-blocking error (stderr shown in verbose mode)

**For guard hooks (fail-closed):** Always block on errors. Use `guard_common.block_response()` / `allow_response()`.

**For the new Skill hook (special case):** This hook must NEVER deny the Skill call (locked decision). It outputs informational XML via `hookSpecificOutput.additionalContext` JSON when needed but always exits 0. This means it is a **utility hook** (fail-open), not a guard hook.

**Source:** `.claude/docs/hook-conventions.md.hbs` and `guard_common.py.hbs`

```python
# Guard pattern (verify-retry-limit.py)
input_data = parse_hook_input()  # JSON from stdin
tool_name, tool_input = validate_required_fields(input_data)
if should_block:
    block_response("reason text")  # stderr + exit 2
allow_response()  # exit 0

# Utility pattern (inject-change-context.py) - stdout JSON for updatedInput
response = {
    "hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": "allow",
        "updatedInput": updated_input
    }
}
print(json.dumps(response))
sys.exit(0)
```

### Pattern 2: PreToolUse:Skill Hook Input Structure

**What:** When matcher is `Skill`, the hook receives `tool_input` with `skill` and `args` fields.

**Confirmed from CONTEXT.md specifics:** `tool_input.skill` contains the exact command name (e.g., `"judospec:apply"`) and `tool_input.args` contains argument string.

**Source:** CONTEXT.md line 72: "PreToolUse:Skill fires with `tool_input.skill` containing exact command name (e.g., 'judospec:apply') and `tool_input.args` for arguments -- confirmed from debug logs"

```python
# In the new Skill reset hook:
tool_input = input_data.get("tool_input", {})
skill_name = tool_input.get("skill", "")
skill_args = tool_input.get("args", "")

if skill_name != "judospec:apply":
    sys.exit(0)  # Not our skill, pass through

# Parse change-id from args
change_id = skill_args.strip().split()[0] if skill_args.strip() else None
```

### Pattern 3: Registry Schema Migration

**What:** `judospec_registry.py` has an established `_migrate_schema()` method that uses `ALTER TABLE ... ADD COLUMN` with error handling for the "duplicate column name" case (SQLite lacks `IF NOT EXISTS` for ALTER TABLE).

**Source:** `judospec_registry.py.hbs` lines 205-231

```python
def _migrate_schema(conn: sqlite3.Connection) -> None:
    new_columns = [
        ("visual_changelog_path", "TEXT"),
        ("phase_summary_path", "TEXT"),
        # Phase 15 adds:
        ("model_verify_retries", "INTEGER DEFAULT 0"),
        ("acceptance_verify_retries", "INTEGER DEFAULT 0"),
    ]
    for column_name, column_type in new_columns:
        try:
            conn.execute(f"ALTER TABLE changes ADD COLUMN {column_name} {column_type}")
            conn.commit()
        except sqlite3.OperationalError as e:
            if "duplicate column name" in str(e).lower():
                pass  # Column already exists
            else:
                raise
```

### Pattern 4: Hook Registration in Command Frontmatter

**What:** Command frontmatter YAML has `hooks.PreToolUse` array with matcher and hook entries. Multiple matchers can exist.

**Current apply.md.hbs hooks (frontmatter lines 16-29):**
```yaml
hooks:
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject-change-context.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/verify-retry-limit.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/lifecycle/phase-complete.py"
```

**New Skill matcher to add:**
```yaml
  PreToolUse:
    - matcher: "Skill"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/lifecycle/reset-retry-counters.py"
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject-change-context.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/verify-retry-limit.py"
```

### Pattern 5: Hook Imports from Registry Module

**What:** Hooks that need registry access add the scripts directory to sys.path and import from `judospec_registry`.

**Source:** `register_change.py.hbs` lines 39-47

```python
scripts_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())) / ".claude" / "scripts"
sys.path.insert(0, str(scripts_dir))

try:
    from judospec_registry import ensure_registry, get_active_changes, get_change
except ImportError as e:
    print(f"Warning: Could not import judospec_registry: {e}", file=sys.stderr)
    sys.exit(0)  # Fail-open for utility hooks
```

### Pattern 6: XML Deny Protocol (NEW)

**What:** Hook denials use XML format matching the existing `agent_result` vocabulary.

**Locked decision from CONTEXT.md:** `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`

**Key principle:** Reuses same elements as `<agent_result>` XML (`<status>`, `<reason>`, `<delegate_to>`) -- no new concepts introduced. `<delegate_to>user</delegate_to>` signals intent to involve the user. The orchestrator decides the mechanism (AskUserQuestion for choices, Stop + report for terminal situations).

**Critical distinction:** For `verify-retry-limit.py`, the XML deny goes to **stderr** (via `block_response`), because exit code 2 makes stderr the feedback channel. For the Skill reset hook's ambiguity case (multiple active changes), the XML is wrapped in `hookSpecificOutput.additionalContext` JSON and printed to **stdout** — this is the only way PreToolUse exit-0 hooks can inject context into the orchestrator (raw text/XML stdout is discarded).

```xml
<!-- Hook denial (stderr, exit 2) — guard blocks dispatch -->
<denial>
  <status>blocked</status>
  <reason>Model verification retry limit (3) reached for change 'add-customer'.
Check model research and entity definitions. The model may need manual intervention.</reason>
  <delegate_to>user</delegate_to>
</denial>
```

```python
# Hook informational (JSON stdout, exit 0) — utility signals ambiguity
xml = """<denial>
  <status>ambiguous</status>
  <reason>Multiple active changes found: change-1, change-2. Please specify which change to apply.</reason>
  <delegate_to>user</delegate_to>
</denial>"""
response = {
    "hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": "allow",
        "additionalContext": xml
    }
}
print(json.dumps(response))
sys.exit(0)
```

### Anti-Patterns to Avoid
- **Inline Python in orchestrator templates:** This is the exact problem Phase 15 solves. Never embed `python3 -c` blocks in `.md.hbs` files for state management.
- **Parsing state.md for state lookups:** Locked decision -- registry.db is the state authority.
- **Denying the Skill call from the PreToolUse:Skill hook:** Locked decision -- if Skill is denied, nothing starts. The reset hook must always allow.
- **Counter increment on completion (SubagentStop):** Locked decision -- increment on dispatch (PreToolUse:Task), not completion. This is simpler and avoids race conditions.

## Detailed Analysis: The 4 Inline Python Blocks

### Block 1: Retry Counter Initialization (Step 2, line 195)
**What it does:** Initializes `model_verify_retries` and `acceptance_verify_retries` to 0 in meta.json when apply starts.
**Replacement:** PreToolUse:Skill hook resets counters to 0 in registry.db when `/judospec:apply` is invoked. This fires before the skill even starts, so counters are always fresh.
**Net effect:** Block deleted from apply.md.hbs. No replacement inline.

### Block 2: Model Verify Retries Increment (Step 5g, line 355)
**What it does:** Increments `model_verify_retries` in meta.json after T-VERIFY-MODEL fails.
**Replacement:** Enhanced `verify-retry-limit.py` increments counter in registry.db on verifier dispatch (PreToolUse:Task). The hook detects "model" vs "acceptance" verification type from the prompt, increments the right counter, then checks the limit.
**Net effect:** Block deleted from apply.md.hbs. No replacement inline.

### Block 3: Max Model Retries Read (Step 5g, line 367)
**What it does:** Reads `model_verify_max_retries` from settings.json.
**Replacement:** `verify-retry-limit.py` already reads this from settings.json (line 161: `max_retries = int(workflow.get("model_verify_max_retries", 3))`). Since the hook now does both check AND increment, the orchestrator never needs to read the max.
**Net effect:** Block deleted from apply.md.hbs. No replacement inline.

### Block 4: Acceptance Verify Retries Increment (Step 7, line 710)
**What it does:** Increments `acceptance_verify_retries` in meta.json after end-pipeline verification retry.
**Replacement:** Same as Block 2 -- `verify-retry-limit.py` detects "acceptance" verification type and increments that counter. The orchestrator's step 7 retry loop no longer needs to track retries.
**Net effect:** Block deleted from apply.md.hbs. No replacement inline.

## Detailed Analysis: verify-retry-limit.py Enhancement

### Current State (Broken)
The current `verify-retry-limit.py`:
1. Finds active change by parsing `state.md` (violates registry-as-authority decision)
2. Falls back to scanning `meta.json` files (redundant with registry)
3. Reads retry counters from `meta.json` (counters are written by inline Python that is being removed)
4. Only CHECKS the limit -- does NOT increment
5. Uses plain text `block_response()` -- no XML deny format
6. References `--reset-retries` flag that was never implemented

### Target State
Enhanced `verify-retry-limit.py`:
1. Finds active change from registry via `get_active_changes()` (single authority)
2. Reads retry counters from registry.db columns (new columns added by migration)
3. Atomically increments counter + checks limit in one call
4. If under limit: increment counter in registry, allow dispatch
5. If at/over limit: emit XML `<denial>` to stderr, exit 2 (block)
6. Context-appropriate deny messages (model vs acceptance)

### Key Functions Needed in judospec_registry.py

```python
def get_retry_counters(change_id: str) -> dict:
    """Get retry counters for a change. Returns {model_verify_retries: N, acceptance_verify_retries: N}."""

def increment_retry_counter(change_id: str, counter_type: str) -> int:
    """Increment a retry counter and return the new value.
    counter_type: 'model_verify_retries' or 'acceptance_verify_retries'"""

def reset_retry_counters(change_id: str) -> bool:
    """Reset both retry counters to 0. Returns True if change exists."""
```

## Detailed Analysis: PreToolUse:Skill Reset Hook

### Hook Location and Naming

Use `.claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs` -- this is a lifecycle hook (fires at skill invocation start), not a guard (it never blocks).

### Hook Behavior Matrix

| Condition | Action | Exit | Output |
|-----------|--------|------|--------|
| `skill != "judospec:apply"` | Pass through | 0 | None |
| args has explicit change-id | Reset that change's counters | 0 | None |
| No args, 1 active change | Reset that change's counters | 0 | None |
| No args, 0 active changes | Pass through | 0 | None |
| No args, N>1 active changes | Allow but signal ambiguity | 0 | JSON with additionalContext containing XML |
| Registry unavailable | Allow silently (fail-open) | 0 | None |

### Ambiguity Case (Multiple Active Changes)

When multiple active changes exist and no explicit change-id:
- The hook outputs JSON with `hookSpecificOutput.additionalContext` containing the XML denial
- **IMPORTANT:** Raw XML/text stdout from PreToolUse exit-0 hooks is silently discarded by Claude Code. Only `hookSpecificOutput.additionalContext` (or `updatedInput`) reaches the orchestrator. This was confirmed from Claude Code documentation: stdout is only added as context for `UserPromptSubmit` and `SessionStart` events, NOT for `PreToolUse`.
- The orchestrator sees the additionalContext and uses AskUserQuestion
- The hook itself exits 0 (allow) -- it never blocks the Skill

```python
# Ambiguity output -- MUST use hookSpecificOutput.additionalContext, not raw print()
changes_list = ", ".join(c["change_id"] for c in active_changes)
xml = f"""<denial>
  <status>ambiguous</status>
  <reason>Multiple active changes found: {changes_list}. Please specify which change to apply.</reason>
  <delegate_to>user</delegate_to>
</denial>"""
response = {
    "hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": "allow",
        "additionalContext": xml
    }
}
print(json.dumps(response))
sys.exit(0)  # ALLOW -- never deny Skill
```

## Detailed Analysis: XML Deny Protocol in xml-rule.md

### New Section Placement

Add a "## Hook Denial Protocol" section AFTER the existing "## Orchestrator Behavior" section and BEFORE "## Examples". This parallels the existing "## agent_result Format" with a parallel "## denial Format".

### Protocol Structure

```xml
<denial>
  <status>blocked|ambiguous</status>
  <reason>Human-readable explanation</reason>
  <delegate_to>user</delegate_to>
  <!-- Optional context-specific elements -->
  <changes>
    <change>change-id</change>
  </changes>
</denial>
```

### Elements

| Element | Required | Description |
|---------|----------|-------------|
| `status` | Yes | `blocked` (terminal) or `ambiguous` (needs clarification) |
| `reason` | Yes | Human-readable explanation for the user |
| `delegate_to` | Yes | Always `user` for hook denials |
| `changes` | No | List of active changes (for ambiguity resolution) |

### Orchestrator Handling

The orchestrator should have a generic handler for `<delegate_to>user</delegate_to>`:
1. Detect XML content containing `<delegate_to>user</delegate_to>` in hook feedback
2. If `<status>blocked</status>`: Stop + present completed work summary + escalation guidance
3. If `<status>ambiguous</status>`: Use AskUserQuestion to let user choose

## Detailed Analysis: Orchestrator Denial Handling in apply.md.hbs

### Where to Add

A new section after "Step 5: Execute Wave Loop" instructions, as a subsection or inline annotation. The key is that the orchestrator needs instructions for handling hook denials at ANY point during the wave loop.

### Detection Mechanism (Claude's Discretion Recommendation)

**Recommended approach:** When `verify-retry-limit.py` blocks with exit code 2, Claude Code feeds the stderr message back to the orchestrator as an error. The orchestrator should check if the error message contains `<denial>` XML tags. If so, parse the XML and follow the protocol. If plain text, treat as a regular error.

```
When a hook blocks a Task dispatch (error message received):
1. Check if error contains <denial> XML
2. If YES: parse XML, extract <status>, <reason>, <delegate_to>
3. If <delegate_to>user</delegate_to>:
   - Present the <reason> to the user
   - Show completed work summary (tasks done, files modified, wave progress)
   - Show context-appropriate next steps
4. If plain text error: handle as regular dispatch failure
```

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Registry state queries | Direct SQLite in hooks | `judospec_registry.py` functions | Centralized retry logic, connection management, self-healing |
| Schema migration | Manual SQL scripts | `_migrate_schema()` pattern in judospec_registry.py | Idempotent, handles "duplicate column" errors |
| Hook input parsing | Custom JSON parsing | `guard_common.parse_hook_input()` / `validate_required_fields()` | Consistent error handling, fail-closed for guards |
| Active change discovery | state.md parsing / meta.json scanning | `get_active_changes()` from judospec_registry.py | Registry is the single authority (locked decision) |
| Retry limit reads | Inline settings.json parsing | `load_settings()` from judospec_registry.py | Already has deep-merge with defaults |

**Key insight:** Every inline Python block being removed exists because it was hand-rolling something that should have been a registry or hook function. The fix is not to move the Python to a new script -- it is to eliminate the need by making hooks and registry handle the full lifecycle.

## Common Pitfalls

### Pitfall 1: Denying the Skill Call
**What goes wrong:** If the PreToolUse:Skill hook exits with code 2 (block), the entire `/judospec:apply` invocation is prevented from starting.
**Why it happens:** Developer treats it as a guard hook with fail-closed convention.
**How to avoid:** The Skill reset hook is a UTILITY hook (fail-open), not a guard. It always exits 0. Even for error cases (registry unavailable), it exits 0 and allows the Skill.
**Warning signs:** Hook uses `block_response()` or `sys.exit(2)`.

### Pitfall 2: Counter Race Condition
**What goes wrong:** If increment and check happen in separate operations, a concurrent dispatch could sneak past the limit.
**Why it happens:** Increment in one hook, check in another (or check then increment non-atomically).
**How to avoid:** The enhanced `verify-retry-limit.py` does increment + check in the SAME call. Since it fires on PreToolUse:Task (before the verifier dispatches), there is one atomic point of control.
**Warning signs:** Separate "increment counter" and "check limit" steps in different hooks or at different times.

### Pitfall 3: PreToolUse Stdout Handling
**What goes wrong:** Raw XML/text printed to stdout from a PreToolUse exit-0 hook is silently discarded. The orchestrator never sees the ambiguity signal.
**Why it happens:** Claude Code only processes JSON stdout for PreToolUse hooks. Raw text/XML stdout is only shown in verbose mode (`Ctrl+O`). Only `UserPromptSubmit` and `SessionStart` events pass raw stdout text to the model.
**How to avoid:** For PreToolUse exit-0 hooks that need to inject context, use `hookSpecificOutput.additionalContext` in JSON format (same pattern as `inject-change-context.py.hbs`). For exit-2 hooks (guards), stderr IS the feedback channel — `block_response()` correctly writes to stderr.
**Warning signs:** Using raw `print(xml)` (without JSON wrapper) in a PreToolUse hook that exits 0 and expects the orchestrator to see the output.

### Pitfall 4: Breaking Existing Hooks on apply.md.hbs
**What goes wrong:** Modifying the frontmatter YAML incorrectly breaks existing hook wiring.
**Why it happens:** YAML indentation sensitivity, misordering of matchers.
**How to avoid:** The new `Skill` matcher is a separate entry in the `PreToolUse` array, alongside (not replacing) the existing `Task` matcher. Keep existing hooks exactly as-is.
**Warning signs:** Changed indentation, removed existing hook entries, merged matchers.

### Pitfall 5: Registry Migration Column Defaults
**What goes wrong:** Existing registry rows get NULL for new columns instead of 0.
**Why it happens:** `ALTER TABLE ADD COLUMN` with `DEFAULT 0` only applies to new rows in some SQLite edge cases.
**How to avoid:** Use `INTEGER DEFAULT 0` in the column definition. Also, the `get_retry_counters()` function should handle NULL gracefully by treating it as 0. The `reset_retry_counters()` function explicitly sets to 0 on apply start, covering existing rows.
**Warning signs:** `TypeError` or `None` comparisons when reading counter values from registry.

### Pitfall 6: Forgetting Template Registration
**What goes wrong:** New hook file is not generated by the template engine.
**Why it happens:** File created but not registered in `fullstack-project.yaml`.
**How to avoid:** Every new `.hbs` file MUST have a corresponding entry in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"` and `permission: rwxrwx---`.
**Warning signs:** Hook file missing after clean build / template generation.

## Code Examples

### Example 1: Registry Retry Counter Functions (new in judospec_registry.py)

```python
def get_retry_counters(change_id: str) -> Dict[str, int]:
    """Get retry counters for a change."""
    conn = ensure_registry()
    try:
        cursor = conn.execute(
            "SELECT model_verify_retries, acceptance_verify_retries FROM changes WHERE change_id = ?",
            (change_id,),
        )
        row = cursor.fetchone()
        if row:
            return {
                "model_verify_retries": row["model_verify_retries"] or 0,
                "acceptance_verify_retries": row["acceptance_verify_retries"] or 0,
            }
        return {"model_verify_retries": 0, "acceptance_verify_retries": 0}
    finally:
        conn.close()


def increment_retry_counter(change_id: str, counter_type: str) -> int:
    """Increment a retry counter atomically and return the new value."""
    if counter_type not in ("model_verify_retries", "acceptance_verify_retries"):
        raise ValueError(f"Unknown counter type: {counter_type}")
    conn = ensure_registry()
    try:
        execute_with_retry(
            conn,
            f"UPDATE changes SET {counter_type} = COALESCE({counter_type}, 0) + 1, "
            f"last_updated = CURRENT_TIMESTAMP WHERE change_id = ?",
            (change_id,),
        )
        cursor = conn.execute(
            f"SELECT {counter_type} FROM changes WHERE change_id = ?",
            (change_id,),
        )
        row = cursor.fetchone()
        return row[counter_type] if row else 0
    finally:
        conn.close()


def reset_retry_counters(change_id: str) -> bool:
    """Reset both retry counters to 0."""
    conn = ensure_registry()
    try:
        cursor = execute_with_retry(
            conn,
            "UPDATE changes SET model_verify_retries = 0, acceptance_verify_retries = 0, "
            "last_updated = CURRENT_TIMESTAMP WHERE change_id = ?",
            (change_id,),
        )
        return cursor.rowcount > 0
    finally:
        conn.close()
```

### Example 2: PreToolUse:Skill Reset Hook (new file)

```python
#!/usr/bin/env python3
"""
Reset Retry Counters Hook

PreToolUse hook on Skill tool. Fires when /judospec:apply is invoked.
Resets retry counters to 0 in registry for the target change.

HOOK CONVENTION: UTILITY (fail-open)
Never blocks the Skill call. On any error, allows silently.
"""
import json
import os
import sys
from pathlib import Path

scripts_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())) / ".claude" / "scripts"
sys.path.insert(0, str(scripts_dir))

try:
    from judospec_registry import get_active_changes, reset_retry_counters
except ImportError:
    sys.exit(0)  # Fail-open


def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        sys.exit(0)

    tool_input = input_data.get("tool_input", {})
    skill_name = tool_input.get("skill", "")

    if skill_name != "judospec:apply":
        sys.exit(0)

    args = tool_input.get("args", "").strip()
    change_id = args.split()[0] if args else None

    if not change_id:
        active = get_active_changes()
        if len(active) == 0:
            sys.exit(0)  # No active changes, nothing to reset
        elif len(active) == 1:
            change_id = active[0]["change_id"]
        else:
            # Multiple active changes -- allow but signal ambiguity via additionalContext
            # IMPORTANT: Raw XML stdout is discarded by Claude Code for PreToolUse hooks.
            # Must use hookSpecificOutput.additionalContext JSON format.
            changes_list = ", ".join(c["change_id"] for c in active)
            xml = f"""<denial>
  <status>ambiguous</status>
  <reason>Multiple active changes found: {changes_list}. Please specify which change to apply.</reason>
  <delegate_to>user</delegate_to>
</denial>"""
            response = {
                "hookSpecificOutput": {
                    "hookEventName": "PreToolUse",
                    "permissionDecision": "allow",
                    "additionalContext": xml
                }
            }
            print(json.dumps(response))
            sys.exit(0)

    try:
        reset_retry_counters(change_id)
    except Exception:
        pass  # Fail-open

    sys.exit(0)


if __name__ == "__main__":
    main()
```

### Example 3: Enhanced verify-retry-limit.py (XML deny + increment)

```python
# Key changes from current version:
# 1. Import from judospec_registry instead of parsing state.md/meta.json
# 2. Increment counter before checking limit (atomic)
# 3. XML deny format instead of plain text block_response

from judospec_registry import (
    get_active_changes, increment_retry_counter, load_settings
)

def main():
    # ... parse input, detect verification type ...

    # Find active change from REGISTRY (not state.md)
    active = get_active_changes()
    if not active:
        allow_response()
    change_id = active[0]["change_id"]

    # Load settings for max retries
    settings = load_settings()
    workflow = settings.get("workflow", {})
    if verify_type == "model":
        max_retries = int(workflow.get("model_verify_max_retries", 3))
        counter_type = "model_verify_retries"
    else:
        max_retries = int(workflow.get("acceptance_verify_max_retries", 3))
        counter_type = "acceptance_verify_retries"

    # INCREMENT FIRST, then check (atomic on dispatch)
    new_count = increment_retry_counter(change_id, counter_type)

    if new_count > max_retries:
        # XML deny with context-appropriate message
        if verify_type == "model":
            guidance = "Check model research and entity definitions."
        else:
            guidance = "Check test failures and integration issues."

        xml = f"""<denial>
  <status>blocked</status>
  <reason>{verify_type.title()} verification retry limit ({max_retries}) reached for '{change_id}'. {guidance} The model may need manual intervention.</reason>
  <delegate_to>user</delegate_to>
</denial>"""
        block_response(xml)

    allow_response()
```

### Example 4: fullstack-project.yaml Registration Entry

```yaml
  # JUDOSPEC - Retry Counter Reset Hook (only when enableAgentCli=true)
  - name: .claude/hooks/judospec/lifecycle/reset-retry-counters.py
    pathExpression: "'.claude/hooks/judospec/lifecycle/reset-retry-counters.py'"
    templateName: .claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

### Example 5: Orchestrator Denial Handler in apply.md.hbs

```markdown
### Handling Hook Denials

When a hook blocks a Task dispatch (you receive an error message), check for XML deny format:

1. If the error contains `<denial>` XML with `<delegate_to>user</delegate_to>`:
   - Extract `<status>` and `<reason>` from the XML
   - If `<status>blocked</status>`: This is a terminal condition.
     Present the deny reason along with a completed work summary:
     ```
     ============================================================
     HOOK DENIAL: <reason from XML>
     ============================================================

     Completed Work:
       Tasks completed: <count>/<total>
       Files modified: <running total>
       Current wave: <wave number>

     Next Steps:
       <context-aware guidance based on denial type>
     ============================================================
     ```
     Then STOP execution -- do not attempt further dispatches.

   - If `<status>ambiguous</status>`: This needs user clarification.
     Use AskUserQuestion to present options from the `<changes>` element.

2. If the error is plain text (no XML): handle as a regular dispatch failure.
```

## Discretion Recommendations

### Registry Fail Behavior

**Recommendation: Fail-open for the Skill reset hook, fail-closed for verify-retry-limit.py.**

Rationale:
- The Skill reset hook is a utility hook. If the registry is unavailable, skipping the reset means counters are not zeroed -- but the apply skill still works. The worst case is hitting a stale limit from a previous run, which the user can work around.
- The verify-retry-limit.py is a guard hook. If the registry is unavailable, it cannot verify limits. Following existing guard convention (fail-closed), it should block and surface the error. However, there is a pragmatic argument for fail-open here too: if the registry is down, blocking ALL verifier dispatches is worse than allowing them without limit checks. **Recommendation: Fail-open with a warning to stderr** -- this matches the pattern of `register_change.py` which continues when registry fails.

### XML Deny Root Element Name

**Recommendation: Use `<denial>` as the root element name.**

Rationale: The CONTEXT.md already uses `<denial>` consistently. It is distinct from `<agent_result>` (agent output) and clearly signals "this is a hook denial". `<hook_result>` is too generic. `<denial>` is specific, short, and descriptive.

### Report Formatting

**Recommendation: Minimal but actionable summary -- tasks completed, files modified, wave count, specific next steps.**

Keep it similar to the existing completion summary format in Step 9 of apply.md.hbs but truncated. The key is the next steps section which should vary based on denial type:
- Model retry limit: "Review model research at judospec/changes/<id>/research/model.md and entity definitions."
- Acceptance retry limit: "Review verification gaps at judospec/changes/<id>/verification.md."

### XML Detection in Hook Feedback

**Recommendation: Simple string contains check for `<denial>` tag.**

The orchestrator receives error messages as plain text. A simple `if "<denial>" in error_message:` check is sufficient and reliable. No need for full XML parsing at the detection stage -- parse only after confirming XML is present.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Inline Python in orchestrator | Hook-driven state management | Phase 15 | Zero inline Python in apply.md.hbs |
| meta.json as retry counter store | registry.db columns | Phase 15 | Single authority for state |
| Plain text block_response() | XML deny with `<denial>` | Phase 15 | Structured hook-to-orchestrator signaling |
| state.md parsing in hooks | Registry queries | Phase 15 | Consistent state authority |

## File Change Summary

### New Files
| File | Type | Purpose |
|------|------|---------|
| `.claude/hooks/judospec/lifecycle/reset-retry-counters.py.hbs` | Hook (utility) | PreToolUse:Skill -- resets retry counters on apply start |

### Modified Files
| File | Changes |
|------|---------|
| `.claude/scripts/judospec_registry.py.hbs` | Add 2 columns to `_migrate_schema()`, add 3 new functions (get/increment/reset retry counters) |
| `.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` | Rewrite to use registry instead of state.md/meta.json, add counter increment, add XML deny format |
| `.claude/rules/xml-rule.md.hbs` | Add "## Hook Denial Protocol" section |
| `.claude/commands/judospec/apply.md.hbs` | Delete 4 inline Python blocks, add PreToolUse:Skill hook in frontmatter, add orchestrator denial handler section |
| `fullstack-project.yaml` | Register new `reset-retry-counters.py` hook |

### Unchanged Files (despite being related)
| File | Why Unchanged |
|------|---------------|
| `guard_common.py.hbs` | `block_response()` already prints to stderr + exit 2 -- XML deny is just different text passed to same function |
| `manage_registry.py.hbs` | No new CLI operations needed -- hooks call registry module functions directly |
| `inject-change-context.py.hbs` | Unrelated to retry logic |
| `settings.json.hbs` | Already has `model_verify_max_retries` and `acceptance_verify_max_retries` |
| `meta.json` (runtime files) | Per locked decision: meta.json untouched by retry logic |

## Open Questions

1. **~~Skill hook stdout for ambiguity XML -- does the orchestrator actually receive it?~~** RESOLVED
   - **Answer:** No. Raw XML/text stdout from PreToolUse exit-0 hooks is silently discarded. Only `UserPromptSubmit` and `SessionStart` events pass raw stdout to the model. For PreToolUse, the hook MUST use `hookSpecificOutput.additionalContext` (JSON format) to inject context into the orchestrator.
   - **Fix applied:** Plan 02 Task 1 updated to use `hookSpecificOutput.additionalContext` JSON pattern instead of raw `print(xml)`. Code examples in this research file also updated.

2. **Ordering: Skill reset fires BEFORE inject-change-context.py on Task matcher**
   - What we know: The Skill hook fires on `Skill` matcher, the Task hooks fire on `Task` matcher. These are different matchers on different tools, so there is no ordering conflict.
   - What is unclear: Whether the Skill hook's reset completes before the first Task dispatch. Since Skill invocation happens first (starts the command), and Task dispatches happen later (during wave loop), the timing is safe.
   - Recommendation: No action needed -- the matchers are on different tools, so they fire at different times.

3. **Counter increment timing for the first verification dispatch**
   - What we know: The hook increments on dispatch. The first verification starts at count 1 (after increment from 0).
   - What is unclear: If max_retries is 3, does the user get 3 attempts (values 1, 2, 3) or 4 attempts (values 0, 1, 2, 3)?
   - Recommendation: Use `new_count > max_retries` (not `>=`) so max_retries=3 means the user gets 3 full attempts. The first dispatch increments to 1, which is <= 3, so it proceeds. The 4th dispatch increments to 4, which is > 3, so it blocks.

## Sources

### Primary (HIGH confidence)
- `judospec_registry.py.hbs` -- Schema migration pattern, retry logic, CRUD functions
- `verify-retry-limit.py.hbs` -- Current retry limit implementation (broken, to be enhanced)
- `guard_common.py.hbs` -- Hook utility functions (block_response, allow_response, parse_hook_input)
- `apply.md.hbs` -- All 4 inline Python blocks identified and analyzed
- `xml-rule.md.hbs` -- Current XML delegation protocol
- `hook-conventions.md.hbs` -- Guard vs tracking vs utility hook conventions
- `settings.json.hbs` -- Configuration structure with retry limits
- `fullstack-project.yaml` -- Template registration patterns
- `inject-change-context.py.hbs` -- Hook stdout output with updatedInput pattern
- `15-CONTEXT.md` -- Locked decisions and constraints

### Secondary (MEDIUM confidence)
- `register_change.py.hbs` -- Pattern for importing judospec_registry in hooks
- `scan_active_change.py.hbs` -- get_active_changes() usage pattern
- `manage_registry.py.hbs` -- CLI pattern (may need extension)
- `format-agent-decision.py.hbs` -- SubagentStop XML validation pattern

### Tertiary (LOW confidence)
- Skill tool input structure (`tool_input.skill`, `tool_input.args`) -- confirmed from debug logs per CONTEXT.md, but not verified from Claude Code official documentation

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all components are in the existing codebase, patterns well-established
- Architecture: HIGH -- patterns derived from existing hooks (inject-change-context.py, register_change.py, verify-retry-limit.py)
- Pitfalls: HIGH -- derived from actual bugs found (broken retry flow, state.md parsing, counter never written)
- XML deny protocol: MEDIUM -- new concept but constrained by locked decisions; open question about stdout visibility for ambiguity case

**Research date:** 2026-02-18
**Valid until:** 2026-03-18 (stable -- internal project architecture, not external dependency)
