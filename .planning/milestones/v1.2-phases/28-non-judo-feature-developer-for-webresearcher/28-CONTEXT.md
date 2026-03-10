# Phase 28: Non-Judo Feature Developer for WebResearcher - Context

**Gathered:** 2026-03-05
**Status:** Ready for planning

<domain>
## Phase Boundary

A new `judo-external-developer` agent that implements non-JUDO features (external library integrations, web components, utility scripts, configuration) paired with the existing `judo-web-researcher`. The proposal-writer autonomously decides when to create external developer tasks based on web research findings. The agent integrates into the existing JUDOSPEC pipeline with its own guard, context injection, and file tracking.

</domain>

<decisions>
## Implementation Decisions

### Dispatch mechanism
- Proposal-writer autonomously creates tasks with `agent: judo-external-developer` in tasks.md YAML
- Gate: proposal-writer only creates external developer tasks when `research/web/*.md` files exist for the change
- Apply command already reads `agent:` field — no changes needed to apply command for dispatch
- No user confirmation at dispatch time — proposal-writer decides based on web research existence
- Backpropagator handles external developer gaps same as other agents (add to gap-type-to-agent mapping)
- Verifier does file-existence + content check only for external developer tasks (no non-JUDO builds)
- Full dependency support — external developer tasks can depend on JUDO agent tasks and vice versa
- Unbounded task count — same as other agents, no artificial limit

### SDD alternative suggestion
- SDD alternative appears as subtext on the web domain option during research command's domain multiSelect
- Description: "For non-JUDO features. Alternative: use /opsx or /gsd tools for spec-driven development."
- Suggestion only at research time — by proposal time, user committed to JUDOSPEC pipeline
- No duplicate suggestion in proposal.md or apply command

### Proposal-writer integration
- Inline section added to judo-proposal-writer.md.hbs documenting `judo-external-developer` as a valid agent
- Gate rule: "Only assign agent: judo-external-developer when research/web/ files exist for this change"
- Proposal-writer writes detailed task descriptions with entity names, field types, relationships extracted from model research — external developer never needs to query the model itself
- Proposal-writer infers external developer need from web research files (no metadata signal from research command)

### Agent tools & guard scope
- Tools: `Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion` (same tool set as backend/frontend developers)
- No WebFetch, WebSearch — web access is the researcher's domain, not the developer's
- No judo-cli.jar, no ./judo.sh, no mvn — all JUDO infrastructure blocked
- No .model file access — agent doesn't need model queries; all JUDO context arrives via research.md and task descriptions
- Bash whitelist: ls, cat, grep, find, head, tail, wc, python3, node, npm, npx, echo, stat, file, diff
- Bash blocklist: judo-cli.jar, ./judo.sh, mvn, java -jar (anything JUDO-specific)
- Write scope: blocks .model file writes only; can write everywhere else

### Guard architecture
- New dedicated `external_developer_guard.py.hbs` with Bash whitelist + JUDO blocklist + .model write protection
- `guard_model_read.py` attached as PreToolUse for defense-in-depth .model blocking
- No `guard_model_query.py` — dedicated guard already blocks judo-cli.jar
- No mermaid inject/strip/whole_model hooks — external developer doesn't work with JUDO model visualization

### Context injection
- AGENT_CONTEXT entry with directory suffix convention:
  - `description.md`, `proposal.md`, `tasks.md`, `design.md`, `research.md`, `research/web/`
- `research/web/` uses directory suffix convention — context_files.py globs *.md in that directory at runtime
- Includes `research.md` (unified summary) for full context of how external work relates to JUDO components
- Does NOT include domain-specific research files (research/model.md, etc.) — research.md summary is sufficient
- context_files.py extended: entries ending with `/` treated as directories, globbed for *.md files

### Agent identity
- Name: `judo-external-developer`
- Model tier: sonnet (implementation tier, same as backend/frontend developers)
- No JUDO-specific skills or docs — gets JUDO context through research.md summary
- Core competency: general external implementation (web integrations, external library usage, frontend components, utility scripts, configuration)
- Explicit limitations in agent docs: "You do NOT: query JUDO models, run builds, modify .model files, or use judo-cli.jar"
- No formal task types — reads task description from tasks.md and implements accordingly
- Same `<agent_result>` XML output schema as other developers: agent, status, artifacts, reason, task_id, files_modified
- PostToolUse track_files.py for file tracking in registry
- permissionMode: dontAsk (same as all pipeline agents)

### Claude's Discretion
- Exact Bash whitelist tuning (additional commands beyond the core set if needed)
- Agent doc wording for core competency and constraints sections
- How proposal-writer phrases external developer task descriptions (level of JUDO context detail)
- Exact subtext wording for SDD alternative in research domain selection

</decisions>

<specifics>
## Specific Ideas

- The pipeline's research -> proposal flow already extracts all JUDO model knowledge, so the external developer never needs model access. Proposal-writer writes detailed task descriptions with entity names, fields, relationships
- The existing `agent:` field in tasks.md eliminates the need for any new dispatch mechanism — apply already routes tasks by agent name
- Directory suffix convention in context_files.py (`research/web/`) elegantly handles dynamic web research file names without hardcoding slugs
- SDD alternative suggestion should be helpful but not pushy — subtext on the web domain option during research, not a blocking prompt

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `guard_common.py.hbs`: `block_response()`, `allow_response()`, `parse_hook_input()`, `validate_required_fields()`, `check_model_file_access()`, `reject_shell_metacharacters()` — external developer guard imports these
- `context_files.py.hbs`: AGENT_CONTEXT mapping + `get_existing_files()` — extend for directory suffix convention and add `judo-external-developer` entry
- `track_files.py`: PostToolUse hook for registry file tracking — reuse as-is
- `format_agent_decision.py`: SubagentStop hook with `--output-fields` — same pattern with fields: agent, status, artifacts, reason, task_id, files_modified
- `judo-backend-developer.md.hbs`: Template for agent frontmatter structure, task context pattern, output schema — use as reference for external developer agent
- `backend_developer_guard.py.hbs`: Reference for Bash whitelist guard pattern — external developer guard follows same structure but with different whitelist/blocklist
- `judo-proposal-writer.md.hbs`: Agent roster section needs extension with judo-external-developer + gate rule
- `judo-change-backpropagator.md.hbs`: Gap-type-to-agent mapping needs judo-external-developer added

### Established Patterns
- Agent frontmatter: tools, model, permissionMode, hooks (PreToolUse guards, PostToolUse validators/tracking, SubagentStop formatter)
- Guard pattern: parse_hook_input() -> validate tool_name -> allow/block based on constraints -> block_response()/allow_response()
- Apply dispatches agents by reading `agent:` field from tasks.md YAML — no special routing needed
- Backpropagator maps gap types to agents for fix task creation
- Proposal-writer writes tasks.md with `agent:` field specifying which agent handles each task

### Integration Points
- `judo-external-developer.md.hbs`: New agent file in `.claude/agents/`
- `external_developer_guard.py.hbs`: New guard in `.claude/hooks/judospec/guards/`
- `context_files.py.hbs`: Add `judo-external-developer` AGENT_CONTEXT entry + directory suffix glob logic
- `judo-proposal-writer.md.hbs`: Add judo-external-developer to known agents + gate rule
- `judo-change-backpropagator.md.hbs`: Add judo-external-developer to gap-type-to-agent mapping
- `fullstack-project.yaml`: Register new agent template + guard hook
- `research.md.hbs`: Add SDD alternative subtext to web domain option description in domain multiSelect

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 28-non-judo-feature-developer-for-webresearcher*
*Context gathered: 2026-03-05*
