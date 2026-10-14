# Phase 17: Registry & protocol consolidation - Context

**Gathered:** 2026-02-19
**Status:** Ready for planning

<domain>
## Phase Boundary

Eliminate meta.json and judospec/state.md as data sources by migrating all consumers to registry.db, eliminate update_state.py and manage_registry.py by consolidating into judospec_registry.py, remove supervision_level and retry settings entirely, and replace counter-based retry limits with intelligent gap comparison loop detection in the apply pipeline. Audit all guard hooks for consistent XML denial format.

</domain>

<decisions>
## Implementation Decisions

### state.md elimination
- `judospec/state.md` is eliminated entirely from consumer projects — template stops generating it
- All 6 JUDOSPEC commands and 2+ hooks that currently read state.md migrate to registry.db queries via `judospec_registry.py` subcommands
- `update_state.py` script is deleted — registry handles all state tracking
- Commands should NEVER read files (Read is not in their allowed tools) — current instructions that say "Read state.md" are already broken and must be replaced with Bash calls to registry scripts
- Active change resolution simplifies to: (1) argument, (2) registry query, (3) prompt user — no file-based fallbacks
- Hooks (inject-change-context.py, phase-complete.py) also simplify to registry-only queries — no state.md or meta.json fallback chains
- Quick CLI status query added as `judospec_registry.py status` subcommand — AGENTS.md references this for status checks instead of "check state.md"
- Registry stores change directory paths so commands get both change ID and directory from one query, then only Glob if discovering unexpected files

### meta.json elimination
- `meta.json` is completely eliminated from template generation — no creation, no reading, no scanning
- `register_change.py` stops writing meta.json anchor files to change directories
- `manage_registry.py` scan subcommands (--scan-active, --scan-active-fallback) are removed
- `manage_registry.py` remaining functionality merged into `judospec_registry.py` — single registry script for all operations
- New consumer projects never see meta.json; existing meta.json files in old projects become inert artifacts

### supervision_level elimination
- `supervision_level` removed entirely from: settings.json, guard_common.py, apply.md.hbs, register_change.py, update_settings.py
- `--user-check` flag removed from apply command
- guard_common.py retains model file protection and shared infrastructure (block_response, parse_hook_input, etc.) — only supervision code stripped
- Change registration always proceeds automatically (no supervision gating)

### retry settings and loop detection
- All retry settings removed from settings.json: `model_verify_max_retries`, `acceptance_verify_max_retries`, `max_iterations`
- `verify-retry-limit.py` hook deleted — no more counter-based retry limits
- Registry schema simplified: drop `model_verify_retries` column, rename `acceptance_verify_retries` to `verify_retries` (single counter)
- `reset-retry-counters.py` hook deleted (nothing to reset)
- Model verification (T-VERIFY-MODEL mid-pipeline) has NO retry limit — loops freely as part of normal pipeline operation
- Apply backpropagation loop replaces counter with **gap comparison**: compare current verification gaps to previous round's gaps; if same gaps reappear after fix attempt, pipeline detects circular behavior and exits gracefully
- Console-only summary on exit (no persistent summary file) — verification.md already captures persistent error state
- Remaining workflow settings after cleanup: `max_concurrent`, `auto_commit`

### Guard audit
- Audit ALL guard hooks to verify they use `block_response()` from guard_common.py consistently for XML `<denial>` format
- Ensure no hook constructs its own XML manually (prevents double-wrapping issue from Phase 16)

### Migration ordering
- Plan ordering: (A) meta.json elimination → (B) state.md elimination → (C) supervision + retry removal + gap comparison loop → (D) guard audit
- A and B are separate plans (independently testable)
- C is a single plan (removal + replacement are tightly coupled)
- D is a standalone plan (focused audit scope)

### Claude's Discretion
- Exact judospec_registry.py subcommand naming for new operations (get-active, set-active, status, etc.)
- Gap comparison algorithm details (exact text matching vs semantic similarity)
- How to handle the transition for `update_settings.py --read` mode consumers after settings fields are removed
- Registry schema migration approach (ALTER TABLE vs recreate)

</decisions>

<specifics>
## Specific Ideas

- "Every registry-related command should be in judospec_registry.py!" — single script, all operations
- "Commands should never read files, they should only search for file locations" — enforce this as part of the migration
- "Retries should be validated at the apply step's FIX validation — model transform and check should not be accounted for as a try, just the last build checking judo-verifier run"

</specifics>

<deferred>
## Deferred Ideas

- Model-transform dedicated subagent (splitting T-VERIFY-MODEL into its own agent with judo-model-cli-readonly) — considered and rewound during discussion. Could be a future optimization phase.

</deferred>

---

*Phase: 17-registry-protocol-consolidation*
*Context gathered: 2026-02-19*
