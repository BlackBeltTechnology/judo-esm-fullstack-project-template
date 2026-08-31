## Context

See `proposal.md` — Why, for the motivation and the branch-cleanup framing. The technically
relevant current state, verified against source:

| Fact | Evidence |
| --- | --- |
| The runtime bundle's path is a hardcoded literal, not a postfix expression | `frontend-runtime/actor/pom.xml.hbs:37` — `/${model-name}_runtime/${actor-name}` |
| The React bundle's path *is* a postfix expression, and that expression predates this branch | `frontend-react/actor/pom.xml.hbs:37` on `origin/develop` — `{{ frontendTypePostfix frontendType '_react' }}` |
| `frontendTypePostfix` / `isMultipleFrontend` are `develop`-era | present in `EsmProjectHelper` on `origin/develop` |
| `frontend-runtime` does not exist on `develop` at all | `git ls-tree origin/develop` matches nothing |
| Both `_runtime` commits are feature-branch only | `git branch --contains 4b022aa ff566c6` |
| The runtime app already derives its router base from the served path | `App.tsx.hbs:21` — `new URL(document.baseURI).pathname` |
| …but hardcodes the same path for its model source | `App.tsx.hbs:11` — `/{{ model.name }}_runtime/{{ actorType.name }}/models/…` |
| The bundle serves `dist/` at the context-path root | `pom.xml.hbs:39` — `Include-Resource: /=${project.basedir}/dist` |
| The context path has a single-actor branch; `modelSource` has none | `pom.xml.hbs:30-38` vs. `App.tsx.hbs:11` |

The last two rows are load-bearing. Because `dist/` is mounted at the context-path root, the model
file is reachable at `<context-path>/models/<model>-ui.model`. In single-actor mode the context
path becomes `singleApplicationPath` or `/`, while `modelSource` still names
`/{model}_runtime/{actor}/models/…`. **Single-actor runtime projects therefore appear to request
their model from a path the bundle does not serve.** This has not been exercised, so it is stated
as a reading of the templates rather than a reproduced failure — but it is the same class of
defect the namespace removal is addressing, and it decides D2.

## Goals / Non-Goals

**Goals.** Make the runtime frontend's served path indistinguishable in shape from any other
frontend's, so no consumer can encode "which implementation is this" into a URL. Remove the last
place where the runtime application asserts its own address instead of observing it. Keep the
generator's context-path matrix expressive enough to still prove single-actor ownership and the
rejected combination.

**Non-Goals.** No change to `develop`-era postfix behaviour, to `frontendType` selection or its
validation, to per-actor dev-server ports, or to how any consumer deploys. No decision about how a
shared environment serves two frontends — see Open Questions.

## Decisions

### D1: A plain path, not a runtime-flavoured postfix expression

The runtime bundle's context path becomes `/${model-name}/${actor-name}`, matching what the React
bundle resolves to whenever a single frontend is declared.

*Rejected:* mirroring React exactly with
`/${model-name}{{ frontendTypePostfix frontendType '_runtime' }}/${actor-name}`. It looks
symmetric, but `frontendTypePostfix` returns non-empty only when `isMultipleFrontend` is true, and
`single-frontend-selection` already rejects the runtime co-declared with anything. The expression
would therefore be unreachable by construction — a dead branch that reads like a live one, and a
seam through which a path namespace could return quietly. A literal path states the actual rule:
the runtime is always alone, so it never carries a postfix.

*Rejected:* keeping the namespace and making it configurable. That preserves the withdrawn
topology as an option nobody can use, and the proposal's Non-Goals exclude it.

The single-actor branch (`singleApplicationPath`, else `/`) is untouched: it already gives the
declared frontend the root path, and with one implementation per project there is nothing to
arbitrate.

### D2: The model source is observed, not asserted

`modelSource` is derived from the served path the same way `router.basePath` already is, rather
than being re-templated to `/{model}/{actor}/models/…`.

Deriving is preferred over re-templating for three reasons, in increasing order of weight:

1. It removes the inconsistency of one file computing its base path twice by two different means.
2. It satisfies the existing `runtime-frontend-configuration` requirement *Served path is not
   hardcoded*, which today is honoured for redirect targets but not for the model source.
3. It repairs the single-actor case described in Context. Re-templating to `/{model}/{actor}` would
   drop the `_runtime` segment and still be wrong wherever the context path is not
   `/{model}/{actor}` — which is exactly single-actor mode.

Only the model file's *name* stays templated; its location is whatever the application is served
from.

