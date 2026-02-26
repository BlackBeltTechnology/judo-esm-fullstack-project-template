# Phase 9: Orchestrator Schema Awareness & E2E Integration - Context

**Gathered:** 2026-02-13
**Status:** Ready for planning

<domain>
## Phase Boundary

Orchestrator commands (apply, research, proposal) consume structured XML fields from agents instead of pattern-matching text. E2E testing is wired into the apply pipeline as a new task type. Commands parse agent output using inline action-oriented references, and E2E tests run as a final wave with backend build pre-flight.

</domain>

<decisions>
## Implementation Decisions

### E2E pipeline lifecycle
- E2E tests run as a **final wave** in the apply pipeline — after implementation waves, but can run alongside integration tests if both are ready
- **Backend build pre-flight** required before E2E dispatch — verify the backend builds and starts successfully (integration test pass NOT required)
- E2E failures **create fix tasks** via backpropagator — same loop as integration test failures, not a hard quality gate
- E2E tasks are **auto-detected** by the orchestrator when frontend changes are detected — proposal-writer does not need to explicitly include them

### Schema reference strategy
- Orchestrator commands use **inline action-oriented field references** — each dispatch step says what to parse and what to do with it (e.g., "parse `<gaps>` from verifier, pass to backpropagator")
- **Agents already know their contract** — dispatch prompts do NOT include expected output fields, agents use their own ## Output Schema
- research.md.hbs uses `<domain>` for **completion tracking only** — counts which researchers have reported, no content extraction
- proposal.md.hbs uses `<proposal>` to **display summary to user** — extract and show a clean overview of what's proposed

### Agent output presentation
- All agents show **key-field summaries** after completion (e.g., "backend-developer completed T-03, modified 2 files: Foo.java, Bar.java")
- Verifier output: **brief gap summary + reference to full verification report** — not overly detailed inline, but enough to understand pass/fail
- Backpropagator output: **verdict + task count** (e.g., "FAIL — 3 fix tasks created") — no task detail listing
- **Cumulative wave progress tracking** — show wave number, total task progress, per-wave file counts (e.g., "Wave 3 of 4 — 8/12 tasks complete")

### Cross-command consistency
- **xml-rule.md defines the general XML consumption protocol** — loaded by all commands, consistent approach
- **Each command owns the specifics** — per-agent field usage instructions are inline in each command's own workflow, NOT in xml-rule.md
- Instructions are **inline at each dispatch step** — "Step 6: dispatch backend-developer → parse `<task_id>`, `<files_modified>` → update wave tracker"
- NOT grouped in a reference section — each step is self-contained with its agent output handling

### Claude's Discretion
- Whether xml-rule.md needs a brief "Adding agents to commands" guide note for extensibility
- Exact cumulative progress display format
- How auto-detection of frontend changes works (heuristic for deciding E2E is needed)

</decisions>

<specifics>
## Specific Ideas

- "Each command MUST have the details about what to do with each XML schema for its own workflow" — this is the most important thing
- Consistent pattern across commands via xml-rule.md protocol, but per-command workflow-specific instructions are what matter
- Verifier presentation: reference to the report for the user to read, plus brief gap summary

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 09-orchestrator-schema-awareness-e2e-integration*
*Context gathered: 2026-02-13*
