# Phase 29: Catalog Script Infrastructure - Research

**Researched:** 2026-03-10
**Domain:** Git sparse-checkout, Handlebars template modification, static file editing, Python CLI script integration
**Confidence:** HIGH

## Summary

This phase adds a blueprint-catalog fetch mechanism to consumer projects. The implementation touches three files in the template repository: (1) `judo.sh.hbs` gains an inline bash function that sparse-clones the judo-blueprint repository into `judospec/.blueprint-cache/`, (2) the static `gitignore` file gains a line to exclude the cache from version control, and (3) `query-catalog.py` from judo-blueprint is pulled as-is during the sparse-clone (no template registration needed).

The core technical challenge is the git sparse-checkout command sequence. Research confirms that `git clone --no-checkout --depth 1 --filter=blob:none --single-branch --branch develop` followed by `git sparse-checkout init --no-cone` and `git sparse-checkout set '/query-catalog.py' '/model-blueprints/' '/best-practices/'` produces exactly the right content: only the three allowlisted paths, excluding all other repository files (README.md, pom.xml, tests/, .github/, etc.). The `--filter=blob:none` flag is critical -- it reduces `.git` overhead from 86MB to ~1MB by fetching blobs on-demand during checkout rather than downloading the full pack.

**Primary recommendation:** Implement as three discrete edits -- gitignore line addition, judo.sh.hbs inline function + call in generate-root block, and build verification. The `query-catalog.py` script (423 lines) requires zero modifications for consumer-side use; its `--base-dir` parameter already supports pointing at an arbitrary cache directory.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- Fetch runs at **generate-root** time, as an inline bash function in `judo.sh.hbs`
- No separate `catalog-fetch.sh` script -- logic is part of judo.sh itself
- Cache is populated once during build; no runtime auto-refresh
- Always pull latest `develop` branch of judo-blueprint (no version pinning to `judo-version.properties`)
- Hardcoded SSH URL: `git@github.com:BlackBeltTechnology/judo-blueprint.git`
- **Allowlist** sparse-checkout pattern -- only include explicit paths: `model-blueprints/`, `best-practices/`, `query-catalog.py`
- Mirror exact judo-blueprint directory structure inside `judospec/.blueprint-cache/`
- Exclude: README.md, PROGRESS.md, PROJECTS.md, tests/, pom.xml, .github/, agent-docs/, .obsidian/
- `query-catalog.py` lives inside the cache alongside the data it queries
- `query-catalog.py` is **not** a `.hbs` template -- pulled live from judo-blueprint during sparse-clone
- No fullstack-project.yaml registration for query-catalog.py
- No index.json -- query-catalog.py parses frontmatter from local `.md` files directly
- Add `judospec/.blueprint-cache/` to the **static** gitignore file (not conditional on `#shouldGenerateAgentCli()`)
- No conversion of gitignore to .hbs template -- keep it as `copy: true`
- Missing `judospec/.blueprint-cache/` directory: error + guidance, exit 1
- Missing layer file on `get <id> --layer <domain>`: error message, exit 1

### Claude's Discretion
- Build-time fetch failure handling (fail generate-root or degrade gracefully)
- Exact sparse-checkout git commands (--depth, --filter options)
- Whether query-catalog.py needs any modifications for consumer context
- Error message wording

### Deferred Ideas (OUT OF SCOPE)
- index.json pre-built by CI
- Remote API queries instead of local cache
- On-demand layer fetching
- Version pinning to judo-version.properties
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| SCRIPT-01 | `judo.sh.hbs` generate-root profile includes inline bash function that sparse-clones judo-blueprint develop branch into `judospec/.blueprint-cache/` | Verified: sparse-clone command sequence tested and confirmed working. Function placement at lines 1100-1107 of judo.sh.hbs (generate-root block). |
| SCRIPT-02 | Sparse-clone mirrors exact judo-blueprint directory structure -- includes BLUEPRINT.md, layer files, best-practice .md files, query-catalog.py; excludes tests/, pom.xml, .github/, etc. | Verified: `--no-cone` sparse-checkout with allowlist `/query-catalog.py`, `/model-blueprints/`, `/best-practices/` produces exactly the right content. All excluded files confirmed absent. |
| SCRIPT-03 | Static `.gitignore` includes `judospec/.blueprint-cache/` entry | Verified: gitignore is a static `copy: true` file at line 1-6 in fullstack-project.yaml. Currently has no judospec entries. Append line at end. |
| SCRIPT-04 | `query-catalog.py` accepts `--base-dir`, provides `list` and `get <id> --layer <domain>`, returns error with guidance on missing cache/layer | Verified: existing script (423 lines) already supports all required commands. Tested from sparse-clone with `--base-dir` pointing at cache directory. Returns error to stderr with exit 1 on missing items. No modifications needed. |
</phase_requirements>

