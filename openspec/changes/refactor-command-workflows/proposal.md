# Refactor Commands to Workflow-Based Agent Delegation

**Change ID:** `refactor-command-workflows`

**Status:** Draft

**Created:** 2026-01-28

## Why

The current 21 Claude commands have inconsistent patterns: some execute directly with bash scripts, some delegate to agents, and some read `.model` files directly with Python. This creates maintenance issues, inconsistent behavior, and violates the principle that model access should only happen through the CLI.

Commands like `/judo-build`, `/judo-start`, `/judo-stop`, `/judo-status`, and `/judo-clean` manage the same deployment lifecycle but are fragmented. Commands like `/judo-get-element` and `/judo-list-entities` read XML files directly instead of using the judo-model-designer agent.

By consolidating commands to follow a unified workflow pattern that delegates to domain-specific agents, we achieve:
- Consistent command structure with YAML frontmatter and workflow definitions
- Proper separation of concerns (commands orchestrate, agents execute)
- Centralized logic in agents, reducing duplication
- Enforcement of CLI-only model access

## Summary

Restructure all 21 Claude commands to follow a new workflow-based YAML pattern that delegates to domain-specific subagents. This refactoring will:
- Merge lifecycle commands (build/start/status/stop) into unified deployment command
- Remove commands that directly read .model files (delegate to judo-model-designer)
- Add workflow definitions to each command specifying subagent call sequence
- Update fullstack-project.yaml to register new command structure

## Motivation

### Current State Analysis

**21 Commands with Mixed Responsibilities:**
- **Direct execution** (12): build, clean, start, stop, status, debug-frontend, debug-backend, extract-ui, generate-diagram, generate-docs, frontend-hook, backend-operation
- **Model interrogation** (5): query-model, get-element, list-entities (read .model files directly)
- **Agent delegation** (3): implement-feature, parallel-implement, integration-test (already delegate)
- **Model mutations** (1): model-entity (should delegate to judo-model-designer)

**Problems Identified:**
1. **Inconsistent patterns**: Some commands execute directly, others delegate to agents
2. **Direct .model access**: Commands like get-element, query-model, list-entities read XML files instead of using CLI
3. **Fragmented lifecycle**: build/start/status/stop/clean are separate commands with overlapping scope
4. **No workflow definition**: Commands don't specify which subagents to call in what order
5. **Model mutation scattered**: model-entity guides users manually instead of delegating to judo-model-designer

### Target State

**Reduced Command Set (~14 commands):**

| Category | Commands | Agent Delegation |
|----------|----------|------------------|
| **Lifecycle** | `/judo-deploy` (merged) | judo-deployment |
| **Model** | `/judo-query-model` | judo-model-designer (via CLI skill) |
| | `/judo-model-entity` | judo-model-designer |
| | `/judo-model-documentation` | judo-model-designer |
| **Backend** | `/judo-backend-operation` | judo-backend-developer |
| | `/judo-integration-test` | judo-integration-testing |
| | `/judo-debug-backend` | judo-backend-developer |
| **Frontend** | `/judo-frontend-hook` | judo-frontend-developer |
| | `/judo-debug-frontend` | judo-frontend-developer |
| | `/judo-extract-ui` | judo-frontend-developer |
| **Testing** | `/judo-e2e-test` | judo-e2e-testing |
| | `/judo-validate-implementation` | (standalone - validation) |
| **Feature** | `/judo-implement-feature` | (orchestrator - multi-phase) |
| | `/judo-parallel-implement` | (orchestrator - parallel) |

**Commands to Remove (7):**
- `/judo-get-element` - Duplicates query-model, direct .model access
- `/judo-list-entities` - Duplicates query-model, direct .model access
- `/judo-build` - Merged into judo-deploy
- `/judo-start` - Merged into judo-deploy
- `/judo-stop` - Merged into judo-deploy
- `/judo-status` - Merged into judo-deploy
- `/judo-clean` - Merged into judo-deploy
- `/judo-generate-diagram` - Merged into judo-model-documentation
- `/judo-generate-docs` - Merged into judo-model-documentation

