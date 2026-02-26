# Phase 16: Cross-cutting reference fixes + traceability update - Research

**Researched:** 2026-02-19
**Domain:** Template wiring fixes, guard hook protocol migration, script consolidation, requirements traceability
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Plan structure
- Multiple plans, not a single plan -- expanded scope requires logical grouping
- One commit per plan -- simple git history, no per-change commits within plans
- Plan split determined by planner based on dependencies and blast radius

#### ROADMAP update
- Update Phase 16's Goal, Success Criteria, and Requirements in ROADMAP.md to reflect expanded scope
- Add Phase 17 stub in ROADMAP.md for the bigger Phase 15 deferred items (registry/meta.json consolidation, supervision_level unification)
- ROADMAP update happens as part of Phase 16 execution (not a separate pre-step)

#### Wiring fixes (original scope)
- `research.md.hbs` line 185: change `add-spec.py` (hyphen) to `add_spec.py` (underscore)
- `judo-e2e-testing.md.hbs`: add `guard_model_query.py` as Bash PreToolUse hook after `guard_model_read.py`
- `resume.md.hbs` line 24: change `@.claude/rules/xml-rule.md.hbs` to `@.claude/rules/xml-rule.md` (remove `.hbs` suffix)

#### XML deny migration (from Phase 15 deferred)
- Migrate ALL guard hooks from plain text `block_response()` to XML `<denial>` format
- Full consistency across the codebase -- every guard hook that blocks uses `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`
- `verify-retry-limit.py` is already migrated (Phase 15) -- use it as the reference implementation
- `guard_common.py` `block_response()` function may need updating to wrap messages in XML format, OR each guard hook wraps its own message before calling `block_response()`

#### Script consolidation (from Phase 15 deferred)
- Merge `scan_active_change.py` functionality into `manage_registry.py` as a subcommand
- Eliminate `update_state.py` if confirmed redundant
- Update all callers (hooks, commands) to use the consolidated script paths
- Remove old script files and their `fullstack-project.yaml` registrations

#### REQUIREMENTS.md structure
- Add NEW formal requirement IDs with functional prefixes: DENY-* (XML deny migration), CONSOL-* (script consolidation), FIX-* (wiring fixes)
- New sections placed after Permission Migration (chronological order within v1 Requirements)
- Phase 17 reserved IDs added now in combined "Registry & Protocol Consolidation" section with REG-* and SUP-* prefixes
- All new IDs appear in traceability table with their respective phase assignments

#### Verification approach
- Run doctester skill with ~/webshop ONCE after all Phase 16 plans complete (not after each plan)
- Verify XML deny migration by inspecting generated guard hook files in ~/webshop
- Verify script consolidation by checking generated project imports and calls in ~/webshop
- No intermediate grep audits on templates -- generated file inspection is sufficient

### Claude's Discretion
- Exact plan boundaries (how many plans, what goes in each)
- How `guard_common.py block_response()` adapts to XML deny format (modify function vs caller-side wrapping)
- Whether `update_state.py` is truly redundant (needs audit of all callers)
- Exact requirement ID numbers (DENY-01, CONSOL-01, FIX-01, etc.)
- Order of operations within plans

### Deferred Ideas (OUT OF SCOPE)
- **Phase 17: Registry consolidation + meta.json elimination** -- Move all meta.json data into registry.db, eliminate meta.json entirely, fix all consumers (register_change.py, inject-change-context.py, scan_active_change.py, verify-retry-limit.py, help.md.hbs) to use registry exclusively, remove state.md parsing everywhere
- **Phase 17: Supervision_level XML deny unification** -- Currently supervision_level uses if/else blocks in apply.md.hbs (levels 0-3). Should produce `<delegate_to>user</delegate_to>` signals through the XML protocol, making orchestrator handling generic
- **Phase 17: Consolidate remaining redundant scripts** -- Any scripts identified as redundant during Phase 16 audit but not safe to eliminate yet
</user_constraints>

## Summary

Phase 16 has expanded from 3 simple wiring fixes into a 6-part effort: (1) fix 3 wiring bugs in template files, (2) migrate all guard hooks to the XML `<denial>` format introduced in Phase 15, (3) consolidate redundant scripts, (4) add formal requirement IDs and traceability for all Phase 16 and Phase 17 work, (5) update ROADMAP.md with expanded Phase 16 scope, and (6) add a Phase 17 stub to ROADMAP.md.

