---
status: testing
phase: 21-add-resume-flag-to-apply-command
source: 21-01-SUMMARY.md, 21-02-SUMMARY.md, 21-03-SUMMARY.md, 21-04-SUMMARY.md, 21-05-SUMMARY.md
started: 2026-02-24T10:00:00Z
updated: 2026-02-24T10:15:00Z
---

## Current Test

number: 7
name: /judospec:apply --resume end-to-end in consumer
expected: |
  In ~/webshop, running /judospec:apply <change-id> --resume on a change that has some completed tasks
  should display a RESUME MODE summary (completed/failed/pending counts), only create TaskCreate entries
  for pending tasks, then execute them via the wave loop. Previously completed tasks should NOT re-execute.
awaiting: user response

## Tests

### 1. parse_tasks.py --pending-only flag
expected: parse_tasks.py.hbs contains --pending-only argument, filter_pending_tasks() function, status parsing with "pending" default, and blockedBy dependency cleanup
result: pass

### 2. apply.md.hbs --resume flag
expected: apply.md.hbs frontmatter lists --resume flag, Step 1 detects it, Step 2 has resume-mode discovery, Step 4 branches into Normal/Resume modes with pending-only task parsing
result: pass

### 3. resume.md.hbs is lightweight status viewer
expected: resume.md.hbs shows task completion dashboard from parse_tasks.py --pending-only, prints /judospec:apply --resume command, does NOT contain Clone & Hydrate logic or get_tasks.py references
result: pass

### 4. get_tasks.py.hbs deleted
expected: get_tasks.py.hbs file no longer exists in the template directory, and fullstack-project.yaml has no get_tasks.py registration entry
result: pass

### 5. register_change.py session_uuid cleanup
expected: register_change.py.hbs no longer writes session_uuid to registry database. The session_id variable is removed. Only native_log_dir and last_command are written in the Stop hook.
result: pass

### 6. judospec_registry.py cleanup
expected: judospec_registry.py.hbs schema allows empty session_uuid (DEFAULT ''), get_session_uuid() function is removed, dashboard no longer imports get_tasks.py, upsert_change() session_uuid parameter is optional
result: pass

### 7. /judospec:apply --resume end-to-end in consumer
expected: In ~/webshop, running /judospec:apply <change-id> --resume on a change with some completed tasks displays RESUME MODE summary and only executes pending tasks
result: [pending]

## Summary

total: 7
passed: 6
issues: 0
pending: 1
skipped: 0

## Gaps

[none yet]
