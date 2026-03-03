# Phase 24: CLI Autodetect & Config Streamlining - Research

**Researched:** 2026-03-03
**Domain:** Python guard hooks, command orchestration markdown (`.md.hbs` templates)
**Confidence:** HIGH

## Summary

Phase 24 is two independent fixes within existing infrastructure. No new libraries, dependencies, or architectural patterns are introduced. Both changes are purely edits to `.hbs` template files that generate Python scripts and orchestrator markdown.

The CLI autodetect change adds an `os.path.exists()` check inside an already-identified branch in `model_designer_guard.py.hbs` and adds a shared utility function to `guard_common.py.hbs`. The implementation pattern is already present verbatim in `verifier_guard.py.hbs` (lines 82-84: `os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())` + `os.path.join(project_dir, ...)` + `os.path.exists(...)`).

The config streamlining change rewrites `config.md.hbs` from a 6-step loop (5+ AskUserQuestion calls) to a 2-step flow (exactly 2 AskUserQuestion calls). The AskUserQuestion tool already supports `multiSelect: true` (confirmed in `discuss.md.hbs`) and multiple questions in one call (the `questions: [...]` array in existing usage). No behavioral change to the underlying scripts (`update_settings.py.hbs`, `resolve_tier.py.hbs`) is needed.

**Primary recommendation:** Implement as two independent, sequential tasks — guard hook first (pure Python, no side effects), config command second (markdown-only rewrite). No new dependencies, no new scripts, no new files.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Jar detection mechanism:**
- Guard-level enforcement in `model_designer_guard.py.hbs` — not agent instructions
- Check triggers only on Bash commands containing `judo-cli.jar` — other model-designer commands (ls, cat, grep) pass through untouched
- Existence check only (`os.path.exists()`) — no size, staleness, or version validation
- Hard block on missing jar: exit code 2 with structured `block_response()` guidance message

**Jar path resolution:**
- Resolve path using `os.environ.get('CLAUDE_PROJECT_DIR')` + `/application/model/target/judo-cli.jar`
- Fallback: if `CLAUDE_PROJECT_DIR` is not set, use `os.getcwd()` as project root
- Shared utility: add `check_cli_jar_exists()` function to `guard_common.py.hbs` for reuse

**Recovery message content:**
- Primary emphasis: User must run Claude Code from the project root directory
- Secondary: Run `./judo.sh generate-root` with a fullstack version that includes the judo CLI
- Message should include both points, focusing more on the "run from project root" aspect

**Config command flow (2-call maximum):**
- Call 1: Multi-select from settings to change: [Model profile, max_concurrent, auto_commit]
  - Each option shows current value inline in description
  - Model tiers grouped as "Model profile" (not 3 separate tier options)
- Call 2: One question per selected setting (max 3 questions in one AskUserQuestion call)
  - Profile offers 3 presets: quality (opus/sonnet/sonnet), balanced (sonnet/sonnet/haiku), budget (sonnet/haiku/haiku)
  - Preset descriptions show full tier mapping: "quality — reasoning: opus, implementation: sonnet, utility: sonnet"
  - max_concurrent offers concrete values: 1, 3, 5, 10
  - auto_commit offers: true, false
  - "Other" (built-in) handles custom input — no separate custom option needed
- No loop: After applying changes, show updated dashboard and stop. User re-runs `/judospec:config` for more changes

**Config dashboard display:**
- Show dashboard before changes (current state) and after changes (updated state)
- Updated dashboard highlights changed values with arrow: `sonnet → opus`
- Unchanged values shown normally — clear visual diff

**Custom tier handling:**
- When user picks "Other" for model profile, command parses free text input (e.g., "opus/haiku/haiku" or "reasoning: opus, rest: haiku")
- No additional AskUserQuestion call needed — stays within 2-call budget

### Claude's Discretion

