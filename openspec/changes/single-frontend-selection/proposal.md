## Why

The branch `feature/JNG-6411_Unify_data_testId_contract` taught this template to serve two
frontend implementations of the same actor from one origin: `frontendType=react,runtime`, a
`defaultFrontend` parameter deciding which one owns the root path, a fixed `_runtime` path
namespace for the other, and a landing page listing every declared frontend.

That topology has been withdrawn. Each engine now gets **its own deployment** — own backend,
own database, own origin — so nothing needs to arbitrate a shared root path, and no browser
state needs to be partitioned to keep two frontends from overwriting each other.

The same-origin design also caused real harm on the way: it forced browser-storage key
namespacing into the generated applications, which in the React template's case rewrote the
OIDC session key unconditionally and would have signed out every existing user on upgrade.
That is being removed in the two frontend repositories; this change removes the reason it was
introduced.

**What must not be lost:** the comma-separated `frontendType` parsing, `isMultipleFrontend`,
`frontendTypePostfix`, the React context-path loop and the Karaf feature loop all existed on
`develop` before this branch. They serve multiple *classic* frontends and remain supported.
This change narrows what the branch added; it does not roll back `develop`.

## What Changes

### Kept and completed

- **`runtime` as a recognised `frontendType` value**, selected explicitly. A project declares
  one implementation and gets exactly that one.
- **`develop`-era list semantics for classic frontends.** Multiplicity counts all declared
  entries with no implementation excluded — restoring the branch's alteration of that rule.
- **Declaration-driven build activation and packaging.** Only the declared implementation is
  built and only it is packaged; a declaration that produces no artifact fails loudly rather
  than yielding a half-populated assembly.
- **Rejection of unknown values**, naming the offending value and listing the supported ones.
- **Project-derived runtime configuration**, overridable per deployment, replacing the
  Tatami-specific hardcoded issuer, backend URL and dev port.
- **Non-colliding per-actor development ports.**

### Withdrawn

- **`runtime` co-declared with any other implementation** is rejected, with a message stating
  the runtime frontend is deployed on its own. `react,runtime` no longer generates.
- **The `defaultFrontend` parameter** is removed, including its derivation from the first
  `frontendType` entry, its validation, its tests, and its appearance in
  `generator-parameter.properties.hbs` and generated documentation. With one implementation
  per deployment there is nothing to arbitrate.
- **The multi-frontend listing on the landing page.** It lists actors, not implementations, as
  before this branch.
- **Generated documentation describing two frontends reachable at once**, browser-profile
  workarounds, and the staged-migration sequence.

### Retained deliberately

- **The runtime's `_runtime` context path** — *superseded by `drop-branch-runtime-path-namespacing` (`d713e65`)*. It was first retained because the
  Tatami E2E suites addressed the runtime at that path; it has since been removed on the
  unreleased branch, and the runtime is served at `/{model}/{actor}` (Tatami `69ba0e76`).

## Impact

- Affected capabilities: `frontend-target-selection`, `runtime-frontend-configuration`.
- **`react,runtime` stops generating.** Any project or script declaring it must pick one. This
  is the intended narrowing, and the rejection message must say so plainly.
- **`defaultFrontend` disappears** from the generator parameter surface. A project still
  passing it gets an unknown-parameter path, not silent acceptance.
- **Two deployments are now required to run both engines.** `judo-tatami-tests@react-template-e2e-parity`
  owns that: one assembly per engine, separate origins and datasets, two independent CI jobs
  with isolated HTTP/SSH/RMI ports and `KARAF_DATA` directories.
- **Sibling changes remove the storage namespacing** this topology forced:
  `judo-ui-react-template@drop-branch-storage-namespacing` and
  `judo-frontend-runtime@drop-branch-storage-namespacing`. They are independent of this change
  and of each other.
- **Umbrella:** `judo-ng@unify-frontend-selection` holds the cross-repo contract and ordering.

## Non-Goals

- **No rollback of `develop`-era multi-frontend machinery.** Comma-separated parsing,
  `isMultipleFrontend`, `frontendTypePostfix` and the context-path and feature loops stay.
- **No change to the runtime's `_runtime` path** — *superseded by `drop-branch-runtime-path-namespacing` (`d713e65`)*: the path change was made in that
  separate change, not here.
- **No re-introduction of same-origin serving**, in any form, including an unused flag. If it
  is ever needed again, it is a fresh proposal with an explicit upgrade path.
- **No storage-key work here.** That belongs to the two frontend repositories, which own the
  keys.
