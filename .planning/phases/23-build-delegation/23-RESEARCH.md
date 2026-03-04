# Phase 23: Build Delegation - Research

**Researched:** 2026-03-03
**Domain:** Agent orchestration -- build ownership enforcement via guard hooks and documentation
**Confidence:** HIGH

## Summary

Phase 23 enforces that `./judo.sh build` is exclusively owned by judo-verifier. The changes span four files: (1) the E2E testing guard needs a build-blocking function added, (2) the E2E agent template needs its "Build & Start Protocol" restructured into a "Start & Test Protocol" with a CRITICAL build constraints block, (3) the apply orchestrator command needs a new "Build Delegation" section documenting the policy and guard matrix, and (4) the apply Step 5b needs modification to dispatch verifier for build before E2E for start+test.

All three developer agent guards (backend, frontend, integration-testing) already block `./judo.sh build` correctly. The verifier guard already allows builds with log redirect enforcement. No changes needed to any of those four files. The E2E guard is the only guard that needs modification -- it currently has a `validate_build_logging()` function that enforces log redirects for builds but does not block them outright.

**Primary recommendation:** This is a documentation-and-guard-alignment phase. Copy the `is_judo_sh_build()` pattern from `backend_developer_guard.py` into `e2e_testing_guard.py`, replace `validate_build_logging()` with a full block, add a CRITICAL block to the E2E agent template matching the existing pattern, add a Build Delegation section to `apply.md.hbs`, and update Step 5b sequencing.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- E2E build preflight: Verifier builds before E2E tests run; E2E agent only starts the backend and runs tests
- E2E agent template: remove `./judo.sh build` from the Build & Start Protocol, keep `./judo.sh start` + test execution
- E2E guard (`e2e_testing_guard.py`): block `./judo.sh build` (matching backend/integration-testing guards), keep allowing `./judo.sh start/stop`
- Apply orchestrator (Step 5b): dispatch verifier to build before dispatching E2E for start + test
- Boundary: **build ownership** belongs to verifier, **runtime lifecycle** (start/stop) belongs to E2E
- Add a `## Build Delegation` section to `apply.md.hbs` (not per-dispatch injection)
- Section covers: policy (only verifier builds), enforcement matrix (which guards block/allow what), verifier exemption documentation
- This single section satisfies both BUILD-01 and BUILD-03
- Do NOT add build restriction text to individual agent dispatch prompts
- Verifier guard already works correctly -- no changes needed to `verifier_guard.py`
- The new Build Delegation section in apply command includes a guard matrix table
- Fix E2E agent template only -- backend, frontend, and integration-testing agent templates are already correct
- No shared rule file -- per-agent CRITICAL blocks are sufficient

### Claude's Discretion
- Exact wording of the `## Build Delegation` section in apply command
- Whether to use a markdown table or bullet list for the guard matrix
- Exact wording of E2E's new CRITICAL block (should follow existing pattern from other agents)
- How to restructure E2E's Build & Start Protocol section after removing the build step

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| BUILD-01 | Apply orchestrator explicitly instructs developer agents that they cannot build -- only judo-verifier runs `./judo.sh build` | New `## Build Delegation` section in `apply.md.hbs` with policy statement and guard matrix |
| BUILD-02 | Developer agent documentation removes or clarifies any language implying agents can or should build | E2E agent template restructured from "Build & Start Protocol" to "Start & Test Protocol" with CRITICAL block; backend/frontend/integration-testing already correct |
| BUILD-03 | Verifier guard exemption is confirmed and documented in the apply command | Guard matrix table in the Build Delegation section documents verifier = ALLOWED with log redirect |
</phase_requirements>

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 | system | Guard hook scripts | All guards are Python 3 scripts using `guard_common.py` shared utilities |
| Handlebars (.hbs) | Maven template engine | Template files | All agent/guard/command templates are `.hbs` files processed by Maven code generation |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `guard_common.py` | project-internal | Shared guard utilities | `block_response()`, `allow_response()`, `is_judo_sh_build()` pattern, `parse_hook_input()`, `validate_required_fields()` |

### Alternatives Considered
None -- this phase modifies existing templates only. No new libraries or dependencies.

## Architecture Patterns

### Recommended Project Structure

No new files. All changes are modifications to existing template files:

