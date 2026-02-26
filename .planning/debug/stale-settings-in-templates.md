---
status: diagnosed
trigger: "stale-settings-in-templates - User removed bloat settings from settings.json but they still exist in settings.json.hbs template and agents still check/reference them."
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:00:00Z
---

## Current Focus

hypothesis: CONFIRMED - Investigation complete. The original symptom description was inaccurate. The template was already cleaned in Phase 12-04 and Phase 17-03. All remaining settings ARE actively consumed. The real issue is whether model_tiers and agent_tiers are bloat given they're only used by resolve_tier.py (display/logging) and the config command, NOT by agent dispatch at runtime.
test: Cross-referenced every settings.json.hbs key with all template consumers
expecting: N/A - exploration complete
next_action: Report findings

## Symptoms

expected: Settings removed by the user from the generated settings.json should also be removed from the settings.json.hbs template (source of truth), and agents/hooks that reference those settings should stop checking them.
actual: settings.json.hbs still contains settings the user considers bloat, and agents/hooks still reference them.
errors: No errors - functional but unnecessarily bloated template.
reproduction: Compare the current settings.json.hbs template with what the user considers the necessary settings. Check which agents/hooks reference removed settings.
started: User removed settings from generated output; template source (.hbs) was never updated to match.

## Eliminated

- hypothesis: "settings.json.hbs contains dead settings that were never cleaned up"
  evidence: Phase 12-04 (CLEAN-02) performed a full settings consumption audit and removed 3 dead settings (stop_on_critical_error, default_timeout, logging.directory). Phase 17-03 (SUP-01) removed supervision_level, max_iterations, model_verify_max_retries, acceptance_verify_max_retries. The template has been cleaned TWICE. All remaining settings have at least one consumer.
  timestamp: 2026-02-20

- hypothesis: "The consumer project settings.json diverges from the template"
  evidence: Consumer project at /home/botond/webshop/.claude/settings.json is IDENTICAL to the template settings.json.hbs -- the user has NOT yet removed any settings from the consumer.
  timestamp: 2026-02-20

## Evidence

- timestamp: 2026-02-20
  checked: settings.json.hbs current contents (47 lines)
  found: |
    Template has 5 top-level sections:
    1. permissions (lines 2-9): allow/deny lists for Bash commands
    2. hooks (lines 10-21): PostToolUse hook for track_files.py on Write|Edit
    3. workflow (lines 23-26): max_concurrent=3, auto_commit=true
    4. model_tiers (lines 27-31): reasoning=opus, implementation=sonnet, utility=haiku
    5. agent_tiers (lines 32-46): 13 agent-to-tier mappings
  implication: These are ALL the settings currently in the template

- timestamp: 2026-02-20
  checked: Phase 12-04 SUMMARY (CLEAN-02 settings consumption audit)
  found: |
    Removed 3 dead settings: workflow.stop_on_critical_error, agents.default_timeout, logging.directory.
    Preserved 7 active settings: supervision_level, max_iterations, max_concurrent, logging.level, auto_commit, model_tiers, agent_tiers.
    Decision: "Settings audit: every setting in settings.json.hbs must have at least one consumer in hooks/commands/scripts"
  implication: First cleanup pass was thorough and evidence-based

- timestamp: 2026-02-20
  checked: Phase 17-03 SUMMARY (SUP-01 supervision & retry removal)
  found: |
    Removed supervision_level, max_iterations, model_verify_max_retries, acceptance_verify_max_retries.
    Simplified settings.json workflow section to only max_concurrent and auto_commit.
    "Simplified settings.json workflow section to only max_concurrent and auto_commit"
  implication: Second cleanup pass further reduced settings. After this, only permissions, hooks, workflow, model_tiers, agent_tiers remain.

- timestamp: 2026-02-20
  checked: Consumer project /home/botond/webshop/.claude/settings.json
  found: Content is byte-for-byte identical to the template settings.json.hbs
  implication: The user has NOT removed any settings from the consumer project yet. The symptom description ("user removed bloat settings") does not match reality.

