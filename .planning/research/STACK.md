# Technology Stack: v2.0 Blueprint Catalog Integration

**Project:** JUDOSPEC v2.0 Domain Intelligence
**Researched:** 2026-03-05
**Overall confidence:** HIGH (verified against judo-blueprint repo structure, existing JUDOSPEC codebase patterns, git CLI capabilities)

**Scope:** This document covers ONLY what is needed for integrating judo-blueprint catalog access into the JUDOSPEC proposal pipeline. It does NOT re-document existing stack (agents, guards, registry.db, XML schemas, etc.).

---

## 1. Git Clone Automation: Catalog Delivery to Consumer Projects

### Problem

The judo-blueprint repository (git@github.com:BlackBeltTechnology/judo-blueprint.git) contains 223 best-practice files and 78 model blueprints totaling ~2MB of markdown content. Consumer projects need read-only access to this catalog at `.claude/judo-blueprint/`. The catalog must arrive before the proposal-writer agent needs it, with version tracking for reproducibility.

### Recommended Approach: Shell Script with Git Sparse Checkout

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| `git clone --depth 1` | git 2.25+ (sparse-checkout available) | Shallow clone of judo-blueprint repo | Avoids downloading 173MB of full git history. Depth=1 fetches only latest commit (~2MB of catalog content). Consumer projects already have git. |
| `git sparse-checkout` | git 2.25+ | Clone only `best-practices/` and `model-blueprints/` | The repo is 99MB excluding .git, but 95MB of that is `.claude/judo-cli.jar`. Sparse checkout fetches only the two catalog directories (~2MB), skipping agent-docs/, .claude/, tests/, .obsidian/. |
| Shell script (`ensure_blueprint_catalog.sh`) | Bash | Idempotent clone/update orchestration | Shell because: (a) git operations are native shell commands, (b) the script runs from orchestrator Bash calls before Task dispatch, (c) matches judo.sh pattern already in consumer projects. Python would add unnecessary subprocess wrapping around git commands. |
| SHA tracking file (`.claude/judo-blueprint/.catalog-version`) | Plain text | Records the commit SHA of the cloned catalog | Single-line file containing the SHA. Enables: freshness checks (`git ls-remote` vs local SHA), reproducible builds (know which catalog version was used), no-op fast path when already current. |

### Clone Script Design

```bash
#!/bin/bash
# ensure_blueprint_catalog.sh -- Idempotent judo-blueprint catalog delivery
#
# Usage: bash .claude/scripts/ensure_blueprint_catalog.sh [--update]
#
# Without --update: clone if missing, skip if present (fast path)
# With --update: check remote SHA and pull if changed
#
# Exit codes:
#   0 - Catalog available (cloned, updated, or already current)
#   1 - Clone/update failed (network error, auth error)

CATALOG_DIR=".claude/judo-blueprint"
REPO_URL="git@github.com:BlackBeltTechnology/judo-blueprint.git"
VERSION_FILE="$CATALOG_DIR/.catalog-version"
BRANCH="develop"

# Fast path: catalog exists and no update requested
if [ -d "$CATALOG_DIR/best-practices" ] && [ -z "$1" ]; then
    exit 0
fi

# Clone if missing
if [ ! -d "$CATALOG_DIR" ]; then
    git clone --depth 1 --branch "$BRANCH" \
        --sparse --filter=blob:none \
        "$REPO_URL" "$CATALOG_DIR" 2>/dev/null
    cd "$CATALOG_DIR"
    git sparse-checkout set best-practices model-blueprints
    git rev-parse HEAD > .catalog-version
    cd - > /dev/null
    exit $?
fi

# Update if requested
if [ "$1" = "--update" ]; then
    REMOTE_SHA=$(git ls-remote "$REPO_URL" "$BRANCH" | cut -f1)
    LOCAL_SHA=$(cat "$VERSION_FILE" 2>/dev/null || echo "none")
    if [ "$REMOTE_SHA" = "$LOCAL_SHA" ]; then
        exit 0  # Already current
    fi
    cd "$CATALOG_DIR"
    git pull --depth 1 origin "$BRANCH" 2>/dev/null
    git rev-parse HEAD > .catalog-version
    cd - > /dev/null
fi
```

