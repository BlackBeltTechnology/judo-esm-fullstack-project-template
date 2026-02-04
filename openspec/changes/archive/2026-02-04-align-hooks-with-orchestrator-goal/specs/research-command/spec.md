## MODIFIED Requirements

### Requirement: Skill definition structure
The `/judospec:research` command SHALL be defined as a flat command file at `.claude/commands/judospec/research.md`.

#### Scenario: Command frontmatter
- **WHEN** research.md is loaded
- **THEN** frontmatter SHALL include `name: research`
- **THEN** frontmatter SHALL include `disable-model-invocation: true`
- **THEN** frontmatter SHALL include `user-invocable: true`
- **THEN** frontmatter SHALL include `argument-hint: [topic]`
- **THEN** frontmatter SHALL include `disallowedTools: [Read, Write, Edit]` to enforce pure orchestrator behavior

### Requirement: Task Management Protocol enforcement
The skill SHALL use Claude Code's task management tools (TaskCreate, TaskUpdate, TaskList) to orchestrate workflow execution with explicit state tracking.

#### Scenario: Task list reflects workflow steps
- **WHEN** the orchestrator creates the task list
- **THEN** it SHALL create exactly 8 tasks corresponding to workflow steps:
  1. "Parse command arguments"
  2. "Determine output destination"
  3. "Check for existing research"
  4. "Run setup script"
  5. "Detect project content"
  6. "Spawn domain researchers"
  7. "Spawn research summarizer"
  8. "Display completion summary"
- **THEN** each task SHALL include `subject`, `description`, and `activeForm` fields

### Requirement: Parallel spawning of applicable researchers
The skill SHALL spawn all applicable domain researchers in parallel using the Task tool.

#### Scenario: Researcher prompts use file references
- **WHEN** spawning a domain researcher
- **THEN** the prompt SHALL use `@` file reference syntax instead of reading file content
- **THEN** model-researcher SHALL receive: topic and output path only
- **THEN** backend-researcher SHALL receive: topic, output path, and `@research/model.md` for entity context
- **THEN** frontend-researcher SHALL receive: topic, output path, and `@research/model.md` for entity context
- **THEN** the orchestrator SHALL NOT read any artifact files directly

### Requirement: Skill-level aggregation
The skill SHALL delegate aggregation to the `judo-research-summarizer` agent instead of performing it directly.

#### Scenario: Spawn summarizer after researchers complete
- **WHEN** all domain researchers have completed successfully
- **THEN** the orchestrator SHALL spawn `judo-research-summarizer` agent
- **THEN** the summarizer prompt SHALL include ONLY the relevant file references:
  - `@<destination>/research/model.md` (if model researcher ran)
  - `@<destination>/research/backend.md` (if backend researcher ran)
  - `@<destination>/research/frontend.md` (if frontend researcher ran)
- **THEN** the orchestrator SHALL NOT read or aggregate files itself

#### Scenario: Orchestrator cannot read or write files
- **WHEN** the research command executes
- **THEN** the Read tool SHALL be blocked by disallowedTools
- **THEN** the Write tool SHALL be blocked by disallowedTools
- **THEN** the Edit tool SHALL be blocked by disallowedTools
- **THEN** all file operations SHALL be delegated to subagents

## REMOVED Requirements

### Requirement: Aggregate after researchers complete
**Reason**: Aggregation is now delegated to `judo-research-summarizer` agent to maintain minimal orchestrator context.
**Migration**: The orchestrator spawns `judo-research-summarizer` instead of reading and aggregating files directly.
