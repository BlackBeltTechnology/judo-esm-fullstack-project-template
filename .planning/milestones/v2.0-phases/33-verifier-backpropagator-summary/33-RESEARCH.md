# Phase 33: Verifier, Backpropagator & Summary - Research

**Researched:** 2026-03-10
**Domain:** Agent template modification — verifier blueprint access, backpropagator blueprint signaling, summarizer blueprint tracking
**Confidence:** HIGH

## Summary

Phase 33 modifies five existing template files to wire blueprint catalog awareness into the verifier, backpropagator, and summarizer agents. All changes are surgical modifications to existing `.hbs` templates — no new templates are registered in `fullstack-project.yaml` and no new agent files are created.

The verifier gains guarded Bash access to `query-catalog.py get <id> --layer <domain>` for all three domain layers. It reads blueprint IDs from tasks.md `blueprints:` field, queries detection queries and implementation content per layer, and reports blueprint-specific failures via a new `Blueprint` column in the `verification.md` Acceptance Criteria Checks table. The backpropagator parses this Blueprint column to produce blueprint-aware fix tasks with exact `query-catalog.py get` re-read instructions. The summarizer delegates entirely to `generate_summary.py`, which gains two new parse functions that extract blueprint IDs from tasks.md YAML and domain info from verification.md's Blueprint column.

**Primary recommendation:** Implement as five targeted file modifications following the established guard hook pattern from Phase 30 (blueprint-searcher) and Phase 32 (developer agents). The guard pattern for `query-catalog.py get --layer` is the same structure used by developer agent guards — apply it to verifier with all-domain access instead of domain-restricted access.

---

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Verifier Blueprint Access (VER-01, VER-02)**
- Full catalog access: Verifier queries model.md (detection queries) and all domain layers (model, backend, frontend) via guarded Bash
- Guard whitelist: `query-catalog.py get <id> --layer <domain>` allowed for all three domains (unlike developer agents which are domain-restricted)
- Follows Phase 32 pattern: Guarded Bash access to query-catalog.py, same whitelist structure as developer agents
- No `list` access: Verifier doesn't search catalog — only queries specific blueprint IDs extracted from tasks.md

**Verifier Blueprint Discovery**
- Reads tasks.md: Verifier parses the `blueprints:` field from each task entry (same YAML parsing pattern as Phase 32 developers)
- Extracts blueprint IDs: For each task with a `blueprints:` list, verifier extracts the blueprint IDs
- Sequential verification: For each blueprint, query all layers via `get <id> --layer <domain>`, then verify detection queries and implementation

**Verifier Workflow**
- Inline with acceptance criteria: Blueprint verification happens as part of existing acceptance criteria checks, not a separate pass
- For each acceptance scenario: If the task has blueprints, verifier queries the blueprint's detection queries from model.md layer and verifies against model/build state
- Multi-domain verification: Verifier checks all domain layers (model, backend, frontend) for each blueprint to ensure complete implementation

**Verification.md Blueprint Signaling (VER-03)**
- New Blueprint column: Acceptance Criteria Checks table gets a `Blueprint` column between `Scenario` and `Status`
- Format: "Blueprint ID (domains)" — e.g., "entity-address-containment (model,backend)"
- Non-blueprint checks: Show "N/A" in Blueprint column
- Backpropagator parses: The Blueprint column gives clear signal for blueprint-related failures (re-read instruction needed) vs regular failures

**Backpropagator Blueprint Handling (VER-04)**
- Parses verification.md table: Backpropagator reads verification.md Acceptance Criteria Checks table, extracts Blueprint column for failed rows
- Blueprint-aware fix tasks: When Blueprint column != "N/A" and Status = fail, create blueprint-related fix task
- Fix task format: "Fix: [issue]. Re-read via: query-catalog.py get <id> --layer <domain>"
- Domain-specific re-read: Fix task includes the exact domain layer that failed and the full query-catalog.py command for developer to run

**Summarizer Blueprint Tracking (SUM-01, SUM-02)**
- Script-based extraction: `generate_summary.py` handles blueprint extraction (summarizer agent just calls the script)
- Two-source parsing:
  - Extract blueprint IDs from tasks.md `blueprints:` field
  - Extract domains from verification.md Blueprint column (format: "id (domains)")
- No catalog access: Summarizer doesn't need catalog query — reuses existing verification data
- Output formats:
  - Body section: `## Blueprints Used` table with `| Blueprint ID | Domains |` columns
  - Frontmatter: `blueprints-used:` YAML object mapping IDs to domain lists: `{id: [domains], ...}`

