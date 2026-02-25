---
status: complete
phase: 15-apply-inline-python-extraction-retry-counter-fix
source: 15-01-SUMMARY.md, 15-02-SUMMARY.md, 15-03-SUMMARY.md
started: 2026-02-18T18:00:00Z
updated: 2026-02-18T18:05:00Z
---

## Current Test

[testing complete]

## Tests

### 1. Registry retry counter columns exist in schema migration
expected: judospec_registry.py.hbs _migrate_schema() adds model_verify_retries INTEGER DEFAULT 0 and acceptance_verify_retries INTEGER DEFAULT 0 columns
result: pass

### 2. Three registry functions implemented (get/increment/reset)
expected: judospec_registry.py.hbs has get_retry_counters(), increment_retry_counter(), and reset_retry_counters() -- all following established patterns (ensure_registry, execute_with_retry, finally close)
result: pass

### 3. Zero inline Python in apply.md.hbs
expected: No python3 -c blocks remain in apply.md.hbs. All 4 blocks deleted (retry counter init, model verify increment, max retries read, acceptance verify increment)
result: pass

### 4. reset-retry-counters.py never denies the Skill call
expected: The PreToolUse:Skill hook always exits 0 and never outputs permissionDecision: deny. Even on errors, registry unavailability, or missing changes it allows the Skill.
result: pass

### 5. reset-retry-counters.py resolves active change correctly
expected: Hook parses tool_input.args for explicit change-id; if no args + one active change defaults to it; if multiple active changes outputs XML delegate_to user via hookSpecificOutput additionalContext (not deny); if no active changes skips silently
result: pass

### 6. verify-retry-limit.py uses registry only (no state.md or meta.json)
expected: Rewritten verify-retry-limit.py imports from judospec_registry (get_active_changes, increment_retry_counter, load_settings). No references to state.md, meta.json, or find_active_change_id()
result: pass

### 7. verify-retry-limit.py does atomic increment+check
expected: Hook increments the counter FIRST, then checks if new_count > max_retries. This gives N full attempts before blocking (not N-1). Uses increment_retry_counter() which returns the new count.
result: pass

### 8. Context-appropriate deny messages (model vs acceptance)
expected: Model verification retry limit message includes "Check model research and entity definitions." Acceptance includes "Check test failures and integration issues." Both include escalation guidance.
result: pass

### 9. XML denial format with delegate_to user
expected: verify-retry-limit.py produces XML denial with <denial><status>blocked</status><reason>...</reason><delegate_to>user</delegate_to></denial> when limit exceeded
result: pass

### 10. Hook Denial Protocol documented in xml-rule.md
expected: xml-rule.md.hbs has a "Hook Denial Protocol" section documenting the <denial> XML format with elements table (status, reason, delegate_to), status values (blocked, ambiguous), and orchestrator handling rules
result: pass

### 11. Generic orchestrator denial handler in apply.md.hbs
expected: apply.md.hbs has a "Handling Hook Denials" section that handles both <delegate_to>user</delegate_to> blocked (stop+report) and ambiguous (AskUserQuestion) signals generically
result: pass

### 12. PreToolUse:Skill hook registered in apply.md.hbs frontmatter
expected: apply.md.hbs frontmatter has a PreToolUse hook with matcher Skill pointing to reset-retry-counters.py, BEFORE the existing Task matcher
result: pass

### 13. reset-retry-counters.py registered in fullstack-project.yaml
expected: fullstack-project.yaml has registration entry for reset-retry-counters.py with conditionExpression: "#shouldGenerateAgentCli()"
result: pass

### 14. Registry fail-open for reset hook, fail-open-with-warning for verify hook
expected: reset-retry-counters.py fails open silently on all errors. verify-retry-limit.py fails open with stderr warnings when registry unavailable, but fails closed (guard convention) for unexpected errors
result: pass

## Summary

total: 14
passed: 14
issues: 0
pending: 0
skipped: 0

## Gaps

[none]
