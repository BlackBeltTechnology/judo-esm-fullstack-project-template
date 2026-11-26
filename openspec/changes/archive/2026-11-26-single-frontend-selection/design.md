## Context

See `proposal.md` — Why, including the *Revised scope* section that withdraws same-origin parallel serving. The technically relevant current state:

- `frontendType` is already parsed as a comma-separated list on `develop`, and the Karaf feature descriptor already iterates that list to emit one frontend bundle per frontend type per actor, using the artifact naming pattern `<model><postfix>-frontend-<type>-<actor>`. Both frontend modules already follow that pattern, so packaging needs no new mechanism.
- `EsmProjectHelper.isMultipleFrontend()` and `frontendTypePostfix()` also predate this change and are already wired into the React actor's `Web-ContextPath` and `base href`. They are **inherited behaviour, not part of this change's surface.**
- Frontend applications are OSGi web bundles distinguished by context path, not by port. The container serves all of them on one HTTP port. The root path is owned by a separate static landing bundle, except in single-actor mode where that landing bundle is not generated and a frontend takes the root path instead.
- The runtime frontend's context path was a fixed `_runtime` namespace that did not participate in the postfix mechanism (superseded by `drop-branch-runtime-path-namespacing` (`d713e65`): it is now `/{model}/{actor}`).
- The React application's sources are produced at build time by a separate template repository; the runtime application's equivalent files are static files in this template.
- The runtime application's configuration file currently hardcodes an external authentication issuer and backend URL belonging to the Tatami test environment, and a fixed dev-server port.

## Goals / Non-Goals

**Goals:**

- One declaration (`frontendType`) drives generation, build activation, and packaging, with no second selection parameter.
- A project can choose the runtime frontend explicitly, without the skip-flag combination only Tatami knows.
- A freshly generated runtime project starts and authenticates against its own backend with no source edits.
- Nothing a project could already declare before this change behaves differently after it.

**Non-Goals:**

- **No multi-frontend deployment.** One frontend implementation per generated project. Side-by-side migration is not addressed here.
- **No browser-state namespacing.** Storage keys stay at their conventional values in every repository.
- No new `judo.sh` sub-command or flag. Selection lives in properties files only.
- No change to how the React application itself is generated.
- No deduplication of the model transformation (moot: only one frontend model module is generated).

## Decisions

### D1: Reuse `frontendType` as the selection declaration; do not add `frontendTargets`

The list semantics, the per-type packaging loop, and the opt-out/opt-in build activation pattern already exist. Adding `runtime` as a recognised value requires a value-recognition helper and condition wiring, and nothing structural.

*Alternative considered — a separate `frontendTargets` parameter:* rejected. Two overlapping selectors for one concept, every condition site would have to decide which wins, and the packaging loop would be duplicated. Reviewers pushed back on it.

*Alternative considered — a `judo.sh --frontend` flag:* rejected. Selection is a property of the project, not of an invocation.

### D2: The runtime is declared alone; inherited multiplicity behaviour is left untouched

**Revised.** The original decision excluded the runtime from the frontend multiplicity count, so that adding `runtime` to a React project would not move the React context path. That rule only existed to make `react,runtime` safe. With `react,runtime` no longer supported, the rule has no purpose, and keeping it would mean this change permanently alters an inherited `develop` helper for a case that can no longer occur.

Therefore:

- `isMultipleFrontend()` is restored to its `develop` form — multiplicity over all declared entries, no implementation excluded.
- Validation rejects `runtime` co-declared with anything else, which is what actually guarantees the React path never moves.

| `frontendType` | React path | Runtime path |
| --- | --- | --- |
| `react` | `/{model}/{actor}` | — |
| `runtime` | — | `/{model}/{actor}` (was `/{model}_runtime/{actor}`; superseded by `drop-branch-runtime-path-namespacing` (`d713e65`)) |
| `react,runtime` | *generation fails* | *generation fails* |

*Alternative considered — keep excluding the runtime from the count:* rejected. It modifies inherited behaviour to protect against a combination that is now rejected outright. Rejecting the combination is both stronger and smaller.

### D3 (superseded by `drop-branch-runtime-path-namespacing` (`d713e65`)): the runtime was first kept at its `_runtime` context-path namespace