**Agent File Modifications**
- `judo-verifier.md.hbs`: Add `## Blueprint Verification` section documenting tasks.md parsing, query-catalog.py commands, workflow order, multi-domain verification
- `judo-change-backpropagator.md.hbs`: Update fix task format to include blueprint re-read instruction; document Blueprint column parsing
- `judo-summarizer.md.hbs`: No agent changes needed (script handles everything)
- `verifier_guard.py.hbs`: Add query-catalog.py whitelist for `get <id> --layer <domain>` (all three domains)
- `generate_summary.py.hbs`: Add blueprint ID extraction from tasks.md YAML; add domain parsing from verification.md Blueprint column; add frontmatter and body section generation

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py whitelisting
- How verification.md table columns are ordered (Requirement | Scenario | Blueprint | Status | Evidence)
- Error handling when verification.md doesn't exist or has no Blueprint column (fall back to IDs-only list)
- How generate_summary.py handles duplicate blueprint IDs across tasks (deduplicate)
- Whether generate_summary.py should fall back to catalog query if verification.md is missing

### Deferred Ideas (OUT OF SCOPE)
- Separate blueprint verification pass: Could run blueprint checks as a dedicated verification phase instead of inline with acceptance criteria. Deferred for simplicity.
- Catalog query in summarizer: Could query catalog for blueprint details instead of parsing verification.md. Deferred to keep summarizer simple (no catalog access).
- Blueprint-specific gap section: Could add separate "Blueprint Gaps" section in verification.md. Deferred — Blueprint column in table is sufficient signal.
- Blueprint usage analytics: Could track how often each blueprint is used across all changes. Deferred to future reporting features.
</user_constraints>

---

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| VER-01 | Verifier can query detection queries from blueprints (model.md detection section) | verifier_guard.py needs `query-catalog.py get <id> --layer model` whitelist; judo-verifier.md.hbs needs Blueprint Verification workflow section |
| VER-02 | Verifier can query implementation details per domain to verify correctness against blueprint | verifier_guard.py needs all three layers whitelisted (`--layer model`, `--layer backend`, `--layer frontend`); judo-verifier.md.hbs multi-domain workflow |
| VER-03 | Verifier signals which specific blueprint was not correctly implemented in verification.md | judo-verifier.md.hbs Output Format section needs new Blueprint column in Acceptance Criteria Checks table |
| VER-04 | Backpropagator receives blueprint error signal from verifier and instructs developer to re-read the specific blueprint implementation | judo-change-backpropagator.md.hbs Fix Task Format section needs blueprint-aware variant with query-catalog.py command |
| SUM-01 | Summarizer agent extracts blueprint identifiers referenced in tasks.md and includes a `## Blueprints Used` section in the change summary | generate_summary.py.hbs needs `parse_blueprints_from_tasks()` and `## Blueprints Used` table generation |
| SUM-02 | Summary frontmatter includes `blueprints-used:` list with blueprint IDs and their domains for traceability | generate_summary.py.hbs needs frontmatter YAML block generation with `blueprints-used:` field |
</phase_requirements>

---

## Standard Stack

### Core
| Component | Version | Purpose | Why Standard |
|-----------|---------|---------|--------------|
| Python 3 | system | Guard hooks, summary script | Existing project convention for all hooks/scripts |
| Handlebars `.hbs` | template | Template wrapper for generated files | Project-wide template mechanism |
| `guard_common.py` | existing | Shared guard utilities (`block_response`, `allow_response`, etc.) | All guards import from this module |

### Supporting
| Component | Version | Purpose | When to Use |
|-----------|---------|---------|-------------|
| `query-catalog.py` | from judo-blueprint | CLI for blueprint catalog access | Called via guarded Bash from verifier |
| `parse_task_entries()` in `generate_summary.py` | existing | Line-based YAML parser for tasks.md | Extend to also extract `blueprints:` list field |
| `extract_section()` in `generate_summary.py` | existing | Extract markdown section by heading | Reuse for parsing verification.md Blueprint column |

**Installation:** No new packages required. All components already exist in the project.

---

## Architecture Patterns

### Recommended File Modification Set

Five files require modification, all in `judo-esm-fullstack-project-template-root/src/main/resources/`:

```
.claude/
├── agents/
│   ├── judo-verifier.md.hbs          # Add ## Blueprint Verification section
│   └── judo-change-backpropagator.md.hbs  # Update Fix Task Format
├── hooks/judospec/guards/
│   └── verifier_guard.py.hbs         # Add query-catalog.py get whitelist
└── scripts/
    └── generate_summary.py.hbs       # Add blueprint extraction + output generation
```

