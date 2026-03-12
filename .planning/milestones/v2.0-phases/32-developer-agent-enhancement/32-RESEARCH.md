# Phase 32: Developer Agent Enhancement - Research

**Researched:** 2026-03-10
**Domain:** Claude Code agent guard hooks, query-catalog.py integration, agent documentation patterns
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Task blueprint discovery**
- Agent reads its own entry from tasks.md to find the `blueprints:` field (YAML list)
- Context_files.py already injects `@judospec/changes/{id}/tasks.md` in agent prompts — agent just reads it
- Agent parses YAML to extract blueprint IDs — same pattern as extracting `generator_ignore` field
- Task ID is passed in the prompt, agent finds matching entry in tasks.md
- No apply-command modification needed — existing context_files.py pattern sufficient

**Layer query pattern**
- Direct Bash (guarded) — agents call `query-catalog.py` via Bash tool, guard whitelists specific patterns
- Follows Phase 31 proposal-writer pattern: guarded Bash access for catalog queries
- `query-catalog.py get <id> --layer <domain>` returns full layer file content to stdout — no separate Read needed
- Agent receives layer implementation directly in Bash output
- Guard enforces `--base-dir judospec/.blueprint-cache/` in all query-catalog.py calls

**Blueprint layer access (DEV-01, DEV-02, DEV-03)**
- Model-designer: `get <id> --layer model` only
- Backend-developer: `get <id> --layer backend` only
- Frontend-developer: `get <id> --layer frontend` only
- Cross-layer access blocked by guard
- Missing layer: query-catalog.py returns error (exit 1), agent continues with remaining blueprints
- Missing cache: guard blocks with guidance message only if agent has blueprints to query (conditional blocking)

**Best-practice discovery (DEV-04)**
- Proactive discovery at task start — agents list best-practices before implementation to inform approach
- Pattern matches Phase 30 searcher: list by score → match against context → select high-scoring → get content
- Match against task description + proposal context (description.md, proposal.md, tasks.md)
- No cap on number of best-practices — select all relevant above relevance threshold
- Agents become mini-searchers for best-practices in their domain

**Best-practice access pattern**
- `query-catalog.py list --type best-practice --domain model/backend/frontend` to discover
- Match best-practice IDs against task context (entity names, patterns, keywords)
- `query-catalog.py get <bp-id>` to retrieve full content (no --layer flag for BPs)
- Best-practices are domain-sorted in catalog structure — list filtering scopes discovery
- get command allowed freely after list domain filtering (agent self-limits based on list results)

