## ADDED Requirements

**Related specs:** [orchestrator-task-protocol](../orchestrator-task-protocol/spec.md)

### Requirement: Skill definition structure
The `/judospec:research` command SHALL be defined as a flat command file at `.claude/commands/judospec/research.md`.

#### Scenario: Command directory structure
- **WHEN** the template is generated
- **THEN** `.claude/commands/judospec/research.md` SHALL exist
- **THEN** `.claude/scripts/add-spec.py` SHALL exist

#### Scenario: Command frontmatter
- **WHEN** research.md is loaded
- **THEN** frontmatter SHALL include `name: research`
- **THEN** frontmatter SHALL include `disable-model-invocation: true`
- **THEN** frontmatter SHALL include `user-invocable: true`
- **THEN** frontmatter SHALL include `argument-hint: [topic]`
- **THEN** frontmatter SHALL include `disallowedTools: [Read, Write, Edit]` to enforce pure orchestrator behavior

#### Scenario: Command embeds XML rule
- **WHEN** research.md content is loaded
- **THEN** it SHALL include `@.claude/rules/xml-rule.md` for delegation protocol

### Requirement: Skill invocation with topic
The `/judospec:research` skill SHALL accept a topic argument specifying what aspect of the codebase to research.

#### Scenario: User invokes research with topic
- **WHEN** user runs `/judospec:research customer-entity-relationships`
- **THEN** the orchestrator SHALL start researching "customer-entity-relationships"

#### Scenario: User invokes research without topic
- **WHEN** user runs `/judospec:research` without a topic argument
- **THEN** the orchestrator SHALL prompt the user to provide a research topic

### Requirement: Script-based directory and scaffold creation
The command SHALL use add-spec.py script to create output directories and file scaffolds.

#### Scenario: Script invocation
- **WHEN** the command determines output destination
- **THEN** it SHALL invoke `.claude/scripts/add-spec.py` via Bash with appropriate flags
- **THEN** add-spec.py SHALL accept: `--global | --change-id <id> | --new-change` and `--topic <topic>`

#### Scenario: Script creates directory structure
- **WHEN** add-spec.py is invoked with `--change-id customer-research --topic "customer entities"`
- **THEN** add-spec.py SHALL create `judospec/changes/customer-research/` if not exists
- **THEN** add-spec.py SHALL create `judospec/changes/customer-research/research/` subdirectory

#### Scenario: Script creates file scaffolds
- **WHEN** add-spec.py creates directories
- **THEN** it SHALL create `research.md` with section headers (Summary, Domain Research, etc.)
- **THEN** it SHALL create `research/model.md`, `research/backend.md`, `research/frontend.md` with section headers

### Requirement: Change ID format
Auto-generated change IDs SHALL be human-readable slugs derived from the topic.

#### Scenario: Change ID generation
- **WHEN** user runs `/judospec:research --new-change customer entity relationships`
- **THEN** the generated change ID SHALL be a human-readable slug like `customer-entity-relationships`
- **THEN** the slug SHALL use lowercase letters, numbers, and hyphens only

### Requirement: Output destination flags
The skill SHALL support flags to predefine where research output goes.

#### Scenario: Global flag specified
- **WHEN** user runs `/judospec:research --global <topic>`
- **THEN** research output SHALL go to `judospec/research/` (project-level)
- **THEN** the skill SHALL NOT prompt about destination

#### Scenario: New change flag specified
- **WHEN** user runs `/judospec:research --new-change <topic>`
- **THEN** the skill SHALL create a new change with auto-generated slug ID from topic
- **THEN** research output SHALL go to `judospec/changes/<new-id>/research/`
- **THEN** the skill SHALL NOT prompt about destination

#### Scenario: Change flag with ID specified
- **WHEN** user runs `/judospec:research --change <id> <topic>`
- **THEN** research output SHALL go to `judospec/changes/<id>/research/`
- **THEN** the skill SHALL NOT prompt about destination

### Requirement: Read current change from state.md
The skill SHALL read `judospec/state.md` to determine the current active change.

#### Scenario: State has active change
- **WHEN** `judospec/state.md` contains a current change ID
- **THEN** the skill SHALL use that change ID for output destination
- **THEN** research output SHALL go to `judospec/changes/<id>/research/`

