# Phase 31: Proposal-Writer Enhancement - Research

**Researched:** 2026-03-10
**Domain:** Claude Code agent modification, guard hook extension, YAML schema extension, agent instruction authoring
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Phase Boundary**
- Proposal-writer receives blueprint searcher XML and wires blueprint identifiers (names only) into model-designer task descriptions in tasks.md
- Searcher XML extended with `<domains>` per blueprint (domain data from `query-catalog.py list` Layers column)
- Proposal-writer gains Bash access (guarded) to call `query-catalog.py get <id> --layer <domain>` for informed wiring decisions
- Best-practice wiring is NOT in this phase (PROP-02 deferred to Phase 32 DEV-04)

**Task YAML format**
- Add optional `blueprints:` list field to task entries in tasks.md
- Field contains blueprint IDs as plain strings: `blueprints: ["entity-address-containment", "status-enum-pattern"]`
- Single flat list — no distinction between blueprint types
- Field is optional — only present when a task has matching blueprints; tasks without blueprint references remain unchanged (backward compatible)
- Proposal-writer validator (PostToolUse hook) updated to accept `blueprints` as optional list field; validates each entry is a non-empty string

**Blueprint-to-task mapping**
- Blueprints are multi-domain — each can have model, backend, and/or frontend layers in any combination
- Proposal-writer creates one task per domain per matching blueprint, assigned to the domain's agent (judo-model-designer, judo-backend-developer, judo-frontend-developer)
- Strategy is "annotate existing + new if needed": if research already yields a task for that entity/domain, add the blueprint ID to that task; if no existing task covers the blueprint's domain, create a new task
- When two blueprints apply to the same entity in the same domain, merge them into one task with multiple entries in the `blueprints:` field
- Domain grouping order: process model blueprints first, then backend, then frontend (aligns with task execution order)
- Empty searcher XML (`<blueprints/>`) — skip blueprint wiring entirely, produce tasks.md exactly as today

**Searcher XML extension (Phase 31 scope)**
- Extend Phase 30 searcher's XML output to include `<domains>` per blueprint entry
- Domain data comes from the `Layers` column of `query-catalog.py list` output (already exists)
- Example: `<domains>model,backend,frontend</domains>` inside each `<blueprint>` element
- Searcher continues to search model blueprints only — this only adds domain metadata to existing matches

**Proposal-writer catalog access (PROP-03 relaxed)**
- Proposal-writer CAN call `query-catalog.py get <id> --layer <domain>` for blueprints listed in the searcher XML
- Proposal-writer CAN Read `BLUEPRINT.md` files for blueprints listed in the searcher XML
- Proposal-writer CANNOT call `query-catalog.py list` — independent searching is the searcher's job
- Guard hook (`proposal_writer_guard.py`) updated: whitelist `query-catalog.py` with `get` subcommand only, block `list`
- Proposal-writer gains Bash as a tool (guarded) to execute query-catalog.py commands
- Implementation layer content used internally for wiring decisions only — not surfaced in task descriptions

**Blueprint wiring workflow**
- Per-blueprint sequential: for each matched blueprint, query all its layers via `get`, then write/annotate tasks, then move to next blueprint
- Instructions for the full workflow live in the agent file (`judo-proposal-writer.md.hbs`) as a new `## Blueprint Wiring` section
- Proposal command just injects the searcher XML data in the Task prompt (no wiring instructions in prompt)

**Proposal.md blueprint section**
- proposal.md gets a `## Relevant Blueprints` section listing only the blueprints that were actually wired into tasks (not all searcher matches)
- Lists blueprint names with descriptions (from searcher XML) for human review

**Revise mode**
- Skip blueprints entirely in revise mode — no searcher XML injected
- Blueprint references in existing tasks.md are preserved as-is
- Phase 30 already decided: searcher only runs in create mode

**Prompt injection**
- Searcher XML placed in the proposal-writer's Task prompt after research `@` references, before instructions
- No explicit wiring instructions in the prompt — agent file `## Blueprint Wiring` section covers the workflow
- No new tool changes needed at the proposal command level (Phase 30 already adds Task(judo-blueprint-searcher))

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py `get` whitelisting
- How to structure the `## Blueprint Wiring` section in the agent file (workflow steps, examples)
- How to annotate the `## Relevant Blueprints` section in proposal.md (table vs list format)
- Error handling when query-catalog.py `get` fails for a matched blueprint ID

