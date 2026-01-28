# Workflow Command Pattern

## ADDED Requirements

### Requirement: Command YAML Structure
All commands MUST use the standard YAML frontmatter structure with required fields.

**Details:**
- `name`: Command identifier in kebab-case
- `description`: Brief description shown in help
- `argument-hint`: Syntax guide for arguments
- `disable-model-invocation`: Must be `false` for delegating commands
- `user-invocable`: `true` for user commands, `false` for internal
- `allowed-tools`: Minimal tool set required for the command
- `model`: Must be `inherit` to use user's model
- `context`: Must be `fork` for isolated execution
- `agent`: Domain-specific agent to delegate to
- `hooks`: PreToolUse, PostToolUse, and Stop hooks

#### Scenario: New command has valid YAML structure
**Given** a new command file `.claude/commands/judo-deploy.md.hbs`
**When** the YAML frontmatter is parsed
**Then** all required fields must be present and valid
- `name: judo-deploy`
- `description: Manage application deployment lifecycle...`
- `argument-hint: [build|start|stop|status|clean]`
- `disable-model-invocation: false`
- `user-invocable: true`
- `allowed-tools` includes `Task, Bash, AskUserQuestion`
- `model: inherit`
- `context: fork`
- `agent: judo-deployment`

---

### Requirement: Workflow Definition
All commands MUST include a `## Workflow` section documenting the sequence of operations.

#### Scenario: Command defines workflow steps
**Given** a command with YAML frontmatter
**When** the command body is processed
**Then** it must include a `## Workflow` section with:
1. Validation steps (PreToolUse hooks)
2. Execution steps (agent delegation)
3. Reporting steps (output formatting)

---

### Requirement: Agent Delegation
Commands MUST delegate work to domain-specific agents via the Task tool.

#### Scenario: Command delegates to appropriate agent
**Given** a user invokes `/judo-deploy build`
**When** the command is processed
**Then** it must call `Task` tool with:
- `subagent_type: judo-deployment`
- `prompt` containing the task context
- `context: fork`

**Related Capabilities:**
- [judo-deployment-agent](../judo-deployment-agent/spec.md)
- [judo-model-designer-agent](../judo-model-designer-agent/spec.md)
- [judo-frontend-developer-agent](../judo-frontend-developer-agent/spec.md)
- [judo-backend-developer-agent](../judo-backend-developer-agent/spec.md)

---

### Requirement: Subcommand Mapping
Commands with multiple operations MUST define subcommand mappings in a table.

#### Scenario: Lifecycle command maps subcommands
**Given** a `/judo-deploy` command
**When** user provides subcommand argument
**Then** it must map to specific tasks:

| User Input | Agent Task | Description |
|------------|------------|-------------|
| `build` | Build project | Compile and hot-deploy |
| `start` | Start services | Start PostgreSQL, Keycloak, Karaf |
| `stop` | Stop services | Gracefully shutdown |
| `status` | Check health | Verify running services |
| `clean` | Clean resources | Clear database and caches |

---

### Requirement: Hook Configuration
Commands MUST configure appropriate hooks for guard, logging, and cleanup.

#### Scenario: Command has guard and logging hooks
**Given** a command YAML frontmatter
**When** hooks are configured
**Then** PreToolUse must include:
- Guard script for pre-condition validation
- Once: true to run once per invocation

**And** PostToolUse must include:
- Logger script for audit trail
- Once: true to run after execution

**And** Stop hook must include:
- Decision formatter for final output

---

### Requirement: Direct .model Access Prohibited
Commands MUST NOT use Read tool or Python scripts to access .model files directly.

#### Scenario: Model query command delegates to agent
**Given** a `/judo-query-model` command
**When** user requests model information
**Then** the command must delegate to `judo-model-designer` agent
**And** must NOT execute:
- `python3 agent-docs/model/model_interrogator.py`
- `grep` or `cat` on `.model` files
- Direct XML parsing

**Instead** it must use:
- Task tool to call judo-model-designer
- judo-model-cli skill for query operations (via `Use Skill(judo-model-cli)`)

**For CLI patterns, see:** Use Skill(judo-model-cli) for available query and mutation operations.

---

### Requirement: Skill-Based Documentation Pattern
Commands that require domain-specific documentation MUST reference Skills instead of inline documentation.

**Skill Generation:**
- agent-docs from `agent-docs/` directory ARE generated as skills in `.claude/skills/`
- Each agent-docs folder becomes a skill with subfiles as documentation
- Example path: `/home/botond/mlszksz-platform/.claude/skills/` shows generated skills:
  - `judo-backend-docs/` - Backend development documentation
  - `judo-deployment-docs/` - Deployment documentation
  - `judo-frontend-docs/` - Frontend development documentation
  - `judo-model-docs/` - Model documentation
  - `judo-integration-testing-docs/` - Integration testing documentation
  - `judo-e2e-testing-docs/` - E2E testing documentation
  - `judo-domain-docs/` - Domain documentation
  - `judo-model-cli/` - CLI tool documentation

