# Implementation Tasks: refactor-command-workflows

## Phase 1: Core Infrastructure

### Task 1.1: Create judo-deploy command template
- **Status:** completed
- **Description:** Create unified deployment command with subcommands
- **Files:** `.claude/commands/judo-deploy.md.hbs`
- **Validation:** YAML structure valid, agent delegation correct
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 1.2: Update judo-deployment agent for task context
- **Status:** completed
- **Description:** Modify agent to accept and process task parameters
- **Files:** `.claude/agents/judo-deployment.md.hbs`
- **Validation:** Agent accepts build/start/stop/status/clean tasks
- **Dependencies:** Task 1.1
- **Parallelizable:** Yes

### Task 1.3: Create judo-query-model command
- **Status:** completed
- **Description:** New pattern command that delegates to judo-model-designer
- **Files:** `.claude/commands/judo-query-model.md.hbs`
- **Validation:** No direct .model access, delegates to agent
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 1.4: Update judo-model-designer for delegation
- **Status:** completed
- **Description:** Agent accepts query, create-entity, generate-docs tasks
- **Files:** `.claude/agents/judo-model-designer.md.hbs`
- **Validation:** Task context properly documented
- **Dependencies:** Task 1.3
- **Parallelizable:** Yes

---

## Phase 2: Backend Commands

### Task 2.1: Refactor judo-backend-operation to delegate
- **Status:** completed
- **Description:** Update command to call judo-backend-developer agent
- **Files:** `.claude/commands/judo-backend-operation.md.hbs`
- **Validation:** Task tool calls judo-backend-developer
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 2.2: Refactor judo-integration-test to delegate
- **Status:** completed
- **Description:** Update command to call judo-integration-testing agent
- **Files:** `.claude/commands/judo-integration-test.md.hbs`
- **Validation:** Task tool calls judo-integration-testing
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 2.3: Refactor judo-debug-backend to delegate
- **Status:** completed
- **Description:** Update command to call judo-backend-developer agent
- **Files:** `.claude/commands/judo-debug-backend.md.hbs`
- **Validation:** Task tool calls judo-backend-developer
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 2.4: Update judo-backend-developer for task context
- **Status:** completed
- **Description:** Agent accepts custom-operation, debug tasks
- **Files:** `.claude/agents/judo-backend-developer.md.hbs`
- **Validation:** Task context properly documented
- **Dependencies:** Tasks 2.1, 2.3
- **Parallelizable:** Yes

---

## Phase 3: Frontend Commands

### Task 3.1: Refactor judo-frontend-hook to delegate
- **Status:** completed
- **Description:** Update command to call judo-frontend-developer agent
- **Files:** `.claude/commands/judo-frontend-hook.md.hbs`
- **Validation:** Task tool calls judo-frontend-developer
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 3.2: Refactor judo-debug-frontend to delegate
- **Status:** completed
- **Description:** Update command to call judo-frontend-developer agent
- **Files:** `.claude/commands/judo-debug-frontend.md.hbs`
- **Validation:** Task tool calls judo-frontend-developer
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 3.3: Refactor judo-extract-ui to delegate
- **Status:** completed
- **Description:** Update command to call judo-frontend-developer agent
- **Files:** `.claude/commands/judo-extract-ui.md.hbs`
- **Validation:** No Python execution, delegates to agent
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 3.4: Update judo-frontend-developer for task context
- **Status:** completed
- **Description:** Agent accepts create-hook, debug, extract-ui tasks
- **Files:** `.claude/agents/judo-frontend-developer.md.hbs`
- **Validation:** Task context properly documented
- **Dependencies:** Tasks 3.1, 3.2, 3.3
- **Parallelizable:** Yes

---

## Phase 4: Consolidation

### Task 4.1: Create judo-model-documentation command
- **Status:** completed
- **Description:** Merge generate-diagram and generate-docs functionality
- **Files:** `.claude/commands/judo-model-documentation.md.hbs`
- **Validation:** Delegates to judo-model-designer for docs
- **Dependencies:** Task 1.4
- **Parallelizable:** Yes

### Task 4.2: Create judo-e2e-test command
- **Status:** completed
- **Description:** New command for E2E test creation
- **Files:** `.claude/commands/judo-e2e-test.md.hbs`
- **Validation:** Task tool calls judo-e2e-testing agent
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 4.3: Update judo-validate-implementation with workflow
- **Status:** completed
- **Description:** Add workflow definition and agent calls
- **Files:** `.claude/commands/judo-validate-implementation.md.hbs`
- **Validation:** Workflow section complete
- **Dependencies:** None
- **Parallelizable:** Yes

