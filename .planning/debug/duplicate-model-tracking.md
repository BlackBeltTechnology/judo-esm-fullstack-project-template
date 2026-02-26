---
status: diagnosed
trigger: "duplicate-model-tracking: Two systems tracking model state changes (mermaid-hooks.log and VISUAL_CHANGELOG.md) overlap. Need to understand architecture and why mermaid-hooks.log is broken."
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:00:00Z
---

## Current Focus

hypothesis: CONFIRMED - No duplication. Three distinct files serve three distinct purposes. mermaid-hooks.log is working correctly as an ERROR LOG.
test: Traced all hooks, read all consumer files, reviewed Phase 13 decisions
expecting: N/A - exploration complete
next_action: Report findings

## Symptoms

expected: A single coherent system for tracking model changes visually
actual: Two parallel systems -- mermaid-hooks.log (broken/empty) and VISUAL_CHANGELOG.md (partially working)
errors: mermaid-hooks.log does not work (content issues)
reproduction: Check ~/webshop/judospec/.logs/mermaid-hooks.log and ~/webshop/judospec/changes/add-base-entities-to-the-framework/VISUAL_CHANGELOG.md
started: Both created during v1.0/v1.1 development. Phase 13 addressed visual changelog fixes.

## Eliminated

- hypothesis: "mermaid-hooks.log and VISUAL_CHANGELOG.md are duplicate model-tracking systems"
  evidence: They serve completely different purposes -- mermaid-hooks.log is an error/debug log, VISUAL_CHANGELOG.md is a visual query record, MODEL_OVERVIEW.md is a full model snapshot. See Resolution for full analysis.
  timestamp: 2026-02-20

## Evidence

- timestamp: 2026-02-20
  checked: ~/webshop/judospec/.logs/mermaid-hooks.log content
  found: Contains 6 lines -- two pairs of error messages from strip.py, each pair says "Invalid mermaid content after sanitization: classDiagram\n    %% No elements found" then "Skipping entry: no valid mermaid content after sanitization/validation". Timestamps 10:03:37 and 10:10:24 on 2026-02-20.
  implication: mermaid-hooks.log IS working correctly -- it is logging errors from strip.py when mermaid content is rejected (validation working as intended)

- timestamp: 2026-02-20
  checked: ~/webshop/judospec/changes/add-base-entities-to-the-framework/VISUAL_CHANGELOG.md content
  found: Contains 2 entries from 2026-02-20 (10:03:11 and 10:03:55). Each has a timestamped heading, mermaid diagram, and a collapsible details section with the CLI command and JSON output. Content is well-formed.
  implication: VISUAL_CHANGELOG.md is working correctly for the current change

- timestamp: 2026-02-20
  checked: ~/webshop/judospec/changes/add-base-entities-to-the-framework/MODEL_OVERVIEW.md content
  found: Contains a full entity-relationship mermaid diagram showing all entities (AbstractEntity, AbstractRole, AbstractPermission, AbstractClaim, Role, Permission, AbstractUser, User) with attributes. Generated at 2026-02-20 09:53:37.
  implication: whole_model.py is working correctly -- generates a one-time snapshot of the full model

- timestamp: 2026-02-20
  checked: .claude/results/ fallback visual logs (2026-02-17 and 2026-02-19)
  found: These contain older entries from sessions where no active change was found in the registry (exploration sessions). The 2026-02-17 log has many entries including "%% No elements found" diagrams and [Mermaid Error] entries -- this is BEFORE the Phase 13 fix was applied to the consumer.
  implication: Fallback visual logs show the pre-Phase-13 behavior (unfiltered); post-Phase-13 consumer has the filtering active

- timestamp: 2026-02-20
  checked: Three hook template files in the mermaid pipeline
  found: |
    1. inject.py.hbs (PreToolUse/Bash): Intercepts Bash commands, adds --mermaid flag to JUDO CLI graphql commands transparently
    2. strip.py.hbs (PostToolUse/Bash): Captures mermaid output from CLI responses, writes to VISUAL_CHANGELOG.md per-change (or fallback to .claude/results/). Uses log_error() to write to mermaid-hooks.log on failures.
    3. whole_model.py.hbs (Stop hook): Runs at skill session end, executes hardcoded whole-model GraphQL query, writes to MODEL_OVERVIEW.md per-change. Uses log_error() to write to mermaid-hooks.log on failures.
  implication: All three hooks share the same error log (mermaid-hooks.log) but produce different output files

