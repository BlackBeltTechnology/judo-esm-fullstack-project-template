# Phase 23: Build Delegation - Context

**Gathered:** 2026-03-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Enforce that build execution (`./judo.sh build`) is exclusively owned by judo-verifier. Developer agents (backend, frontend, integration-testing, E2E) never run full builds, and the apply orchestrator documents and enforces this boundary. Guards are the enforcement mechanism; agent docs and orchestrator instructions are the documentation layer.

</domain>

<decisions>
## Implementation Decisions

### E2E build preflight
- Verifier builds before E2E tests run; E2E agent only starts the backend and runs tests
- E2E agent template: remove `./judo.sh build` from the Build & Start Protocol, keep `./judo.sh start` + test execution
- E2E guard (`e2e_testing_guard.py`): block `./judo.sh build` (matching backend/integration-testing guards), keep allowing `./judo.sh start/stop`
- Apply orchestrator (Step 5b): dispatch verifier to build before dispatching E2E for start + test
- Boundary: **build ownership** belongs to verifier, **runtime lifecycle** (start/stop) belongs to E2E

### Apply orchestrator build policy
- Add a `## Build Delegation` section to `apply.md.hbs` (not per-dispatch injection)
- Section covers: policy (only verifier builds), enforcement matrix (which guards block/allow what), verifier exemption documentation
- This single section satisfies both BUILD-01 ("apply explicitly instructs") and BUILD-03 ("exemption documented in apply command")
- Do NOT add build restriction text to individual agent dispatch prompts — guards enforce, docs explain

### Guard exemption documentation
- Verifier guard already works correctly — allows `./judo.sh build` with log redirect enforcement, blocks `-i` without user approval
- The new `## Build Delegation` section in apply command includes a guard matrix table showing: verifier = ALLOWED (with log redirect), backend = BLOCKED, frontend = BLOCKED (except `-f`), integration-testing = BLOCKED, E2E = BLOCKED
- No changes needed to verifier_guard.py itself

### Developer agent doc cleanup
- Fix E2E agent template only — add `⚠️ CRITICAL` build constraints block matching the pattern used by other developer agents
- Backend, frontend, and integration-testing agent templates are already correct and need no changes
- No shared rule file — the existing per-agent CRITICAL blocks are sufficient for 4 agents

### Claude's Discretion
- Exact wording of the `## Build Delegation` section in apply command
- Whether to use a markdown table or bullet list for the guard matrix
- Exact wording of E2E's new CRITICAL block (should follow existing pattern from other agents)
- How to restructure E2E's Build & Start Protocol section after removing the build step

</decisions>

<specifics>
## Specific Ideas

- The Build & Start Protocol in E2E becomes a "Start & Test Protocol" — verifier handles the build, E2E handles start + test
- Apply Step 5b should dispatch verifier for build first, wait for completion, then dispatch E2E for start + test — sequential, not parallel
- The guard matrix in apply command should reference actual guard file names so developers can find the enforcement code

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `guard_common.py.hbs`: Shared utilities (block_response, allow_response, is_judo_sh_build) used by all guards — E2E guard update can reuse `is_judo_sh_build()` pattern from `backend_developer_guard.py`
- `backend_developer_guard.py.hbs` lines 58-66: `is_judo_sh_build()` function — exact same function can be copied to E2E guard for blocking logic
- Existing `⚠️ CRITICAL` pattern in backend/frontend/integration-testing agents — E2E should follow same structure

### Established Patterns
- Guard blocking pattern: `is_judo_sh_build(command)` → `block_response(f"./judo.sh build is not allowed for {AGENT_NAME}. {BUILD_GUIDANCE}")` — used by backend_developer_guard.py (line 91-92) and integration_testing_guard.py (line 105-106)
- Frontend guard has an exception pattern: `is_frontend_only_build()` check before blocking — E2E does NOT need a similar exception (no partial builds)
- Apply command policy sections: serial enforcement rule (lines 398-406) is a good template for the build delegation section format

### Integration Points
- `apply.md.hbs` Step 5b (lines 518-577): E2E auto-detection and dispatch — needs modification to insert verifier build step before E2E dispatch
- `apply.md.hbs` Step 6 (line 595): "The verifier owns the build protocol" — already correct, build delegation section reinforces this
- `e2e_testing_guard.py.hbs` `validate_build_logging()` function (lines 41-51): currently enforces logging for E2E builds — will be replaced with full block
- `judo-e2e-testing.md.hbs` Build & Start Protocol (lines 199-217): will be restructured to Start & Test Protocol

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 23-build-delegation*
*Context gathered: 2026-03-03*