The wiring fixes are trivial one-line changes confirmed via source inspection: `add-spec.py` vs `add_spec.py` mismatch (line 185 of research.md.hbs vs file name `add_spec.py.hbs` in fullstack-project.yaml), missing `guard_model_query.py` Bash hook in judo-e2e-testing.md.hbs frontmatter, and `.hbs` suffix on `@.claude/rules/xml-rule.md.hbs` reference in resume.md.hbs line 24. The XML deny migration affects 10 guard hooks plus the shared `guard_common.py` module. The script consolidation requires careful analysis -- `scan_active_change.py` is a clean merge candidate into `manage_registry.py`, but `update_state.py` is NOT redundant because `judospec/state.md` is still read by 6 commands and 4 hooks. Eliminating `update_state.py` without eliminating all `state.md` readers would break the pipeline.

**Primary recommendation:** Split into 4 plans: (1) Wiring fixes (3 one-liners, low risk), (2) XML deny migration (guard_common.py + 10 guard hooks), (3) Script consolidation (scan_active_change.py merge only, update_state.py deferred), (4) REQUIREMENTS.md + ROADMAP.md traceability update.

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| FIX-01 | `research.md.hbs` script name fix: `add-spec.py` to `add_spec.py` | Confirmed: file is `add_spec.py.hbs`, YAML registers as `add_spec.py`, but research.md.hbs line 185 calls `add-spec.py` (hyphen) |
| FIX-02 | `judo-e2e-testing.md.hbs` add `guard_model_query.py` Bash hook | Confirmed: agent has `guard_model_read.py` on matcher `Read\|Grep\|Write\|Edit\|Bash` but no separate Bash-only `guard_model_query.py` hook |
| FIX-03 | `resume.md.hbs` remove `.hbs` suffix from `@.claude/rules/xml-rule.md.hbs` | Confirmed: line 24 has `@.claude/rules/xml-rule.md.hbs`, should be `@.claude/rules/xml-rule.md` (generated file has no .hbs suffix) |
| DENY-01 | All guard hooks migrate from plain text `block_response()` to XML `<denial>` format | Full audit of 10 guard hooks + guard_common.py completed; verify-retry-limit.py already migrated; block_response() in guard_common.py is the central modification point |
| CONSOL-01 | `scan_active_change.py` merged into `manage_registry.py` as subcommand | 2 callers identified (apply.md.hbs, proposal.md.hbs) plus YAML registration; merge is clean |
| CONSOL-02 | `update_state.py` eliminated if redundant | **FINDING: NOT REDUNDANT** -- 4 commands call update_state.py directly (apply, proposal, research, archive), and state.md is read by 6 commands + 4 hooks. Must defer elimination to Phase 17 alongside state.md reader migration |
</phase_requirements>

## Standard Stack

### Core

| Component | Location | Purpose | Why Standard |
|-----------|----------|---------|--------------|
| `guard_common.py.hbs` | `.claude/hooks/judospec/guards/guard_common.py.hbs` | Shared guard utilities with `block_response()` | ALL guard hooks import from this; central point for XML deny migration |
| `verify-retry-limit.py.hbs` | `.claude/hooks/judospec/guards/verify-retry-limit.py.hbs` | Reference implementation of XML deny format | Phase 15 already uses `<denial>` XML; other hooks should follow this pattern |
| `fullstack-project.yaml` | Root template registry | Registers all generated files | Script consolidation requires updating/removing registrations |
| `REQUIREMENTS.md` | `.planning/REQUIREMENTS.md` | Formal requirement IDs and traceability table | New IDs added here for FIX-*, DENY-*, CONSOL-*, REG-*, SUP-* |
| `ROADMAP.md` | `.planning/ROADMAP.md` | Phase definitions and progress tracking | Phase 16 expanded scope + Phase 17 stub |

### Supporting

| Component | Location | Purpose | When Used |
|-----------|----------|---------|-----------|
| `manage_registry.py.hbs` | `.claude/scripts/manage_registry.py.hbs` | Registry CLI (--list-active, --delete) | Gets new --scan-active subcommand from consolidation |
| `scan_active_change.py.hbs` | `.claude/scripts/scan_active_change.py.hbs` | Active change scanner | Being merged into manage_registry.py |
| `update_state.py.hbs` | `.claude/scripts/update_state.py.hbs` | State.md updater | Audit found it is NOT redundant (see below) |
| `xml-rule.md.hbs` | `.claude/rules/xml-rule.md.hbs` | XML protocol reference with Hook Denial Protocol section | Already has `<denial>` format documented from Phase 15 |

## Architecture Patterns

### Pattern 1: XML Deny Format (Reference Implementation)