`judo-summarizer.md.hbs` requires NO changes (agent just calls the script).

### Pattern 1: Guard Hook Bash Whitelist for query-catalog.py

**What:** Extend `ALLOWED_BASH_PREFIXES` check in `verifier_guard.py` with a dedicated `validate_query_catalog_command()` function that checks for `query-catalog.py get <id> --layer <domain>` patterns.

**When to use:** Same pattern as `blueprint_searcher_guard.py.hbs` and the planned Phase 32 developer guards.

**Key difference from searcher:** Verifier allows `get` (not `list`), and allows all three `--layer` values instead of domain-restricting.

**Key difference from developer agents:** Developer agents are domain-restricted (`--layer model` only for model-designer). Verifier has full access to all three layers.

```python
# Source: established pattern from blueprint_searcher_guard.py.hbs
ALLOWED_CATALOG_LAYERS = ("model", "backend", "frontend")

def validate_query_catalog_command(command: str) -> None:
    """Allow only: python3 .../query-catalog.py --base-dir ... get <id> --layer <domain>

    Blocks:
    - query-catalog.py list (not needed — verifier reads specific IDs from tasks.md)
    - query-catalog.py get without --layer flag
    - query-catalog.py get with invalid layer value
    - Missing --base-dir flag
    """
    if "query-catalog.py" not in command:
        return  # handled by existing whitelist logic

    parts = command.split()

    # Must have 'get' subcommand
    if "get" not in parts:
        block_response(
            "query-catalog.py: only the 'get' subcommand is allowed for judo-verifier. "
            "Verifier queries specific blueprint IDs from tasks.md, not the full list. "
            "Use: python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ get <id> --layer <domain>"
        )

    # Must have --layer flag with valid domain
    if "--layer" not in parts:
        block_response(
            "query-catalog.py get requires --layer <domain> flag for judo-verifier. "
            "Specify: --layer model, --layer backend, or --layer frontend"
        )

    layer_idx = parts.index("--layer")
    if layer_idx + 1 >= len(parts) or parts[layer_idx + 1] not in ALLOWED_CATALOG_LAYERS:
        block_response(
            f"query-catalog.py: --layer must be one of: {', '.join(ALLOWED_CATALOG_LAYERS)}. "
            "Verifier has full cross-domain access for blueprint verification."
        )

    # Must have --base-dir flag (enforces correct cache path)
    if "--base-dir" not in parts:
        block_response(
            "query-catalog.py: --base-dir judospec/.blueprint-cache/ is required. "
            "Always specify the cache directory explicitly."
        )

    allow_response()
```

This function must be called BEFORE the existing `first_word in ALLOWED_BASH_PREFIXES` check, since `python3` is already in `ALLOWED_BASH_PREFIXES` and would allow the command unconditionally.

**CRITICAL INTEGRATION POINT:** In `validate_bash_command()`, add a check for `query-catalog.py` in the command before the existing whitelist logic:

```python
def validate_bash_command(command: str) -> None:
    ...
    # Enforce build-once protocol (must log, no -i without approval)
    validate_build_command(command)

    # NEW: catalog access control (before generic whitelist)
    if "query-catalog.py" in command:
        validate_query_catalog_command(command)

    # Split on pipe and check first command segment
    ...
```

### Pattern 2: verification.md Table with Blueprint Column

**What:** Add `Blueprint` column to the Acceptance Criteria Checks table in `judo-verifier.md.hbs` Output Format section.

**Current table format:**
```
| Requirement | Scenario | Status | Evidence |
```

**New table format (locked decision):**
```
| Requirement | Scenario | Blueprint | Status | Evidence |
```

**Column content:**
- Blueprint column for blueprint-linked checks: `"entity-address-containment (model,backend)"`
- Blueprint column for non-blueprint checks: `"N/A"`

The format `"ID (domain1,domain2)"` is designed for programmatic parsing by the backpropagator. The domains in parentheses come from which layers the verifier actually queried (the layers that exist for this blueprint).

### Pattern 3: Blueprint-Aware Backpropagator Fix Tasks

**What:** The backpropagator reads the Blueprint column from failed rows in verification.md. When Blueprint != "N/A", the fix task subject includes a `query-catalog.py get` re-read instruction.

**Current fix task format:**
```yaml
- id: T<N>
  subject: "Fix: <description>"
  agent: <appropriate-agent>
  blockedBy: []
  fix_for: "Gap Fix <N>"
```

