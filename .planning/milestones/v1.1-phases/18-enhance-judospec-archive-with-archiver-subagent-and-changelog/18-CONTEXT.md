# Phase 18: Enhance judospec archive with archiver subagent and changelog - Context

**Gathered:** 2026-02-20
**Status:** Ready for planning

<domain>
## Phase Boundary

Redesign `/judospec:archive` as a richer orchestrator and add summary generation to `/judospec:apply`. Two new subagents, new Python scripts, changelog generation, and global research file merging. State transitions use inline script calls only (never hooks).

**In scope:**
- `judo-summarizer` subagent (haiku) for apply command
- `judo-archiver` subagent for archive command
- `summary.md` generation after verification passes
- `judospec/CHANGELOG.md` generation (keep-a-changelog style)
- Global research file merging on archive
- Removal of `archive_change.py` Stop hook
- Guard hooks for both new agents
- Git-manager integration for archive commits

**Out of scope:**
- Changes to other judospec commands (research, proposal)
- Changes to existing agent behavior

</domain>

<decisions>
## Implementation Decisions

### Summary generation (in apply command)
- Generated after verification passes (final step of apply)
- Uses a new `judo-summarizer` subagent (haiku tier)
- Subagent calls Python scripts to do the work
- Reads ALL artifacts: proposal.md + tasks.md + verification.md
- Full structured content: what changed, why, tasks completed, files modified, verification result, affected models
- Output location: `judospec/summaries/<change-id>.md` (separate summaries folder, not in change directory)

### Changelog format
- Location: `judospec/CHANGELOG.md`
- Keep-a-changelog style format
- Categories based on what was changed: Model, Frontend, Backend
- Entries grouped by date (multiple changes on same day share a `## YYYY-MM-DD` heading)
- Each entry links to its `judospec/summaries/<change-id>.md` for full details
- Written during archive (not apply) -- archiving is when a change is officially "done"
- The archive subagent (judo-archiver) writes the changelog entry
- CHANGELOG.md created by a Python script if it doesn't exist (with template header), called by the agent

### Archiver agent (judo-archiver)
- Separate from judo-summarizer -- two distinct agents with clean separation of concerns
- Spawned by archive command
- Responsibilities: (1) merge change knowledge into global research files, (2) append changelog entry
- Global research merge: checks if global research files exist; if not, creates them like `/judospec:research --global` does (calling the same scripts); if they exist, merges only relevant files (not all global research)
- Blocks if summary.md doesn't exist -- warns user to re-run apply first
- Tools: Read + Bash + Write
- Guard: Read restricted to change `.md` files only; Write restricted to summary-related paths only
- Returns `<agent_result>` XML with artifacts and status

### Commit behavior
- Archive reads `auto_commit` from settings via `update_settings.py` (same pattern as apply command)
- If `auto_commit` is true: spawns git-manager after archiver subagent returns
- Single commit for all archive artifacts: CHANGELOG.md + updated global research files
- If git-manager fails: use `defer_to_user` pattern (AskUserQuestion via XML response) -- let user choose between keeping archived status + manual commit, or reverting to applied state

### State transitions
- Archive uses inline `judospec_registry.py update-phase --change-id "<id>" --phase archived` script call
- NEVER use hooks for state changes -- this was a debug artifact that doesn't work reliably
- `register_change.py` Stop hook kept for session metadata only (NOT state transitions)
- Remove `archive_change.py` Stop hook entirely

### Claude's Discretion
- Exact Python script implementation details for summary extraction
- Guard hook implementation details for both agents
- Error message wording
- Summary.md section formatting within the structured template

</decisions>

<specifics>
## Specific Ideas

- Summary subagent should call scripts, not do inline extraction -- consistent with the established pattern of keeping LLM work minimal and deterministic work in scripts
- CHANGELOG.md bootstrap script should create a template header on first run
- Global research creation should reuse the exact same script calls that `/judospec:research --global` uses
- The archive command should ask user for confirmation before proceeding (existing behavior to preserve)

</specifics>

<deferred>
## Deferred Ideas

None -- discussion stayed within phase scope

</deferred>

---

*Phase: 18-enhance-judospec-archive-with-archiver-subagent-and-changelog*
*Context gathered: 2026-02-20*
