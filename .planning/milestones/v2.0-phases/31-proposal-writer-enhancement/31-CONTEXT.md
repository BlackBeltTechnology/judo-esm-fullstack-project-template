# Phase 31: Proposal-Writer Enhancement - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

Modify the proposal-writer agent to receive blueprint searcher XML output and wire blueprint identifiers (names only) into the appropriate agent task descriptions in tasks.md. Extend the searcher's XML schema to include `<domains>` per blueprint. The proposal-writer gains Bash access (guarded) to call `query-catalog.py get` for implementation layer details of matched blueprints, enabling informed task wiring decisions.

Best-practice identifiers are NOT part of this phase — they are handled entirely by developer agents auto-detecting at runtime (Phase 32 DEV-04). PROP-02 is deferred.

</domain>

<decisions>
## Implementation Decisions

### Task YAML format
- Add an optional `blueprints:` list field to task entries in tasks.md
- Field contains blueprint IDs as plain strings: `blueprints: ["entity-address-containment", "status-enum-pattern"]`
- Single flat list — no distinction between blueprint types
- Field is optional — only present when a task has matching blueprints. Tasks without blueprint references remain unchanged (backward compatible)
- Proposal-writer validator (PostToolUse hook) updated to accept `blueprints` as optional list field; validates each entry is a non-empty string

### Blueprint-to-task mapping
- Blueprints are **multi-domain** — each can have model, backend, and/or frontend layers in any combination
- Proposal-writer creates one task per domain per matching blueprint, assigned to the domain's agent (judo-model-designer, judo-backend-developer, judo-frontend-developer)
- Strategy is "annotate existing + new if needed": if research already yields a task for that entity/domain, add the blueprint ID to that task; if no existing task covers the blueprint's domain, create a new task
- When two blueprints apply to the same entity in the same domain, merge them into one task with multiple entries in the `blueprints:` field
- Domain grouping order: process model blueprints first, then backend, then frontend (aligns with task execution order)
- Empty searcher XML (`<blueprints/>`) — skip blueprint wiring entirely, produce tasks.md exactly as today

### Searcher XML extension (Phase 31 scope)
- Extend the Phase 30 searcher's XML output to include `<domains>` per blueprint entry
- Domain data comes from the `Layers` column of `query-catalog.py list` output (already exists)
- Example: `<domains>model,backend,frontend</domains>` inside each `<blueprint>` element
- Searcher continues to search model blueprints only (no best-practice searching) — this only adds domain metadata to existing matches

### Proposal-writer catalog access (PROP-03 relaxed)
- Proposal-writer CAN call `query-catalog.py get <id> --layer <domain>` for blueprints listed in the searcher XML
- Proposal-writer CAN Read `BLUEPRINT.md` files for blueprints listed in the searcher XML
- Proposal-writer CANNOT call `query-catalog.py list` — independent searching is the searcher's job
- Guard hook (`proposal_writer_guard.py`) updated: whitelist `query-catalog.py` with `get` subcommand only, block `list`
- Proposal-writer gains Bash as a tool (guarded) to execute query-catalog.py commands
- Implementation layer content is used internally for wiring decisions only — not surfaced in task descriptions

### Blueprint wiring workflow
- Per-blueprint sequential: for each matched blueprint, query all its layers via `get`, then write/annotate tasks, then move to next blueprint
- Instructions for the full workflow live in the agent file (`judo-proposal-writer.md.hbs`) as a new `## Blueprint Wiring` section
- Proposal command just injects the searcher XML data in the Task prompt (no wiring instructions in prompt)

### Proposal.md blueprint section
- proposal.md gets a `## Relevant Blueprints` section listing only the blueprints that were actually wired into tasks (not all searcher matches)
- Lists blueprint names with descriptions (from searcher XML) for human review

### Revise mode
- Skip blueprints entirely in revise mode — no searcher XML injected
- Blueprint references in existing tasks.md are preserved as-is
- Phase 30 already decided: searcher only runs in create mode