- timestamp: 2026-02-20
  checked: Consumers of each settings key
  found: |
    SECTION 1: "permissions" (allow/deny)
    - Consumer: Claude Code runtime itself (native settings.json feature)
    - Verdict: LEGITIMATE - Claude Code standard feature, auto-allows Bash commands matching patterns

    SECTION 2: "hooks" (PostToolUse for track_files.py)
    - Consumer: Claude Code runtime itself (native settings.json feature)
    - Verdict: LEGITIMATE - Claude Code standard feature, wires file tracking hook

    SECTION 3: "workflow" (max_concurrent, auto_commit)
    - max_concurrent consumers:
      * apply.md.hbs Step 3 (loads via update_settings.py --read)
      * apply.md.hbs Step 5 (enforces concurrency limit in wave loop)
      * research.md.hbs (parallel researcher dispatch limit)
      * resume.md.hbs (parallel agent dispatch)
      * AGENTS.md.hbs (documents the setting)
      * judospec_registry.py DEFAULT_SETTINGS
      * update_settings.py --read mode
    - auto_commit consumers:
      * apply.md.hbs Step 3 (loads via update_settings.py --read)
      * apply.md.hbs Step 11 (git delegation conditional)
      * help.md.hbs (documents auto_commit)
      * AGENTS.md.hbs (documents the setting)
      * judospec_registry.py DEFAULT_SETTINGS
      * update_settings.py --read mode
    - Verdict: LEGITIMATE - both actively consumed by orchestrator commands

    SECTION 4: "model_tiers" (reasoning/implementation/utility -> model names)
    - Consumers:
      * resolve_tier.py sync/show commands (reads model_tiers to rewrite agent frontmatter)
      * update_settings.py --tier/--model write mode (writes to model_tiers)
      * config.md.hbs (invokes both scripts)
    - Verdict: LEGITIMATE but DISPLAY/CONFIG ONLY. Per Phase 10 decision: "Config note clarifies model: frontmatter is source of truth, settings.json is for display/logging". resolve_tier.py syncs frontmatter from these values. Does NOT affect runtime dispatch.

    SECTION 5: "agent_tiers" (agent name -> tier name)
    - Consumers:
      * resolve_tier.py sync/show commands (maps agent name to tier to resolve model)
    - Verdict: LEGITIMATE but DISPLAY/CONFIG ONLY. Same as model_tiers -- used only by /judospec:config show and /judospec:config tier commands. Not read at runtime.
  implication: All 5 sections have active consumers. None are "dead" or "bloat" in the technical sense.

- timestamp: 2026-02-20
  checked: judospec_registry.py DEFAULT_SETTINGS
  found: |
    Contains logging.level="info" and logging.directory="judospec/.logs" as defaults.
    Three hooks consume settings["logging"]["level"]: register_change.py, phase_complete.py, archive_change.py.
    logging section is NOT in settings.json.hbs (removed in Phase 12-04 as dead).
    But the hooks still work because judospec_registry.py _deep_merge provides the default.
  implication: The logging.level setting IS consumed but lives only in DEFAULT_SETTINGS, not in the user-facing settings.json. This is intentional -- it's a hidden default. logging.directory in DEFAULT_SETTINGS IS dead (identified in 12-04 but only removed from settings.json, not from DEFAULT_SETTINGS).

- timestamp: 2026-02-20
  checked: REQUIREMENTS.md and ROADMAP.md for future cleanup plans
  found: |
    No v2 requirement or deferred item mentions settings cleanup.
    Phase 17 was the FINAL phase (17 of 17, 100% complete).
    No planned future phase exists.
  implication: There is no deferred cleanup planned. The current state is considered final.

## Resolution

root_cause: |
  FINDING: The original symptom description is inaccurate. The template HAS been cleaned -- twice:
  1. Phase 12-04 (CLEAN-02): Removed 3 dead settings (stop_on_critical_error, default_timeout, logging.directory)
  2. Phase 17-03 (SUP-01): Removed supervision_level, max_iterations, retry settings

  All 5 remaining sections (permissions, hooks, workflow, model_tiers, agent_tiers) have active consumers.
  The consumer project settings.json is IDENTICAL to the template -- no user-side removal has occurred.

  HOWEVER, there is a legitimate question of whether model_tiers and agent_tiers should exist:
  - They are only used by resolve_tier.py (display/logging) and /judospec:config
  - Agent dispatch uses frontmatter `model:` as source of truth (per Phase 10 decision)
  - The 20 lines of agent_tiers mappings are arguably config convenience, not runtime necessity
  - But removing them would break /judospec:config show and /judospec:config tier commands

  MINOR FINDING: judospec_registry.py DEFAULT_SETTINGS still contains logging.directory="judospec/.logs" which was identified as dead in Phase 12-04 but only removed from settings.json.hbs, not from the defaults dict.

fix: N/A (explore_only mode)
verification: N/A
files_changed: []
