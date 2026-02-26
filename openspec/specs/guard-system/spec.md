# Guard System

**Capability:** 18 fail-closed PreToolUse guard hooks that enforce safety invariants across all agents.

**Status:** Shipped (v1.0 Phase 1-2 + v1.1 Phases 12, 16)

**Implements:** GUARD-01..03, MDSAFE-01..02, DENY-01, PERM-01..03

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│  guard_common.py  (shared utilities)                     │
│  ├── block_response(reason) → XML <denial> to stderr     │
│  ├── allow_response()       → exit 0                     │
│  ├── parse_hook_input()     → JSON from stdin            │
│  ├── validate_required_fields() → (tool_name, tool_input)│
│  │                                                       │
│  ├── .model file protection:                             │
│  │   ├── check_read_model_file(tool_input)               │
│  │   ├── check_grep_model_file(tool_input)               │
│  │   ├── check_write_model_file(tool_input)              │
│  │   ├── check_bash_model_access(command)                │
│  │   └── check_model_file_access(tool_name, tool_input)  │
│  │                                                       │
│  ├── Shell safety:                                       │
│  │   └── reject_shell_metacharacters(command)            │
│  │       Blocks: ;  &&  ||  $()  backticks  sh/bash -c   │
│  │       Blocks: redirect to .model files                │
│  │                                                       │
│  └── .generator-ignore awareness:                        │
│      └── is_in_generator_ignore(file_path)               │
│          Walk up from file → nearest .generator-ignore    │
│          → check if file is listed (protected)           │
└─────────────────────────────────────────────────────────┘
```

## Guard Inventory

### Cross-Cutting Guards (applied to multiple agents)

| Guard | Matcher | Purpose |
|-------|---------|---------|
| `guard_model_read.py` | `Read\|Grep\|Write\|Edit\|Bash` | Block direct .model file access (content reading) |
| `guard_model_query.py` | `Bash` | Ensure CLI-only model access |
| `command_file_guard.py` | `Read\|Write\|Edit\|Bash` | Protect orchestrator files from agent writes |

### Per-Agent Guards (13 agent-specific)

| Guard | Agent | Key Restrictions |
|-------|-------|-----------------|
| `model_designer_guard.py` | model-designer | Block Write/Edit (CLI-only mutations via Bash) |
| `verifier_guard.py` | verifier | Write only to verification.md; build only with log redirect |
| `backend_developer_guard.py` | backend-dev | Write only to allowed backend paths |
| `frontend_developer_guard.py` | frontend-dev | Write only to allowed frontend paths |
| `backend_researcher_guard.py` | backend-researcher | Write only to research/backend.md |
| `frontend_researcher_guard.py` | frontend-researcher | Write only to research/frontend.md |
| `model_researcher_guard.py` | model-researcher | Write only to research/model.md |
| `proposal_writer_guard.py` | proposal-writer | Write only to proposal.md, tasks.md, design.md |
| `backpropagator_guard.py` | backpropagator | Write only to proposal.md, tasks.md |
| `git_manager_guard.py` | git-manager | Only git add + git commit; block develop/main/master |
| `integration_testing_guard.py` | integration-testing | Scoped test file access |
| `e2e_testing_guard.py` | e2e-testing | Scoped test file access |
| `summarizer_guard.py` | summarizer | Write only to summaries/ |
| `archiver_guard.py` | archiver | Write to research/ and CHANGELOG.md |

## Fail-Closed Convention

**GUARD hooks (PreToolUse):** Fail CLOSED
- JSON parse error → `sys.exit(2)` → block
- Missing fields → `sys.exit(2)` → block
- Any unexpected state → `sys.exit(2)` → block

**TRACKING hooks (PostToolUse):** Fail OPEN
- Errors → `sys.exit(0)` → allow (log warning)

**VALIDATOR hooks (PostToolUse):** Fail OPEN
- Malformed output → `sys.exit(0)` → warn but don't block

**DECISION hooks (SubagentStop):** Fail OPEN
- Missing XML → `sys.exit(0)` → warn but don't block

## XML Denial Format

All guard denials use structured XML on stderr:

```xml
<denial>
  <status>blocked</status>
  <reason>Human-readable explanation</reason>
  <delegate_to>user</delegate_to>
</denial>
```

Orchestrators parse this to determine terminal vs clarification-needed conditions.

## .model File Protection

The ESM model files are large, complex XML. Protection layers:
1. **Read tool**: blocked if `file_path` ends with `.model`
2. **Grep tool**: blocked in `content` mode; allowed in `files_with_matches`/`count` mode
3. **Write/Edit tools**: blocked if targeting `.model` files
4. **Bash tool**: blocked for content-reading commands (`cat`, `head`, `tail`, `sed`, etc.); allowed for location commands (`ls`, `find`, `stat`)
5. **Redirect**: blocked if `>` targets `.model` files

## Source Files

| File | LOC | Role |
|------|-----|------|
| `guard_common.py.hbs` | ~286 | Shared utilities |
| 13 per-agent guards | ~120 each | Agent-specific restrictions |
| `guard_model_read.py.hbs` | ~60 | Cross-cutting .model read protection |
| `guard_model_query.py.hbs` | ~60 | Cross-cutting CLI enforcement |
| `command_file_guard.py.hbs` | ~80 | Orchestrator file protection |
| `.claude/docs/hook-conventions.md.hbs` | ~50 | Convention documentation |

## Origin

- **Phase 1** (v1.0): Guard hardening (fail-closed, field validation, exit code fix)
- **Phase 2** (v1.0): Per-agent guard creation (proposal-writer, verifier, backpropagator, git-manager, model-designer)
- **Phase 12** (v1.1): Permission migration from disallowedTools
- **Phase 16** (v1.1): XML `<denial>` format standardization via `block_response()`
- **Quick-9**: Build command blocking in researcher guards