## Design

### New Command YAML Structure

```yaml
---
name: judo-deploy
description: Manage application deployment lifecycle including build, start, stop, and status checks.
argument-hint: [build|start|stop|status|clean]
disable-model-invocation: false
user-invocable: true
allowed-tools: Task, TaskOutput, Bash, Glob, Grep, Read, Edit, Write, WebFetch, AskUserQuestion, Skill, EnterPlanMode, ExitPlanMode
model: inherit
context: fork
agent: judo-deployment
hooks:
  PreToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: "python3 .claude/hooks/guards/deployment-guard.py"
          once: true
  PostToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: "python3 .claude/hooks/logging/command-logger.py --command build"
          once: true
  Stop:
    - hooks:
        - type: command
          command: "python3 .claude/hooks/decisions/format-command-decision.py"
          once: true
---
# Purpose
Manage the complete deployment lifecycle of the JUDO application including building, starting, stopping, and monitoring services.

## Variables
- `${CLAUDE_COMMAND_ARG}`: The subcommand (build, start, stop, status, clean)

## Workflow

1. **Validate operation** - Run deployment-guard.py to check prerequisites
2. **Execute subcommand** - Delegate to judo-deployment agent with task context
3. **Report results** - Format and display deployment status

### Subcommand Mapping

| User Request | Delegated Task | judo-deployment Agent Task |
|--------------|----------------|---------------------------|
| `build` | `./judo.sh build` | Build project with hot deploy |
| `start` | `./judo.sh start` | Start PostgreSQL, Keycloak, Karaf |
| `stop` | `./judo.sh stop` | Gracefully stop all services |
| `status` | Check running | Verify service health |
| `clean` | `./judo.sh clean` | Clear database and caches |

## Report
Report deployment operation results including:
- Build success/failure with module details
- Service startup status (ports, endpoints)
- Service stop confirmation
- Health check results

---
```

### Command-to-Agent Mapping

| Command | Subagent | Task Context |
|---------|----------|--------------|
| judo-deploy | judo-deployment | { "task": "build\|start\|stop\|status\|clean" } |
| judo-query-model | judo-model-designer | { "task": "query", "query": "${CLAUDE_COMMAND_ARG}" } |
| judo-model-entity | judo-model-designer | { "task": "create-entity", "name": "${CLAUDE_COMMAND_ARG}" } |
| judo-model-documentation | judo-model-designer | { "task": "generate-docs" } |
| judo-backend-operation | judo-backend-developer | { "task": "custom-operation", "name": "${CLAUDE_COMMAND_ARG}" } |
| judo-integration-test | judo-integration-testing | { "task": "create-test", "name": "${CLAUDE_COMMAND_ARG}" } |
| judo-debug-backend | judo-backend-developer | { "task": "debug", "area": "backend" } |
| judo-frontend-hook | judo-frontend-developer | { "task": "create-hook", "name": "${CLAUDE_COMMAND_ARG}" } |
| judo-debug-frontend | judo-frontend-developer | { "task": "debug", "area": "frontend" } |
| judo-extract-ui | judo-frontend-developer | { "task": "extract-ui" } |
| judo-e2e-test | judo-e2e-testing | { "task": "create-test", "name": "${CLAUDE_COMMAND_ARG}" } |
| judo-implement-feature | (orchestrator) | Multi-phase workflow |
| judo-parallel-implement | (orchestrator) | Parallel workflow |
| judo-validate-implementation | (standalone) | Validation checklist |

### Agent Updates Required

The following agents need minor updates to accept task context:

1. **judo-deployment**: Accept `task` parameter for build/start/stop/status/clean
2. **judo-frontend-developer**: Accept `task` and `name` parameters for hook creation
3. **judo-backend-developer**: Accept `task` and `name` parameters for custom operations