**What:** Guard hooks emit structured XML denial instead of plain text to stderr.

**Reference:** `verify-retry-limit.py.hbs` (Phase 15), lines 127-136.

```python
# Current reference implementation from verify-retry-limit.py
xml_denial = (
    "<denial>\n"
    f"  <status>blocked</status>\n"
    f"  <reason>{verify_label} verification retry limit ({max_retries}) reached "
    f"for '{change_id}'. {guidance} The model may need manual intervention.\n"
    f"Re-run /judospec:apply to start fresh (counters auto-reset on each run).</reason>\n"
    "  <delegate_to>user</delegate_to>\n"
    "</denial>"
)
block_response(xml_denial)
```

**Key:** The XML deny goes to stderr via `block_response()`. Claude Code feeds stderr back to the orchestrator as error context. The orchestrator checks for `<denial>` tags in the error message per the apply.md.hbs denial handler (lines 151-167).

### Pattern 2: guard_common.py block_response() Modification Strategy

**What:** The `block_response()` function currently writes plain text to stderr and exits with code 2.

**Current code (guard_common.py.hbs lines 121-128):**
```python
def block_response(reason: str) -> None:
    """Block a tool call by printing reason to stderr and exiting with code 2."""
    print(reason, file=sys.stderr)
    sys.exit(2)
```

**Two approaches for XML deny migration:**

1. **Modify `block_response()` to auto-wrap in XML** -- Every call to `block_response("text")` would automatically produce `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`. Pro: Minimal changes in callers. Con: ALL block_response calls become XML, including internal guard_common.py calls like `parse_hook_input()` failure, `validate_required_fields()` failure, and `check_supervision()`. These are infrastructure errors, not semantic denials -- wrapping them in `<denial>` with `<delegate_to>user</delegate_to>` may give wrong signals.

2. **Caller-side wrapping** -- Each guard hook wraps its own denial messages in XML before calling `block_response()`. Pro: Fine-grained control over which denials use XML. Con: More boilerplate in each guard hook.

**Recommendation: Modify `block_response()` to auto-wrap in XML.** Rationale:
- The orchestrator's denial handler (apply.md.hbs) checks for `<denial>` XML specifically. Infrastructure errors (parse failure, missing fields) are ALSO denials from the orchestrator's perspective -- the tool call was blocked.
- The `<delegate_to>user</delegate_to>` signal means "involve the user", which is appropriate even for infrastructure errors -- the user should know something is broken.
- This is the simplest approach and ensures 100% consistency.
- The `check_supervision()` function already calls `block_response()` with supervision-specific messages -- these should also become XML denials.
- `verify-retry-limit.py` already constructs its own XML and calls `block_response(xml_denial)` -- after the migration, it would get double-wrapped. **Fix:** After modifying `block_response()`, update `verify-retry-limit.py` to pass the raw reason text instead of pre-constructed XML.

### Pattern 3: Script Consolidation via argparse Subcommand

**What:** `manage_registry.py` uses `argparse` with `add_mutually_exclusive_group`. Adding `--scan-active` as a new option extends the CLI naturally.

**Current manage_registry.py structure (lines 85-118):**
```python
parser = argparse.ArgumentParser(...)
group = parser.add_mutually_exclusive_group(required=True)
group.add_argument("--list-active", action="store_true", ...)
group.add_argument("--delete", type=str, metavar="CHANGE_ID", ...)
```

**After consolidation:**
```python
group.add_argument("--scan-active", action="store_true",
    help="Resolve the active change ID (registry-first, meta.json fallback)")
group.add_argument("--scan-active-fallback", action="store_true",
    help="Scan meta.json directly, bypassing registry")
```

**Migration of callers:**
- `apply.md.hbs` line 186: `scan_active_change.py --fallback-scan` becomes `manage_registry.py --scan-active-fallback`
- `proposal.md.hbs` line 127: same change
- Both callers use `$(python3 .claude/scripts/...)` command substitution, so the output format (change_id to stdout) must be identical.

### Pattern 4: E2E Agent Hook Wiring

**What:** Adding `guard_model_query.py` as a separate Bash PreToolUse hook to `judo-e2e-testing.md.hbs`.

**Current frontmatter (judo-e2e-testing.md.hbs lines 8-13):**
```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
```

**Required addition -- a SEPARATE Bash-only matcher for guard_model_query.py:**
```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_query.py"
```

**Rationale:** `guard_model_read.py` fires on all file-access tools (Read, Grep, Write, Edit, Bash). `guard_model_query.py` fires only on Bash and specifically checks the `-m` argument to judo-cli/judo.sh commands. They serve different purposes and must be separate matchers because `guard_model_query.py` only applies to Bash.