**New fix task format for blueprint failures (locked decision):**
```yaml
- id: T<N>
  subject: "Fix: <description>. Re-read via: query-catalog.py get <id> --layer <domain>"
  agent: <appropriate-agent>
  blockedBy: []
  fix_for: "Gap Fix <N>"
```

The `<id>` and `<domain>` come from parsing the Blueprint column value `"entity-address-containment (model,backend)"`.
- `<id>` = `entity-address-containment`
- `<domain>` = the specific domain that failed (not all domains, just the failed one)

### Pattern 4: generate_summary.py Blueprint Extraction

**What:** Two new functions added to `generate_summary.py.hbs` that extract blueprint data from existing artifacts.

```python
# Source: existing parse_task_entries() pattern in generate_summary.py.hbs

def parse_blueprints_from_tasks(tasks_path: Path) -> List[str]:
    """Extract blueprint IDs from tasks.md blueprints: field.

    Parses line-by-line looking for 'blueprints:' key under each task entry.
    Handles YAML list format: blueprints: [id1, id2] or multi-line.
    Returns deduplicated list of blueprint IDs.
    """
    if not tasks_path.exists():
        return []

    try:
        content = tasks_path.read_text(encoding="utf-8")
    except OSError:
        return []

    yaml_text = extract_yaml_from_markdown(content)

    blueprint_ids: List[str] = []
    in_blueprints = False

    for line in yaml_text.splitlines():
        stripped = line.strip()

        # Start of new task resets blueprint parsing state
        if stripped.startswith("- id:"):
            in_blueprints = False

        # Detect blueprints: key
        if stripped.startswith("blueprints:"):
            val = stripped.split(":", 1)[1].strip()
            if val.startswith("[") and val.endswith("]"):
                # Inline list: blueprints: [id1, id2]
                inner = val.strip("[]")
                for item in inner.split(","):
                    item = item.strip().strip("\"'")
                    if item and item not in blueprint_ids:
                        blueprint_ids.append(item)
            elif val and val != "[]":
                # Single inline value
                item = val.strip("\"'")
                if item and item not in blueprint_ids:
                    blueprint_ids.append(item)
            else:
                in_blueprints = True  # multi-line list follows
            continue

        # Multi-line list items: - id-value
        if in_blueprints and stripped.startswith("- "):
            item = stripped[2:].strip().strip("\"'")
            if item and item not in blueprint_ids:
                blueprint_ids.append(item)
        elif in_blueprints and not stripped.startswith("-"):
            in_blueprints = False  # end of list

    return blueprint_ids


def parse_blueprint_domains_from_verification(verification_path: Path) -> Dict[str, List[str]]:
    """Extract blueprint IDs and their domains from verification.md Blueprint column.

    Parses the Acceptance Criteria Checks table looking for Blueprint column values
    with format: "id (domain1,domain2)" or just "id".
    Returns dict mapping blueprint ID -> list of domains.
    Falls back to empty dict if verification.md is missing or has no Blueprint column.
    """
    if not verification_path.exists():
        return {}

    try:
        content = verification_path.read_text(encoding="utf-8")
    except OSError:
        return {}

    # Find the Acceptance Criteria Checks table
    table_section = extract_section(content, "Acceptance Criteria Checks")
    if not table_section:
        return {}

    blueprint_domains: Dict[str, List[str]] = {}

    # Detect if table has Blueprint column by checking header row
    has_blueprint_col = "Blueprint" in table_section.split("\n")[0] if table_section else False
    if not has_blueprint_col:
        return {}

    # Find Blueprint column index in header
    for line in table_section.splitlines():
        if not line.strip().startswith("|"):
            continue
        if "---" in line:
            continue

        cells = [c.strip() for c in line.split("|") if c.strip()]
        if "Blueprint" in cells:
            # This is the header row — find Blueprint column index
            bp_col_idx = cells.index("Blueprint")
            continue

        # Data rows
        if len(cells) > bp_col_idx:
            bp_value = cells[bp_col_idx].strip()
            if bp_value and bp_value != "N/A":
                # Parse "id (domain1,domain2)" format
                match = re.match(r"^([\w\-]+)\s*\(([^)]+)\)$", bp_value)
                if match:
                    bp_id = match.group(1)
                    domains = [d.strip() for d in match.group(2).split(",")]
                    if bp_id not in blueprint_domains:
                        blueprint_domains[bp_id] = domains
                    else:
                        # Merge domains (same blueprint across multiple rows)
                        for d in domains:
                            if d not in blueprint_domains[bp_id]:
                                blueprint_domains[bp_id].append(d)
                else:
                    # Plain ID without domains
                    bp_id = bp_value.strip()
                    if bp_id and bp_id not in blueprint_domains:
                        blueprint_domains[bp_id] = []

    return blueprint_domains
```