### Delivery as .hbs Template

The script ships as `ensure_blueprint_catalog.sh.hbs` in the template. Registration in `fullstack-project.yaml`:

```yaml
- name: .claude/scripts/ensure_blueprint_catalog.sh
  pathExpression: "'.claude/scripts/ensure_blueprint_catalog.sh'"
  templateName: .claude/scripts/ensure_blueprint_catalog.sh.hbs
  permission: rwxrwx---
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

The `.hbs` file is a copy-through (no Handlebars expressions needed unless the repo URL needs to be configurable via model properties). The `permission: rwxrwx---` ensures executability, matching existing script registrations.

### What NOT to Do

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Maven `maven-dependency-plugin` for catalog | judo-blueprint is not published as a Maven artifact. The pom.xml in judo-blueprint is only for downloading judo-cli.jar locally. Packaging 300+ markdown files as a Maven artifact adds build complexity for no benefit. | Git clone directly. The content IS the git repo. |
| Git submodule | Submodules add complexity for consumer developers (recursive clone, submodule update). The catalog is a read-only reference, not a co-developed dependency. | Shallow clone to `.claude/judo-blueprint/` with `.gitignore` entry |
| Full clone (no sparse, no depth) | 173MB git objects + 95MB judo-cli.jar. Consumer projects do not need the blueprint project's Claude agents, tests, or CLI jar. | `--depth 1 --sparse` clone of only `best-practices/` and `model-blueprints/` |
| Embedding catalog content in template | 301 markdown files at ~2MB total would bloat the template artifact. Content changes in judo-blueprint would require template re-releases. | Git clone fetches latest at proposal time. Decoupled release cycles. |
| rsync/scp from a server | Adds infrastructure dependency. Git SSH access already configured for all JUDO developers. | Git is the transport. |

### .gitignore Entry

Consumer projects need `.claude/judo-blueprint/` added to `.gitignore` (shipped via the gitignore template or documented). The catalog is ephemeral derived content, not committed to consumer repos.

---

## 2. Query Script Delivery: query-catalog.py as .hbs Template

### Problem

The `query-catalog.py` script (254 lines, ~9KB) exists in judo-blueprint at `.claude/scripts/query-catalog.py`. It needs to be available in consumer projects at `.claude/scripts/query_catalog.py` (underscore for Python import convention) for the proposal-writer to call via Bash.

### Recommended Approach: Ship as .hbs Template

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| `query_catalog.py.hbs` | New template file | Delivers query script to consumer projects | Follows established pattern: 11 existing `.py.hbs` scripts in `.claude/scripts/`. The .hbs wrapper adds the `Project: {{model.name}}` docstring line. Script content is pure Python with zero external dependencies. |
| `--base-dir` override | CLI argument | Points query script at `.claude/judo-blueprint/` | The existing script already accepts `--base-dir` (defaults to `$CLAUDE_PROJECT_DIR`). Consumer projects pass `--base-dir .claude/judo-blueprint/` to redirect catalog scans to the cloned catalog directory instead of project root. |

### Script Modifications for Template Delivery

The existing `query-catalog.py` from judo-blueprint needs minimal changes:

1. **Add Handlebars docstring**: `Project: {{model.name}}` at line 7 (existing convention)
2. **Rename to `query_catalog.py.hbs`**: Underscore for Python module import consistency (matches `context_files.py`, `research_delta.py`)
3. **No functional changes**: The `--base-dir` argument already handles path redirection

### Registration in fullstack-project.yaml

```yaml
- name: .claude/scripts/query_catalog.py
  pathExpression: "'.claude/scripts/query_catalog.py'"
  templateName: .claude/scripts/query_catalog.py.hbs
  permission: rwxrwx---
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

