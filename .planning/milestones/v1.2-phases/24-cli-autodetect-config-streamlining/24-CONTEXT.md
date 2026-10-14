# Phase 24: CLI Autodetect & Config Streamlining - Context

**Gathered:** 2026-03-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Model-designer gracefully handles missing CLI jar with user guidance, and config command completes setting changes in at most 2 AskUserQuestion interactions. Two independent concerns in one phase: guard hook enhancement (CLI autodetect) and command UX redesign (config streamlining).

</domain>

<decisions>
## Implementation Decisions

### Jar detection mechanism
- Guard-level enforcement in `model_designer_guard.py.hbs` — not agent instructions
- Check triggers only on Bash commands containing `judo-cli.jar` — other model-designer commands (ls, cat, grep) pass through untouched
- Existence check only (`os.path.exists()`) — no size, staleness, or version validation
- Hard block on missing jar: exit code 2 with structured `block_response()` guidance message

### Jar path resolution
- Resolve path using `os.environ.get('CLAUDE_PROJECT_DIR')` + `/application/model/target/judo-cli.jar`
- Fallback: if `CLAUDE_PROJECT_DIR` is not set, use `os.getcwd()` as project root
- Shared utility: add `check_cli_jar_exists()` function to `guard_common.py.hbs` for reuse

### Recovery message content
- **Primary emphasis:** User must run Claude Code from the project root directory
- **Secondary:** Run `./judo.sh generate-root` with a fullstack version that includes the judo CLI
- Message should include both points, focusing more on the "run from project root" aspect

### Config command flow (2-call maximum)
- **Call 1:** Multi-select from settings to change: [Model profile, max_concurrent, auto_commit]
  - Each option shows current value inline in description
  - Model tiers grouped as "Model profile" (not 3 separate tier options)
- **Call 2:** One question per selected setting (max 3 questions in one AskUserQuestion call)
  - Profile offers 3 presets: quality (opus/sonnet/sonnet), balanced (sonnet/sonnet/haiku), budget (sonnet/haiku/haiku)
  - Preset descriptions show full tier mapping: "quality — reasoning: opus, implementation: sonnet, utility: sonnet"
  - max_concurrent offers concrete values: 1, 3, 5, 10
  - auto_commit offers: true, false
  - "Other" (built-in) handles custom input — no separate custom option needed
- **No loop:** After applying changes, show updated dashboard and stop. User re-runs `/judospec:config` for more changes

### Config dashboard display
- Show dashboard **before** changes (current state) and **after** changes (updated state)
- Updated dashboard highlights changed values with arrow: `sonnet → opus`
- Unchanged values shown normally — clear visual diff

### Custom tier handling
- When user picks "Other" for model profile, command parses free text input (e.g., "opus/haiku/haiku" or "reasoning: opus, rest: haiku")
- No additional AskUserQuestion call needed — stays within 2-call budget

### Claude's Discretion
- Exact wording of the jar-missing block message (must include both "run from project root" and "./judo.sh generate-root")
- Dashboard table formatting (markdown table vs other layout)
- How free-text tier input is parsed (regex, split, or natural language interpretation)
- Whether to show a "no changes needed" message if user selects nothing in Call 1

</decisions>

<specifics>
## Specific Ideas

- The jar missing message should emphasize "run Claude Code from the project root" as the primary fix, with `./judo.sh generate-root` as the secondary action
- Config presets map directly to the existing `resolve_tier.py` tier structure: quality/balanced/budget covering reasoning/implementation/utility tiers
- The updated dashboard should feel like a git diff — arrows showing what changed, making it immediately obvious what was modified

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `guard_common.py.hbs`: `block_response()` and `allow_response()` functions — jar check will use `block_response()` with guidance message
- `verifier_guard.py.hbs` lines 81-90: `os.path.exists()` pattern for file checks — replicate for jar detection
- `model_designer_guard.py.hbs` line 47: existing `judo-cli.jar` string check in command — jar existence check goes inside this branch
- `update_settings.py.hbs`: Already supports batch updates via `--tier <name> --model <model>` and `--set <key> <value>` — no changes needed
- `resolve_tier.py.hbs`: Already supports `show` and `sync` commands — no changes needed

### Established Patterns
- Guard blocking: `block_response(f"message")` with `sys.exit(2)` — all 17+ guards use this
- Path resolution: `os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd())` — fallback to cwd
- Config command: Steps 1-6 loop with AskUserQuestion — will be restructured to 2-call flow
- Tier presets: `resolve_tier.py` AGENT_TIERS mapping (lines 25-41) — presets align with this structure

### Integration Points
- `model_designer_guard.py.hbs` `validate_bash_command()` function: add jar existence check inside the `judo-cli.jar` command branch
- `guard_common.py.hbs`: add shared `check_cli_jar_exists(project_dir)` utility function
- `config.md.hbs` Steps 3-6: replace with new 2-call flow (Steps 3-4 become Call 1 multi-select + Call 2 values)
- `settings.json.hbs` line 8: `Bash(*java -jar */judo-cli.jar *)` permission pattern confirms expected jar path

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 24-cli-autodetect-config-streamlining*
*Context gathered: 2026-03-03*
