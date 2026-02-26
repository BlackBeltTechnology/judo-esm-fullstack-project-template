# Phase 16: Cross-cutting reference fixes + traceability update - Context

**Gathered:** 2026-02-19
**Status:** Ready for planning

<domain>
## Phase Boundary

Fix 3 wiring bugs (script name mismatch, missing E2E guard, @-reference suffix), migrate all guard hooks to XML `<denial>` format, consolidate redundant scripts (scan_active_change.py into manage_registry.py, eliminate update_state.py), add formal requirement IDs for Phase 16 and Phase 17 work, update ROADMAP.md to reflect expanded scope, and add Phase 17 stub for bigger deferred items.

**Expanded from original scope** based on Phase 15 deferred ideas analysis. Phase 15 identified 4 deferred items; Phase 16 absorbs the smaller two (XML deny migration, script consolidation). The bigger two (registry/meta.json consolidation, supervision_level unification) become Phase 17.

</domain>

<decisions>
## Implementation Decisions

### Plan structure
- Multiple plans, not a single plan -- expanded scope requires logical grouping
- One commit per plan -- simple git history, no per-change commits within plans
- Plan split determined by planner based on dependencies and blast radius

### ROADMAP update
- Update Phase 16's Goal, Success Criteria, and Requirements in ROADMAP.md to reflect expanded scope
- Add Phase 17 stub in ROADMAP.md for the bigger Phase 15 deferred items (registry/meta.json consolidation, supervision_level unification)
- ROADMAP update happens as part of Phase 16 execution (not a separate pre-step)

### Wiring fixes (original scope)
- `research.md.hbs` line 185: change `add-spec.py` (hyphen) to `add_spec.py` (underscore)
- `judo-e2e-testing.md.hbs`: add `guard_model_query.py` as Bash PreToolUse hook after `guard_model_read.py`
- `resume.md.hbs` line 24: change `@.claude/rules/xml-rule.md.hbs` to `@.claude/rules/xml-rule.md` (remove `.hbs` suffix)

### XML deny migration (from Phase 15 deferred)
- Migrate ALL guard hooks from plain text `block_response()` to XML `<denial>` format
- Full consistency across the codebase -- every guard hook that blocks uses `<denial><status>blocked</status><reason>text</reason><delegate_to>user</delegate_to></denial>`
- `verify-retry-limit.py` is already migrated (Phase 15) -- use it as the reference implementation
- `guard_common.py` `block_response()` function may need updating to wrap messages in XML format, OR each guard hook wraps its own message before calling `block_response()`

### Script consolidation (from Phase 15 deferred)
- Merge `scan_active_change.py` functionality into `manage_registry.py` as a subcommand
- Eliminate `update_state.py` if confirmed redundant
- Update all callers (hooks, commands) to use the consolidated script paths
- Remove old script files and their `fullstack-project.yaml` registrations

### REQUIREMENTS.md structure
- Add NEW formal requirement IDs with functional prefixes: DENY-* (XML deny migration), CONSOL-* (script consolidation), FIX-* (wiring fixes)
- New sections placed after Permission Migration (chronological order within v1 Requirements)
- Phase 17 reserved IDs added now in combined "Registry & Protocol Consolidation" section with REG-* and SUP-* prefixes
- All new IDs appear in traceability table with their respective phase assignments

### Verification approach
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

</decisions>

<specifics>
## Specific Ideas

- Phase 15's RESEARCH.md (15-RESEARCH.md) has detailed analysis of the XML deny protocol, hook patterns, and registry architecture -- planner should reference it for the deny migration work
- `verify-retry-limit.py` is the reference implementation for XML deny format -- all other guard hooks should follow the same pattern
- The doctester skill generates into `~/webshop` -- this is the consumer project used for testing
- Phase 15 established the "zero inline Python" convention and hook denial protocol -- Phase 16's deny migration extends this protocol to all guard hooks

</specifics>

<deferred>
## Deferred Ideas

- **Phase 17: Registry consolidation + meta.json elimination** -- Move all meta.json data into registry.db, eliminate meta.json entirely, fix all consumers (register_change.py, inject-change-context.py, scan_active_change.py, verify-retry-limit.py, help.md.hbs) to use registry exclusively, remove state.md parsing everywhere
- **Phase 17: Supervision_level XML deny unification** -- Currently supervision_level uses if/else blocks in apply.md.hbs (levels 0-3). Should produce `<delegate_to>user</delegate_to>` signals through the XML protocol, making orchestrator handling generic
- **Phase 17: Consolidate remaining redundant scripts** -- Any scripts identified as redundant during Phase 16 audit but not safe to eliminate yet

</deferred>

---

*Phase: 16-cross-cutting-reference-fixes-traceability-update*
*Context gathered: 2026-02-19*
