## ADDED Requirements

### Requirement: Orchestrator role identification
Any command skill that orchestrates multi-step workflows SHALL identify itself as an ORCHESTRATOR and use task management tools.

#### Scenario: Orchestrator identification in command file
- **WHEN** a command skill has an "Orchestrator Instructions" section with multiple steps
- **THEN** it SHALL include a "Task Management Protocol" section before the instructions
- **THEN** it SHALL include the statement: "CRITICAL: You are an ORCHESTRATOR. You must use task management tools to track workflow progress."

### Requirement: Task creation before execution
Orchestrator skills SHALL create a complete task list before executing any workflow step.

#### Scenario: First action is task creation
- **WHEN** an orchestrator skill is invoked
- **THEN** the orchestrator's FIRST ACTION SHALL be to call `TaskCreate` for ALL workflow steps
- **THEN** the orchestrator SHALL NOT execute any workflow logic before tasks are created
- **THEN** task creation SHALL be marked as "NOT optional"

#### Scenario: Task list completeness
- **WHEN** the orchestrator creates tasks
- **THEN** every step from "Orchestrator Instructions" SHALL have a corresponding task
- **THEN** each task SHALL include:
  - `subject`: Brief imperative title (e.g., "Parse command arguments")
  - `description`: What needs to be done including acceptance criteria
  - `activeForm`: Present continuous form for spinner display (e.g., "Parsing arguments")

### Requirement: Task state management
Orchestrators SHALL maintain accurate task state throughout execution.

#### Scenario: Starting a task
- **WHEN** the orchestrator begins work on a task
- **THEN** it SHALL call `TaskUpdate` with `status: "in_progress"` BEFORE beginning work
- **THEN** the spinner SHALL display the task's `activeForm`

#### Scenario: Completing a task
- **WHEN** the orchestrator finishes a task
- **THEN** it SHALL verify the task output is correct
- **THEN** it SHALL call `TaskUpdate` with `status: "completed"` ONLY after verification
- **THEN** it SHALL NOT mark tasks as completed if:
  - Tests are failing
  - Implementation is partial
  - Unresolved errors occurred
  - Required files/dependencies couldn't be found

#### Scenario: Blocked tasks
- **WHEN** a task cannot proceed due to a blocker
- **THEN** the orchestrator SHALL keep the task as `in_progress`
- **THEN** the orchestrator MAY create a new task describing the blocker
- **THEN** the orchestrator SHALL NOT mark the task as `completed`

### Requirement: Context refresh between tasks
Orchestrators SHALL refresh their view of the task list between tasks.

#### Scenario: Task list refresh
- **WHEN** the orchestrator completes a task
- **THEN** it SHALL call `TaskList` to see remaining work
- **THEN** it SHALL identify the next `pending` task
- **THEN** it SHALL continue execution with that task

### Requirement: Completion enforcement
Orchestrators SHALL NOT stop until all tasks are complete.

#### Scenario: Workflow completion check
- **WHEN** the orchestrator executes the workflow
- **THEN** it SHALL NOT stop execution until ALL tasks show `status: "completed"`
- **THEN** the workflow SHALL only be considered complete when `TaskList` shows all tasks completed
- **THEN** the command file SHALL include the statement: "DO NOT STOP until ALL tasks are marked as completed"

#### Scenario: Loop until done pattern
- **WHEN** the orchestrator finishes a task
- **THEN** it SHALL follow this loop:
  1. Call `TaskList` to see remaining work
  2. Find the next `pending` task
  3. Continue execution
- **THEN** the loop SHALL only exit when no `pending` tasks remain

### Requirement: Standard protocol template
A reusable Task Management Protocol template SHALL be available for command files.

#### Scenario: Protocol template structure
- **WHEN** a new orchestrator command is created
- **THEN** it SHALL include this protocol section structure:
  ```
  ## Task Management Protocol
  > **CRITICAL: You are an ORCHESTRATOR...**

  ### Initialization Requirement
  **Before executing ANY step**, you MUST call `TaskCreate`...

  ### State Management Rules
  1. **Starting a task**: Call `TaskUpdate` with `status: "in_progress"`...
  2. **Completing a task**: Call `TaskUpdate` with `status: "completed"`...
  3. **Blocked tasks**: ...
  4. **Context refresh**: Call `TaskList` periodically...

  ### Completion Requirement
  **DO NOT STOP** until ALL tasks are marked as `completed`.
  ```

#### Scenario: Task list customization per command
- **WHEN** a command implements the protocol
- **THEN** the task list SHALL be customized to match that command's specific workflow steps
- **THEN** the task subjects SHALL match the step names from "Orchestrator Instructions"
- **THEN** the task descriptions SHALL capture the step's acceptance criteria

### Requirement: IndyDevDan Anti-Hype pattern alignment
The protocol SHALL follow the "Plan, Then Build" philosophy from IndyDevDan's approach.

#### Scenario: Separation of concerns
- **WHEN** an orchestrator skill operates
- **THEN** it SHALL operate in two distinct modes:
  - **Architect Mode**: Break the problem into atomic tasks (TaskCreate phase)
  - **Builder Mode**: Execute one task at a time with state tracking
- **THEN** the modes SHALL NOT be mixed (all tasks created before any execution)

#### Scenario: Self-validation pattern
- **WHEN** the orchestrator completes work on a task
- **THEN** it SHALL validate the output before marking complete
- **THEN** validation failure SHALL result in:
  - Task remains `in_progress`, OR
  - Task marked as `blocked` with new task for resolution
- **THEN** validation success SHALL result in `TaskUpdate` with `status: "completed"`