### Deferred Ideas (OUT OF SCOPE)
- PROP-02 (best-practice wiring in tasks): Deferred to Phase 32 (DEV-04). Not in tasks.md.
- Searcher best-practice searching: Phase 30 decided searcher reads model blueprints only. Not extended in Phase 31.
- Searcher XML caching for revise mode: Decided to skip blueprints in revise mode instead.
- Score-based processing order: User chose domain grouping over score ordering.
- All-searcher-matches in proposal.md: Only wired blueprints appear in the Relevant Blueprints section.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| PROP-01 | Proposal-writer receives blueprint searcher XML results and wires blueprint identifiers (names) into model-designer task descriptions | Agent file modification pattern confirmed; `blueprints:` YAML field extension defined; `## Blueprint Wiring` section in agent instructions covers the workflow |
| PROP-02 | Proposal-writer wires best-practice identifiers into backend/frontend developer task descriptions | DEFERRED to Phase 32 (DEV-04) per CONTEXT.md — not implemented in Phase 31 |
| PROP-03 | Proposal-writer does NOT access implementation details — only names + descriptions from searcher output | RELAXED per CONTEXT.md: proposal-writer CAN call `query-catalog.py get` for listed blueprints; guard hook enforces `get`-only (blocks `list`); implementation content used for wiring decisions only, not surfaced in task output |
</phase_requirements>

## Summary

Phase 31 modifies three existing template files and adds Bash tool access to the proposal-writer agent. The core work is: (1) extending the blueprint searcher's XML schema to include a `<domains>` element per blueprint, (2) adding a `blueprints:` optional field to the tasks.md YAML schema, (3) adding a `## Blueprint Wiring` section to the proposal-writer agent file with the per-blueprint sequential workflow, (4) updating the proposal-writer guard hook to allow `query-catalog.py get` (and block `list`), (5) adding Bash to the proposal-writer's tools list, (6) updating the proposal-writer validator to accept the new optional `blueprints:` field, and (7) adding a `## Relevant Blueprints` section to proposal.md output format. The proposal command itself needs only a trivial update to remove the "Phase 31 deferral note" from the blueprint injection text.

No new files are needed — every component modifies an existing `.hbs` file. The architecture is well understood from Phase 30 research, and all patterns are established in the codebase.

**Primary recommendation:** Single plan with five focused tasks: (1) extend searcher XML schema with `<domains>`; (2) add Bash tool + `## Blueprint Wiring` section to proposal-writer agent + update guard for `get`; (3) update proposal-writer validator to accept `blueprints:` field; (4) update proposal-writer agent output format for `## Relevant Blueprints`; (5) update proposal command to remove Phase 31 deferral note. Linear dependency but tasks 2 and 3 can be parallel; tasks 1 and 5 are independent.

## Standard Stack

### Core (Files to Modify)
| File | Location | Change | Notes |
|------|----------|--------|-------|
| `judo-blueprint-searcher.md.hbs` | `.claude/agents/` | Add `<domains>` to XML output schema + update Pass 1 to include domains from `query-catalog.py list` Layers column | Small schema extension; no guard changes needed |
| `judo-proposal-writer.md.hbs` | `.claude/agents/` | Add `Bash` to tools list; add `## Blueprint Wiring` section; add `## Relevant Blueprints` to output format | Primary agent content change |
| `proposal_writer_guard.py.hbs` | `.claude/hooks/judospec/guards/` | Add Bash handler: whitelist `query-catalog.py get`, block `list`; update matcher to include Bash | Mirrors blueprint_searcher_guard pattern inversely |
| `proposal_writer_validator.py.hbs` | `.claude/hooks/judospec/validators/` | Accept optional `blueprints:` field in tasks.md YAML; validate each entry is non-empty string | Small addition to `validate_tasks_yaml()` |
| `proposal.md.hbs` | `.claude/commands/judospec/` | Remove "Blueprint integration into tasks is handled in Phase 31." deferral note from Step 4 injection | One-line text change |

### No New Files Required
Phase 31 has zero new template files. All changes are modifications to existing `.hbs` files. No `fullstack-project.yaml` changes needed.

### Key Supporting Infrastructure (Unchanged)
| Component | Location | Used By |
|-----------|----------|---------|
| `guard_common.py` | `.claude/hooks/judospec/guards/` | `proposal_writer_guard.py` imports `block_response`, `allow_response`, `parse_hook_input`, `validate_required_fields`, `reject_shell_metacharacters`, `check_model_file_access` |
| `query-catalog.py` | `judospec/.blueprint-cache/` | Proposal-writer calls `get <id> --layer <domain>`; accepts `--base-dir <path>` |
| `format_agent_decision.py` | `.claude/hooks/judospec/decisions/` | SubagentStop validation — no changes needed |

## Architecture Patterns

### File Structure (Modifications Only)

```
judo-esm-fullstack-project-template-root/src/main/resources/
├── .claude/agents/
│   ├── judo-blueprint-searcher.md.hbs     MODIFY: add <domains> to XML schema
│   └── judo-proposal-writer.md.hbs        MODIFY: add Bash tool, Blueprint Wiring section
├── .claude/hooks/judospec/
│   ├── guards/
│   │   └── proposal_writer_guard.py.hbs   MODIFY: add Bash handler for query-catalog.py get
│   └── validators/
│       └── proposal_writer_validator.py.hbs  MODIFY: accept blueprints: optional field
└── .claude/commands/judospec/
    └── proposal.md.hbs                     MODIFY: remove Phase 31 deferral note
```

