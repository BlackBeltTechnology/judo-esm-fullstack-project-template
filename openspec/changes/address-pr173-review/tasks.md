# Tasks

## 0. Develop

- [x] 0.1 Merge develop (JNG-6469 #180) into the branch; README conflict: keep both the frontend selection and the toolchain sections (`af57236`).

## 1. Runtime configuration leftovers (threads config.ts.hbs:66, :30, vite-env.d.ts:5)

- [x] 1.1 Remove `ModelEntry`, `EXAMPLE_MODELS`, `ExampleModelName`, `getBuiltinModelEntries`, `getModelPath`, `resolveModelSource` and `SKIP_AUTH` from `config.ts.hbs`.
- [x] 1.2 Remove `VITE_OIDC_CLIENT_ID` from `vite-env.d.ts`.
- [x] 1.3 Generated runtime actor: type check and build pass (northwind admin config, pnpm 10.15.0, `tsgo --noEmit && vite build` rc 0) (`641ea10`).

## 2. web-root index.html (thread fullstack-project.yaml:176)

- [x] 2.1 Rename `index.html.hbs` back to `index.html` and restore `copy: true`; the yaml entry equals develop's.

## 3. Dev-server port comment (thread vite.config.ts.hbs:7)

- [x] 3.1 Comment covers only several runtime actors in parallel.

## 4. Shared toolchain for the runtime frontend pom

- [x] 4.1 `frontend-runtime/pom.xml.hbs` uses `toolchainNodeVersion`, `toolchainPnpmVersion`, `toolchainFrontendPluginVersion`.
- [x] 4.2 `ToolchainVersionsTest` covers a `frontendType=runtime` tree (defaults and parameters).

## 5. Verify

- [x] 5.1 `./mvnw clean verify`: unit tests 85/85 (1 skipped) incl. ToolchainVersionsTest 6/6. One integration failure, `JudoShSmokeTest.laterExclusionChangesApplyInOneRun` (`mvnd: command not found`, judo.sh mvnd selection on this machine), fails identically on develop `ba1f89b`: pre-existing, not from this change.
- [x] 5.2 Generated runtime project builds with the shared pins (generated `frontend-runtime/pom.xml`: Node 24.13.1, pnpm 10.15.0; no demo config); Tatami on the runtime with this template installed: CRUDActionsTest 2/2, OperationParametersTest green (`wt-resolve/logs/rt-fs173`).
- [ ] 5.3 Draft replies for the five review threads (operator approval before posting).
