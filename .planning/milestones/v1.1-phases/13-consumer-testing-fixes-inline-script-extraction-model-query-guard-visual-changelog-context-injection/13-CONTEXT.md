# Phase 13: Consumer Testing Fixes - Context

**Gathered:** 2026-02-17
**Status:** Ready for planning

<domain>
## Phase Boundary

Fix 4 issues found during ~/webshop consumer project testing: (1) extract all inline Python from command templates to scripts/, (2) add guard hooks blocking model file access and judo-cli queries against non-queryable model files, (3) fix visual changelog generation quality and whole_model.py bug, (4) inject verifier results into backpropagator context via apply.md orchestrator.

</domain>

<decisions>
## Implementation Decisions

### Inline Script Extraction
- Extract ALL 9 inline Python scripts from 4 command templates (apply, resume, proposal, config) to scripts/ directory
- **Zero inline Python in commands** — every Python execution must call a pre-written script from scripts/
- Shared scripts: proposal + apply share identical "scan for active change" logic — use a single shared script
- Consolidate: apply's two tasks.md update scripts (task completion + T-FINALIZE) into one `update_task_status.py` with `--change-id` and `--task-id` args
- Consolidate: resume's two registry scripts (list active changes + delete orphan) into one script with subcommands (`--list-active` / `--delete <id>`)
- **Eliminate settings.json reader from apply** — commands and agents must NEVER know about settings. Settings are consumed only by hooks and scripts that inject their behavior. No command/agent needs a Python script that prints settings.json.
- Config command's settings writer also gets extracted to a script (no exemptions)
- Scripts that use the registry import `judospec_registry.py` as a direct Python import (not subprocess)
- All scripts use **argparse** for typed CLI arguments
- **snake_case naming convention** for ALL scripts — also rename existing `add-spec.py` to `add_spec.py`

### Model Query Guard
- **Allowlist approach**: only the base model path `model/<name>.model` is queryable via judo-cli. Everything else blocked.
- No agent should EVER query `-psm.model`, `-esm.model`, `-rdbms.model`, `-liquibase.model`, or any other suffixed model file
- **Two separate guard scripts**:
  1. `guard_model_read.py` — universal .model file protection (Read/Grep/Write/Edit/Bash) using existing `guard_common.py` functions. Single broad matcher: `"Read|Grep|Write|Edit|Bash"`. Applied to ALL agents.
  2. `guard_model_query.py` — judo-cli `-m` path allowlist. Only allows `model/<name>.model` as the `-m` argument. Applied only to agents with `judo-model-cli` skill preloaded.
- **Hooks live in agent/command frontmatter ONLY** — NEVER in settings.json or global config
- Error message for blocked queries: "Blocked: only the base model file is queryable. Use `model/<name>.model`" + explain that derived models (psm, esm, rdbms, etc.) are queried via GraphQL namespaces (`{ psm { ... } }`, `{ esm { ... } }`) on the base model
- **Remove ui.model reference from frontend developer agent** — no agent reads .model files
- **Consolidate existing model guards**: model-designer-guard.py and model-researcher-guard.py refactored to call `guard_model_read.py` first, then add agent-specific checks (Write path restrictions, etc.) on top

### Visual Changelog Fixes
- **whole_model.py bug fix**: Remove `-q` flag from line 171 — tested and confirmed: `-q` suppresses the `[INFO] Mermaid diagram:` marker that the hook relies on for parsing (tested in ~/webshop, fix works)
- **No stderr redirect stripping needed** — testing proved `--mermaid` output goes to stdout, not stderr. `2>/dev/null` doesn't affect mermaid capture.
- **Hook error logging**: Log failures to `judospec/.logs/` (existing log directory) instead of silent exit 0
- **Entry cap**: 100 entries maximum, keep most recent, old entries discarded (not archived)
- **Skip null + empty entries**: strip.py must NOT log entries where JSON data is null OR mermaid diagram is just `%% No elements found` / `%% Error:`
- **Skip errors entirely**: only log entries with successful, useful mermaid diagrams — VISUAL_CHANGELOG is a pure visual reference for users
- **Sanitize mermaid content**: strip.py removes lines starting with `[INFO]`, `[ERROR]`, `[WARN]`, or `{` from mermaid blocks before writing (prevents corrupted mermaid blocks)
- **Consistent format**: error entries are never written (skipped), so no format inconsistency to resolve

### Backpropagator Context Injection
- Fix is in **apply.md orchestrator**, NOT in inject-change-context.py (no script changes)
- When dispatching backpropagator, apply.md adds `@judospec/changes/<change_id>/verification.md` to the Task prompt
- Include simple gap count summary: "Verifier found N gaps - see @verification.md for details"
- **Only dispatch backpropagator when verifier reports gaps** — skip dispatch on clean verification (saves tokens)

### Claude's Discretion
- Exact script file names beyond the conventions discussed (snake_case, argparse, shared where noted)
- Internal structure of extracted scripts (error handling, logging patterns)
- How guard_model_read.py delegates to guard_common.py functions internally
- Mermaid sanitization regex patterns
- Entry rotation implementation in strip.py

</decisions>

<specifics>
## Specific Ideas

- Settings are an invisible layer: "Settings can only be manipulated with predefined scripts/ Python files. They inject their behavior into hooks and Python scripts called by other agents" — commands and agents must never see settings.json
- The base model is `model/<name>.model` and derived models are queried via GraphQL namespaces: `{ esm { ... } }`, `{ psm { ... } }`, `{ asm { ... } }`, `{ rdbms { ... } }`, `{ ui { ... } }`
- VISUAL_CHANGELOG is "mainly for users — it should be clean"
- whole_model.py `-q` flag bug confirmed with live testing in ~/webshop: without `-q` the `[INFO] Mermaid diagram:` marker appears and parsing succeeds
- Only 20% of VISUAL_CHANGELOG entries had useful diagrams — the filtering will eliminate 80% noise

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 13-consumer-testing-fixes-inline-script-extraction-model-query-guard-visual-changelog-context-injection*
*Context gathered: 2026-02-17*
