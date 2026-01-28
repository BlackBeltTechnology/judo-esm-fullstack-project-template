# Design: Workflow-Based Command Architecture

## Overview

This document captures the architectural decisions for the command refactoring effort, explaining *why* specific patterns were chosen and the trade-offs involved.

## Core Design Principles

### 1. Agent Delegation Over Direct Execution

**Decision:** Commands should delegate work to domain-specific agents rather than executing directly.

**Rationale:**
- **Consistency**: Agents have established patterns, hooks, and logging
- **Maintainability**: Changes to business logic stay in agents, not duplicated in commands
- **Reusability**: Agents can be called from multiple contexts
- **Observability**: Agents have standardized logging and guard scripts

**Trade-off:**
- Adds one level of indirection (slight performance cost)
- Requires agents to accept task context parameters

**Alternative Considered:** Keep direct execution in commands
- Rejected because it would duplicate agent logic and break consistency

### 2. Unified Lifecycle Command

**Decision:** Merge build/start/stop/status/clean into single `judo-deploy` command with subcommands.

**Rationale:**
- **Cohesion**: These are all deployment lifecycle operations
- **Discovery**: Users find related operations together
- **Simplicity**: One command to learn, multiple actions
- **Extensibility**: Easy to add new lifecycle operations

**Trade-off:**
- Users must learn subcommand syntax
- Migration path for existing scripts

**Alternative Considered:** Keep separate commands
- Rejected due to fragmented lifecycle management

### 3. Model Access via CLI Only

**Decision:** Remove direct .model file access; all model operations via judo-model-designer agent.

**Rationale:**
- **Abstraction**: Hides XML complexity behind CLI interface
- **Correctness**: CLI validates operations before execution
- **Consistency**: All model tools use same access pattern
- **Future-proof**: CLI can evolve without breaking XML parsing

**Trade-off:**
- Slightly slower for simple queries (process spawn overhead)
- Requires CLI to be installed and working

**Alternative Considered:** Allow Read tool on .model files
- Rejected because XML parsing is error-prone and not validated

### 4. Workflow Definition in Commands

**Decision:** Each command specifies its workflow as a sequence of subagent calls.

**Rationale:**
- **Clarity**: Users see what happens under the hood
- **Auditability**: Workflow steps are documented
- **Modularity**: Steps can be extracted or modified
- **Testing**: Each step can be independently verified

**Format:**
```yaml
## Workflow
1. **Validate** - Pre-conditions and guards
2. **Execute** - Primary task delegation
3. **Report** - Result formatting
```

### 5. Task Context Pattern

**Decision:** Agents accept task context via parameters passed to Task tool.

**Pattern:**
```yaml
Task:
  subagent_type: judo-deployment
  prompt: "Execute deployment task: ${CLAUDE_COMMAND_ARG}"
  context: fork
```

**Rationale:**
- **Type safety**: Context is validated by agent
- **Flexibility**: Different tasks use same agent
- **Traceability**: Task type is recorded in logs

## YAML Structure Decisions

### Command Metadata Fields

| Field | Value | Rationale |
|-------|-------|-----------|
| `name` | kebab-case | Claude Code convention |
| `description` | Short description | Shown in command help |
| `argument-hint` | Syntax guide | User guidance |
| `user-invocable` | true/false | Access control |
| `allowed-tools` | Minimal set | Security principle |
| `model` | inherit | Use user's model |
| `context` | fork | Isolated execution |
| `agent` | judo-* | Delegation target |

### Hook Configuration

**PreToolUse Hook:**
- Guards that verify pre-conditions
- Run once per command invocation
- Examples: deployment-guard, model-guard

**PostToolUse Hook:**
- Logging and audit trails
- Run after tool execution
- Examples: command-logger, decision-formatter

**Stop Hook:**
- Cleanup and final formatting
- Run on command completion
- Examples: format-command-decision

## Agent Task Contract

### judo-deployment Tasks

```typescript
type DeploymentTask =
  | { type: 'build'; options?: 'quick' | 'clean' | 'reckless' }
  | { type: 'start'; options?: 'clean' | 'no-keycloak' }
  | { type: 'stop' }
  | { type: 'status' }
  | { type: 'clean'; scope: 'database' | 'all' }
```

### judo-model-designer Tasks

```typescript
type ModelTask =
  | { type: 'query'; query: string; select?: string }
  | { type: 'create-entity'; name: string; attributes: Attribute[] }
  | { type: 'create-operation'; name: string; target: string }
  | { type: 'generate-docs' }
```

### judo-frontend-developer Tasks

```typescript
type FrontendTask =
  | { type: 'create-hook'; hookType: HookType; name: string }
  | { type: 'debug'; area: 'build' | 'runtime' | 'hooks' }
  | { type: 'extract-ui' }
```

## Error Handling Strategy

### Guard Failure
If PreToolUse guard fails:
1. Report failure reason to user
2. Suggest remediation steps
3. Do not execute command

### Subagent Failure
If delegated agent fails:
1. Capture agent output
2. Format as command failure
3. Provide agent-specific troubleshooting

### Partial Success
If some steps succeed:
1. Report what completed
2. Report what failed
3. Offer retry for failed steps

## Migration Strategy

### Backward Compatibility
- Old command names will be aliased to new commands
- Example: `/judo-build quick` → `/judo-deploy build`

### Deprecation Period
- Old commands show deprecation warning for 30 days
- After period, old commands return error with migration guide

### Documentation Update
- AGENTS.md updated to list new commands
- Old commands documented as deprecated aliases
- Examples updated to use new command names

## Testing Strategy

### Template Validation
1. Build template and generate project
2. Verify command files have correct YAML structure
3. Validate Handlebars templates render correctly

### Functional Testing
1. Create test project from generated template
2. Invoke each new command
3. Verify delegation to correct agent
4. Verify workflow steps execute

### Integration Testing
1. Test command chaining (e.g., deploy build + deploy start)
2. Test error handling (invalid arguments, failed guards)
3. Test parallel execution (where applicable)