```
judo-esm-fullstack-project-template-root/src/main/resources/.claude/
├── commands/judospec/apply.md.hbs              # Add ## Build Delegation section, update Step 5b
├── agents/judo-e2e-testing.md.hbs              # Restructure Build & Start Protocol, add CRITICAL block
└── hooks/judospec/guards/e2e_testing_guard.py.hbs  # Replace validate_build_logging with full block
```

### Pattern 1: Guard Build-Blocking Pattern (Copy from backend_developer_guard.py)

**What:** The `is_judo_sh_build()` function and associated blocking logic used by backend and integration-testing guards.
**When to use:** When a guard needs to block `./judo.sh build` commands entirely.
**Source:** `backend_developer_guard.py.hbs` lines 50-66, 91-92

```python
# Constants (at module level)
JUDO_SH_BUILD_SUBCOMMANDS = ("build", "reckless")

BUILD_GUIDANCE = (
    "Full project builds are restricted to judo-verifier. "
    "The verifier builds before E2E tests — use ./judo.sh start to run the backend."
)

def is_judo_sh_build(command):
    """Check if command is ./judo.sh build or ./judo.sh reckless."""
    parts = command.split()
    for i, part in enumerate(parts):
        if part.endswith("judo.sh") or part == "judo.sh":
            if i + 1 < len(parts) and parts[i + 1].lstrip("-") in JUDO_SH_BUILD_SUBCOMMANDS:
                return True
            return False
    return False

# In validate_bash_command():
if is_judo_sh_build(command):
    block_response(f"./judo.sh build is not allowed for {AGENT_NAME}. {BUILD_GUIDANCE}")
```

### Pattern 2: CRITICAL Build Constraints Block in Agent Docs

**What:** A fenced code block with warning emoji that developer agents include in their documentation.
**When to use:** In every developer agent template to document build restrictions.
**Source:** `judo-backend-developer.md.hbs` lines 150-158, `judo-integration-testing.md.hbs` lines 99-106

Backend pattern:
```markdown
## Critical Build Constraints

\```
WARNING CRITICAL:
- Do NOT run ./judo.sh build -- full project builds are restricted to judo-verifier
- Module-level builds are allowed: mvn clean install -pl application/app (hot deploy)
- Failed builds corrupt checksums -- recover via judo-verifier
- Hot deploy only works when Karaf is running
\```
```

Integration-testing pattern:
```markdown
## Critical Build Constraints

\```
WARNING CRITICAL:
- Do NOT run ./judo.sh build -- full project builds are restricted to judo-verifier
- Tests require full build first -- ensure judo-verifier has built the project
- Use mvn test or mvn test -Dtest=... for running individual test classes
\```
```

### Pattern 3: Apply Orchestrator Policy Section

**What:** A standalone section in the apply command that documents an enforcement policy.
**When to use:** When documenting rules that span multiple agents.
**Source:** `apply.md.hbs` lines 398-406 (Serial Enforcement Rule)

The serial enforcement rule is inline within Step 5. The Build Delegation section should be a standalone section (per user decision), positioned prominently so all dispatched agents see it.

### Anti-Patterns to Avoid
- **Do NOT add build restriction text to individual agent dispatch prompts** -- guards enforce, docs explain (user decision)
- **Do NOT modify verifier_guard.py** -- it already works correctly
- **Do NOT modify backend/frontend/integration-testing agent templates** -- they already have correct CRITICAL blocks
- **Do NOT create a shared rule file** -- per-agent CRITICAL blocks are sufficient for 4 agents

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Build command detection | New regex or string parsing | Copy `is_judo_sh_build()` from `backend_developer_guard.py` | Already battle-tested, handles `./judo.sh`, `judo.sh`, and `-` prefix stripping |
| Build blocking response | Custom error messages | `block_response()` from `guard_common.py` | Produces XML denial format that orchestrator knows how to handle |
| Root mvn install detection | New parser | Copy `is_root_mvn_build()` from `backend_developer_guard.py` | Handles path prefixes and `-pl` flag detection |

**Key insight:** The E2E guard should replicate the exact same blocking functions used by backend and integration-testing guards. The `guard_common.py` module provides the low-level utilities; the `is_judo_sh_build()` function is duplicated per-guard (not in common) because each guard has slightly different build policies (frontend allows `-f`, verifier allows with logging, E2E should fully block).

