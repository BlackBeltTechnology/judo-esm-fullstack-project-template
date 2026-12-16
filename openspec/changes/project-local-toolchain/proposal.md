> Module change of judo-ng feature `project-local-toolchain` (JNG-6469). Master change:
> `judo-ng/openspec/changes/project-local-toolchain/` owns the cross-module `project-toolchain` spec, the design
> (D1–D14, doubt review), `test-plan.md` and the folded module tasks. This change carries only the template-local deltas.

## Why

See the master proposal. This template generates the project root (`judo.sh`, root pom, `.sdkmanrc`, README, `AGENTS.md`) and the application modules, so most of the project-local toolchain lands here: the Maven wrapper, `pnpmw`, `judo.sh` Maven selection and sdkman handling, the one-source node/pnpm versions, the custom-frontend slot in `web-root`, and wrapper-only generated docs.

## What Changes

- Root: generated, committed `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` (`mavenVersion` 3.9.10, `mavenRepoUrl`), `pnpmw`/`pnpmw.cmd` (baked versions), `.gitattributes` (+ fragment hook) and a templated `.sdkmanrc` (`java`, `mvnd`; no `maven`). `ignoredFiles` gains the 7 toolchain files.
- `judo.sh`: `mvnd` default (change `mvnd-default`), `JUDO_MVN=mvnw` as the wrapper switch, `./mvnw` fallback with one notice when no mvnd is available, `judo.sh version`, info output to stderr, sdkman from the project root with `JUDO_SDKMAN=0`, a second gitignore sync + checksum after `generate-root`, `-F` skips the custom frontend. No behavioural break for mvnd users (the first draft of this change made mvnd an opt-in; withdrawn by `mvnd-default`).
- Application: node/pnpm/plugin versions from one default (pins stay in the modules); ui-e2e generator gets `nodeVersion`/`pnpmVersion`; opt-in `customFrontendDir`/`customFrontendDist` slot in `web-root` (`.nodejs/web-root`, build/test/lint/e2e-profile, skips, placeholder, validation); READMEs and `keycloak-theme/test-theme-with-compose.sh` wrapper-only.
- Tests: POSIX smoke run, upgrade fixture, custom-frontend fixture, re-captured baselines with an allow-list.

## Capabilities

### New Capabilities
_(none here; `project-toolchain` lives in the master change.)_

### Modified Capabilities
- `template-resources`: registry declares the toolchain outputs; generated toolchain files are committed; `AGENTS.md` commands are wrapper-only; bare `mvn` scenarios become wrapper commands.
- `template-test`: smoke run, upgrade and custom-frontend fixtures, baseline re-capture rules (pipeline and workflow).
- `template-application`: `web-root` custom-frontend slot; standard developer commands use `./mvnw`/`./judo.sh`. (Delta added at ship time.)
- `template-helpers`: `mavenVersion`, `mavenRepoUrl`, node/pnpm/plugin defaults, `sdkmanJava`/`sdkmanMvnd`, `customFrontendDir`/`customFrontendDist` and their validation. (Delta added at ship time.)

## Impact

Root and application templates, `fullstack-project.yaml` registrations, `-common` helpers, `-test` harness and baselines. Upgrade: `./judo.sh update`, then `./judo.sh generate-root` twice, then commit the toolchain files (release notes). Rollback: pin the previous template version and run `generate-root` twice.