**Guard hook modifications**
- Update existing guards: model_designer_guard.py, backend_developer_guard.py, frontend_developer_guard.py
- Blueprint access (get command):
  - Whitelist `query-catalog.py get <id> --layer <agent-domain>`
  - Block `list` for blueprints (searcher's job only)
  - Require `--base-dir judospec/.blueprint-cache/`
- Best-practice access (list command):
  - Whitelist `query-catalog.py list --type best-practice --domain <agent-domain>`
  - Enforce domain restriction: model-designer gets `--domain model` only, etc.
- Best-practice access (get command):
  - Whitelist `query-catalog.py get <bp-id>` (no domain enforcement — agent filtered by list)
  - Require `--base-dir judospec/.blueprint-cache/`
- Error handling: let query-catalog.py script handle validation and error messages (exit 1 with text)
- Conditional blocking: only block if agent has blueprints to query (checks blueprints field first)

**Documentation pattern**
- Create `blueprint-rule.md` alongside existing rule files (task-protocol.md, xml-rule.md, templating-rule.md)
- Developer agent files @-reference the rule: `@.claude/rules/blueprint-rule.md`
- Rule documents: query-catalog.py usage, list/get patterns, layer access, workflow steps
- Consistent with existing shared rule pattern

**Agent file structure**
- Each developer agent gets a new `## Blueprint Access` section
- Documents: reading tasks.md for blueprints, query-catalog.py commands, workflow order
- Section placed after existing domain-specific sections, before Output Schema

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py whitelisting
- Relevance threshold for best-practice matching (how "relevant" is relevant enough)
- How to structure blueprint-rule.md content (workflow steps, examples, reference)
- Order of operations: when to query blueprints vs best-practices during task execution
- Error message wording for missing cache or invalid blueprint IDs

### Deferred Ideas (OUT OF SCOPE)
- Shared common function for catalog access: Considered DRY pattern (guard_common.py function for all agents) but decided to update each guard directly for clarity and maintainability
- Separate blueprint_access_guard.py: Considered centralized guard but chose to modify existing guards — keeps agent permissions co-located with agent configuration
- Support both old and new BP structures: Best-practices already domain-sorted, no layer restructure needed
- Auto-detection of best-practices: Decided on proactive discovery (list before implementation) rather than runtime pattern matching
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| DEV-01 | Model-designer can query `model.md` layer for blueprints mentioned in their tasks via query-catalog.py | Guard whitelist pattern confirmed; Bash validation logic in model_designer_guard.py fully understood |
| DEV-02 | Backend-developer can query `backend.md` layer for blueprints mentioned in their tasks via query-catalog.py | backend_developer_guard.py.hbs existing structure confirmed; Bash validation extension point clear |
| DEV-03 | Frontend-developer can query `frontend.md` layer for blueprints mentioned in their tasks via query-catalog.py | frontend_developer_guard.py.hbs existing structure confirmed; Bash validation extension point clear |
| DEV-04 | Developer agents have best-practices available as pattern-matching reference — auto-query when work matches a best-practice pattern name | query-catalog.py `list --type best-practice --domain` command confirmed from Phase 29/30; proactive discovery pattern matches Phase 30 searcher workflow |
</phase_requirements>

## Summary

Phase 32 wires query-catalog.py access into all three developer agents (model-designer, backend-developer, frontend-developer) so they can retrieve domain-specific blueprint implementation layers and proactively discover best-practices from the catalog. The phase requires three guard hook modifications, a new shared rule file, and documentation additions to three agent files.

The implementation builds entirely on established patterns from Phases 29-31. The guard hook extension follows the same whitelist approach used in proposal_writer_guard.py (Phase 31) and blueprint_searcher_guard.py (Phase 30). The existing guard_common.py infrastructure handles all blocking/allowing. The `query-catalog.py` script interface is already proven functional from Phase 29. The agent file documentation pattern mirrors how `@.claude/rules/templating-rule.md` is referenced from judo-proposal-writer.md.hbs today.

The key design insight from CONTEXT.md is that agents DO NOT need separate guard files — the existing three developer guards are modified in-place. The new `blueprint-rule.md` shared rule keeps documentation DRY across all three agents. Blueprint lookup (DEV-01/02/03) is driven by the `blueprints:` field injected into tasks.md by Phase 31's proposal-writer. Best-practice discovery (DEV-04) is proactive — agents run `list --type best-practice --domain <X>` at task start and match results against their task context.

**Primary recommendation:** Implement in two sequential tasks — (1) create blueprint-rule.md.hbs + update all three guard hooks + register in fullstack-project.yaml, (2) update all three agent .md.hbs files with new `## Blueprint Access` section + @-reference to blueprint-rule.md. No new infrastructure; no new agent files; no new commands.

## Standard Stack

### Core
| Component | Location | Purpose | Notes |
|-----------|----------|---------|-------|
| model_designer_guard.py.hbs | `.claude/hooks/judospec/guards/` | MODIFY: add query-catalog.py whitelist for blueprint get (model layer) and best-practice list+get | Currently allows judo-cli.jar + rejects metacharacters |
| backend_developer_guard.py.hbs | `.claude/hooks/judospec/guards/` | MODIFY: add query-catalog.py whitelist for blueprint get (backend layer) and best-practice list+get | Currently blocks builds, restricts Write paths |
| frontend_developer_guard.py.hbs | `.claude/hooks/judospec/guards/` | MODIFY: add query-catalog.py whitelist for blueprint get (frontend layer) and best-practice list+get | Currently blocks builds, restricts Write paths |
| blueprint-rule.md.hbs | `.claude/rules/` | CREATE: shared rule documenting catalog access workflow | Follows xml-rule.md, task-protocol.md, templating-rule.md pattern |
| judo-model-designer.md.hbs | `.claude/agents/` | MODIFY: add `## Blueprint Access` section + `@.claude/rules/blueprint-rule.md` reference | Currently has Standard Workflow section |
| judo-backend-developer.md.hbs | `.claude/agents/` | MODIFY: add `## Blueprint Access` section + `@.claude/rules/blueprint-rule.md` reference | Currently has Workflow section |
| judo-frontend-developer.md.hbs | `.claude/agents/` | MODIFY: add `## Blueprint Access` section + `@.claude/rules/blueprint-rule.md` reference | Currently has Workflow section |
| fullstack-project.yaml | Template registry | MODIFY: add one entry for blueprint-rule.md.hbs under JUDOSPEC Rule Files section | Same conditionExpression as xml-rule.md |

### Supporting (no changes needed)
| Component | Location | Role | Status |
|-----------|----------|------|--------|
| guard_common.py.hbs | `.claude/hooks/judospec/guards/` | Provides block_response, allow_response, parse_hook_input, validate_required_fields, reject_shell_metacharacters | Unchanged — imported by all guard hooks |
| query-catalog.py | `judospec/.blueprint-cache/` | Provides `list`, `get` commands with `--base-dir`, `--type`, `--domain`, `--layer` flags | Pulled from judo-blueprint at generate-root time; Phase 29 complete |
| context_files.py.hbs | `.claude/scripts/` | Already injects tasks.md into all three developer agent prompts | No changes needed — `tasks.md` already in AGENT_CONTEXT for all three agents |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Modifying per-agent guards | New shared blueprint_access_guard.py | Deferred: per-agent keeps permissions co-located; shared guard would require all three guards to call it |
| Direct `@` rule reference in agent file | Inline docs in agent file | @-reference is DRY, follows existing pattern (templating-rule.md in proposal-writer) |

**Installation:** No new packages. All existing Python + template infrastructure.

## Architecture Patterns

### Recommended File Structure (changes only)

```
judo-esm-fullstack-project-template-root/src/main/resources/
├── .claude/
│   ├── agents/
│   │   ├── judo-model-designer.md.hbs          # MODIFY: add ## Blueprint Access section
│   │   ├── judo-backend-developer.md.hbs        # MODIFY: add ## Blueprint Access section
│   │   └── judo-frontend-developer.md.hbs       # MODIFY: add ## Blueprint Access section
│   ├── hooks/judospec/guards/
│   │   ├── model_designer_guard.py.hbs          # MODIFY: add catalog whitelist
│   │   ├── backend_developer_guard.py.hbs       # MODIFY: add catalog whitelist
│   │   └── frontend_developer_guard.py.hbs      # MODIFY: add catalog whitelist
│   └── rules/
│       └── blueprint-rule.md.hbs                # CREATE: shared catalog access docs
└── fullstack-project.yaml                        # MODIFY: register blueprint-rule.md.hbs
```

### Pattern 1: Guard Hook Bash Whitelist Extension

The existing `validate_bash_command` functions in all three developer guards are extended. The current structure (verified from source):

- model_designer_guard: always allows judo-cli.jar, blocks BUILD_COMMANDS, then allows everything else
- backend_developer_guard: rejects metacharacters, blocks .model access, blocks builds, then allows everything else
- frontend_developer_guard: rejects metacharacters, blocks .model access, blocks builds + non-frontend builds, then allows everything else

**Extension approach:** Add a `validate_catalog_command` helper that is called before the existing fall-through `allow_response()`. The helper uses an allowlist approach (whitelist then block) matching the proposal_writer_guard pattern.

```python
# Source: proposal_writer_guard.py.hbs + blueprint_searcher_guard.py.hbs (verified patterns)
# Add to each developer guard's validate_bash_command function:

BLUEPRINT_CACHE_BASE_DIR = "judospec/.blueprint-cache/"

def validate_catalog_command(command: str, agent_layer: str, agent_domain: str, agent_name: str) -> None:
    """Validate query-catalog.py commands for developer agents.

    Allowed:
    - query-catalog.py get <id> --layer <agent_layer> --base-dir judospec/.blueprint-cache/
    - query-catalog.py list --type best-practice --domain <agent_domain> --base-dir judospec/.blueprint-cache/
    - query-catalog.py get <bp-id> --base-dir judospec/.blueprint-cache/ (no --layer for best-practices)

    Blocked:
    - query-catalog.py list (blueprint list — searcher's job)
    - query-catalog.py get <id> --layer <other_layer> (cross-layer access)
    - query-catalog.py without --base-dir
    """
    if "query-catalog.py" not in command:
        return  # not a catalog command, skip
    parts = command.split()

    # Always require --base-dir
    if "--base-dir" not in parts:
        block_response(
            f"query-catalog.py requires --base-dir judospec/.blueprint-cache/ "
            f"for {agent_name}."
        )

    # Best-practice list: allow only with correct --type and --domain
    if "list" in parts:
        if "--type" in parts and "best-practice" in parts and "--domain" in parts:
            domain_idx = parts.index("--domain") + 1
            if domain_idx < len(parts) and parts[domain_idx] == agent_domain:
                allow_response()
        block_response(
            f"query-catalog.py list is only allowed with "
            f"--type best-practice --domain {agent_domain} for {agent_name}. "
            "Blueprint listing is the blueprint-searcher's responsibility."
        )

    # get command: allowed for blueprint layers (with --layer <agent_layer>) or best-practice (without --layer)
    if "get" in parts:
        if "--layer" in parts:
            layer_idx = parts.index("--layer") + 1
            if layer_idx < len(parts) and parts[layer_idx] == agent_layer:
                allow_response()
            block_response(
                f"query-catalog.py get with --layer is restricted to "
                f"--layer {agent_layer} for {agent_name}. "
                "Cross-layer access is not permitted."
            )
        # No --layer flag: best-practice get (allowed after list filtered by domain)
        allow_response()

    block_response(
        f"query-catalog.py subcommand not recognized for {agent_name}. "
        f"Allowed: 'list --type best-practice --domain {agent_domain}', "
        f"'get <id> --layer {agent_layer}', 'get <bp-id>'."
    )
```

The function is called in each guard's `validate_bash_command` BEFORE the existing `allow_response()` fallthrough:

```python
# model_designer_guard.py.hbs: add before final allow_response()
# (after BUILD_COMMANDS check, before "All other Bash commands are allowed")
validate_catalog_command(stripped, agent_layer="model", agent_domain="model", agent_name=AGENT_NAME)
allow_response()

# backend_developer_guard.py.hbs: add before final allow_response()
# (after is_root_mvn_build check, before "All other Bash commands allowed")
validate_catalog_command(stripped, agent_layer="backend", agent_domain="backend", agent_name=AGENT_NAME)
allow_response()

# frontend_developer_guard.py.hbs: add before final allow_response()
validate_catalog_command(stripped, agent_layer="frontend", agent_domain="frontend", agent_name=AGENT_NAME)
allow_response()
```

**Important:** `validate_catalog_command` only acts on `query-catalog.py` commands (early return if not present). All non-catalog Bash commands fall through to the existing `allow_response()` at the end of each guard's `validate_bash_command`.

### Pattern 2: blueprint-rule.md Content Structure

The rule follows the same format as task-protocol.md (operational workflow instructions for orchestrators/agents):

```markdown
# Blueprint and Best-Practice Access

This rule defines how developer agents (model-designer, backend-developer, frontend-developer)
access the judo-blueprint catalog during task execution.

## Access Overview

| Agent | Blueprint layer | Best-practice domain |
|-------|----------------|----------------------|
| judo-model-designer | `--layer model` | `--domain model` |
| judo-backend-developer | `--layer backend` | `--domain backend` |
| judo-frontend-developer | `--layer frontend` | `--domain frontend` |

## Workflow: Blueprint Lookup (DEV-01/02/03)

When your task contains a `blueprints:` list in tasks.md:

1. **Read your task entry** from `@judospec/changes/<id>/tasks.md`
2. **Extract blueprint IDs** from the `blueprints:` YAML list
3. **For each blueprint ID**, query your domain layer:
   ```bash
   python3 judospec/.blueprint-cache/query-catalog.py \
     --base-dir judospec/.blueprint-cache/ \
     get <blueprint-id> --layer <your-domain>
   ```
4. **Read the output** — it contains the full implementation layer content
5. **If the layer is missing** (exit 1): skip that blueprint and continue with remaining ones
6. **Apply the blueprint guidance** to your implementation

## Workflow: Best-Practice Discovery (DEV-04)

At the START of every task, before writing any code:

1. **List best-practices for your domain**:
   ```bash
   python3 judospec/.blueprint-cache/query-catalog.py \
     --base-dir judospec/.blueprint-cache/ \
     list --type best-practice --domain <your-domain>
   ```
2. **Match against your task context** — entity names, patterns, operations from your task description
3. **For each matching best-practice**, retrieve full content:
   ```bash
   python3 judospec/.blueprint-cache/query-catalog.py \
     --base-dir judospec/.blueprint-cache/ \
     get <best-practice-id>
   ```
4. **Apply the best-practice guidance** as a reference pattern throughout your implementation

## Missing Cache

If `judospec/.blueprint-cache/` does not exist:
- The guard hook blocks with guidance: run `./judo.sh generate-root` to populate
- If your task has NO `blueprints:` field, proceed normally without querying
```

### Pattern 3: Agent File `## Blueprint Access` Section Placement

In each agent file, insert after the last domain-specific section and before `## Output Schema`. Example for model-designer (verified from current agent file structure):

Current judo-model-designer.md.hbs sections:
1. Task Context Pattern
2. Key Principles
3. GraphQL Filter Reference
4. CLI Quick Reference
5. Cross-Model Tracing
6. Standard Workflow  ← insert after this
7. **`## Blueprint Access`**  ← NEW
8. Output Schema  ← existing

The section body references the shared rule and adds agent-specific guidance:

```markdown
## Blueprint Access

@.claude/rules/blueprint-rule.md

Your domain layer is `model`. Your best-practice domain is `model`.
```

For backend-developer (insert after `## Workflow` section, before `## Output Schema`):

```markdown
## Blueprint Access

@.claude/rules/blueprint-rule.md

Your domain layer is `backend`. Your best-practice domain is `backend`.
```

For frontend-developer (insert after `## Workflow` section, before `## Output Schema`):

```markdown
## Blueprint Access

@.claude/rules/blueprint-rule.md

Your domain layer is `frontend`. Your best-practice domain is `frontend`.
```

### Pattern 4: fullstack-project.yaml Registration

```yaml
# Source: fullstack-project.yaml lines 960-977 (verified JUDOSPEC Rule Files section)
# Add after templating-rule.md entry, before "# JUDOSPEC - Templates":

  - name: .claude/rules/blueprint-rule.md
    pathExpression: "'.claude/rules/blueprint-rule.md'"
    templateName: .claude/rules/blueprint-rule.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

No `permission:` entry needed — rule files are read-only markdown, not executable scripts.

### Pattern 5: tasks.md `blueprints:` Field Parsing

Agents extract blueprint IDs from tasks.md by reading their own task entry. The tasks.md format from Phase 31:

```yaml
tasks:
  - id: T1
    subject: "Add Customer entity with address containment"
    agent: judo-model-designer
    blockedBy: []
    blueprints: ["entity-address-containment", "status-enum-pattern"]
  - id: T2
    subject: "Implement CreateCustomer backend operation"
    agent: judo-backend-developer
    blockedBy: [T-VERIFY-MODEL]
    blueprints: ["entity-address-containment"]
```

Agent receives task ID in its prompt and finds the matching `blueprints:` list. The extraction pattern mirrors the existing `generator_ignore` field extraction (YAML list parsing):

```
Task ID: T1
Read tasks.md, find entry with id: T1
Extract blueprints: ["entity-address-containment", "status-enum-pattern"]
Query each: python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ get entity-address-containment --layer model
```

The agent file instructions document this workflow; no code change is needed in the apply command.

### Anti-Patterns to Avoid

- **Adding a shared guard function to guard_common.py**: Deferred by user decision. Each guard is modified independently.
- **Using `query-catalog.py list` for blueprint discovery in developer agents**: This is the blueprint-searcher's job. Developer agents use `list` ONLY for `--type best-practice`. Blueprint IDs come from tasks.md.
- **Omitting `--base-dir` from catalog commands**: Guard blocks any catalog call without it. Agent instructions must always include `--base-dir judospec/.blueprint-cache/`.
- **Cross-layer access**: Model-designer guard blocks `--layer backend` or `--layer frontend`. Backend-developer blocks `--layer model` or `--layer frontend`. Frontend-developer blocks `--layer model` or `--layer backend`.
- **Blocking on missing blueprint**: If `query-catalog.py get` exits 1 (layer missing), agent skips that blueprint and continues — never halts the task.
- **Forgetting to register blueprint-rule.md.hbs in fullstack-project.yaml**: The rule file will exist in the template source but never be generated into consumer projects. Check both file creation and yaml registration.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Guard blocking/allowing | Custom exit logic | `guard_common.block_response()` / `guard_common.allow_response()` | Handles XML denial format, exit code 2, stderr channel |
| Metacharacter validation | Custom regex | `guard_common.reject_shell_metacharacters()` | Already handles semicolons, &&, \|\|, $(), backticks, bash -c |
| Cache path validation | Agent-side checks | Guard hook (blocks at Bash tool invocation) | Guard runs before agent executes; cleaner separation |
| Blueprint ID extraction | Separate Python parser | Inline YAML reading in agent instructions | Agents can parse simple YAML themselves; no tooling needed |

**Key insight:** Every catalog access validation is a guard hook responsibility, not an agent responsibility. Agents are trusted to follow instructions; guards enforce the hard boundaries.

## Common Pitfalls

### Pitfall 1: Guard Intercepts Non-Catalog Bash Commands
**What goes wrong:** Adding `validate_catalog_command` to `validate_bash_command` and having it block non-catalog commands because the function is called before the normal allow fallthrough.
**Why it happens:** If `validate_catalog_command` calls `block_response()` for any `query-catalog.py` absent command, it short-circuits the normal allow path.
**How to avoid:** `validate_catalog_command` must return immediately (not block) when `"query-catalog.py" not in command`. The function only acts on catalog commands; all others fall through to the existing `allow_response()`.
**Warning signs:** Developer agent guard blocks `mvn clean install` or `judo_cli` commands — check for early exit logic in validate_catalog_command.

### Pitfall 2: Hook Matcher Does Not Cover Bash for Developer Guards
**What goes wrong:** model_designer_guard.py is registered under `matcher: "Read|Grep|Bash"` — but if the Bash matcher is dropped or changed, catalog commands are never validated.
**Why it happens:** Matcher regex must include Bash for any Bash validation to fire. See MEMORY.md: "matcher fires only for matching tools".
**How to avoid:** Verify all three developer guards remain on `matcher: "Read|Grep|Bash"` (or equivalent). model_designer_guard currently uses `matcher: "Read|Grep|Bash"`, backend and frontend use `matcher: "Read|Bash|Write|Edit"`. Catalog validation fires because Bash is included in all cases.
**Warning signs:** Catalog query bypasses guard silently — check agent file frontmatter hook matcher strings.

### Pitfall 3: Model Designer Does Not Have Bash in Its guard matcher
**What goes wrong:** Reviewing the judo-model-designer.md.hbs agent file, `model_designer_guard.py` is registered under `matcher: "Read|Grep|Bash"` — but the guard itself currently allows all Bash after judo-cli.jar check and BUILD_COMMANDS block. New catalog validation must be inserted before the final `allow_response()`.
**Why it happens:** Current model_designer_guard has an `allow_response()` at the bottom of `validate_bash_command` that allows everything that isn't judo-cli.jar or BUILD_COMMANDS. Catalog validation must be inserted before this fallthrough, not after.
**How to avoid:** Insert `validate_catalog_command(...)` as the second-to-last call in `validate_bash_command`, just before `allow_response()`. The order should be: judo-cli.jar check → metacharacter reject → BUILD_COMMANDS block → catalog validate → allow.
**Warning signs:** Model designer can call `query-catalog.py list` without restriction — check insertion point.

### Pitfall 4: Best-Practice Domain Mismatch
**What goes wrong:** Frontend-developer calls `query-catalog.py list --type best-practice --domain backend` — wrong domain.
**Why it happens:** Agent confuses its own domain with another domain when constructing the list command.
**How to avoid:** Agent file instructions explicitly state "Your best-practice domain is `frontend`" (or model/backend). Guard enforces the domain restriction by comparing `parts[domain_idx]` against the locked `agent_domain` constant.
**Warning signs:** Agent receives backend best-practices on a frontend task — check guard domain comparison logic.

### Pitfall 5: Missing tasks.md blueprints Field Does Not Cause Error
**What goes wrong:** Task has no `blueprints:` field but agent tries to parse it, gets an error, and fails the task.
**Why it happens:** YAML parsing of an absent field may throw an error if not handled as optional.
**How to avoid:** Agent instructions document that `blueprints:` is optional. If absent, skip blueprint lookup entirely and proceed. Guard's "conditional blocking" decision: only block cache-missing if agent has blueprints to query.
**Warning signs:** Agent errors on tasks without blueprint references — check agent instructions for optional field handling.

### Pitfall 6: blueprint-rule.md Not @-Referenced in Agent Before Output Schema
**What goes wrong:** `@.claude/rules/blueprint-rule.md` is placed after `## Output Schema` in the agent file, causing Claude Code to load it but not apply it before the output schema is processed.
**Why it happens:** Agent files are read top-to-bottom; rules should be loaded before the Output Schema section that defines the agent's output contract.
**How to avoid:** Place `## Blueprint Access` section (containing the `@` reference) immediately before `## Output Schema` in each agent file. Verify section ordering after edits.
**Warning signs:** Agent ignores blueprint-rule.md instructions while still outputting correct XML — check section placement in agent file.

## Code Examples

### Guard Hook validate_bash_command Before/After Comparison

**model_designer_guard.py.hbs — BEFORE:**
```python
# Source: model_designer_guard.py.hbs (verified current state)
def validate_bash_command(command: str) -> None:
    if not command:
        block_response("Empty Bash command not allowed for judo-model-designer.")
    stripped = command.strip()
    if ALLOWED_CLI_JAR in stripped:
        check_cli_jar_exists()
        allow_response()
    reject_shell_metacharacters(stripped, "judo-model-designer")
    first_token = stripped.split()[0].rsplit("/", 1)[-1] if stripped.split() else ""
    if first_token in BUILD_COMMANDS or "judo.sh" in stripped:
        block_response("Build commands are not allowed ...")
    allow_response()  # <- everything else allowed
```

**model_designer_guard.py.hbs — AFTER (insertion point):**
```python
def validate_bash_command(command: str) -> None:
    if not command:
        block_response("Empty Bash command not allowed for judo-model-designer.")
    stripped = command.strip()
    if ALLOWED_CLI_JAR in stripped:
        check_cli_jar_exists()
        allow_response()
    reject_shell_metacharacters(stripped, "judo-model-designer")
    first_token = stripped.split()[0].rsplit("/", 1)[-1] if stripped.split() else ""
    if first_token in BUILD_COMMANDS or "judo.sh" in stripped:
        block_response("Build commands are not allowed ...")
    # NEW: validate catalog commands before allowing everything else
    validate_catalog_command(stripped, agent_layer="model", agent_domain="model", agent_name=AGENT_NAME)
    allow_response()
```

**backend_developer_guard.py.hbs — BEFORE (relevant section):**
```python
# Source: backend_developer_guard.py.hbs (verified current state)
def validate_bash_command(command):
    if not command:
        return
    reject_shell_metacharacters(command, AGENT_NAME)
    check_bash_model_access(command)
    if is_judo_sh_build(command):
        block_response("./judo.sh build is not allowed ...")
    if is_root_mvn_build(command):
        block_response("Root-level mvn install ... is not allowed ...")
    allow_response()  # <- everything else allowed
```

**backend_developer_guard.py.hbs — AFTER (insertion point):**
```python
def validate_bash_command(command):
    if not command:
        return
    reject_shell_metacharacters(command, AGENT_NAME)
    check_bash_model_access(command)
    if is_judo_sh_build(command):
        block_response("./judo.sh build is not allowed ...")
    if is_root_mvn_build(command):
        block_response("Root-level mvn install ... is not allowed ...")
    # NEW: validate catalog commands before allowing everything else
    validate_catalog_command(command, agent_layer="backend", agent_domain="backend", agent_name=AGENT_NAME)
    allow_response()
```

### query-catalog.py Command Reference for Agents

```bash
# Blueprint layer lookup (from tasks.md blueprints field)
python3 judospec/.blueprint-cache/query-catalog.py \
  --base-dir judospec/.blueprint-cache/ \
  get entity-address-containment --layer model

# Best-practice discovery (run at task start)
python3 judospec/.blueprint-cache/query-catalog.py \
  --base-dir judospec/.blueprint-cache/ \
  list --type best-practice --domain model

# Best-practice content retrieval (after matching from list output)
python3 judospec/.blueprint-cache/query-catalog.py \
  --base-dir judospec/.blueprint-cache/ \
  get java-null-safety-pattern
```

### fullstack-project.yaml Rule Files Section (relevant excerpt)

```yaml
# Source: fullstack-project.yaml lines 959-977 (verified current state)
# Current:
  # JUDOSPEC - Rule Files (only when enableAgentCli=true)
  - name: .claude/rules/xml-rule.md
    pathExpression: "'.claude/rules/xml-rule.md'"
    templateName: .claude/rules/xml-rule.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

  - name: .claude/rules/task-protocol.md
    pathExpression: "'.claude/rules/task-protocol.md'"
    templateName: .claude/rules/task-protocol.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

  - name: .claude/rules/templating-rule.md
    pathExpression: "'.claude/rules/templating-rule.md'"
    templateName: .claude/rules/templating-rule.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

# ADD after templating-rule.md:
  - name: .claude/rules/blueprint-rule.md
    pathExpression: "'.claude/rules/blueprint-rule.md'"
    templateName: .claude/rules/blueprint-rule.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Developer agents have no catalog access | Developer agents query their domain layer from tasks.md blueprints field | Phase 32 | Agents can implement blueprints correctly rather than inferring from task description alone |
| No best-practice awareness at task time | Agents proactively list domain best-practices before implementation | Phase 32 | Agents apply proven patterns without being explicitly instructed per-task |
| Blueprint context only in proposal.md description | Blueprint IDs in tasks.md `blueprints:` field | Phase 31 | Machine-readable contract for developer agents to query specific content |

**Established infrastructure from previous phases:**
- Phase 29: `query-catalog.py` available in `judospec/.blueprint-cache/` with `list`, `get --layer`, `--base-dir`, `--type`, `--domain` flags
- Phase 30: `blueprint_searcher_guard.py` pattern for Bash whitelist; guard_common.py API fully documented
- Phase 31: `proposal_writer_guard.py` extended with `query-catalog.py get` whitelist + tasks.md `blueprints:` field established

## Open Questions

1. **query-catalog.py list output format for best-practices**
   - What we know: Phase 29 confirmed `query-catalog.py` supports `list --type best-practice --domain <X>` filtering
   - What's unclear: Exact output format of the list command (column names, field order) and whether it includes a score column for best-practices
   - Recommendation: Agent instructions should be written defensively — match on best-practice ID/name, not on score column presence. The blueprint-rule.md should document the expected output format based on the actual script behavior.

2. **Guard: validate_catalog_command as inline code vs. extracted helper**
   - What we know: CONTEXT.md defers the shared guard_common.py function approach. Each guard is modified directly.
   - What's unclear: Whether the three nearly-identical implementations should still share code via a local helper function or be fully duplicated
   - Recommendation: Define `validate_catalog_command` as a standalone function within each guard file (not imported). Three copies of ~25 lines each is acceptable for maintainability — each copy can evolve independently if domain-specific logic is needed.

3. **Conditional blocking for missing cache**
   - What we know: CONTEXT.md says "only block if agent has blueprints to query (checks blueprints field first)" — but the guard operates at Bash execution time, not at agent start time
   - What's unclear: How the guard "knows" whether the agent has blueprints to query at hook execution time
   - Recommendation: The guard should NOT try to read tasks.md at hook time (complex, fragile). Instead: if `--base-dir judospec/.blueprint-cache/` path does not exist when the agent actually runs the Bash command, `query-catalog.py` itself will exit 1 with a meaningful error. The agent's instructions handle this gracefully (skip blueprint, continue). The guard only blocks structurally invalid commands (wrong layer, wrong domain, missing --base-dir argument) — not cache existence.

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven (mvn clean install) — no Python unit test framework in this project |
| Config file | pom.xml at project root |
| Quick run command | `mvn clean install -pl judo-esm-fullstack-project-template-root` |
| Full suite command | `mvn clean install` |

### Phase Requirements -> Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| DEV-01 | model_designer_guard allows `query-catalog.py get <id> --layer model --base-dir judospec/.blueprint-cache/` | code review | Read `model_designer_guard.py.hbs` — verify validate_catalog_command allows model layer | Wave 0 — file to modify |
| DEV-01 | model_designer_guard blocks `query-catalog.py get <id> --layer backend` | code review | Read `model_designer_guard.py.hbs` — verify cross-layer rejection | Wave 0 — file to modify |
| DEV-01 | model-designer agent file documents blueprint lookup workflow | code review | Read `judo-model-designer.md.hbs` — verify `## Blueprint Access` section present | Wave 0 — file to modify |
| DEV-02 | backend_developer_guard allows `query-catalog.py get <id> --layer backend --base-dir judospec/.blueprint-cache/` | code review | Read `backend_developer_guard.py.hbs` — verify validate_catalog_command allows backend layer | Wave 0 — file to modify |
| DEV-03 | frontend_developer_guard allows `query-catalog.py get <id> --layer frontend --base-dir judospec/.blueprint-cache/` | code review | Read `frontend_developer_guard.py.hbs` — verify validate_catalog_command allows frontend layer | Wave 0 — file to modify |
| DEV-04 | Developer agents allow `query-catalog.py list --type best-practice --domain <X>` | code review | Read each guard — verify best-practice list whitelist present | Wave 0 — files to modify |
| DEV-04 | blueprint-rule.md documents best-practice discovery workflow | code review | Read `blueprint-rule.md.hbs` — verify list + get workflow documented | Wave 0 — file to create |
| DEV-01..04 | blueprint-rule.md registered in fullstack-project.yaml | build | `mvn clean install` + verify `.claude/rules/blueprint-rule.md` in generated output | Wave 0 — yaml to modify |

### Sampling Rate
- Per task commit: `mvn clean install -pl judo-esm-fullstack-project-template-root` (template compilation, ~30s)
- Per wave merge: `mvn clean install` (full build)
- Phase gate: Full suite green before `/gsd:verify-work`

### Wave 0 Gaps
- [ ] `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs` — covers DEV-04 documentation
- [ ] Modification of `model_designer_guard.py.hbs` — covers DEV-01
- [ ] Modification of `backend_developer_guard.py.hbs` — covers DEV-02
- [ ] Modification of `frontend_developer_guard.py.hbs` — covers DEV-03
- [ ] Modification of `judo-model-designer.md.hbs` — covers DEV-01 agent documentation
- [ ] Modification of `judo-backend-developer.md.hbs` — covers DEV-02 agent documentation
- [ ] Modification of `judo-frontend-developer.md.hbs` — covers DEV-03 agent documentation
- [ ] Registration of `blueprint-rule.md.hbs` in `fullstack-project.yaml` — covers all DEV requirements

No new test framework needed. All validation is template compilation + code review.

## Sources

### Primary (HIGH confidence)
- Direct file reads of all six `.hbs` files being modified: `model_designer_guard.py.hbs`, `backend_developer_guard.py.hbs`, `frontend_developer_guard.py.hbs`, `judo-model-designer.md.hbs`, `judo-backend-developer.md.hbs`, `judo-frontend-developer.md.hbs`
- `guard_common.py.hbs` — complete API surface confirmed: `block_response`, `allow_response`, `parse_hook_input`, `validate_required_fields`, `reject_shell_metacharacters`
- `blueprint_searcher_guard.py.hbs` — reference pattern for query-catalog.py Bash whitelisting (Phase 30)
- `proposal_writer_guard.py.hbs` — reference pattern for guard with Write restrictions (Phase 31)
- `fullstack-project.yaml` lines 959-978 — rule file registration pattern confirmed
- `context_files.py.hbs` AGENT_CONTEXT dict — confirmed `tasks.md` already in all three developer agent entries (no changes needed)
- `32-CONTEXT.md` — all implementation decisions, guard hook patterns, documentation structure

### Secondary (MEDIUM confidence)
- `30-RESEARCH.md` — guard hook patterns, query-catalog.py invocation patterns confirmed
- `31-CONTEXT.md` — tasks.md `blueprints:` field format confirmed; proposal-writer guard extension pattern
- `REQUIREMENTS.md` — DEV-01 through DEV-04 requirement definitions
- `STATE.md` — v2.0 architectural decisions (layered access model, developer agents see domain-specific implementation only)

### Tertiary (LOW confidence)
- `query-catalog.py list --type best-practice --domain <X>` exact output format — script lives in judo-blueprint repo, not inspectable from this template. Flag for validation during implementation.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all files to modify confirmed, patterns verified from Phase 30/31
- Guard hook extensions: HIGH — exact insertion points identified in all three guards
- Agent documentation: HIGH — `@`-reference pattern and section placement both confirmed
- fullstack-project.yaml registration: HIGH — identical to xml-rule.md, task-protocol.md entries
- query-catalog.py best-practice list output format: LOW — external dependency

**Research date:** 2026-03-10
**Valid until:** 2026-04-10 (stable codebase; guard patterns won't change before next milestone)