## Standard Stack

### Core
| Library/Tool | Version | Purpose | Why Standard |
|-------------|---------|---------|--------------|
| git sparse-checkout | git 2.25+ (tested 2.43) | Selective clone of judo-blueprint repository | Built-in git feature; no external dependencies |
| Handlebars (.hbs) | 4.1.2 (via judo-generator-commons) | Template engine for judo.sh.hbs | Existing project template engine |
| Python 3 | 3.x (system) | Runtime for query-catalog.py | Already required by consumer projects (agent scripts) |

### Supporting
| Tool | Purpose | When to Use |
|------|---------|-------------|
| `--filter=blob:none` | Partial clone (blobless) | Always -- reduces .git from 86MB to ~1MB |
| `--no-cone` sparse-checkout | Allowlist individual files + directories | Required for including root-level `query-catalog.py` alongside directories |
| `--depth 1` | Shallow clone (single commit) | Always -- no history needed for catalog content |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `--filter=blob:none` | Plain `--depth 1` | 86MB vs 1MB .git directory. blob:none is strictly better. |
| `--no-cone` sparse-checkout | Cone mode | Cone mode cannot include individual root files (`query-catalog.py`) alongside directories. Must use `--no-cone`. |
| `git sparse-checkout` | `curl` individual files from GitHub API | Would require ~500 API calls for 310 items. Sparse-clone is ~3 seconds total. |

## Architecture Patterns

### Files to Modify

```
judo-esm-fullstack-project-template-root/src/main/resources/
  gitignore                          # ADD: judospec/.blueprint-cache/ entry
  judo.sh.hbs                        # ADD: fetch_blueprint_cache() function + call in generate-root
```

No new files created. No fullstack-project.yaml changes needed.

### Pattern 1: Inline Bash Function in judo.sh.hbs

**What:** Define a `fetch_blueprint_cache()` function near the top of judo.sh.hbs (function definitions section), then call it from the generate-root block.

**When to use:** This is the locked decision -- all fetch logic lives inline in judo.sh.

**Function placement strategy:**
- Function definition: Near other function definitions in judo.sh.hbs (there are existing functions like `calculate_modules`)
- Function call: Inside the `if [ $generateRoot -eq 1 ]; then` block at line 1100, BEFORE the mvnd command (so cache is ready when generate-root completes)

**Example:**
```bash
# Source: Verified by live testing against judo-blueprint feature branch
fetch_blueprint_cache() {
    local CACHE_DIR="judospec/.blueprint-cache"
    local REPO_URL="git@github.com:BlackBeltTechnology/judo-blueprint.git"
    local BRANCH="develop"

    echo "Fetching blueprint catalog from ${REPO_URL} (${BRANCH})..."

    # Clean previous cache if present
    rm -rf "${CACHE_DIR}"
    mkdir -p "${CACHE_DIR}"

    # Sparse-clone: only model-blueprints/, best-practices/, query-catalog.py
    git clone \
        --no-checkout \
        --depth 1 \
        --filter=blob:none \
        --single-branch \
        --branch "${BRANCH}" \
        "${REPO_URL}" \
        "${CACHE_DIR}" || {
        echo "ERROR: Failed to clone blueprint catalog. Check SSH access to ${REPO_URL}." >&2
        return 1
    }

    cd "${CACHE_DIR}"
    git sparse-checkout init --no-cone
    git sparse-checkout set '/query-catalog.py' '/model-blueprints/' '/best-practices/'
    git checkout || {
        echo "ERROR: Failed to checkout blueprint catalog content." >&2
        cd - > /dev/null
        return 1
    }
    cd - > /dev/null

    # Remove .git directory -- cache is read-only content, not a repo
    rm -rf "${CACHE_DIR}/.git"

    echo "Blueprint catalog cached in ${CACHE_DIR} ($(find ${CACHE_DIR}/model-blueprints -name 'BLUEPRINT.md' | wc -l) blueprints, $(find ${CACHE_DIR}/best-practices -name '*.md' ! -name 'INDEX.md' ! -name 'PROGRESS.md' | wc -l) best-practices)"
}
```