### Pattern 1: Extended Searcher XML Schema

The Phase 30 XML schema needs `<domains>` added inside each `<blueprint>` element. The domains come from the `Layers` column of `query-catalog.py list` output (comma-separated string like `model,backend,frontend`).

**Updated XML output schema for judo-blueprint-searcher:**

```xml
<agent_result>
  <agent>judo-blueprint-searcher</agent>
  <status>complete</status>
  <reason>Found 3 blueprints: 2 high confidence, 1 medium confidence</reason>
  <blueprints>
    <high_confidence>
      <blueprint name="entity-address-containment" score="0.92">
        <description>Blueprint for entity with contained address relation</description>
        <domains>model,backend</domains>
      </blueprint>
      <blueprint name="status-enum-pattern" score="0.84">
        <description>Blueprint for status tracking via enum attribute</description>
        <domains>model</domains>
      </blueprint>
    </high_confidence>
    <medium_confidence>
      <blueprint name="audit-log-mixin" score="0.63">
        <description>Blueprint for adding audit log fields to an entity</description>
        <domains>model,backend,frontend</domains>
      </blueprint>
    </medium_confidence>
  </blueprints>
</agent_result>
```

The `query-catalog.py list` output already has a `Layers` column. The searcher extracts this value and includes it as `<domains>` for each blueprint it selects. This is a pure metadata addition — the guard already allows `query-catalog.py list` which provides the Layers column.

**Searcher instructions change:** In the Pass 1 section, instruct the searcher to extract the Layers value from the `list` output for each selected blueprint and include it as `<domains>` in the XML output. The Layers value is already available from the same `list` command — no extra queries needed.

### Pattern 2: Adding Bash Tool to Proposal-Writer Agent

Current proposal-writer frontmatter:
```yaml
tools: Read, Write, Grep, Glob, AskUserQuestion
```

Updated frontmatter (add Bash):
```yaml
tools: Read, Write, Grep, Glob, Bash, AskUserQuestion
```

The existing hook matcher already covers Bash:
```yaml
hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"    # Bash already in matcher
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Read|Write|Grep"               # This hook does NOT cover Bash
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/proposal_writer_guard.py"
```

The `guard_model_read.py` matcher already includes `Bash` — that hook will fire. However, `proposal_writer_guard.py` uses `matcher: "Read|Write|Grep"` — Bash is NOT in this matcher. To enforce the `query-catalog.py get`-only Bash whitelist, the `proposal_writer_guard.py` matcher must be updated to include Bash:

```yaml
    - matcher: "Read|Write|Grep|Bash"          # Add Bash here
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/proposal_writer_guard.py"
```

**CRITICAL:** The matcher in the agent frontmatter must be updated alongside the guard hook logic. Without this, Bash calls will not be checked by `proposal_writer_guard.py`.

### Pattern 3: Proposal-Writer Guard Hook — Bash Whitelist

Current `proposal_writer_guard.py` has no Bash handling (Bash was not in the tools list). The guard's current structure:
1. Allow Glob
2. Check `.model` file access (`check_model_file_access`)
3. Allow Read, Grep (after model check)
4. Check Write against ALLOWED_SUFFIXES
5. Block unknown tools (fail-closed)

**Required addition:** Add a `validate_bash_command()` function and call it when `tool_name == "Bash"`. This must be inserted after the Glob check but before the fail-closed block:

```python
ALLOWED_BASH_PROGRAMS = ("query-catalog.py",)
ALLOWED_BASH_SUBCOMMAND = "get"
BLOCKED_BASH_SUBCOMMAND = "list"

def validate_bash_command(command: str) -> None:
    """Allow only: python3 .../query-catalog.py --base-dir ... get <id> --layer <domain>

    Blocks:
    - query-catalog.py list (searching is the searcher's job)
    - Any other Bash command
    """
    reject_shell_metacharacters(command, AGENT_NAME)

    if "query-catalog.py" in command:
        parts = command.split()
        # Must have 'get' subcommand and must NOT have 'list' subcommand
        if ALLOWED_BASH_SUBCOMMAND in parts and BLOCKED_BASH_SUBCOMMAND not in parts:
            allow_response()
        # query-catalog.py present but wrong subcommand
        block_response(
            f"query-catalog.py: only the 'get' subcommand is allowed for {AGENT_NAME}. "
            "The 'list' subcommand performs catalog searching which is the blueprint-searcher's role. "
            "Use: python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ "
            "get <blueprint-id> --layer <domain>"
        )

    block_response(
        f"Bash blocked for {AGENT_NAME}: only 'python3 ... query-catalog.py ... get ...' is permitted. "
        "No other Bash commands are allowed. "
        "The proposal-writer uses Bash only to query blueprint implementation details via query-catalog.py get."
    )
```

