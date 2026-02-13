## ADDED Requirements

### Requirement: Docwriter template integration
The docwriter skill SHALL include the Task Management Protocol template in all generated commands.

#### Scenario: Command template includes protocol
- **WHEN** docwriter generates a command file
- **THEN** the output SHALL include the complete Task Management Protocol section
- **THEN** the protocol SHALL include placeholder tasks derived from the command's workflow steps

#### Scenario: Placeholder task format
- **WHEN** docwriter generates the Task Management Protocol section
- **THEN** it SHALL include numbered placeholder tasks in the Initialization Requirement
- **THEN** each placeholder SHALL show the required fields: `subject`, `description`, `activeForm`
- **THEN** placeholders SHALL be formatted to match the actual task structure

#### Scenario: Docwriter validator enforces protocol
- **WHEN** docwriter's validator.py validates a command file
- **THEN** it SHALL verify Task Management Protocol section exists
- **THEN** it SHALL verify all three subsections exist (Initialization, State Management, Completion)
- **THEN** validation failure SHALL block the write with actionable error message
