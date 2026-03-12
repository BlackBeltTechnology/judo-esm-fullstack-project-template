# Phase 29: Catalog Script Infrastructure - Context

**Gathered:** 2026-03-09
**Status:** Ready for planning

<domain>
## Phase Boundary

Consumer projects gain the ability to fetch and query the judo-blueprint catalog. A function in judo.sh sparse-clones the catalog into `judospec/.blueprint-cache/` during generate-root. The cache contains `query-catalog.py` (pulled from judo-blueprint), all model blueprint directories with their layer files, and all best-practice `.md` files. Agents query the cache locally via `query-catalog.py --base-dir`. No index.json, no CI pipeline changes, no separate fetch script file.

</domain>

<decisions>
## Implementation Decisions

### Fetch trigger & timing
- Fetch runs at **generate-root** time, as an inline bash function in `judo.sh.hbs`
- No separate `catalog-fetch.sh` script — logic is part of judo.sh itself
- Cache is populated once during build; no runtime auto-refresh
- To refresh, user re-runs `judo.sh generate-root`

### Repository targeting
- Always pull latest `develop` branch of judo-blueprint (no version pinning to `judo-version.properties`)
- Hardcoded SSH URL: `git@github.com:BlackBeltTechnology/judo-blueprint.git`
- When the feature branch (`feature/JNG-6386_AddModelBlueprints`) merges to develop, the fetch script targets develop

### Sparse-clone strategy
- **Allowlist** sparse-checkout pattern — only include explicit paths:
  - `model-blueprints/` (all subdirectories and files)
  - `best-practices/` (all subdirectories and files)
  - `query-catalog.py` (the query script itself)
- Mirror exact judo-blueprint directory structure inside `judospec/.blueprint-cache/`
- Strictly content `.md` files + layer files (model.md, backend.md, frontend.md) + query-catalog.py
- Exclude: README.md, PROGRESS.md, PROJECTS.md, tests/, pom.xml, .github/, agent-docs/, .obsidian/

### Cache location & structure
- Cache path: `judospec/.blueprint-cache/`
- `query-catalog.py` lives inside the cache alongside the data it queries
- Agents call: `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list`
- `--base-dir` flag retained for dual-use (works in judo-blueprint repo and consumer projects)

### Delivery mechanism
- `query-catalog.py` is **not** a `.hbs` template — it's pulled live from judo-blueprint during sparse-clone
- No fullstack-project.yaml registration for query-catalog.py
- No index.json — query-catalog.py parses frontmatter from local `.md` files directly (existing behavior)
- No CI script changes in judo-blueprint — the existing `query-catalog.py` `list` command reads disk

### Failure behavior
- Missing `judospec/.blueprint-cache/` directory: **error + guidance** ("Blueprint cache not found. Run `judo.sh generate-root` to populate"), exit 1
- Missing layer file on `get <id> --layer <domain>`: **error message**, exit 1
- No post-clone validation — trust the git sparse-clone output
- Build-time fetch failure behavior: Claude's discretion (recommend fail-loud)

### Gitignore
- Add `judospec/.blueprint-cache/` to the **static** gitignore file (not conditional on `#shouldGenerateAgentCli()`)
- No conversion of gitignore to .hbs template — keep it as `copy: true`

### query-catalog.py modifications
- Claude reviews the existing script during planning to determine if any changes are needed for consumer-side use
- The script already supports `--base-dir`, `list`, and `get <id> --layer <domain>` — likely sufficient as-is

### Claude's Discretion
- Build-time fetch failure handling (fail generate-root or degrade gracefully)
- Exact sparse-checkout git commands (--depth, --filter options)
- Whether query-catalog.py needs any modifications for consumer context
- Error message wording

</decisions>

<specifics>
## Specific Ideas

- "The script that pulls should be in the .cache as well as what it pulls" — query-catalog.py is part of the clone, not a separate template
- "Simplify it" — eliminated index.json, CI script, and .claude/scripts/ placement in favor of single sparse-clone approach
- SSH URL explicitly: `git@github.com:BlackBeltTechnology/judo-blueprint.git`
- Feature branch `feature/JNG-6386_AddModelBlueprints` has the content; targeting `develop` assumes merge happens first

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `judo.sh.hbs`: Template for the main build script — fetch function will be added inline here
- `gitignore` (static, `copy: true`): Needs `judospec/.blueprint-cache/` entry appended
- `fullstack-project.yaml` (root): Only needs registration if any new .hbs templates are created (may not be needed since query-catalog.py is not a template)
- `query-catalog.py` in judo-blueprint (423 lines): Already has `list`, `get`, `--base-dir`, `--layer`, `--type`, `--domain` commands

### Established Patterns
- Scripts in `.claude/scripts/` are for agent-callable scripts only — build-time scripts go elsewhere (judo.sh, agent-docs/domain/)
- Template registration: `conditionExpression: "#shouldGenerateAgentCli()"`, `permission: rwxrwx---`
- Git operations: `judo.sh` already handles git-based operations (e.g., model CLI download)
- Sparse-checkout: git 2.25+ required (broadly available since 2020)

### Integration Points
- `judo.sh.hbs` generate-root section: Where the fetch function will be called
- `judospec/` directory: Already exists in consumer projects for JUDOSPEC artifacts
- Agent guard hooks: Downstream phases will need to whitelist `query-catalog.py` calls in agent guards

</code_context>

<deferred>
## Deferred Ideas

- **index.json pre-built by CI**: Originally discussed as a CI-generated artifact in judo-blueprint. Eliminated by simplification — query-catalog.py parses frontmatter directly. Could revisit if `list` performance becomes a concern with 300+ entries.
- **Remote API queries instead of local cache**: Benchmarked at ~0.4s/file via GitHub API. Viable but adds network dependency at agent runtime. Deferred — local cache is simpler and more reliable.
- **On-demand layer fetching**: Fetch only BLUEPRINT.md initially, pull layers when agents call `get`. Eliminated in favor of cloning everything upfront (~2MB, negligible).
- **Version pinning to judo-version.properties**: Decided against — always pull latest develop. Could revisit if reproducibility becomes a concern.

</deferred>

---

*Phase: 29-catalog-script-infrastructure*
*Context gathered: 2026-03-09*