## Common Pitfalls

### Pitfall 1: Leaving validate_build_logging() as a code path
**What goes wrong:** If `validate_build_logging()` remains in the E2E guard alongside the new `is_judo_sh_build()` block, builds could be blocked twice with confusing error messages, or the logging check could fire before the block check depending on code order.
**Why it happens:** The existing function enforces log redirect requirements for E2E builds. Since E2E should no longer build at all, this function becomes dead code.
**How to avoid:** Remove `validate_build_logging()` entirely and replace with `is_judo_sh_build()` + `block_response()`. Also remove the `validate_build_logging(command)` call from `validate_bash_command()`.
**Warning signs:** Two build-related functions in the same guard, or error messages mentioning "redirect output" for a command that should be blocked outright.

### Pitfall 2: Forgetting to block ./judo.sh reckless in E2E guard
**What goes wrong:** `./judo.sh reckless` is an alternative build command that bypasses checksums. If not blocked, E2E could still trigger full builds.
**Why it happens:** The `JUDO_SH_BUILD_SUBCOMMANDS` tuple includes both "build" and "reckless", but someone might only think about "build".
**How to avoid:** Use the same `JUDO_SH_BUILD_SUBCOMMANDS = ("build", "reckless")` constant as backend/integration-testing guards.
**Warning signs:** `is_judo_sh_build()` only checks for "build" literal.

### Pitfall 3: Not blocking root-level mvn install in E2E guard
**What goes wrong:** `mvn install` at the project root is equivalent to a full build. The backend and integration-testing guards block this, but the current E2E guard does not.
**Why it happens:** E2E guard was originally designed to allow builds (with logging), so root mvn wasn't considered.
**How to avoid:** Also add `is_root_mvn_build()` check and block, matching the backend/integration-testing pattern.
**Warning signs:** E2E agent running `mvn install` at project root, triggering a full rebuild.

### Pitfall 4: Breaking ./judo.sh start/stop in E2E guard
**What goes wrong:** Overly broad build blocking could inadvertently block `./judo.sh start` or `./judo.sh stop` commands.
**Why it happens:** The `is_judo_sh_build()` function only matches when the subcommand is "build" or "reckless", so start/stop are safe. But a naive implementation might block all `./judo.sh` commands.
**How to avoid:** Use the existing `is_judo_sh_build()` function which specifically checks the subcommand. The function returns `False` for `./judo.sh start`, `./judo.sh stop`, `./judo.sh status`, etc.
**Warning signs:** E2E agent unable to start/stop the backend.

### Pitfall 5: Apply Step 5b not sequencing build before E2E
**What goes wrong:** If the apply command dispatches E2E without first having the verifier build, E2E will start against stale or non-existent builds.
**Why it happens:** Current Step 5b says "The agent owns its own preflight (build/start)" -- this needs to change to "verifier builds first, then E2E starts + tests."
**How to avoid:** Update Step 5b to explicitly dispatch verifier for build, wait for completion, then dispatch E2E for start + test. This is sequential, not parallel.
**Warning signs:** E2E agent reporting build failures or "backend not running" errors.

## Code Examples

### E2E Guard: Replace validate_build_logging with full block

Current code to REMOVE (lines 41-51 of `e2e_testing_guard.py.hbs`):
```python
def validate_build_logging(command):
    """Enforce that ./judo.sh build output is redirected to e2e-build-<task-id>.log via &>."""
    if "./judo.sh" not in command or "build" not in command:
        return
    if "&>" not in command:
        block_response(...)
```

New code to ADD (matching backend_developer_guard.py pattern):
```python
# Module-level constants
JUDO_SH_BUILD_SUBCOMMANDS = ("build", "reckless")

BUILD_GUIDANCE = (
    "Full project builds are restricted to judo-verifier. "
    "The verifier builds before E2E tests -- use ./judo.sh start to run the backend."
)

def is_judo_sh_build(command):
    """Check if command is ./judo.sh build or ./judo.sh reckless."""
    parts = command.split()
    for i, part in enumerate(parts):
        if part.endswith("judo.sh") or part == "judo.sh":
            if i + 1 < len(parts) and parts[i + 1].lstrip("-") in JUDO_SH_BUILD_SUBCOMMANDS:
                return True
            return False
    return False

def is_root_mvn_build(command):
    """Check if command is a root-level mvn install (no -pl flag)."""
    parts = command.split()
    if not parts or parts[0].rsplit("/", 1)[-1] != "mvn":
        return False
    if "-pl" in parts:
        return False
    return "install" in parts
```

