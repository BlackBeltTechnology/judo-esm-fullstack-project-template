# Phase 1: Guard Hardening - Research

**Researched:** 2026-02-10
**Domain:** Claude Code PreToolUse hook security patterns (Python guard hooks)
**Confidence:** HIGH

## Summary

Phase 1 requires hardening three existing guard hooks (`model-researcher-guard.py.hbs`, `backend-researcher-guard.py.hbs`, `frontend-researcher-guard.py.hbs`) so they fail closed on errors, and documenting a convention that distinguishes guard hooks (fail closed) from tracking hooks (fail open). This is a security prerequisite before any new guards are created in Phase 2.

The core vulnerability is on line 93-95 of each guard hook: when `json.load(sys.stdin)` throws a `JSONDecodeError`, the `except` block calls `allow_response()` (which exits with code 0, allowing the tool call). This means malformed JSON input silently bypasses all guard logic. A secondary issue is that `tool_name` and `tool_input` are accessed via `.get()` with empty defaults but never validated for existence -- if these fields are missing from a well-formed JSON payload, the hook falls through to `allow_response()` at line 130 ("Unknown tool - allow by default") without blocking.

The fix is straightforward: (1) catch `JSONDecodeError` and call `block_response()` instead of `allow_response()`, (2) validate that `tool_name` and `tool_input` exist and are non-empty before processing, (3) document the guard vs tracking hook convention. All three hooks are structurally identical (only `ALLOWED_SUFFIX` and `GUIDANCE` differ), so the same fix pattern applies uniformly.

**Primary recommendation:** Change the `except JSONDecodeError` handler in all three guard hooks from `allow_response()` to `block_response("Guard hook failed to parse input JSON -- blocking for safety")`, add explicit field validation after parsing, and add a convention comment block distinguishing guards from tracking hooks.

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 | 3.x (system) | Hook script runtime | Claude Code hooks are shell commands; Python is already used for all hooks in this project |
| `json` | stdlib | Parse stdin JSON from Claude Code | Standard library, no external dependency |
| `sys` | stdlib | Exit codes and stderr output | Standard library |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| None | N/A | N/A | All guard hooks use only stdlib -- no external dependencies needed |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Python guard hooks | Bash guard hooks | Bash is faster to start but harder to maintain for complex validation logic; Python is already the project standard |

**Installation:**
```bash
# No installation needed -- Python 3 stdlib only
```

## Architecture Patterns

### Current Guard Hook Structure
```
.claude/hooks/judospec/guards/
    model-researcher-guard.py.hbs       # PreToolUse guard for model researcher
    backend-researcher-guard.py.hbs     # PreToolUse guard for backend researcher
    frontend-researcher-guard.py.hbs    # PreToolUse guard for frontend researcher
```

### Pattern 1: Fail-Closed Guard Hook
**What:** A PreToolUse hook that blocks tool execution when it encounters any error during input parsing or validation, rather than silently allowing the tool call.
**When to use:** Any hook whose purpose is to restrict or constrain tool usage (security boundary).
**Example:**
```python
# Source: Claude Code official docs - https://code.claude.com/docs/en/hooks
# Exit code 2 = blocking error: blocks tool call, stderr fed to Claude
# Exit code 0 = success: proceeds with tool call
# Any other exit = non-blocking error: stderr shown in verbose mode, execution continues

def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # GUARD CONVENTION: Fail closed -- block on parse errors
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    # Validate required fields exist
    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name or tool_input is None:
        block_response("Guard hook received malformed input: missing tool_name or tool_input. Tool call blocked for safety.")

    # ... proceed with normal guard logic ...
```

### Pattern 2: Fail-Open Tracking Hook
**What:** A PostToolUse or Stop hook that logs/tracks activity but should never block the agent workflow, even on errors.
**When to use:** Any hook whose purpose is observability, tracking, or metadata management (not a security boundary).
**Example:**
```python
# Source: Existing codebase pattern from track_files.py.hbs
def main() -> int:
    try:
        hook_input = json.load(sys.stdin)
    except json.JSONDecodeError as e:
        # TRACKING CONVENTION: Fail open -- silent failure, don't block
        return 0

    # ... proceed with tracking logic ...
    # All exceptions caught and swallowed
```

### Pattern 3: Claude Code PreToolUse Block Protocol
**What:** The correct way to block a tool call from a PreToolUse hook.
**When to use:** When a guard hook decides to deny a tool call.
**Two valid approaches (choose one per hook, not both):**

**Approach A: Exit code 2 (simpler)**
```python
def block_response(reason: str) -> None:
    print(reason, file=sys.stderr)
    sys.exit(2)  # Exit 2 = blocking error, stderr fed to Claude
```

