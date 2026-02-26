# State Management

**Capability:** SQLite registry, settings system, and artifact directory structure that tracks change lifecycle, agent configuration, and file state.

**Status:** Shipped (v1.0 Phase 4 + v1.1 Phases 15, 17, 20, 21)

**Implements:** REG-01..02, CONSOL-01..02, LIFE-01..05, RESUME-01..02

## Registry (judospec/registry.db)

Self-healing SQLite database with concurrent write handling.

### Schema

```sql
CREATE TABLE changes (
    change_id          TEXT PRIMARY KEY,
    session_uuid       TEXT DEFAULT '',
    native_log_dir     TEXT,
    files_touched      TEXT DEFAULT '[]',    -- JSON array
    active_phase       TEXT DEFAULT 'idle',
    last_command        TEXT,
    status             TEXT DEFAULT 'active',
    visual_changelog_path TEXT,
    phase_summary_path    TEXT,
    verify_retries        INTEGER DEFAULT 0,
    last_updated       DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

### Phase Lifecycle

```
idle → research → proposal → discuss → apply → verify → archived
                                                  │
                                                  ├── mini-apply → archived
                                                  └── error (any phase)
```

### Status Values

| Status | Meaning |
|--------|---------|
| `active` | In progress |
| `completed` | Phase finished successfully |
| `error` | Phase failed |
| `archived` | Terminal state, change is done |

### Concurrency

Exponential backoff for locked database: `[50ms, 100ms, 200ms, 400ms, 800ms]`

All writes use `IMMEDIATE` isolation level and `execute_with_retry()`.

### CLI Interface

```bash
python3 .claude/scripts/judospec_registry.py <command>
  init          # Create database
  status        # Rich ANSI dashboard
  get-active    # Print active change ID
  get-active-json  # Full active change as JSON
  list-active   # All active changes as JSON
  add-change --change-id <id> [--phase <phase>]
  update-phase --change-id <id> --phase <phase> [--status <status>]
  delete <change-id>
  get <change-id>
```

### Registry Evolution

| Version | Storage | Eliminated |
|---------|---------|-----------|
| v1.0 | meta.json + state.md + registry.db | -- |
| v1.1 Phase 15 | meta.json (via update_meta.py) + registry.db | state.md |
| v1.1 Phase 17 | registry.db only | meta.json, state.md, update_state.py, update_meta.py |

## Settings (.claude/settings.json)

```json
{
  "permissions": {
    "allow": ["Read", "Write", "Edit", "Bash(...)"],
    "deny": []
  },
  "hooks": { /* PostToolUse track_files */ },
  "workflow": {
    "max_concurrent": 3,
    "auto_commit": true
  },
  "model_tiers": {
    "reasoning": "opus",
    "implementation": "sonnet",
    "utility": "sonnet"
  }
}
```

Managed via `update_settings.py --read` and `/judospec:config`.

## Artifact Directory Structure

```
judospec/
├── registry.db                    # SQLite state database
├── CHANGELOG.md                   # Keep-a-changelog format
├── research/                      # Global research (--global flag)
│   ├── model.md
│   ├── backend.md
│   └── frontend.md
├── changes/                       # Active changes
│   └── <change-id>/
│       ├── research/              # Domain research files
│       │   ├── model.md
│       │   ├── backend.md
│       │   └── frontend.md
│       ├── research.md            # Synthesized summary
│       ├── design.md              # Design decisions (/discuss)
│       ├── proposal.md            # Execution plan
│       ├── tasks.md               # YAML task plan
│       ├── verification.md        # Verification report
│       └── logs/
│           └── build-<task-id>.log
├── quick/                         # Mini-apply changes
│   └── <slug>/
│       └── proposal.md
├── summaries/                     # Post-apply summaries
│   └── <change-id>.md
└── archived-changes/              # Completed changes
    └── <change-id>/               # Moved from changes/
```

## Template Manager (template_manager.py)

Centralized file lifecycle: validate prerequisites and scaffold files.

### Internal Manifest

| Command | Prerequisites | Scaffold Outputs |
|---------|--------------|-----------------|
| `research` | (none) | research.md, model.md, backend.md, frontend.md |
| `proposal` | research.md | proposal.md, design.md, tasks.md |
| `discuss` | research.md | design.md |
| `apply` | tasks.md | (none) |
| `archive` | change directory | (none) |
| `mini-apply` | (none) | proposal.md (in quick/) |

### Modes

| Mode | Behavior |
|------|----------|
| Validate (default) | Check prerequisites → JSON `{status: "pass"/"fail"}` |
| Probe | Report which research files exist → `{status: "exists"/"empty"}` |
| Scaffold (`--create`) | Copy templates to destination, support `--mode replace/append/merge` |

## Source Files

| File | Role |
|------|------|
| `.claude/scripts/judospec_registry.py.hbs` | SQLite registry (825 lines) |
| `.claude/scripts/template_manager.py.hbs` | File lifecycle (586 lines) |
| `.claude/scripts/update_settings.py.hbs` | Settings read/write |
| `.claude/scripts/update_quick_state.py.hbs` | Mini-apply state tracking |
| `.claude/scripts/manage_changelog.py.hbs` | CHANGELOG.md manipulation |
| `.claude/hooks/judospec/registry/track_files.py.hbs` | PostToolUse file tracking |
| `.claude/hooks/judospec/registry/register_change.py.hbs` | Stop hook session metadata |
| `.claude/settings.json.hbs` | Settings template |
| `.claude/templates/*.md.hbs` | 12 scaffold templates |

## Origin

- **Phase 4** (v1.0): Registry creation, task dual-write
- **Phase 15** (v1.1): Inline Python extraction (update_meta.py)
- **Phase 17** (v1.1): Registry consolidation (eliminated meta.json + state.md)
- **Phase 20** (v1.1): template_manager.py centralization (replaced 3 scripts)
- **Phase 21** (v1.1): `--resume` support via parse_tasks.py state detection
- **Quick-5**: Replace inline bash with script calls
- **Quick-7**: Remove logging infrastructure
- **Quick-8**: Refactor mini-apply scripts