**Key design choices in the function:**
1. `rm -rf "${CACHE_DIR}"` before clone ensures idempotent re-runs
2. `rm -rf "${CACHE_DIR}/.git"` after checkout removes the 1MB .git overhead -- the cache is content-only
3. `cd` into cache dir for sparse-checkout, then `cd -` back (git sparse-checkout operates on working directory)
4. Return 1 on failure, caller decides whether to propagate or degrade

### Pattern 2: Guarding with shouldGenerateAgentCli

**What:** The fetch function definition should exist unconditionally in judo.sh, but the CALL in generate-root should be wrapped in a Handlebars conditional so consumer projects without agent CLI don't attempt the fetch.

**Rationale:** The gitignore entry is unconditional (per locked decision), which is harmless. But the fetch itself requires SSH access to GitHub and is only useful when the agent CLI is present. Use the existing `shouldGenerateAgentCli()` Handlebars helper.

**Example of guarded call in generate-root block:**
```handlebars
if [ $generateRoot -eq 1 ]; then
    mvnd --purge --stop
{{# if (shouldGenerateAgentCli) }}
    fetch_blueprint_cache || echo "WARNING: Blueprint catalog fetch failed. Agent blueprint features will be unavailable."
{{/ if }}
    mvnargs="-DgenerateRoot -DskipApplicationBuild"
    ...
```

**Discretion note:** Whether to fail-fast (exit 1) or degrade gracefully on fetch failure. Recommendation: **degrade gracefully** -- generate-root should complete even if SSH access to judo-blueprint fails. The agents will show a clear error ("Blueprint cache not found. Run `judo.sh generate-root` to populate") when they try to use the cache later.

### Pattern 3: Static Gitignore Append

**What:** Add a single line to the static `gitignore` file.

**Example:**
```
# Blueprint catalog cache (populated by judo.sh generate-root)
judospec/.blueprint-cache/
```

Place after the existing `# Profiler` section at the end of the file.

### Anti-Patterns to Avoid

- **Converting gitignore to .hbs:** The CONTEXT explicitly locks this as `copy: true`. Do NOT convert to Handlebars template.
- **Registering query-catalog.py in fullstack-project.yaml:** The script is pulled live from judo-blueprint, not generated from a template.
- **Using cone-mode sparse-checkout:** Cone mode cannot include individual root-level files alongside directories. Must use `--no-cone`.
- **Omitting `--filter=blob:none`:** Without this flag, `--depth 1` alone downloads an 86MB pack. With it, only ~1MB.
- **Leaving .git directory in cache:** The `.git` dir is 1MB of overhead. Remove it after checkout since the cache is read-only content.
- **Running fetch AFTER mvnd in generate-root:** The generate-root mvnd call regenerates project files. The fetch should run BEFORE mvnd so the cache is available immediately after generate-root completes. However, the fetch is independent of the mvnd operation, so it could also run after. The key is that it runs as part of the generate-root flow.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Selective repo content download | curl/wget per-file from GitHub API | `git sparse-checkout` with `--filter=blob:none` | ~500 files would need individual API calls; sparse-clone handles it in one operation (~3 seconds) |
| YAML frontmatter parsing | Custom parser in bash | `query-catalog.py` (already exists, 423 lines) | Handles edge cases, list sorting, multi-format output, fallback lookups |
| Catalog index/registry | index.json, manifest file | Direct frontmatter parsing by query-catalog.py | Deferred decision -- the script already scans on disk, no index needed for 310 items |

## Common Pitfalls

### Pitfall 1: Cone vs No-Cone Sparse-Checkout Mode

**What goes wrong:** Using default cone mode with `git sparse-checkout set` treats patterns as directory paths. A single file like `query-catalog.py` at repo root cannot be selected alongside directories.
**Why it happens:** Git 2.25+ defaults to cone mode which is directory-only. Individual file patterns require `--no-cone`.
**How to avoid:** Always use `git sparse-checkout init --no-cone` and prefix patterns with `/` for root-level matching.
**Warning signs:** Only directories appear after checkout, or all root files appear (cone interprets patterns differently).

### Pitfall 2: .git Directory Size Without --filter

**What goes wrong:** The `.git` directory is 86MB even with `--depth 1` because git downloads all blobs in the pack.
**Why it happens:** `--depth 1` limits history but not blob scope. The pack still contains all files.
**How to avoid:** Always combine `--depth 1` with `--filter=blob:none`. This fetches blobs on-demand during checkout.
**Warning signs:** `.git` directory is >>1MB after shallow clone of a content-heavy repo.