**Approach B: JSON on stdout with exit 0 (current codebase pattern)**
```python
def block_response(reason: str) -> None:
    # Current guards use XML on stderr + exit(1)
    # But the official Claude Code protocol is:
    # - Exit 0 with JSON stdout containing permissionDecision: "deny"
    # - OR Exit 2 with stderr message
    print(xml_block_message, file=sys.stderr)
    sys.exit(1)
```

**Important discovery:** The current guard hooks use `sys.exit(1)` with XML on stderr. According to Claude Code docs, exit code 1 is a "non-blocking error" -- stderr is shown in verbose mode and execution continues. This means the current block mechanism may not actually block tool calls. Exit code 2 is the correct blocking exit code. However, this needs careful validation -- if the hooks have been working correctly in production with exit(1), then Claude Code may be treating any non-zero exit as blocking for PreToolUse hooks.

### Anti-Patterns to Avoid
- **Fail open on parse errors in guards:** The exact bug being fixed. Never `allow_response()` in the `except JSONDecodeError` handler of a guard hook.
- **Missing field validation:** Accessing `input_data.get("tool_name", "")` without checking for missing keys creates a silent fall-through to the "Unknown tool - allow by default" path at the end of `main()`.
- **Using exit(1) for blocking:** Per Claude Code docs, exit code 1 is non-blocking. Use exit(2) or JSON stdout with `permissionDecision: "deny"` for blocking.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| JSON parsing with error handling | Custom parser | `json.load(sys.stdin)` with proper `except` | Standard library handles all edge cases |
| Hook blocking protocol | Custom exit codes | Claude Code's documented exit(2) or JSON `permissionDecision: "deny"` | Must match Claude Code's expected protocol exactly |

**Key insight:** Guard hooks are simple enough that stdlib is all that's needed. The complexity is in getting the error-handling conventions right, not in the parsing logic itself.

## Common Pitfalls

### Pitfall 1: Fail-Open on Parse Errors (THE BUG)
**What goes wrong:** When `json.load(sys.stdin)` raises `JSONDecodeError`, the guard exits with code 0 (allow), letting the tool call proceed without any validation.
**Why it happens:** The original developer followed a defensive programming pattern ("don't crash on bad input") that is correct for tracking/logging hooks but wrong for security-critical guard hooks.
**How to avoid:** Guard hooks MUST call `block_response()` in the `except JSONDecodeError` handler.
**Warning signs:** Comment like `# On parse error, allow to not block agent` in a guard hook.

### Pitfall 2: Missing Field Validation After Parse
**What goes wrong:** Even when JSON parses correctly, the `tool_name` or `tool_input` fields may be missing. The code uses `.get("tool_name", "")` which returns an empty string, causing the hook to fall through all `if tool_name == "X"` checks and reach the final `allow_response()` at line 130.
**Why it happens:** No explicit validation step between parsing and processing.
**How to avoid:** After successful JSON parse, validate that `tool_name` exists and is non-empty, and that `tool_input` exists and is a dict.
**Warning signs:** `tool_name = input_data.get("tool_name", "")` without a subsequent existence check.

### Pitfall 3: Exit Code 1 vs Exit Code 2
**What goes wrong:** The current `block_response()` uses `sys.exit(1)`. Per Claude Code official docs, exit code 1 is a "non-blocking error" (stderr shown in verbose mode, execution continues). Exit code 2 is the "blocking error" that actually prevents the tool call.
**Why it happens:** Confusion between "any non-zero exit blocks" (wrong) and the specific exit code protocol documented by Claude Code.
**How to avoid:** Use `sys.exit(2)` for blocking, or use JSON stdout with `permissionDecision: "deny"` on exit(0).
**Warning signs:** `sys.exit(1)` in a function named `block_response`.

**IMPORTANT NOTE on Pitfall 3:** The current exit(1) approach has been working in production (the guards do block when they fire). This could mean: (a) Claude Code treats any non-zero as blocking for PreToolUse specifically, or (b) the XML stderr output is being parsed specially, or (c) the behavior changed between versions. The fix should use the documented exit(2) approach for correctness, but this should be tested to confirm it does not break existing behavior.

### Pitfall 4: Inconsistent Block Response Format
**What goes wrong:** The guard hooks output XML to stderr (`<hook_response><decision>block</decision>...`), but Claude Code's official protocol expects either (a) stderr text on exit(2), or (b) JSON on stdout with `hookSpecificOutput.permissionDecision: "deny"` on exit(0).
**Why it happens:** The guards were written before the official hook protocol was fully documented, or following a different convention.
**How to avoid:** Use one of the two documented approaches: exit(2) with plain stderr, or exit(0) with JSON stdout.
**Warning signs:** XML formatted output in stderr of a PreToolUse hook.