### Anti-Patterns to Avoid

- **Removing update_state.py without migrating readers:** `state.md` is read by 6 commands and 4 hooks. Removing the writer without migrating all readers breaks the pipeline. Defer to Phase 17.
- **Double-wrapping XML in verify-retry-limit.py:** If `block_response()` is modified to auto-wrap in XML, `verify-retry-limit.py` must be updated to pass raw text instead of pre-constructed XML.
- **Changing block_response signature:** Keep `block_response(reason: str)` with the same signature. The XML wrapping happens inside the function. All existing callers continue to pass plain text strings.

## Detailed Audit: Guard Hooks Requiring XML Deny Migration

### Complete Inventory (12 files)

| # | File | block_response Calls | Notes |
|---|------|---------------------|-------|
| 1 | `guard_common.py.hbs` | 14 calls | Central module -- `block_response()` definition, `check_supervision()` (2), `check_read_model_file()` (1), `check_grep_model_file()` (1), `check_write_model_file()` (1), `reject_shell_metacharacters()` (2), `check_bash_model_access()` (3), `parse_hook_input()` (1), `validate_required_fields()` (2) |
| 2 | `git-manager-guard.py.hbs` | 8 calls | Branch protection, whitelist enforcement |
| 3 | `backpropagator-guard.py.hbs` | 2 calls | Write path restriction, unknown tool |
| 4 | `proposal-writer-guard.py.hbs` | 2 calls | Write path restriction, unknown tool |
| 5 | `verifier-guard.py.hbs` | 3 calls | Bash whitelist, write path, unknown tool |
| 6 | `backend-researcher-guard.py.hbs` | 3 calls | Bash whitelist, CLI path, write path |
| 7 | `frontend-researcher-guard.py.hbs` | 3 calls | Bash whitelist, CLI path, write path |
| 8 | `model-designer-guard.py.hbs` | 2 calls | Empty command, metacharacters |
| 9 | `model-researcher-guard.py.hbs` | 3 calls | Bash whitelist, CLI path, write path |
| 10 | `guard_model_read.py.hbs` | 0 direct calls | Delegates to guard_common.py functions |
| 11 | `guard_model_query.py.hbs` | 2 calls | Derived model path blocking |
| 12 | `verify-retry-limit.py.hbs` | 1 call (already XML) | **ALREADY MIGRATED** -- needs update to pass raw text after block_response() change |

**Total unique block_response() calls across all files:** ~43 calls.

### Migration Strategy: Modify block_response() in guard_common.py

If `block_response()` is modified to auto-wrap, the migration covers ALL 43 calls in one change. The only file that needs a follow-up fix is `verify-retry-limit.py.hbs` (currently passes pre-constructed XML that would get double-wrapped).

**Modified block_response():**
```python
def block_response(reason: str) -> None:
    """Block a tool call with XML denial format.

    Per Claude Code hook protocol:
    - Exit code 2 = blocking error
    - stderr text is fed back to Claude as the error message
    - XML denial format enables orchestrator to detect and handle denials generically
    """
    xml_denial = (
        "<denial>\n"
        f"  <status>blocked</status>\n"
        f"  <reason>{reason}</reason>\n"
        "  <delegate_to>user</delegate_to>\n"
        "</denial>"
    )
    print(xml_denial, file=sys.stderr)
    sys.exit(2)
```

**verify-retry-limit.py fix (lines 127-136):**
```python
# BEFORE (pre-constructed XML):
xml_denial = (
    "<denial>\n"
    f"  <status>blocked</status>\n"
    ...
)
block_response(xml_denial)

# AFTER (raw text, block_response wraps):
block_response(
    f"{verify_label} verification retry limit ({max_retries}) reached "
    f"for '{change_id}'. {guidance} The model may need manual intervention.\n"
    f"Re-run /judospec:apply to start fresh (counters auto-reset on each run)."
)
```

## Detailed Audit: update_state.py Redundancy Analysis

### Finding: NOT Redundant

`update_state.py` writes to `judospec/state.md`. The following components READ `state.md`:

**Commands that read state.md (6):**
1. `apply.md.hbs` -- reads `ID:` from `## Current Change` for change resolution
2. `proposal.md.hbs` -- same pattern
3. `research.md.hbs` -- same pattern
4. `archive.md.hbs` -- reads active change ID
5. `help.md.hbs` -- references state.md for status queries (5 references)
6. `AGENTS.md.hbs` -- checks state.md for pipeline state

