# Phase 34: Lazy Blueprint Cache Fetch Script - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

Remove the `fetch_blueprint_cache()` function from `judo.sh.hbs` (revert to develop), create a new `ensure_blueprint_cache.py` script in `.claude/scripts/` that lazily sparse-clones judo-blueprint on first use, and wire all blueprint-accessing agents to call this script before their first `query-catalog.py` invocation. The cache path (`judospec/.blueprint-cache/`), sparse-checkout allowlist, and gitignore entry remain unchanged from Phase 29.

</domain>

<decisions>
## Implementation Decisions

### Revert judo.sh.hbs
- Restore `judo.sh.hbs` to the `develop` branch version: `git checkout develop -- judo.sh.hbs`
- Removes `fetch_blueprint_cache()` function (lines 917-955) and its call at generate-root (line 1149)
- No other judo.sh.hbs changes were made in v2.0, so a clean checkout is safe

### Fetch script design
- New template: `ensure_blueprint_cache.py.hbs` in `.claude/scripts/`
- **Wrapper pattern** — agents call this script as a precondition, then call `query-catalog.py` separately (guards stay untouched)
- The script does NOT wrap or proxy `query-catalog.py` — it only ensures the cache directory exists
- Same sparse-clone logic as the removed judo.sh function: shallow clone → sparse-checkout → copy to cache → cleanup temp dir

### Fetch behavior
- **Idempotent no-op**: if `judospec/.blueprint-cache/` exists, exit 0 immediately (no network call)
- `--refresh` flag: wipe cache and re-clone (manual freshness)
- Failure behavior: warning to stderr, exit non-zero — agents gracefully degrade (continue without blueprints)

### Upstream repository structure (verified 2026-03-10)
- Repository: `git@github.com:BlackBeltTechnology/judo-blueprint.git` branch `develop`
- **`model-blueprints/`** — ~80+ blueprints, each dir contains `BLUEPRINT.md` + domain layers (`model.md`, `backend.md`, `frontend.md`)
- **`best-practices/`** — ~200+ pattern docs organized by domain (`backend/`, `frontend/`, `model/`)
- **`query-catalog.py`** — catalog query script (fetched from upstream, not a template)
- **NOT included in sparse-checkout**: `agent-docs/` (for judo-blueprint's own agents, not consumer agents), `tests/`, `.claude/`, `.github/`
- All three targets (`model-blueprints/`, `best-practices/`, `query-catalog.py`) confirmed present on `develop`

### Post-clone validation
- **Per-directory validation**: after clone + copy, check each expected path individually:
  - `model-blueprints/` — warn to stderr if missing: "WARNING: model-blueprints/ not found in cache"
  - `best-practices/` — warn to stderr if missing: "WARNING: best-practices/ not found in cache"
  - `query-catalog.py` — warn to stderr if missing: "WARNING: query-catalog.py not found in cache"
- **Warn and continue**: missing directories log warnings but script exits 0 — agents already handle missing blueprints gracefully
- Only a total clone failure (git clone returns non-zero) exits non-zero

### Carried forward from Phase 29
- SSH URL: `git@github.com:BlackBeltTechnology/judo-blueprint.git`
- Branch: always `develop`
- Sparse-checkout allowlist: `/model-blueprints/` `/best-practices/` `/query-catalog.py`
- Cache path: `judospec/.blueprint-cache/`
- `query-catalog.py` lives inside the cache (fetched from upstream, not a template)

### Call site placement
- **`blueprint-rule.md` gets a new "Cache Prerequisite" section** — single file change covers all agents
- Agents that already load `@.claude/rules/blueprint-rule.md`:
  - judo-model-designer, judo-backend-developer, judo-frontend-developer (via Blueprint Access section)
  - judo-verifier (via Blueprint Verification section)
- Agents that need `blueprint-rule.md` added or the ensure call added directly:
  - judo-blueprint-searcher (before list calls)
  - proposal.md.hbs Step 3a (before searcher dispatch — replaces the current `test -d` cache check)

### Guard hook impact
- **None** — guards continue to whitelist `query-catalog.py` calls as before
- `ensure_blueprint_cache.py` is a setup script (no data access), so it needs to be whitelisted in each guard's Bash handler or — better — called by the orchestrator/rule before the agent context where guards apply
- The current blueprint-rule.md "guard blocks with guidance" claim (line 53) gets fixed: instead of claiming guards check cache existence (they don't), the rule now instructs agents to run the ensure script

### Claude's Discretion
- Exact error messaging and logging format
- Whether `ensure_blueprint_cache.py` needs `--base-dir` parameter or uses a hardcoded relative path
- Whether to add a `--quiet` flag for suppressing "cache already exists" output
- Guard whitelist approach for the ensure script (agent-level vs rule-level Bash call)

</decisions>

<specifics>
## Specific Ideas

- "The judospec/.blueprint-cache clone should not be in judo.sh.hbs!" — user wants clean separation between build tool (judo.sh) and agent infrastructure
- "everything in .blueprint-cache should be pulled at first use by a script" — lazy fetch on demand, not at build time
- "the command/agent should call it if it does not find it" — self-healing: agents never fail due to missing cache without attempting to fetch first
- "the current implementation should pull both best-practices and model-blueprints" — both directories are required, not just one
- This also fixes the DOC-MISMATCH-01 finding from the v2.0 audit: blueprint-rule.md claimed guards check cache existence but they didn't

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `judo.sh.hbs` lines 917-955: The `fetch_blueprint_cache()` function contains the exact sparse-clone logic that `ensure_blueprint_cache.py` needs — translate bash to Python
- `blueprint-rule.md.hbs` (55 lines): Shared rule already loaded by all developer agents + verifier — adding a Cache Prerequisite section here is the minimal-touch approach
- `guard_common.py.hbs`: Shared guard utilities (block_response, allow_response) — if ensure script needs guard whitelisting

### Established Patterns
- Scripts in `.claude/scripts/` are `.hbs` templates registered in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- Python scripts use `sys.exit(0)` for success, `sys.exit(1)` for error, stderr for messages
- Agent instructions reference scripts as `python3 .claude/scripts/<name>.py` (relative to project root)

### Integration Points
- `proposal.md.hbs` Step 3a: Currently checks `test -d judospec/.blueprint-cache/` — replace with `ensure_blueprint_cache.py` call
- `blueprint-rule.md.hbs` line 53: Currently claims guards check cache existence — replace with ensure script instruction
- `fullstack-project.yaml`: New script registration needed
- `judo-blueprint-searcher.md.hbs`: May need `@.claude/rules/blueprint-rule.md` reference added (or direct ensure call in instructions)

</code_context>

<deferred>
## Deferred Ideas

- `agent-docs/` inclusion in sparse-checkout — decided against for now; these are for judo-blueprint's own agents, not consumer agents. Revisit if developer agents need deeper framework reference docs.

</deferred>

---

*Phase: 34-lazy-blueprint-cache-fetch-script*
*Context gathered: 2026-03-10*
