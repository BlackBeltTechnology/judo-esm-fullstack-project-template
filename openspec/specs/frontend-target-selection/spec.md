# frontend-target-selection Specification

## Purpose
How a project declares its one frontend implementation (`react` or `runtime`) and how the build, the packaging and the served context path follow that declaration.

## Requirements

### Requirement: The served context path does not identify the frontend implementation

The context path a generated frontend actor is served on SHALL be determined by the model and the
actor alone. It SHALL NOT encode which frontend implementation was declared. Two projects that
declare different implementations of the same model and actor SHALL therefore serve their actor at
the same context path.

This follows from the runtime being declared alone: two implementations of one actor can no longer
be generated into one deployment, so no path needs to distinguish them. A project that needs both
reachable at once deploys them separately, and the separation is a property of the deployment, not
of the path.

#### Scenario: Runtime actor is served at the model and actor path

- **WHEN** a project declares `frontendType=runtime` and is generated with more than one actor
- **THEN** each runtime actor is served at the context path formed from the model and that actor
- **AND** no segment of that path names the frontend implementation

#### Scenario: Declared implementation does not move the actor

- **GIVEN** two projects for the same model and actor, one declaring `frontendType=react` and one
  declaring `frontendType=runtime`
- **WHEN** both are generated
- **THEN** both serve that actor at the same context path

#### Scenario: Single-actor mode is unaffected

- **WHEN** a project declaring `frontendType=runtime` is generated in single-actor mode
- **THEN** the runtime actor owns the configured root path exactly as a declared React actor would
- **AND** no implementation-specific segment is introduced

#### Scenario: Classic multiplicity behaviour is untouched

- **WHEN** the context path of a classic generated frontend is resolved
- **THEN** it is resolved exactly as it was before this change, including its existing
  multiplicity-dependent postfix

### Requirement: Single declaration of the frontend implementation

The project SHALL declare its frontend implementation through the `frontendType` entry of `generator-parameter.properties`. The supported values SHALL be `react` and `runtime`. No additional parameter SHALL be required to select between the generated-React and model-driven-runtime frontends.

#### Scenario: React only

- **WHEN** a project declares `frontendType=react` and regenerates
- **THEN** the generated project contains a React frontend module and contains no runtime frontend module

#### Scenario: Runtime only

- **WHEN** a project declares `frontendType=runtime` and regenerates
- **THEN** the generated project contains a runtime frontend module and contains no React frontend module

#### Scenario: Surrounding whitespace is insignificant

- **WHEN** a project declares `frontendType= runtime`
- **THEN** the same module is generated as for `frontendType=runtime`

### Requirement: The runtime frontend is declared alone

Generation SHALL fail when `frontendType` names the runtime frontend together with any other frontend implementation. The failure message SHALL state that the runtime frontend cannot be combined with another frontend implementation.

This restriction exists because two frontend applications of the same actor served from one origin share origin-scoped browser storage, including the authentication session entry, and no mechanism in this change isolates them. A project that needs two frontends reachable at once must deploy them separately.

#### Scenario: Runtime combined with React

- **WHEN** a project declares `frontendType=react,runtime` and generation is run
- **THEN** generation fails and the message states that the runtime frontend cannot be combined with another frontend implementation

#### Scenario: Order does not evade the restriction

- **WHEN** a project declares `frontendType=runtime,react` and generation is run
- **THEN** generation fails with the same message

### Requirement: Pre-existing list semantics for classic frontends are preserved

The declaration SHALL continue to be parsed as a comma-separated list, and the existing multiplicity and context-path-postfix behaviour for classic generated frontends SHALL be unchanged. Introducing the runtime as a selectable value SHALL NOT alter the path of any frontend that a project could already declare before this change.

#### Scenario: React context path is unchanged

- **WHEN** a project that declared `frontendType=react` before this change is regenerated with the new template
- **THEN** its React application is served at the same context path as before

#### Scenario: Multiplicity rule is untouched

- **WHEN** the frontend multiplicity of a declaration is evaluated
- **THEN** it is computed over the declared entries exactly as it was before this change, with no frontend implementation excluded from the count

### Requirement: Unknown frontend values are rejected

Generation SHALL fail with a message naming the offending value and listing the supported values when `frontendType` contains an entry that is not a supported frontend implementation.

#### Scenario: Misspelled value

- **WHEN** a project declares `frontendType=raect` and generation is run
- **THEN** generation fails and the message names `raect` and lists the supported values

#### Scenario: One valid and one unknown value

- **WHEN** a project declares `frontendType=react,flutter` and generation is run
- **THEN** generation fails rather than silently generating only the React frontend

### Requirement: Absent declaration preserves existing behaviour

When `frontendType` is absent, the project SHALL behave as if `react` were declared. When frontend generation is disabled altogether, no frontend implementation SHALL be generated regardless of `frontendType`. The runtime frontend SHALL NOT be enabled implicitly by any legacy switch.

#### Scenario: No frontend declaration

- **WHEN** a project has no `frontendType` entry and frontend generation is enabled
- **THEN** only the React frontend is generated

#### Scenario: Frontend generation disabled

- **WHEN** a project disables frontend module generation and declares `frontendType=runtime`
- **THEN** no frontend module is generated

#### Scenario: Runtime never appears implicitly

- **WHEN** an existing project that has never declared `frontendType` is regenerated with the new template
- **THEN** no runtime frontend module appears

### Requirement: Build activation follows the declaration

The declared frontend implementation SHALL be built by default when the project is built, and an undeclared implementation SHALL NOT be built. A per-implementation skip switch SHALL remain available to exclude the declared implementation from an individual build without changing the declaration.

#### Scenario: Declared implementation builds by default

- **WHEN** a project declaring `frontendType=runtime` is built with no extra switches
- **THEN** the runtime frontend is built

#### Scenario: Undeclared implementation is not built

- **WHEN** a project declaring `frontendType=react` is built
- **THEN** no runtime frontend is built, and no runtime skip switch is needed to achieve that

#### Scenario: Skipping the declared implementation for a single build

- **WHEN** a project declaring `frontendType=runtime` is built with the runtime implementation skipped
- **THEN** no frontend is built and the declaration is unchanged

### Requirement: Deployment packaging matches the declaration

The generated OSGi deployment descriptor SHALL reference exactly the frontend bundles that correspond to the declared implementation, for every actor. It SHALL NOT reference a bundle for an undeclared implementation.

#### Scenario: Runtime bundles packaged per actor

- **WHEN** a project declaring `frontendType=runtime` with two actors is packaged
- **THEN** the deployment descriptor references two runtime frontend bundles and no React frontend bundle

#### Scenario: No dangling bundle reference

- **WHEN** a project declaring `frontendType=react` is packaged
- **THEN** the deployment descriptor contains no reference to a runtime frontend bundle

#### Scenario: Container starts with the declared frontend

- **WHEN** a project declaring `frontendType=runtime` is built and started
- **THEN** the container starts successfully with the runtime frontend bundles active