### Prompt injection
- Searcher XML placed in the proposal-writer's Task prompt after research `@` references, before instructions
- No explicit wiring instructions in the prompt — agent file `## Blueprint Wiring` section covers the workflow
- No new tool changes needed at the proposal command level (Phase 30 already adds Task(judo-blueprint-searcher))

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py `get` whitelisting
- How to structure the `## Blueprint Wiring` section in the agent file (workflow steps, examples)
- How to annotate the `## Relevant Blueprints` section in proposal.md (table vs list format)
- Error handling when query-catalog.py `get` fails for a matched blueprint ID

</decisions>

<specifics>
## Specific Ideas

- "The query_catalog lists [domains]! There is no need to infer it from BLUEPRINT.md" — domain data comes directly from the Layers column of `query-catalog.py list`
- "Proposal writer can use query_catalog get to get implementation details so it can decide what and how to wire!" — relaxing PROP-03 gives the proposal-writer informed decision-making
- "Don't add list! It should have a direct workflow: use get to get the details and read the BLUEPRINT.md for the listed changes only, it should never search for new blueprints with list!" — strict separation: searcher searches, proposal-writer consumes
- "Query blueprint -> write tasks from queries -> next blueprint" — per-blueprint sequential workflow, not batch-then-write
- "Why would it need to query other layers? There is nothing there!" — Layers column reflects actual file existence; no need for guard-based layer restriction

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `judo-proposal-writer.md.hbs`: Agent file that needs new `## Blueprint Wiring` section and Bash tool addition
- `proposal.md.hbs`: Proposal command orchestrator — Step 4 Task prompt needs searcher XML injection (after research @refs)
- `proposal_writer_guard.py.hbs`: Guard hook that needs Bash whitelist for `query-catalog.py get` (block `list`)
- `proposal_writer_validator.py.hbs`: PostToolUse validator that needs `blueprints` field acceptance in tasks.md YAML
- `query-catalog.py` (in `.blueprint-cache/`): Already supports `list` (with Layers column) and `get <id> --layer <domain>`
- `format_agent_decision.py`: Existing XML validator for SubagentStop — proposal-writer already uses this

### Established Patterns
- Guard hook Bash whitelist: `judo-external-developer` has a 14-command whitelist + blocklist — similar pattern for proposal-writer's `query-catalog.py get` whitelist
- Agent tools list: Adding Bash to proposal-writer follows the same pattern as other agents with guarded Bash access
- YAML task schema: Currently `id`, `subject`, `agent`, `blockedBy`, optionally `generator_ignore` — `blueprints` field follows the same optional-field pattern
- Searcher XML schema: `<blueprints>` with `<high_confidence>` / `<medium_confidence>` grouping — `<domains>` element added inside each `<blueprint>`

### Integration Points
- `judo-blueprint-searcher.md.hbs` (Phase 30): Agent XML output needs `<domains>` element per blueprint — Phase 31 modifies this
- `proposal.md.hbs` Step 4: Task prompt injection point for searcher XML (after context_files.py @refs)
- `fullstack-project.yaml`: No new template files needed — only modifications to existing templates
- Downstream (Phase 32): Developer agents will read the `blueprints:` field from tasks.md to know which IDs to query

</code_context>

<deferred>
## Deferred Ideas

- **PROP-02 (best-practice wiring in tasks):** Deferred to Phase 32 (DEV-04). Best-practices are handled entirely by developer agents auto-detecting and querying at runtime. Not in tasks.md.
- **Searcher best-practice searching:** Phase 30 decided searcher reads model blueprints only. Not extended in Phase 31.
- **Searcher XML caching for revise mode:** Could store searcher output to a file for reuse on `/judospec:proposal` revise. Decided to skip blueprints in revise mode instead — simpler lifecycle.
- **Score-based processing order:** User chose domain grouping over score ordering. Could revisit if relevance scoring becomes more important.
- **All-searcher-matches in proposal.md:** Only wired blueprints appear in proposal.md's Relevant Blueprints section. Full match transparency deferred.

</deferred>

---

*Phase: 31-proposal-writer-enhancement*
*Context gathered: 2026-03-10*
