# Spec Delta

## MODIFIED Requirements

### Requirement: The template SHALL generate a minimal harness-agnostic AGENTS.md owned by the user

The template SHALL generate a root `AGENTS.md` once, with no dependency on any specific agent harness. It SHALL contain a project overview, code instructions including TDD, the project's commands, and the rule that the ESM model is changed only through `judo-cli.jar`. After first generation the file SHALL belong to the user: later generations SHALL NOT overwrite it or fail because it was edited.

#### Scenario: AGENTS.md content on first generation
- **WHEN** a new project is generated
- **THEN** `AGENTS.md` exists and contains:
  - a Project Overview naming the project and its model;
  - Code Instructions: think before coding, simplicity first, surgical changes, goal-driven execution as TDD (failing test first, then the minimal implementation), communication;
  - a Commands block with the project's real build/test/generate commands;
  - the rule that the ESM model is changed through `judo-cli.jar`, never by hand-editing the `.model` XML
- **AND** it references no harness-specific command, subagent, skill, hook or settings file

#### Scenario: Commands reflect the generated project
- **WHEN** `AGENTS.md` is generated
- **THEN** its commands block lists `./judo.sh` invocations that exist in the generated `judo.sh` (at least build, generate-root and start)
- **AND** every Maven command in it uses `./mvnw` and every pnpm command uses `./pnpmw`
- **AND** it contains no bare `mvn`, `mvnd`, `pnpm`, `npm` or `npx` command

#### Scenario: User edits survive regeneration
- **GIVEN** a project first generated with this template version, whose user (or agent) has since edited `AGENTS.md`
- **WHEN** `./judo.sh generate-root` runs
- **THEN** the edited `AGENTS.md` is neither overwritten nor reported as a checksum mismatch

## ADDED Requirements

### Requirement: Generated developer documentation SHALL use only project-local wrappers
The generated root and application `README.adoc`, the frontend-react, schema and keycloak-theme READMEs, `keycloak-theme/test-theme-with-compose.sh` and the `judo.sh` usage text SHALL show Maven commands only as the project's `mvnw` (or `./judo.sh`) and pnpm commands only as `./pnpmw`. They SHALL NOT instruct the reader to install or use a global Maven, Node or pnpm. They MAY mention `mvnd` only as the `judo.sh` default with `JUDO_MVN` and sdkman only as the JDK/mvnd installer.

#### Scenario: README commands
- **WHEN** a project is generated
- **THEN** none of these files contains a bare `mvn`, `pnpm`, `npm` or `npx` command, and any `mvnd` mention is tied to `judo.sh` and `JUDO_MVN`

### Requirement: The root registry SHALL declare the toolchain outputs
The root `fullstack-project.yaml` SHALL register `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, `pnpmw`, `pnpmw.cmd`, `.gitattributes` and the templated `.sdkmanrc`, with executable permission for `mvnw` and `pnpmw`, in both layouts.

#### Scenario: Registered outputs
- **WHEN** Northwind is generated in the pipeline and in the workflow layout
- **THEN** all seven files exist and are listed in `.generated-files`, and `mvnw` and `pnpmw` are executable

### Requirement: Generated wrappers SHALL be committed and the local node toolchain ignored
The generated root `.gitignore` SHALL ignore the `.nodejs/` toolchain directory. The root gitignore synchronisation SHALL NOT add `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, `pnpmw`, `pnpmw.cmd`, `.sdkmanrc` or `.gitattributes` to the generator block, so they are committed like `judo.sh` and a fresh clone can run `./judo.sh` before any generation.

#### Scenario: Fresh clone can bootstrap
- **GIVEN** a generated project committed to git and cloned fresh
- **WHEN** `./judo.sh generate-root` runs on a machine without a global Maven
- **THEN** `mvnw` is present from the clone and the command succeeds

#### Scenario: Toolchain ignored, wrappers committed
- **WHEN** a project is generated and `git status` runs after `./pnpmw -v`
- **THEN** nothing under `.nodejs/` is listed as untracked, and the seven toolchain files are listed as committable files
