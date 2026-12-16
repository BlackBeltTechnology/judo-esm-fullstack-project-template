# Verification record

## What was verified by generation

Harness: `judo-esm-fullstack-project-template-test` (northwind, 5 actors).

- **Runtime project (task 4.1).** `mvn generate-sources -DfrontendType=runtime`. All five actor
  POMs render `<Web-ContextPath>/${model-name}/${actor-name}</Web-ContextPath>` and
  `<base href="/${model-name}/${actor-name}/">`; no `_runtime` occurrence remains anywhere in the
  generated `frontend-runtime/` tree. Each `App.tsx` renders one derived `basePath` feeding both
  `modelSource={`${basePath}/models/northwind-ui.model`}` and `router.basePath`.

  The UI model's reachability under the served path was traced through the generated files rather
  than asserted by an HTTP request: `package.json` `copy-models` places the model in
  `public/models/`, Vite emits it to `dist/models/`, and the bundle instruction
  `Include-Resource: /=${project.basedir}/dist` mounts `dist` at the context-path root. Therefore
  the model is served at `<context-path>/models/<model>-ui.model`, which is exactly what the
  application now requests.

- **React project (task 4.2).** Generated once from the pre-change templates (stashed) and once
  from the changed templates. `diff -r` over the whole generated `application/` tree — including
  `frontend-react` — reports **no differences**. Design D3 held: the classic postfix mechanism and
  the React context path are untouched. (Root-level differences were limited to the two intended
  documentation edits plus environment noise from `judo-version-updater-maven-plugin`.)

- **Rejected combination (task 4.4).** `mvn generate-sources -DfrontendType=react,runtime` still
  fails with the existing message: *"The 'runtime' frontend cannot be combined with another
  frontend implementation; it is deployed on its own. Declare 'frontendType=runtime' alone."*

## Where the verification method was substituted, and why

Two verifications in task 4 could not be performed as written in this environment. In both cases
the behaviour is implemented and asserted; only the *method* differs, and each substitute was
confirmed to fail against the pre-change templates before it passed against them.

1. **Building the actor bundle (task 4.1, second half).** The generated project is not buildable
   standalone here: its parent POM version is the unresolved `${revision}` of the template build,
   and the frontend needs `@judo/*` packages from the private registry. `mvn package` inside the
   generated `frontend-runtime` fails at POM resolution, before any template-related step.
   **Substitute:** the resource-layout trace above, plus
   `RuntimeActorServedPathTemplateTest.multiActorRuntimeIsServedAtTheModelAndActorPath`, which
   renders the actual `pom.xml.hbs` and asserts the bundle instruction and `base href` directly.
   An end-to-end HTTP confirmation remains for CI or a machine with registry access.

2. **Generating a single-actor runtime project (task 4.3).** The test harness hardcodes its
   `templateParameters`, so `generateSingleActorApplication` cannot be supplied, and its model has
   five actors — single-actor generation is not producible from it.
   **Substitute:** `RuntimeActorServedPathTemplateTest.singleActorRuntimeOwnsTheConfiguredRootPath`
   renders `pom.xml.hbs` in single-actor mode for both shapes: with no `singleApplicationPath` the
   actor takes `/` and no `base href` is injected (the built `index.html` already carries
   `<base href="/">`); with `singleApplicationPath=/northwind` the actor takes that path and the
   `base href` follows it. Combined with
   `applicationLocatesItsModelRelativeToTheServedPath`, the model resolves under whichever root the
   actor owns — the defect design D2 identified is closed.

## Scope extension recorded

`frontend-runtime/actor/pom.xml.hbs` had **no single-actor guard around the `base href` replacer**,
unlike `frontend-react`, which wraps it in `{{# unless shouldGenerateSingleActorApplication }}`. With
`modelSource` now derived from `document.baseURI`, an unguarded `base href` of
`/{model}/{actor}/` would have left single-actor mode pointing at a path the bundle does not serve —
the very defect D2 exists to close. The guard was therefore added, emitting `base href` only when a
`singleApplicationPath` is configured. Approved before implementation.

## Test inventory added by this change

- `judo-esm-fullstack-project-template-common` — `FrontendContextPathMatrixTest`: three restated
  assertions plus `runtimeModelSource()` and two model-source tests (4 failed pre-change).
- `judo-esm-fullstack-project-template-application` — `RuntimeActorServedPathTemplateTest`: renders
  the runtime templates themselves; 3 tests, all 3 failed pre-change.
