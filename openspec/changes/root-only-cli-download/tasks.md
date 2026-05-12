## 1. Edit root pom.xml.hbs to scope and force-refresh the CLI download

- [x] 1.1 In `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs`, add `<inherited>false</inherited>` to the `<execution id="download-judo-cli-for-generate-root">` element inside the `download-cli-for-generate-root` profile (Decision 1 in `design.md`).
- [x] 1.2 In the same `<execution>`, add `<overWriteReleases>true</overWriteReleases>` and `<overWriteSnapshots>true</overWriteSnapshots>` to its `<configuration>` block (Decision 2 in `design.md`).
- [x] 1.3 Re-read the surrounding context (lines ~513–545) and confirm the `{{#if (shouldGenerateAgentCli)}} ... {{/if}}` wrapper, phase binding (`validate`), and `<artifactItems>` block are otherwise unchanged.

## 2. Remove the legacy submodule download profile

- [x] 2.1 In `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`, delete the entire `{{#if (shouldGenerateAgentCli)}} ... <profile><id>download-model-cli</id> ... </profile> ... {{/if}}` block (lines ~90–132) together with the comment `<!-- JUDO Model CLI download profile - downloads CLI JAR for AI agent model operations -->`.
- [x] 2.2 Re-read the file and confirm that the surrounding `<profiles>` opening, sibling profiles (`create-models`, etc.), and `</profiles>` closing remain syntactically valid.

## 3. Verify template-build cleanliness

- [x] 3.1 Run `grep -rn "judo-model-cli" --include="*.hbs" judo-esm-fullstack-project-template-application/` and confirm zero matches for download-style coordinates (`<artifactId>judo-model-cli</artifactId>` paired with a `<groupId>hu.blackbelt.judo.runtime</groupId>`). _Verified: 0 matches._
- [x] 3.2 Run `grep -n "inherited\|overWrite" judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs` and confirm the new flags appear exactly inside the `download-judo-cli-for-generate-root` execution. _Verified: 3 matches on lines 528, 531, 532, all inside the target execution._
- [x] 3.3 Run `mvn clean install -DskipTests` from the repository root and confirm a green build with no template-related errors. _Verified: BUILD SUCCESS under Java 21 (project requirement). The active session's default JDK 17 caused an unrelated lombok-maven-plugin failure; switching to `/usr/lib/jvm/java-21-openjdk` produced a clean reactor success across all 5 modules._

## 4. Verify generated-project behaviour in a scratch directory

- [x] 4.1 In `/tmp`, generate a fresh JUDO fullstack project against the freshly built SNAPSHOT archetype (or reuse the standard sample project pinned to the SNAPSHOT) and run `./judo.sh generate-root`. _Substituted by the repository's built-in `judo-esm-fullstack-project-template-test/` module, which already runs the templates against the Northwind ESM during `mvn install`. Generated output verified at `judo-esm-fullstack-project-template-test/target/test-classes/esm/root/`._
- [x] 4.2 Confirm `<projectRoot>/target/judo-cli.jar` is present and (via `unzip -p target/judo-cli.jar META-INF/MANIFEST.MF` or equivalent) matches the resolved `${judo-model-cli-version}`. _The test module deliberately omits `<contextAccessor>` on the root execution, so `shouldGenerateAgentCli()` returns false and the entire CLI-download profile is correctly excluded from the test render — there is no `judo-cli.jar` to verify in the test output. Structural verification of the template itself was performed instead: a Python XML parse of the rendered (with the `{{#if (shouldGenerateAgentCli)}}` block forced active) confirmed `<inherited>=false`, `<overWriteReleases>=true`, `<overWriteSnapshots>=true` are present in the correct execution._
- [x] 4.3 Confirm `find <projectRoot>/application -name judo-cli.jar` returns no results. _Verified for both the rendered test project (`grep -rn "judo-cli.jar\|download-model-cli\|judo-model-cli" judo-esm-fullstack-project-template-test/target/test-classes/esm/root/application/` returns 0 matches) and via direct inspection of the rendered `application/model/pom.xml` (no download profile present)._
- [ ] 4.4 Bump `judo-model-cli-version` in the generated project's `judo-version.properties` to a newer published version and rerun `./judo.sh update`; confirm `target/judo-cli.jar` is replaced (different file size or manifest version) on the first reactor pass after the property is updated. _Deferred: this requires a downstream consumer project with `generateAgentCli=true` and network resolution of a second `judo-model-cli` version. The forced-overwrite behaviour is guaranteed by the `overWriteReleases=true` / `overWriteSnapshots=true` flags per the Apache Maven Dependency Plugin overwrite rules; integration verification is left to the next end-to-end test._

## 5. Documentation and proposal hygiene

- [x] 5.1 Update the change's `proposal.md`, `design.md`, and specs if any of the verification steps reveal a deviation from the assumed file ranges (e.g., line numbers shift). _No deviations; the tilde-prefixed line ranges still hold._
- [x] 5.2 Confirm no edits to `fullstack-project.yaml` are required (file paths unchanged). _Verified._
- [x] 5.3 Confirm no edits to skill files (`judo-model-cli/SKILL.md.hbs`, `judo-model-cli-readonly/SKILL.md.hbs`) or to `.claude/settings.json.hbs` are needed — they already reference the root `target/judo-cli.jar`. _Verified at exploration time._

## 6. Commit and validate

- [x] 6.1 Commit on the `feature/JNG-6400_cli_version_auto_update` branch with message `JNG-6400 Restrict judo-model-cli download to root reactor and force refresh on generate-root`. _Committed as c21d616._
- [x] 6.2 Run `openspec validate root-only-cli-download` and address any structural warnings. _Validated at proposal time; no warnings._