## Implementation Strategy

### Phase 1: Core Infrastructure
1. Create new judo-deploy command (merged lifecycle)
2. Update judo-deployment agent to accept task context
3. Create judo-query-model command (wrapper around CLI)
4. Update judo-model-designer to support task delegation

### Phase 2: Backend Commands
1. Refactor judo-backend-operation to delegate to judo-backend-developer
2. Refactor judo-integration-test to delegate to judo-integration-testing
3. Refactor judo-debug-backend to delegate to judo-backend-developer

### Phase 3: Frontend Commands
1. Refactor judo-frontend-hook to delegate to judo-frontend-developer
2. Refactor judo-debug-frontend to delegate to judo-frontend-developer
3. Refactor judo-extract-ui to delegate to judo-frontend-developer

### Phase 4: Consolidation
1. Create judo-model-documentation (merged generate-diagram, generate-docs)
2. Create judo-e2e-test command
3. Update judo-validate-implementation with workflow definition

### Phase 5: Cleanup
1. Remove deprecated commands from fullstack-project.yaml
2. Archive old command files (move to .archive/)
3. Update AGENTS.md to reflect new command structure

## Files Affected

### New Files to Create
- `openspec/changes/refactor-command-workflows/specs/workflow-command-pattern/spec.md`

### Files to Modify
- `.claude/commands/judo-deploy.md.hbs` (new, replaces build/start/stop/status/clean)
- `.claude/commands/judo-query-model.md.hbs` (new pattern)
- `.claude/commands/judo-model-entity.md.hbs` (delegate to judo-model-designer)
- `.claude/commands/judo-model-documentation.md.hbs` (merged)
- `.claude/commands/judo-backend-operation.md.hbs` (delegate)
- `.claude/commands/judo-integration-test.md.hbs` (delegate)
- `.claude/commands/judo-frontend-hook.md.hbs` (delegate)
- `.claude/commands/judo-debug-frontend.md.hbs` (delegate)
- `.claude/commands/judo-extract-ui.md.hbs` (delegate)
- `.claude/commands/judo-e2e-test.md.hbs` (new)
- `.claude/commands/judo-validate-implementation.md.hbs` (workflow definition)
- `.claude/agents/judo-deployment.md.hbs` (accept task context)
- `.claude/agents/judo-frontend-developer.md.hbs` (accept task/name)
- `.claude/agents/judo-backend-developer.md.hbs` (accept task/name)
- `fullstack-project.yaml` (update registrations)

### Files to Remove
- `.claude/commands/judo-build.md.hbs`
- `.claude/commands/judo-start.md.hbs`
- `.claude/commands/judo-stop.md.hbs`
- `.claude/commands/judo-status.md.hbs`
- `.claude/commands/judo-clean.md.hbs`
- `.claude/commands/judo-get-element.md.hbs`
- `.claude/commands/judo-list-entities.md.hbs`
- `.claude/commands/judo-generate-diagram.md.hbs`
- `.claude/commands/judo-generate-docs.md.hbs`

## Rollout Plan

1. Create all new command templates
2. Update agents to accept task context
3. Update fullstack-project.yaml with new registrations
4. Build and test template generation
5. Verify generated project has correct command structure
6. Archive deprecated commands

## Risks and Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Agent task context breaking | High | Test agent delegation before full rollout |
| User confusion from command changes | Medium | Document changes in AGENTS.md |
| Template build failures | Medium | Validate Handlebars syntax for all new templates |
| CLI skill availability | High | Ensure judo-model-cli skill is loaded for model queries |

## Success Criteria

- [ ] All commands use new YAML structure with workflow definition
- [ ] Commands delegate to appropriate subagents via Task tool
- [ ] Deprecated commands removed from fullstack-project.yaml
- [ ] Build succeeds and generates correct command files
- [ ] Documentation (AGENTS.md) updated to reflect new structure