**Hooks that read state.md (4):**
1. `inject-change-context.py.hbs` -- Strategy 1 reads state.md for change ID
2. `phase-complete.py.hbs` -- reads state.md for change ID
3. `archive-change.py.hbs` -- reads state.md for change ID
4. `register_change.py.hbs` -- reads state.md for change ID

**Commands that write state.md via update_state.py (4):**
1. `apply.md.hbs` line 209: `--change-id "<change-id>" --phase apply --status in_progress`
2. `proposal.md.hbs` line 138: `--change-id "<change-id>" --phase proposal --status in_progress`
3. `research.md.hbs` line 166: `--change-id "<change-id>" --phase research --status in_progress`
4. `archive.md.hbs` line 38: `--change-id "none" --phase idle --status ready`

**Verdict:** Eliminating `update_state.py` requires migrating ALL readers to use registry.db instead of state.md. This is exactly the scope of Phase 17's "Registry consolidation + meta.json elimination" deferred item. CONSOL-02 cannot be satisfied in Phase 16.

**Recommendation:** Mark CONSOL-02 as deferred to Phase 17 in the requirements. Document the finding. Do not attempt elimination.

## Detailed Audit: scan_active_change.py Consolidation

### Finding: Clean Merge Candidate

`scan_active_change.py` has exactly 2 callers:
1. `apply.md.hbs` line 186: `$(python3 .claude/scripts/scan_active_change.py --fallback-scan)`
2. `proposal.md.hbs` line 127: same invocation

Both use `--fallback-scan` which scans meta.json files directly.

The script also has a default mode (registry-first, fallback to meta.json) which is currently NOT called by any command. This is because commands already query registry via `inject-change-context.py` hook or read `state.md` first.

**Merge plan:**
1. Add `--scan-active` and `--scan-active-fallback` options to `manage_registry.py`
2. Port both `scan_registry()` and `scan_meta_json_fallback()` functions from `scan_active_change.py`
3. Update 2 callers to use `manage_registry.py --scan-active-fallback`
4. Remove `scan_active_change.py.hbs` file
5. Remove its `fullstack-project.yaml` registration (lines 1222-1227)

**Output contract must be preserved:** Both modes print the change_id to stdout and exit 0 on success, exit 1 on no-change-found.

## REQUIREMENTS.md and ROADMAP.md Update Details

### New Requirement IDs

**Phase 16 (to be added):**

| Section | ID | Description |
|---------|-----|-------------|
| Wiring Fixes | FIX-01 | `research.md.hbs` calls `add_spec.py` (underscore) not `add-spec.py` (hyphen) |
| Wiring Fixes | FIX-02 | `judo-e2e-testing.md.hbs` has `guard_model_query.py` as Bash PreToolUse hook |
| Wiring Fixes | FIX-03 | `resume.md.hbs` @-reference uses `@.claude/rules/xml-rule.md` (no `.hbs` suffix) |
| Hook Protocol Standardization | DENY-01 | All guard hooks use XML `<denial>` format via centralized `block_response()` |
| Script Consolidation | CONSOL-01 | `scan_active_change.py` merged into `manage_registry.py --scan-active` |
| Script Consolidation | CONSOL-02 | `update_state.py` elimination *(Deferred to Phase 17 -- state.md readers not migrated)* |

**Phase 17 (reserved, to be added):**

| Section | ID | Description |
|---------|-----|-------------|
| Registry & Protocol Consolidation | REG-01 | All meta.json data moved to registry.db; meta.json eliminated |
| Registry & Protocol Consolidation | REG-02 | All state.md parsing eliminated; update_state.py eliminated |
| Registry & Protocol Consolidation | SUP-01 | supervision_level unified with XML deny protocol |

### ROADMAP.md Changes

**Phase 16 section needs:**
1. Updated Goal reflecting expanded scope (XML deny migration, script consolidation, traceability)
2. Updated Success Criteria (8+ criteria instead of 7)
3. Updated Requirements list (FIX-*, DENY-*, CONSOL-*)
4. Plan list filled in after plans are created

**Phase 17 stub needs:**
1. Goal statement covering registry consolidation + supervision unification
2. Depends on Phase 16
3. Requirements: REG-01, REG-02, SUP-01, CONSOL-02
4. Success criteria
5. Plans: TBD