The main() function needs Bash dispatch added between Glob and the existing model-file check:
```python
def main():
    input_data = parse_hook_input()
    tool_name, tool_input = validate_required_fields(input_data)

    # Glob is always safe (returns paths only)
    if tool_name == "Glob":
        allow_response()

    # Bash: only query-catalog.py get
    if tool_name == "Bash":
        validate_bash_command(tool_input.get("command", "").strip())

    # Protect .model files from content access (Read, Grep, Write)
    check_model_file_access(tool_name, tool_input)
    # ... rest unchanged
```

### Pattern 4: Proposal-Writer Validator — Optional `blueprints:` Field

Current `proposal_writer_validator.py` validates tasks.md required fields: `id`, `subject`, `agent`, `blockedBy`. The new `blueprints:` field is optional and must not trigger validation errors.

**Change to `validate_tasks_yaml()`:**

Add a validation step that checks the `blueprints:` field when present:

```python
# After the existing required-field loop, add:

# Validate optional 'blueprints:' field when present
for block in task_blocks:
    if not block.strip():
        continue
    id_match = re.search(r'- id:\s*"?([^"\s]+)"?', block)
    if not id_match:
        continue
    task_id = id_match.group(1)

    # Check blueprints field if present
    blueprints_match = re.search(r'blueprints:\s*\[([^\]]*)\]', block)
    if blueprints_match:
        # Extract individual blueprint IDs and validate each is non-empty
        blueprints_content = blueprints_match.group(1)
        # Split on commas, strip quotes and whitespace
        entries = [e.strip().strip('"').strip("'") for e in blueprints_content.split(',') if e.strip()]
        for entry in entries:
            if not entry:
                errors.append(
                    f"Task {task_id}: 'blueprints' list contains empty entry. "
                    "Each blueprint ID must be a non-empty string."
                )
```

**Key insight:** The validator is fail-open (exits 0 on errors) except for structural issues. The `blueprints:` validation follows the same lightweight pattern — check format without blocking valid content. Tasks WITHOUT the `blueprints:` field are completely unaffected (the check only runs when `blueprints:` is found).

### Pattern 5: Blueprint Wiring Section in Agent File

The `## Blueprint Wiring` section is new content added to `judo-proposal-writer.md.hbs`. It describes the sequential per-blueprint workflow. This section sits after the existing `## Constraints` section and before `## Output Schema`.

**Proposed structure:**

```markdown
## Blueprint Wiring

When your prompt includes a `<blueprint_context>` block from the blueprint searcher,
wire the relevant blueprints into your tasks.md as follows.

**If `<blueprint_context>` is absent or contains `<blueprints/>` (empty):**
Skip blueprint wiring entirely. Produce tasks.md exactly as you would without blueprint context.

**If `<blueprint_context>` contains blueprint entries:**

### Workflow (per-blueprint sequential)

Process blueprints in domain order: model blueprints first, then backend, then frontend.

For each blueprint in the `<blueprint_context>`:

1. **Parse domains** — read the `<domains>` element (e.g., `model,backend,frontend`) to identify
   which layers this blueprint applies to.

2. **Query implementation details** — for each domain in the blueprint's domains list, call:
   ```bash
   python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ get <blueprint-id> --layer <domain>
   ```
   Read the output to understand what the blueprint implements in that domain. Use this
   information to make informed wiring decisions.

   You may also Read the BLUEPRINT.md file for additional context:
   ```
   Read(file_path="judospec/.blueprint-cache/model-blueprints/<blueprint-id>/BLUEPRINT.md")
   ```

3. **Wire into tasks** — using the implementation details:
   - **Annotate existing task**: if you already have a task for the relevant entity/domain,
     add the blueprint ID to its `blueprints:` field.
   - **Create new task**: if no existing task covers the blueprint's domain for this entity,
     create a new task for the appropriate agent and include the `blueprints:` field.
   - **Merge**: if two blueprints apply to the same entity in the same domain, add both IDs
     to the `blueprints:` list of one task.

4. **Move to next blueprint.**

### Tasks.md Blueprint Field

Add the optional `blueprints:` field to any task that references a blueprint:

```yaml
- id: T1
  subject: "Add Customer entity with address relation"
  agent: judo-model-designer
  blockedBy: []
  blueprints: ["entity-address-containment"]
- id: T2
  subject: "Add Order entity with status enum"
  agent: judo-model-designer
  blockedBy: [T1]
  blueprints: ["status-enum-pattern", "audit-log-mixin"]
- id: T3
  subject: "Implement Customer address backend logic"
  agent: judo-backend-developer
  blockedBy: [T-VERIFY-MODEL]
  blueprints: ["entity-address-containment"]
```

Field rules:
- `blueprints:` is optional — tasks without blueprint matches remain unchanged
- Each entry is a blueprint ID string (exactly as it appears in the `<blueprint_context>`)
- Single flat list — no distinction between blueprint types within a task
- When empty searcher XML: omit the field entirely from all tasks

### Error Handling

If `query-catalog.py get` returns a non-zero exit code for a blueprint:
- Log a note in the `<reason>` field of your `<agent_result>`:
  "Blueprint <id> query failed — wired by name only"
- Still add the blueprint ID to the relevant task's `blueprints:` field
- Continue to the next blueprint

### Proposal.md — Relevant Blueprints Section

After wiring is complete, add a `## Relevant Blueprints` section to proposal.md listing
only the blueprints that were actually wired into tasks:

