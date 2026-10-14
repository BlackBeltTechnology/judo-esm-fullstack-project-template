# Phase 35: Restrict Agent Blueprint File Access - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

Lock down `.blueprint-cache/` Read/Grep/Glob access across ALL agents so the layered access model is enforced end-to-end — not just via Bash guards. Add `describe` and `search` commands to `query-catalog.py` (upstream judo-blueprint repo) so no agent needs direct file access to blueprint content. Every guard gets shared blocking + parameterized catalog whitelisting via `guard_common.py`.

</domain>

<decisions>
## Implementation Decisions

### Zero direct file access model
- **No agent** may Read, Grep, or Glob files under `.blueprint-cache/` — no exceptions
- ALL blueprint content access goes through `query-catalog.py` exclusively (via Bash tool)
- This replaces the previous model where searcher could Read BLUEPRINT.md directly and developers could theoretically Read any layer file
- Enforcement: shared function in `guard_common.py` called by every guard

### New query-catalog.py commands (upstream judo-blueprint changes)
- **`describe <id>`** — returns BLUEPRINT.md frontmatter and description for one blueprint (replaces searcher's direct BLUEPRINT.md Read)
- **`search <pattern>`** — greps across all BLUEPRINT.md files for keywords, returns matching blueprint IDs + relevant snippets (replaces searcher's direct Grep across BLUEPRINT.md files)
- Both commands respect `--base-dir <path>` parameter (consistent with existing `list` and `get`)
- Phase 35 includes these upstream changes in the judo-blueprint repo

### Per-agent access tiers (query-catalog.py subcommands)

| Agent | Subcommands Allowed | Layer Restriction | Best-Practice Access |
|---|---|---|---|
| judo-blueprint-searcher | `list`, `describe`, `search` | N/A (no `get`) | No |
| judo-model-designer | `get` | `--layer model` only | `list --type best-practice --domain model` + `get` |
| judo-backend-developer | `get` | `--layer backend` only | `list --type best-practice --domain backend` + `get` |
| judo-frontend-developer | `get` | `--layer frontend` only | `list --type best-practice --domain frontend` + `get` |
| judo-external-developer | `get` | `--layer backend` + `--layer frontend` | `list --type best-practice --domain backend/frontend` + `get` |
| judo-verifier | `get` | Any layer | No |
| judo-proposal-writer | `get` | Any layer (unrestricted) | No |
| judo-model-researcher | None (empty whitelist) | N/A | No |
| judo-backend-researcher | None (empty whitelist) | N/A | No |
| judo-frontend-researcher | None (empty whitelist) | N/A | No |
| judo-research-summarizer | None (empty whitelist) | N/A | No |
| judo-change-backpropagator | None (empty whitelist) | N/A | No |
| judo-integration-testing | None (empty whitelist) | N/A | No |
| judo-e2e-testing | None (empty whitelist) | N/A | No |
| judo-archiver | None (already locked) | N/A | No |
| judo-summarizer | None (already locked) | N/A | No |
| judo-git-manager | N/A (no Read/Bash) | N/A | No |
| judo-web-researcher | N/A (no Read/Bash) | N/A | No |

### Guard implementation: shared functions in guard_common.py
- **`check_blueprint_cache_access(tool, input)`** — blocks Read, Grep, and Glob of any path containing `.blueprint-cache/`. Called by every guard. Returns block response for matching paths, None otherwise
- **`check_catalog_bash_access(command, allowed_subcommands, allowed_layers)`** — parameterized validation for `query-catalog.py` Bash commands. Each guard calls with its policy:
  - Searcher: `allowed_subcommands=['list','describe','search'], allowed_layers=[]`
  - Model-designer: `allowed_subcommands=['get','list'], allowed_layers=['model']`
  - Backend-developer: `allowed_subcommands=['get','list'], allowed_layers=['backend']`
  - Frontend-developer: `allowed_subcommands=['get','list'], allowed_layers=['frontend']`
  - External-developer: `allowed_subcommands=['get','list'], allowed_layers=['backend','frontend']`
  - Verifier: `allowed_subcommands=['get'], allowed_layers=['model','backend','frontend']`
  - Proposal-writer: `allowed_subcommands=['get'], allowed_layers=['model','backend','frontend']`
  - Zero-access agents: `allowed_subcommands=[], allowed_layers=[]` (blocks everything)
- Zero-access agents call with empty whitelist — uniform pattern, every guard uses the same function

### Searcher agent changes
- **Remove Grep tool** — replaced by `query-catalog.py search` command
- **Keep Read tool** — for research artifacts in `judospec/changes/` (not `.blueprint-cache/`)
- Guard blocks Read/Grep/Glob of `.blueprint-cache/`, allows Read of `judospec/changes/` paths
- Searcher's 3-pass strategy becomes:
  - Pass 1: `query-catalog.py list` (unchanged)
  - Pass 2: `query-catalog.py describe <id>` (replaces direct BLUEPRINT.md Read)
  - Pass 3: `query-catalog.py search <pattern>` (replaces direct Grep across BLUEPRINT.md files)

### External developer blueprint integration
- Gets **backend + frontend** catalog access (no model layer — model-designer handles that)
- Full blueprint integration: `blueprint-rule.md` reference, `ensure_blueprint_cache.py` call
- Guard updated: block Read/Grep/Glob of `.blueprint-cache/`, whitelist `get --layer backend/frontend`, whitelist `list --type best-practice --domain backend/frontend`
- Proposal-writer can wire blueprint IDs into external-dev tasks (same as other developer agents)

### Proposal-writer access
- Keeps `get` whitelist (all layers, unrestricted) — needs implementation details to write good task descriptions
- `get` only — no `describe`, no `search` (those are searcher's job)
- No `blueprint-rule.md` reference — proposal command handles `ensure_blueprint_cache.py` at Step 3a before dispatching searcher
- If proposal-writer doesn't have `blueprint-rule.md`, don't add ensure as instruction

### Backpropagator access
- Zero blueprint access — only reads verification.md (in `judospec/changes/`) to parse Blueprint column text
- Writes fix task instructions referencing `query-catalog.py` commands as text strings, never executes them

### Claude's Discretion
- Exact regex patterns in shared guard functions for path matching and command validation
- Error messages when blocked (wording, detail level)
- How `query-catalog.py search` formats output (matching IDs + context snippets)
- How `query-catalog.py describe` formats output (full frontmatter vs description only)
- Whether archiver and summarizer guards need the shared function call (they're already locked down via Read path restriction)
- Order of guard checks (blueprint cache check before or after existing checks)

</decisions>

<specifics>
## Specific Ideas

- "Maybe NO-ONE should read the blueprints and there should be a command for all of these in query-catalog.py so that is easily handled and we can grep with that as well in BLUEPRINT.md files so they don't read it. That is 100% better" — zero direct file access model, all through query-catalog.py
- "Not just researcher agents — no agents should read those that does not have authority to read BLUEPRINT.md or other files in .blueprint-cache!" — expanded scope from researchers to all agents
- "I changed my mind, that should have backend+frontend catalog access!" — external developer gets backend+frontend tier
- "Maybe they need get to detail the tasks and determine tasks based on the details" — proposal-writer keeps unrestricted get for task creation
- "Does both has blueprint rule? if yes then that has it, if not then leave it empty and don't add as instruction" — no ensure instruction for agents without blueprint-rule.md

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `guard_common.py.hbs`: Shared guard utilities (`block_response`, `allow_response`) — extend with `check_blueprint_cache_access()` and `check_catalog_bash_access()`
- `blueprint_searcher_guard.py.hbs`: Current reference for BLUEPRINT.md-only Read + list-only Bash — will be simplified to use shared functions
- `model_designer_guard.py.hbs`, `backend_developer_guard.py.hbs`, `frontend_developer_guard.py.hbs`: Already have `validate_catalog_command()` — replace with shared parameterized function
- `verifier_guard.py.hbs`: Already has query-catalog.py Bash whitelist — replace with shared function
- `proposal_writer_guard.py.hbs`: Already has `get` whitelist — replace with shared function
- `external_developer_guard.py.hbs`: Has python3 whitelist but no catalog-specific validation — add shared function call

### Established Patterns
- **Guard hook Bash whitelist:** 6 guards already validate `query-catalog.py` commands — consolidation into shared function follows DRY
- **Fail-closed guards:** `sys.exit(2)` to block with stderr feedback, `sys.exit(0)` to allow — shared functions follow same pattern
- **guard_common.py shared utilities:** `block_response()` and `allow_response()` already used across all guards — new functions fit naturally

### Integration Points
- `guard_common.py.hbs`: Add 2 new shared functions
- 13+ guard hooks: Replace per-guard catalog validation with shared function calls
- `judo-blueprint-searcher.md.hbs`: Remove Grep from tools, update 3-pass strategy docs
- `judo-external-developer.md.hbs`: Add `## Blueprint Access` section, `@.claude/rules/blueprint-rule.md` reference
- `blueprint-rule.md.hbs`: May need updates to reference `describe` and `search` commands
- **Upstream (judo-blueprint repo):** `query-catalog.py` — add `describe` and `search` subcommands

</code_context>

<deferred>
## Deferred Ideas

- **Read access for BLUEPRINT.md descriptions only:** Considered allowing agents to Read BLUEPRINT.md files directly for descriptions, but decided `describe` command is cleaner and more controllable
- **Searcher keeping Grep as fallback:** Decided `search` command replaces Grep entirely — consistent with zero-direct-access model
- **Tightening external developer's python3 whitelist:** Kept general python3 allowed, only added catalog-specific validation via shared function
- **Blueprint-rule.md for proposal-writer:** Decided against since proposal command handles ensure at Step 3a

</deferred>

---

*Phase: 35-restrict-researcher-agent-from-direct-blueprint-file-access*
*Context gathered: 2026-03-10*
