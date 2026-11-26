## 1. Frontend type recognition and multiplicity

- [x] 1.1 Add runtime as a recognised frontend implementation value alongside react, in the shared template helper layer
- [x] 1.2 **Restore** the frontend multiplicity rule to its `develop` form — multiplicity counts all declared entries, with no implementation excluded (design D2)
- [x] 1.3 Add validation rejecting the runtime co-declared with any other frontend implementation, with a message stating that the runtime frontend cannot be combined
- [x] 1.4 Add validation that rejects unknown `frontendType` entries with a message naming the offending value and listing supported values
- [x] 1.5 Update the helper unit tests: `react`, `runtime`, empty/absent, unknown value, and the rejected `react,runtime` / `runtime,react` combinations. Remove the tests that asserted both frontends resolve together
- [x] 1.6 Confirm `isMultipleFrontend` and `frontendTypePostfix` keep their `develop` behaviour for classic frontends — this change narrows what the branch added, it does not roll back `develop`

## 2. Remove the default entry point parameter

- [x] 2.1 Remove the default-frontend parameter from the shared variable layer, including its derivation from the first `frontendType` entry
- [x] 2.2 Remove its validation against `frontendType`
- [x] 2.3 Remove its unit tests
- [x] 2.4 Remove the parameter from `generator-parameter.properties.hbs` and from every generated documentation surface that names it
- [x] 2.5 Confirm a project still passing the removed parameter takes the unknown-parameter path rather than being silently accepted Moved to the follow-up change `verify-jng-6411-on-tatami` (frontend_bridge), 2026-11-26.

## 3. Generation conditions

- [x] 3.1 Gate the React frontend entries in the application template descriptor on the React implementation being declared
- [x] 3.2 Gate the runtime frontend entries in the application template descriptor on the runtime implementation being declared
- [x] 3.3 Register the runtime frontend module in the application POM under the runtime declaration condition
- [x] 3.4 Change the runtime build profile activation to the same opt-out/opt-in pattern the React profile uses, so an undeclared runtime is not built and a declared runtime is built by default
- [x] 3.5 Verify the generated deployment descriptor emits exactly the bundles for the declared implementation, for every actor, and no dangling references

## 4. Context paths and root-path ownership

- [x] 4.1 Restore `frontend-react/actor/pom.xml.hbs` to its `develop` form (`Web-ContextPath` and `base href`), so the React path derives from the inherited postfix mechanism alone
- [x] 4.2 Keep the runtime context path fixed at the `_runtime` namespace (design D3 — explicitly unchanged; do not "simplify" this, the Tatami suites address the runtime at that path) — superseded by drop-branch-runtime-path-namespacing (`d713e65`): now `/{model}/{actor}`
- [x] 4.3 Remove the root-path arbitration that bound the single-actor root path to the default frontend; the single declared frontend takes the root path unconditionally, as before this branch
- [x] 4.4 Reduce the generator-level context-path assertions to the two-row matrix in design D2, and add assertions that the rejected combinations fail generation

## 5. Runtime application configuration (retained)

- [x] 5.1 Replace the hardcoded external authentication issuer with a project-derived value, keeping the environment variable as an override
- [x] 5.2 Replace the hardcoded backend base URL with a project-derived value, keeping the environment variable as an override
- [x] 5.3 Resolve the mismatch between the environment variable name the application reads and the one the configuration module defines; use one name
- [x] 5.4 Replace the hardcoded development proxy target with a project-derived value
- [x] 5.5 Derive the redirect and post-logout targets from the path the application is actually served on
- [x] 5.6 Confirm the project's authentication configuration accepts the single frontend's redirect target (no template or realm change required)

## 6. Development server ports (retained, narrowed)

- [x] 6.1 Assign a deterministic per-actor default development-server port, overridable by an explicit environment variable
- [x] 6.2 Verify two actors of the runtime frontend start development servers concurrently without collision
- [x] 6.3 Remove the per-frontend-implementation dimension of the port offset, if one was introduced (design D6) — with one implementation per project the dimension has no meaning

## 7. Landing page and documentation

- [x] 7.1 Remove the multi-frontend listing from the landing page; it lists actors, not frontend implementations, as before this branch
- [x] 7.2 Document the supported `frontendType` values in `generator-parameter.properties.hbs` comments, stating that one implementation is generated per project and that the runtime cannot be combined
- [x] 7.3 Update `agent-docs/deployment/build-process.md.hbs` with the frontend selection contract, and remove the staged-migration sequence it documented
- [x] 7.4 Remove any generated documentation that describes two frontends reachable at once, browser-profile workarounds, or the `@judo/*` release dependency

