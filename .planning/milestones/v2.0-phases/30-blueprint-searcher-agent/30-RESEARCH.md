# Phase 30: Blueprint Searcher Agent - Research

**Researched:** 2026-03-10
**Domain:** Claude Code agent architecture, guard hooks, proposal command orchestration
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Proposal command dispatch flow**
- Searcher runs after research validation, before scaffold (Step 2 -> new Step 3a: searcher -> Step 3b: detect mode -> Step 3c: scaffold -> Step 4: proposal-writer)
- Create mode only -- the searcher does not run in revise mode. Revisions reuse the original searcher output
- Proposal command adds `Task(judo-blueprint-searcher)` to its `allowed-tools:` list alongside `Task(judo-proposal-writer)`
- Missing blueprint cache (`judospec/.blueprint-cache/`): warn user ("Blueprint cache not found. Run `judo.sh generate-root` to populate. Proceeding without blueprint context."), then skip searcher and proceed normally
- Searcher failure (timeout, error, blocked): retry once, then proceed without blueprints. Proposal command does not fail

**Agent configuration**
- Task subagent dispatched via `Task(judo-blueprint-searcher)` -- not a Bash script call
- Registered in `resolve_tier.py` AGENT_TIERS at reasoning tier (same as proposal-writer, researchers, verifier)
- Tools: Bash, Read, Grep (no Write, no WebSearch/WebFetch)
- Output: XML only via SubagentStop -- no file writes. Uses `format_agent_decision.py --output-fields "agent,status,reason,blueprints"`
- No PostToolUse validator needed (no Write output)

**Three-pass search strategy**
- Pass 1 (title + score): Call `query-catalog.py list` via Bash. Output sorted by score descending. Match blueprint titles against entity names, patterns, and keywords from research artifacts. Confident matches selected immediately
- Pass 2 (ambiguous Read): For title matches that are ambiguous or uncertain, Read the `BLUEPRINT.md` file directly to get the full description from frontmatter. Confirm or reject based on description content
- Pass 3 (fallback Grep): Grep across all `BLUEPRINT.md` files in `.blueprint-cache/model-blueprints/` for patterns/keywords from the research. Catches blueprints whose titles don't obviously match but whose descriptions are relevant
- Score ordering: Always process highest-scored catalog entries first. Higher catalog score = more important blueprint

**Searcher input**
- Receives all research artifacts as context: research.md, research/model.md, research/backend.md, research/frontend.md (via `@` references in the Task prompt, using `context_files.py`)
- Reads model blueprints only (not best-practices). Best-practices are handled by developer agents directly in Phase 32 (DEV-04)
- Catalog access via `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list`
- BLUEPRINT.md files accessed via Read tool for ambiguous matches

**Guard hook (fail-closed)**
- New `blueprint_searcher_guard.py` PreToolUse hook
- Bash whitelist: Only allows `query-catalog.py` with `list` subcommand. Blocks `get` (which fetches implementation layers)
- Read path guard: Allows Read of (1) `BLUEPRINT.md` files in `.blueprint-cache/model-blueprints/` and (2) research artifacts in `judospec/changes/`. Blocks Read of `model.md`, `backend.md`, `frontend.md` layer files in `.blueprint-cache/`
- Grep guard: Allows Grep only targeting `.blueprint-cache/` with `BLUEPRINT.md` glob pattern. Blocks grepping layer files
- Follows existing guard pattern: `sys.exit(2)` to block with stderr feedback, `sys.exit(0)` to allow

