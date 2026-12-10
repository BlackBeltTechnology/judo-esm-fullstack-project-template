# Spec Delta

## ADDED Requirements

### Requirement: The template test SHALL assert the back-ported generic fixes

The `-test` module SHALL assert, on the generated trees:

- the actor `generator-parameter.properties` content for a variant that sets UI keys and for the default variant;
- the Guice entries of `psm-internal` (pipeline and workflow layout) and of `internal/pom.xml`, and their absence in a
  variant with `generateGuiceModules=false`;
- the generated root `.gitignore` dump pattern;
- the generated `judo.sh` `SCHEMA_DIR` default and the four Docker existence checks (exact-name filter, no `grep`).

The TP-18 fragment override fixture SHALL add a URI that is not part of the default `psm-internal` generator.
`baseline-pipeline` and `baseline-workflow` SHALL NOT be regenerated; they SHALL be patched with exactly the intended
deltas of this change, so the byte-identity tests keep proving that nothing else changed.

#### Scenario: Guice off variant

- **WHEN** the test module generates the `noguice` variant
- **THEN** the test finds no Guice URI, `guicePrefix` or Guice dependency in it

#### Scenario: Exact-name Docker filter

- **WHEN** the test reads the generated `judo.sh`
- **THEN** each of the four checks lists quietly (`-q`) with `--filter "name=^${...}\$"` and pipes into no `grep`

### Requirement: The judo.sh Docker checks SHALL be verified against a real Docker engine when available

The `-test` module SHALL contain a JUnit test that runs the four Docker check functions of the generated `judo.sh`
through `bash` against a real Docker engine, using resources with a unique prefix, and removes every resource it
created. The test SHALL be skipped (not failed) when no Docker engine is reachable or the container image it needs is
neither present nor pullable.

#### Scenario: Only a longer-named resource exists

- **GIVEN** only a network, a volume and a running container named `<p>-e2e` exist
- **WHEN** each check is run for `<p>`
- **THEN** every check reports `<p>` as absent (this fails with a substring match)

#### Scenario: Exact-name resources exist

- **GIVEN** a network, a volume and a running container named `<p>` exist
- **WHEN** each check is run for `<p>`
- **THEN** every check reports `<p>` as present

#### Scenario: Stopped container

- **GIVEN** a stopped container named `<p>-stopped` exists
- **WHEN** both container checks are run for `<p>-stopped`
- **THEN** the exists check reports present and the running check reports absent

#### Scenario: Docker not available

- **WHEN** `docker info` fails
- **THEN** the test is reported as skipped and no resource is created
