## ADDED Requirements

### Requirement: Phase column in registry
The registry SHALL store the current workflow phase in the `active_phase` column.

#### Scenario: Default phase value
- **WHEN** a new change record is created
- **THEN** active_phase defaults to `idle`

#### Scenario: Valid phase values
- **WHEN** active_phase is set
- **THEN** it contains one of: `idle`, `proposal`, `apply`, `research`, `verify`, `archived`

### Requirement: Command column in registry
The registry SHALL store the last executed command in the `last_command` column.

#### Scenario: Command storage
- **WHEN** a JUDOSPEC command completes
- **THEN** the full command string is stored in last_command
- **AND** includes all arguments and flags

### Requirement: Phase derivation rules
The system SHALL derive phase from command patterns according to defined rules.

#### Scenario: Proposal phase
- **WHEN** command matches `/judospec:proposal*`
- **THEN** active_phase is set to `proposal`

#### Scenario: Apply phase
- **WHEN** command matches `/judospec:apply*`
- **THEN** active_phase is set to `apply`

#### Scenario: Research phase
- **WHEN** command matches `/judospec:research*`
- **THEN** active_phase is set to `research`

#### Scenario: Verify phase
- **WHEN** command matches `/judospec:verify*`
- **THEN** active_phase is set to `verify`

#### Scenario: Archive completion
- **WHEN** command matches `/judospec:archive*`
- **THEN** active_phase is set to `archived`

#### Scenario: Unknown command
- **WHEN** command doesn't match any JUDOSPEC pattern
- **THEN** active_phase is set to `idle`

### Requirement: Context restoration format
The resume command SHALL inject phase context using a structured format.

#### Scenario: Context injection content
- **WHEN** session state is being restored
- **THEN** the system injects a message containing:
  - Active phase identifier
  - Last command string
  - Instruction to resume execution

#### Scenario: Context message format
- **WHEN** phase context is injected
- **THEN** the message follows this structure:
```
**CONTEXT RESTORATION**
This change was in the **<PHASE>** phase.
Last command: `<command>`

Resume execution of pending tasks as if the command was just issued.
Adopt the responsibilities of the <PHASE> phase protocol.
```

### Requirement: Phase-specific behavior guidance
The context restoration SHALL include phase-appropriate behavioral guidance.

#### Scenario: Proposal phase guidance
- **WHEN** restored phase is `proposal`
- **THEN** context includes: "Focus on documentation and specification writing"

#### Scenario: Apply phase guidance
- **WHEN** restored phase is `apply`
- **THEN** context includes: "Focus on code implementation and testing"

#### Scenario: Research phase guidance
- **WHEN** restored phase is `research`
- **THEN** context includes: "Focus on investigation and analysis"

### Requirement: Phase update atomicity
Phase and command updates SHALL be atomic with other registry updates.

#### Scenario: Concurrent phase update
- **WHEN** the indexer hook updates phase and session_uuid
- **THEN** both updates occur in a single transaction
- **AND** partial updates are not possible