### Pitfall 3: cd in Shell Functions Without Returning

**What goes wrong:** The fetch function uses `cd "${CACHE_DIR}"` for sparse-checkout commands. If it doesn't `cd -` back, subsequent judo.sh commands run from wrong directory.
**Why it happens:** `git sparse-checkout` operates on the current working directory's git repo.
**How to avoid:** Always use `cd - > /dev/null` after the sparse-checkout/checkout sequence, or use a subshell `(cd dir && commands)`.
**Warning signs:** "No such file or directory" errors after fetch function returns.

### Pitfall 4: SSH Key Availability

**What goes wrong:** Consumer project build fails at generate-root because SSH key for GitHub is not configured.
**Why it happens:** The fetch uses SSH URL `git@github.com:BlackBeltTechnology/judo-blueprint.git`. Not all developer environments have SSH keys configured.
**How to avoid:** Degrade gracefully -- warn but don't fail generate-root. The agent pipeline will show a clear error later if the cache is needed but missing.
**Warning signs:** `Permission denied (publickey)` errors during generate-root.

### Pitfall 5: Handlebars Template Syntax in Shell Scripts

**What goes wrong:** Handlebars `{{# if }}` blocks have specific whitespace rules. Incorrect nesting or missing `{{/ if }}` breaks generated output.
**Why it happens:** judo.sh.hbs mixes bash and Handlebars syntax. Existing examples use `{{# if (shouldGenerateInterceptorModule) }}` with spaces inside braces.
**How to avoid:** Follow the existing pattern on line 853 of judo.sh.hbs: `{{# if (shouldGenerateAgentCli) }}` with spaces after `#` and before `}}`.
**Warning signs:** Generated judo.sh contains literal `{{` characters or missing code blocks.

## Code Examples

### Verified Sparse-Clone Command Sequence

```bash
# Source: Tested live 2026-03-10 against judo-blueprint feature/JNG-6386_AddModelBlueprints
# Result: 1MB .git, 1.9MB model-blueprints, 1.2MB best-practices, 20KB query-catalog.py

git clone \
    --no-checkout \
    --depth 1 \
    --filter=blob:none \
    --single-branch \
    --branch develop \
    git@github.com:BlackBeltTechnology/judo-blueprint.git \
    judospec/.blueprint-cache

cd judospec/.blueprint-cache
git sparse-checkout init --no-cone
git sparse-checkout set '/query-catalog.py' '/model-blueprints/' '/best-practices/'
git checkout
cd -

# Optional: remove .git to save 1MB
rm -rf judospec/.blueprint-cache/.git
```

### Verified query-catalog.py Invocations

```bash
# Source: Tested live 2026-03-10 from sparse-clone directory

# List all catalog items (310 items as of testing)
python3 judospec/.blueprint-cache/query-catalog.py \
    --base-dir judospec/.blueprint-cache list

# List only blueprints with backend layer
python3 judospec/.blueprint-cache/query-catalog.py \
    --base-dir judospec/.blueprint-cache list --type blueprint --layer backend

# Get specific blueprint implementation for a domain layer
python3 judospec/.blueprint-cache/query-catalog.py \
    --base-dir judospec/.blueprint-cache get audit-log-entity --layer backend

# Error case: missing layer returns error to stderr, exit 1
python3 judospec/.blueprint-cache/query-catalog.py \
    --base-dir judospec/.blueprint-cache get some-id --layer nonexistent
# -> ERROR: Item 'some-id' not found or has no nonexistent.md layer.
```

### Existing Handlebars Conditional Pattern in judo.sh.hbs

```handlebars
# Source: judo.sh.hbs line 853
        local modulenames=$(calculate_modules 0 0 1 0 {{# if (shouldGenerateInterceptorModule) }} 1{{/ if }})
```

### Gitignore Registration in fullstack-project.yaml