```markdown
## Relevant Blueprints

| Blueprint | Description | Wired Into |
|-----------|-------------|------------|
| `entity-address-containment` | Blueprint for entity with contained address relation | T1, T3 |
| `status-enum-pattern` | Blueprint for status tracking via enum attribute | T2 |
```

Omit this section if no blueprints were wired (empty `<blueprint_context>`).
```

### Pattern 6: Proposal Command Step 4 Update (Trivial)

The only change to `proposal.md.hbs` Step 4 is removing the deferral note:

```
# Before:
The blueprint selections above are provided for your planning context.
Blueprint integration into tasks is handled in Phase 31.

# After:
The blueprint selections above are provided for your planning context.
```

No structural changes to the prompt injection logic — it already works correctly from Phase 30.

### Anti-Patterns to Avoid

- **Adding Bash to proposal-writer without updating the hook matcher:** The `proposal_writer_guard.py` hook uses `matcher: "Read|Write|Grep"`. Bash calls will NOT be intercepted by this hook without updating the matcher. This is the most likely integration error.
- **Allowing `query-catalog.py list` in the proposal-writer guard:** The searcher's job is searching. The proposal-writer's guard must explicitly block `list` and allow only `get`. Using the same whitelist pattern as the searcher (but inverted) is correct.
- **Hardcoding domain layer assumptions:** Domains come from the `<domains>` element in the searcher XML — do not assume model-only. A blueprint with `<domains>model,backend</domains>` must be wired to both model-designer and backend-developer tasks.
- **Forgetting `Read` tool for BLUEPRINT.md access:** The proposal-writer already has Read in its tools list. No change needed to allow BLUEPRINT.md reads — the guard's existing Read allowance (all non-.model files) already permits this.
- **Putting wiring instructions in the proposal command prompt:** The CONTEXT.md decision is clear: "No explicit wiring instructions in the prompt — agent file `## Blueprint Wiring` section covers the workflow." Only the blueprint XML data goes in the prompt.
- **Modifying `fullstack-project.yaml`:** No new files = no new YAML registrations needed.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Bash whitelisting in guard | Custom allow/deny logic | `reject_shell_metacharacters` + same pattern as `blueprint_searcher_guard.py` | guard_common already handles shell metacharacter rejection; same allow/block pattern used across all guards |
| Task YAML validation for new field | Full YAML parser | Regex-based `blueprints:` check, same style as existing required-field validation | Validator already uses regex throughout; adding full YAML parsing would over-engineer it |
| Domain extraction | Parsing the catalog list manually | `<domains>` element from searcher XML passed through | Domains are already computed by the searcher from `query-catalog.py list` — don't re-derive them in proposal-writer |
| Blueprint content lookup | New Read guard logic | Existing Read guard in `proposal_writer_guard.py` already allows all non-.model reads | BLUEPRINT.md is a plain .md file in `.blueprint-cache/` — no guard changes needed for Read |

**Key insight:** The proposal-writer already has Read access to any non-.model file. Reading BLUEPRINT.md files is already permitted without any guard changes. Only Bash needs to be added and guarded.

## Common Pitfalls

### Pitfall 1: Bash Tool Added to Agent But Matcher Not Updated in Frontmatter Hook
**What goes wrong:** `proposal_writer_guard.py` uses `matcher: "Read|Write|Grep"`. Adding Bash to the tools list without adding it to this matcher means Bash calls go through `guard_model_read.py` (which has `Read|Grep|Write|Edit|Bash`) but NOT through `proposal_writer_guard.py`. The `query-catalog.py list` blocking logic is never invoked.
**Why it happens:** Two separate hooks fire on tool use; each has its own matcher regex. Updating the tools list doesn't update the matchers.
**How to avoid:** Update BOTH the `tools:` frontmatter field AND the `matcher:` regex in the second hook entry (`proposal_writer_guard.py`).
**Warning signs:** Proposal-writer successfully calls `query-catalog.py list` — the guard never blocked it. Check the agent frontmatter hook matchers.

### Pitfall 2: `<domains>` Not Available in Searcher XML When Proposal-Writer Needs It
**What goes wrong:** The proposal-writer tries to read `<domains>` from the blueprint XML but the searcher was not updated to include it, so the element is absent. The wiring workflow silently falls back or errors.
**Why it happens:** The searcher XML extension (adding `<domains>`) is a separate task from the proposal-writer wiring. If the searcher task is not completed first, the downstream consumer gets malformed input.
**How to avoid:** The plan's dependency chain must ensure the searcher XML schema task (in `judo-blueprint-searcher.md.hbs`) completes before the proposal-writer wiring logic is written. The agent instructions must document the `<domains>` format explicitly.
**Warning signs:** Blueprint wiring section assumes `<domains>` but produces incorrect task assignments when it's absent from the XML.

