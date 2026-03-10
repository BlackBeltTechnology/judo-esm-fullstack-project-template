# Phase 33: Verifier, Backpropagator & Summary - Context

**Gathered:** 2026-03-10
**Status:** Ready for planning

<domain>
## Phase Boundary

Verifier can check implementations against blueprint detection queries and implementation content, signals specific blueprint failures for backpropagation, and the summarizer tracks which blueprints were used in each change.
</domain>

<decisions>
## Implementation Decisions

### Verifier Blueprint Access (VER-01, VER-02)
- **Full catalog access:** Verifier queries model.md (detection queries) and all domain layers (model, backend, frontend) via guarded Bash
- **Guard whitelist:** `query-catalog.py get <id> --layer <domain>` allowed for all three domains (unlike developer agents which are domain-restricted)
- **Follows Phase 32 pattern:** Guarded Bash access to query-catalog.py, same whitelist structure as developer agents
- **No `list` access:** Verifier doesn't search catalog — only queries specific blueprint IDs extracted from tasks.md

### Verifier Blueprint Discovery
- **Reads tasks.md:** Verifier parses the `blueprints:` field from each task entry (same YAML parsing pattern as Phase 32 developers)
- **Extracts blueprint IDs:** For each task with a `blueprints:` list, verifier extracts the blueprint IDs
- **Sequential verification:** For each blueprint, query all layers via `get <id> --layer <domain>`, then verify detection queries and implementation

### Verifier Workflow
- **Inline with acceptance criteria:** Blueprint verification happens as part of existing acceptance criteria checks, not a separate pass
- **For each acceptance scenario:** If the task has blueprints, verifier queries the blueprint's detection queries from model.md layer and verifies against model/build state
- **Multi-domain verification:** Verifier checks all domain layers (model, backend, frontend) for each blueprint to ensure complete implementation

### Verification.md Blueprint Signaling (VER-03)
- **New Blueprint column:** Acceptance Criteria Checks table gets a `Blueprint` column between `Scenario` and `Status`
- **Format:** "Blueprint ID (domains)" — e.g., "entity-address-containment (model,backend)"
- **Non-blueprint checks:** Show "N/A" in Blueprint column
- **Backpropagator parses:** The Blueprint column gives clear signal for blueprint-related failures (re-read instruction needed) vs regular failures

### Backpropagator Blueprint Handling (VER-04)
- **Parses verification.md table:** Backpropagator reads verification.md Acceptance Criteria Checks table, extracts Blueprint column for failed rows
- **Blueprint-aware fix tasks:** When Blueprint column != "N/A" and Status = fail, create blueprint-related fix task
- **Fix task format:** "Fix: [issue]. Re-read via: query-catalog.py get <id> --layer <domain>"
- **Domain-specific re-read:** Fix task includes the exact domain layer that failed and the full query-catalog.py command for developer to run

### Summarizer Blueprint Tracking (SUM-01, SUM-02)
- **Script-based extraction:** `generate_summary.py` handles blueprint extraction (summarizer agent just calls the script)
- **Two-source parsing:**
  - Extract blueprint IDs from tasks.md `blueprints:` field
  - Extract domains from verification.md Blueprint column (format: "id (domains)")
- **No catalog access:** Summarizer doesn't need catalog query — reuses existing verification data
- **Output formats:**
  - **Body section:** `## Blueprints Used` table with `| Blueprint ID | Domains |` columns
  - **Frontmatter:** `blueprints-used:` YAML object mapping IDs to domain lists: `{id: [domains], ...}`

### Agent File Modifications
- **judo-verifier.md.hbs:** Add `## Blueprint Verification` section documenting tasks.md parsing, query-catalog.py commands, workflow order, multi-domain verification
- **judo-change-backpropagator.md.hbs:** Update fix task format to include blueprint re-read instruction; document Blueprint column parsing
- **judo-summarizer.md.hbs:** No agent changes needed (script handles everything)
- **verifier_guard.py.hbs:** Add query-catalog.py whitelist for `get <id> --layer <domain>` (all three domains)
- **generate_summary.py.hbs:** Add blueprint ID extraction from tasks.md YAML; add domain parsing from verification.md Blueprint column; add frontmatter and body section generation