#### Scenario: State has no active change and no flag provided
- **WHEN** `judospec/state.md` has no current change ID
- **WHEN** user did not provide `--global`, `--new-change`, or `--change` flag
- **THEN** the skill SHALL prompt the user to choose:
  - "Create new change" → creates change, outputs to `judospec/changes/<new-id>/`
  - "Global research" → outputs to `judospec/research/` (project-level)

### Requirement: Global research output location
Global research SHALL be stored at the project level, not tied to any change.

#### Scenario: Global research files created
- **WHEN** research destination is global (via flag or user choice)
- **THEN** domain files SHALL exist at `judospec/research/<domain>.md`
- **THEN** aggregate file SHALL exist at `judospec/research.md`

#### Scenario: Global research appends
- **WHEN** global research already exists from a previous run
- **THEN** new research SHALL append to existing findings (not replace)
- **THEN** each research session SHALL be timestamped using ISO 8601 format (e.g., `2026-01-28T14:30:00Z`)

### Requirement: Change-specific research output location
Change-specific research SHALL be stored within the change directory.

#### Scenario: Change research files created
- **WHEN** research destination is a specific change
- **THEN** domain files SHALL exist at `judospec/changes/<id>/research/<domain>.md`
- **THEN** aggregate file SHALL exist at `judospec/changes/<id>/research.md`

### Requirement: Append mode for existing research
The skill SHALL prompt user for append mode when research already exists for the target destination.

#### Scenario: Research already exists
- **WHEN** the skill targets a destination that already has research.md
- **THEN** the skill SHALL prompt user to choose:
  - "Append" → add new timestamped section to existing research
  - "Merge" → integrate new findings into existing sections
  - "Replace" → overwrite existing research entirely

### Requirement: Project content detection
The skill SHALL detect what content exists in the project before delegating to researchers.

#### Scenario: Detect model content
- **WHEN** the skill checks for model content
- **THEN** it SHALL look for files matching `model/*.model` pattern
- **THEN** it SHALL report whether model entities exist

#### Scenario: Detect backend customizations
- **WHEN** the skill checks for backend content
- **THEN** it SHALL look for interceptors in `application/**/interceptors/`
- **THEN** it SHALL look for custom services in `application/**/services/`
- **THEN** it SHALL look for custom hooks in `application/**/hooks/`
- **THEN** it SHALL report whether backend customizations exist

#### Scenario: Detect frontend customizations
- **WHEN** the skill checks for frontend content
- **THEN** it SHALL look for custom components in `frontend/src/components/`
- **THEN** it SHALL look for custom hooks in `frontend/src/hooks/`
- **THEN** it SHALL report whether frontend customizations exist

### Requirement: Empty project handling
The skill SHALL handle empty/new projects by prompting user for functional spec path.

#### Scenario: Empty project research
- **WHEN** project content detection finds no model, backend, or frontend customizations
- **THEN** the skill SHALL NOT spawn any domain researchers
- **THEN** the skill SHALL prompt user for functional specification path
- **THEN** the skill SHALL read the functional specification from provided path
- **THEN** the skill SHALL produce research.md summarizing the functional spec

#### Scenario: Empty project without functional spec
- **WHEN** project is empty AND user does not provide functional spec path
- **THEN** the skill SHALL produce research.md noting "No existing code or functional spec to research"
- **THEN** the skill SHALL suggest user provide a functional spec or add code first

### Requirement: Conditional domain researcher spawning
The skill orchestrator SHALL only spawn researchers for domains that have content.

#### Scenario: Spawn model researcher when model exists
- **WHEN** project content detection finds model files
- **THEN** the orchestrator SHALL spawn `judo-model-researcher` agent
- **THEN** the agent SHALL receive the research topic

#### Scenario: Spawn backend researcher when customizations exist
- **WHEN** project content detection finds interceptors, services, or hooks
- **THEN** the orchestrator SHALL spawn `judo-backend-researcher` agent
- **THEN** the agent SHALL receive the research topic

#### Scenario: Spawn frontend researcher when customizations exist
- **WHEN** project content detection finds custom components or hooks
- **THEN** the orchestrator SHALL spawn `judo-frontend-researcher` agent
- **THEN** the agent SHALL receive the research topic

