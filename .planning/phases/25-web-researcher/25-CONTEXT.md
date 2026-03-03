# Phase 25: Web Researcher - Context

**Gathered:** 2026-03-03
**Status:** Ready for planning

<domain>
## Phase Boundary

A new `judo-web-researcher` agent that fetches external documentation and search results for non-JUDO domains, integrated into the existing research pipeline. The research command auto-detects external topics, spawns parallel web researchers (one per topic), and the summarizer aggregates their findings into the unified research output.

</domain>

<decisions>
## Implementation Decisions

### Dispatch trigger
- Research command scans the proposal/description for non-JUDO-specific external references (library names, API docs, frameworks, external solutions)
- If external topics detected, research command asks the user to confirm/edit the topic list via AskUserQuestion before dispatching
- User can add, remove, or modify detected topics before research starts
- If no external topics detected, no web research prompt shown — silently skipped
- No `--web` flag needed — auto-detect + confirm is the only trigger mechanism
- No special case for new projects — they naturally have verbose descriptions with external topics

### Per-topic parallelism
- Research command spawns **one web researcher per confirmed topic**, all running in parallel alongside domain researchers
- Each web researcher receives its specific topic in the Task prompt — contexts do not mix across topics
- Research command generates the topic slug using `slugify()` from template_manager.py
- Research command passes the slug and output file path to each web researcher
- Topic + brief context (1-2 sentence summary of the change) passed in the Task prompt — no @file references

### Scaffolding via template_manager
- New `research-web.md.hbs` template with generic FILL markers (Summary, Sources, Key Findings)
- Template_manager receives the topic name and substitutes it into the template header (simple string substitution in scaffold())
- Output path: `{destination}/research/web/web-{topic-slug}.md`
- **Reuse existing files on re-research** — follow the same 3-mode pattern as domain researchers (replace/append/merge)
- Probe step checks for existing web research files before scaffolding
- New MANIFEST entry for `research` command with `domain: "web"` and `research/web/` prefix

### Research scope
- Focus: official library documentation pages and API references — not blogs, Stack Overflow, or general articles
- Search-first workflow: WebSearch to discover relevant pages, then WebFetch top results to extract content
- No hard limit on pages fetched per topic — agent uses judgment based on topic complexity
- Inaccessible/paywalled pages: skip and note the URL as inaccessible in output — no retry, no escalation

### Model tier
- Uses the `reasoning` tier from settings.json (matches model/backend/frontend researchers; default: opus)

### Output structure
- File sections: `# Web Research: {topic}`, `## Summary`, `## Sources`, `## Key Findings`
- Sources section: URLs with brief 1-2 sentence description of what was found (not full content)
- Key Findings: extracted knowledge organized by sub-topic
- If no useful results found: **skip file entirely** — return `status='blocked'` with reason in agent_result XML, don't write empty file
- `<agent_result>` XML: domain field = `web` (static, same for all web researcher instances)

### Summarizer integration
- Summarizer creates `## Web Research` section with `### {Topic Name}` subsections for each web topic file
- Per-topic subsections preserve topic boundaries in the unified research.md
- Summarizer only receives web files that were actually written (skipped topics not passed)

### Validator rules
- PostToolUse validator checks for 4 required sections: `# Web Research:`, `## Summary`, `## Sources`, `## Key Findings`
- Validation added to existing `researcher_validator.py.hbs` — matches on `research/web/` prefix
- Fail-open: validation warns but doesn't block (consistent with existing validator behavior)

### Claude's Discretion
- Exact auto-detection heuristics for identifying external topics in proposal text
- Exact WebSearch query formulation strategy
- How many WebFetch calls to make per topic (agent judgment)
- Exact wording of the topic confirmation AskUserQuestion prompt
- How template_manager passes topic name for substitution (function parameter vs environment variable)

</decisions>

<specifics>
## Specific Ideas

- One web researcher per topic keeps contexts clean — no mixing of React Query findings with Keycloak docs
- The slug generation should use the existing `slugify()` function in template_manager.py — already handles edge cases
- Guard blocks everything except WebSearch, WebFetch, Write, AskUserQuestion — defense in depth, not just frontmatter restriction
- The auto-detect should look for mentions of non-JUDO-specific external solutions, library names, framework references, API documentation needs

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `template_manager.py.hbs`: Already has `slugify()` function (line 201), MANIFEST pattern, scaffold/probe/validate modes — extend for web research
- `guard_common.py.hbs`: `block_response()`, `allow_response()`, `parse_hook_input()`, `validate_required_fields()` — web researcher guard imports these
- `researcher_validator.py.hbs`: VALIDATORS dict maps file path patterns to required sections — add `research/web/` entry
- `research-model.md.hbs` / `research-model-append.md.hbs`: Template pattern for scaffold files — create matching web templates
- `format_agent_decision.py`: SubagentStop hook with `--output-fields` — web researcher uses same pattern with fields: agent, status, artifacts, reason, domain

### Established Patterns
- Researcher agent frontmatter: `tools`, `model` (from tier), `permissionMode: dontAsk`, `hooks` (PreToolUse guard, PostToolUse validator, SubagentStop formatter)
- Guard pattern: `parse_hook_input()` → validate tool_name → allow/block based on tool type and constraints → `block_response()`/`allow_response()`
- Research command dispatches via Task tool in parallel, parses `<agent_result>` XML inline, tracks completion by domain
- fullstack-project.yaml registration: agent + guard + validator entries, all with `conditionExpression: "#shouldGenerateAgentCli()"`

### Integration Points
- `research.md.hbs`: Add judo-web-researcher to `allowed-tools: Task(...)` list; add auto-detection step + topic confirmation + parallel dispatch
- `template_manager.py.hbs`: Add web research entries to MANIFEST; extend scaffold() for topic name substitution
- `fullstack-project.yaml`: Register new agent template, guard hook, scaffold templates (research-web.md + research-web-append.md)
- `researcher_validator.py.hbs`: Add `research/web/` path pattern to VALIDATORS dict
- `judo-research-summarizer.md.hbs`: Update instructions to handle `research/web/` directory with per-topic subsections

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 25-web-researcher*
*Context gathered: 2026-03-03*