### Pitfall 3: Validator Rejects Tasks.md with `blueprints:` Field
**What goes wrong:** The current `validate_tasks_yaml()` parses task blocks and checks for required fields. The `blueprints:` field is new and unknown to the current regex logic. If the validator contains logic that rejects unknown fields, tasks.md with blueprint annotations would fail validation.
**Why it happens:** The existing validator uses regex-based block splitting. The `blueprints:` field won't trigger the existing checks, but if the validator is strict about extra fields, it could fail.
**Actual status (verified):** The current validator only checks for PRESENCE of required fields (`subject:`, `agent:`, `blockedBy:`). It does NOT reject unknown fields. Adding `blueprints:` will NOT break existing validation. Only the new positive validation (checking `blueprints:` entries are non-empty strings) needs to be added.
**How to avoid:** Verify the validator logic before assuming it needs changes beyond the new field validation.

### Pitfall 4: Proposal-Writer Queries `query-catalog.py` for Blueprints Not in the Searcher XML
**What goes wrong:** The proposal-writer, with Bash access and `get` whitelisted, might attempt to call `query-catalog.py get` on blueprints it discovers itself (not from the searcher XML). This violates the "strict separation: searcher searches, proposal-writer consumes" design principle.
**Why it happens:** The agent has Bash access and could call `get` for any ID it invents or infers.
**How to avoid:** The `## Blueprint Wiring` section instructions must be explicit: "Call `query-catalog.py get` ONLY for blueprints listed in the `<blueprint_context>` XML that you received in your prompt. Do not discover new blueprints — that is the blueprint-searcher's role." The guard cannot enforce ID restriction, so instructions must.
**Warning signs:** Proposal-writer queries blueprint IDs not found in the `<blueprint_context>` block.

### Pitfall 5: `## Relevant Blueprints` Section Written to tasks.md Instead of proposal.md
**What goes wrong:** The agent writes the `## Relevant Blueprints` section to tasks.md instead of proposal.md, corrupting the YAML structure.
**Why it happens:** The agent produces both files and may confuse which section goes where.
**How to avoid:** The `## Blueprint Wiring` section must explicitly state "Add a `## Relevant Blueprints` section to **proposal.md**" with the markdown format. The validator only validates YAML structure of tasks.md — a Relevant Blueprints markdown section in tasks.md would cause YAML parse failures, so the guard would catch it on re-write.

### Pitfall 6: `domains` Element Parsed as Comma-Separated vs. Multiple Elements
**What goes wrong:** The agent instructions or proposal-writer parsing logic expects separate `<domain>` child elements, but the decided format is a single comma-separated string `<domains>model,backend,frontend</domains>`.
**Why it happens:** XML can represent lists as repeated child elements OR as comma-separated text; the design must choose one.
**How to avoid:** The format is decided: single `<domains>` element with comma-separated string. Both the searcher output schema example and the blueprint wiring workflow instructions must use this exact format consistently. No XML child-element parsing — just split on commas.

## Code Examples

### Extended Searcher XML with `<domains>`

```xml
<!-- Source: CONTEXT.md decision + query-catalog.py list Layers column -->
<blueprints>
  <high_confidence>
    <blueprint name="entity-address-containment" score="0.92">
      <description>Blueprint for entity with contained address relation</description>
      <domains>model,backend</domains>
    </blueprint>
  </high_confidence>
  <medium_confidence>
    <blueprint name="audit-log-mixin" score="0.63">
      <description>Blueprint for adding audit log fields to an entity</description>
      <domains>model,backend,frontend</domains>
    </blueprint>
  </medium_confidence>
</blueprints>
```

### tasks.md with `blueprints:` Field

```yaml
# Source: CONTEXT.md task YAML format decision
tasks:
  - id: T1
    subject: "Add Customer entity with address relation"
    agent: judo-model-designer
    blockedBy: []
    blueprints: ["entity-address-containment"]
  - id: T2
    subject: "Add Order entity with status tracking"
    agent: judo-model-designer
    blockedBy: [T1]
    blueprints: ["status-enum-pattern", "audit-log-mixin"]
  - id: T-VERIFY-MODEL
    subject: "Verify model changes and build"
    agent: judo-verifier
    blockedBy: [T2]
  - id: T3
    subject: "Implement Customer address backend logic"
    agent: judo-backend-developer
    blockedBy: [T-VERIFY-MODEL]
    blueprints: ["entity-address-containment"]
  - id: T4
    subject: "Build order management UI"
    agent: judo-frontend-developer
    blockedBy: [T-VERIFY-MODEL]
```

### Proposal-Writer Guard Bash Handler (Updated)

