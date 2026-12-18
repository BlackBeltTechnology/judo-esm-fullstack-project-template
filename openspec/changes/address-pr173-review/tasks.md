# Tasks

## 0. Develop

- [x] 0.1 Merge develop (JNG-6469 #180) into the branch; README conflict: keep both the frontend selection and the toolchain sections (`af57236`).

## 1. Runtime configuration leftovers (threads config.ts.hbs:66, :30, vite-env.d.ts:5)

- [ ] 1.1 Remove `ModelEntry`, `EXAMPLE_MODELS`, `ExampleModelName`, `getBuiltinModelEntries`, `getModelPath`, `resolveModelSource` and `SKIP_AUTH` from `config.ts.hbs`.
- [ ] 1.2 Remove `VITE_OIDC_CLIENT_ID` from `vite-env.d.ts`.
- [ ] 1.3 Generated runtime actor: type check and build pass.

## 2. web-root index.html (thread fullstack-project.yaml:176)

- [ ] 2.1 Rename `index.html.hbs` back to `index.html` and restore `copy: true`; the yaml entry equals develop's.

## 3. Dev-server port comment (thread vite.config.ts.hbs:7)

- [ ] 3.1 Comment covers only several runtime actors in parallel.

## 4. Shared toolchain for the runtime frontend pom

- [ ] 4.1 `frontend-runtime/pom.xml.hbs` uses `toolchainNodeVersion`, `toolchainPnpmVersion`, `toolchainFrontendPluginVersion`.
- [ ] 4.2 `ToolchainVersionsTest` covers a `frontendType=runtime` tree (defaults and parameters).

## 5. Verify

- [ ] 5.1 Template build with tests (`mvn install`) green.
- [ ] 5.2 Generated runtime project builds with the shared pins; Tatami CRUDActionsTest on the runtime passes.
- [ ] 5.3 Draft replies for the five review threads (operator approval before posting).