### Invocation Pattern

The proposal-writer (or orchestrator on its behalf) calls:

```bash
# List all catalog items (compact)
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint list

# List only model blueprints
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint list --type blueprint

# List model best-practices
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint list --domain model

# Get full content of specific items
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint get audit-log-entity enum-state-machine
```

### What NOT to Do

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Having the proposal-writer agent Read catalog files directly | 301 files. The agent would burn context on irrelevant items. The list-then-get pattern keeps context minimal. | `query_catalog.py list` for compact overview, then `get` for specific IDs |
| Creating a new Python module that imports from the cloned repo | Cloned repo has its own `.claude/scripts/` which is NOT in Python path. Import paths would be fragile. | Self-contained script with `--base-dir` argument |
| Pip-installing the query script | Consumer projects have no Python package management. All existing scripts are standalone files with stdlib-only imports. | Direct file delivery via .hbs template |
| JSON output from query script | Current output is human-readable tabular format. Agents parse both formats well. Adding JSON output adds complexity for no LLM benefit. | Keep existing text table output for `list`, full markdown for `get` |

---

## 3. Proposal-Writer Extension: Catalog Integration

### Problem

The proposal-writer agent needs to: (a) call `ensure_blueprint_catalog.sh` to ensure catalog availability, (b) call `query_catalog.py list` to survey available items, (c) select relevant items based on research context, (d) call `query_catalog.py get` to fetch full content, (e) embed selected content into proposal.md and tasks.md.

### Recommended Approach: Orchestrator-Side Catalog Preparation + Agent-Side Querying

| Component | Change Type | Purpose | Why |
|-----------|-------------|---------|-----|
| `proposal.md.hbs` (orchestrator) | Add Step 3a | Ensure catalog clone before dispatching proposal-writer | Orchestrator already runs Bash for registry queries and template_manager.py. Adding `bash .claude/scripts/ensure_blueprint_catalog.sh` follows the established pattern. The proposal-writer agent should NOT be responsible for infrastructure setup. |
| `judo-proposal-writer.md.hbs` (agent) | Add Bash tool + catalog instructions | Allow agent to call `query_catalog.py` via Bash | Agent needs Bash to run the query script. Currently proposal-writer has `Read, Write, Grep, Glob, AskUserQuestion`. Adding Bash requires guard updates. |
| `proposal_writer_guard.py.hbs` (guard) | Add Bash allowlist | Whitelist `python3` commands for query_catalog.py | Follows external-developer guard pattern: explicit command allowlist. Proposal-writer Bash should ONLY allow `python3 .claude/scripts/query_catalog.py`. |
| `judo-proposal-writer.md.hbs` (agent) | Add catalog query protocol | Instructions for list-then-get workflow | New section in agent template describing the 2-phase catalog query: list to survey, get to fetch. Content embedding rules for proposal.md and tasks.md. |

### Proposal-Writer Tool Addition

Current tools: `Read, Write, Grep, Glob, AskUserQuestion`

New tools: `Read, Write, Grep, Glob, Bash, AskUserQuestion`

The Bash addition requires a guard update. The existing `proposal_writer_guard.py` already handles tool allowlisting via the fail-closed pattern. Add Bash to the guard with a narrow allowlist:

```python
# In proposal_writer_guard.py
ALLOWED_BASH_COMMANDS = [
    "python3",  # For query_catalog.py
]

if tool_name == "Bash":
    command = tool_input.get("command", "")
    # Allow only python3 commands targeting query_catalog.py
    if command.strip().startswith("python3") and "query_catalog.py" in command:
        allow_response()
    block_response(
        f"Bash blocked: {AGENT_NAME} can only run catalog query commands. {GUIDANCE}"
    )
```

### Catalog Query Protocol (Agent Instructions)

The proposal-writer agent template gets a new section:

```markdown
## Blueprint Catalog Integration

When creating a proposal, query the blueprint catalog for relevant domain knowledge:

### Step 1: List Available Items

```bash
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint list
```

Review the compact listing. Identify items relevant to the change based on:
- Entity names matching research findings
- Domain matching (model/backend/frontend)
- Category matching (entity, interceptor, hook, etc.)

### Step 2: Get Relevant Content

```bash
python3 .claude/scripts/query_catalog.py --base-dir .claude/judo-blueprint get <id1> <id2> <id3>
```

Fetch full content for 3-10 most relevant items. Do NOT fetch all items.

### Step 3: Embed in Proposal

In proposal.md, add a `## Referenced Blueprints` section listing used items.
In tasks.md, embed blueprint content into task descriptions where relevant:
- Model blueprints: include creation mutations in model-designer task subjects
- Best practices: include convention guidance in developer task descriptions
```

### What NOT to Do

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| New agent (judo-catalog-researcher) | The milestone explicitly states NO new agents. Catalog querying is a proposal-writer responsibility. | Extend proposal-writer with Bash tool + catalog query instructions |
| New command (/judospec:catalog) | The milestone explicitly states NO new commands. Catalog access is part of the proposal workflow. | Catalog clone in proposal command Step 3a, querying in proposal-writer |
| Pre-loading all 301 items into agent context | Would consume ~500K tokens for items mostly irrelevant to any specific change. | list-then-get pattern: compact list (~5K tokens) then selective get (~2-10K tokens per item) |
| Having orchestrator query catalog and inject results | Orchestrator sandbox pattern forbids content reading. The orchestrator should only ensure infrastructure (clone), not read catalog content. | Agent queries catalog directly via Bash |
| WebFetch/WebSearch for catalog content | Catalog is local after clone. Web access adds latency and failure modes. | Local filesystem access via query_catalog.py |

---

## 4. Orchestrator Pipeline Extension

### Problem

The proposal command needs a new step to ensure the blueprint catalog is available before dispatching the proposal-writer.

### Recommended Approach: Add Step 3a to Proposal Command

| Component | Change | Purpose |
|-----------|--------|---------|
| `proposal.md.hbs` | New Step 3a between research validation (Step 2) and revise-mode detection (Step 3b) | Ensure catalog is cloned before proposal-writer dispatch |

The new step is minimal:

```markdown
### Step 3a: Ensure Blueprint Catalog

```bash
bash .claude/scripts/ensure_blueprint_catalog.sh
```