### Task 4.4: Update judo-e2e-testing agent for task context
- **Status:** completed
- **Description:** Agent accepts create-test task
- **Files:** `.claude/agents/judo-e2e-testing.md.hbs`
- **Validation:** Task context properly documented
- **Dependencies:** Task 4.2
- **Parallelizable:** Yes

---

## Phase 5: Cleanup and Registration

### Task 5.1: Update fullstack-project.yaml - Add new commands
- **Status:** completed
- **Description:** Register judo-deploy, judo-query-model, judo-model-documentation, judo-e2e-test
- **Files:** `fullstack-project.yaml`
- **Validation:** All new commands registered
- **Dependencies:** Tasks 1.1, 1.3, 4.1, 4.2
- **Parallelizable:** Yes

### Task 5.2: Update fullstack-project.yaml - Remove deprecated
- **Status:** completed
- **Description:** Remove judo-build, judo-start, judo-stop, judo-status, judo-clean, judo-get-element, judo-list-entities, judo-generate-diagram, judo-generate-docs
- **Files:** `fullstack-project.yaml`
- **Validation:** Deprecated commands removed
- **Dependencies:** Task 5.1
- **Parallelizable:** Yes

### Task 5.3: Update judo-model-entity with delegation
- **Status:** completed
- **Description:** Command now delegates to judo-model-designer
- **Files:** `.claude/commands/judo-model-entity.md.hbs`
- **Validation:** Task tool calls judo-model-designer
- **Dependencies:** Task 1.4
- **Parallelizable:** Yes

### Task 5.4: Archive deprecated command files
- **Status:** completed
- **Description:** Move old commands to .archive/ directory
- **Files:** Move to `.archive/commands/`
- **Validation:** Old files moved, new files in place
- **Dependencies:** Task 5.2
- **Parallelizable:** Yes

### Task 5.5: Update AGENTS.md documentation
- **Status:** completed
- **Description:** Document new command structure and aliases
- **Files:** `AGENTS.md.hbs`
- **Validation:** New commands listed, old commands marked deprecated
- **Dependencies:** All previous tasks
- **Parallelizable:** Yes

---

## Phase 6: Validation

### Task 6.1: Build and test template
- **Status:** completed
- **Description:** Run `mvn clean install` on template
- **Validation:** Build succeeds without errors
- **Dependencies:** All Phase 5 tasks
- **Parallelizable:** No

### Task 6.2: Generate test project
- **Status:** completed
- **Description:** Generate test project from template
- **Validation:** Project generates successfully
- **Dependencies:** Task 6.1
- **Parallelizable:** No

### Task 6.3: Verify command files in generated project
- **Status:** completed
- **Description:** Check all commands have correct YAML structure
- **Files:** Check `.claude/commands/` in generated project
- **Validation:** YAML valid, agent fields correct
- **Dependencies:** Task 6.2
- **Parallelizable:** No

### Task 6.4: Validate with openspec
- **Status:** completed
- **Description:** Run `openspec validate refactor-command-workflows --strict`
- **Validation:** No validation errors
- **Dependencies:** All previous tasks
- **Parallelizable:** No

---

## Dependency Graph

```
Phase 1 (Core) ──┬──► Task 1.3 ──► Task 1.4 ──► Task 4.1 ──► Task 5.3 ──► Phase 5
                │                                              ▲
                │                                              │
                └──► Task 1.1 ──► Task 1.2 ───────────────────┘
                                             │
Phase 2 ───────────► Task 2.1, 2.2, 2.3 ───► Task 2.4 ─────────► Phase 5
                                             │
Phase 3 ───────────► Task 3.1, 3.2, 3.3 ───► Task 3.4 ─────────► Phase 5
                                             │
Phase 4 ───────────► Task 4.2 ──► Task 4.4 ────────────────────► Phase 5
                                             │
                          Task 4.3 ────────────────────────────► Phase 5

Phase 5 ──► Task 5.1 ──► Task 5.2 ──► Task 5.3 ──► Task 5.4 ──► Task 5.5 ──► Phase 6
                                            │
                           Task 5.3 ───────┘
```

## Parallelization Notes

- Tasks within the same phase can run in parallel
- Task 1.3 and 1.1 are independent and parallelizable
- Task 2.1, 2.2, 2.3 are independent and parallelizable
- Task 3.1, 3.2, 3.3 are independent and parallelizable
- Phase 6 must run sequentially after all previous tasks complete
