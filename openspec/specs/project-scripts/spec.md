# project-scripts Specification

## Purpose
Defines the behaviour of the generated project's `judo.sh` that generated projects rely on: where it finds the schema
module and how it decides whether a Docker network, container or volume already exists.

## Requirements

### Requirement: The schema directory SHALL default to the application directory

The generated `judo.sh` SHALL resolve the schema directory from `schema_dir` when `judo.properties` (or the selected
profile properties) sets it, and otherwise from the application directory (`<project root>/application`), which holds
the `schema` and `model` modules used by `schema-upgrade`.

#### Scenario: Fresh project without schema_dir

- **WHEN** `judo.properties` does not set `schema_dir`
- **THEN** `judo.sh` uses `<project root>/application` as schema directory, so `schema-upgrade` runs Maven on
  `application/schema` with the update model from `application/model/target/generated-resources/model/`

#### Scenario: Explicit schema_dir

- **WHEN** `judo.properties` sets `schema_dir=application`
- **THEN** the schema directory is `<project root>/application`, as before this change

### Requirement: Docker resource checks SHALL match the exact name

The generated `judo.sh` SHALL report a Docker network, a running container, an existing container or a volume as
present only when a resource with exactly the given name exists. A resource whose name merely contains the given name,
or whose other columns (image, ports) contain it, SHALL NOT count.

#### Scenario: Network with a longer name exists

- **WHEN** only a network `<name>-e2e_default` exists and `judo.sh` checks network `<name>`
- **THEN** the network `<name>` is reported as absent and gets created

#### Scenario: Container with a longer name is running

- **WHEN** only a container `<name>-e2e` is running and `judo.sh` checks container `<name>`
- **THEN** the container `<name>` is reported as neither running nor existing

#### Scenario: Volume with a longer name exists

- **WHEN** only a volume `<name>_data_e2e` exists and `judo.sh` checks volume `<name>_data`
- **THEN** the volume `<name>_data` is reported as absent

#### Scenario: Exact match

- **WHEN** a network, container or volume with exactly the checked name exists
- **THEN** it is reported as present

### Requirement: No fixed identifier signer secret

Generated files SHALL NOT contain a value for `JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET`. `judo.sh` SHALL provide it when it starts the application or a docker compose environment.

#### Scenario: First start
- **GIVEN** no secret in the environment and in `judo-karaf.env`
- **WHEN** `judo.sh` starts the application
- **THEN** a random secret SHALL be created in `.judo-signer.env`, which is in `.gitignore`
- **AND** later starts SHALL use the same secret

#### Scenario: Project with its own secret
- **GIVEN** a secret in the environment or in `judo-karaf.env`
- **WHEN** `judo.sh` starts the application
- **THEN** that secret SHALL be used and `.judo-signer.env` SHALL NOT be created
- **AND** `judo-karaf.env` SHALL have priority over the environment

#### Scenario: Compose without judo.sh
- **WHEN** a generated compose file is started without the variable
- **THEN** docker compose SHALL stop with a message that names the variable