**Skill Invocation in Commands:**
When a command needs to reference documentation (not execute), it MUST use the wording:
- `Use Skill(judo-backend-docs)` - Reference backend documentation
- `Use Skill(judo-deployment-docs)` - Reference deployment documentation
- `Use Skill(judo-frontend-docs)` - Reference frontend documentation
- `Use Skill(judo-model-cli)` - Reference CLI tool documentation

#### Scenario: Command references skill documentation
**Given** a command that needs to provide documentation to the user
**When** the command references domain-specific guidance
**Then** it MUST use the `Use Skill(skill-name)` wording
**And** MUST NOT inline documentation content

**Example:**
```yaml
## Workflow
1. Validate - Run deployment guard
2. Execute - Delegate to judo-deployment agent
3. Reference - Use Skill(judo-deployment-docs) for deployment patterns
```

---

### Requirement: Command Consolidation
Related lifecycle commands MUST be consolidated into unified commands.

#### Scenario: Separate lifecycle commands are merged
**Given** existing commands: `/judo-build`, `/judo-start`, `/judo-stop`, `/judo-status`, `/judo-clean`
**When** the refactoring is complete
**Then** they MUST be replaced by single `/judo-deploy` command
**And** subcommands handle all previous functionality

---

### Requirement: Task Context Pattern
Agents MUST accept task context via parameters passed in Task tool prompt.

#### Scenario: Agent receives task context
**Given** a command calls Task tool for judo-deployment
**When** the prompt is processed
**Then** it must include task type and options:
```
Execute deployment task: build
Options: quick=false, clean=false
```

**Related Capabilities:**
- [judo-deployment-agent](../judo-deployment-agent/spec.md) - Task contract definition
- [judo-model-designer-agent](../judo-model-designer-agent/spec.md) - Task contract definition

---

### Requirement: Report Section
Commands MUST include a `## Report` section documenting output format and next steps.

#### Scenario: Command documents report format
**Given** a command body
**When** execution completes
**Then** the Report section MUST:
- Describe what information is returned
- Explain how results are formatted
- Provide success/failure indicators
- Reference relevant skills using `Use Skill(skill-name)` for additional guidance

**Example:**
```markdown
## Report
Report deployment results including:
- Build success/failure with module details
- Service startup status (ports, endpoints)
- For detailed patterns, see: Use Skill(judo-deployment-docs)
```

---

### Requirement: fullstack-project.yaml Registration
New commands MUST be registered in fullstack-project.yaml with correct template configuration.

#### Scenario: New command is registered
**Given** a new command file `.claude/commands/judo-deploy.md.hbs`
**When** fullstack-project.yaml is processed
**Then** it must include registration:
```yaml
- name: .claude/commands/judo-deploy.md
  pathExpression: "'.claude/commands/judo-deploy.md'"
  templateName: .claude/commands/judo-deploy.md.hbs
  actorTypeBased: false
```

---

## MODIFIED Requirements

### Requirement: Existing Command Structure
**Modified:** Commands that previously executed directly MUST now use YAML frontmatter with agent delegation.

Commands that previously used direct execution with bash scripts MUST be refactored to include YAML frontmatter with `agent` field set to the appropriate domain-specific agent.

#### Scenario: Refactoring judo-build to judo-deploy
**Given** the original `/judo-build` command that executed `./judo.sh build` directly
**When** it is refactored to the new pattern
**Then** the command MUST:
- Include YAML frontmatter with `agent: judo-deployment`
- Replace direct bash execution with Task tool call
- Include a Workflow section documenting the delegation

**Previously:**
```markdown
# Build Project
Build the JUDO project with various options...

## Task
./judo.sh build
```

**Now:**
```yaml
---
name: judo-deploy
description: Manage application deployment lifecycle...
agent: judo-deployment
---
# Purpose
Manage the complete deployment lifecycle...

## Workflow
1. Validate - Run deployment guard
2. Execute - Delegate to judo-deployment
3. Report - Format deployment results
```

---

### Requirement: Agent Task Contract
**Modified:** Agents that previously had implicit task handling MUST now accept explicit task context via Task tool prompts.

Agents MUST document their accepted task types and process them according to the task context pattern.

#### Scenario: judo-model-designer accepts explicit tasks
**Given** the `judo-model-designer` agent
**When** a command delegates via Task tool with task context
**Then** the agent MUST:
- Accept task type in the prompt (query, create-entity, generate-docs)
- Process the task using judo-model-cli
- Return results in the expected format

**Previously:**
```yaml
---
name: judo-model-designer
description: Execute model mutations...
---
You are the model designer...
```

**Now:**
```yaml
---
name: judo-model-designer
description: Execute model mutations using CLI...
skills: judo-model-cli
---
You are the model designer. Accept task context:
- query: Execute model query via CLI (see Use Skill(judo-model-cli))
- create-entity: Create new entity using judo_cli
- generate-docs: Generate documentation from model (see Use Skill(judo-model-docs))
```

---

## REMOVED Requirements

- **Direct Model File Access** (from judo-get-element.md.hbs): Commands must NOT access .model files directly
- **Separate Lifecycle Commands** (from judo-build.md.hbs, judo-start.md.hbs, etc.): Individual build/start/stop/status/clean commands removed
- **Direct Python Script Execution** (from judo-extract-ui.md.hbs, judo-generate-docs.md.hbs): Commands executing Python scripts directly removed