**Relevance filtering**
- No cap on number of results -- the searcher returns all matches. Proposal-writer decides what to use
- Combined score: catalog_score x relevance_score (as per SEARCH-04: "scores by relevance x catalog score")
- Zero matches: Return `<blueprints/>` (empty element). Proposal command detects empty and skips injecting blueprint context. Proposal-writer runs exactly as today
- Unified result list -- no match-source tracking (don't distinguish which pass found each blueprint)

**Searcher-to-writer handoff**
- Proposal command parses the searcher's `<agent_result>` XML, extracts the `<blueprints>` block
- Injects XML verbatim into the proposal-writer's Task prompt alongside existing research `@` references
- Blueprint selections grouped by match confidence in XML: `<high_confidence>` and `<medium_confidence>` sections
- Proposal-writer agent instructions update deferred to Phase 31 -- Phase 30 focuses on searcher + dispatch only

**XML output schema**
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

**Prerequisites (external dependency)**
- `query-catalog.py` `list` command must sort output by score descending. If not already implemented, a judo-blueprint repo change is needed before this phase can execute

### Claude's Discretion
- Exact guard hook implementation details (regex patterns, path normalization)
- How to construct the searcher's Task prompt (which research artifacts to prioritize)
- Grep keyword extraction strategy (how to derive search terms from research artifacts)
- Error message wording for missing cache and searcher failures
- Whether to log searcher results for debugging (proposal command console output)

### Deferred Ideas (OUT OF SCOPE)
- Best-practice searching in this agent: User decided model blueprints only for Phase 30. Best-practices handled by developer agents auto-querying in Phase 32 (DEV-04)
- Searcher in revise mode: Currently create-mode only
- File-based audit trail: Searcher output is ephemeral XML only
- Match-source tracking in XML: Distinguishing which pass (title/read/grep) found each blueprint
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| SEARCH-01 | New `judo-blueprint-searcher` agent registered in `resolve_tier.py` AGENT_TIERS | Agent file template pattern fully understood; AGENT_TIERS dict structure confirmed in `resolve_tier.py.hbs` |
| SEARCH-02 | Proposal command dispatches blueprint-searcher before proposal-writer, XML output validated by PostToolUse hook | Proposal command flow (proposal.md.hbs) studied; `format_agent_decision.py` SubagentStop pattern confirmed; dispatch via Task tool understood |
| SEARCH-03 | Searcher reads ONLY descriptions + scores from BLUEPRINT.md frontmatter (never implementation files) | Guard hook pattern confirmed (`guard_common.py` + per-agent guard); path-based blocking approach verified |
| SEARCH-04 | Searcher pattern-matches against change proposal to select relevant blueprints/best-practices, scores by relevance x catalog score | Three-pass search strategy defined; `query-catalog.py` Bash invocation pattern available from Phase 29 |
| SEARCH-05 | Searcher returns selected blueprint names + descriptions + relevance scores via structured XML | SubagentStop XML schema defined; `format_agent_decision.py --output-fields` pattern confirmed |
</phase_requirements>

## Summary

Phase 30 introduces the `judo-blueprint-searcher` agent into the JUDOSPEC pipeline. The agent is a read-only task subagent that runs as Step 3a in the proposal command (create mode only), between research validation (Step 2) and mode detection (Step 3b). It queries the blueprint catalog, matches relevant blueprints to the current change via a three-pass strategy, and returns structured XML containing blueprint names, descriptions, and scores. The proposal command then passes this XML verbatim to proposal-writer as context.

The deliverables are: (1) a new agent template `.hbs` file with hooks configured, (2) a new guard hook `.hbs` file enforcing read-only access to BLUEPRINT.md files only, (3) an update to `resolve_tier.py.hbs` to register the agent, (4) an update to `proposal.md.hbs` to dispatch the searcher and inject its output, (5) an update to `context_files.py.hbs` to add the agent's context file mapping, and (6) registration of all new `.hbs` files in `fullstack-project.yaml`.

The entire design follows established project patterns. No new infrastructure is needed -- every piece reuses guard_common.py, format_agent_decision.py, and the existing hook architecture. The primary risk is the external dependency on `query-catalog.py list` sorting by score descending, which requires a judo-blueprint repo change before this phase can be tested end-to-end.

**Primary recommendation:** Implement in a single plan with five tasks: (1) create agent .hbs + guard .hbs + yaml registration, (2) update resolve_tier.py.hbs, (3) update context_files.py.hbs, (4) update proposal.md.hbs dispatch logic, (5) verify all integration points. No parallelism needed -- linear dependency chain.

## Standard Stack

### Core
| Component | Location | Purpose | Notes |
|-----------|----------|---------|-------|
| Agent .md.hbs file | `.claude/agents/judo-blueprint-searcher.md.hbs` | Defines agent frontmatter (name, tools, model, color, hooks) and agent instructions | Identical structure to all existing agent templates |
| Guard hook .py.hbs | `.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs` | PreToolUse hook enforcing blueprint-only read access and query-catalog.py list-only Bash | Follows guard_common.py pattern |
| guard_common.py | Already exists | Shared guard utilities: `block_response`, `allow_response`, `parse_hook_input`, `validate_required_fields` | No changes needed |
| format_agent_decision.py | Already exists | SubagentStop hook validating agent XML output fields | Invoked with `--output-fields "agent,status,reason,blueprints"` |
| resolve_tier.py.hbs | `.claude/scripts/resolve_tier.py.hbs` | AGENT_TIERS dict requires one new entry | Add `"judo-blueprint-searcher": "reasoning"` |
| proposal.md.hbs | `.claude/commands/judospec/proposal.md.hbs` | Orchestrator command; add Step 3a (searcher dispatch) and update `allowed-tools:` | Inject `Task(judo-blueprint-searcher)` in frontmatter |
| context_files.py.hbs | `.claude/scripts/context_files.py.hbs` | AGENT_CONTEXT dict requires new entry for `judo-blueprint-searcher` | Maps to all research artifacts |
| fullstack-project.yaml | Template registry | Two new entries: agent .md and guard .py with `#shouldGenerateAgentCli()` condition | Same pattern as all existing agent registrations |

### Supporting
| Tool | Use | Pattern |
|------|-----|---------|
| `query-catalog.py list` | Pass 1: Get all blueprints sorted by score | Bash call: `python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list` |
| Read tool | Pass 2: Read `BLUEPRINT.md` for ambiguous title matches | `Read(file_path=".../BLUEPRINT.md")` -- guard allows only BLUEPRINT.md files in `.blueprint-cache/model-blueprints/` |
| Grep tool | Pass 3: Fallback search across all BLUEPRINT.md files | `Grep(pattern=keyword, path=".blueprint-cache/model-blueprints/", glob="**/BLUEPRINT.md")` |

## Architecture Patterns

### Recommended File Structure (new files only)

```
judo-esm-fullstack-project-template-root/src/main/resources/
├── .claude/agents/
│   └── judo-blueprint-searcher.md.hbs          # NEW: agent definition
├── .claude/hooks/judospec/guards/
│   └── blueprint_searcher_guard.py.hbs          # NEW: PreToolUse guard
└── fullstack-project.yaml                        # MODIFY: register new templates

.claude/scripts/
├── resolve_tier.py.hbs                           # MODIFY: add "judo-blueprint-searcher": "reasoning"
└── context_files.py.hbs                          # MODIFY: add "judo-blueprint-searcher" mapping

.claude/commands/judospec/
└── proposal.md.hbs                               # MODIFY: add Step 3a + update allowed-tools
```

### Pattern 1: Agent .hbs Frontmatter

All agents follow the same YAML frontmatter structure. The blueprint-searcher uses Bash, Read, Grep (no Write -- it's output-only via SubagentStop XML):

```yaml
# Source: judo-proposal-writer.md.hbs and judo-model-researcher.md.hbs (verified)
---
name: judo-blueprint-searcher
description: Search the blueprint catalog and return relevant blueprint selections for a change.
tools: Bash, Read, Grep
model: opus
color: purple
permissionMode: dontAsk
hooks:
  PreToolUse:
    - matcher: "Bash|Read|Grep"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/blueprint_searcher_guard.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format_agent_decision.py" --output-fields "agent,status,reason,blueprints"
---
```

**Key observations from existing agents:**
- `permissionMode: dontAsk` is used by all agents -- use this
- `color:` is cosmetic -- use `purple` (unused color) or any other unassigned color
- `SubagentStop` always calls `format_agent_decision.py` with expected fields
- `matcher: "Bash|Read|Grep"` fires for all three tools the searcher uses (confirmed in MEMORY.md: "Bash|Write" fires for both; same regex logic applies)

### Pattern 2: Guard Hook Structure

Every guard hook follows the same structure (verified in `guard_common.py`, `external_developer_guard.py`, `verifier_guard.py`):

```python
# Source: guard_common.py.hbs + external_developer_guard.py.hbs (verified)
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from guard_common import (
    block_response, allow_response, parse_hook_input, validate_required_fields,
    reject_shell_metacharacters,
)

AGENT_NAME = "judo-blueprint-searcher"

def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)

    if tool_name == "Glob":
        allow_response()                          # Glob always safe (metadata only)

    if tool_name == "Bash":
        validate_bash_command(tool_input.get("command", "").strip())

    if tool_name == "Read":
        validate_read_path(tool_input.get("file_path", ""))

    if tool_name == "Grep":
        validate_grep_target(tool_input)

    block_response(f"Unknown tool '{tool_name}' not allowed. ...")  # fail-closed

if __name__ == "__main__":
    main()
```

**Blueprint searcher-specific guard logic:**

```python
# Bash: only allow query-catalog.py list, block query-catalog.py get
def validate_bash_command(command: str) -> None:
    reject_shell_metacharacters(command, AGENT_NAME)
    # Only allow: python3 .../query-catalog.py --base-dir ... list
    if "query-catalog.py" in command:
        if " list" in command and " get" not in command:
            allow_response()
        block_response(
            "Only 'list' subcommand is allowed for query-catalog.py. "
            "'get' fetches implementation layers which are forbidden for this agent."
        )
    block_response(f"Bash command not allowed for {AGENT_NAME}. Only query-catalog.py list is permitted.")

# Read: allow BLUEPRINT.md in .blueprint-cache/model-blueprints/ or research artifacts in judospec/changes/
def validate_read_path(file_path: str) -> None:
    # Normalize for check
    norm = file_path.replace("\\", "/")
    # Allow BLUEPRINT.md (not model.md, backend.md, frontend.md)
    if ".blueprint-cache/model-blueprints/" in norm and norm.endswith("BLUEPRINT.md"):
        allow_response()
    # Allow research artifacts
    if "judospec/changes/" in norm and norm.endswith(".md"):
        allow_response()
    block_response(
        f"Read blocked: {AGENT_NAME} can only read BLUEPRINT.md files in "
        ".blueprint-cache/model-blueprints/ and research artifacts in judospec/changes/. "
        "Reading model.md, backend.md, or frontend.md layer files is forbidden."
    )

# Grep: allow targeting .blueprint-cache/ with BLUEPRINT.md glob
def validate_grep_target(tool_input: dict) -> None:
    path = tool_input.get("path", "")
    glob = tool_input.get("glob", "")
    norm_path = path.replace("\\", "/")
    # Allow grep within .blueprint-cache/ as long as glob restricts to BLUEPRINT.md
    if ".blueprint-cache/" in norm_path and "BLUEPRINT.md" in glob:
        allow_response()
    block_response(
        f"Grep blocked: {AGENT_NAME} can only grep BLUEPRINT.md files in "
        ".blueprint-cache/. Use glob='**/BLUEPRINT.md' to restrict to description files."
    )
```

### Pattern 3: resolve_tier.py AGENT_TIERS Update

```python
# Source: resolve_tier.py.hbs (verified current state)
# Add one line in the AGENT_TIERS dict at the reasoning tier:
AGENT_TIERS = {
    "judo-verifier": "reasoning",
    "judo-proposal-writer": "reasoning",
    "judo-blueprint-searcher": "reasoning",   # NEW
    "judo-model-researcher": "reasoning",
    # ... existing entries unchanged
}
```

### Pattern 4: context_files.py AGENT_CONTEXT Update

```python
# Source: context_files.py.hbs (verified current state)
# The blueprint searcher needs all research artifacts as input context
AGENT_CONTEXT: Dict[str, List[str]] = {
    # ... existing entries
    "judo-blueprint-searcher": [        # NEW
        "description.md",
        "research.md",
        "research/model.md",
        "research/backend.md",
        "research/frontend.md",
    ],
    # ... existing entries
}
```

Note: No design.md needed (searcher runs before design phase). No proposal.md needed (searcher runs before proposal-writer).

### Pattern 5: proposal.md.hbs Dispatch Update

The proposal command's frontmatter must add `Task(judo-blueprint-searcher)`:

```yaml
# Source: proposal.md.hbs (verified current state)
allowed-tools:
  - Task(judo-blueprint-searcher)     # NEW -- add before proposal-writer
  - Task(judo-proposal-writer)
  - Bash
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList
```

The task list must add a new task for the searcher step:

```
# In the TaskCreate list (add after current task 2, renumber if needed):
3. subject: "Search blueprint catalog"
   description: "Create mode only: check if .blueprint-cache/ exists; if missing warn and skip;
   if exists, dispatch judo-blueprint-searcher with research context.
   Parse <blueprints> from result for injection into proposal-writer prompt."
   activeForm: "Searching blueprint catalog"
```

The orchestrator instructions must be updated to insert Step 3a between Step 2 and Step 3b.

**Step 3a logic (prose for the orchestrator instructions section):**

```markdown
### Step 3a: Search Blueprint Catalog (Create Mode Only)

**Only execute this step if:**
- This is a create invocation (proposal.md does not yet exist -- checked in Step 3b)
- Wait: detect mode first by running the test -f check, then return here for create mode

**Actually:** The mode detection must come before blueprint search since blueprint search only applies to create mode. Revise the flow: Step 3b (detect mode), then if create mode: Step 3a (blueprint search), then Step 3c (scaffold).

Check if blueprint cache exists:

```bash
test -d "judospec/.blueprint-cache/model-blueprints/" && echo "exists" || echo "missing"
```

If **missing**: Output warning to user:
```
Note: Blueprint cache not found. Run `./judo.sh generate-root` to populate.
Proceeding without blueprint context.
```
Set `BLUEPRINT_XML=""` and skip to Step 3c.

If **exists**: Dispatch blueprint searcher.

Run `python3 .claude/scripts/context_files.py --change-id <change-id> --agent judo-blueprint-searcher` and include the output `@` references in the Task prompt.

**Task prompt to send:**

```
Research context for change <change-id>:

[@ references from context_files.py output]

Search the blueprint catalog for blueprints relevant to this change.
Use python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ list
to get all blueprints sorted by score.

Apply three-pass search:
1. Match blueprint titles/names against entity names, patterns and keywords from the research. Select confident matches immediately.
2. For uncertain title matches, Read the BLUEPRINT.md file to confirm via description.
3. Grep across .blueprint-cache/model-blueprints/ with BLUEPRINT.md glob for keywords from the research that don't obviously appear in titles.

For each selected blueprint, compute combined_score = catalog_score x relevance_score.
Group results: high_confidence (combined_score >= 0.7) vs medium_confidence (combined_score < 0.7).
```

Wait for searcher to complete. Parse `<agent_result>`:
- Extract `<blueprints>` element
- If `<blueprints/>` (empty) or searcher returned error/blocked: set `BLUEPRINT_XML=""` (proceed without blueprints)
- If `<blueprints>` has content: set `BLUEPRINT_XML` to the full `<blueprints>...</blueprints>` block

On first failure (status is error or blocked): retry once. On second failure: set `BLUEPRINT_XML=""` and proceed.

Pass `BLUEPRINT_XML` to Step 4 for injection into the proposal-writer prompt.
```

**Step 4 injection** -- add blueprint XML to the proposal-writer Task prompt:

```markdown
### Step 4: Spawn Proposal Writer (Create Mode)

...

If `BLUEPRINT_XML` is non-empty, append to the Task prompt:

```
Blueprint catalog selections (from judo-blueprint-searcher):

<blueprint_context>
[BLUEPRINT_XML]
</blueprint_context>

The blueprint selections above are provided for your planning context.
Blueprint integration into tasks is handled in Phase 31.
```
```

**Note on flow ordering:** The CONTEXT.md describes the order as "Step 2 -> new Step 3a: searcher -> Step 3b: detect mode -> Step 3c: scaffold -> Step 4". However, the searcher only runs in create mode, which requires detecting mode first. The implementation should detect mode in Step 3b first, then run the searcher (Step 3a) only for create mode before Step 3c scaffold. The plan should reconcile this: the TaskCreate list can keep the numbering as CONTEXT.md shows, but the orchestrator instructions should note that mode detection gates the searcher.

### Pattern 6: fullstack-project.yaml Registration

```yaml
# Source: fullstack-project.yaml lines 1144-1180 (verified pattern)
# Add under "# JUDOSPEC - Pipeline Agents":
  - name: .claude/agents/judo-blueprint-searcher.md
    pathExpression: "'.claude/agents/judo-blueprint-searcher.md'"
    templateName: .claude/agents/judo-blueprint-searcher.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

# Add under "# JUDOSPEC - Pipeline Agent Guard Hooks":
  - name: .claude/hooks/judospec/guards/blueprint_searcher_guard.py
    pathExpression: "'.claude/hooks/judospec/guards/blueprint_searcher_guard.py'"
    templateName: .claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

### Pattern 7: SubagentStop XML Schema

The searcher produces this structure (no file writes -- XML is the only output):

```xml
<agent_result>
  <agent>judo-blueprint-searcher</agent>
  <status>complete</status>
  <reason>Found 4 blueprints: 2 high confidence, 2 medium confidence</reason>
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
</agent_result>
```

Zero matches case:

```xml
<agent_result>
  <agent>judo-blueprint-searcher</agent>
  <status>complete</status>
  <reason>No relevant blueprints found for this change</reason>
  <blueprints/>
</agent_result>
```

Error case:

```xml
<agent_result>
  <agent>judo-blueprint-searcher</agent>
  <status>error</status>
  <reason>query-catalog.py returned non-zero exit code</reason>
  <blueprints/>
</agent_result>
```

The `format_agent_decision.py --output-fields "agent,status,reason,blueprints"` SubagentStop hook will validate that all four fields are present as direct children of `<agent_result>`.

### Anti-Patterns to Avoid

- **Naming the hook `PostToolUse` for the searcher**: The CONTEXT.md explicitly states "No PostToolUse validator needed (no Write output)". The searcher outputs XML only via SubagentStop. Do not add a PostToolUse hook.
- **Running the searcher in revise mode**: The proposal command must check mode before dispatching. Revise mode skips straight to Step 4-revise.
- **Blocking the proposal on searcher failure**: On any searcher error/timeout, the proposal command sets `BLUEPRINT_XML=""` and continues. Never propagate searcher failures to the user as fatal errors.
- **Adding Write tool to the agent**: The searcher has no Write capability -- enforced by (a) the tools list and (b) the guard hook failing-closed on Write.
- **Using `query-catalog.py get`**: This fetches implementation layers (model.md, backend.md, frontend.md). The guard hook blocks this at the Bash level.
- **Forgetting to add `Task(judo-blueprint-searcher)` to proposal.md.hbs `allowed-tools:`**: Without this, the proposal command cannot dispatch the searcher (Claude Code enforces allowed-tools).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| XML output validation | Custom validator script | `format_agent_decision.py --output-fields "agent,status,reason,blueprints"` | Already handles all agents; fail-open by design; transcript scanning already implemented |
| Guard utility functions | Custom `block_response`/`allow_response` | `guard_common.py` imported functions | Handles XML denial format, exit codes, error handling -- identical across all guards |
| Context file injection | Custom `@` reference builder | `context_files.py --agent judo-blueprint-searcher` | Already handles file existence checks, empty file skipping, directory suffix convention |
| Agent tier resolution | Hard-coded model string | `resolve_tier.py` + `AGENT_TIERS` dict entry | Allows per-tier model upgrades via `/judospec:config` without touching agent files |

**Key insight:** Every piece of infrastructure for a new agent already exists. The work is connecting it, not building new machinery.

## Common Pitfalls

### Pitfall 1: Hook Matcher Misses Tools
**What goes wrong:** Using `matcher: "Write"` misses Bash calls entirely (confirmed in MEMORY.md: "matcher fires only for matching tools -- dead code in hooks for unmatched tools").
**Why it happens:** The hook runner only invokes a hook if the tool name matches the matcher regex.
**How to avoid:** Use `matcher: "Bash|Read|Grep"` to cover all three tools the searcher uses. The guard hook logic handles each tool_name separately.
**Warning signs:** Guard appears to allow Bash commands it should block -- check the matcher regex first.

### Pitfall 2: Flow Order Mismatch (Mode Detection vs Blueprint Search)
**What goes wrong:** CONTEXT.md describes order as "Step 3a: searcher -> Step 3b: detect mode" but searcher must only run in create mode, which requires mode detection first.
**Why it happens:** The CONTEXT.md description focuses on logical ordering (search before scaffold) not strict execution ordering.
**How to avoid:** Detect mode (Step 3b check: `test -f proposal.md`) before dispatching searcher. Only invoke searcher when create mode confirmed. The TaskCreate list numbers are labels, not strict execution order.
**Warning signs:** Searcher invoked in revise mode -- check the proposal.md.hbs for mode gate before searcher dispatch.

### Pitfall 3: query-catalog.py list Output Format Assumption
**What goes wrong:** Assuming `query-catalog.py list` sorts by score descending when it may not yet.
**Why it happens:** CONTEXT.md notes: "query-catalog.py `list` command must sort output by score descending. If not already implemented, a judo-blueprint repo change is needed."
**How to avoid:** The agent instructions should document what to do if output is not sorted (sort manually in Pass 1 logic, or note the dependency). The plan should flag this as a prerequisite check.
**Warning signs:** Agent processes blueprints in arbitrary order -- Pass 1 score-first strategy breaks down.

### Pitfall 4: Read Guard Too Restrictive on research artifacts
**What goes wrong:** Guard blocks the searcher from reading `judospec/changes/<id>/research/model.md` because path check is too narrow.
**Why it happens:** `judospec/changes/` is a different path from `.blueprint-cache/model-blueprints/`. A guard that only allows `.blueprint-cache/` would block research artifact reads.
**How to avoid:** The Read guard must explicitly allow two path classes: (1) `.blueprint-cache/model-blueprints/` with `BLUEPRINT.md` suffix, and (2) `judospec/changes/` with `.md` suffix. Research artifacts come in via `@` references in the Task prompt but the agent still needs to Read them if not pre-loaded.
**Warning signs:** Agent fails to read research.md or research/model.md -- check guard Read path validation.

### Pitfall 5: Missing Template Registration Causes Silent Omission
**What goes wrong:** New `.hbs` files not added to `fullstack-project.yaml` -- the templates exist in source but are never generated into consumer projects.
**Why it happens:** Each new template requires an explicit entry in the YAML registry with `conditionExpression`.
**How to avoid:** Always verify both the agent `.md.hbs` AND the guard `.py.hbs` are registered. Check that `permission: rwxrwx---` is set on the guard hook (Python scripts need execute permission).
**Warning signs:** `mvn clean install` succeeds but generated project has no `judo-blueprint-searcher.md` file in `.claude/agents/`.

### Pitfall 6: Forgetting to Update ALL_CONTEXT_FILES in context_files.py
**What goes wrong:** `context_files.py` has two data structures: `AGENT_CONTEXT` (per-agent filter) and `ALL_CONTEXT_FILES` (superset for no-agent-filter calls). The new agent's files may need to be in `ALL_CONTEXT_FILES` if they're new file types.
**Why it happens:** Research artifacts (research.md, research/model.md, etc.) are already in `ALL_CONTEXT_FILES`. The searcher uses existing file types, so no update to `ALL_CONTEXT_FILES` is needed.
**How to avoid:** Confirm all files in the new `AGENT_CONTEXT["judo-blueprint-searcher"]` list already appear in `ALL_CONTEXT_FILES`. They do (description.md, research.md, research/model.md, research/backend.md, research/frontend.md are all present).

## Code Examples

### Agent File Template Structure

```markdown
<!-- Source: judo-proposal-writer.md.hbs and judo-model-researcher.md.hbs (both verified) -->
---
name: judo-blueprint-searcher
description: Search the blueprint catalog for blueprints relevant to the current change. Returns structured XML with blueprint names, descriptions, and relevance scores.
tools: Bash, Read, Grep
model: opus
color: purple
permissionMode: dontAsk
hooks:
  PreToolUse:
    - matcher: "Bash|Read|Grep"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/blueprint_searcher_guard.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format_agent_decision.py" --output-fields "agent,status,reason,blueprints"
---

You are the **blueprint searcher** for JUDO projects. Your role is to find relevant model blueprints from the catalog that match the current change's entities, patterns, and domain.

## Your Domain

You operate exclusively in **read-only catalog search**:
- Querying `query-catalog.py list` to get blueprints with scores
- Reading `BLUEPRINT.md` files for description confirmation
- Grepping across `BLUEPRINT.md` files for keyword matches

You NEVER access implementation layers (model.md, backend.md, frontend.md).
You NEVER write files. Your output is XML-only via SubagentStop.

## Search Strategy

### Pass 1: Title + Score Match
...

### Pass 2: Ambiguous Title Resolution
...

### Pass 3: Fallback Grep
...

## Output Schema

[XML schema as documented in CONTEXT.md]
```

### Guard Hook Key Logic

```python
# Source: external_developer_guard.py.hbs + guard_common.py.hbs (verified patterns)

BLUEPRINT_CACHE_PATH = ".blueprint-cache/model-blueprints/"
BLUEPRINT_FILENAME = "BLUEPRINT.md"
RESEARCH_PATH = "judospec/changes/"
BLOCKED_LAYER_FILES = ("model.md", "backend.md", "frontend.md")

def validate_bash_command(command: str) -> None:
    """Allow only: python3 .../query-catalog.py --base-dir ... list"""
    reject_shell_metacharacters(command, AGENT_NAME)

    if "query-catalog.py" in command:
        # Must have 'list' subcommand and must NOT have 'get' subcommand
        parts = command.split()
        if "list" in parts and "get" not in parts:
            allow_response()
        block_response(
            "query-catalog.py: only 'list' subcommand is allowed. "
            "'get' fetches implementation layers which blueprint-searcher cannot access."
        )

    block_response(
        f"Bash blocked for {AGENT_NAME}: only 'python3 ... query-catalog.py ... list' is permitted."
    )


def validate_read_path(file_path: str) -> None:
    """Allow BLUEPRINT.md in catalog or any .md in judospec/changes/"""
    norm = file_path.replace("\\", "/")

    # Block implementation layer files explicitly (defense in depth)
    for blocked in BLOCKED_LAYER_FILES:
        if f"/.blueprint-cache/" in norm and norm.endswith(blocked):
            block_response(
                f"Read blocked: {blocked} is an implementation layer file. "
                f"{AGENT_NAME} can only read BLUEPRINT.md frontmatter, not implementation layers."
            )

    # Allow BLUEPRINT.md in the model-blueprints cache
    if BLUEPRINT_CACHE_PATH in norm and norm.endswith(BLUEPRINT_FILENAME):
        allow_response()

    # Allow research artifacts in judospec/changes/
    if RESEARCH_PATH in norm and norm.endswith(".md"):
        allow_response()

    block_response(
        f"Read blocked for {AGENT_NAME}: only BLUEPRINT.md files in "
        f"{BLUEPRINT_CACHE_PATH} and research artifacts in {RESEARCH_PATH} are allowed."
    )


def validate_grep_target(tool_input: dict) -> None:
    """Allow Grep only targeting .blueprint-cache/ with BLUEPRINT.md glob"""
    path = tool_input.get("path", "").replace("\\", "/")
    glob = tool_input.get("glob", "")

    if ".blueprint-cache/" in path and "BLUEPRINT.md" in glob:
        allow_response()

    block_response(
        f"Grep blocked for {AGENT_NAME}: target path must be inside .blueprint-cache/ "
        f"and glob must restrict to BLUEPRINT.md files. "
        f"Path: '{path}', glob: '{glob}'"
    )
```

### proposal.md.hbs Frontmatter Diff

```yaml
# Before:
allowed-tools:
  - Task(judo-proposal-writer)
  - Bash
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList

# After:
allowed-tools:
  - Task(judo-blueprint-searcher)
  - Task(judo-proposal-writer)
  - Bash
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList
```

### context_files.py AGENT_CONTEXT New Entry

```python
# Source: context_files.py.hbs (verified -- all listed files exist in ALL_CONTEXT_FILES)
"judo-blueprint-searcher": [
    "description.md",
    "research.md",
    "research/model.md",
    "research/backend.md",
    "research/frontend.md",
],
```

## State of the Art

| Old Approach | Current Approach | Notes |
|--------------|------------------|-------|
| Proposal-writer self-queries catalog | Separate searcher agent dispatched first | Decided in STATE.md v2.0 decisions: "Blueprint-searcher is a separate agent (not proposal-writer self-querying). Clean separation of concerns." |
| No blueprint context in proposals | Searcher passes XML to proposal-writer | Phase 30 establishes the dispatch; Phase 31 wires blueprint IDs into task descriptions |
| PostToolUse hook validates Write output | SubagentStop hook validates XML output | Searcher has no Write tool -- output validated via SubagentStop only |

**Confirmed infrastructure from Phase 29:**
- `judospec/.blueprint-cache/` populated by `fetch_blueprint_cache()` in `judo.sh.hbs` (lines 918-954)
- Sparse-clone includes `model-blueprints/`, `best-practices/`, `query-catalog.py`
- Cache directory is git-ignored (static .gitignore entry added in Phase 29)
- `query-catalog.py` accepts `--base-dir <path>` and provides `list` and `get <id> --layer <domain>` commands

## Open Questions

1. **query-catalog.py list output format and sort order**
   - What we know: `query-catalog.py` is pulled as-is from judo-blueprint repo. It provides `list` and `get` commands with `--base-dir`.
   - What's unclear: Whether `list` already sorts by score descending. CONTEXT.md flags this as a prerequisite: "If not already implemented, a judo-blueprint repo change is needed."
   - Recommendation: The plan should include a prerequisite verification task -- run `query-catalog.py list` against a sample cache and check if output is score-sorted. If not, document the required upstream change and either (a) have the agent sort the output in Python after receiving it, or (b) block the phase on the upstream change. Agent-side sort is safer for decoupling.

2. **Flow order reconciliation (CONTEXT.md Step 3a before 3b)**
   - What we know: CONTEXT.md says "Step 2 -> Step 3a: searcher -> Step 3b: detect mode -> Step 3c: scaffold". But the searcher only runs in create mode, which requires detecting mode first.
   - What's unclear: Intended literal execution order vs. logical description
   - Recommendation: Detect mode (Step 3b) first, then run searcher (Step 3a) only for create mode. This is the only interpretation that makes the "create mode only" constraint work. The plan should note this explicitly.

3. **Color value for the new agent**
   - What we know: Existing agents use `green`, `orange`, etc. Colors are cosmetic but should be distinct.
   - What's unclear: Which color values are valid/available in Claude Code.
   - Recommendation: Use `purple` (not seen in any existing agent). If purple is invalid, use `cyan` or `blue`. This is Claude's discretion per CONTEXT.md.

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven (mvn clean install) -- no unit test framework for Python hooks |
| Config file | pom.xml at project root |
| Quick run command | `mvn clean install -pl judo-esm-fullstack-project-template-root` |
| Full suite command | `mvn clean install` |

### Phase Requirements -> Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| SEARCH-01 | `judo-blueprint-searcher` in AGENT_TIERS and agent file generated | build | `mvn clean install` + verify `.claude/agents/judo-blueprint-searcher.md` in output | Wave 0 -- template files to create |
| SEARCH-02 | Proposal command dispatches searcher before proposal-writer | manual | Inspect `proposal.md.hbs` for `Task(judo-blueprint-searcher)` in allowed-tools and Step 3a in instructions | Wave 0 -- file to modify |
| SEARCH-03 | Guard blocks model.md/backend.md/frontend.md reads | code review | Read `blueprint_searcher_guard.py.hbs` -- verify `validate_read_path` blocks implementation layer files | Wave 0 -- file to create |
| SEARCH-04 | Three-pass search with combined score | code review | Read agent instructions in `judo-blueprint-searcher.md.hbs` -- verify three-pass strategy documented | Wave 0 -- file to create |
| SEARCH-05 | XML with blueprint names/descriptions/scores | code review | Verify XML schema in agent instructions and `format_agent_decision.py` `--output-fields` call | Wave 0 -- files to create |

### Sampling Rate
- Per task commit: `mvn clean install -pl judo-esm-fullstack-project-template-root` (template compilation only, ~30s)
- Per wave merge: `mvn clean install` (full build)
- Phase gate: Full suite green before `/gsd:verify-work`

### Wave 0 Gaps
- [ ] `.claude/agents/judo-blueprint-searcher.md.hbs` -- covers SEARCH-01, SEARCH-03, SEARCH-04, SEARCH-05 (template to create)
- [ ] `.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs` -- covers SEARCH-03 (guard to create)
- [ ] Modification of `resolve_tier.py.hbs` -- covers SEARCH-01 (one line addition)
- [ ] Modification of `context_files.py.hbs` -- covers SEARCH-02 (one dict entry addition)
- [ ] Modification of `proposal.md.hbs` -- covers SEARCH-02 (dispatch logic + allowed-tools)
- [ ] Registration in `fullstack-project.yaml` -- covers SEARCH-01 (two YAML entries)

No new test framework needed. All validation is template compilation + code review.

## Sources

### Primary (HIGH confidence)
- Direct file reads of all relevant `.hbs` files in this repository -- agent structure, guard pattern, proposal command flow, resolve_tier AGENT_TIERS, context_files AGENT_CONTEXT, fullstack-project.yaml registration pattern
- `guard_common.py.hbs` -- complete API surface for guard utilities confirmed
- `format_agent_decision.py.hbs` -- SubagentStop validation mechanism confirmed
- `proposal.md.hbs` -- current proposal command flow confirmed (Steps 1-5 structure)
- `judo.sh.hbs` lines 918-954 -- Phase 29 blueprint cache infrastructure confirmed

### Secondary (MEDIUM confidence)
- `30-CONTEXT.md` -- detailed user decisions and implementation specifications (primary design document)
- `REQUIREMENTS.md` -- SEARCH-01 through SEARCH-05 requirement definitions
- `STATE.md` -- v2.0 architectural decisions (separate searcher agent, layered access model)

### Tertiary (LOW confidence)
- `query-catalog.py` output format and sort behavior -- NOT verified (script lives in judo-blueprint repo, not this template). Score-sort prerequisite flagged as open question.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all patterns verified from existing codebase
- Architecture: HIGH -- direct templates exist for every component
- Guard hook logic: HIGH -- guard_common.py API fully understood; path-based blocking is straightforward
- Pitfalls: HIGH -- based on direct code examination and MEMORY.md patterns
- query-catalog.py behavior: LOW -- external dependency not inspectable from this repo

**Research date:** 2026-03-10
**Valid until:** 2026-04-10 (stable codebase; guard patterns won't change)
