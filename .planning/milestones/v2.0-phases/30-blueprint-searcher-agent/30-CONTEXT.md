# Phase 30: Blueprint Searcher Agent - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

A new `judo-blueprint-searcher` agent exists, is dispatched by the proposal command before proposal-writer runs, and returns relevant blueprint selections via structured XML. The searcher reads catalog descriptions and scores from BLUEPRINT.md frontmatter (never implementation layers), pattern-matches against the change's research artifacts, and returns selected blueprint names + descriptions + relevance scores for the proposal command to pass verbatim to proposal-writer.

</domain>

<decisions>
## Implementation Decisions

### Proposal command dispatch flow
- Searcher runs **after research validation, before scaffold** (Step 2 → new Step 3a: searcher → Step 3b: detect mode → Step 3c: scaffold → Step 4: proposal-writer)
- **Create mode only** — the searcher does not run in revise mode. Revisions reuse the original searcher output
- Proposal command adds `Task(judo-blueprint-searcher)` to its `allowed-tools:` list alongside `Task(judo-proposal-writer)`
- Missing blueprint cache (`judospec/.blueprint-cache/`): **warn user** ("Blueprint cache not found. Run `judo.sh generate-root` to populate. Proceeding without blueprint context."), then skip searcher and proceed normally
- Searcher failure (timeout, error, blocked): **retry once**, then proceed without blueprints. Proposal command does not fail

### Agent configuration
- **Task subagent** dispatched via `Task(judo-blueprint-searcher)` — not a Bash script call
- Registered in `resolve_tier.py` AGENT_TIERS at **reasoning tier** (same as proposal-writer, researchers, verifier)
- **Tools:** Bash, Read, Grep (no Write, no WebSearch/WebFetch)
- **Output:** XML only via SubagentStop — no file writes. Uses `format_agent_decision.py --output-fields "agent,status,reason,blueprints"`
- No PostToolUse validator needed (no Write output)

### Three-pass search strategy
- **Pass 1 (title + score):** Call `query-catalog.py list` via Bash. Output is sorted by score descending. Match blueprint titles against entity names, patterns, and keywords from research artifacts. Confident matches selected immediately
- **Pass 2 (ambiguous Read):** For title matches that are ambiguous or uncertain, Read the `BLUEPRINT.md` file directly to get the full description from frontmatter. Confirm or reject based on description content
- **Pass 3 (fallback Grep):** Grep across all `BLUEPRINT.md` files in `.blueprint-cache/model-blueprints/` for patterns/keywords from the research. Catches blueprints whose titles don't obviously match but whose descriptions are relevant
- **Score ordering:** Always process highest-scored catalog entries first. Higher catalog score = more important blueprint

### Searcher input
- Receives **all research artifacts** as context: research.md, research/model.md, research/backend.md, research/frontend.md (via `@` references in the Task prompt, using `context_files.py`)
- Reads **model blueprints only** (not best-practices). Best-practices are handled by developer agents directly in Phase 32 (DEV-04)
- Catalog access via `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list`
- BLUEPRINT.md files accessed via Read tool for ambiguous matches

### Guard hook (fail-closed)
- New `blueprint_searcher_guard.py` PreToolUse hook
- **Bash whitelist:** Only allows `query-catalog.py` with `list` subcommand. Blocks `get` (which fetches implementation layers)
- **Read path guard:** Allows Read of (1) `BLUEPRINT.md` files in `.blueprint-cache/model-blueprints/` and (2) research artifacts in `judospec/changes/`. Blocks Read of `model.md`, `backend.md`, `frontend.md` layer files in `.blueprint-cache/`
- **Grep guard:** Allows Grep only targeting `.blueprint-cache/` with `BLUEPRINT.md` glob pattern. Blocks grepping layer files
- Follows existing guard pattern: `sys.exit(2)` to block with stderr feedback, `sys.exit(0)` to allow