*Superseded:* `d713e65` serves the runtime actor on the standard context path `/{model}/{actor}`, and Tatami `69ba0e76` moved the suites with it. The original reasoning is kept below as history.

With one frontend per project there is no collision, so the runtime could serve at the plain `/{model}/{actor}` and both engines would then have byte-identical URLs — attractive for the dual-engine end-to-end comparison.

It was originally deliberately **not** done. The `_runtime` path is already implemented, and every currently-passing runtime end-to-end suite, generated Playwright config, and runbook URL depends on it. Changing it would push churn into exactly the test material this revision is meant to protect, for a cosmetic gain. The end-to-end topology distinguishes the two engines by deployment, not by path, so identical paths buy nothing there either.

*Alternative considered — make the runtime postfix conditional like React's:* rejected as above, and it would additionally make the runtime's own path depend on the declaration, reintroducing a moving-URL class of bug.

### D4: Browser state is not namespaced — isolation comes from separate deployments

**Withdrawn.** The original decision derived a `judo:<base-path>:` prefix for every storage key in both frontends, because two applications on one origin share origin-scoped storage and would overwrite each other's `oidc.user:{authority}:{client_id}` entry.

Removing same-origin parallel serving removes the premise. Two frontends now live in two deployments on two origins, and the browser isolates them for us. Consequences:

**This change removes the reason the namespacing existed; it does not contain the removal.** The keys live in the two frontend repositories, so the code removal is owned there, each with its own requirement so a future change cannot reintroduce it silently:

- `judo-ui-react-template@drop-branch-storage-namespacing` — 8 files: the module, its test, and six consumers. This is the materially dangerous side: it rewrote the OIDC key unconditionally with no read-through fallback, **and** routed the application's entire data-store key space through the same helper in both storage drivers. Merging it would have signed out every existing deployment's users on upgrade, unannounced.
- `judo-frontend-runtime@drop-branch-storage-namespacing` — 13 files across `@judo/core`, `@judo/app-shell`, `@judo/auth` and `@judo/i18n`, plus the runtime prop surface.

Neither blocks the other, and neither blocks this change. All three are cleanup on an unmerged draft PR rather than reverts of released behaviour, so none needs a migration path.

Cross-repository coordination of a storage convention disappears entirely, along with the `@judo/*` release dependency that blocked the original acceptance scenarios.

*Alternative considered — keep the namespacing but make it opt-in and backward-compatible (read new key, fall back to legacy):* rejected for now. It is the correct shape *if* multi-frontend serving is ever proposed, and it should be that proposal's content. Carrying it here means maintaining an unused mechanism whose only consumer was withdrawn.

### D5: Runtime application configuration is project-derived, environment-overridable

**Kept.** Authentication issuer, backend base URL, model location, and redirect targets are computed from the generated project's own configuration, with environment variables retained as explicit overrides. The existing inconsistency where the application reads one environment variable name while the configuration module defines another is resolved to a single name.

This is independent of frontend selection: the hardcoded Tatami issuer and backend URL are a defect in any deployment, and the runtime frontend cannot be offered as a supported choice while it points at another project's test environment. It stays in this change because it is a precondition of the capability this change introduces.

### D6: Dev-server ports are assigned per actor and are overridable

**Kept, narrowed.** A deterministic base port plus a per-actor offset, overridable by an explicit environment variable. The per-*frontend* dimension of the original decision is dropped: two frontend implementations of one project can no longer coexist, so only actors can collide.

### D7: Host-based routing

**Withdrawn** together with parallel serving. There is no second application to route to.

## Risks / Trade-offs

