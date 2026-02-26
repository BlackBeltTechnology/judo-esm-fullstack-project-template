# Phase 8: Pipeline Agent Schemas - Context

**Gathered:** 2026-02-13
**Status:** Ready for planning

<domain>
## Phase Boundary

Every remaining pipeline agent (9 agents) produces self-describing XML with role-specific extension fields on top of the Phase 6 core fields (agent, status, artifacts, reason). This phase does NOT modify orchestrator commands or the auto-injection hook — those are Phase 9 concerns.

</domain>

<decisions>
## Implementation Decisions

### Phase 7 conventions inherited
- Status values: fixed enum `complete`, `error`, `blocked` across ALL agents
- File paths in XML: relative to project root
- Naming: collections plural (`<files_modified>`), multi-word snake_case (`task_id`), single values singular (`<status>`)
- `<task_id>` is numeric, matching tasks.md numbering
- `<files_modified>` uses `<file>` sub-elements with plain paths

### Developer agent output (backend-developer, frontend-developer)
- Both get `<task_id>` + `<files_modified>` — minimal, matches model-designer core pattern
- Backend-developer: just task_id + files_modified, no extra extension fields
- Frontend-developer: adds `<components_affected>` listing UI components touched, with change type per component: `<component change="modified|created">CustomerTable</component>`
- `<files_modified>` lists actual source files the agent edited in the generated project (not template .hbs files)

### Test agent output (integration-testing, e2e-testing)
- Both output `<test_results>` as summary counts: `<passed>N</passed><failed>N</failed><skipped>N</skipped>`
- `<failures>` is just a count: `<failures>2</failures>` — no individual test details in XML
- Detailed test errors written to artifact log files: `integration-test-results.log` and `e2e-test-results.log` (agent-specific names)
- Log file paths go in `<artifacts>` — orchestrator reads path from XML and passes it as `@path` in backpropagator's Task prompt
- E2E testing adds `<components_tested>` listing which components were exercised — closes the loop with frontend-developer's `<components_affected>` for coverage cross-referencing
- Integration testing adds `<services_tested>` listing backend services/endpoints exercised — mirrors E2E's component tracking for backend coverage

### Git-manager output
- `<commit>` is structured: `<hash>abc123</hash><branch>feature/foo</branch><message>feat: ...</message>` — full context since the orchestrator cannot look up git details itself

### Backpropagator output (change-backpropagator)
- `<verdict>pass|fail</verdict>` — explicit signal for the LLM orchestrator (pass = no fixes needed)
- `<task_count>N</task_count>` — explicit count since the LLM orchestrator can't reliably count XML list elements
- `<new_tasks>` contains structured fix tasks, each with:
  - `<description>` — what needs to be fixed
  - `<severity>critical|minor</severity>` — from verifier gap severity, used for priority ordering
  - `<agent>judo-backend-developer|judo-frontend-developer|judo-model-designer</agent>` — backpropagator routes to the right agent type (it knows codebase context)
  - `<source>` — which gap or test failure triggered this task (traceability)
- Fix task IDs continue original tasks.md numbering (if 5 original tasks, fixes start at 6) — single sequence

### Researcher output (backend-researcher, frontend-researcher, model-researcher)
- `<domain>` is name only: `<domain>backend</domain>` — orchestrator just tracks completion
- Research findings go to artifact files (research/backend.md, etc.) already auto-injected by context hook
- Artifact file paths reported in `<artifacts>` core field

### Proposal-writer output
- `<proposal>` is an artifact path reference: `<proposal>judospec/changes/<id>/proposal.md</proposal>` — useful for orchestrator status display even though hook handles injection

### Research-summarizer output
- `<domains_synthesized>` lists which domains were combined: `<domain>backend</domain><domain>frontend</domain><domain>model</domain>` — list only, no count field needed (short enough for LLM to parse)

### Orchestrator architecture (critical constraint)
- The orchestrator is an LLM (Claude) running as a command/skill — it can ONLY spawn agents via Task tool
- It CANNOT read files, write files, use git, or parse anything programmatically
- Every piece of info it needs must be EXPLICITLY stated in agent XML output — not derivable
- Orchestrator commands must NOT have `@path` references to change-specific files — that would inject them into the orchestrator's context window, which is terrible for context management
- Orchestrator commands only have `@` for common rules (like `@xml-rules.md`)
- When the orchestrator needs to pass files to a subagent, it reads the path from agent XML `<artifacts>` and includes it as `@path` in the Task prompt it constructs — the `@` is resolved when the subagent reads the prompt, not by the orchestrator

### Artifact path flow pattern
- Agent completes → returns `<artifacts>judospec/changes/foo/test-results.log</artifacts>`
- Orchestrator reads path as text from XML output
- Orchestrator constructs next agent prompt with `@judospec/changes/foo/test-results.log`
- Claude Code resolves the `@` reference, injecting file content into the subagent's context
- Auto-injection hook change (removing/refining it) deferred to Phase 9 when orchestrators are updated

### Claude's Discretion
- Exact XML element structure within `<test_results>` (as long as passed/failed/skipped counts are present)
- How `<services_tested>` and `<components_tested>` format individual entries
- Whether git-manager's `<commit>` needs additional sub-fields beyond hash/branch/message

</decisions>

<specifics>
## Specific Ideas

- ROADMAP success criteria for Phase 8 will need updating — it doesn't mention `<components_affected>` for frontend-developer, `<services_tested>` for integration-testing, `<components_tested>` for E2E testing, or the backpropagator's `<verdict>`, `<task_count>`, `<agent>`, and `<source>` fields
- The "errors to log file + path in artifacts" pattern mirrors Phase 7's model-designer build.log approach — consistent architecture across agents
- Backpropagator's `<verdict>` field is distinct from core `<status>` — status says whether the agent itself succeeded, verdict says whether the codebase passed verification

</specifics>

<deferred>
## Deferred Ideas

- Auto-injection hook modification (removing or refining CONTEXT_FILES list) — Phase 9 when orchestrators are updated to use agent XML `<artifacts>` for file routing
- Orchestrator command updates to consume structured XML fields — Phase 9
- Inline `@` references in orchestrator commands for always-needed files — Phase 9 (only for common rules, never change-specific files)

</deferred>

---

*Phase: 08-pipeline-agent-schemas*
*Context gathered: 2026-02-13*