Updated `validate_bash_command` (replacing `validate_build_logging(command)` call):
```python
def validate_bash_command(command):
    """Validate Bash commands for e2e-testing."""
    if not command:
        return
    reject_shell_metacharacters(command, AGENT_NAME)
    check_bash_model_access(command)

    # Block full project builds
    if is_judo_sh_build(command):
        block_response(f"./judo.sh build is not allowed for {AGENT_NAME}. {BUILD_GUIDANCE}")
    if is_root_mvn_build(command):
        block_response(
            f"Root-level mvn install (without -pl) is not allowed for {AGENT_NAME}. {BUILD_GUIDANCE}"
        )

    # All other Bash allowed (./judo.sh start/stop, npx playwright, pnpm, mvn test, etc.)
    allow_response()
```

### E2E Agent Template: CRITICAL Block (follow integration-testing pattern)

```markdown
## Critical Build Constraints

\```
WARNING CRITICAL:
- Do NOT run ./judo.sh build -- full project builds are restricted to judo-verifier
- The verifier builds before E2E tests -- you only start the backend and run tests
- Use ./judo.sh start to start the backend, then run Playwright tests
\```
```

### E2E Agent Template: Start & Test Protocol (replacing Build & Start Protocol)

```markdown
## Start & Test Protocol

Before running E2E tests, the backend must be built (by judo-verifier) and running.

1. **Start the backend:**
   \```bash
   ./judo.sh start 2>&1 | tail -5
   \```
2. If start fails, report as `<status>error</status>` with the failure reason -- do not attempt to run tests against a non-running backend.
```

### Apply Command: Build Delegation Section

```markdown
## Build Delegation

Build execution (`./judo.sh build`) is exclusively owned by **judo-verifier**. Developer agents never run full builds. Guard hooks enforce this boundary; this section documents it.

**Policy:** Only judo-verifier may execute `./judo.sh build`. All other agents are blocked by their respective guard hooks.

**Guard Enforcement Matrix:**

| Agent | `./judo.sh build` | `./judo.sh build -f` | `./judo.sh start/stop` | Guard File |
|-------|-------------------|----------------------|------------------------|------------|
| judo-verifier | ALLOWED (log redirect required) | ALLOWED | ALLOWED | `verifier_guard.py` |
| judo-backend-developer | BLOCKED | BLOCKED | ALLOWED | `backend_developer_guard.py` |
| judo-frontend-developer | BLOCKED | ALLOWED (frontend-only) | ALLOWED | `frontend_developer_guard.py` |
| judo-integration-testing | BLOCKED | BLOCKED | ALLOWED | `integration_testing_guard.py` |
| judo-e2e-testing | BLOCKED | BLOCKED | ALLOWED | `e2e_testing_guard.py` |

**Verifier Exemption:** The verifier guard (`verifier_guard.py`) allows `./judo.sh build` with mandatory output redirection to `build-<task-id>.log` via `&>`. The `-i` flag (checksum override) requires explicit user approval via flag file workflow.

**Orchestrator Responsibility:** When E2E tests are needed (Step 5b), dispatch judo-verifier to build first, wait for completion, then dispatch judo-e2e-testing for start + test.
```

### Apply Step 5b: Updated E2E Dispatch with Build Preflight

The key change to Step 5b point 4 is replacing:
> Dispatch `judo-e2e-testing` via Task. The agent owns its own preflight (build/start) -- do not run build or start here.

With a two-step sequence:
1. Dispatch judo-verifier to build (if not already built in Step 6 verification)
2. Wait for verifier completion
3. Then dispatch judo-e2e-testing for start + test

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| E2E agent builds and starts | E2E agent only starts and tests | Phase 23 (this phase) | Cleaner build ownership, prevents duplicate builds |
| Build logging enforcement for E2E | Full build block for E2E | Phase 23 (this phase) | E2E guard aligns with backend/integration-testing guards |
| No explicit build policy in apply command | Build Delegation section documents policy | Phase 23 (this phase) | All agents and orchestrator aligned on build ownership |