### Claude's Discretion
- Exact guard hook regex patterns for query-catalog.py whitelisting
- How verification.md table columns are ordered (Requirement | Scenario | Blueprint | Status | Evidence)
- Error handling when verification.md doesn't exist or has no Blueprint column (fall back to IDs-only list)
- How generate_summary.py handles duplicate blueprint IDs across tasks (deduplicate)
- Whether generate_summary.py should fall back to catalog query if verification.md is missing

</decisions>

<specifics>
## Specific Ideas

- "Inline with acceptance" — blueprint verification integrated into existing acceptance criteria workflow, not a separate pass
- "Full query-catalog command" — fix task includes exact command like "query-catalog.py get entity-address-containment --layer backend" for developer to run
- "Parse from verification.md" — summarizer gets domain info from verification.md Blueprint column, no catalog query needed
- "ID + domains" table format shows both blueprint ID and which domains it applies to

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `judo-verifier.md.hbs`: Verifier agent file that needs new `## Blueprint Verification` section and Bash tool addition for query-catalog.py
- `verifier_guard.py.hbs`: Guard hook that needs query-catalog.py whitelist for `get <id> --layer <domain>` (all three domains)
- `judo-change-backpropagator.md.hbs`: Backpropagator agent file that needs fix task format update with blueprint re-read instruction
- `generate_summary.py.hbs`: Summary generator script that needs blueprint extraction logic (tasks.md YAML parsing + verification.md table parsing)
- `query-catalog.py` (in judo-blueprint, pulled to .blueprint-cache/): Already supports `get <id> --layer <domain>` commands
- `format_agent_decision.py`: Generic XML validator with `--output-fields` CLI — reused for SubagentStop validation

### Established Patterns
- **Guard hook Bash whitelist:** developer agents (Phase 32) have query-catalog.py whitelist — verifier follows same pattern but with all-domain access
- **YAML task parsing:** Developer agents parse `blueprints:` field from tasks.md — verifier and summary script use same pattern
- **Verification.md table format:** Existing table has Requirement | Scenario | Status | Evidence — adding Blueprint column follows established structure
- **Backpropagator gap parsing:** Already parses verification.md — extended to parse Blueprint column for blueprint-aware fix tasks
- **Summary script artifact parsing:** generate_summary.py already parses proposal.md, tasks.md, verification.md — blueprint extraction follows same pattern

### Integration Points
- `judo-verifier.md.hbs`: Add `## Blueprint Verification` section before "Output Schema"
- `verifier_guard.py.hbs`: Extend `ALLOWED_BASH_PREFIXES` or add new validation for query-catalog.py `get` command
- `judo-change-backpropagator.md.hbs`: Update "Fix Task Format" section with blueprint-aware format
- `generate_summary.py.hbs`: Add `parse_blueprints_from_tasks()` and `parse_domains_from_verification()` functions
- `fullstack-project.yaml`: No new templates needed — only modifications to existing agent and script templates

</code_context>

<deferred>
## Deferred Ideas

- **Separate blueprint verification pass:** Could run blueprint checks as a dedicated verification phase instead of inline with acceptance criteria. Deferred for simplicity.
- **Catalog query in summarizer:** Could query catalog for blueprint details instead of parsing verification.md. Deferred to keep summarizer simple (no catalog access).
- **Blueprint-specific gap section:** Could add separate "Blueprint Gaps" section in verification.md. Deferred — Blueprint column in table is sufficient signal.
- **Blueprint usage analytics:** Could track how often each blueprint is used across all changes. Deferred to future reporting features.

</deferred>

---

*Phase: 33-verifier-backpropagator-summary*
*Context gathered: 2026-03-10*
