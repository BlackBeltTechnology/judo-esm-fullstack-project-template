# Apply Execution Engine

**Capability:** Wave-based task execution engine that orchestrates 15 agents through dependency-ordered waves with verification, backpropagation, and git delegation.

**Status:** Shipped (v1.0 Phase 4 + v1.1 Phases 9, 14, 15, 21, 22)

**Implements:** APPLY-01..07, MODEL-01..04, VERIFY-06..08, BKPROP-04..06, CORR-04..05

## The Apply Command

```
/judospec:apply [change-id] [--skip-verify]
```

This is the crown jewel of the pipeline -- 884 lines of orchestration logic across 11 TaskCreate entries.

## Execution Flow

```
┌─ Step 1-3: Setup ────────────────────────────────────────────┐
│  Parse args → Resolve change → Read settings                  │
│  (max_concurrent, auto_commit from .claude/settings.json)     │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Step 4: Task Parsing & State Detection ─────────────────────┐
│  parse_tasks.py --pending-only → detect fresh vs partial      │
│                                                               │
│  FRESH (all pending):    Parse all tasks, create TaskCreate   │
│  PARTIAL (some done):    Ask user:                            │
│    ├── Continue ────────→ Skip completed, execute pending     │
│    ├── Start fresh ─────→ Re-execute all from scratch         │
│    └── Describe issue ──→ Backpropagator creates fix tasks    │
│                           then re-parse and execute fresh     │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Step 5: WAVE EXECUTION LOOP ───────────────────────────────┐
│                                                               │
│  while (tasks remain):                                        │
│    TaskList → find unblocked (pending + deps completed)       │
│                                                               │
│    for each unblocked (up to max_concurrent):                 │
│      SERIAL ENFORCEMENT: only 1 judo-model-designer at once   │
│      (judo-model-cli-readonly agents NOT affected)            │
│                                                               │
│      context_files.py → inject @ references                   │
│      Task tool → spawn agent                                  │
│      Parse <agent_result> XML                                 │
│                                                               │
│      SUCCESS → TaskUpdate(completed) + update_task_status.py  │
│      FAILURE → cascade-fail all transitive dependents         │
│                                                               │
│    DEADLOCK: 3 stale TaskList polls → abort                   │
│                                                               │
│    T-VERIFY-MODEL special handling:                            │
│      <gaps> present → backpropagator → fix tasks → re-verify  │
│      <gaps> absent  → pass, unblock code tasks                │
│                                                               │
│    Wave progress display after each batch                     │
│                                                               │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Step 5b: E2E Auto-Detection ───────────────────────────────┐
│  If any judo-frontend-developer task completed:               │
│    Spawn judo-e2e-testing (agent owns preflight)              │
│  Skip if: explicit E2E tasks in tasks.md already ran          │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Step 6: End-Pipeline Verification ─────────────────────────┐
│  (skipped if --skip-verify)                                   │
│  judo-verifier → build + acceptance criteria (WHEN/THEN)      │
│  Parse <gaps> → pass (absent) / fail (present)                │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Step 7: Backpropagation Loop ──────────────────────────────┐
│  GAP-COMPARISON (not counter-based):                          │
│    1. Normalize gap text (sort, strip whitespace)             │
│    2. Compare to previous_gap_text                            │
│    3. If SAME → CIRCULAR BEHAVIOR → stop                     │
│    4. If DIFFERENT → create fix tasks → re-execute → re-verify│
│                                                               │
│  Includes E2E re-evaluation after fix tasks                   │
└──────────────────────────────────────────────────────────────┘
        │
┌─ Steps 8-10: Finalization ──────────────────────────────────┐
│  8. Git commit via judo-git-manager (if auto_commit)          │
│  9. Formatted completion summary                              │
│ 10. judo-summarizer → judospec/summaries/<id>.md              │
└──────────────────────────────────────────────────────────────┘
```

## Key Design Decisions

### Serial Model-Designer Enforcement (Phase 14)
Only one `judo-model-designer` agent can run at a time (CLI mutation safety). Read-only agents (verifier, researchers with `judo-model-cli-readonly`) dispatch at full parallelism.

### Dual-Write Task State (Phase 4)
Every task completion writes to BOTH:
1. Claude's `TaskUpdate` system (for wave loop tracking)
2. `tasks.md` on disk via `update_task_status.py` (for `--resume` recovery)

### Gap Comparison vs Counter (Phase 15/17)
Backpropagation uses **semantic gap comparison** instead of a retry counter. Normalized gap text is compared between iterations -- if the same gaps reappear, it's circular behavior and the loop stops. This is more robust than a fixed limit.

### Resume Support (Phase 21)
`parse_tasks.py --pending-only` detects partial completion state. Three resume modes:
- **Continue**: Skip completed, execute pending
- **Start fresh**: Re-execute everything
- **Describe issue**: Backpropagator inserts fix tasks before re-executing

### Hook Denial Handling
When a guard blocks a Task dispatch, the orchestrator checks for XML `<denial>`:
- `<status>blocked</status>` → terminal, show summary and stop
- `<status>ambiguous</status>` → ask user for clarification

## Source Files

| File | Role |
|------|------|
| `.claude/commands/judospec/apply.md.hbs` | Apply orchestrator (884 lines) |
| `.claude/scripts/parse_tasks.py.hbs` | YAML task parser |
| `.claude/scripts/update_task_status.py.hbs` | Dual-write task status |
| `.claude/scripts/context_files.py.hbs` | Per-agent context injection |
| `.claude/rules/task-protocol.md.hbs` | Shared task management protocol |

## Origin

- **Phase 4** (v1.0): Core wave execution, model finalize, verification, backpropagation, git delegation (5 plans)
- **Phase 9** (v1.1): Schema-aware wave loop, E2E auto-detection
- **Phase 14** (v1.1): Serial model-designer enforcement
- **Phase 15** (v1.1): Inline Python extraction, retry counter fix
- **Phase 21** (v1.1): `--resume` flag with 3-mode detection
- **Phase 22** (v1.1): "Describe an issue" backpropagation-on-resume
- **Quick-1**: Fix verification step reading
- **Quick-3**: parse_tasks.py script for activeForm
