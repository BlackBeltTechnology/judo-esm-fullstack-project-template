## Requirements

### Requirement: JUDOSPEC commands SHALL declare disallowedTools

All JUDOSPEC sandbox commands (`judospec:*`) SHALL include `disallowedTools: [Read, Write, Edit]` in their frontmatter, even if the command has no body. This provides defense-in-depth: if a body is added later, restricted tools cannot leak in by default.

#### Scenario: Phase-marker command prevents tool leakage
- **WHEN** a JUDOSPEC phase-marker command (apply, archive) has no command body
- **THEN** its frontmatter SHALL still include `disallowedTools: [Read, Write, Edit]`

#### Scenario: Existing JUDOSPEC commands remain compliant
- **WHEN** a JUDOSPEC command already declares `disallowedTools` (research, resume)
- **THEN** no change is needed for that command

### Requirement: All agents SHALL declare permissionMode explicitly

Every agent template SHALL include `permissionMode: default` in its frontmatter, regardless of whether `default` is the implicit Claude Code behavior. This makes the security posture explicit and protects against future Claude Code default changes.

#### Scenario: Agent without permissionMode gets explicit declaration
- **WHEN** an agent frontmatter omits the `permissionMode` field
- **THEN** `permissionMode: default` SHALL be added after the `model:` field

#### Scenario: Agent with existing permissionMode is unchanged
- **WHEN** an agent already declares `permissionMode: default`
- **THEN** no change is needed for that agent

### Requirement: Commands SHALL set disable-model-invocation to true

All command templates SHALL include `disable-model-invocation: true` in their frontmatter. Commands are user-invoked only — the model SHALL NOT auto-trigger commands. Only skills may be model-invocable.

#### Scenario: Legacy command with false value gets corrected
- **WHEN** a command has `disable-model-invocation: false`
- **THEN** the value SHALL be changed to `true`

#### Scenario: Command without the field gets it added
- **WHEN** a command omits `disable-model-invocation` entirely
- **THEN** `disable-model-invocation: true` SHALL be added to its frontmatter

### Requirement: Command frontmatter SHALL only use valid Claude Code fields

Command frontmatter SHALL NOT include fields that are not recognized by Claude Code. Invalid fields SHALL be removed rather than replaced.

#### Scenario: Invalid agent directive is removed
- **WHEN** a command frontmatter contains `agent:` (not a valid Claude Code command field)
- **THEN** the `agent:` line SHALL be removed from the frontmatter
- **AND** delegation logic in the command body (if any) SHALL remain unchanged
