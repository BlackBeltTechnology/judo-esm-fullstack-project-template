# Phase 26: Research Incrementality - Context

**Gathered:** 2026-03-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Append-only research mode with delta detection and targeted domain selection. When re-researching, the research command computes which source files are new or changed since the last research run, passes the delta file list to researchers so they only analyze new/changed files, and lets the user pick which domains to investigate. If nothing changed, the user is informed with context and offered options (force re-analyze, switch to merge, cancel).

</domain>

<decisions>
## Implementation Decisions

### Delta computation mechanism
- **Source of truth:** Registry.db `files_touched` (tracking apply-time modifications) PLUS `git diff` since last research timestamp to catch manual edits outside the pipeline
- **Baseline for comparison:** Parse `## Files Analyzed` section from each domain's existing research output (e.g., `research/model.md`, `research/backend.md`). This section is added by RSCH-05 and contains the file paths that were analyzed in the previous run
- **Delta script:** New standalone `research_delta.py` in `.claude/scripts/` (not in template_manager.py or registry). Called by the research command orchestrator, returns a JSON delta list per domain
- **Delta output format:** Single flat list of files per domain (new + changed combined, no separate categories). Files that exist now but weren't in last research = included. Files that no longer exist = silently dropped from scope
- **Model domain special case:** Model domain always has a single `model/*.model` file, so delta is binary (changed vs. unchanged), not a count

### Domain selection flow
- **Position in flow:** After mode choice (append/merge/replace), not before
- **Applies to:** Only non-global + append mode. Global mode auto-detects all domains (existing behavior). Replace mode re-does everything. Merge mode uses existing behavior
- **Unified selection:** Domain selection and web topic confirmation (Phase 25) merged into one AskUserQuestion (multiSelect: true). Domain researchers (model/backend/frontend) shown alongside auto-detected web topics in a single prompt
- **Delta as context:** Each domain option shows delta info as informational hint: "Backend (3 new/changed files)", "Model (model file changed)", "Frontend (unchanged)". All domains selectable regardless of delta
- **No pre-filtering:** All detected domains shown. User selects whichever they want. Zero-delta domains selectable without warning
- **Dispatch behavior:** Selected zero-delta domains dispatch without warning. Researcher gets the empty delta list and handles it. No extra confirmation step

### No-delta experience
- **When ALL selected domains have zero delta:** Research command shows a summary with last research date and file counts per domain, then offers three options via AskUserQuestion: "Force re-analyze anyway" / "Switch to merge mode" / "Cancel"
- **Force re-analyze:** Treats it like a fresh append run. Researchers get the full source file list (all files, not just previously-analyzed ones). Most thorough
- **Switch to merge mode:** Seamlessly changes mode to merge and dispatches researchers immediately. They read existing research and integrate findings. No extra prompts, no re-prompt for domain selection
- **Cancel:** Exit research command cleanly
- **Context display:** Show "Model: 1 file analyzed (2026-03-03), Backend: 14 files analyzed (2026-03-03), Frontend: 8 files analyzed (2026-03-03)" — enough context for the user to decide without reading research files

### Files Analyzed section (RSCH-05)
- **Format:** Path + brief purpose per line: `- \`path/to/file.java\` -- Customer entity interceptor`
- **Placement:** Claude's discretion (end of section recommended but not mandated)
- **Scope:** ALL researcher agent templates including web researcher. Domain researchers list source file paths analyzed. Web researcher lists URLs fetched
- **In append mode:** Each timestamped research section gets its own ## Files Analyzed list, recording what was analyzed in that specific run
- **Validation:** Warn-only (fail-open). Researcher validator checks for ## Files Analyzed and warns if missing, but doesn't block. Consistent with existing validator behavior
- **Parseable format:** File paths enclosed in backticks enable regex extraction by delta script: `` `path/to/file` ``

### Claude's Discretion
- Exact placement of ## Files Analyzed section within researcher output (top vs. bottom)
- Exact regex pattern for extracting file paths from ## Files Analyzed
- Git diff strategy: how to determine the "last research timestamp" for comparison (git log, file mtime, or research section timestamp)
- How research_delta.py structures its JSON output (keys, nesting)
- How web topic auto-detection results integrate into the unified domain selection prompt formatting

</decisions>

<specifics>
## Specific Ideas

- Model domain always has exactly one file (`model/*.model`), so delta display should say "Model (model file changed)" or "Model (unchanged)" — not "Model (1 file changed)"
- The delta is input to the researcher, not a gatekeeper for domain selection. The user sees delta counts as informational context when picking domains, but all domains remain selectable
- Web topics (Phase 25) and domain researchers appear in one unified AskUserQuestion prompt — no separate web topic confirmation step. This merges Phase 25's topic confirmation into the domain selection step
- `research_delta.py` should be a template (.hbs) like all other scripts, registered in fullstack-project.yaml with the same conditionExpression pattern

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `judospec_registry.py.hbs`: `files_touched` column already tracks modified file paths per change (JSON array). `update_files_touched()` appends deduplicated paths. Query with `SELECT files_touched FROM changes WHERE change_id = ?`
- `template_manager.py.hbs`: `slugify()` function (line 201), MANIFEST pattern, probe/scaffold modes. Phase 25 extends this for web research — Phase 26 uses the same MANIFEST entries
- `researcher_validator.py.hbs`: VALIDATORS dict maps file path patterns to required sections — add `## Files Analyzed` to each domain validator's required list (warn-only)
- `guard_common.py.hbs`: Shared utilities for any new guard/script integration

### Established Patterns
- Research command dispatches via Task tool in parallel, parses `<agent_result>` XML inline, tracks completion by domain
- Research mode flow: Step 3 (probe for existing) -> Step 4 (scaffold based on mode) -> Step 5 (detect content) -> Step 7 (dispatch researchers)
- Append mode: `--mode append` flag to template_manager creates timestamped sections separated by `---` delimiters
- Zero inline Python convention: all scripts in `.claude/scripts/`, called via Bash

### Integration Points
- `research.md.hbs` Step 3: After mode choice, insert domain selection step (AskUserQuestion multiSelect with delta context)
- `research.md.hbs` Step 7: Pass delta file list to researcher Task prompts (new addition to researcher prompt template)
- `researcher_validator.py.hbs`: Add `## Files Analyzed` to each domain's required sections list
- All 3 domain researcher agent templates: Add instructions to include `## Files Analyzed` section
- `judo-web-researcher.md.hbs` (Phase 25): Add `## Files Analyzed` section for URLs fetched
- `research_delta.py.hbs` (NEW): Standalone script in `.claude/scripts/`, registered in fullstack-project.yaml

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 26-research-incrementality*
*Context gathered: 2026-03-03*
