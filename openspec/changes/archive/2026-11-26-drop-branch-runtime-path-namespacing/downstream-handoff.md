# Downstream handoff: `judo-tatami-tests`

Ordering: this change lands first, because the runtime actor's URL is produced by this template.
The follow-up change in `judo-tatami-tests` (branch `feature/JNG-6411_Unify_data_testId_contract`)
then moves every remaining reference from `/{model}_runtime/{actor}/` to `/{model}/{actor}/`.

Inventory taken at implementation time, source files only (generated `models/**` output, `.karaf`
logs, `dist/` artefacts, `node_modules` and archived `openspec/changes/**` history excluded — those
are regenerated or are historical records, not edit targets):

| # | File | Line | Occurrence |
| --- | --- | --- | --- |
| 1 | `generator-template/src/main/resources/github/workflows/playwright-e2e.yml.hbs` | 123 | `PLAYWRIGHT_BASE_URL: …/{{ model.name }}_runtime/{{actorPath actor.name}}/` — the workflow **template**; regenerating fixes the five CI lines below |
| 2 | `.github/workflows/playwright-e2e.yml` | 119 | `…/ActionGroupTest_runtime/God/God/` (generated from #1) |
| 3 | `.github/workflows/playwright-e2e.yml` | 240 | `…/CRUDActionsTest_runtime/actors/Actor/` (generated from #1) |
| 4 | `.github/workflows/playwright-e2e.yml` | 361 | `…/OperationParametersTest_runtime/Actor/` (generated from #1) |
| 5 | `.github/workflows/playwright-e2e.yml` | 482 | `…/RelationTest_runtime/Actor/` (generated from #1) |
| 6 | `.github/workflows/playwright-e2e.yml` | 603 | `…/DebateTest_runtime/Actor/` (generated from #1) |
| 7 | `verify-runtime-e2e-workflow.sh` | 8 | `grep -Fq '_runtime/{{actorPath actor.name}}/'` — a guard that **asserts** the namespace; it must be restated, not merely updated, or it will fail the regenerated workflow |
| 8 | `RuntimeE2ETests.md` | 9 | runbook prose: "The runtime keeps its `_runtime` context path." |
| 9 | `RuntimeE2ETests.md` | 12 | runbook example URL `http://localhost:8181/RelationTest_runtime/Actor/` |
| 10 | `RuntimeE2ETests.md` | 82 | runbook `PLAYWRIGHT_BASE_URL=http://localhost:8181/RelationTest_runtime/Actor/` |
| 11 | `models/RelationTest/application/e2e/relation_test__actor/playwright/tests/ApiHelper.spec.ts` | 15 | test fixture `{ url: () => 'http://localhost:8181/RelationTest_runtime/Actor/' }` — the only occurrence inside test material, and it is a *stub page URL*, not a live address |

Confirmations that bound the follow-up's size:

- **No test logic depends on the path.** `ApiHelper` derives the actor origin from the page under
  test, and the base URL is supplied externally through `PLAYWRIGHT_BASE_URL`. Occurrence #11 is a
  fabricated `page.url()` for a unit-level assertion; any well-formed actor URL satisfies it.
- **#2–#6 are generated from #1**, so the follow-up edits one template plus one guard script, and
  regenerates.
- **In-flight specs still assert the namespace** — `openspec/changes/react-template-e2e-parity` and
  `openspec/changes/unified-testid-e2e-runtime` both contain `_runtime` requirements. Those are
  planning artifacts in that repository and are the follow-up change's business, not this one's.
