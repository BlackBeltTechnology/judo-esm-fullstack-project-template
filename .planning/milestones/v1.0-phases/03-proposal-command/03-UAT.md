---
status: complete
phase: 03-proposal-command
source: [03-01-SUMMARY.md]
started: 2026-02-10T15:00:00Z
updated: 2026-02-10T15:05:00Z
---

## Current Test

[testing complete]

## Tests

### 1. Proposal command generates into consumer project
expected: File exists at `~/mlszksz-platform/.claude/commands/judospec/proposal.md` after running doctester. Doctester reports 0 errors and all files generated.
result: pass

### 2. Orchestrator sandbox frontmatter is correct
expected: Generated `proposal.md` has `disallowedTools: [Read, Write, Edit]` (NOT including Bash), `disable-model-invocation: true`, and `user-invocable: true` in YAML frontmatter.
result: pass

### 3. PreToolUse hook wires to inject-change-context.py
expected: Frontmatter contains `PreToolUse` hook with `matcher: "Task"` pointing to `inject-change-context.py` via `$CLAUDE_PROJECT_DIR` path. The hook script file also exists in the consumer project.
result: pass

### 4. Stop hook wires to register_change.py
expected: Frontmatter contains `Stop` hook pointing to `register_change.py` via `$CLAUDE_PROJECT_DIR` path. The hook script file also exists in the consumer project.
result: pass

### 5. Command body delegates to judo-proposal-writer via Task
expected: The body contains instructions to spawn `judo-proposal-writer` via the Task tool. It does NOT contain direct Read/Write/Edit instructions for proposal.md or tasks.md — all file I/O is delegated.
result: pass

### 6. Research validation gate blocks without research
expected: Step 3 of the orchestrator instructions checks `test -f judospec/changes/<change-id>/research.md` and STOPs with a user-friendly message if research.md is missing, preventing empty proposals.
result: pass

## Summary

total: 6
passed: 6
issues: 0
pending: 0
skipped: 0

## Gaps

[none]