**Integration in `generate_summary()`:** After parsing tasks, parse blueprints, then generate summary output with frontmatter and `## Blueprints Used` section.

**Output structure decision (Claude's discretion):** The summary file needs frontmatter for `blueprints-used:`. The current `generate_summary.py` does NOT produce frontmatter — the summary starts directly with `# Change Summary: {change_id}`. Adding frontmatter requires prepending the YAML block before the title.

```python
# Frontmatter format (SUM-02)
frontmatter_lines = ["---"]
if blueprint_ids:
    frontmatter_lines.append("blueprints-used:")
    for bp_id in blueprint_ids:
        domains = blueprint_domains.get(bp_id, [])
        domain_str = ", ".join(domains) if domains else ""
        frontmatter_lines.append(f"  {bp_id}: [{domain_str}]")
else:
    frontmatter_lines.append("blueprints-used: []")
frontmatter_lines.append("---")
frontmatter = "\n".join(frontmatter_lines)

# Blueprints Used section (SUM-01)
if blueprint_ids:
    bp_rows = []
    for bp_id in blueprint_ids:
        domains = blueprint_domains.get(bp_id, [])
        domain_str = ", ".join(domains) if domains else "_unknown_"
        bp_rows.append(f"| {bp_id} | {domain_str} |")
    blueprints_section = (
        "## Blueprints Used\n\n"
        "| Blueprint ID | Domains |\n"
        "|--------------|--------|\n"
        + "\n".join(bp_rows)
    )
else:
    blueprints_section = "## Blueprints Used\n\n_No blueprints referenced in this change._"
```

### Anti-Patterns to Avoid

- **Don't check for `list` subcommand and block it** (leave that to existing behavior — currently `python3` in `ALLOWED_BASH_PREFIXES` would allow any `python3` call; the new `validate_query_catalog_command()` only fires when `query-catalog.py` is in the command).
- **Don't modify `fullstack-project.yaml`**: No new templates, only existing file modifications.
- **Don't add Bash tool to judo-summarizer**: Summarizer already has Bash in its tools list. The script call `python3 .claude/scripts/generate_summary.py` is already whitelisted by `summarizer_guard.py`.
- **Don't change the backpropagator guard**: The backpropagator only reads/writes files; it doesn't need Bash access for blueprint operations (it just formats text into tasks.md).
- **Don't break existing verification.md format for non-blueprint checks**: N/A in Blueprint column is the graceful fallback for all existing checks.

---

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| YAML parsing for blueprints: field | Custom YAML library import | Extend existing line-based parser in generate_summary.py | Project convention: line-based parser avoids yaml dependency; `parse_task_entries()` already handles all other fields this way |
| Markdown table parsing | Custom regex parser | Extend `extract_section()` + line-by-line cell splitting on `|` | `extract_section()` already handles heading-to-heading extraction; table parsing is simple split |
| Guard hook deny response | Custom exit/print | `block_response()` from `guard_common.py` | All guards use this for consistent XML denial format |
| Guard hook allow response | `sys.exit(0)` inline | `allow_response()` from `guard_common.py` | Consistent with all other guards |
| Blueprint ID deduplication | Set-based tracking | Simple `if item not in blueprint_ids` list check | Tasks.md typically has < 20 tasks; performance is irrelevant; preserves insertion order |

**Key insight:** This phase extends existing infrastructure rather than building new infrastructure. Every pattern has a clear precedent in the codebase.

---

## Common Pitfalls

### Pitfall 1: Python3 Already in ALLOWED_BASH_PREFIXES Bypasses query-catalog.py Check
**What goes wrong:** `python3` is already in `ALLOWED_BASH_PREFIXES` in `verifier_guard.py`. If the `validate_query_catalog_command()` check is not run BEFORE the existing whitelist logic, any `python3 ... query-catalog.py` call will be allowed unconditionally, bypassing layer restrictions.
**Why it happens:** The whitelist check at the end of `validate_bash_command()` exits with `allow_response()` for any command starting with `python3`.
**How to avoid:** Call `validate_query_catalog_command()` (or the `if "query-catalog.py" in command:` check) BEFORE the existing `first_word in ALLOWED_BASH_PREFIXES` check in `validate_bash_command()`.
**Warning signs:** Guard allows `python3 ... query-catalog.py list` or `python3 ... query-catalog.py get id` (without `--layer`) on verifier.

### Pitfall 2: Blueprint Column Index Calculation Fails on Header Parsing
**What goes wrong:** The Blueprint column parser in `parse_blueprint_domains_from_verification()` tries to use `bp_col_idx` before it's defined (if the header row with "Blueprint" hasn't been encountered yet when processing data rows).
**Why it happens:** Line-by-line parsing without two-pass structure; header row detection and data row processing interleaved.
**How to avoid:** Parse all header rows first to determine column indices, then parse data rows. Or use a flag + conditional in the loop.
**Warning signs:** `NameError: name 'bp_col_idx' is not defined` during summary generation.

