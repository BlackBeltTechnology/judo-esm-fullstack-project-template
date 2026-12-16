# Tasks

Ordering note: every task below is confined to the runtime frontend and its documentation. The
classic postfix mechanism (`frontendTypePostfix`, `isMultipleFrontend`, the React actor's `_react`
postfix) is `develop`-era behaviour and is deliberately untouched — see design D3. Task 4.2 is the
guard that proves it stayed untouched.

## 1. Contract assertions first

- [x] 1.1 Restate the three `_runtime` expectations in `FrontendContextPathMatrixTest` as the
      model-and-actor path, and verify the test now fails against the unchanged templates — proving
      the assertions bind to the behaviour this change alters rather than passing vacuously.
- [x] 1.2 Add a single-actor runtime assertion covering the case design D2 identifies as broken
      (root context path vs. a generation-fixed resource path), and verify it fails before the
      template change.

## 2. Runtime actor templates

- [x] 2.1 Remove the implementation-identifying segment from the runtime actor's `Web-ContextPath`
      and injected `base href` in `frontend-runtime/actor/pom.xml.hbs`, leaving the single-actor
      branch as it is; verify the assertions from 1.1 pass.
- [x] 2.2 Derive the UI model location in `frontend-runtime/actor/src/App.tsx.hbs` from the served
      path the same way the router base already is, keeping only the model file name templated;
      verify the assertion from 1.2 passes and that the file no longer computes its base path by
      two different means.

## 3. Generated documentation

- [x] 3.1 Update the `frontendType` description in `generator-parameter.properties.hbs` so it no
      longer advertises a runtime-specific serving path; verify by generating a project and reading
      the emitted properties file.
- [x] 3.2 Update the frontend path table and its surrounding note in
      `agent-docs/deployment/build-process.md.hbs`; verify the generated guide states one path shape
      for both implementations and no longer claims the runtime has a permanent separate path.
- [x] 3.3 Confirm no template file was added or removed by this change, so `fullstack-project.yaml`
      registration is unchanged; verify by diffing the registration list against its pre-change
      state.

## 4. Acceptance by generation

- [x] 4.1 Generate a runtime project, build its actor bundle, and verify the actor and its UI model
      are both served under the model-and-actor path, with no request to an implementation-named
      path.
- [x] 4.2 Generate a React project and verify its output is byte-identical to the pre-change
      generation, proving the classic postfix mechanism and the React context path were not
      affected.
- [x] 4.3 Generate a single-actor runtime project and verify the actor owns the root path and
      resolves its UI model under that root, closing the defect design D2 identifies.
- [x] 4.4 Verify the rejected combination still fails generation with its existing message, so this
      change did not weaken the runtime-declared-alone restriction that makes the shared path safe.

## 5. Downstream handoff

- [x] 5.1 Record in this change that `judo-tatami-tests` still addresses the runtime actor at the
      removed path in its generated CI workflow, runbook, workflow template and one test fixture,
      and that its follow-up change is ordered after this one; verify by listing those occurrences
      so the follow-up has an exact inventory rather than a description.


Verification record: `verification-notes.md` (includes the two substituted verification
methods for 4.1 and 4.3, and the approved `base href` single-actor guard).
Downstream inventory: `downstream-handoff.md`.
