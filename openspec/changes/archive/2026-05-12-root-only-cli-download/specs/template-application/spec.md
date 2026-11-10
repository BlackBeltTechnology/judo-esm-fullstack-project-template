## ADDED Requirements

### Requirement: Application module templates MUST NOT declare a judo-model-cli download

No `.hbs` file under `judo-esm-fullstack-project-template-application/src/main/resources/` SHALL contain a Maven profile, plugin, or execution that downloads `hu.blackbelt.judo.runtime:judo-model-cli`. The application reactor and every submodule it generates SHALL leave the responsibility for materialising `judo-cli.jar` to the reactor root POM (see `template-resources` spec).

#### Scenario: Template sources are free of submodule CLI downloads
- **GIVEN** the application template tree at `judo-esm-fullstack-project-template-application/src/main/resources/`
- **WHEN** a maintainer searches for `judo-model-cli` in any `pom.xml.hbs` under that directory
- **THEN** no match references the artifact as a download target (`<groupId>hu.blackbelt.judo.runtime</groupId>` paired with `<artifactId>judo-model-cli</artifactId>`)

#### Scenario: Model submodule pom is free of the legacy profile
- **GIVEN** `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`
- **WHEN** the file is inspected
- **THEN** it contains no profile with id `download-model-cli` and no `{{#if (shouldGenerateAgentCli)}} ... {{/if}}` block guarding such a profile

### Requirement: Generated application submodules MUST NOT carry their own judo-cli.jar

After a generated project has been built with any combination of standard developer commands (`mvn install`, `./judo.sh build`, `./judo.sh generate-root`, `./judo.sh update`), the only `judo-cli.jar` present on disk SHALL be at the reactor root's `target/judo-cli.jar`. No submodule of `application/` SHALL contain its own `target/judo-cli.jar`.

#### Scenario: Plain build does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `mvn install` from the project root without `-DgenerateRoot`
- **THEN** `find application -name judo-cli.jar` reports no results

#### Scenario: Generate-root does not produce a submodule CLI jar
- **GIVEN** a freshly generated project
- **WHEN** the developer runs `mvn ... -DgenerateRoot` (or `./judo.sh generate-root`) from the project root
- **THEN** `find application -name judo-cli.jar` reports no results, while `<projectRoot>/target/judo-cli.jar` is present