### Pitfall 3: Frontmatter Breaks Summary Reading
**What goes wrong:** The summary generated by `generate_summary.py` currently starts with `# Change Summary:`. If frontmatter (`---`) is prepended naively, some markdown readers or existing parsers that check the first line for the title will fail.
**Why it happens:** No existing frontmatter in the current output format. The `parse_verification()` function in the same file and the summarizer_validator might not expect frontmatter.
**How to avoid:** Frontmatter must be the first content before the `#` title. Compose output as `f"{frontmatter}\n\n{summary_body}"` where `summary_body` starts with `# Change Summary: {change_id}`. The summarizer_validator checks for `<agent_result>` XML, not summary content — no validator change needed.
**Warning signs:** Summary file starts with `---\n\nblueprints-used:` but the title `# Change Summary:` appears after the frontmatter without a blank line.

### Pitfall 4: Backpropagator Blueprint Column Parsing — Header Row Detection
**What goes wrong:** The backpropagator agent (not a script) must parse the Blueprint column value from verification.md to construct the `query-catalog.py get <id> --layer <domain>` command. If the agent instruction doesn't specify the column format clearly, the agent may misparse `"entity-address-containment (model,backend)"` as a plain string.
**Why it happens:** Agent instruction in the agent `.md.hbs` file must be precise about the parsing format.
**How to avoid:** The `judo-change-backpropagator.md.hbs` update must include explicit format documentation: "Blueprint column format: `ID (domain1,domain2)`. Extract the ID before the first `(`, and use the failed domain in the fix task's `--layer` flag."
**Warning signs:** Fix tasks contain incorrect blueprint IDs or incorrect layer values in the re-read instruction.

### Pitfall 5: Duplicate Blueprint IDs Across Tasks
**What goes wrong:** If multiple tasks reference the same blueprint ID, `parse_blueprints_from_tasks()` may emit duplicates in the output. The `## Blueprints Used` table would show duplicate rows.
**Why it happens:** Each task has its own `blueprints:` list; same ID can appear in T1 and T2.
**How to avoid:** Use a seen-set or `if item not in blueprint_ids` check during extraction to deduplicate. The locked decision explicitly says "deduplicate."
**Warning signs:** Same blueprint ID appears twice in the `## Blueprints Used` table.

### Pitfall 6: Missing `blueprints:` Field in Existing Tasks
**What goes wrong:** Tasks created before Phase 31 (proposal-writer enhancement) will not have a `blueprints:` field. The parser must handle this gracefully — not all tasks will have the field.
**Why it happens:** The `blueprints:` field is only added by the proposal-writer after Phase 31 is implemented. Phase 33 depends on Phase 31 being done first.
**How to avoid:** Parser skips tasks without `blueprints:` field silently. If no blueprints found in any task, `parse_blueprints_from_tasks()` returns empty list, `## Blueprints Used` section shows "No blueprints referenced."
**Warning signs:** None — this is expected behavior. The summary just shows no blueprints.

---

## Code Examples

Verified patterns from existing codebase:

### Guard Hook Bash Validation Structure (from verifier_guard.py.hbs)
```python
# Source: verifier_guard.py.hbs existing validate_bash_command()
def validate_bash_command(command: str) -> None:
    """Validate a Bash command against the verifier whitelist."""
    if not command:
        block_response(f"Empty Bash command not allowed. {GUIDANCE}")

    # Reject shell metacharacters
    reject_shell_metacharacters(command, AGENT_NAME)

    # Block Bash commands that read .model file content
    check_bash_model_access(command)

    # Enforce build-once protocol
    validate_build_command(command)

    # NEW in Phase 33: catalog access control (before generic python3 whitelist)
    if "query-catalog.py" in command:
        validate_query_catalog_command(command)

    # Split on pipe and check first command segment
    pipe_segments = command.split("|")
    first_segment = pipe_segments[0].strip()
    first_word = first_segment.split()[0] if first_segment else ""
    first_word = first_word.rsplit("/", 1)[-1]

    # Allow judo-cli.jar commands
    if first_word == "java" and ALLOWED_CLI_JAR in first_segment:
        allow_response()

    # Allow ./judo.sh commands
    if any(first_segment.startswith(prefix) for prefix in ALLOWED_SCRIPT_PREFIXES):
        allow_response()

    # Standard whitelist check
    if first_word in ALLOWED_BASH_PREFIXES:
        allow_response()

    block_response(...)
```

