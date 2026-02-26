---
status: complete
phase: 12-migrate-disallowedtools-to-allowed-tools-with-filtered-permissions
source: [12-01-SUMMARY.md, 12-02-SUMMARY.md, 12-03-SUMMARY.md, 12-04-SUMMARY.md]
started: 2026-02-17T09:38:00Z
updated: 2026-02-17T09:50:00Z
---

## Current Test
<!-- OVERWRITE each test - shows where we are -->

[testing complete]

## Tests

### 1. Apply command respects per-command Task filters
expected: Running `/judospec:apply` in a generated consumer project can spawn its 8 designated agents (backend-developer, frontend-developer, model-designer, verifier, backpropagator, git-manager, integration-testing, e2e-testing) but cannot spawn researchers or proposal-writer. No disallowedTools references appear in command output.
trigger: `/judospec:apply` on any active change in a generated project
result: pass

### 2. Research command spawns only its 4 researchers
expected: Running `/judospec:research` spawns only model-researcher, backend-researcher, frontend-researcher, and research-summarizer. It cannot spawn implementation agents (backend-developer, etc.). The command uses allowed-tools Task filter.
trigger: `/judospec:research` on any active change in a generated project
result: pass

### 3. Agent auto-denies tools not in its allowlist
expected: When an agent (e.g., judo-verifier) attempts to use a tool not in its `tools:` list (e.g., Edit or Task), the tool call is silently auto-denied by `permissionMode: dontAsk` — no user prompt appears, the agent just can't use it.
trigger: Observe any agent execution during `/judospec:apply` — agents should never prompt for Edit/Task permissions they don't have
result: pass

### 4. Guard hooks fire only for allowed tools
expected: Guard hooks (e.g., backpropagator-guard) only activate for tools in the agent's allowlist. For example, backpropagator-guard fires for Read|Write|Grep but NOT for Edit/Bash/Task (those are auto-denied before the hook runs).
trigger: Run `/judospec:apply` and observe hook activity — guards should not fire for tools outside the agent's tools: list
result: pass

### 5. Researchers can use Grep (newly added)
expected: The 3 researchers and research-summarizer now have Grep in their tools: list. During `/judospec:research`, researchers can grep the codebase for patterns without being blocked.
trigger: `/judospec:research` — observe that researchers use Grep for codebase analysis
result: pass

### 6. No judo-deployment agent available
expected: The judo-deployment agent no longer exists in a generated project. AGENTS.md routing table has no deployment row. No agent-docs/deployment/ directory is generated.
trigger: Ask the meta-agent "deploy the application" — it should NOT route to judo-deployment (agent doesn't exist)
result: pass

### 7. Settings.json has no dead settings
expected: Generated `.claude/settings.json` contains only 7 active settings (supervision_level, max_iterations, max_concurrent, logging.level, auto_commit, model_tiers, agent_tiers). No stop_on_critical_error, default_timeout, or logging.directory present.
trigger: Open `.claude/settings.json` in a generated project and confirm no dead settings
result: pass
note: "/judospec:config can only show/set model_tiers — it should be able to manage all settings (logged as separate enhancement)"

### 8. Docwriter creates agents with new permission format
expected: Running the docwriter skill to create a new agent produces a template with `tools:` allowlist + `permissionMode: dontAsk` (not disallowedTools). New commands get `allowed-tools:` format.
trigger: `/docwriter create a new agent called judo-test-agent` — inspect generated frontmatter
result: pass

### 9. Maven build produces valid generated project
expected: Building the template with `mvn clean install` succeeds. The generated test project has all .claude/ files correctly rendered with the new permission format — no Handlebars errors, no missing registrations.
trigger: `mvn clean install` in the template project root
result: pass

## Summary

total: 9
passed: 9
issues: 0
pending: 0
skipped: 0

## Gaps

- truth: "/judospec:config should be able to show and set any setting in settings.json, not just model_tiers"
  status: enhancement
  reason: "User reported: config should be able to set any config!"
  severity: minor
  test: 7
  root_cause: ""
  artifacts: []
  missing: []
  debug_session: ""