**Progress table needs:**
1. Phase 16 row updated with correct plan count after planning
2. Phase 17 row added as Pending

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| XML deny wrapping per-hook | Custom XML construction in each of 10 guard hooks | Modify `block_response()` in `guard_common.py` | Single point of change, guaranteed consistency |
| Active change scanning | New script or duplicate logic | Merge into `manage_registry.py` | Consolidation is the explicit goal |
| State.md elimination | Remove update_state.py and hope | Phase 17 full migration | 10+ components still read state.md |

**Key insight:** The XML deny migration is deceptively simple IF done at the `block_response()` level. If done per-hook, it is 43 individual changes with consistency risk. The centralized approach is the right one.

## Common Pitfalls

### Pitfall 1: Double-Wrapping XML in verify-retry-limit.py
**What goes wrong:** After modifying `block_response()` to auto-wrap in XML, `verify-retry-limit.py` (which already constructs XML before calling `block_response()`) produces double-wrapped XML: `<denial><reason><denial>...</denial></reason></denial>`.
**Why it happens:** Phase 15 implemented XML deny before the centralized approach existed.
**How to avoid:** When modifying `block_response()`, simultaneously update `verify-retry-limit.py` to pass raw reason text instead of pre-constructed XML.
**Warning signs:** `<denial>` appearing inside a `<reason>` element.

### Pitfall 2: XML Special Characters in Denial Messages
**What goes wrong:** Guard hook denial messages may contain characters that break XML: `<`, `>`, `&`, quotes.
**Why it happens:** Many denial messages include tool names, file paths, or command snippets that could contain these characters.
**How to avoid:** Escape the reason text in `block_response()` before wrapping in XML. At minimum, replace `<` with `&lt;`, `>` with `&gt;`, and `&` with `&amp;`. Use Python's `html.escape()` or a simple custom function.
**Warning signs:** XML parse errors in the orchestrator when processing denial messages containing paths like `/usr/bin/python3` or commands with `&&` operators.

Audit of existing block_response messages for problematic content:
- `check_supervision()`: includes `'{tool_name}'` -- safe (single quotes, no XML-special chars in tool names)
- `reject_shell_metacharacters()`: includes `(;, &&, ||, $(), backticks, or sh/bash -c)` -- **contains `&&` but inside parentheses/text, not bare**. Still, `&` needs escaping.
- `check_bash_model_access()`: includes `'{cmd_word}'` -- safe
- Various guards: include `'{stripped[:50]}...'` which could contain `<` or `>` from commands

**Recommended escape function:**
```python
def _escape_xml(text: str) -> str:
    """Escape XML special characters in denial reason text."""
    return (text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
        .replace("'", "&apos;"))
```

### Pitfall 3: Breaking scan_active_change.py Output Contract
**What goes wrong:** After merging into manage_registry.py, the output format changes subtly (e.g., trailing newline, JSON instead of plain text) and command substitution in apply.md.hbs/proposal.md.hbs breaks.
**Why it happens:** manage_registry.py's `--list-active` mode outputs JSON. The new `--scan-active` mode must output a single plain-text change_id.
**How to avoid:** Test that `$(python3 .claude/scripts/manage_registry.py --scan-active-fallback)` produces identical output to `$(python3 .claude/scripts/scan_active_change.py --fallback-scan)`: a single line with the change_id, no trailing newline issues.
**Warning signs:** `CHANGE_ID` variable contains JSON or extra whitespace.

### Pitfall 4: Forgetting to Remove scan_active_change.py Registration
**What goes wrong:** After merging the script, the old `scan_active_change.py.hbs` file is still generated by the template engine because its `fullstack-project.yaml` registration was not removed.
**Why it happens:** Removing the template file but forgetting the YAML registration.
**How to avoid:** Always do both: delete the `.hbs` file AND remove the registration block from `fullstack-project.yaml` (lines 1222-1227).
**Warning signs:** Dead generated file in consumer project.

### Pitfall 5: ROADMAP.md Format Inconsistency
**What goes wrong:** Phase 16's expanded entry or Phase 17 stub doesn't match the formatting of existing phases.
**Why it happens:** Existing phases have a specific structure (Goal, Depends on, Requirements, Success Criteria, Plans).
**How to avoid:** Copy an existing phase entry (e.g., Phase 15) as template and adapt. Follow the exact indentation and heading patterns.
**Warning signs:** Formatting looks different from other phases in the file.

## Code Examples

### Example 1: Modified block_response() with XML Wrapping