### tasks.md YAML Format with blueprints: Field (Phase 31 output format)
```yaml
tasks:
  - id: T1
    subject: "Add Customer entity with address"
    agent: judo-model-designer
    description: "Create Customer entity with name, email attributes and contained address"
    blueprints: [entity-address-containment, status-enum-pattern]
    blockedBy: []
  - id: T2
    subject: "Add Customer interceptor"
    agent: judo-backend-developer
    description: "Add beforeCreate interceptor for Customer"
    blueprints: []
    blockedBy: [T1]
```

Note: The `blueprints:` field is a YAML list. Can be inline `[id1, id2]`, empty `[]`, or multi-line. The `parse_task_entries()` function in `generate_summary.py` and `parse_tasks.py` currently does NOT parse this field — Phase 33 extends `parse_task_entries()` (or adds a separate function) to extract it.

### verification.md Table with Blueprint Column (new format)
```markdown
## Acceptance Criteria Checks

| Requirement | Scenario | Blueprint | Status | Evidence |
|-------------|----------|-----------|--------|----------|
| Customer entity with address | Customer has contained Address | entity-address-containment (model,backend) | PASS | GraphQL query returned Customer with address relation |
| Customer interceptor active | beforeCreate fires | N/A | PASS | Bundle list shows CustomerInterceptor active |
| Address required fields | Address has street, city | entity-address-containment (model) | FAIL | DataMember query: city attribute missing |
```

### Backpropagator Fix Task with Blueprint Re-read
```yaml
- id: T5
  subject: "Fix: Address entity missing 'city' attribute. Re-read via: python3 judospec/.blueprint-cache/query-catalog.py --base-dir judospec/.blueprint-cache/ get entity-address-containment --layer model"
  agent: judo-model-designer
  blockedBy: []
  fix_for: "Gap Fix 1"
```

### generate_summary.py Output Structure with Frontmatter
```markdown
---
blueprints-used:
  entity-address-containment: [model, backend]
  status-enum-pattern: [model]
---

# Change Summary: customer-feature

**Date:** 2026-03-10
**Status:** verified

## What Changed

...

## Blueprints Used

| Blueprint ID | Domains |
|--------------|---------|
| entity-address-containment | model, backend |
| status-enum-pattern | model |

## Tasks Completed

...
```

---

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Verifier has no catalog access | Verifier queries all 3 layers via guarded Bash | Phase 33 | Blueprint-aware verification |
| verification.md has 4 columns | verification.md has 5 columns (with Blueprint) | Phase 33 | Backpropagator can distinguish blueprint vs non-blueprint failures |
| Fix tasks have generic subject | Fix tasks include `query-catalog.py get` re-read command | Phase 33 | Developer agents know exactly what to re-read after a blueprint failure |
| Summary has no frontmatter | Summary has frontmatter with `blueprints-used:` | Phase 33 | Machine-readable traceability of which blueprints were used |
| Summary has no blueprint section | Summary has `## Blueprints Used` table | Phase 33 | Human-readable blueprint audit trail |

**Deprecated/outdated:**
- Old 4-column verification.md format (`| Requirement | Scenario | Status | Evidence |`): Will have 5-column format after Phase 33. New format is backward-compatible for non-blueprint checks (Blueprint column = "N/A").

---

## Open Questions

1. **Phase 32 dependency — blueprints: field in tasks.md**
   - What we know: Phase 33 verifier reads `blueprints:` field from tasks.md. This field is wired by Phase 31 (proposal-writer) and Phase 32 (developer agent workflow). As of research date, Phases 31 and 32 have not been implemented yet.
   - What's unclear: Phase 33 is being planned before Phases 31/32 are implemented. Will the verifier blueprint check be a no-op until those phases are done?
   - Recommendation: Implement Phase 33 defensively — if `blueprints:` field is absent from a task, verifier skips blueprint verification for that task silently. Blueprint column shows "N/A" for tasks without blueprints. This makes Phase 33 safe to deploy before Phases 31/32 are complete.