If exit code is non-zero, warn the user that blueprint catalog is unavailable (network/auth issue) but proceed -- catalog enrichment is optional, not blocking.
```

**Key design decision: Catalog unavailability is non-blocking.** The proposal-writer can still create valid proposals without catalog content. Missing catalog = degraded quality, not failure. This matches the pattern where missing web research doesn't block proposals.

### Context Files Extension

The `context_files.py` AGENT_CONTEXT mapping for `judo-proposal-writer` does NOT need changes. The proposal-writer accesses the catalog via Bash (query_catalog.py), not via `@` file references. The catalog files live outside the change directory structure (`judospec/changes/<id>/`), so they don't fit the context_files pattern.

---

## 5. Version Tracking and Freshness

### Problem

Consumer projects need to know which catalog version they have, and the proposal-writer needs to know if the catalog might be stale.

### Recommended Approach: SHA File + Optional Freshness Check

| Technology | Purpose | When Used |
|------------|---------|-----------|
| `.catalog-version` file | Stores current commit SHA | Written on clone/update, read by freshness check |
| `git ls-remote` | Compare remote HEAD against local SHA | Only when `--update` flag is passed; not on every proposal run |

### Freshness Policy

- **Default**: Clone once, never auto-update. Proposal command runs `ensure_blueprint_catalog.sh` (no `--update` flag) -- fast no-op if catalog exists.
- **Manual update**: User runs `bash .claude/scripts/ensure_blueprint_catalog.sh --update` to pull latest.
- **Future**: Config setting `blueprint_catalog_auto_update: true/false` in settings.json (deferred, not v2.0).

This avoids network calls on every proposal run. The catalog content (best practices from 26 projects) changes infrequently -- weekly at most.

---

## 6. Complete File Inventory

### New Files (created as .hbs templates)

| File | Type | Purpose |
|------|------|---------|
| `.claude/scripts/ensure_blueprint_catalog.sh.hbs` | Shell script template | Idempotent git clone/update of judo-blueprint catalog |
| `.claude/scripts/query_catalog.py.hbs` | Python script template | Catalog query script (list + get commands) |

### Modified Files

| File | Change | Purpose |
|------|--------|---------|
| `fullstack-project.yaml` | 2 new template registrations | Register ensure_blueprint_catalog.sh and query_catalog.py |
| `judo-proposal-writer.md.hbs` | Add Bash tool, catalog query protocol section, referenced blueprints output section | Enable agent to query catalog and embed results |
| `proposal_writer_guard.py.hbs` | Add Bash allowlist for query_catalog.py | Restrict proposal-writer Bash to catalog queries only |
| `proposal.md.hbs` (command) | Add Step 3a for catalog clone | Ensure catalog before dispatch |
| `gitignore` (or `.generator-ignore`) | Add `.claude/judo-blueprint/` | Exclude cloned catalog from consumer project git |

### Files NOT Changed

| File | Why Not |
|------|---------|
| `context_files.py.hbs` | Catalog is accessed via Bash (query_catalog.py), not @ references |
| `template_manager.py.hbs` | No new prerequisites or scaffolds needed for catalog |
| `research.md.hbs` (command) | Research does not query blueprints; that is proposal-writer's job |
| `format_agent_decision.py` | No new XML fields for proposal-writer's existing schema |
| Any guard hooks other than proposal-writer's | Only proposal-writer gets Bash for catalog queries |

---

## 7. Dependency Analysis

### Zero New External Dependencies

All technologies used are already available in consumer projects:
- **git**: Consumer projects are git repos (required for development)
- **bash**: Consumer projects run on Linux/macOS with bash (judo.sh dependency)
- **python3**: All JUDOSPEC hooks and scripts already require Python 3.11+
- **Python stdlib only**: query_catalog.py uses `os`, `re`, `sys`, `argparse` -- no pip installs

### Existing Pattern Compliance

| Pattern | How This Integration Follows It |
|---------|-------------------------------|
| Script delivery via .hbs | `ensure_blueprint_catalog.sh.hbs` and `query_catalog.py.hbs` match the 11 existing script templates |
| YAML registration with conditionExpression | Both scripts gated on `#shouldGenerateAgentCli()` |
| Guard fail-closed with allowlist | proposal_writer_guard.py Bash allowlist follows external_developer_guard.py pattern |
| Orchestrator prepares, agent executes | Proposal command clones catalog (Bash), proposal-writer queries it (Bash via guard) |
| Non-blocking enrichment | Missing catalog degrades quality but doesn't fail the pipeline |
| `permission: rwxrwx---` | Executable scripts match existing convention |

---

## Sources

- **judo-blueprint repo structure**: Direct filesystem analysis of `/home/botond/judo-blueprint/` (HIGH confidence)
- **query-catalog.py source**: Direct read of `/home/botond/judo-blueprint/.claude/scripts/query-catalog.py` (HIGH confidence)
- **Existing JUDOSPEC patterns**: Analysis of `fullstack-project.yaml`, `proposal.md.hbs`, `proposal_writer_guard.py.hbs`, `context_files.py.hbs`, `research_delta.py.hbs` (HIGH confidence)
- **Git sparse-checkout**: Available since git 2.25 (2020), consumer projects run git 2.25+ (MEDIUM confidence -- version not verified per-consumer)
- **Catalog size measurements**: `du -sh` of actual judo-blueprint directories: best-practices=1.2MB, model-blueprints=688KB, .claude/judo-cli.jar=95MB (HIGH confidence)
