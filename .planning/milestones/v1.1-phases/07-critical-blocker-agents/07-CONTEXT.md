# Phase 7: Critical Blocker Agents - Context

**Gathered:** 2026-02-13
**Status:** Ready for planning

<domain>
## Phase Boundary

Make judo-verifier and judo-model-designer produce structured XML output with role-specific extension fields. The verifier outputs gap details and grouped verification results so the orchestrator can programmatically determine pass/fail. The model-designer outputs task tracking data and affected models so the wave loop can track completion and detect finalize readiness. Both agents extend their Phase 6 core fields (agent, status, artifacts, reason) with role-specific fields.

</domain>

<decisions>
## Implementation Decisions

### Verifier XML shape
- `<verification_results>` grouped by category (must_haves, artifacts, key_links) — mirrors the plan's must_haves structure, not a flat list
- `<gaps>` contains detailed per-gap elements: `<gap><description>...</description><severity>critical|minor</severity><fix_hint>...</fix_hint></gap>`
- No explicit `<verdict>` field — orchestrator derives pass/fail from gap count (zero gaps = pass, any gaps = fail)
- Verifier continues producing verification.md as human-readable report; XML in `<agent_result>` is the machine-readable summary (both outputs, not either/or)
- Verifier owns build verification for ALL changes (model and non-model) — build results are a check category under `<verification_results>`, not a separate top-level field

### Model-designer XML shape
- `<build>` field REMOVED from model-designer — verifier handles build verification instead
- `<task_id>` is numeric, matching task numbering from tasks.md (e.g., `<task_id>3</task_id>`)
- `<files_modified>` lists full model paths the CLI operated on (e.g., `<file>model/Customer.model</file>`), even though the agent uses CLI not file editing
- `<affected_models>` includes change type per model: `<model><name>Customer</name><change>modified|created</change></model>`
- Finalize build errors go to a build.log artifact file, not inline in XML — fixer agent reads the log file for details
- Model-designer success/failure for finalize is captured in `<status>` (complete/error), build.log is in `<artifacts>`

### Field value conventions
- Status values are a **fixed enum across ALL agents**: `complete`, `error`, `blocked` — no agent-specific statuses
- File paths in XML fields are **relative to project root** (e.g., `model/Customer.model`, `judospec/changes/<id>/verification.md`)
- Gap severity is a fixed set: `critical` | `minor` — the backpropagator uses severity to prioritize fix tasks
- **Strict naming conventions**: collections are plural (`<gaps>`, `<files_modified>`), multi-word names are snake_case (`<affected_models>`, `<task_id>`), single values are singular (`<status>`, `<severity>`)

### Architecture clarification
- The orchestrator is purely a coordinator — it NEVER fixes or modifies anything itself, only delegates to subagents
- judo-model-designer uses CLI exclusively (never reads/edits .model files directly)
- judo-deployment is for manual build/deploy/troubleshoot operations, NOT used in the automated apply pipeline
- The apply pipeline's finalize sequence (Step 7) spawns judo-model-designer for: validate ESM → transform → validate derived → save → build

### Claude's Discretion
- Internal structure of `<verification_results>` category groupings (exact sub-element names)
- How fix_hint in gaps is worded (just needs to be actionable for the backpropagator)
- Whether model-designer includes CLI command log in reason or as separate field

</decisions>

<specifics>
## Specific Ideas

- ROADMAP success criteria #2 mentions `<build>` for model-designer — this needs updating to remove `<build>` (verifier owns it now)
- The verifier's build checking should work identically for model-change and non-model-change pipelines
- XML-01 and XML-02 requirements in REQUIREMENTS.md will need updating to match these decisions

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 07-critical-blocker-agents*
*Context gathered: 2026-02-13*
