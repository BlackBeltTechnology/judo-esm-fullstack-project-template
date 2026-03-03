# Verification System

**Capability:** Two-stage verification (mid-pipeline model + end-pipeline acceptance) with backpropagation fix loops.

**Status:** Shipped (v1.0 Phase 2/4 + v1.1 Phases 7, 15, 17)

**Implements:** VERIFY-01..08, BKPROP-01..06, XML-01, XML-05

## Two Verification Modes

### Mid-Pipeline: T-VERIFY-MODEL

Runs after all model-designer tasks complete (triggered by dependency resolution):

```
T-VERIFY-MODEL dispatched
    │
    ├── 1. transform --load (refresh derived models)
    ├── 2. Read proposal.md "## Model Requirements"
    ├── 3. For EACH requirement: CLI query to verify
    │      ├── Entity existence
    │      ├── Attribute presence
    │      ├── Relation correctness
    │      └── Operation existence
    ├── 4. NO BUILD (mid-pipeline only checks model state)
    │
    ├── [ALL PASS] → <agent_result> without <gaps> → code tasks unblock
    └── [ANY FAIL] → <agent_result> with <gaps> → fix loop:
            ├── Backpropagator creates T-MODEL-FIX-{N} tasks
            ├── Fix tasks execute (serial model-designer)
            ├── T-VERIFY-MODEL reset to pending
            └── Re-dispatched after fixes complete
```

### End-Pipeline: Acceptance Verification

Runs after all tasks complete (unless `--skip-verify`):

```
T-VERIFY-END dispatched
    │
    ├── 1. Read proposal.md "## Acceptance Criteria"
    │      Parse ### Requirement blocks → #### Scenario sub-blocks
    │      WHEN clause → verification target
    │      THEN clause → expected outcome
    │
    ├── 2. For each scenario: determine verification method
    │      ├── Model queries via CLI
    │      └── File inspection via Read/Grep
    │
    ├── 3. Execute verification
    │
    ├── 4. SINGLE BUILD (the only build per change)
    │      ./judo.sh build &> judospec/changes/<id>/logs/build-<task-id>.log
    │
    ├── 5. Grep build log for errors (NEVER read full log)
    │      ├── [ERROR] lines (head -50)
    │      ├── Failed test counts
    │      ├── BUILD FAILURE summary
    │      └── Compilation error context
    │
    ├── 6. Write verification.md with per-scenario PASS/FAIL
    │
    └── 7. Output <agent_result>:
          ├── No <gaps> → PASSED
          └── <gaps> with severity + fix_hint → FAILED → backpropagation
```

## Backpropagation Loop

```
Gap Comparison Loop (NOT counter-based):
    │
    previous_gap_text = ""
    │
    ├── 1. Extract + normalize <gaps> (sort, strip whitespace)
    ├── 2. If normalized == previous → CIRCULAR BEHAVIOR → stop
    ├── 3. previous = normalized
    ├── 4. Dispatch judo-change-backpropagator
    │      └── Creates fix tasks with severity + agent assignment
    ├── 5. Execute fix tasks (re-enter wave loop)
    ├── 6. Re-run E2E if frontend fixes (Step 5b)
    ├── 7. Re-run verification
    └── 8. Check <gaps>: absent → break (success), present → loop
```

### Backpropagator Output

```xml
<agent_result>
  <agent>judo-change-backpropagator</agent>
  <status>complete</status>
  <verdict>fail</verdict>
  <task_count>2</task_count>
  <new_tasks>
    <task>
      <id>T-FIX-1</id>
      <description>Add missing relation...</description>
      <agent>judo-model-designer</agent>
      <severity>critical</severity>
      <source>verification gap #1</source>
    </task>
  </new_tasks>
</agent_result>
```

## Build Log Protocol

- Build runs **once per change** at end-pipeline verification
- Output always piped to `build-<task-id>.log` (guard enforces this)
- Checksum error recovery: `-i` flag requires explicit user approval via AskUserQuestion + approval flag file (single-use)

## Verification Report Format

```markdown
# Verification Report

| Requirement | Scenario | Status | Evidence |
|-------------|----------|--------|----------|
| Entity X    | Has attrs| PASS   | GraphQL query OK |
| Relation Y  | Bidirect | FAIL   | Not found |

## Gap List
### Gap 1: ...
- Expected: ...
- Actual: ...
- Suggested fix: ...
```

## Source Files

| File | Role |
|------|------|
| `.claude/agents/judo-verifier.md.hbs` | Verification agent (opus tier) |
| `.claude/agents/judo-change-backpropagator.md.hbs` | Fix task creation agent |
| `.claude/hooks/judospec/guards/verifier_guard.py.hbs` | Verifier tool restrictions |
| `.claude/hooks/judospec/guards/backpropagator_guard.py.hbs` | Backpropagator restrictions |
| `.claude/hooks/judospec/validators/verifier_validator.py.hbs` | Output format validation |
| `.claude/hooks/judospec/validators/backpropagator_validator.py.hbs` | Output format validation |

## Origin

- **Phase 2** (v1.0): Verifier + backpropagator agent creation
- **Phase 4** (v1.0): Verification in apply pipeline, backpropagation retry loop
- **Phase 7** (v1.1): `<gaps>` and `<verification_results>` XML schema
- **Phase 15** (v1.1): Retry counter fix (gap comparison replaces counter)
- **Phase 17** (v1.1): supervision_level unified with XML deny protocol
