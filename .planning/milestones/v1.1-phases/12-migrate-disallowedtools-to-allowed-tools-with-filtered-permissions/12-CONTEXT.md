# Phase 12: Migrate disallowedTools to allowed-tools with filtered permissions - Context

**Gathered:** 2026-02-16
**Status:** Ready for planning

<domain>
## Phase Boundary

Migrate all JUDOSPEC commands (6) and agents (8+) from the deprecated `disallowedTools` blocklist to the new `allowed-tools` / `tools:` allowlist format with `permissionMode: dontAsk`. Update the docwriter skill templates to teach the new format. OpenSpec specs are no longer maintained and do not need updating.

</domain>

<decisions>
## Implementation Decisions

### Two-layer security architecture
- **Guard hooks (PreToolUse) = primary enforcement** — bypass-proof, per-agent fine-grained filtering (Bash command whitelists, path restrictions)
- **`tools:` + `permissionMode: dontAsk` = secondary defense-in-depth** — coarse-grained tool availability control
- Built-in Claude Code permission filtering is bypassable (GitHub issue #13371 — command chaining `&&` and option insertion `git -C /path commit` bypass `startsWith()` matching)
- Guard hooks cannot be bypassed because they run externally, see the full command string, and validate shell structure

### Command allowed-tools format
- Commands get a **full explicit list** of every allowed tool — maximum clarity, no ambiguity
- Per-command Task filters: each command specifies exactly which agents it can spawn (e.g., `Task(judo-backend-developer, judo-frontend-developer, ...)`) — this IS supported in frontmatter
- Commands get `AskUserQuestion` for user interaction (orchestrators interact with the user)
- Commands get `TaskCreate, TaskUpdate, TaskList` explicitly listed
- Format: `allowed-tools:` as YAML list (same as GSD commands use today)

### Agent tools: format
- `tools:` is a **plain tool name allowlist** — only tool names, no filtered expressions
- **Filtered expressions like `Bash(mvn *)` or `Read(application/app/**)` do NOT work in frontmatter** — they are recognized but not enforced (GitHub issue #14956)
- Only `Task(agent-name)` filtering works reliably in frontmatter (documented and tested)
- Fine-grained per-agent filtering (which Bash commands, which file paths) stays in **guard hooks**
- `permissionMode: dontAsk` on every agent — auto-deny tools not in the `tools:` list without prompting
- Drop `disallowedTools` entirely from all agents — `tools:` + `dontAsk` replaces it

### Agent tools: list per role
- **backend-dev**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **frontend-dev**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **model-designer**: `tools: Read, Grep, Glob, Bash, AskUserQuestion`
- **researchers** (backend/frontend/model): `tools: Read, Write, Grep, Glob, Bash, AskUserQuestion`
- **verifier**: `tools: Read, Write, Grep, Glob, Bash, AskUserQuestion`
- **git-manager**: `tools: Bash, AskUserQuestion`
- **integration-testing**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **e2e-testing**: `tools: Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion`
- **backpropagator**: `tools: Read, Write, Grep, Glob, AskUserQuestion`
- **proposal-writer**: `tools: Read, Write, Grep, Glob, AskUserQuestion`
- **research-summarizer**: `tools: Read, Write, Grep, Glob, AskUserQuestion`

### AskUserQuestion access
- **ALL agents get AskUserQuestion** — required for the supervision system in guard_common.py
- Supervision (level >= 2) redirects agents to use AskUserQuestion for approval before retrying
- If an agent doesn't have AskUserQuestion, supervision cannot function — so it must be in every agent's tools: list

### Guard hook simplification
- **Remove redundant checks** — if a tool isn't in the agent's `tools:` list, remove the guard check for it
  - Example: backpropagator guard blocks Edit, Bash, Task — if these aren't in `tools:`, remove those guard blocks
  - Example: model-designer guard blocks Write/Edit — if Write isn't in `tools:`, remove Write block from guard
- **Keep fine-grained validation** — Bash command whitelists, file path restrictions, .model file protection
- **Audit all redirect messages** — every guard error message that tells the agent "use X instead" must verify X is in the agent's `tools:` list
- Guards remain as the primary bypass-proof enforcement layer
- **AskUserQuestion does NOT need guard allow-through** — PreToolUse matchers only include tools that need guard validation (e.g., `"Read|Write|Bash|Grep"`). AskUserQuestion is never in any matcher, so it never reaches the guard. Do NOT add dead `if tool_name == "AskUserQuestion": allow_response()` code to guards.
- **PostToolUse cleanup must be per-entry, not per-section** — only remove specific dead PostToolUse matcher entries (e.g., `"Write|Edit"` when those tools are removed), not the entire PostToolUse block if it contains other live matchers (e.g., `"Bash"` for mermaid/strip.py)

### Skills as separate field
- `skills:` stays as a separate field for preloading knowledge/documentation — it's a context injection mechanism, not a tool permission
- `tools:` only governs which tools the agent can call

### Docwriter templates
- command-template.md: show `allowed-tools:` with **generic examples** (not JUDOSPEC-specific) — keeps template reusable
- agent-template.md: show `tools:` with plain names + `permissionMode: dontAsk`, **drop disallowedTools entirely** — no mention since deprecated
- Remove "DO NOT use tools listed in disallowedTools" from Constraints section — frontmatter enforces permissions, agent body doesn't duplicate

### Claude's Discretion
- Exact tools: list per agent (audit agent body text + guard hooks to determine precise needs)
- Which guard checks are truly redundant vs which should stay for defense-in-depth
- Whether any agent's guard needs additional redirect message updates

</decisions>

<specifics>
## Specific Ideas

- The GSD commands (`.claude/commands/gsd/`) already use the new `allowed-tools` format with plain tool names — reference them as examples of the target state
- Known enforcement bug: filtered expressions in frontmatter are recognized but not enforced (GitHub #14956) — do NOT use `Bash(command)` or `Read(path)` syntax in agent frontmatter
- Known bypass: built-in permission matching uses `startsWith()` which is bypassed by command chaining and option insertion (GitHub #13371) — guard hooks are the reliable enforcement
- Guard hooks already implement `reject_shell_metacharacters()` which catches the #13371 bypass vectors
- `permissionMode: dontAsk` is the strict mode — auto-denies without prompting, pairs with `tools:` allowlist

</specifics>

<deferred>
## Deferred Ideas

- OpenSpec specs are no longer maintained — no updates needed (user has moved away from OpenSpec)

</deferred>

---

*Phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions*
*Context gathered: 2026-02-16*
