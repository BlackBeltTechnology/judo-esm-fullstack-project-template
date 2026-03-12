# Phase 35: Restrict Agent Blueprint File Access - Research

**Researched:** 2026-03-11
**Domain:** Claude Code guard hooks, Python CLI commands, Handlebars templates
**Confidence:** HIGH

## Summary

This phase is a security hardening and DRY consolidation effort across 13+ guard hook templates, the upstream `query-catalog.py` script, and 2 agent definition templates. The core change is moving from a model where some agents could directly Read/Grep/Glob files inside `.blueprint-cache/` to a **zero direct file access** model where all blueprint content is accessed exclusively through `query-catalog.py` subcommands.

The implementation has three major work streams: (1) adding two new subcommands (`describe` and `search`) to the upstream `query-catalog.py` in the judo-blueprint repo, (2) adding two shared functions (`check_blueprint_cache_access` and `check_catalog_bash_access`) to `guard_common.py.hbs` and calling them from every guard, and (3) updating the blueprint searcher agent to use the new commands instead of direct Read/Grep, plus adding blueprint integration to the external developer agent.

**Primary recommendation:** Organize into 3 plans: (1) upstream query-catalog.py changes, (2) guard_common.py shared functions + all guard hook updates, (3) agent definition and documentation updates.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **No agent** may Read, Grep, or Glob files under `.blueprint-cache/` -- no exceptions
- ALL blueprint content access goes through `query-catalog.py` exclusively (via Bash tool)
- This replaces the previous model where searcher could Read BLUEPRINT.md directly and developers could theoretically Read any layer file
- Enforcement: shared function in `guard_common.py` called by every guard
- **`describe <id>`** -- returns BLUEPRINT.md frontmatter and description for one blueprint (replaces searcher's direct BLUEPRINT.md Read)
- **`search <pattern>`** -- greps across all BLUEPRINT.md files for keywords, returns matching blueprint IDs + relevant snippets (replaces searcher's direct Grep across BLUEPRINT.md files)
- Both commands respect `--base-dir <path>` parameter (consistent with existing `list` and `get`)
- Phase 35 includes these upstream changes in the judo-blueprint repo
- Per-agent access tiers as defined in CONTEXT.md table (searcher: list/describe/search; developers: get+list; verifier/proposal-writer: get; researchers/summarizer/backpropagator/testing: zero access)
- `check_blueprint_cache_access(tool, input)` blocks Read, Grep, and Glob of any path containing `.blueprint-cache/`
- `check_catalog_bash_access(command, allowed_subcommands, allowed_layers)` parameterized validation for query-catalog.py Bash commands
- Searcher agent: Remove Grep tool, keep Read tool (for judospec/changes/ artifacts), guard blocks .blueprint-cache/ Read/Grep/Glob
- Searcher 3-pass strategy becomes: list -> describe -> search (replaces list -> Read BLUEPRINT.md -> Grep BLUEPRINT.md)
- External developer gets backend+frontend catalog access (no model layer)
- External developer gets full blueprint integration: blueprint-rule.md reference, ensure_blueprint_cache.py call
- Proposal-writer keeps `get` whitelist (all layers, unrestricted) -- no describe, no search
- Backpropagator: zero blueprint access -- only reads verification.md text

### Claude's Discretion
- Exact regex patterns in shared guard functions for path matching and command validation
- Error messages when blocked (wording, detail level)
- How `query-catalog.py search` formats output (matching IDs + context snippets)
- How `query-catalog.py describe` formats output (full frontmatter vs description only)
- Whether archiver and summarizer guards need the shared function call (they're already locked down via Read path restriction)
- Order of guard checks (blueprint cache check before or after existing checks)

### Deferred Ideas (OUT OF SCOPE)
- Read access for BLUEPRINT.md descriptions only: Decided `describe` command is cleaner
- Searcher keeping Grep as fallback: `search` command replaces Grep entirely
- Tightening external developer's python3 whitelist: Kept general python3 allowed
- Blueprint-rule.md for proposal-writer: Decided against since proposal command handles ensure at Step 3a
</user_constraints>

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 | 3.12+ | Guard hooks, CLI scripts | Already used across all guards and scripts |
| Handlebars (.hbs) | N/A | Template rendering | Project template engine -- all guard files are .hbs templates |
| argparse | stdlib | CLI argument parsing | Already used in query-catalog.py |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| re (stdlib) | N/A | Regex path matching in guards | For `.blueprint-cache/` path detection |
| os (stdlib) | N/A | File path operations | For path normalization in guards |

### Alternatives Considered
None -- this phase uses only existing project patterns and Python stdlib.

## Architecture Patterns

### Recommended Change Organization

```
Upstream (judo-blueprint repo):
  query-catalog.py          # Add describe + search subcommands

Template repo:
  .claude/hooks/judospec/guards/
    guard_common.py.hbs                    # Add 2 shared functions
    blueprint_searcher_guard.py.hbs        # Rewrite: use shared functions, simplify
    model_designer_guard.py.hbs            # Replace validate_catalog_command with shared
    backend_developer_guard.py.hbs         # Replace validate_catalog_command with shared
    frontend_developer_guard.py.hbs        # Replace validate_catalog_command with shared
    external_developer_guard.py.hbs        # Add shared function calls
    verifier_guard.py.hbs                  # Replace validate_query_catalog_command with shared
    proposal_writer_guard.py.hbs           # Replace validate_bash_command with shared
    backpropagator_guard.py.hbs            # Add shared function calls (zero access)
    model_researcher_guard.py.hbs          # Add shared function calls (zero access)
    backend_researcher_guard.py.hbs        # Add shared function calls (zero access)
    frontend_researcher_guard.py.hbs       # Add shared function calls (zero access)
    integration_testing_guard.py.hbs       # Add shared function calls (zero access)
    e2e_testing_guard.py.hbs               # Add shared function calls (zero access)
  .claude/agents/
    judo-blueprint-searcher.md.hbs         # Remove Grep tool, update 3-pass docs
    judo-external-developer.md.hbs         # Add Blueprint Access section, blueprint-rule.md ref
  .claude/rules/
    blueprint-rule.md.hbs                  # May need describe/search command references
  .claude/commands/judospec/
    proposal.md.hbs                        # Update searcher dispatch prompt
```

### Pattern 1: Shared Guard Function with Per-Agent Parameterization

**What:** Two new functions in `guard_common.py.hbs` that every guard calls with agent-specific parameters.
**When to use:** Every guard hook's main() function, early in the validation chain.

```python
# In guard_common.py.hbs:

BLUEPRINT_CACHE_PATTERN = re.compile(r'(^|/)\.blueprint-cache/')

def check_blueprint_cache_access(tool_name: str, tool_input: dict) -> None:
    """Block Read, Grep, and Glob of any path containing .blueprint-cache/.

    Call this from every guard before allowing Read/Grep/Glob.
    Returns None if no match (caller continues).
    Calls block_response() and exits if .blueprint-cache/ path detected.
    """
    if tool_name == "Read":
        path = tool_input.get("file_path", "").replace("\\", "/")
        if ".blueprint-cache/" in path:
            block_response(
                "Direct file access to .blueprint-cache/ is not permitted. "
                "Use query-catalog.py commands to access blueprint content."
            )
    elif tool_name == "Grep":
        path = tool_input.get("path", "").replace("\\", "/")
        glob_val = tool_input.get("glob", "")
        if ".blueprint-cache/" in path or ".blueprint-cache/" in glob_val:
            block_response(
                "Grep access to .blueprint-cache/ is not permitted. "
                "Use 'query-catalog.py search <pattern>' to search blueprint content."
            )
    elif tool_name == "Glob":
        path = tool_input.get("path", "").replace("\\", "/")
        pattern = tool_input.get("pattern", "")
        if ".blueprint-cache/" in path or ".blueprint-cache/" in pattern:
            block_response(
                "Glob access to .blueprint-cache/ is not permitted. "
                "Use 'query-catalog.py list' to discover available blueprints."
            )


def check_catalog_bash_access(command: str, allowed_subcommands: list,
                               allowed_layers: list, agent_name: str) -> None:
    """Validate query-catalog.py Bash commands against per-agent policy.

    Returns None if command is not a query-catalog.py command (caller continues).
    Calls allow_response() for valid commands.
    Calls block_response() for invalid commands.

    Args:
        command: The Bash command string
        allowed_subcommands: List of allowed subcommands (e.g., ['list', 'get'])
        allowed_layers: List of allowed --layer values (e.g., ['model']).
                       Empty list means no layer-specific commands allowed.
        agent_name: Agent name for error messages
    """
    if "query-catalog.py" not in command:
        return  # Not a catalog command -- fall through

    parts = command.split()

    # Empty whitelist: block everything
    if not allowed_subcommands:
        block_response(
            f"query-catalog.py access is not permitted for {agent_name}. "
            "This agent does not have blueprint catalog access."
        )

    # Must have --base-dir
    if "--base-dir" not in parts:
        block_response(
            f"query-catalog.py requires --base-dir judospec/.blueprint-cache/ "
            f"for {agent_name}."
        )

    # Check which subcommand is being used
    for subcmd in ['list', 'get', 'describe', 'search']:
        if subcmd in parts:
            if subcmd not in allowed_subcommands:
                block_response(
                    f"query-catalog.py '{subcmd}' is not allowed for {agent_name}. "
                    f"Allowed subcommands: {', '.join(allowed_subcommands)}."
                )
            # Subcommand is allowed -- check layer restrictions for 'get'
            if subcmd == 'get' and '--layer' in parts and allowed_layers:
                layer_idx = parts.index('--layer') + 1
                if layer_idx < len(parts) and parts[layer_idx] not in allowed_layers:
                    block_response(
                        f"query-catalog.py get --layer {parts[layer_idx]} is not allowed for "
                        f"{agent_name}. Allowed layers: {', '.join(allowed_layers)}."
                    )
            allow_response()

    # No recognized subcommand found
    block_response(
        f"query-catalog.py subcommand not recognized for {agent_name}. "
        f"Allowed: {', '.join(allowed_subcommands)}."
    )
```

### Pattern 2: Per-Guard Integration

**What:** Each guard calls the two shared functions at the right point in their validation flow.
**When to use:** Every guard's main() function.

```python
# Example: backend_developer_guard.py.hbs (after changes)
# Replace the duplicated validate_catalog_command with shared function call

from guard_common import (
    block_response, allow_response, parse_hook_input, validate_required_fields,
    check_model_file_access, reject_shell_metacharacters, check_bash_model_access,
    is_in_generator_ignore,
    check_blueprint_cache_access, check_catalog_bash_access,  # NEW
)

def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)

    if tool_name == "Glob":
        # Check blueprint cache before allowing
        check_blueprint_cache_access(tool_name, tool_input)
        allow_response()

    check_model_file_access(tool_name, tool_input)

    # Block .blueprint-cache/ Read/Grep access
    check_blueprint_cache_access(tool_name, tool_input)

    if tool_name in ("Read", "Grep"):
        allow_response()

    if tool_name == "Bash":
        command = tool_input.get("command", "").strip()
        reject_shell_metacharacters(command, AGENT_NAME)
        check_bash_model_access(command)
        # ... existing build checks ...
        # Replace validate_catalog_command() call:
        check_catalog_bash_access(
            command,
            allowed_subcommands=['get', 'list'],
            allowed_layers=['backend'],
            agent_name=AGENT_NAME
        )
        allow_response()
    # ... rest of main ...
```

### Pattern 3: Zero-Access Guard Integration

**What:** Guards for agents with no blueprint access call shared functions with empty whitelists.
**When to use:** Researcher guards, testing guards, backpropagator, summarizer (if included).

```python
# Example: model_researcher_guard.py.hbs (after changes)
from guard_common import (
    ...,
    check_blueprint_cache_access, check_catalog_bash_access,  # NEW
)

def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)

    if tool_name == "Glob":
        check_blueprint_cache_access(tool_name, tool_input)  # Block .blueprint-cache/
        allow_response()

    # Block .blueprint-cache/ Read/Grep
    check_blueprint_cache_access(tool_name, tool_input)

    if tool_name in ("Read", "Grep"):
        allow_response()

    if tool_name == "Bash":
        command = tool_input.get("command", "").strip()
        # Block any query-catalog.py attempt (empty whitelist)
        check_catalog_bash_access(command, allowed_subcommands=[], allowed_layers=[], agent_name=AGENT_NAME)
        # ... existing bash validation ...
```

### Pattern 4: Upstream query-catalog.py -- describe subcommand

**What:** New `describe` subcommand returns BLUEPRINT.md frontmatter + body text without implementation layers.
**Output format:** Frontmatter fields (id, title, score, description, category, etc.) followed by the markdown body of BLUEPRINT.md.

```python
def cmd_describe(args, base_dir):
    """Show frontmatter and description of one or more blueprints."""
    for item_id in args.ids:
        bp_dir = os.path.join(base_dir, "model-blueprints", item_id)
        bp_file = os.path.join(bp_dir, "BLUEPRINT.md")
        if not os.path.isfile(bp_file):
            # Fallback: scan directories
            found = False
            blueprints_dir = os.path.join(base_dir, "model-blueprints")
            if os.path.isdir(blueprints_dir):
                for entry in os.listdir(blueprints_dir):
                    subdir = os.path.join(blueprints_dir, entry)
                    candidate = os.path.join(subdir, "BLUEPRINT.md")
                    if os.path.isfile(candidate):
                        meta, _ = parse_frontmatter(candidate)
                        if meta and meta.get("id") == item_id:
                            bp_file = candidate
                            found = True
                            break
            if not found:
                print(f"ERROR: Blueprint '{item_id}' not found.", file=sys.stderr)
                continue

        meta, content = parse_frontmatter(bp_file)
        if not meta:
            print(f"ERROR: Could not parse frontmatter for '{item_id}'.", file=sys.stderr)
            continue

        print(f"=== {item_id} ===")
        print(content)  # Full BLUEPRINT.md (frontmatter + body, no layer files)
        print()
```

### Pattern 5: Upstream query-catalog.py -- search subcommand

**What:** New `search` subcommand greps across BLUEPRINT.md files for a pattern and returns matching IDs with context snippets.
**Output format:** One block per match with blueprint ID, matching line, and surrounding context.

```python
def cmd_search(args, base_dir):
    """Search across BLUEPRINT.md files for a pattern."""
    pattern = re.compile(args.pattern, re.IGNORECASE)
    results = []

    blueprints_dir = os.path.join(base_dir, "model-blueprints")
    if not os.path.isdir(blueprints_dir):
        print("No model-blueprints directory found.", file=sys.stderr)
        return

    for entry in sorted(os.listdir(blueprints_dir)):
        subdir = os.path.join(blueprints_dir, entry)
        if not os.path.isdir(subdir):
            continue
        bp_file = os.path.join(subdir, "BLUEPRINT.md")
        if not os.path.isfile(bp_file):
            continue

        meta, content = parse_frontmatter(bp_file)
        if not meta:
            continue

        # Search through content lines
        lines = content.split('\n')
        matches = []
        for i, line in enumerate(lines):
            if pattern.search(line):
                # Capture context: line number and surrounding lines
                start = max(0, i - 1)
                end = min(len(lines), i + 2)
                snippet = '\n'.join(lines[start:end])
                matches.append((i + 1, snippet))

        if matches:
            results.append((meta.get('id', entry), meta.get('title', '?'),
                          meta.get('score', 0), matches))

    if not results:
        print(f"No matches for pattern '{args.pattern}'.")
        return

    for bp_id, title, score, matches in results:
        print(f"=== {bp_id} (score: {score}) ===")
        print(f"Title: {title}")
        for line_num, snippet in matches:
            print(f"  Line {line_num}:")
            for sline in snippet.split('\n'):
                print(f"    {sline}")
        print()

    print(f"Found matches in {len(results)} blueprint(s).")
```

### Anti-Patterns to Avoid

- **Duplicating catalog validation logic per guard:** The existing `validate_catalog_command()` is copy-pasted across 4 guards. The shared function replaces all of them.
- **Checking `.blueprint-cache/` after tool-specific allows:** The `check_blueprint_cache_access` must run BEFORE `allow_response()` for Read/Grep/Glob, otherwise a guard that does `if tool == "Read": allow_response()` would bypass the check.
- **Forgetting Glob in blueprint cache blocking:** CONTEXT.md explicitly says Glob of `.blueprint-cache/` must also be blocked. Most guards currently do `if Glob: allow_response()` unconditionally -- this must be updated.
- **Using simple string `in` for path matching without normalization:** Always normalize backslashes to forward slashes before checking `.blueprint-cache/` substring.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Blueprint content search | Custom Grep in guard | `query-catalog.py search` | Centralizes search logic, enforces access model |
| Blueprint description lookup | Direct BLUEPRINT.md Read | `query-catalog.py describe` | No direct file access needed |
| Per-guard catalog validation | Copy-paste `validate_catalog_command()` | `check_catalog_bash_access()` in guard_common | DRY -- one function, parameterized per agent |
| Per-guard .blueprint-cache blocking | Ad-hoc path checks in each guard | `check_blueprint_cache_access()` in guard_common | Uniform enforcement, single point of change |

**Key insight:** The current codebase has `validate_catalog_command()` copy-pasted across 4 guards (model_designer, backend_developer, frontend_developer, each with identical logic). The verifier has its own `validate_query_catalog_command()` with different logic. Consolidating into a single parameterized function eliminates 100+ lines of duplicated code.

## Common Pitfalls

### Pitfall 1: Guard Check Ordering
**What goes wrong:** Blueprint cache check runs after an early `allow_response()` for Read/Grep/Glob, bypassing the restriction.
**Why it happens:** Many guards have `if tool_name in ("Read", "Grep"): allow_response()` early in main(). If `check_blueprint_cache_access()` is added after this, it never runs.
**How to avoid:** Call `check_blueprint_cache_access()` BEFORE any `allow_response()` for Read, Grep, or Glob tools. For Glob, check before the unconditional allow.
**Warning signs:** Guard allows Read of `.blueprint-cache/BLUEPRINT.md` despite the shared function being imported.

### Pitfall 2: Glob Unconditional Allow
**What goes wrong:** Every guard currently has `if tool_name == "Glob": allow_response()` as the first check. This must now be gated by the blueprint cache check.
**Why it happens:** Glob was always considered safe (returns paths only, no content). But in the zero-direct-access model, even path discovery of `.blueprint-cache/` is blocked to prevent agents from knowing blueprint directory structure.
**How to avoid:** Change every guard's Glob handling to: check blueprint cache first, then allow.
**Warning signs:** Agent can Glob `.blueprint-cache/model-blueprints/*/` to discover blueprint IDs.

### Pitfall 3: Searcher Agent Grep Removal Impact
**What goes wrong:** Searcher agent still references Grep in its hooks matcher after Grep tool is removed.
**Why it happens:** The hook matcher `"Bash|Read|Grep"` in the agent YAML fires the guard for Grep calls. If Grep is removed from the `tools:` line but the matcher still references it, the matcher is harmless (just never fires for Grep) but creates confusion.
**How to avoid:** Update both the `tools:` line (remove Grep) and the matcher pattern (remove `|Grep` or leave as-is since it's harmless). Clean approach: update both.
**Warning signs:** Agent definition has tool not listed in tools but still in matcher.

### Pitfall 4: External Developer python3 Whitelist vs Catalog Access
**What goes wrong:** External developer's Bash whitelist allows `python3` generically, which means any python3 command passes. The catalog validation must intercept before the generic python3 allow.
**Why it happens:** The external developer guard has `if cmd_word in BASH_WHITELIST: allow_response()` where BASH_WHITELIST includes `python3`. If `check_catalog_bash_access()` is called after this check, catalog commands sail through as generic python3.
**How to avoid:** Call `check_catalog_bash_access()` BEFORE the generic whitelist check. The shared function only acts on `query-catalog.py` commands, so it won't interfere with other python3 calls.
**Warning signs:** External developer can run `python3 query-catalog.py get <id> --layer model` (model layer should be blocked).

### Pitfall 5: Best-Practice List Validation in Shared Function
**What goes wrong:** The existing `validate_catalog_command()` has special logic for `list --type best-practice --domain <domain>`. The shared function must replicate this for developer agents but also allow the simpler `list` for the searcher.
**Why it happens:** Searcher needs bare `list` (all blueprints). Developers need `list --type best-practice --domain <their-domain>` only. A naive shared function might not distinguish.
**How to avoid:** The shared function allows `list` if it's in `allowed_subcommands`. The per-developer constraints on `--type best-practice --domain <domain>` can be handled as additional validation within the shared function or left to the existing specific logic. Given that developers' list is already restricted by the current guards, the shared function should preserve this: when `list` is allowed AND `allowed_layers` is non-empty (indicating a domain-scoped agent), validate the `--type best-practice --domain` constraint.
**Warning signs:** Developer agent can run bare `list` without `--type best-practice --domain <domain>`.

### Pitfall 6: Upstream File in Different Repo
**What goes wrong:** The `query-catalog.py` changes are in the `judo-blueprint` repo, not the template repo. Planner must account for cross-repo work.
**Why it happens:** This phase explicitly states "Phase 35 includes these upstream changes in the judo-blueprint repo."
**How to avoid:** Plan tasks that clearly indicate which repo each task targets. Upstream changes must be committed to the `judo-blueprint` repo independently.
**Warning signs:** Tasks reference paths like `judospec/.blueprint-cache/query-catalog.py` (consumer path) instead of the source repo path `/home/botond/judo-blueprint/query-catalog.py`.

## Code Examples

### Existing Guard Pattern (current duplication)

The `validate_catalog_command()` function is duplicated verbatim in:
- `model_designer_guard.py.hbs` (lines 35-85)
- `backend_developer_guard.py.hbs` (lines 58-108)
- `frontend_developer_guard.py.hbs` (lines 59-109)

All three are identical except called with different `agent_layer`/`agent_domain`/`agent_name` parameters.

The `verifier_guard.py.hbs` has a different `validate_query_catalog_command()` (lines 60-105) that enforces `get` only with `--layer` required.

The `proposal_writer_guard.py.hbs` has inline validation (lines 37-61) that allows `get` only.

The `blueprint_searcher_guard.py.hbs` has inline validation (lines 40-66) that allows `list` only.

### Searcher Agent Updated 3-Pass Strategy (target state)

```markdown
## Three-Pass Search Strategy

### Pass 1: Title + Score Match
python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list

### Pass 2: Description Confirmation
python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ describe <blueprint-id>

### Pass 3: Keyword Search
python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ search <keyword>
```

### External Developer Guard -- Target Catalog Integration

```python
# In external_developer_guard.py.hbs validate_bash_command():
def validate_bash_command(command):
    if not command:
        return
    reject_shell_metacharacters(command, AGENT_NAME)
    check_bash_model_access(command)

    # Catalog access: backend+frontend layers only
    check_catalog_bash_access(
        command,
        allowed_subcommands=['get', 'list'],
        allowed_layers=['backend', 'frontend'],
        agent_name=AGENT_NAME
    )

    # ... existing JUDO blocklist + whitelist checks ...
```

## Comprehensive File Impact Analysis

### Files Modified (Template Repo)

| File | Change Type | Scope |
|------|-------------|-------|
| `guard_common.py.hbs` | Add 2 functions (~60 lines) | `check_blueprint_cache_access`, `check_catalog_bash_access` |
| `blueprint_searcher_guard.py.hbs` | Major rewrite | Remove Read/Grep validation, add shared function calls, allow describe+search+list |
| `model_designer_guard.py.hbs` | Replace function | Remove local `validate_catalog_command`, call shared |
| `backend_developer_guard.py.hbs` | Replace function | Remove local `validate_catalog_command`, call shared |
| `frontend_developer_guard.py.hbs` | Replace function | Remove local `validate_catalog_command`, call shared |
| `external_developer_guard.py.hbs` | Add catalog validation | Add shared function calls, catalog tier: backend+frontend |
| `verifier_guard.py.hbs` | Replace function | Remove local `validate_query_catalog_command`, call shared |
| `proposal_writer_guard.py.hbs` | Replace inline validation | Call shared function instead |
| `backpropagator_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `model_researcher_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `backend_researcher_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `frontend_researcher_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `integration_testing_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `e2e_testing_guard.py.hbs` | Add blocking | Add shared function calls (zero access) |
| `judo-blueprint-searcher.md.hbs` | Update agent definition | Remove Grep tool, update 3-pass docs |
| `judo-external-developer.md.hbs` | Update agent definition | Add Blueprint Access section, blueprint-rule.md ref |
| `proposal.md.hbs` | Update searcher dispatch | Update 3-pass instructions in Task prompt |
| `blueprint-rule.md.hbs` | Potential update | May need `describe`/`search` references if agents use them |

### Files Modified (Upstream judo-blueprint Repo)

| File | Change Type | Scope |
|------|-------------|-------|
| `query-catalog.py` | Add 2 subcommands (~80 lines) | `describe` and `search` with argparse integration |

### Guard Decision Matrix (for shared function parameterization)

| Guard File | `allowed_subcommands` | `allowed_layers` | Notes |
|------------|----------------------|------------------|-------|
| blueprint_searcher | `['list', 'describe', 'search']` | `[]` | No get, no layers |
| model_designer | `['get', 'list']` | `['model']` | list restricted to `--type best-practice --domain model` |
| backend_developer | `['get', 'list']` | `['backend']` | list restricted to `--type best-practice --domain backend` |
| frontend_developer | `['get', 'list']` | `['frontend']` | list restricted to `--type best-practice --domain frontend` |
| external_developer | `['get', 'list']` | `['backend', 'frontend']` | list restricted to `--type best-practice --domain backend/frontend` |
| verifier | `['get']` | `['model', 'backend', 'frontend']` | get only, all layers |
| proposal_writer | `['get']` | `['model', 'backend', 'frontend']` | get only, all layers (unrestricted) |
| backpropagator | `[]` | `[]` | Zero access |
| model_researcher | `[]` | `[]` | Zero access |
| backend_researcher | `[]` | `[]` | Zero access |
| frontend_researcher | `[]` | `[]` | Zero access |
| integration_testing | `[]` | `[]` | Zero access |
| e2e_testing | `[]` | `[]` | Zero access |
| archiver | Discretion: possibly skip | N/A | Already restricted to `judospec/` reads |
| summarizer | Discretion: possibly skip | N/A | Already restricted to `judospec/` reads |
| git_manager | N/A | N/A | No Read/Bash for catalog |
| web_researcher | N/A | N/A | No Read/Bash for catalog |

### Archiver/Summarizer Decision

The archiver and summarizer guards already restrict Read to `judospec/` paths only. Since `.blueprint-cache/` is under `judospec/.blueprint-cache/`, the `judospec/` prefix check would actually ALLOW reads there. Therefore:

- **Archiver:** `validate_read()` allows `"judospec/" in file_path and file_path.endswith(".md")`. This WOULD match `judospec/.blueprint-cache/.../BLUEPRINT.md`. The shared function SHOULD be called here.
- **Summarizer:** Same pattern -- would allow `.blueprint-cache/` reads. The shared function SHOULD be called here.

**Recommendation:** Add `check_blueprint_cache_access` to both archiver and summarizer guards, called before their existing Read validation. This closes the gap.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Searcher reads BLUEPRINT.md directly | Searcher uses `describe` command | Phase 35 | No direct file access |
| Searcher greps BLUEPRINT.md files | Searcher uses `search` command | Phase 35 | No direct file access |
| Per-guard `validate_catalog_command()` copy-paste | Shared `check_catalog_bash_access()` in guard_common | Phase 35 | DRY, single point of change |
| Selective .blueprint-cache blocking (some agents) | Universal .blueprint-cache blocking (all agents) | Phase 35 | Zero-trust model |

## Open Questions

1. **Shared function: list validation nuance for developer agents**
   - What we know: Developers can only `list --type best-practice --domain <their-domain>`. Searcher can use bare `list`.
   - What's unclear: Should the shared function encode the `--type best-practice --domain` constraint, or should developer guards add that check after the shared function?
   - Recommendation: Have the shared function accept an optional `list_constraints` parameter (dict with required flags) that developer guards pass. This keeps all validation in one place. Alternatively, the developer guards can add a post-check. Given the CONTEXT.md emphasis on "uniform pattern, every guard uses the same function," the richer shared function is preferred.

2. **External developer agent definition updates**
   - What we know: External developer needs a `## Blueprint Access` section and `@.claude/rules/blueprint-rule.md` reference.
   - What's unclear: Whether the external developer's hook matcher needs updating (currently `"Read|Bash|Write|Edit"` for the guard).
   - Recommendation: The external developer guard matcher should include Grep and Glob if those tools are in the agent's tool list. Currently tools are `Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`. The guard matcher `"Read|Bash|Write|Edit"` does NOT fire for Grep or Glob. Since Glob is now also restricted for .blueprint-cache, the matcher should be updated to `"Read|Grep|Glob|Bash|Write|Edit"` to ensure `check_blueprint_cache_access` runs for Grep and Glob too.

3. **`describe` output format**
   - What we know: Returns BLUEPRINT.md frontmatter and description.
   - What's unclear: Full BLUEPRINT.md content (including body text) vs just frontmatter fields?
   - Recommendation: Return the full BLUEPRINT.md content (frontmatter + body text). This is what the searcher currently reads via direct Read. The `describe` command just restricts to BLUEPRINT.md only (no layer files), which is the intent.

## Validation Architecture

> Note: `workflow.nyquist_validation` is not explicitly set in config.json, treating as enabled.

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Manual verification via `mvn clean install` (template build) |
| Config file | `pom.xml` (Maven) |
| Quick run command | `mvn clean install -f judo-esm-fullstack-project-template-root/pom.xml` |
| Full suite command | `mvn clean install` |

### Phase Requirements --> Test Map

No formal requirement IDs were assigned for Phase 35. Testing is behavioral verification:

| Behavior | Test Type | Verification Method |
|----------|-----------|-------------------|
| guard_common.py compiles without errors | build | `mvn clean install` succeeds |
| All guards import shared functions | build | Template renders, Python imports work |
| query-catalog.py describe command works | manual | Run in judo-blueprint repo |
| query-catalog.py search command works | manual | Run in judo-blueprint repo |
| Searcher agent definition has no Grep tool | manual | Inspect generated agent file |
| External developer agent has Blueprint Access section | manual | Inspect generated agent file |

### Sampling Rate
- **Per task commit:** `mvn clean install -f judo-esm-fullstack-project-template-root/pom.xml`
- **Per wave merge:** `mvn clean install`
- **Phase gate:** Full build green, manual inspection of generated files

### Wave 0 Gaps
None -- existing build infrastructure covers template compilation. Guard hook Python files are validated at template render time and at consumer project runtime, not via automated unit tests.

## Sources

### Primary (HIGH confidence)
- Direct codebase inspection: all 16 guard hook files, guard_common.py, 2 agent definitions, blueprint-rule.md, proposal.md command, query-catalog.py
- CONTEXT.md: User decisions locked during discuss phase (2026-03-10)
- STATE.md: Project history and accumulated decisions from Phases 29-34

### Secondary (MEDIUM confidence)
- REQUIREMENTS.md: v2.0 requirements context (completed requirements provide pattern reference)

### Tertiary (LOW confidence)
- None -- all findings are from direct codebase inspection

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - all Python stdlib, existing patterns
- Architecture: HIGH - extending well-established guard hook system with two new shared functions
- Pitfalls: HIGH - identified from direct reading of all 16+ guard files and their validation flows
- Upstream changes: HIGH - query-catalog.py source read directly, argparse patterns clear

**Research date:** 2026-03-11
**Valid until:** Indefinite (project-specific patterns, not external library versions)
