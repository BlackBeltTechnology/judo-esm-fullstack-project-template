# Spec Delta

## MODIFIED Requirements

### Requirement: The pipeline layout SHALL stay byte-identical for HUMAN-only models
`PipelineByteIdentityTest` SHALL compare `esm/root` (with `application/`) and `variants/northwind-launcher` with
`src/test/resources/baseline-pipeline`, captured from the template before this change (root `<revision>` and
version stamps normalised; `verify.groovy`, `model/*.model`, `judo-version.properties` excluded). The existing
`baseline-workflow` and `WorkflowByteIdentityTest` SHALL stay unchanged, except that a change which deliberately alters generated output (such as `project-local-toolchain`) SHALL re-capture both baselines in the same change, and the baseline diff SHALL contain only the files on that change's allow-list.

#### Scenario: HUMAN-only output unchanged
- **WHEN** the module is built from a clean tree
- **THEN** both comparisons pass

#### Scenario: Deliberate output change re-captures baselines
- **WHEN** `project-local-toolchain` lands
- **THEN** `baseline-pipeline` and `baseline-workflow` are re-captured in the same change
- **AND** a test asserts that every path changed against the previous baselines is on the allow-list of the judo-ng `model-build-pipeline` delta (wrapper files, `.sdkmanrc`, `.gitattributes`, `.gitignore`, `judo.sh`, root `pom.xml`, READMEs, `AGENTS.md`, the keycloak-theme script, fragment placeholders, module poms whose node/pnpm literals now come from the shared default)

## ADDED Requirements

### Requirement: The generated toolchain SHALL be asserted on the generated trees
The template-test module SHALL contain JUnit tests over the generated Northwind trees (pipeline and workflow layout) for the static toolchain contract: wrapper files and URLs, executable bits, the 7 toolchain files absent from the `.gitignore` generator block, line endings and `.gitattributes`, `.sdkmanrc` content, one node/pnpm/plugin version source with the model pom still defining its pipeline properties, `judo.sh` free of global `mvn` calls, and wrapper-only generated docs.

#### Scenario: Bare mvn regression
- **WHEN** the generated `judo.sh` contains a `mvn` invocation outside the Maven selection
- **THEN** the template-test build fails naming the offending line

#### Scenario: Diverging version pin
- **WHEN** a generated pom, `pnpmw` or `pnpmw.cmd` carries a node or pnpm version other than the generation parameter (or the single default)
- **THEN** the template-test build fails naming the file

#### Scenario: Wrapper gitignored regression
- **WHEN** the generated root `.gitignore` generator block lists a toolchain file
- **THEN** the template-test build fails

### Requirement: The template build SHALL execute the generated wrappers
The template-test module SHALL run a POSIX smoke run against a freshly generated project, isolated from global tools and network (no global `mvn`, decoy `node`/`pnpm`, recording `sdk`/`mvnd` stubs, isolated `MAVEN_USER_HOME`, locally served Maven distribution, outer Maven settings), covering `mvnw`, `pnpmw`, `judo.sh` Maven selection and version evaluation, and the sdkman calls. It is skipped on Windows.

#### Scenario: Maven selection of judo.sh
- **WHEN** the smoke run exercises `judo.sh`
- **THEN** it covers the mvnd default, mvnd that only `sdk env` provides, the fallback to `mvnw` with one notice, `JUDO_MVN=mvnw`, explicit mvnd present and missing, and rejected values

#### Scenario: Smoke deviation fails the build
- **WHEN** a generated wrapper or `judo.sh` deviates from the `project-toolchain` scenarios covered by the smoke run
- **THEN** the template-test build fails

### Requirement: The upgrade path SHALL be reproduced in the template build
The template-test module SHALL reproduce the upgrade from the last template version without the toolchain files, given as a fixed version: a first in-tree generation driven by the previous pom's gitignore sync, then the new pom's sync and checksum executions, run through the generated root pom.

#### Scenario: Double generate-root
- **WHEN** the upgrade fixture runs
- **THEN** the generator block lists the 7 toolchain files after the first pass, none after the second, and the `.gitignore` checksum in `.generated-files` matches the file

### Requirement: The custom-frontend slot SHALL be covered by a fixture build
The template-test module SHALL generate and build a project with `customFrontendDir` and a minimal fixture frontend, and SHALL generate expected-failure variants for the custom-frontend validation.

#### Scenario: Fixture build
- **WHEN** the module is built
- **THEN** the fixture project is packaged with its frontend build output, and the test/lint/e2e/skip/packageManager scenarios of `project-toolchain` are checked against it

#### Scenario: Validation variants
- **WHEN** the module is built
- **THEN** every invalid `customFrontendDir`/`customFrontendDist` variant fails generation with a message naming the offending parameter
