## Why

Review of PR #173 (Madmat8, 2026-12-18, five inline threads on `f9216929`) found leftovers in the runtime frontend templates, and develop gained JNG-6469 (#180, project-local toolchain), which conflicts with the branch and makes the runtime frontend the only module with its own Node/pnpm pins.

| Thread | Finding |
|---|---|
| `config.ts.hbs:66` | `ModelEntry`, `EXAMPLE_MODELS`, `ExampleModelName`, `getBuiltinModelEntries`, `getModelPath`, `resolveModelSource`: demo model-picker code, unused; its absolute `/models/...` paths ignore the served context path |
| `config.ts.hbs:30` | `SKIP_AUTH` unused; `\|\| import.meta.env.DEV` would disable authentication on every dev server if wired |
| `vite-env.d.ts:5` | `VITE_OIDC_CLIENT_ID` declared, never read |
| `fullstack-project.yaml:176` | `web-root` `index.html` renamed to `.hbs` without any expression (leftover of the withdrawn landing-page step) |
| `vite.config.ts.hbs:7` | comment still describes the withdrawn React/runtime side-by-side setup |

## What Changes

- Remove the demo model-picker block and `SKIP_AUTH` from the runtime `config.ts.hbs`.
- Remove `VITE_OIDC_CLIENT_ID` from `vite-env.d.ts`. The OIDC client keeps coming from the backend `~meta` (fallback: the model), as in the React template; there is no build-time client override.
- Restore `web-root/src/main/resources/index.html` as a copied file (as on develop).
- Reword the dev-server port comment: only several actors of the runtime frontend can run at once.
- Merge develop (JNG-6469). The runtime frontend pom takes `node-version`, `pnpm-version` and `frontend-maven-plugin-version` from the shared toolchain accessors (pnpm default 10.15.0 instead of its own 10.30.3), so a runtime project installs one Node/pnpm pair into `.nodejs`, the one `./pnpmw` uses.

## Capabilities

### Modified Capabilities

- `runtime-frontend-configuration`: configuration exposes only values the application reads; no development-only authentication bypass.
- `template-application`: the runtime frontend pom joins the shared toolchain pins.

## Impact

- Templates: `frontend-runtime/actor/src/config.ts.hbs`, `frontend-runtime/actor/src/vite-env.d.ts`, `frontend-runtime/actor/vite.config.ts.hbs`, `frontend-runtime/pom.xml.hbs`, `fullstack-project.yaml`, `web-root/src/main/resources/index.html(.hbs)`.
- Test: `ToolchainVersionsTest` covers a `frontendType=runtime` tree.
- Behaviour: generated runtime projects build with pnpm 10.15.0 (the shared default) instead of 10.30.3. Generated output of React projects is unchanged.
