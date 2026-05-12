## ADDED Requirements

### Requirement: Root pom MUST be the sole owner of the judo-model-cli download

The root `pom.xml.hbs` SHALL contain exactly one Maven plugin execution that downloads `hu.blackbelt.judo.runtime:judo-model-cli` (classifier `standalone`, type `jar`) into the generated project's reactor root `target/` directory as `judo-cli.jar`. No other template `.hbs` file in this repository SHALL declare a profile, plugin, or execution that downloads the same artifact into any module's `target/`.

#### Scenario: Root-only declaration
- **GIVEN** the repository's current template sources
- **WHEN** a maintainer runs `grep -rn "judo-model-cli" --include="*.hbs"` filtered to plugin/execution contexts
- **THEN** the only Maven download declaration appears in `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs` inside the `download-cli-for-generate-root` profile

#### Scenario: Generated project has a single CLI jar on disk
- **GIVEN** a generated JUDO fullstack project after `./judo.sh generate-root`
- **WHEN** the project tree is searched with `find . -name judo-cli.jar`
- **THEN** exactly one path is reported: `<projectRoot>/target/judo-cli.jar`

### Requirement: The root-level CLI download MUST NOT inherit into submodules

The `<execution>` that downloads `judo-model-cli` in the root `pom.xml.hbs` SHALL set `<inherited>false</inherited>`, so that the plugin execution runs only in the reactor root POM and never in any child module, even when the `download-cli-for-generate-root` profile is active across the reactor.

#### Scenario: Generate-root run leaves submodule targets clean
- **GIVEN** a generated project regenerated with `mvn ... -DgenerateRoot`
- **WHEN** the reactor finishes
- **THEN** `judo-cli.jar` exists in the reactor root's `target/` and is absent from every other module's `target/` (including but not limited to `application/`, `application/model/`, `application/schema/`, `application/app/`)

#### Scenario: Inherited flag is present in template source
- **GIVEN** `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs`
- **WHEN** the `<execution>` with id `download-judo-cli-for-generate-root` is inspected
- **THEN** it contains `<inherited>false</inherited>` as a direct child element

### Requirement: The root-level CLI download MUST always refresh the on-disk jar when generate-root is active

The `<execution>` that downloads `judo-model-cli` in the root `pom.xml.hbs` SHALL configure `<overWriteReleases>true</overWriteReleases>` and `<overWriteSnapshots>true</overWriteSnapshots>` so that every run of the `download-cli-for-generate-root` profile replaces `target/judo-cli.jar` with the artifact resolved from the currently effective `${judo-model-cli-version}` Maven property, independent of the destination file's modification time or the local repository cache state.

#### Scenario: Version bump materialises immediately after generate-root
- **GIVEN** a generated project whose `target/judo-cli.jar` was produced under `judo-model-cli-version=A`
- **AND** the `${judo-model-cli-version}` property is subsequently changed to `B` (e.g., by `judo-version-updater-maven-plugin`)
- **WHEN** the project is rebuilt with `mvn ... -DgenerateRoot`
- **THEN** `target/judo-cli.jar` is replaced with the `B` artifact, even if the `A` and `B` jars in the local `.m2` repository have identical or out-of-order mtimes

#### Scenario: Same-version regeneration still replaces the jar
- **GIVEN** the `${judo-model-cli-version}` property is unchanged between two `generate-root` runs
- **WHEN** the second run completes
- **THEN** `target/judo-cli.jar` has been re-copied (overwritten) rather than skipped, ensuring on-disk content matches the resolver result