### Pitfall 5: Guard Hook Registered But Matcher Too Narrow
**What goes wrong:** Guard hooks are registered with matcher `"Bash|Write"` but the hook code handles Read, Grep, Glob, Edit, and unknown tools too. If matcher were ever narrowed to just `"Write"`, Bash validation would stop firing entirely.
**Why it happens:** Mismatch between what the hook code handles and what the matcher triggers on.
**How to avoid:** Ensure the matcher covers all tool names the hook needs to intercept. Currently `"Bash|Write"` is correct (Read/Grep/Glob are allowed through and don't need interception; Edit blocking is bonus defense-in-depth).
**Warning signs:** Tool types handled in hook code but not in the matcher regex.

## Code Examples

Verified patterns from official sources and existing codebase:

### Current Vulnerable Pattern (ALL 3 guards, lines 91-98)
```python
# Source: model-researcher-guard.py.hbs (identical in all 3 guards)
def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # BUG: On parse error, allow to not block agent
        allow_response()  # <-- THIS IS THE VULNERABILITY

    tool_name = input_data.get("tool_name", "")  # <-- No existence validation
    tool_input = input_data.get("tool_input", {})  # <-- No existence validation
```

### Fixed Pattern (GUARD-01 + GUARD-02)
```python
# Corrected guard hook main() function
def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # GUARD-01: Fail closed on JSON parse errors
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    # GUARD-02: Validate required fields exist
    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name:
        block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

    if tool_input is None:
        block_response("Guard hook received input without tool_input. Tool call blocked for safety.")

    # ... rest of guard logic unchanged ...
```

### Updated block_response Using Documented Protocol
```python
# Option A: Exit code 2 (simplest, officially documented)
def block_response(reason: str) -> None:
    """Block the tool call using Claude Code's exit(2) protocol."""
    print(reason, file=sys.stderr)
    sys.exit(2)
```

```python
# Option B: JSON stdout with permissionDecision deny (richer, officially documented)
import json

def block_response(reason: str) -> None:
    """Block the tool call using Claude Code's JSON protocol."""
    response = {
        "hookSpecificOutput": {
            "hookEventName": "PreToolUse",
            "permissionDecision": "deny",
            "permissionDecisionReason": reason
        }
    }
    print(json.dumps(response))
    sys.exit(0)
```

### Convention Documentation Block (GUARD-03)
```python
# At the top of every guard hook:
"""
HOOK CONVENTION: GUARD (fail-closed)

This is a GUARD hook. Guard hooks enforce security boundaries and MUST:
- Block on JSON parse errors (never allow on error)
- Validate required input fields before processing
- Default to blocking unknown/unexpected inputs

Guard hooks are distinct from TRACKING hooks (e.g., track_files.py),
which fail OPEN because they are observability tools, not security tools.

See: .claude/docs/hook-conventions.md for the full convention.
"""
```

### Convention Documentation File (GUARD-03)
```markdown
# Hook Conventions

## Guard Hooks (fail-closed)

Guard hooks enforce security boundaries. They are registered as PreToolUse
hooks and decide whether a tool call should proceed.

**Convention:** Guard hooks MUST fail closed.

| Condition | Behavior | Rationale |
|-----------|----------|-----------|
| JSON parse error | BLOCK | Cannot validate what cannot be parsed |
| Missing required fields | BLOCK | Incomplete input cannot be trusted |
| Unknown/unexpected tool | BLOCK | Deny by default |
| Unhandled exception | BLOCK | Errors must not silently allow |

**Current guard hooks:**
- `guards/model-researcher-guard.py` -- restricts model researcher to read-only + designated write path
- `guards/backend-researcher-guard.py` -- restricts backend researcher
- `guards/frontend-researcher-guard.py` -- restricts frontend researcher

**Future guard hooks (Phase 2+):**
- `guards/model-designer-guard.py` -- blocks Write/Edit (WIP #8 from state.md)
- `guards/git-manager-guard.py` -- restricts to git add/commit only (WIP #14 from state.md)

## Tracking Hooks (fail-open)

Tracking hooks observe and record activity. They are registered as
PostToolUse or Stop hooks and must never block the agent workflow.

**Convention:** Tracking hooks MUST fail open.

| Condition | Behavior | Rationale |
|-----------|----------|-----------|
| JSON parse error | ALLOW (silent) | Don't block work for tracking failures |
| Missing fields | ALLOW (skip) | Incomplete tracking is better than blocked work |
| Registry error | ALLOW (warn to stderr) | Tracking is best-effort |

**Current tracking hooks:**
- `registry/track_files.py` -- records files modified by Write/Edit
- `registry/register_change.py` -- registers change sessions in registry
- `lifecycle/phase-complete.py` -- generates phase completion artifacts
- `lifecycle/archive-change.py` -- moves change to archive

## Utility Hooks (fail-open, may modify)

Utility hooks transform or inject data. They fail open to avoid
blocking the agent but may modify tool input via updatedInput.

**Current utility hooks:**
- `context/inject-change-context.py` -- auto-injects @path refs into Task prompts
- `mermaid/inject.py` -- injects --mermaid flag into CLI commands
- `mermaid/strip.py` -- captures Mermaid output from CLI responses
- `decisions/format-agent-decision.py` -- formats SubagentStop as XML
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `sys.exit(1)` for blocking | `sys.exit(2)` for blocking | Claude Code hooks v2 (documented at code.claude.com) | Exit(1) = non-blocking error; Exit(2) = blocking error |
| Top-level `decision: "block"` for PreToolUse | `hookSpecificOutput.permissionDecision: "deny"` | Claude Code hooks v2 (documented at code.claude.com) | Old format deprecated for PreToolUse specifically |

**Deprecated/outdated:**
- Using `sys.exit(1)` for blocking in PreToolUse hooks: Per official docs, exit(1) is a "non-blocking error" (stderr shown in verbose mode, execution continues). The guards should use exit(2) or the JSON protocol.
- Using top-level `decision: "block"` in PreToolUse: Official docs say "PreToolUse previously used top-level decision and reason fields, but these are deprecated for this event."

## Open Questions

1. **Does exit(1) actually block in PreToolUse hooks?**
   - What we know: Official docs say exit(1) is non-blocking, exit(2) is blocking. But the current guards use exit(1) and appear to work.
   - What's unclear: Whether Claude Code has special handling for PreToolUse that makes any non-zero exit blocking, or if the guards have been silently failing.
   - Recommendation: Test both exit(1) and exit(2) with a simple test hook. If exit(1) does block, it's undocumented behavior that could change. Fix to exit(2) regardless for correctness.

2. **Should the block_response format change from XML to the official protocol?**
   - What we know: Current guards output XML to stderr. Official protocol is either plain text to stderr (exit 2) or JSON to stdout (exit 0 with `permissionDecision: "deny"`).
   - What's unclear: Whether the XML format provides any value that would be lost by switching to the official protocol.
   - Recommendation: Switch to exit(2) with plain text stderr for simplicity. The XML format is not consumed by any downstream system -- it was a convention for consistency with `agent_result` XML but serves no functional purpose in the block response.

3. **Where should the convention document live?**
   - What we know: This is a template project generating consumer projects. The convention doc should be a `.hbs` template.
   - What's unclear: Best location -- `.claude/docs/hook-conventions.md.hbs` or inline in each hook file, or in `AGENTS.md.hbs`.
   - Recommendation: Create `.claude/docs/hook-conventions.md.hbs` as a standalone convention document AND add a brief comment block at the top of each guard/tracking hook referencing the convention. Register in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`.

4. **Should the "Unknown tool - allow by default" fall-through at line 130 change?**
   - What we know: Currently, if `tool_name` is something unexpected (not Read/Grep/Glob/Bash/Edit/Write), the hook allows it. This is correct for the researcher guard since the matcher only fires for `"Bash|Write"` -- other tools never reach this code.
   - What's unclear: Whether future matcher changes could cause unexpected tools to reach this code path.
   - Recommendation: Keep the allow-by-default for unknown tools BUT only after field validation is in place (GUARD-02). The matcher is the first line of defense; the hook code is the second. If both are correctly configured, unknown tools reaching the hook would only be Read/Grep/Glob which should be allowed.

## Sources

### Primary (HIGH confidence)
- **Claude Code official hooks reference** - https://code.claude.com/docs/en/hooks - Complete specification of exit codes, JSON protocol, PreToolUse decision control, matcher patterns
- **Existing codebase** - All 3 guard hook `.hbs` templates read directly from source
- **openspec/state.md** - Complete implementation state, hook registry, agent matrix, WIP items
- **openspec/specs/researcher-guard-hooks/spec.md** - Existing spec for guard hook requirements

### Secondary (MEDIUM confidence)
- **Existing non-guard hooks** - `track_files.py.hbs`, `inject-change-context.py.hbs`, `register_change.py.hbs`, `format-agent-decision.py.hbs`, `inject.py.hbs` - Read to confirm fail-open patterns for contrast with guard convention

### Tertiary (LOW confidence)
- **Exit code 1 blocking behavior** - Whether exit(1) actually blocks in practice despite official docs saying it doesn't -- needs testing to validate

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - Python stdlib, no external dependencies, all code in repo
- Architecture: HIGH - Direct code analysis of all 3 guard hooks, official Claude Code hook protocol docs
- Pitfalls: HIGH - Specific line-by-line analysis of vulnerability, cross-referenced with official protocol docs
- Exit code behavior: MEDIUM - Official docs are clear but current working code contradicts them (exit 1 vs exit 2)

**Research date:** 2026-02-10
**Valid until:** 2026-03-10 (stable domain -- Python guard hooks and Claude Code hook protocol unlikely to change rapidly)