- Exact wording of the jar-missing block message (must include both "run from project root" and "./judo.sh generate-root")
- Dashboard table formatting (markdown table vs other layout)
- How free-text tier input is parsed (regex, split, or natural language interpretation)
- Whether to show a "no changes needed" message if user selects nothing in Call 1

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within phase scope
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| CLI-01 | judo-model-designer detects missing `judo_cli.jar` at `application/model/target/judo-cli.jar` before attempting CLI commands | `model_designer_guard.py.hbs` line 47 already has the `ALLOWED_CLI_JAR in stripped` branch; insert `check_cli_jar_exists()` call there before `allow_response()`. Pattern confirmed in `verifier_guard.py.hbs` lines 82-84. |
| CLI-02 | When jar is missing, model-designer presents clear instructions to user | `block_response()` in `guard_common.py.hbs` writes XML denial to stderr with `<delegate_to>user</delegate_to>` — this is exactly the right mechanism. Message content is Claude's discretion. |
| CONF-01 | Config command uses maximum 2 AskUserQuestion calls per session | Confirmed: current `config.md.hbs` loops (Step 6 returns to Step 1). New design: Step 3 = multiSelect Call 1, Step 4 = multi-question Call 2. `AskUserQuestion` supports `multiSelect: true` (confirmed in `discuss.md.hbs`) and multiple questions per call (confirmed by `questions: [...]` array pattern). |
| CONF-02 | Config settings presented as concrete options, not free-text input | Confirmed: AskUserQuestion `options: [...]` array with `label` + `description` is the existing pattern in `config.md.hbs` Steps 4-5, and in `discuss.md.hbs`. The new Call 2 uses this same pattern for all settings. |
</phase_requirements>

## Standard Stack

### Core

| Component | Version/Pattern | Purpose | Why Standard |
|-----------|----------------|---------|--------------|
| `os.path.exists()` | Python stdlib | File existence check for jar detection | Already used in `verifier_guard.py.hbs` for approval flag; exact pattern to replicate |
| `os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd())` | Python stdlib | Project root resolution | Established pattern across ALL Python scripts in the project (update_settings.py, resolve_tier.py, verifier_guard.py) |
| `block_response(reason)` | `guard_common.py.hbs` | Issue CLI denial with structured XML + exit 2 | Universal in all 17+ guard hooks |
| `allow_response()` | `guard_common.py.hbs` | Exit 0 to permit tool call | Universal in all guard hooks |
| AskUserQuestion `options` + `multiSelect` | Claude Code tool | Present concrete choices to user | Established in discuss.md.hbs and config.md.hbs |
| Multi-question `questions: [...]` array | AskUserQuestion | Multiple questions in one call | Established pattern in apply.md.hbs and discuss.md.hbs |

### Supporting

No new supporting libraries. All changes are within existing Python stdlib and existing tool APIs.

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Guard-level jar check | Agent instruction-level check | Guard is authoritative and cannot be bypassed; instruction-level can be ignored |
| Shared `check_cli_jar_exists()` in guard_common | Inline check in model_designer_guard only | Shared utility enables future reuse by other guards (e.g., model-cli-readonly guard) |

## Architecture Patterns

### Pattern 1: Guard Hook — Conditional Block Before Allow

**What:** Inside an existing guard branch (`if ALLOWED_CLI_JAR in stripped: allow_response()`), insert a pre-check that may block before allowing.

**Current code (model_designer_guard.py.hbs, line 47):**
```python
# Always allow judo-cli.jar commands (the sanctioned model access method)
if ALLOWED_CLI_JAR in stripped:
    allow_response()
```

**After change:**
```python
# Always allow judo-cli.jar commands (the sanctioned model access method)
if ALLOWED_CLI_JAR in stripped:
    check_cli_jar_exists()  # blocks with guidance if jar missing
    allow_response()
```

The `check_cli_jar_exists()` function either calls `block_response()` (which calls `sys.exit(2)`, never returns) or returns normally (allowing execution to fall through to `allow_response()`).

**When to use:** Whenever a guard must validate a precondition before permitting an otherwise-sanctioned action.

### Pattern 2: Shared Utility in guard_common.py.hbs

**What:** Add a new top-level function to `guard_common.py.hbs`. The function uses `os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd())` for path resolution and `os.path.exists()` for the check.

**Template for the new function (derived from verifier_guard.py.hbs lines 81-90):**
```python
JAR_RELATIVE_PATH = "application/model/target/judo-cli.jar"

def check_cli_jar_exists() -> None:
    """Block if judo-cli.jar is not found at the expected path.

    Called before allowing judo-cli.jar Bash commands in model-designer.
    Provides user-facing guidance when the jar is missing.
    """
    project_dir = os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())
    jar_path = os.path.join(project_dir, JAR_RELATIVE_PATH)
    if not os.path.exists(jar_path):
        block_response(
            "judo-cli.jar not found. "
            "Run Claude Code from the project root directory. "
            "Then run ./judo.sh generate-root with a fullstack version "
            "that includes the judo CLI to generate the jar."
        )
```

Note: The exact message wording is Claude's discretion — must include both "run from project root" and "./judo.sh generate-root".

**When to use:** When a utility function will be shared by multiple guards.

### Pattern 3: Config Command 2-Call Flow

**What:** Replace the current 6-step loop with a 2-step flow in `config.md.hbs`.