```python
def _escape_xml(text: str) -> str:
    """Escape XML special characters in denial reason text."""
    return (text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
        .replace("'", "&apos;"))


def block_response(reason: str) -> None:
    """Block a tool call with XML denial format.

    Per Claude Code hook protocol:
    - Exit code 2 = blocking error
    - stderr text is fed back to Claude as the error message
    - XML denial format enables structured orchestrator handling

    All denial messages are wrapped in <denial> XML with <delegate_to>user</delegate_to>
    to signal that the orchestrator should involve the user when this denial is hit.
    """
    escaped = _escape_xml(reason)
    xml_denial = (
        "<denial>\n"
        f"  <status>blocked</status>\n"
        f"  <reason>{escaped}</reason>\n"
        "  <delegate_to>user</delegate_to>\n"
        "</denial>"
    )
    print(xml_denial, file=sys.stderr)
    sys.exit(2)
```

### Example 2: manage_registry.py with --scan-active Subcommand

```python
def scan_active(fallback_only: bool = False) -> int:
    """
    Resolve the active change ID and print to stdout.

    When fallback_only=True, scans meta.json files directly (bypasses registry).
    When fallback_only=False, tries registry first, then falls back to meta.json.

    Returns:
        Exit code (0 for success, 1 if no active change found)
    """
    change_id = None

    if not fallback_only:
        # Try registry first
        try:
            changes = get_active_changes()
            if changes:
                change_id = changes[0]["change_id"]
        except Exception:
            pass

    if not change_id:
        # Fall back to meta.json scan
        change_id = _scan_meta_json_fallback()

    if change_id:
        print(change_id)
        return 0
    else:
        print("No active change found.", file=sys.stderr)
        return 1


def _scan_meta_json_fallback() -> str | None:
    """Scan judospec/changes/*/meta.json for the most recent non-archived change."""
    changes_dir = Path("judospec/changes")
    if not changes_dir.exists():
        return None

    meta_files = sorted(
        changes_dir.glob("*/meta.json"),
        key=os.path.getmtime,
        reverse=True,
    )

    for meta in meta_files:
        try:
            with open(meta, "r", encoding="utf-8") as f:
                data = json.load(f)
            if data.get("phase") != "archived":
                return data.get("change_id", meta.parent.name)
        except (json.JSONDecodeError, OSError):
            continue

    return None
```

### Example 3: judo-e2e-testing.md.hbs Frontmatter with guard_model_query.py

```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_query.py"
```

### Example 4: Updated verify-retry-limit.py (Raw Text to block_response)

