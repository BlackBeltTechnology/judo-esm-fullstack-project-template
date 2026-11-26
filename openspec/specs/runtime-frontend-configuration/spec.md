# runtime-frontend-configuration Specification

## Purpose
How the runtime frontend gets its configuration (served path, resources, redirects, development ports) from the project, and how a deployment can override it.

## Requirements

### Requirement: The application locates its own resources relative to the served path

The runtime frontend application SHALL address the resources it ships with — including its UI
model — relative to the path it is actually served on, rather than to a path fixed at generation
time. Only the resource's own name SHALL be fixed by generation.

This is the same rule the application already applies to its authentication redirect targets,
applied to the rest of its self-references. Any deployment that changes the served path — the
single-actor root path being the case the template itself produces — must not require a source
edit for the application to find its own model.

#### Scenario: Model is found under a model and actor path

- **WHEN** a runtime actor is served at the context path formed from its model and actor
- **THEN** the application requests its UI model from that same path
- **AND** the request succeeds against the resources the actor's own bundle serves

#### Scenario: Model is found at the single-actor root path

- **WHEN** a runtime actor is served at the root path in single-actor mode
- **THEN** the application requests its UI model from that root path
- **AND** it does not request it from a model-and-actor path that the bundle does not serve

#### Scenario: Served path is not fixed at generation time

- **WHEN** the same generated runtime application is served from a different context path
- **THEN** it locates its UI model under the new path with no per-project source edit

### Requirement: Runtime frontend configuration is derived from the project

The runtime frontend application's authentication issuer, backend base URL, and model location SHALL be derived from the generated project's own configuration. The application SHALL NOT reference any external environment that is not part of the project.

#### Scenario: Freshly generated project

- **WHEN** a project is generated with the runtime frontend and started with no additional environment variables
- **THEN** the runtime application authenticates against the project's own authentication service and calls the project's own backend

#### Scenario: No foreign environment remains in the sources

- **WHEN** the generated runtime application's configuration sources are inspected
- **THEN** they contain no hostname, issuer, or port belonging to a test environment of another project

#### Scenario: Two projects do not share configuration

- **WHEN** two different projects are generated with the runtime frontend
- **THEN** each application's derived issuer and backend base URL correspond to its own project

### Requirement: Derived configuration is overridable per deployment

Every project-derived configuration value SHALL be overridable by an explicit environment variable at deployment time, and the supplied value SHALL take precedence over the derived default. Each overridable value SHALL be read under exactly one variable name.

#### Scenario: Environment override

- **WHEN** an operator supplies an explicit authentication issuer or backend base URL for a deployment
- **THEN** the supplied value takes precedence over the project-derived default

#### Scenario: One name per value

- **WHEN** the application's configuration module and the application code that consumes it are compared
- **THEN** each overridable value is read under a single variable name in both

### Requirement: Redirect targets follow the served path

The runtime frontend application SHALL derive its authentication redirect and post-logout targets from the path it is actually served on, so that a user completing or ending a session returns to the application they started from.

#### Scenario: Sign-in returns to the application

- **WHEN** a user signs in through the runtime application
- **THEN** authentication completes and the user is returned to the runtime application

#### Scenario: Sign-out returns to the application

- **WHEN** a user signs out of the runtime application
- **THEN** the user is returned to that same application

#### Scenario: Served path is not hardcoded

- **WHEN** the runtime application is served from a context path
- **THEN** its redirect targets reflect that path without any per-project source edit

### Requirement: Development server ports do not collide

Development servers for runtime frontend applications SHALL be assigned distinct default ports per actor, and each SHALL allow its port to be overridden.

#### Scenario: Two actors in development

- **WHEN** development servers are started for two actors of the runtime frontend
- **THEN** both start successfully on different ports

#### Scenario: Explicit port

- **WHEN** an operator specifies a port for a frontend development server
- **THEN** that server uses the specified port
