---
phase: 01-guard-hardening
verified: 2026-02-10T10:36:08Z
status: passed
score: 5/5 must-haves verified
re_verification: false
---

# Phase 1: Guard Hardening Verification Report

**Phase Goal:** All guard hooks fail closed on errors, establishing the security convention before any new guards are created

**Verified:** 2026-02-10T10:36:08Z

**Status:** passed

**Re-verification:** No - initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Every *-guard.py.hbs hook blocks tool execution when JSON parsing fails (instead of allowing) | VERIFIED | All 3 guard hooks have `except json.JSONDecodeError:` with `block_response()` call (lines 97-99 in each file) |
| 2 | Every *-guard.py.hbs hook blocks tool execution when tool_name or tool_input fields are missing | VERIFIED | All 3 guard hooks validate `tool_name` (lines 105-106) and `tool_input is None` (lines 108-109) with `block_response()` calls |
| 3 | block_response() uses sys.exit(2) (documented blocking exit code) instead of sys.exit(1) | VERIFIED | All 3 guard hooks have `sys.exit(2)` on line 56 in block_response(). Zero instances of `sys.exit(1)` found in any guard hook |
| 4 | A hook-conventions.md.hbs template exists documenting guard (fail-closed) vs tracking (fail-open) convention | VERIFIED | File exists at `.claude/docs/hook-conventions.md.hbs` with guard, tracking, utility sections and exit code reference |
| 5 | The convention document is registered in fullstack-project.yaml with conditionExpression shouldGenerateAgentCli | VERIFIED | Entry at line 1052-1056 of fullstack-project.yaml with correct path, template name, and conditionExpression |

**Score:** 5/5 truths verified

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model-researcher-guard.py.hbs` | Hardened model researcher guard hook | VERIFIED | Exists (146 lines), contains `block_response`, fail-closed on parse errors, field validation, exit(2), convention docstring |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend-researcher-guard.py.hbs` | Hardened backend researcher guard hook | VERIFIED | Exists (146 lines), contains `block_response`, fail-closed on parse errors, field validation, exit(2), convention docstring |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend-researcher-guard.py.hbs` | Hardened frontend researcher guard hook | VERIFIED | Exists (146 lines), contains `block_response`, fail-closed on parse errors, field validation, exit(2), convention docstring |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/docs/hook-conventions.md.hbs` | Hook convention documentation template | VERIFIED | Exists (83 lines), contains "Guard Hooks" section with fail-closed convention, tracking hooks (fail-open), utility hooks, and exit code reference |
| `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` | Template registry with convention doc entry | VERIFIED | Contains `hook-conventions.md` entry with proper path, template name, and conditionExpression at lines 1052-1056 |

### Key Link Verification

| From | To | Via | Status | Details |
|------|----|----|--------|---------|
| model-researcher-guard.py.hbs | hook-conventions.md.hbs | docstring reference | WIRED | Line 15: "See .claude/docs/hook-conventions.md for details." |
| backend-researcher-guard.py.hbs | hook-conventions.md.hbs | docstring reference | WIRED | Line 15: "See .claude/docs/hook-conventions.md for details." |
| frontend-researcher-guard.py.hbs | hook-conventions.md.hbs | docstring reference | WIRED | Line 15: "See .claude/docs/hook-conventions.md for details." |
| fullstack-project.yaml | hook-conventions.md.hbs | template registration | WIRED | Lines 1052-1056: Entry with name `.claude/docs/hook-conventions.md`, templateName `hook-conventions.md.hbs`, conditionExpression `#shouldGenerateAgentCli()` |

### Requirements Coverage

| Requirement | Status | Blocking Issue |
|-------------|--------|----------------|
| GUARD-01: All `*-guard.py` hooks fail closed on JSON parse errors | SATISFIED | All 3 guard hooks call `block_response()` in `except json.JSONDecodeError` handler |
| GUARD-02: Input validation checks for required fields (`tool_name`, `tool_input`) before processing | SATISFIED | All 3 guard hooks validate both fields with `block_response()` if missing |
| GUARD-03: Convention documented: guard hooks fail closed, tracking hooks fail open | SATISFIED | Convention document exists, registered, and referenced by all guard hooks |