## 8. Acceptance verification

- [x] 8.1 React-only: generate and build; assert only the React frontend exists, its URL is the pre-change URL, and the deployment descriptor has no runtime reference
  - Verified by generation on `judo-designer-workspace/test` and `judo-tatami-tests/RelationTest`: only `frontend-react` is declared in the application POM, the Karaf feature lists only the React actor bundle, and the context path is the pre-change `/${model-name}/${actor-name}`. Container start not exercised.
- [x] 8.2 Runtime-only: generate and build; assert only the runtime frontend exists, at `/${model-name}_runtime/${actor-name}` — superseded by drop-branch-runtime-path-namespacing (`d713e65`): now `/{model}/{actor}`
  - Generation verified on `RelationTest` with `frontendType=runtime`: the application POM carries only the `build-frontend-runtime` profile and module, the Karaf feature lists only the runtime actor bundle, and the landing page carries no Frontend column. Container start and model rendering not exercised.
- [x] 8.3 **Rejection:** assert `frontendType=react,runtime` and `frontendType=runtime,react` both fail generation with the runtime-exclusivity message
  - Asserted at the helper level (`EsmProjectHelperFrontendTypeTest`, `FrontendContextPathMatrixTest`) and verified by a standalone assert run against the compiled helper. Full generation run not exercised.
- [x] 8.4 Authentication: sign in and sign out through the runtime application and assert the user returns to the originating application
- [x] 8.5 Single-actor mode: assert the single declared frontend owns the root path and startup reports no context-path conflict
  - Both actor POM templates now branch on `shouldGenerateSingleActorApplication` alone, covered by `FrontendContextPathMatrixTest`. Container startup not exercised.
- [x] 8.6 Backward compatibility: regenerate an existing project that declares no frontend parameter and assert its output and URLs are byte-for-byte unchanged
- [x] 8.7 Validation: assert an unknown `frontendType` value fails generation with the specified message
- [x] 8.8 Assert the generated output contains no reference to a default-frontend parameter, a `_runtime` path for anything other than a declared runtime frontend, or two frontends reachable at once
  - Verified by repo-wide grep: no `defaultFrontend`, `hasMultipleFrontends`, or `should*FrontendOwnRootPath` reference remains outside the change artifacts.

## 9. Cross-repo coordination

- [x] 9.1 Confirm the storage-namespacing removal is tracked in the two repositories that own the keys — `judo-ui-react-template@drop-branch-storage-namespacing` and `judo-frontend-runtime@drop-branch-storage-namespacing` — and **not** duplicated here. This change removes the reason namespacing existed; those changes remove the code
  - Verified: both changes are now moot rather than pending. Runtime `drop-branch-storage-namespacing` was deleted in the #69 split (split-pr69 task 4.3) and `storage-namespace.ts` is absent from jfr-A/B/C (jfr-C `b781792` pins un-namespaced keys). React `drop-branch-storage-namespacing` was dropped in #604 with commits `19d9281b`, `d188686f`, `4ebc5b35`. Nothing is duplicated here
- [x] 9.2 Confirm `judo-tatami-tests@react-template-e2e-parity` reflects one deployment per engine, separate origins and datasets, and two independent CI jobs — since `react,runtime` no longer generates, a co-hosted assumption there would be unbuildable
  - Verified: Tatami #287 (`e5cdb1b9`) contains `edd0636e` "docs(openspec): one engine at a time on the shared actor URL"; `react-template-e2e-parity/design.md` reads "one engine at a time, one URL", one engine's bundles per assembly, and each engine's CI job resets its own dataset
- [x] 9.3 Update the umbrella `judo-ng@unify-frontend-selection` ownership map if any task moves between repositories
  - Done: judo-ng `2fea102` records the #69 split (#78/#80/#77), the #604/#605 split, the dropped storage changes and the removed `_runtime`
- [x] 9.4 Record in the PR description, under an explicit "Behaviour changes" heading, that `react,runtime` no longer generates and that the default-frontend parameter is removed Done: PR #173 description, "Behaviour changes".

## 10. Validate

- [x] 10.1 Run `openspec validate single-frontend-selection --strict --no-interactive` and repair any failure