**New structure:**
- Step 1: Load current settings (unchanged — run `resolve_tier.py show` and `update_settings.py --read`)
- Step 2: Display dashboard (unchanged)
- Step 3 (Call 1): Multi-select — "Which settings do you want to change?" with options: Model profile (current: quality), max_concurrent (current: 3), auto_commit (current: true). `multiSelect: true`.
  - If nothing selected: show "no changes made" and stop.
- Step 4 (Call 2): One question per selected setting, all in one `AskUserQuestion` call with `questions: [...]` array. Each question has concrete `options`.
  - If "Model profile" selected: question with options quality/balanced/budget (+ "Other" built-in)
  - If "max_concurrent" selected: question with options 1/3/5/10
  - If "auto_commit" selected: question with options true/false
  - Questions only appear for selected settings. Max 3 questions in one call.
- Step 5: Apply all changes (multiple `update_settings.py` calls + `resolve_tier.py sync` if profile changed)
- Step 6: Display updated dashboard with arrows showing changed values

**Key:** Step 4 uses multiple entries in the `questions: [...]` array — one per selected setting. Confirmed supported by the AskUserQuestion API.

### Pattern 4: Preset-to-Tier Mapping in Config

**What:** The "Model profile" preset maps to three tier settings in a single operation.

**Preset definitions:**
- quality: reasoning=opus, implementation=sonnet, utility=sonnet
- balanced: reasoning=sonnet, implementation=sonnet, utility=haiku
- budget: reasoning=sonnet, implementation=haiku, utility=haiku

**Apply via three sequential `update_settings.py --tier` calls, then one `resolve_tier.py sync`.**

**Custom ("Other") parsing:** When user provides free text, parse with logic like:
- Try `slash_separated`: split on `/` → first=reasoning, second=implementation, third=utility
- Try `key: value` pairs: regex `(reasoning|implementation|utility):\s*(\w+)`
- Fallback: treat entire input as all-three-tiers model

### Anti-Patterns to Avoid

- **Checking jar in validate_bash_command before the `judo-cli.jar` branch:** The check must be INSIDE the `if ALLOWED_CLI_JAR in stripped` branch, not before it. Other commands (ls, cat, grep) must still pass through untouched — only jar invocations trigger the jar existence check.
- **Adding a "Done" option to Call 1 multiSelect:** The user can simply select nothing. The command handles empty selection gracefully. No synthetic "Done" option needed.
- **Looping after changes in config:** The user decision is explicit: no loop. Show updated dashboard, stop. User re-runs `/judospec:config` for more changes.
- **Keeping tier per-tier options in Call 1:** The CONTEXT.md decision is "Model profile" as a grouped option (not 3 separate tier options). Three separate options would require 3 questions for tier changes alone.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| File existence check | Custom stat/size validation | `os.path.exists()` only | Decision locked: existence check only |
| XML denial format | Custom error format | `block_response()` from guard_common | Universal pattern; parsed by orchestrator |
| Path joining | String concatenation | `os.path.join()` | Cross-platform correctness |
| Free-text tier parsing | Complex NLP | Simple regex/split | Claude's discretion; keep it simple |

## Common Pitfalls

### Pitfall 1: Import Missing in model_designer_guard.py.hbs

**What goes wrong:** `check_cli_jar_exists` is added to `guard_common.py.hbs` but not imported in `model_designer_guard.py.hbs`.

**Why it happens:** The import block at the top of the guard file is explicit — new functions must be added manually.

**How to avoid:** Update the import tuple in `model_designer_guard.py.hbs`:
```python
from guard_common import (
    block_response, allow_response, parse_hook_input, validate_required_fields,
    reject_shell_metacharacters, check_cli_jar_exists,  # add check_cli_jar_exists
)
```

**Warning signs:** `NameError: name 'check_cli_jar_exists' is not defined` at guard runtime.

### Pitfall 2: Jar Check Fires for Non-Jar Bash Commands

**What goes wrong:** The existence check is placed outside the `if ALLOWED_CLI_JAR in stripped` branch, causing it to fire for all Bash commands (including `ls`, `find`, etc.).

**Why it happens:** Misreading the guard flow — the allow/block must stay scoped to the jar branch.

**How to avoid:** The check goes INSIDE the `if ALLOWED_CLI_JAR in stripped:` block, before `allow_response()`.

**Warning signs:** Model-designer is blocked from running `ls` or `grep` commands when jar is absent.

### Pitfall 3: Config Call 2 Has Wrong Number of Questions

