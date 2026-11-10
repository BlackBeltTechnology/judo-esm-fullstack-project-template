## Why

The `judo-model-cli` download is currently triggered in two places — the root `pom.xml.hbs` profile (`download-cli-for-generate-root`, gated on `-DgenerateRoot`) and the legacy `download-model-cli` profile inside `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs` (auto-activated by a `<missing>target/judo-cli.jar</missing>` file rule). Because plugin executions inside an activated parent profile are inherited into every child module unless `<inherited>false</inherited>` is set, and because `<file><missing>` activation is re-evaluated per module against each `${basedir}` (see Apache JIRA MNG-4120), `mvn install` and `mvn ... -DgenerateRoot` both end up downloading and writing `judo-cli.jar` into `target/` directories of submodules instead of only the project root. The agent skills (`judo-model-cli`, `judo-model-cli-readonly`) and `.claude/settings.json` whitelist all reference the jar at the **project-root** path `target/judo-cli.jar`; the submodule copies are unused dead weight. Additionally, the current root-level execution does not force replacement of an already-present `target/judo-cli.jar`, so after a version bump in `judo-version.properties` (driven by `judo-version-updater-maven-plugin`) the resulting `generate-root` run can leave a stale binary on disk depending on local `.m2` artifact mtimes.

## What Changes

- **MODIFIED**: `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs`
  - Add `<inherited>false</inherited>` to the `download-judo-cli-for-generate-root` execution of the `download-cli-for-generate-root` profile so plugin execution does not propagate to child modules.
  - Add `<overWriteReleases>true</overWriteReleases>` and `<overWriteSnapshots>true</overWriteSnapshots>` so every `generate-root` run replaces `target/judo-cli.jar` with the artifact resolved from the currently effective `${judo-model-cli-version}` property.
- **REMOVED**: `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`
  - Delete the entire `download-model-cli` profile (including its surrounding `{{#if (shouldGenerateAgentCli)}} ... {{/if}}` wrapper). The root profile is now the sole owner of the CLI download.
- **BREAKING (operational, not API)**: Generated projects no longer download `judo-cli.jar` automatically on plain `mvn install`. The jar appears only after at least one `-DgenerateRoot` run (i.e. `./judo.sh generate-root` or `./judo.sh update`). This matches the existing skill instructions, which only describe running the CLI on a project that has already been generated.

## Capabilities

### New Capabilities

_(none)_

### Modified Capabilities

- `template-resources`: the root `pom.xml.hbs` MUST scope the `judo-model-cli` download to the root reactor module only, and MUST force replacement of `target/judo-cli.jar` whenever the `generate-root` profile is active.
- `template-application`: the `model/pom.xml.hbs` template MUST NOT contain any `judo-model-cli` download profile; the application reactor and its submodules never write `judo-cli.jar` into their own `target/` directories.

## Impact

- **Templates touched**: `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs`, `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`. Neither template path changes, so no edits to `fullstack-project.yaml` are required.
- **Generated projects**: after regeneration, each project's `application/model/target/` no longer carries a duplicate `judo-cli.jar`. The single, authoritative copy lives at `<projectRoot>/target/judo-cli.jar` and is refreshed on every `generate-root` invocation.
- **Skills and agents**: `.claude/skills/judo-model-cli/SKILL.md.hbs` and `.claude/skills/judo-model-cli-readonly/SKILL.md.hbs` already point at `target/judo-cli.jar` from the project root — no edits required.
- **judo.sh**: `./judo.sh update` and `./judo.sh generate-root` both pass `-DgenerateRoot`, so existing entry-points keep working unchanged; they now also guarantee the latest CLI version is materialized at `target/judo-cli.jar` after the run.
- **Version-updater flow**: `judo-version-updater-maven-plugin` continues to rewrite `judo-version.properties` and the root pom's `${judo-model-cli-version}` property; the forced overwrite ensures the on-disk jar matches the rewritten property.
- **Local `.m2` edge case eliminated**: `overWriteReleases`/`overWriteSnapshots` removes the dependency on artifact-file mtime comparisons that could otherwise leave a stale jar in `target/`.