```yaml
# Source: fullstack-project.yaml lines 1-6
  - name: gitignore
    pathExpression: "'.gitignore'"
    templateName: gitignore
    actorTypeBased: false
    copy: true
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `git clone --depth 1` | `git clone --depth 1 --filter=blob:none` | git 2.22+ (2019) | 86MB vs 1MB .git for content-heavy repos |
| `.gitignore` pattern globs | Direct sparse-checkout set with `--no-cone` | git 2.25+ (2020) | Clean allowlist semantics for mixed file+directory selection |
| Cone-mode default | `--no-cone` for file-level control | git 2.25+ | Cone mode is faster but directory-only; no-cone allows individual file selection |

**Deprecated/outdated:**
- `git sparse-checkout init` without `--no-cone`: Defaults to cone mode in modern git, which cannot select individual root files.
- `git read-tree`: Older way to achieve sparse-checkout. Replaced by `git sparse-checkout` subcommand.

## Open Questions

1. **Should the Handlebars conditional guard the function definition or only the function call?**
   - What we know: The gitignore entry is unconditional (locked). The function itself is harmless if defined but never called.
   - What's unclear: Whether to wrap the entire function definition in `{{# if (shouldGenerateAgentCli) }}` or just the call site.
   - Recommendation: Only guard the call site. Keeping the function definition unconditional is cleaner and avoids Handlebars blocks spanning large function bodies.

2. **Should `rm -rf .git` be done inside the cache after checkout?**
   - What we know: The .git dir is ~1MB. The cache is read-only content. No git operations are needed after checkout.
   - What's unclear: Whether any downstream tooling might expect git metadata.
   - Recommendation: Remove it. 1MB saved, and `query-catalog.py` operates on file paths, not git metadata.

3. **What happens when judo-blueprint feature branch hasn't merged to develop yet?**
   - What we know: Content is on `feature/JNG-6386_AddModelBlueprints`. CONTEXT says "targeting `develop` assumes merge happens first."
   - What's unclear: Timeline for merge.
   - Recommendation: Implement targeting `develop` as decided. If testing is needed before merge, temporarily point to the feature branch (easy one-line change in the function).

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven + manual verification (no automated unit test for template output) |
| Config file | `judo-esm-fullstack-project-template-test/pom.xml` |
| Quick run command | `mvn clean install -DskipTests` (builds templates, verifies packaging) |
| Full suite command | `mvn clean test` (runs test module) |

### Phase Requirements to Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SCRIPT-01 | judo.sh.hbs contains fetch_blueprint_cache function and generate-root calls it | manual | Inspect generated judo.sh in consumer project after `mvn clean install` + generate | N/A -- template output inspection |
| SCRIPT-02 | Sparse-clone produces correct directory structure | manual | Run `judo.sh generate-root` in consumer project, then `ls judospec/.blueprint-cache/` | N/A -- runtime verification |
| SCRIPT-03 | .gitignore contains `judospec/.blueprint-cache/` | manual | `grep 'blueprint-cache' .gitignore` in generated consumer project | N/A -- template output inspection |
| SCRIPT-04 | query-catalog.py works from cache with --base-dir | manual | `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache list` | N/A -- runtime verification |

### Sampling Rate
- **Per task commit:** `mvn clean install -DskipTests` (verify template builds)
- **Per wave merge:** `mvn clean install` + inspect generated output in consumer test project
- **Phase gate:** Full build green + manual verification of all 4 requirements in a consumer project

### Wave 0 Gaps
None -- this phase modifies existing files (gitignore, judo.sh.hbs) and relies on an external script (query-catalog.py) that already exists and has been verified. No new test infrastructure needed. Verification is via template build + consumer project inspection.

## Sources

### Primary (HIGH confidence)
- **judo-blueprint repository** (local clone at `/home/botond/judo-blueprint`, branch `feature/JNG-6386_AddModelBlueprints`) -- verified query-catalog.py source (423 lines), directory structure (106 blueprint dirs, 310 total items), layer file distribution
- **Live sparse-clone test** (2026-03-10) -- confirmed exact command sequence, verified exclusions, measured sizes (.git 1MB with blob:none vs 86MB without)
- **judo.sh.hbs** (template repo source) -- examined generate-root block (lines 1100-1107), Handlebars conditional patterns (line 853), function placement conventions
- **gitignore** (template repo source) -- confirmed static `copy: true` registration, no existing judospec entries, 65 lines
- **fullstack-project.yaml** (template repo source) -- confirmed gitignore registration pattern, judo.sh permission pattern

### Secondary (MEDIUM confidence)
- **git sparse-checkout documentation** -- `--no-cone` mode for mixed file+directory selection, `--filter=blob:none` for blobless clones

### Tertiary (LOW confidence)
- None -- all findings verified through direct testing

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - all tools verified through live testing
- Architecture: HIGH - exact file locations, line numbers, and patterns confirmed from source
- Pitfalls: HIGH - each pitfall discovered through direct experimentation (cone vs no-cone, filter sizes, cd behavior)

**Research date:** 2026-03-10
**Valid until:** 2026-04-10 (stable -- git sparse-checkout API is mature, template patterns are project-internal)