*Rejected:* passing the model source in from the generated configuration module. It is the same
hardcoding moved one file away, and the configuration module's job is deployment-overridable
values, not the application's own address.

### D3: The classic postfix mechanism is out of scope, including where it is currently unreachable

`frontendTypePostfix`, `isMultipleFrontend`, and the React actor's `_react` postfix stay exactly
as they are.

It is tempting to remove them in the same pass, since `isMultipleFrontend` cannot be true for the
runtime combination any more and the `_react` postfix is consequently unreachable *for that
combination*. That reasoning does not extend: the mechanism serves multiple **classic** frontends,
which `single-frontend-selection` deliberately preserved, and it is `develop`-era behaviour rather
than anything this branch introduced. Touching it would widen a cleanup change into a rollback of
inherited behaviour — the exact criticism this branch is already under review for.

### D4: This change lands after `single-frontend-selection`, and amends it rather than restating it

`single-frontend-selection` introduces both capabilities modified here and is in progress. Its D3
explicitly keeps the namespace, so that decision is reversed here by name, with the reasoning
recorded in `proposal.md` — the cited dependency turned out to be documentation and generated
output, not test logic.

*Rejected:* editing `single-frontend-selection` in place. It is far along (41/46 tasks) and parts
of it are verified against generated output; reopening it would invalidate that verification for a
decision that is separable. A named amendment also leaves the reversal auditable, which matters
because the original decision was deliberate rather than accidental.

## Risks / Trade-offs

| Risk | Mitigation |
| --- | --- |
| A consumer still addresses `/{model}_runtime/{actor}` and 404s after regeneration. | Only feature-branch consumers can be in that state, and `judo-tatami-tests` is the one known case; it follows in its own change, ordered after this one. Nothing released uses the path. |
| Deriving `modelSource` at render time fails where `document.baseURI` is absent or unexpected. | `router.basePath` already depends on exactly that value in the same component, so this introduces no new dependency — it removes an inconsistency with one. |
| The single-actor repair is asserted from reading, not from a reproduced failure. | The implementation carries a generation-level assertion for the single-actor case, so the claim is proven or disproven by a test rather than left as prose. |
| Removing the namespace pushes the two-frontend distinction onto deployment, where nothing yet provides a second origin. | Stated as an Open Question and owned by the deployment; it is not introduced by this change — the namespace was the workaround that hid it, and it only ever worked because the two frontends were co-hosted, which is no longer producible. |
| A future change reintroduces a namespace to "support" two frontends again. | The proposal's Non-Goals reject that in any form, including unused or opt-in, and D1 removes the expression it would most naturally hide in. |

## Migration Plan

1. Restate the runtime bundle's `Web-ContextPath` and injected `base href` without the namespace,
   leaving the single-actor branch as it is.
2. Derive `modelSource` from the served path, keeping only the model file name templated.
3. Update the three `_runtime` assertions in `FrontendContextPathMatrixTest`, and add the
   single-actor runtime assertion that D2's repair implies.
4. Update the prose in `generator-parameter.properties.hbs` and the deployment build-process guide.
5. Regenerate a runtime project and confirm the actor and its model are both served under
   `/{model}/{actor}`; regenerate a React project and confirm its output is byte-identical to
   before, proving D3 held.

**Rollback:** revert the change. Nothing is released, no deployment addresses the new path yet, and
no data or stored state is involved.

## Resolved Questions

- **How does a deployment serve both frontends once neither carries an identifying path?**
  Settled: **two Karaf instances on different ports**, each serving one implementation at the same
  context path. Origin separation replaces path separation, which is where it belongs — the browser
  then isolates the two applications for free, and no application-level namespacing is needed. This
  is also what makes the sibling storage-namespacing removals safe.

## Open Questions

- **What must a generated project provide so two of its Karaf instances can run at once?** The
  generated launcher currently offsets only the HTTP port; a second instance would still contend on
  the shell and RMI ports and would not start. Deferred deliberately: it changes no requirement,
  decision, or task in this change — those live in the launcher and its properties, not in the
  frontend templates — and it is a multi-instance capability worth having regardless of how many
  frontend implementations exist. It is owned at `judo-ng@unify-frontend-selection` level.

  **Ordering consequence, stated so it is not discovered later:** until that capability exists, this
  change makes the two implementations *addressable* the same way but not yet *simultaneously
  runnable* from one generated project. Nothing regresses — they were never simultaneously runnable,
  since co-declaring them is rejected — but the two-implementation E2E goal depends on that separate
  work, not on this change.