- timestamp: 2026-02-20
  checked: Phase 13-02 decisions (STATE.md and 13-02-SUMMARY.md)
  found: Phase 13-02 explicitly decided "Error logging to judospec/.logs/mermaid-hooks.log with [timestamp] [hook-name] prefix". The log_error() function is a debug/error logging mechanism, not a model-tracking feature.
  implication: mermaid-hooks.log was always intended as an ERROR LOG, not a model tracker

- timestamp: 2026-02-20
  checked: fullstack-project.yaml registration
  found: All three hooks registered under "JUDOSPEC - Mermaid Hooks" section with conditionExpression "#shouldGenerateAgentCli()". All have rwxrwx--- permissions.
  implication: Properly registered and generated

- timestamp: 2026-02-20
  checked: Prior debug session (.planning/debug/loggers-broken.md from 2026-02-13)
  found: Prior investigation found inject.py had wrong output format (missing hookSpecificOutput wrapper). This was fixed in a later phase. Also found strip.py field access issues with tool_response.
  implication: The mermaid pipeline had real bugs that were fixed. Current behavior shows the fixes are working (entries appear in VISUAL_CHANGELOG.md).

- timestamp: 2026-02-20
  checked: judospec_registry.py.hbs for tracking columns
  found: Registry tracks visual_changelog_path and phase_summary_path per-change. The resume.md command uses these paths to provide context when resuming sessions.
  implication: VISUAL_CHANGELOG.md path is registered in the database for session continuity

## Resolution

root_cause: |
  NO DUPLICATION EXISTS. The perceived duplication is a misunderstanding of the system architecture.

  There are THREE files, each with a distinct purpose:

  1. **judospec/.logs/mermaid-hooks.log** -- SHARED ERROR LOG
     - Purpose: Debug/error log for mermaid hook pipeline
     - Written by: log_error() function in both strip.py and whole_model.py
     - Content: Timestamped error messages with [hook-name] prefix
     - When written: Only on errors -- invalid mermaid, parsing failures, subprocess errors, file write errors
     - Status: WORKING CORRECTLY. Current content shows it properly logging strip.py's rejection of "%% No elements found" diagrams.

  2. **judospec/changes/{change-id}/VISUAL_CHANGELOG.md** -- PER-QUERY VISUAL LOG
     - Purpose: Incremental log of every CLI query during a change, with mermaid diagrams
     - Written by: strip.py (PostToolUse hook on Bash)
     - Content: Timestamped entries with mermaid diagram + CLI command + JSON output
     - When written: After each successful CLI graphql/query execution that produces valid mermaid
     - Fallback: .claude/results/{date}-visual-log.md when no active change in registry
     - Status: WORKING. Two clean entries in the current change.

  3. **judospec/changes/{change-id}/MODEL_OVERVIEW.md** -- WHOLE-MODEL SNAPSHOT
     - Purpose: Complete entity-relationship diagram of the entire model
     - Written by: whole_model.py (Stop hook, runs at skill session end)
     - Content: Full ER diagram generated from hardcoded comprehensive GraphQL query
     - When written: Once per skill session (idempotent via .model-diagram-hash file)
     - Status: WORKING. Shows complete model with all entities and attributes.

  Why the confusion arose:
  - mermaid-hooks.log ONLY contains error entries because the system is functioning well (few errors)
  - The log content (mentioning "mermaid content" and "sanitization") looks like it could be model tracking
  - Both strip.py and whole_model.py write to the same error log file, making it seem like one system
  - But the actual output artifacts (VISUAL_CHANGELOG.md and MODEL_OVERVIEW.md) are separate and distinct

fix: N/A - exploration only
verification: N/A
files_changed: []
