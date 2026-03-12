---
phase: 30-blueprint-searcher-agent
plan: "01"
subsystem: judospec-pipeline
tags: [blueprint-search, agent, guard-hook, catalog-access]
dependency_graph:
  requires: [29-01]
  provides: [judo-blueprint-searcher agent template, blueprint_searcher_guard hook]
  affects: [resolve_tier.py, context_files.py, fullstack-project.yaml]
tech_stack:
  added: []
  patterns: [guard-hook-fail-closed, subagent-stop-xml, agent-tier-registration]
key_files:
  created:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-blueprint-searcher.md.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs
  modified:
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/context_files.py.hbs
    - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
decisions:
  - "Agent registered at reasoning tier (same as proposal-writer, researchers, verifier)"
  - "Guard uses fail-closed pattern: unknown tools blocked by default"
  - "AGENT_CONTEXT entry placed before judo-verifier with 5 research artifact files"
  - "Both agent .md and guard .py registered in fullstack-project.yaml with shouldGenerateAgentCli() condition"
metrics:
  duration: "~4 minutes"
  completed_date: "2026-03-10"
  tasks_completed: 3
  files_created: 2
  files_modified: 3
---

# Phase 30 Plan 01: Blueprint Searcher Agent Summary

**One-liner:** judo-blueprint-searcher agent with three-pass catalog search strategy and fail-closed guard restricting access to BLUEPRINT.md descriptions only.

## What Was Built

This plan establishes the `judo-blueprint-searcher` as a first-class pipeline component:

1. **Agent template** (`judo-blueprint-searcher.md.hbs`): Full agent definition with YAML frontmatter (Bash/Read/Grep tools, PreToolUse guard + SubagentStop hooks), three-pass search strategy instructions (title+score, ambiguous Read, fallback Grep), combined scoring formula (catalog_score x relevance_score), confidence groupings (high >= 0.7, medium < 0.7), and complete XML output schema.

2. **Guard hook** (`blueprint_searcher_guard.py.hbs`): Fail-closed PreToolUse guard enforcing description-only catalog access. Allows: `query-catalog.py list` (Bash), `BLUEPRINT.md` in `.blueprint-cache/model-blueprints/` (Read), research artifacts in `judospec/changes/` (Read), BLUEPRINT.md glob in `.blueprint-cache/` (Grep). Blocks: `query-catalog.py get`, implementation layer files (model.md, backend.md, frontend.md), Glob (allowed), all other tools.

3. **resolve_tier.py.hbs**: Added `"judo-blueprint-searcher": "reasoning"` to AGENT_TIERS, inserted after `judo-web-researcher`.

4. **context_files.py.hbs**: Added `"judo-blueprint-searcher"` AGENT_CONTEXT entry with 5 research artifact files (description.md, research.md, research/model.md, research/backend.md, research/frontend.md). Inserted before `judo-verifier` entry.

5. **fullstack-project.yaml**: Two new template registrations -- agent `.md` and guard `.py.hbs` -- both with `conditionExpression: "#shouldGenerateAgentCli()"` and guard with `permission: rwxrwx---`.

## Tasks Completed

| Task | Description | Commit |
|------|-------------|--------|
| 1 | Create agent template and guard hook | b8499c7 |
| 2 | Register in resolve_tier, context_files, fullstack-project.yaml | 2b614d9 |
| 3 | Build verification (mvn clean install) | (no files -- BUILD SUCCESS) |

## Verification Results

1. `judo-blueprint-searcher.md.hbs`: 170 lines, correct frontmatter (tools: Bash/Read/Grep, PreToolUse guard + SubagentStop), three-pass strategy documented, XML schema with high/medium confidence groupings
2. `blueprint_searcher_guard.py.hbs`: 127 lines, `validate_bash_command` blocks `get`, `validate_read_path` blocks layer files, `validate_grep_target` requires BLUEPRINT.md glob, fail-closed default
3. `resolve_tier.py.hbs`: contains `"judo-blueprint-searcher": "reasoning"` in AGENT_TIERS
4. `context_files.py.hbs`: contains `"judo-blueprint-searcher"` with 5 research artifact entries
5. `fullstack-project.yaml`: both agent `.md` (line 1181) and guard `.py` (line 1282) registered with `#shouldGenerateAgentCli()`
6. Maven build: `BUILD SUCCESS` in 6.7 seconds

## Deviations from Plan

None - plan executed exactly as written.

## What Plan 02 Can Now Do

Plan 02 (proposal command dispatch) can wire this agent by:
- Adding `Task(judo-blueprint-searcher)` to `proposal.md.hbs` `allowed-tools:` list
- Inserting Step 3a dispatch logic between research validation and mode detection
- Using `context_files.py --agent judo-blueprint-searcher` for research artifact injection
- Parsing the `<blueprints>` XML from the searcher result for injection into proposal-writer prompt

## Self-Check: PASSED

Files exist:
- FOUND: judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-blueprint-searcher.md.hbs
- FOUND: judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/blueprint_searcher_guard.py.hbs

Commits exist:
- FOUND: b8499c7 (Task 1 - agent template and guard hook)
- FOUND: 2b614d9 (Task 2 - registrations)