**What goes wrong:** If no settings are selected in Call 1, Call 2 is still made with an empty `questions: []` array.

**Why it happens:** Forgetting to short-circuit when nothing was selected.

**How to avoid:** After Call 1, if `selected_settings` is empty, display "No changes selected." and stop. Do NOT make Call 2.

**Warning signs:** Empty AskUserQuestion call with no questions.

### Pitfall 4: update_settings.py Called with Preset Name Instead of Tier+Model

**What goes wrong:** Calling `python3 .claude/scripts/update_settings.py --tier reasoning --model quality` (passes preset name as model).

**Why it happens:** Confusing the "Model profile" preset abstraction with the underlying `--tier` interface.

**How to avoid:** Resolve preset → tier/model mapping in the command logic before calling the script. Call `update_settings.py --tier <tier> --model <model>` three times for the three tiers.

**Warning signs:** Invalid model name stored in settings.json (e.g., `"reasoning": "quality"`).

### Pitfall 5: resolve_tier.py sync Not Called After Profile Change

**What goes wrong:** settings.json is updated but agent frontmatter `model:` lines still show old values.

**Why it happens:** Forgetting that `update_settings.py` only updates settings.json, not the agent files.

**How to avoid:** Always call `resolve_tier.py sync` after any tier change. Only needed for profile/tier changes, not for `max_concurrent` or `auto_commit`.

## Code Examples

### Guard Common — New Function (derived from verifier_guard.py.hbs pattern)

```python
# Source: verifier_guard.py.hbs lines 82-84 (approval flag check — same pattern)
# Add to guard_common.py.hbs

JAR_RELATIVE_PATH = "application/model/target/judo-cli.jar"

def check_cli_jar_exists() -> None:
    """Block if judo-cli.jar is not found at the expected path."""
    project_dir = os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())
    jar_path = os.path.join(project_dir, JAR_RELATIVE_PATH)
    if not os.path.exists(jar_path):
        block_response(
            "judo-cli.jar not found at application/model/target/judo-cli.jar. "
            "Run Claude Code from the project root directory first. "
            "Then run ./judo.sh generate-root with a fullstack version "
            "that includes the judo CLI to generate the jar."
        )
```

### Model Designer Guard — Modified Branch

```python
# Source: model_designer_guard.py.hbs line 47 (existing branch)
# Add check_cli_jar_exists to import, insert call inside branch

if ALLOWED_CLI_JAR in stripped:
    check_cli_jar_exists()  # NEW: block with guidance if jar missing
    allow_response()
```

### Config Command — Call 1 (multiSelect)

```json
{
  "questions": [{
    "question": "Which settings do you want to change?",
    "header": "Settings",
    "options": [
      {"label": "Model profile", "description": "Currently: quality (reasoning: opus, implementation: sonnet, utility: sonnet). Change all tiers at once via preset."},
      {"label": "max_concurrent", "description": "Currently: 3. Max parallel agents per dispatch wave."},
      {"label": "auto_commit", "description": "Currently: true. Auto-commit via git-manager after apply/archive."}
    ],
    "multiSelect": true
  }]
}
```

### Config Command — Call 2 (multiple questions, conditional)

```json
{
  "questions": [
    {
      "question": "Model profile",
      "header": "Profile",
      "options": [
        {"label": "quality", "description": "quality — reasoning: opus, implementation: sonnet, utility: sonnet"},
        {"label": "balanced", "description": "balanced — reasoning: sonnet, implementation: sonnet, utility: haiku"},
        {"label": "budget", "description": "budget — reasoning: sonnet, implementation: haiku, utility: haiku"}
      ]
    },
    {
      "question": "max_concurrent",
      "header": "Concurrency",
      "options": [
        {"label": "1", "description": "Serial execution (safest)"},
        {"label": "3", "description": "Default concurrency"},
        {"label": "5", "description": "Higher parallelism"},
        {"label": "10", "description": "Maximum parallelism"}
      ]
    },
    {
      "question": "auto_commit",
      "header": "Auto-commit",
      "options": [
        {"label": "true", "description": "Git-manager commits automatically after each pipeline run"},
        {"label": "false", "description": "Skip commit, user commits manually"}
      ]
    }
  ]
}
```

Note: Only include questions for the settings selected in Call 1. If only `max_concurrent` was selected, Call 2 has exactly one question.

### Config Command — Applying Profile Preset

