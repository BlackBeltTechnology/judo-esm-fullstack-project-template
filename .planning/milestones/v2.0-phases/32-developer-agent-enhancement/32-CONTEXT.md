# Phase 32: Developer Agent Enhancement - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

Developer agents (model-designer, backend-developer, frontend-developer) can query their domain-specific blueprint implementation layers from the catalog cache for blueprints mentioned in their tasks. Best-practices are available as proactive discovery — agents list domain-scoped best-practices before implementation to inform their approach. Access is controlled via guard hooks that enforce domain and layer restrictions.
</domain>

<decisions>
## Implementation Decisions

### Task blueprint discovery
- Agent reads its own entry from tasks.md to find the `blueprints:` field (YAML list)
- Context_files.py already injects `@judospec/changes/{id}/tasks.md` in agent prompts — agent just reads it
- Agent parses YAML to extract blueprint IDs — same pattern as extracting `generator_ignore` field
- Task ID is passed in the prompt, agent finds matching entry in tasks.md
- No apply-command modification needed — existing context_files.py pattern sufficient

### Layer query pattern
- **Direct Bash (guarded)** — agents call `query-catalog.py` via Bash tool, guard whitelists specific patterns
- Follows Phase 31 proposal-writer pattern: guarded Bash access for catalog queries
- `query-catalog.py get <id> --layer <domain>` returns full layer file content to stdout — no separate Read needed
- Agent receives layer implementation directly in Bash output
- Guard enforces `--base-dir judospec/.blueprint-cache/` in all query-catalog.py calls

### Blueprint layer access (DEV-01, DEV-02, DEV-03)
- Model-designer: `get <id> --layer model` only
- Backend-developer: `get <id> --layer backend` only
- Frontend-developer: `get <id> --layer frontend` only
- Cross-layer access blocked by guard
- Missing layer: query-catalog.py returns error (exit 1), agent continues with remaining blueprints
- Missing cache: guard blocks with guidance message only if agent has blueprints to query (conditional blocking)

### Best-practice discovery (DEV-04)
- **Proactive discovery at task start** — agents list best-practices before implementation to inform approach
- Pattern matches Phase 30 searcher: list by score → match against context → select high-scoring → get content
- Match against task description + proposal context (description.md, proposal.md, tasks.md)
- No cap on number of best-practices — select all relevant above relevance threshold
- Agents become mini-searchers for best-practices in their domain

### Best-practice access pattern
- `query-catalog.py list --type best-practice --domain model/backend/frontend` to discover
- Match best-practice IDs against task context (entity names, patterns, keywords)
- `query-catalog.py get <bp-id>` to retrieve full content (no --layer flag for BPs)
- Best-practices are domain-sorted in catalog structure — list filtering scopes discovery
- get command allowed freely after list domain filtering (agent self-limits based on list results)

### Guard hook modifications
- Update existing guards: model_designer_guard.py, backend_developer_guard.py, frontend_developer_guard.py
- **Blueprint access (get command):**
  - Whitelist `query-catalog.py get <id> --layer <agent-domain>`
  - Block `list` for blueprints (searcher's job only)
  - Require `--base-dir judospec/.blueprint-cache/`
- **Best-practice access (list command):**
  - Whitelist `query-catalog.py list --type best-practice --domain <agent-domain>`
  - Enforce domain restriction: model-designer gets `--domain model` only, etc.
- **Best-practice access (get command):**
  - Whitelist `query-catalog.py get <bp-id>` (no domain enforcement — agent filtered by list)
  - Require `--base-dir judospec/.blueprint-cache/`
- Error handling: let query-catalog.py script handle validation and error messages (exit 1 with text)
- Conditional blocking: only block if agent has blueprints to query (checks blueprints field first)

### Documentation pattern
- Create `blueprint-rule.md` alongside existing rule files (task-protocol.md, xml-rule.md, templating-rule.md)
- Developer agent files @-reference the rule: `@.claude/rules/blueprint-rule.md`
- Rule documents: query-catalog.py usage, list/get patterns, layer access, workflow steps
- Consistent with existing shared rule pattern

### Agent file structure
- Each developer agent gets a new `## Blueprint Access` section
- Documents: reading tasks.md for blueprints, query-catalog.py commands, workflow order
- Section placed after existing domain-specific sections, before Output Schema

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py whitelisting
- Relevance threshold for best-practice matching (how "relevant" is relevant enough)
- How to structure blueprint-rule.md content (workflow steps, examples, reference)
- Order of operations: when to query blueprints vs best-practices during task execution
- Error message wording for missing cache or invalid blueprint IDs

</decisions>

<specifics>
## Specific Ideas

- "Check how it currently builds it's task's with TaskCreate in its agents.md! it could be an injected rule with @ inject" — led to using existing context_files.py pattern
- "Check how does the context_files.py.hbs works" — confirmed tasks.md is already injected via @refs
- "Agents can list best practices with catalog script just as blueprint with a flag! developers always list the best pratices and use them!" — proactive discovery pattern, not auto-detection
- "Separate rule that is inserted just like other rules" — blueprint-rule.md alongside task-protocol.md, xml-rule.md
- "Require base-dir flag" — ensures agents always query correct cache location

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `context_files.py.hbs`: Already injects @refs for developer agents (description.md, proposal.md, tasks.md, design.md) — no modification needed
- `model_designer_guard.py.hbs`, `backend_developer_guard.py.hbs`, `frontend_developer_guard.py.hbs`: Existing guards to extend with query-catalog.py whitelists
- `query-catalog.py` (in judo-blueprint, pulled to .blueprint-cache/): Supports `list` (with --type, --domain filters) and `get <id> --layer <domain>` commands
- `proposal_writer_guard.py.hbs` (Phase 31): Reference pattern for Bash whitelist with query-catalog.py `get` subcommand
- `blueprint_searcher_guard.py.hbs` (Phase 30): Reference pattern for catalog access control

### Established Patterns
- **Guard hook Bash whitelist:** judo-external-developer has 14-command whitelist, proposal-writer has `get` whitelist — similar pattern for developer agents
- **Agent file @rule references:** task-protocol.md, xml-rule.md, templating-rule.md are @-referenced in commands and agents — blueprint-rule.md follows this
- **Domain-specific access:** judo-external-developer gate rule, blueprint searcher layer filtering — layered access by design
- **Context injection via context_files.py:** All developer agents receive @refs, agent reads files to extract task-specific data

### Integration Points
- `judo-model-designer.md.hbs`, `judo-backend-developer.md.hbs`, `judo-frontend-developer.md.hbs`: Add `## Blueprint Access` section, @-reference blueprint-rule.md
- Guard hooks: Add query-catalog.py whitelist validation functions
- `fullstack-project.yaml`: Register blueprint-rule.md.hbs as new template (if not auto-scanned)
- Downstream (Phase 33): Verifier will need similar catalog access for detection queries

</code_context>

<deferred>
## Deferred Ideas

- **Shared common function for catalog access:** Considered DRY pattern (guard_common.py function for all agents) but decided to update each guard directly for clarity and maintainability
- **Separate blueprint_access_guard.py:** Considered centralized guard but chose to modify existing guards — keeps agent permissions co-located with agent configuration
- **Support both old and new BP structures:** Best-practices already domain-sorted, no layer restructure needed
- **Auto-detection of best-practices:** Decided on proactive discovery (list before implementation) rather than runtime pattern matching

</deferred>

---

*Phase: 32-developer-agent-enhancement*
*Context gathered: 2026-03-10*