### Anti-Patterns Found

No anti-patterns found. All files are clean:

- No TODO/FIXME/XXX/HACK/PLACEHOLDER comments
- No sys.exit(1) calls in guard hooks (would be non-blocking)
- No empty implementations or stub patterns
- No allow_response() calls in error handlers

### Commit Verification

Both commits from SUMMARY.md verified in git log:

- `6236f33` - fix(01-01): harden guard hooks to fail closed on errors
- `6cd3597` - feat(01-01): add hook conventions document and register in template system

### Detailed Verification Evidence

#### Truth 1: Fail closed on JSON parse errors

All three guard hooks (model, backend, frontend) contain identical error handling:

```python
try:
    input_data = json.load(sys.stdin)
except json.JSONDecodeError:
    # GUARD CONVENTION: Fail closed on parse errors
    block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")
```

**Verified locations:**
- model-researcher-guard.py.hbs: lines 95-99
- backend-researcher-guard.py.hbs: lines 95-99
- frontend-researcher-guard.py.hbs: lines 95-99

#### Truth 2: Field validation before processing

All three guard hooks validate required fields:

```python
# GUARD-02: Validate required fields exist before processing
tool_name = input_data.get("tool_name")
tool_input = input_data.get("tool_input")

if not tool_name:
    block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

if tool_input is None:
    block_response("Guard hook received input without tool_input. Tool call blocked for safety.")
```

**Verified locations:**
- model-researcher-guard.py.hbs: lines 101-109
- backend-researcher-guard.py.hbs: lines 101-109
- frontend-researcher-guard.py.hbs: lines 101-109

#### Truth 3: Exit code 2 for blocking

All three guard hooks use correct blocking exit code in block_response():

```python
def block_response(reason: str, allowed_paths: str = None) -> None:
    # ... XML formatting ...
    print(xml, file=sys.stderr)
    sys.exit(2)
```

**Verified locations:**
- model-researcher-guard.py.hbs: line 56
- backend-researcher-guard.py.hbs: line 56
- frontend-researcher-guard.py.hbs: line 56

**Verified no sys.exit(1) calls:** grep found 0 matches across all guard hooks

#### Truth 4: Convention document exists

File exists at `judo-esm-fullstack-project-template-root/src/main/resources/.claude/docs/hook-conventions.md.hbs` with 83 lines covering:

- Guard Hooks (fail-closed) section with convention table
- Current guard hooks: model-researcher, backend-researcher, frontend-researcher
- Future guard hooks: model-designer, git-manager
- Tracking Hooks (fail-open) section
- Utility Hooks (fail-open, may modify) section
- Exit Code Reference: 0=success, 1=non-blocking error, 2=blocking error

#### Truth 5: Convention document registered in template system

Entry in fullstack-project.yaml (lines 1052-1056):

```yaml
  # JUDOSPEC - Hook Conventions Documentation (only when enableAgentCli=true)
  - name: .claude/docs/hook-conventions.md
    pathExpression: "'.claude/docs/hook-conventions.md'"
    templateName: .claude/docs/hook-conventions.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

### Phase Goal Assessment

**Goal:** "All guard hooks fail closed on errors, establishing the security convention before any new guards are created"

**Achievement:** VERIFIED

All three existing guard hooks have been hardened to fail closed on:
1. JSON parse errors (block instead of allow)
2. Missing required fields (tool_name and tool_input validation)
3. Using correct exit code (sys.exit(2) for blocking)

The security convention has been documented in hook-conventions.md.hbs covering:
- Guard hooks: fail-closed (block on all errors)
- Tracking hooks: fail-open (never block work)
- Utility hooks: fail-open (may modify input)
- Exit code protocol clearly specified

The convention document is registered in the template system and referenced by all guard hook docstrings, establishing the pattern for future guard hook development in Phase 2 and beyond.

---

_Verified: 2026-02-10T10:36:08Z_  
_Verifier: Claude (gsd-verifier)_
