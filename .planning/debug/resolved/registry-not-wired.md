---
status: resolved
trigger: "The registry system in .claude/ hooks/commands never worked. The resume command does not receive registry content and register_change does not trigger."
created: 2026-02-13T00:00:00Z
updated: 2026-02-13T00:02:00Z
---

## Current Focus

hypothesis: CONFIRMED and FIXED - Three interconnected gaps prevented registry from functioning
test: All fixes applied
expecting: N/A - resolved
next_action: Commit and verify with consumer project build

## Symptoms

expected: Both behaviors should work - resume command should list registered changes from the registry, and register_change should add entries to a registry file/store
actual: Resume command does not receive registry content. register_change does not trigger at all.
errors: No specific error messages - the features simply don't fire
reproduction: Try to use the resume command - it doesn't show registry data. Try to trigger register_change - it doesn't execute.
started: Never worked - new functionality never fully wired up

## Eliminated

- hypothesis: "The hook/script files were never created"
  evidence: They exist as .hbs templates in judo-esm-fullstack-project-template-root/src/main/resources/.claude/ and ARE registered in fullstack-project.yaml with conditionExpression shouldGenerateAgentCli(). The files DO get generated into consumer projects.
  timestamp: 2026-02-13T00:00:30Z

- hypothesis: "The hooks are not registered in fullstack-project.yaml"
  evidence: Lines 1216-1229 of fullstack-project.yaml register both registry/register_change.py and registry/track_files.py. Lines 1231-1251 register scripts (judospec_registry.py, get_tasks.py, parse_tasks.py). Lines 1253-1264 register commands (resume.md, archive.md).
  timestamp: 2026-02-13T00:00:40Z

## Evidence

- timestamp: 2026-02-13T00:00:20Z
  checked: ~/.claude/judospec/state/registry.db
  found: Database exists with correct schema (changes table with all columns) but is EMPTY (zero rows)
  implication: ensure_registry() was called at least once (schema created) but no data was ever written, confirming register_change.py never successfully registers anything

- timestamp: 2026-02-13T00:00:25Z
  checked: .claude/hooks/ in template repo vs .hbs templates in resources
  found: Template repo has only gsd-check-update.js and gsd-statusline.js. All judospec hooks are .hbs templates only.
  implication: This is expected - judospec hooks are consumer-project artifacts, not template-repo artifacts

- timestamp: 2026-02-13T00:00:30Z
  checked: Command frontmatter hook wiring in .hbs templates
  found: Commands (apply, research, proposal, archive, resume) all wire register_change.py as a Stop hook in their YAML frontmatter. Agents (backend-developer, frontend-developer, etc.) wire track_files.py as PostToolUse hooks. This is the CORRECT wiring pattern for Claude Code.
  implication: The command-level wiring is present and correct

- timestamp: 2026-02-13T00:00:35Z
  checked: settings.json.hbs template (the consumer project settings)
  found: NO hooks section at all. Only permissions, workflow, agents, logging, integration sections. track_files.py was only wired as per-agent hooks, not globally.
  implication: GAP 1 found

- timestamp: 2026-02-13T00:00:40Z
  checked: register_change.py hook code - change_id extraction logic
  found: Tries (1) JUDOSPEC_CHANGE_ID env var (never set), (2) judospec/state.md parsing (state.md has ID: none, never updated), (3) CWD path analysis (CWD is project root, not change dir). All three paths fail silently.
  implication: GAP 2 found - chicken-and-egg: hook needs state.md updated to find change_id, but nothing updates state.md

- timestamp: 2026-02-13T00:00:45Z
  checked: inject-change-context.py vs register_change.py state.md parsing format
  found: inject-change-context.py looks for "change_id:" (line.startswith), register_change.py uses regex for "ID:" pattern. state.md template uses "ID:" format. inject-change-context.py uses wrong format.
  implication: GAP 3 found - format mismatch between hooks

- timestamp: 2026-02-13T00:00:50Z
  checked: All judospec commands (apply, proposal, research, archive) for state.md write operations
  found: NONE of the commands instruct the AI to update judospec/state.md with the resolved change ID. They all READ from state.md but never WRITE to it.
  implication: Root cause confirmed - state.md stays at "ID: none" forever

## Resolution

root_cause: Three interconnected gaps prevent the registry system from functioning in consumer projects:

**GAP 1 - track_files.py not globally wired in settings.json:** The settings.json.hbs template had no hooks section. track_files.py was only wired as per-agent PostToolUse hooks (in agent .md frontmatter), meaning file tracking only worked during agent execution, not for direct user Write/Edit operations.

**GAP 2 - Nobody writes change_id to judospec/state.md:** All judospec commands (apply, proposal, research) read from state.md to discover the active change_id, but none of them write the resolved change_id back to state.md. Since state.md starts with "ID: none" (from the template), the register_change.py Stop hook can never discover the change_id and silently exits without registering. This is the chicken-and-egg problem: hooks need state.md updated, commands resolve the ID but don't persist it.

**GAP 3 - Format mismatch in inject-change-context.py:** The inject-change-context.py hook parsed state.md looking for "change_id:" format (line.startswith), while all other hooks (register_change.py, archive-change.py, phase-complete.py) use the regex `##\s*Current\s+Change.*?ID:\s*([^\n\s]+)` to match the actual "ID:" format in state.md.

fix: |
  1. **settings.json.hbs** - Added global PostToolUse hooks section wiring track_files.py for Write|Edit matcher
  2. **update_state.py.hbs** - Created new script that updates state.md's Current Change section (ID, Phase, Status)
  3. **fullstack-project.yaml** - Registered update_state.py as a new generated script
  4. **apply.md.hbs** - Added update_state.py call after change ID resolution (--phase apply), fixed "change_id:" reference to "ID:"
  5. **proposal.md.hbs** - Added update_state.py call after change ID resolution (--phase proposal), fixed "change_id:" reference to "ID:"
  6. **research.md.hbs** - Added update_state.py call after change ID resolution (--phase research), skip for --global
  7. **archive.md.hbs** - Added command body with update_state.py call to reset state (--change-id "none" --phase idle)
  8. **inject-change-context.py.hbs** - Fixed state.md parsing to use regex matching "ID:" format (consistent with all other hooks)
  9. **track_files.py.hbs** - Made judospec_registry import defensive (graceful degradation if module unavailable)

verification: |
  The fix addresses the complete causal chain:
  - Commands now call update_state.py to persist the change_id in state.md after resolution
  - register_change.py Stop hook reads state.md and finds the change_id
  - register_change.py upserts the change into registry.db
  - track_files.py fires globally on all Write/Edit operations and updates files_touched
  - resume command queries registry.db and finds active changes with their metadata
  - All hooks now use the same regex pattern to parse state.md consistently
  Full verification requires a consumer project build and test cycle.

files_changed:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/update_state.py.hbs (NEW)
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/context/inject-change-context.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py.hbs