2. **Verification.md column count change — backward compatibility with orchestrator parsing**
   - What we know: The orchestrator (`judospec` command logic) dispatches the verifier and backpropagator. The backpropagator reads verification.md. Other parts of the system (summarizer_validator.py, verifier_validator.py) check `<agent_result>` XML, not the table format.
   - What's unclear: Does any existing script parse the verification.md table directly and rely on column count/order?
   - Recommendation: Grep existing scripts for verification.md table parsing before implementing. If no scripts parse it (only agents read it), the column change is safe.

3. **generate_summary.py frontmatter — summarizer_guard.py write path check**
   - What we know: The summarizer_guard.py allows writes to `judospec/summaries/` paths. The summary content format is not checked by the guard.
   - What's unclear: Does `summarizer_validator.py` check the summary content format beyond `<agent_result>` XML?
   - Recommendation: Check summarizer_validator.py before implementing. The validator likely only checks the XML output, not the written file content — frontmatter addition should be safe.

---

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven (mvn clean test) |
| Config file | pom.xml in each module |
| Quick run command | `mvn clean test -pl judo-esm-fullstack-project-template-common` |
| Full suite command | `mvn clean install` |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| VER-01 | verifier_guard.py allows `get --layer model` | manual-only | N/A — guard hook behavior requires Claude Code hook execution environment | N/A |
| VER-02 | verifier_guard.py allows all three `--layer` values | manual-only | N/A — same reason | N/A |
| VER-03 | verification.md written with Blueprint column | manual-only | N/A — requires agent execution | N/A |
| VER-04 | fix tasks contain query-catalog.py re-read command | manual-only | N/A — requires agent execution | N/A |
| SUM-01 | generate_summary.py outputs `## Blueprints Used` table | unit | Could be tested by calling `generate_summary.py` with fixture tasks.md | ❌ Wave 0 if desired |
| SUM-02 | generate_summary.py outputs `blueprints-used:` frontmatter | unit | Same fixture test as SUM-01 | ❌ Wave 0 if desired |

**Note on manual-only tests:** Guard hook behavior (VER-01, VER-02) and agent output format (VER-03, VER-04) require actual Claude Code execution with hook infrastructure. They cannot be unit-tested in isolation without mocking the entire hook dispatch mechanism. These are verified via end-to-end testing in a generated consumer project.

**Note on SUM-01/SUM-02:** `generate_summary.py` is a plain Python script that can be unit-tested with fixture files. However, the project has no existing unit test infrastructure for these scripts — all testing has been manual/end-to-end so far. Creating a test infrastructure would be disproportionate for this phase.

### Sampling Rate
- **Per task commit:** `mvn clean test -pl judo-esm-fullstack-project-template-common` (template compilation check)
- **Per wave merge:** `mvn clean install` (full build)
- **Phase gate:** Full suite green + manual verification in generated project before `/gsd:verify-work`

### Wave 0 Gaps
None — existing Maven build infrastructure covers template compilation. No new test files needed. Behavioral validation is manual (agent execution in generated project).

---

## Sources

### Primary (HIGH confidence)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/verifier_guard.py.hbs` — current verifier guard structure, ALLOWED_BASH_PREFIXES, validate_bash_command() pattern
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs` — query-catalog.py guard pattern (list-only enforcement)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/guard_common.py.hbs` — block_response(), allow_response(), reject_shell_metacharacters()
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` — current verifier output format, tool list, hook configuration
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-change-backpropagator.md.hbs` — current fix task format, operating modes, guard constraints
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-summarizer.md.hbs` — summarizer workflow (script delegation pattern)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/generate_summary.py.hbs` — full script structure, existing parse functions, output format
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs` — line-based YAML parser pattern, extract_yaml_from_markdown(), parse_blocked_by()
- `.planning/phases/33-verifier-backpropagator-summary/33-CONTEXT.md` — locked decisions for all requirements
- `.planning/phases/32-developer-agent-enhancement/32-CONTEXT.md` — Phase 32 guard pattern for query-catalog.py (reference for verifier guard extension)

### Secondary (MEDIUM confidence)
- `.planning/REQUIREMENTS.md` — VER-01 through SUM-02 requirement definitions
- `.planning/STATE.md` — v2.0 layered access model decision

---

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all components exist and have been read directly
- Architecture: HIGH — five concrete file modifications with specific code patterns from actual existing files
- Pitfalls: HIGH — identified from actual code inspection (python3 whitelist bypass is a real structural issue in current verifier_guard.py)

**Research date:** 2026-03-10
**Valid until:** 2026-04-10 (stable domain — template files don't change between sessions)
