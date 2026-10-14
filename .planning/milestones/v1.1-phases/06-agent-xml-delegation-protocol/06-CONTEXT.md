# Phase 6: Schema Foundation & Validation Hook - Context

**Gathered:** 2026-02-13
**Status:** Ready for planning

<domain>
## Phase Boundary

Infrastructure for schema-validated XML communication between agents and orchestrator commands. The validation hook is upgraded to per-agent schema awareness, all 14 agents get output field declarations and documentation, and the shared xml-rule.md becomes command-facing only. This phase builds the foundation — Phases 7-8 expand per-agent extension fields.

</domain>

<decisions>
## Implementation Decisions

### Schema registry approach
- No separate `agent-schemas.json.hbs` file — schema is NOT centralized
- Each agent's frontmatter declares its own expected output fields via `--output-fields` CLI argument passed to the SubagentStop hook
- Example: `command: python3 "...format-agent-decision.py" --output-fields "agent,status,artifacts,reason,gaps"`
- The hook is generic — it validates whatever fields it's told to expect, with no agent-specific logic

### Validation hook behavior
- `format-agent-decision.py` becomes a **pure validator** — no more XML generation
- Agents are fully responsible for producing their own XML output (instructions in each agent's `## Output Schema` section)
- Hook performs: XML parse check (well-formed?) + presence check (expected elements exist?)
- No type checking, enum validation, or internal structure validation — presence only
- Validation warnings go to **stdout as `<validation_warnings>` XML section** (orchestrator can programmatically see what was missing)
- Fail-open: malformed XML or missing fields trigger warnings but never block (exit 0)

### Documentation strategy — three layers
- **xml-rule.md.hbs** → Core fields only (agent, status, reason, artifacts, delegate_to, error_context). Loaded by commands only, NOT agents. Full protocol reference for orchestrator parsing.
- **Each command** (apply.md.hbs, research.md.hbs, etc.) → Documents what to do with extension fields from its own subagents. E.g., apply.md documents how to parse verifier's `<gaps>`, model-designer's `<build>`.
- **Each agent** .md.hbs → New `## Output Schema` section documenting what it produces. Agents only see their own output contract.
- Remove `@.claude/rules/xml-rule.md` references from all 7 agents that currently load it

### Transition rollout
- Phase 6 adds SubagentStop hook with `--output-fields` to ALL 14 agents (not incrementally)
- Phase 6 adds `## Output Schema` documentation section to ALL 14 agents (core fields for now, extensions added in Phases 7-8)
- Before switching hook to validate-only mode: verify that all 7 existing AGENT_ARTIFACTS agents already have correct XML output instructions in their templates — fix any that don't
- Agents without SubagentStop hooks today (model-designer, backend-developer, frontend-developer, git-manager, integration-testing, e2e-testing, deployment) get the hook added in Phase 6

### Claude's Discretion
- Exact `<validation_warnings>` XML format and content
- How the hook discovers/parses the agent's XML output from SubagentStop input
- Whether to rename `format-agent-decision.py` to reflect its new validate-only role
- Ordering and grouping within the `## Output Schema` sections

</decisions>

<specifics>
## Specific Ideas

- The `--output-fields` pattern mirrors how CLI tools take explicit flags — the hook doesn't need to "know" about agents, it just validates what it's told
- The three-layer documentation ensures each component (agent, command, rule) only sees what it needs — no token waste on irrelevant protocol details
- Existing per-agent design documents in `openspec/changes/xml-schema-additions/` provide the field definitions that Phases 7-8 will use when expanding `--output-fields` and `## Output Schema` sections

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 06-agent-xml-delegation-protocol*
*Context gathered: 2026-02-13*