- **The reverts must not damage co-located work on the same branch.** The `judo-frontend-runtime` and `judo-ui-react-template` branches carry substantial unrelated-but-wanted work: the `data-testid` contract, navigation and confirmation-semantics fixes, table-interior selectors. The storage-namespace commits are separable, but they were not authored in isolation → revert by content, not by whole-commit revert, and verify afterwards that no test-id or navigation change was lost. Task 13 covers this explicitly.
- **`build-frontend-runtime.sh` and the generated Playwright configs encoded the `_runtime` path.** First kept stable by D3; superseded by `drop-branch-runtime-path-namespacing` (`d713e65`), which moved the path, with the Tatami suites following in `69ba0e76`.
- **Removing `defaultFrontend` is a parameter deletion.** Mitigated: the parameter was introduced on this unmerged branch and never released, so no released project can reference it. Any local working copy that set it must delete the line, which is the documented upgrade note.
- **The runtime-exclusivity validation is a new failure mode.** A project that (incorrectly) declared `react,runtime` on this branch will now fail generation instead of producing two frontends. This is intended, and the message must name the fix. No released project can be in that state.
- **Existing projects regenerate against a changed template** → mitigated by derived defaults: absent `frontendType` means React, and the runtime is never enabled implicitly. The inherited multiplicity and postfix behaviour is restored to `develop`, so the React output is byte-identical.

## Rollback Plan

This change no longer enables a staged migration, so the phased sequence it previously documented is removed. What replaces it is the rollback of the withdrawn work, ordered so that the highest-severity item lands first and independently:

| Step | Scope | Independently mergeable |
| --- | --- | --- |
| 1 | Revert React-template storage namespacing (`judo-ui-react-template`) | **Yes** — fixes the forced-logout defect on its own |
| 2 | Revert runtime storage namespacing (`judo-frontend-runtime`) | Yes |
| 3 | Remove `defaultFrontend`, root-path arbitration, landing-page frontend listing | Yes |
| 4 | Restore `isMultipleFrontend` to `develop`; add runtime-exclusivity validation | Yes |
| 5 | Documentation | Follows 3 and 4 |

Steps 1 and 2 are pure reverts and should be reviewed as such — a reviewer should be able to confirm them by diffing against the pre-change file, with no design argument required.

## Single-actor root path resolution (investigation 1.3)

Retained because the runtime frontend can be the single-actor root-path owner:

- `StoredVariableHelper.shouldGenerateSingleActorApplication()` reads the `generateSingleActorApplication` generator property (default `false`) and throws if it is combined with `generateWebrootModule` + default web-root content.
- The landing bundle is suppressed structurally, not by a separate flag: `shouldGenerateWebrootModule()` returns `false` whenever single-actor mode is on.
- The root path value comes from the **`singleApplicationPath` generator property**, consumed directly as a Handlebars context variable in both `frontend-react/actor/pom.xml.hbs` and `frontend-runtime/actor/pom.xml.hbs`: when set it becomes the `Web-ContextPath`, otherwise `/`.
- Both frontend templates apply that branch unconditionally. With only one frontend declared this can no longer produce a context-path conflict, so the conditional root-path arbitration the original design required is **not needed** and is removed with `defaultFrontend`.
- `StoredVariableHelper` already exposes `baseUrl` and `authenticationUrl`, so the hardcoded backend URL and authentication issuer can be replaced without introducing new generator parameters (D5).

## Authentication redirect registration (investigation 1.1)

*Resolved, and simplified by the revision.* Redirect registration is **not** template-owned. Each actor's Keycloak client is created by the ASM→Keycloak transformation (`runtime/judo-tatami-base/judo-tatami-asm2keycloak/src/main/epsilon/transformations/keycloak/modules/client.etl`), which sets `redirectUris = ["*"]` and `publicClient = true`; accepted web origins come from the `cors.allowOrigin` OSGi configuration (`KeycloakRealmSynchronizerComponent`, wildcard by default). The generated realm import (`keycloak-theme/test-users-realm.json.hbs`) ships an empty `clients` array.

With one frontend per deployment there is exactly one redirect target per actor, so no registration change is required at all. Deployments that have narrowed `redirectUris` or `cors.allowOrigin` by hand continue to manage their own single target.

## Resolved Questions

- **`defaultFrontend` naming** — moot: the parameter is withdrawn.
- **Optional host-based routing (D7)** — moot: withdrawn.
- **Whether the runtime should adopt the React context path now that it is alone** — settled: no, see D3.
- **Whether browser-state namespacing should be kept as dormant, opt-in infrastructure** — settled: no, see D4. It belongs to whichever change reintroduces multi-frontend serving, if any.
