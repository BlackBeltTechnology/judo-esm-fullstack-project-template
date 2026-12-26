## Why

The branch `feature/JNG-6411_Unify_data_testId_contract` gives the runtime frontend a fixed
`_runtime` context-path namespace: `/{model}_runtime/{actor}` instead of the `/{model}/{actor}`
every other frontend uses. It exists for exactly one reason, stated in its own commit message
(`4b022aa`, "derive the runtime frontend's URLs from where it is served"):

> With two frontends of one actor the addresses collide.

That premise has been withdrawn. `single-frontend-selection` rejects `frontendType=react,runtime`
outright, so two frontends of one actor can no longer be generated into one deployment, and no
address can collide. A project that needs both deploys them separately — separate container,
separate origin. The namespace therefore solves a problem that can no longer occur, while
permanently making the runtime frontend's URL differ from every other frontend's.

Verified state: `frontend-runtime` does not exist on `develop` at all, and both commits that
introduce `_runtime` (`4b022aa`, `ff566c6`) are contained only by the feature branch. Nothing is
released, no deployment is addressed by that path in production, and there is no migration
question. **This is branch cleanup — removing a workaround for a withdrawn topology — not a
revert of released behaviour.**

`single-frontend-selection` design decision D3 deliberately kept the namespace, but its stated
reason is not architectural:

> every currently-passing runtime end-to-end suite, generated Playwright config, and runbook URL
> depends on it. Changing it would push churn into exactly the test material this revision is
> meant to protect.

That reasoning is circular — it protects the tests from a change the tests exist to follow — and
the dependency it cites is smaller than assumed. In `judo-tatami-tests` the path appears in five
generated CI lines, three runbook lines, one workflow template line and one test fixture string.
**No test logic depends on it:** `ApiHelper` derives the actor origin from the page under test,
and the base URL is supplied externally through `PLAYWRIGHT_BASE_URL`.

This change is the fourth and last member of a family already proposed against this branch, each
removing a workaround whose only justification was two frontends sharing one origin:
`judo-ui-react-template@drop-branch-storage-namespacing`,
`judo-frontend-runtime@drop-branch-storage-namespacing`, and this one.

## What Changes

- **The runtime actor is served at the same context path shape as any other frontend.** Its
  bundle `Web-ContextPath` and injected `base href` become `/{model}/{actor}`, with the
  single-actor root-path branch unchanged.
- **The runtime application stops hardcoding its own served path.** `App.tsx` currently builds
  `modelSource` from a literal `/{model}_runtime/{actor}/models/…` while, three lines below,
  `router.basePath` derives the same path from `document.baseURI`. The model source is derived
  the same way, removing the inconsistency and satisfying the existing
  `runtime-frontend-configuration` requirement that the served path is not hardcoded.
- **The generator's context-path assertions drop to a single shape.** The three
  `_runtime`-expecting assertions in `FrontendContextPathMatrixTest` are restated for the plain
  path, keeping the single-actor and rejected-combination cases as they are.
- **Generated documentation stops describing a runtime-specific URL** in
  `generator-parameter.properties.hbs` and the deployment build-process guide.
- **BREAKING (unreleased branch only):** anything addressing the runtime actor at
  `/{model}_runtime/{actor}` must move to `/{model}/{actor}`. Only feature-branch consumers can
  be in that state; `judo-tatami-tests` is the one known consumer and follows in its own change.

### Explicitly not changed

- **The classic frontend postfix mechanism.** `frontendTypePostfix`, `isMultipleFrontend`, and
  the React actor's `_react` postfix predate this branch on `develop` and serve multiple *classic*
  frontends. They are untouched, including the case where they currently evaluate to an empty
  postfix.
- **`frontendType` selection, its validation, and the runtime-declared-alone restriction.**
- **Per-actor development server ports.** Their justification is two actors, not two frontends,
  so it survives the withdrawn topology.

## Capabilities

### New Capabilities

<!-- none -->

### Modified Capabilities

- `frontend-target-selection`: the served context path of the declared frontend implementation is
  the same shape for every implementation; no implementation carries an identity-bearing path
  namespace. Introduced as a delta by the in-flight `single-frontend-selection` change, which this
  change amends (see Impact).
- `runtime-frontend-configuration`: the requirement that the served path is not hardcoded is
  extended to cover the application's model source, not only its authentication redirect targets.

## Impact

- Affected code: `frontend-runtime/actor/pom.xml.hbs` (context path, `base href`),
  `frontend-runtime/actor/src/App.tsx.hbs` (`modelSource`),
  `FrontendContextPathMatrixTest.java` (three assertions),
  `generator-parameter.properties.hbs` and `agent-docs/deployment/build-process.md.hbs` (prose).
- **No template file is added or removed**, so `fullstack-project.yaml` registration is unchanged;
  every edit is to an already-registered template's content.
- **Amends `single-frontend-selection` D3.** That change is in progress (41/46 tasks) and is the
  source of both capabilities modified here, so it lands first; this change reverses one decision
  inside it rather than duplicating it.
- **Downstream consumer:** `judo-tatami-tests` addresses the runtime actor at the `_runtime` path
  in its generated CI workflow, runbook, workflow template and one test fixture. That repository
  follows in its own change, after this one, because its URL is derived from this template.
- **Open question, not decided here:** the shared CI environment
  (`tatami-tests.judo.technology`) currently distinguishes the two frontends by path. Without the
  namespace it needs a second origin — port, subdomain, or separate host — to serve both. That is
  an infrastructure decision owned by the deployment, and it is the reason both frontends were
  never simultaneously reachable by design in the first place.

## Non-Goals

- **No reintroduction of a path namespace in any form**, including an unused or opt-in one. If two
  frontends must ever share an origin again, that is a fresh proposal with an explicit upgrade
  path — and it would also have to re-answer the browser-storage isolation question the sibling
  changes are removing.
- **No change to the classic `_react` postfix or the multiplicity rule**, which are `develop`-era
  behaviour for a different use case.
- **No tatami-side work.** The suite, its runbook and its CI follow separately.
- **No deployment topology decision.** How a shared environment serves both frontends is out of
  scope here.