```python
if new_count > max_retries:
    # Plain text reason -- block_response() handles XML wrapping
    verify_label = "Model" if verify_type == "model" else "Acceptance"
    block_response(
        f"{verify_label} verification retry limit ({max_retries}) reached "
        f"for '{change_id}'. {guidance} The model may need manual intervention. "
        f"Re-run /judospec:apply to start fresh (counters auto-reset on each run)."
    )
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Plain text `block_response()` | XML `<denial>` format | Phase 15 (partial), Phase 16 (full) | Structured orchestrator denial handling |
| Separate `scan_active_change.py` | `manage_registry.py --scan-active` | Phase 16 | One less script to maintain |
| Stale ROADMAP Phase 16 scope | Expanded scope with DENY + CONSOL | Phase 16 | Accurate project tracking |
| No Phase 17 stub | Phase 17 reserved for registry consolidation | Phase 16 | Forward planning |

## Open Questions

1. **XML escape edge cases in denial messages**
   - What we know: Most denial messages contain safe text (tool names, file paths, guidance text). Some messages include shell metacharacters like `&&` that need `&` escaping.
   - What is unclear: Whether any denial message could contain actual `<` or `>` characters (unlikely but possible if a command path or file path is included).
   - Recommendation: Use the `_escape_xml()` function unconditionally in `block_response()`. The performance cost is negligible, and it prevents any edge case.

2. **verify-retry-limit.py update ordering**
   - What we know: `block_response()` must be modified AND `verify-retry-limit.py` must be updated to avoid double-wrapping.
   - What is unclear: Whether these should be in the same plan (atomic) or separate plans.
   - Recommendation: Same plan. Modifying `block_response()` without fixing `verify-retry-limit.py` creates a broken intermediate state.

3. **CONSOL-02 requirement status in REQUIREMENTS.md**
   - What we know: `update_state.py` cannot be eliminated in Phase 16 because state.md readers are not migrated.
   - What is unclear: How to represent this in REQUIREMENTS.md -- as a Phase 16 requirement marked deferred, or as a Phase 17 requirement from the start.
   - Recommendation: Add CONSOL-02 in the Phase 16 "Script Consolidation" section but with a note `(Deferred to Phase 17 -- depends on REG-02 state.md elimination)`. In the traceability table, map it to Phase 17.

## Plan Boundary Recommendations (Claude's Discretion)

Based on dependency analysis and blast radius:

**Plan 1: Wiring Fixes (3 changes, low risk)**
- FIX-01: research.md.hbs line 185 fix
- FIX-02: judo-e2e-testing.md.hbs guard_model_query.py hook wiring
- FIX-03: resume.md.hbs line 24 @-reference fix
- Rationale: All independent one-liners, zero blast radius, no dependencies

**Plan 2: XML Deny Migration (guard_common.py + verify-retry-limit.py, medium risk)**
- DENY-01: Modify `block_response()` in guard_common.py to auto-wrap in XML `<denial>`
- DENY-01: Add `_escape_xml()` helper
- DENY-01: Update `verify-retry-limit.py` to pass raw text (remove pre-constructed XML)
- Rationale: Single-file change covers ALL guard hooks. verify-retry-limit.py must be updated atomically.

**Plan 3: Script Consolidation (manage_registry.py + callers, medium risk)**
- CONSOL-01: Add `--scan-active` / `--scan-active-fallback` to manage_registry.py
- CONSOL-01: Port `scan_meta_json_fallback()` into manage_registry.py
- CONSOL-01: Update 2 callers (apply.md.hbs, proposal.md.hbs) to use new path
- CONSOL-01: Remove scan_active_change.py.hbs template file
- CONSOL-01: Remove scan_active_change.py registration from fullstack-project.yaml
- Note: CONSOL-02 (update_state.py) deferred to Phase 17

**Plan 4: Traceability + ROADMAP Update (documentation only, low risk)**
- Add FIX-01/02/03, DENY-01, CONSOL-01/02 to REQUIREMENTS.md
- Add Phase 17 reserved IDs (REG-01, REG-02, SUP-01) to REQUIREMENTS.md
- Update traceability table
- Update Phase 16 in ROADMAP.md (Goal, Success Criteria, Requirements)
- Add Phase 17 stub to ROADMAP.md
- Update progress table

## Sources

### Primary (HIGH confidence)
- `guard_common.py.hbs` -- Full audit of all 14 `block_response()` calls and the function definition
- `verify-retry-limit.py.hbs` -- Reference implementation of XML deny format (Phase 15)
- `scan_active_change.py.hbs` -- Complete source, 2 callers identified
- `update_state.py.hbs` -- Complete source, 4 callers + 10 state.md readers identified
- `manage_registry.py.hbs` -- Current argparse structure for extension
- `fullstack-project.yaml` -- Registration entries for both scripts (lines 1215-1227, 1236-1241)
- `xml-rule.md.hbs` -- Hook Denial Protocol section (Phase 15)
- `apply.md.hbs` -- Denial handler section (lines 151-167), scan_active_change caller (line 186)
- `judo-e2e-testing.md.hbs` -- Current hook frontmatter (missing guard_model_query.py)
- `research.md.hbs` -- Line 185 `add-spec.py` bug confirmed
- `resume.md.hbs` -- Line 24 `@.claude/rules/xml-rule.md.hbs` bug confirmed
- `REQUIREMENTS.md` -- Current structure and traceability table
- `ROADMAP.md` -- Current Phase 16 entry (stale) and format patterns
- All 10 guard hook files -- Audited for block_response() call patterns
- `15-RESEARCH.md` -- Phase 15 research on XML deny protocol, hook patterns

### Secondary (MEDIUM confidence)
- `inject-change-context.py.hbs`, `phase-complete.py.hbs`, `archive-change.py.hbs`, `register_change.py.hbs` -- state.md reading patterns (confirmed via grep)
- `proposal.md.hbs` -- scan_active_change caller and update_state caller (confirmed via grep)
- `help.md.hbs`, `AGENTS.md.hbs` -- state.md references (confirmed via grep)

## Metadata

**Confidence breakdown:**
- Wiring fixes: HIGH -- all 3 bugs confirmed by reading actual source files and comparing to registrations
- XML deny migration: HIGH -- complete audit of all 12 guard files and 43 block_response calls; centralized approach validated
- Script consolidation (scan_active_change): HIGH -- 2 callers found, merge path clear
- Script consolidation (update_state): HIGH -- audit proves NOT redundant with 10+ state.md readers
- REQUIREMENTS.md/ROADMAP.md updates: HIGH -- current documents read, structure understood

**Research date:** 2026-02-19
**Valid until:** 2026-03-19 (stable -- internal project architecture, not external dependency)