#### Scenario: Skip researcher when domain is empty
- **WHEN** project content detection finds no content for a domain
- **THEN** the orchestrator SHALL NOT spawn that domain's researcher
- **THEN** the orchestrator SHALL note the domain was skipped in research.md

### Requirement: Parallel spawning of applicable researchers
The skill SHALL spawn all applicable domain researchers in parallel using the Task tool.

#### Scenario: Multiple researchers spawned in parallel
- **WHEN** multiple domains have content (e.g., model and backend)
- **THEN** the orchestrator SHALL spawn applicable researchers concurrently in a single Task tool call
- **THEN** all spawned agents SHALL receive the same research topic

#### Scenario: Wait for all spawned researchers
- **WHEN** domain researchers are spawned
- **THEN** the orchestrator SHALL wait for all spawned researchers to complete before aggregation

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

#### Scenario: Aggregation structure
- **WHEN** the summarizer creates research.md
- **THEN** it SHALL include a Summary section with high-level overview
- **THEN** it SHALL include links to each domain file (e.g., `[Model Research](research/model.md)`)
- **THEN** it SHALL include key findings extracted from each domain
- **THEN** it SHALL note which domains were skipped due to no content

### Requirement: Partial failure handling
The skill SHALL handle partial researcher failures gracefully.

#### Scenario: Some researchers succeed, some fail
- **WHEN** some spawned researchers complete successfully and others return error status
- **THEN** the skill SHALL proceed with aggregation using successful results
- **THEN** research.md SHALL note failed domains with error reason
- **THEN** the skill SHALL print the error for user visibility

#### Scenario: Failed researcher with delegate_to self
- **WHEN** a researcher returns `<agent_result>` with `status=error` and `delegate_to` pointing to itself
- **THEN** the skill MAY automatically retry that researcher
- **THEN** the skill SHALL print the error before retrying

#### Scenario: All researchers fail
- **WHEN** all spawned researchers return error status
- **THEN** the skill SHALL NOT create research.md
- **THEN** the skill SHALL report failure with all error details

### Requirement: State tracking integration
The skill SHALL update the JUDOSPEC state to reflect research phase progress.

#### Scenario: State updated on research start
- **WHEN** research skill begins execution
- **THEN** `judospec/state.md` SHALL be updated to indicate research phase is in progress
- **THEN** `judospec/state.md` SHALL record the output destination (global or change ID)

#### Scenario: State updated on research completion
- **WHEN** aggregation is complete
- **THEN** `judospec/state.md` SHALL be updated to indicate research phase is complete

### Requirement: Task Management Protocol enforcement
The skill SHALL use Claude Code's task management tools (TaskCreate, TaskUpdate, TaskList) to orchestrate workflow execution with explicit state tracking.

#### Scenario: Orchestrator creates task list before execution
- **WHEN** the `/judospec:research` skill is invoked
- **THEN** the orchestrator's FIRST ACTION SHALL be to call `TaskCreate` for all workflow steps
- **THEN** the orchestrator SHALL NOT execute any workflow step before tasks are created
- **THEN** task creation SHALL happen sequentially (one TaskCreate call per task)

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

#### Scenario: Task state transitions during execution
- **WHEN** the orchestrator begins work on a task
- **THEN** it SHALL call `TaskUpdate` with `status: "in_progress"` BEFORE starting work
- **WHEN** the orchestrator completes a task successfully
- **THEN** it SHALL call `TaskUpdate` with `status: "completed"` AFTER verifying output

#### Scenario: Task list refresh between tasks
- **WHEN** the orchestrator completes a task
- **THEN** it SHALL call `TaskList` to refresh the view of remaining work
- **THEN** it SHALL identify the next `pending` task and continue execution

#### Scenario: Completion requirement enforcement
- **WHEN** the orchestrator executes the workflow
- **THEN** it SHALL NOT stop execution until ALL tasks show `status: "completed"`
- **THEN** the workflow SHALL be considered complete only when `TaskList` shows all tasks completed

#### Scenario: Blocked task handling
- **WHEN** a task cannot proceed due to a blocker
- **THEN** the orchestrator SHALL keep the task as `in_progress`
- **THEN** the orchestrator MAY create a new task describing the blocker if needed
- **THEN** the orchestrator SHALL NOT mark the task as `completed` if work is incomplete