**Context:** The E2E guard's `validate_build_logging()` was a transitional design -- it allowed builds but enforced log capture. The other developer guards (backend, integration-testing) went further and blocked builds entirely. This phase brings E2E into alignment.

## Open Questions

1. **Should the E2E guard's docstring be updated?**
   - What we know: The current docstring says "Allows ./judo.sh build/start/stop, npx playwright, pnpm, mvn test" and "Enforces ./judo.sh build output must be redirected to e2e-build-<task-id>.log via &>"
   - What's unclear: Whether the planner should include this as an explicit task or leave it implicit
   - Recommendation: Include docstring update in the guard modification task -- it should say "Blocks ./judo.sh build (same as backend/integration-testing), allows ./judo.sh start/stop"

2. **Should the E2E Prerequisites section also be updated?**
   - What we know: Lines 219-226 of `judo-e2e-testing.md.hbs` say "Build the project: `./judo.sh build` (see Build & Start Protocol above)"
   - What's unclear: This is a separate section from Build & Start Protocol
   - Recommendation: Yes, update Prerequisites to say "Backend must be built (by judo-verifier) and running: `./judo.sh start`" -- remove the build instruction

3. **Where to position the Build Delegation section in apply.md.hbs?**
   - What we know: It should be prominent enough that all context sees it
   - What's unclear: Before or after Step 1? Between the usage section and orchestrator instructions?
   - Recommendation: Place it immediately after the "## Orchestrator Instructions" heading and before "### Handling Hook Denials" -- this ensures it's in the orchestrator's instruction context for all dispatch decisions

## File Change Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `e2e_testing_guard.py.hbs` | Modify | Remove `validate_build_logging()`, add `is_judo_sh_build()` + `is_root_mvn_build()` + build block constants, update `validate_bash_command()` |
| `judo-e2e-testing.md.hbs` | Modify | Rename "Build & Start Protocol" to "Start & Test Protocol", remove build step, add CRITICAL build constraints block, update Prerequisites section |
| `apply.md.hbs` | Modify | Add `## Build Delegation` section with policy + guard matrix + verifier exemption, update Step 5b to dispatch verifier build before E2E |

**Files confirmed as needing NO changes:**
- `verifier_guard.py.hbs` -- already allows builds with log redirect + checksum approval
- `backend_developer_guard.py.hbs` -- already blocks builds
- `frontend_developer_guard.py.hbs` -- already blocks non-`-f` builds
- `integration_testing_guard.py.hbs` -- already blocks builds
- `judo-backend-developer.md.hbs` -- already has correct CRITICAL block
- `judo-frontend-developer.md.hbs` -- already has correct CRITICAL block
- `judo-integration-testing.md.hbs` -- already has correct CRITICAL block
- `guard_common.py.hbs` -- no changes needed (utilities already sufficient)

## Sources

### Primary (HIGH confidence)
- Direct file reads of all guard hooks, agent templates, and apply command template in the project repository
- `backend_developer_guard.py.hbs` -- reference implementation for `is_judo_sh_build()` pattern
- `integration_testing_guard.py.hbs` -- reference implementation for build blocking + root mvn check
- `frontend_developer_guard.py.hbs` -- reference for `-f` exception pattern (E2E does NOT need this)
- `verifier_guard.py.hbs` -- confirmed verifier exemption (allows build with log redirect)
- `guard_common.py.hbs` -- confirmed shared utilities (block_response, allow_response, etc.)
- `judo-backend-developer.md.hbs` -- reference for CRITICAL build constraints block
- `judo-integration-testing.md.hbs` -- reference for CRITICAL build constraints block
- `judo-e2e-testing.md.hbs` -- current state requiring modification
- `apply.md.hbs` -- current orchestrator command, Step 5b and serial enforcement rule patterns

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all files read directly, patterns verified in source
- Architecture: HIGH -- changes are modifications to existing files following established patterns
- Pitfalls: HIGH -- all pitfalls derived from direct code analysis of current guard implementations

**Research date:** 2026-03-03
**Valid until:** No expiration (project-internal patterns, not external dependencies)