```python
# Source: CONTEXT.md guard hook decisions + pattern from blueprint_searcher_guard.py.hbs (verified)

def validate_bash_command(command: str) -> None:
    """Allow only: python3 .../query-catalog.py --base-dir ... get <id> --layer <domain>

    Blocks:
    - query-catalog.py list (independent searching forbidden)
    - Any other Bash command
    """
    reject_shell_metacharacters(command, AGENT_NAME)

    if "query-catalog.py" in command:
        parts = command.split()
        if "get" in parts and "list" not in parts:
            allow_response()
        block_response(
            f"query-catalog.py: only the 'get' subcommand is allowed for {AGENT_NAME}. "
            "The 'list' subcommand performs catalog searching which is the blueprint-searcher's role. "
            "Use: python3 judospec/.blueprint-cache/query-catalog.py "
            "--base-dir judospec/.blueprint-cache/ get <blueprint-id> --layer <domain>"
        )

    block_response(
        f"Bash blocked for {AGENT_NAME}: only 'python3 ... query-catalog.py ... get ...' is permitted. "
        "No other Bash commands are allowed. "
        "The proposal-writer uses Bash only to query blueprint implementation details."
    )
```

### Updated Proposal-Writer Hook Matcher in Frontmatter

```yaml
# Source: judo-proposal-writer.md.hbs (verified current state)
# Change: add Bash to tools list AND to proposal_writer_guard.py matcher

hooks:
  PreToolUse:
    - matcher: "Read|Grep|Write|Edit|Bash"    # UNCHANGED (already covers Bash)
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/guard_model_read.py"
    - matcher: "Read|Write|Grep|Bash"          # CHANGED: add Bash
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/proposal_writer_guard.py"
```

### Validator Addition for `blueprints:` Field

```python
# Source: proposal_writer_validator.py.hbs (verified current structure)
# Addition to validate_tasks_yaml() function

# Validate optional blueprints: field when present
for block in task_blocks:
    if not block.strip():
        continue
    id_match = re.search(r'- id:\s*"?([^"\s]+)"?', block)
    if not id_match:
        continue
    task_id = id_match.group(1)

    # Check blueprints field only if present
    blueprints_match = re.search(r'blueprints:\s*\[([^\]]*)\]', block)
    if blueprints_match:
        entries_str = blueprints_match.group(1)
        entries = [e.strip().strip('"').strip("'") for e in entries_str.split(',') if e.strip()]
        for entry in entries:
            if not entry:
                errors.append(
                    f"Task {task_id}: 'blueprints' list contains empty entry. "
                    "Each blueprint ID must be a non-empty string."
                )
```

## State of the Art

| Old Approach | Current Approach (Phase 31) | Impact |
|--------------|----------------------------|--------|
| Blueprint context injected as "for planning context only, Phase 31 deferred" | Blueprint context actively wired into tasks.md `blueprints:` field | Model-designer tasks carry blueprint IDs for Phase 32 DEV-01/DEV-02/DEV-03 consumption |
| Proposal-writer has no Bash access (Read/Write/Grep/Glob only) | Proposal-writer has guarded Bash access (query-catalog.py get only) | Informed wiring decisions based on actual implementation content |
| tasks.md YAML schema: id, subject, agent, blockedBy, generator_ignore | tasks.md YAML schema: adds optional blueprints: list | Downstream agents (Phase 32) can read blueprint IDs directly from task YAML |
| Searcher XML has no domain data per blueprint | Searcher XML includes `<domains>` element from query-catalog.py Layers column | Proposal-writer can create correct domain-specific tasks without querying domains separately |

## Open Questions

1. **query-catalog.py `list` output format — Layers column name and format**
   - What we know: CONTEXT.md states "Domain data comes from the `Layers` column of `query-catalog.py list` output (already exists)." The query-catalog.py script is pulled from the judo-blueprint repo and is not inspectable here.
   - What's unclear: Exact column name (`Layers`, `layers`, `layer`?), exact format (comma-separated? space-separated? multi-row?).
   - Recommendation: The searcher agent instructions should document that the Layers column contains the domain list and show the expected format. The planner should add a note to test against actual `query-catalog.py list` output. If the column format differs, the extraction logic in the searcher's Pass 1 needs adjustment. The searcher's guard already allows `query-catalog.py list`, so no guard changes are needed regardless.

2. **How does `query-catalog.py get` output look for the proposal-writer?**
   - What we know: SCRIPT-04 states the tool provides `get <id> --layer <domain>` and "missing layer file returns error with guidance (exit 1)". The proposal-writer calls this to get implementation details.
   - What's unclear: Exact output format of `get` (markdown? JSON? plain text?). The wiring instructions should guide the proposal-writer on how to parse/use the output.
   - Recommendation: The `## Blueprint Wiring` section instructions should not prescribe how to parse the `get` output — just state "read the output to understand what the blueprint implements in that domain." If the format is simple markdown, the agent will handle it naturally.