### Relevance filtering
- **No cap** on number of results — the searcher returns all matches. Proposal-writer decides what to use
- **Combined score:** catalog_score x relevance_score (as per SEARCH-04: "scores by relevance x catalog score")
- **Zero matches:** Return `<blueprints/>` (empty element). Proposal command detects empty and skips injecting blueprint context. Proposal-writer runs exactly as today
- Unified result list — no match-source tracking (don't distinguish which pass found each blueprint)

### Searcher-to-writer handoff
- Proposal command parses the searcher's `<agent_result>` XML, extracts the `<blueprints>` block
- **Injects XML verbatim** into the proposal-writer's Task prompt alongside existing research `@` references
- Blueprint selections **grouped by match confidence** in XML: `<high_confidence>` and `<medium_confidence>` sections
- Proposal-writer agent instructions update **deferred to Phase 31** — Phase 30 focuses on searcher + dispatch only

### XML output schema
- `<blueprints>` element inside `<agent_result>` with confidence grouping:
  ```xml
  <blueprints>
    <high_confidence>
      <blueprint name="entity-address-containment" score="0.92">
        <description>Blueprint for entity with contained address relation</description>
      </blueprint>
    </high_confidence>
    <medium_confidence>
      <blueprint name="status-enum-pattern" score="0.65">
        <description>Blueprint for status tracking via enum attribute</description>
      </blueprint>
    </medium_confidence>
  </blueprints>
  ```

### Prerequisites (external dependency)
- `query-catalog.py` `list` command must sort output by score descending. If not already implemented, a judo-blueprint repo change is needed before this phase can execute

### Claude's Discretion
- Exact guard hook implementation details (regex patterns, path normalization)
- How to construct the searcher's Task prompt (which research artifacts to prioritize)
- Grep keyword extraction strategy (how to derive search terms from research artifacts)
- Error message wording for missing cache and searcher failures
- Whether to log searcher results for debugging (proposal command console output)

</decisions>

<specifics>
## Specific Ideas

- "Match on titles + score and read the BLUEPRINT only when matches! Ambiguous match should also read BLUEPRINT if agent is not sure!" — two-pass strategy with Read confirmation for uncertain matches
- "Add a last phase that can mass Grep in BLUEPRINT.md files to search patterns and when matches consider reading them" — third-pass fallback grep for comprehensive coverage
- "Update query-catalog to sort by score!" — upstream judo-blueprint change needed for score-descending list output
- "Always query top scores first and consider higher scores better" — score drives the processing order throughout all three passes

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `resolve_tier.py.hbs`: AGENT_TIERS dict where `judo-blueprint-searcher` must be registered at `reasoning` tier
- `format_agent_decision.py`: Generic XML validator with `--output-fields` CLI — reused for SubagentStop validation
- `proposal.md.hbs`: Proposal command orchestrator where searcher dispatch step will be inserted
- `context_files.py`: Provides `@` references for injecting research artifacts into Task prompts
- `command_file_guard.py`: Existing command-level file guard pattern used by proposal command

### Established Patterns
- **Agent file structure:** name, description, tools, model, color, permissionMode, skills, hooks (PreToolUse guard + PostToolUse validator + SubagentStop decision formatter)
- **Guard hook pattern:** Python script reading JSON from stdin, `sys.exit(0)` to allow, `sys.exit(2)` to block with stderr feedback
- **Bash whitelist guard:** judo-external-developer has a 14-command whitelist + JUDO blocklist — similar pattern for searcher
- **SubagentStop XML:** All agents use `format_agent_decision.py --output-fields "field1,field2,..."` for XML validation
- **Orchestrator sandbox:** Commands delegate via Task, never read/write directly. Proposal command already follows this

### Integration Points
- `proposal.md.hbs` Step 2→3: New searcher dispatch step inserted between research validation and mode detection
- `resolve_tier.py.hbs` AGENT_TIERS: Add `"judo-blueprint-searcher": "reasoning"` entry
- `fullstack-project.yaml`: Register new agent `.hbs` template and guard hook `.hbs` template
- `template_manager.py` MANIFEST: May need update if searcher has managed output files (unlikely since XML-only output)

</code_context>

<deferred>
## Deferred Ideas

- **Best-practice searching in this agent:** User decided model blueprints only for Phase 30. Best-practices handled by developer agents auto-querying in Phase 32 (DEV-04)
- **Searcher in revise mode:** Currently create-mode only. Could revisit if blueprint catalog changes significantly between proposal iterations
- **File-based audit trail:** Searcher output is ephemeral XML only. Could write to `blueprint-selections.md` for traceability but adds file lifecycle overhead
- **Match-source tracking in XML:** Distinguishing which pass (title/read/grep) found each blueprint — not needed by any downstream consumer currently

</deferred>

---

*Phase: 30-blueprint-searcher-agent*
*Context gathered: 2026-03-10*