```bash
# quality preset
python3 .claude/scripts/update_settings.py --tier reasoning --model opus
python3 .claude/scripts/update_settings.py --tier implementation --model sonnet
python3 .claude/scripts/update_settings.py --tier utility --model sonnet
python3 .claude/scripts/resolve_tier.py sync

# balanced preset
python3 .claude/scripts/update_settings.py --tier reasoning --model sonnet
python3 .claude/scripts/update_settings.py --tier implementation --model sonnet
python3 .claude/scripts/update_settings.py --tier utility --model haiku
python3 .claude/scripts/resolve_tier.py sync

# budget preset
python3 .claude/scripts/update_settings.py --tier reasoning --model sonnet
python3 .claude/scripts/update_settings.py --tier implementation --model haiku
python3 .claude/scripts/update_settings.py --tier utility --model haiku
python3 .claude/scripts/resolve_tier.py sync
```

### Config Command — Updated Dashboard with Diff

```
**Current Configuration** → **Updated Configuration**

| Setting            | Before  | After |
|--------------------|---------|-------|
| reasoning tier     | sonnet  | opus  |  ← changed
| implementation tier| sonnet  | sonnet|
| utility tier       | sonnet  | sonnet|
| max_concurrent     | 3       | 3     |
| auto_commit        | true    | true  |
```

Or simpler inline format (Claude's discretion):
```
reasoning: sonnet → opus
implementation: sonnet (unchanged)
utility: sonnet (unchanged)
```

## File Change Map

Exactly 3 files require changes:

| File | Change Type | What Changes |
|------|-------------|--------------|
| `guard_common.py.hbs` | Add function + constant | Add `JAR_RELATIVE_PATH` constant and `check_cli_jar_exists()` function |
| `model_designer_guard.py.hbs` | Import + 1-line insertion | Add `check_cli_jar_exists` to import; call it inside the `ALLOWED_CLI_JAR` branch |
| `config.md.hbs` | Full orchestrator rewrite | Replace Steps 3-6 (loop) with new Steps 3-6 (2-call flow) |

## Open Questions

1. **Multi-question AskUserQuestion response format**
   - What we know: `questions: [...]` array is used in existing commands
   - What's unclear: When multiple questions are asked in one call, does the response come back as an array of answers indexed by position, or as a map by question text? The command logic needs to know how to correlate answers to questions.
   - Recommendation: Review existing multi-question usage in apply.md.hbs or discuss.md.hbs for response parsing patterns. If unclear, treat responses as positionally ordered matching the `questions` array order.

2. **"Other" option behavior in AskUserQuestion**
   - What we know: CONTEXT.md says "'Other' (built-in) handles custom input — no separate custom option needed"
   - What's unclear: Is "Other" literally a built-in Claude Code AskUserQuestion feature, or does it require an explicit option entry with `allowFreeText: true`?
   - Recommendation: In the command instructions, note that if user types custom text (not matching any option label), treat it as free-text tier specification. Do not add an explicit "Other" option — let the user's response handling catch unrecognized answers.

## Validation Architecture

`workflow.nyquist_validation` is not set in `.planning/config.json` (key absent) — treating as false. Skipping this section.

## Sources

### Primary (HIGH confidence)

- Direct code inspection of `guard_common.py.hbs` — confirmed `block_response()`, `allow_response()`, `parse_hook_input()` signatures and behavior
- Direct code inspection of `model_designer_guard.py.hbs` — confirmed insertion point at line 47, existing import block
- Direct code inspection of `verifier_guard.py.hbs` — confirmed `os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())` + `os.path.join` + `os.path.exists` pattern at lines 82-84
- Direct code inspection of `config.md.hbs` — confirmed current 6-step loop structure, existing AskUserQuestion JSON format
- Direct code inspection of `update_settings.py.hbs` — confirmed `--tier <name> --model <model>` and `--set <key> <value>` interfaces unchanged
- Direct code inspection of `resolve_tier.py.hbs` — confirmed AGENT_TIERS mapping and `sync`/`show` commands unchanged
- Direct code inspection of `discuss.md.hbs` — confirmed `multiSelect: true` and `questions: [...]` multi-question array pattern

### Secondary (MEDIUM confidence)

- CONTEXT.md — User decisions from `/gsd:discuss-phase` (authoritative for this phase)

### Tertiary (LOW confidence)

- "Other" built-in behavior in AskUserQuestion (see Open Questions #2)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all patterns directly observed in existing code
- Architecture: HIGH — guard pattern, multi-question pattern, and tier mapping all confirmed in existing files
- Pitfalls: HIGH — derived directly from reading guard code and config command structure
- Open questions: LOW — AskUserQuestion multi-response format and "Other" built-in are unverified

**Research date:** 2026-03-03
**Valid until:** Stable — no external dependencies; valid until any of the 3 source files are refactored