3. **BLUEPRINT.md guard access for proposal-writer**
   - What we know: The current `proposal_writer_guard.py` allows Read of all non-.model files (the guard's Read logic is simply `check_model_file_access` + allow). BLUEPRINT.md files in `.blueprint-cache/` are plain `.md` files — they will be allowed without any guard changes.
   - What's unclear: Nothing — this was verified from reading the actual guard code. Read access is already open for all non-.model files.
   - Recommendation: No guard change needed for BLUEPRINT.md reads. The `## Blueprint Wiring` section can instruct the agent to Read BLUEPRINT.md without any caveat.

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven (mvn clean install) — no unit test framework for Python hooks |
| Config file | pom.xml at project root |
| Quick run command | `mvn clean install -pl judo-esm-fullstack-project-template-root` |
| Full suite command | `mvn clean install` |

### Phase Requirements -> Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| PROP-01 | tasks.md tasks have `blueprints:` field with blueprint IDs from searcher XML | code review | Read `judo-proposal-writer.md.hbs` — verify `## Blueprint Wiring` section documents the workflow and YAML examples show `blueprints:` field | Wave 0 — file to modify |
| PROP-01 | Searcher XML contains `<domains>` per blueprint | code review | Read `judo-blueprint-searcher.md.hbs` — verify `<domains>` in output schema; inspect `proposal_writer_validator.py.hbs` accepts `blueprints:` | Wave 0 — files to modify |
| PROP-02 | (deferred — not in Phase 31) | N/A | N/A | N/A |
| PROP-03 | Proposal-writer can call `query-catalog.py get` but not `list` | code review | Read `proposal_writer_guard.py.hbs` — verify Bash handler allows `get`, blocks `list`; verify `matcher:` includes Bash | Wave 0 — file to modify |
| PROP-03 | Proposal-writer Bash is guarded (no unrestricted Bash) | build | `mvn clean install` + verify generated `proposal_writer_guard.py` has Bash whitelist logic | Wave 0 — template to verify after modification |

### Sampling Rate
- Per task commit: `mvn clean install -pl judo-esm-fullstack-project-template-root` (template compilation only, ~30s)
- Per wave merge: `mvn clean install` (full build)
- Phase gate: Full suite green before `/gsd:verify-work`

### Wave 0 Gaps
- [ ] Modification of `judo-blueprint-searcher.md.hbs` — extend XML output schema with `<domains>` (PROP-01 prerequisite)
- [ ] Modification of `judo-proposal-writer.md.hbs` — add Bash to tools, add `## Blueprint Wiring` section, add `## Relevant Blueprints` format (PROP-01, PROP-03)
- [ ] Modification of `proposal_writer_guard.py.hbs` — add Bash handler + update matcher regex (PROP-03)
- [ ] Modification of `proposal_writer_validator.py.hbs` — accept optional `blueprints:` field (PROP-01 validation)
- [ ] Modification of `proposal.md.hbs` — remove Phase 31 deferral note (cleanup)

No new test infrastructure needed. All validation is template compilation + code review of modified `.hbs` files.

## Sources

### Primary (HIGH confidence)
- Direct file read: `judo-proposal-writer.md.hbs` (lines 1-510) — confirmed current tools list, hook matchers, task YAML schema, output format
- Direct file read: `proposal_writer_guard.py.hbs` (lines 1-70) — confirmed current guard structure, ALLOWED_SUFFIXES, no Bash handling
- Direct file read: `proposal_writer_validator.py.hbs` (lines 1-174) — confirmed current validation logic, regex patterns, no blueprints: check
- Direct file read: `judo-blueprint-searcher.md.hbs` (lines 1-175) — confirmed Phase 30 XML schema, no `<domains>` yet
- Direct file read: `proposal.md.hbs` (lines 1-378) — confirmed Phase 30 blueprint injection text with deferral note
- Direct file read: `blueprint_searcher_guard.py.hbs` (lines 1-158) — confirmed guard pattern for Bash whitelist (inverse logic applies to proposal-writer)
- Direct file read: `guard_common.py.hbs` (lines 1-306) — confirmed `reject_shell_metacharacters`, `block_response`, `allow_response`, `validate_required_fields` API

### Secondary (MEDIUM confidence)
- `31-CONTEXT.md` — detailed user decisions and implementation specifications (primary design document for Phase 31)
- `30-RESEARCH.md` — Phase 30 established patterns; searcher XML schema and guard patterns documented

### Tertiary (LOW confidence)
- `query-catalog.py list` Layers column format — NOT verified (script in judo-blueprint repo). Domain extraction logic in searcher depends on this.
- `query-catalog.py get` output format — NOT verified. Proposal-writer's wiring instructions reference this output but format is not confirmed.

## Metadata

**Confidence breakdown:**
- Standard stack (files to modify): HIGH — all current file states verified by direct read
- Guard hook pattern: HIGH — blueprint_searcher_guard.py provides exact inverse pattern
- Validator extension: HIGH — current validator logic verified, regex pattern clear
- Agent instruction content: MEDIUM — structure is clear but exact wording of `## Blueprint Wiring` is discretionary
- query-catalog.py output formats: LOW — external dependency, not inspectable from this repo

**Research date:** 2026-03-10
**Valid until:** 2026-04-10 (stable codebase; all modified files verified)
