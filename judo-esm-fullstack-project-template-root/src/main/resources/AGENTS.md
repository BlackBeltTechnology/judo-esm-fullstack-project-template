# AGENTS.md — `judo-esm-fullstack-project-template-root/src/main/resources`

Templates of the generated project root: Handlebars sources that `fullstack-project.yaml` renders into the root files (pom, `judo.sh`, wrappers, properties and env files). `*.fragment.hbs` files are extension points that a project overrides.

| File | Purpose |
| --- | --- |
| `AGENTS.md.hbs` | Template of the generated project's `AGENTS.md`: coding rules, model rule (model CLI only, no hand edits of `model/*.model`), `./judo.sh` command list, toolchain rules. Listed in `generatorignore`, so the project owns it after generation. |
| `README.adoc.hbs` | Template of the generated `README.adoc`: `./judo.sh` build, start, stop and status, project-local toolchain, Maven profiles, module layout, identifier signer secret. Standalone sections render only when `isStandaloneTarget` is set. |
| `compose-dev.properties` | Compose profile for development: `runtime=compose` and `compose_env=compose-develop`. Copied unchanged (`copy: true`). |
| `fullstack-project.yaml` | Manifest of the generated root: one entry per file with `name`, `pathExpression`, `templateName`, `actorTypeBased`, optional `copy` and `permission`. `judo.sh`, `mvnw` and `pnpmw` use `permission: rwxrwx---`. |
| `generator-parameter.properties.hbs` | Template of `generator-parameter.properties`: `sqlDialects`, `frontendType=react`, `javaCompiler=ecj`, Docker image tags such as `dockerPostgresTag`, `rdbms*` prefixes. `targetPlatform` is `guice` or `karaf` by `isStandaloneTarget`. Defines no `mavenVersion`, `nodeVersion`, `pnpmVersion` or `sdkmanJava`, though `pnpmw` and `README.adoc.hbs` name them as generator parameters. |
| `generatorignore` | Template of `.generator-ignore`: lists `judo.properties`, `judo-karaf.env`, `generator-parameter.properties` and `AGENTS.md`, one per line, plus itself. Copied unchanged (`copy: true`). |
| `gitattributes.extra-rules.fragment.hbs` | Empty extension point for `.gitattributes` rules: one comment line, included by `gitattributes.hbs`. Project rules such as Git LFS go into a fragment in `generator-overrides`. |
| `gitattributes.hbs` | Template of `.gitattributes`: `text eol=crlf` for `*.cmd`, `text eol=lf` for `mvnw`, `pnpmw` and `*.sh`, then the rules of `gitattributes.extra-rules.fragment.hbs`. Declares line endings only. |
| `gitignore` | Copied unchanged as `.gitignore` (`copy: true`). Ignores `**/target`, `/build/`, `.karaf`, `.standalone`, `.judo-signer.env`, `*_dump_*.tar.gz` and IDE folders; `.vscode/` stays commented out. |
| `judo-karaf.env.hbs` | Template of `judo-karaf.env`: `JUDO_PLATFORM_KEYCLOAK_DEFAULT_PASSWORD_POLICY=SAME_EMAIL`, `JUDO_PLATFORM_LOG_SMTP_SERVER=true`, `JUDO_PLATFORM_FILESTORE=rdbms`. No comments: `judo.sh` exports every line. No signer secret. See change: JNG-6595. |
| `judo.properties.hbs` | Template of `judo.properties`: `app_name`, `schema_name`, `keycloak_name`, `path_name` from `model.name`; ports 5432, 8181, 8080; `dbtype=hsqldb`. `runtime` is `standalone` or `karaf` by `isStandaloneTarget`. |
| `judo.sh.hbs` | Template of the `./judo.sh` CLI (about 1500 lines): `print-help`, `parse_command_args`, `resolve_maven` (`JUDO_MVN`), `setup_sdkman`, `build`, `start_karaf`, `start_compose`, `start_keycloak`, Docker helpers. `karaf_running`, `stop_karaf` and `start_karaf` are defined twice, one per `isStandaloneTarget` branch. `load_signer_secret` (before `start_karaf` and compose `up`) takes the identifier signer secret from `judo-karaf.env`, the environment or `.judo-signer.env`, in this order; creates the last one with a random secret. See change: JNG-6595. |
| `logback-test.xml.hbs` | Test logging config: console appender, pattern `%d{HH:mm:ss.SSS} [%t] %-5level %logger{36} - %msg%n`, root level `info`. `LevelChangePropagator` with `resetJUL` true. No `fullstack-project.yaml` entry, so not rendered. |
| `mvnw.cmd.hbs` | Apache Maven Wrapper 3.3.2 batch script for Windows: batch header with an embedded PowerShell block that sets `MVN_CMD`. Only its first 40 lines were reviewed. |
| `mvnw.hbs` | Apache Maven Wrapper 3.3.2 POSIX start script. Reads `MVNW_REPOURL`, `MVNW_USERNAME`/`MVNW_PASSWORD`, `MVNW_VERBOSE`, `JAVA_HOME`. Only its first 40 lines were reviewed. |
| `pnpmw.cmd.hbs` | Windows wrapper of the pinned pnpm and Node from `.nodejs\`; installs them through `mvnw.cmd` when missing. Cannot `exec`, so Ctrl-C asks "Terminate batch job (Y/N)?". |
| `pnpmw.hbs` | POSIX wrapper of the pinned pnpm and Node: `exec`s `$NODE` with `$PNPM_CLI` and `--config.manage-package-manager-versions=false`. Installs missing versions through `./mvnw` (`install-node-and-pnpm`). No global node or pnpm is used. |
| `pom.xml.distribution-management.fragment.hbs` | Empty extension point for `distributionManagement`: two comments only. Included by `pom.xml.hbs`; defines no repository itself. |
| `pom.xml.extra-dependency-management.fragment.hbs` | Empty extension point for dependency management entries: two comments only. No template in this directory includes it. |
| `pom.xml.extra-modules.fragment.hbs` | Empty extension point for Maven modules: two comments only. No template in this directory includes it. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Empty extension point for `pluginManagement` plugins: two comments only, included by `pom.xml.hbs` inside `pluginManagement`. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty extension point for `plugins`: two comments only, included by `pom.xml.hbs` at its plugin list. |
| `pom.xml.extra-profiles.fragment.hbs` | Empty extension point for `profiles`: two comments only, included by `pom.xml.hbs` after the last profile, before `</profiles>`. |
| `pom.xml.hbs` | Root POM template: profiles `build-application`, `update-version`, `generate-root`, `download-cli-for-generate-root`, `generate-application`. Pins `maven-compiler-plugin` 3.11.0, `maven-clean-plugin` 3.2.0, `flatten-maven-plugin` 1.5.0. The CLI download profile is wrapped in `shouldGenerateAgentCli`. |
| `pom.xml.model-properties-definition.fragment.hbs` | Empty override point for model properties, included in `<properties>`: two comments only, the first says "To redifine" and asks for an override file. |
| `pom.xml.project-definition.fragment.hbs` | Identity fragment included at the top of `pom.xml.hbs`: `artifactId` from lowercased `model.name`, `groupId`, `version` `${revision}`, `name` as "`model.name` model". |
| `pom.xml.properties-definition.fragment.hbs` | Empty extension point for `<properties>`: two comments only, included by `pom.xml.hbs` after the model properties. |
| `pom.xml.repository-definition.fragment.hbs` | Declares the `judo-ng` repository and plugin repository at `https://nexus.judo.technology/repository/maven-judong`, releases enabled, snapshots disabled. |
| `sdkmanrc.hbs` | Template of `.sdkmanrc`: `java` from `toolchainSdkmanJava`, `mvnd` from `toolchainSdkmanMvnd`, both triple-brace (unescaped). Pins no Maven version. |
