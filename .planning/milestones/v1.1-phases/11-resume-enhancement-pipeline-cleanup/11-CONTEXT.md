# Phase 11: Resume Enhancement & Pipeline Cleanup - Context

**Gathered:** 2026-02-16
**Status:** Ready for planning

<domain>
## Phase Boundary

Enhance the `/judospec:resume` command with a rich status dashboard, add granular phase state tracking (started/complete pairs), wire hooks for state transitions, and enable mini-apply registry tracking. Dead code removal, settings audit, and lifecycle git delegation are deferred to Phase 12.

</domain>

<decisions>
## Implementation Decisions

### Dashboard display
- New `status` subcommand in `judospec_registry.py` — the single script that does all formatting and printing
- Dashboard calls `get_tasks.py` internally to show task progress (X/Y) per change
- Pre-formatted text output with ANSI terminal colors (green=active, yellow=in-progress, dim=complete)
- Active changes only — no archived changes shown
- Two separate sections: **Full Pipeline Changes** and **Quick Changes** (mini-apply)
- Each change entry shows: change_id, active_phase, task progress, files touched count, last_updated
- Per-change next-step hint at the bottom (e.g., "Next: /judospec:apply add-customer-feature")

### Phase state granularity
- Started/complete pairs for every pipeline phase:
  - `research` / `research-complete`
  - `proposal` / `proposal-complete`
  - `apply` / `apply-complete` (apply-complete already exists)
  - `verify` / `verify-complete`
- Mini-apply states: `mini-apply` / `mini-apply-complete`
- Existing states preserved: `idle`, `archived`

### Quick-status flow
- Resume command shows the dashboard FIRST (calls `judospec_registry.py status`), then offers: "Resume a change?" with Yes/No
- "Just checking" = select No, clean exit after seeing the dashboard — purely read-only, no registry side effects
- AGENTS.md STATUS/RESEARCH routing updated: status queries route directly to `judospec_registry.py status` (not just through resume)
- Dashboard output includes per-change next-step guidance based on active_phase

### Hook wiring for phase states
- `register_change.py` (SubagentStop hook) sets the **started** state (e.g., `apply` when judospec:apply spawns)
- Command Stop hooks set the **complete** state (e.g., `apply-complete` when judospec:apply finishes)
- Clean separation: SubagentStop = started, command Stop = complete
- Same pattern for all phases: research, proposal, apply, verify

### Mini-apply registry tracking
- AGENTS.md mini-apply steps call `judospec_registry.py` directly via Bash to register/update quick changes
- Mini-apply Step 1 (or early) registers the quick change with state `mini-apply`
- Mini-apply Step 6/7 updates state to `mini-apply-complete`

### Scope narrowing
- Dead code removal (judo-deployment) → deferred to Phase 12
- Settings consumption audit → deferred to Phase 12
- ROADMAP.md success criteria to be updated to reflect narrowed scope

### Claude's Discretion
- Exact ANSI color scheme and Unicode symbols for the dashboard
- Dashboard column widths and alignment formatting
- How `judospec_registry.py status` is imported/called by resume command vs AGENTS.md
- Error handling for missing get_tasks.py data (graceful degradation)

</decisions>

<specifics>
## Specific Ideas

- "EVERYTHING IS PRINTED BY THE SCRIPT. The agent should only call it! AND DO NOTHING ELSE" — the resume agent and AGENTS.md are thin callers; all formatting lives in Python
- Mini-apply is a "one-shot command" so 1-2 state flags are enough (`mini-apply` / `mini-apply-complete`)
- Quick changes live in `judospec/quick/<slug>/` — separate from full pipeline changes in `judospec/changes/`
- The registry script already has a CLI with subcommands (`init`, `list`, `get`) — `status` follows the same pattern
- Lifecycle git delegation uses the XML delegation pattern (`<delegate_to>judo-git-manager</delegate_to>`) gated by settings.json `auto_commit` flag — noted for future implementation

</specifics>

<deferred>
## Deferred Ideas

- **Lifecycle git delegation** — phase-complete.py and archive-change.py should delegate git ops to judo-git-manager via XML delegation pattern, gated by settings.json. Deferred: depends on Phase 12 hook refactoring
- **Dead code removal** — judo-deployment agent removal (template, yaml registration, AGENTS.md reference). Deferred to Phase 12 which refactors all hooks first
- **Settings consumption audit** — verifying commands/hooks that reference settings.json actually read from it. Deferred: agents NEVER read settings.json directly, only Python hook scripts do. Audit makes sense after Phase 12 hook refactoring
- **last_viewed column** — tracking when user last checked status without modifying last_updated. Decided against for now (no side effects on status check)

</deferred>

---

*Phase: 11-resume-enhancement-pipeline-cleanup*
*Context gathered: 2026-02-16*
