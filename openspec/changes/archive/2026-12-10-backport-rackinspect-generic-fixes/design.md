# Design

## Context

See proposal.md - Why. Evidence gathered while exploring (RackInspect HEAD `3b7fca941`; the ticket cites `8bb7861d`,
all five fixes are still present at HEAD):

- Root generation parameters reach the application templates: the generated root pom's `generate-application` runs the
  ESM generator with `parameterDirectory=${basedir}`, i.e. the root `generator-parameter.properties`. They do not reach
  the UI generators: `ui-react-*` / `ui-typescript-rest-*` in `model/pipeline.yaml` read only
  `../frontend-react/<actor>/generator-parameter.properties`. The workflow layout behaved the same
  (`UiProjectGenerateMojo` looks for the file in the actor module only), so this is a gap, not a pipeline regression.
- UI generator keys actually read: `ui-react` - `useTableRowHighlighting`, `useTableContextMenus` (direct
  `{{# if (stringValueIsTrue ...) }}` template variables), `useInlineColumnFilters`, `customComponentAnnotationPrefix`,
  `debugPrint` (read through `ReactStoredVariableHelper.getVariable(...)`); `ui-typescript-rest` - `debugPrint`. `muiLicensePlan`, `appScope`, `appVersion` already go through `templateParameters`.
  `tablePageLimit` is read by nobody: `UiTableHelper.calculateTablePageLimit(table)` uses `table.getRowsPerPage()`, else 10.
  The upstream `judo-ui-react-template` spec (`data-tables/spec.md`, Pagination) says the parameter SHALL override the
  model value - an upstream defect, left out here by owner decision (follow-up ticket for judo-ui-react-template).
- `judo.sh.hbs` line 999 is the only `SCHEMA_DIR` assignment (`${schema_dir:-$MODEL_DIR}` twice on that line); only
  `upgrade_postgresql_schema` (359/360) and one `echo` (1001) use it. `judo.properties` is `.generator-ignore`d after the first generation; `judo.sh` is regenerated.
- `judo.sh.hbs` existence checks with substring `grep`: `docker_instance_running` (`docker ps`),
  `docker_instance_exists` (`docker ps -a`), `docker_volume_exists` (`docker volume ls`), `docker_network_exists`
  (`docker network ls`). Each returns `1` when present, `0` when absent (inverted convention, kept).
  `judo.sh.hbs` has no escaped Handlebars expression.
- `dump_postgresql` writes `${schema_name}_dump_<ts>.tar.gz` and `restore` lists `${schema_name}_dump_*.tar.gz`, both in
  the current directory (`judo.sh` never `cd`s for these). Root `gitignore` is registered `copy: true`.
- Guice: `judo-psm-generator-sdk-core-guice` contributes one template (`guice/guice-dao-provider.java.hbs`) producing
  one class `<guicePrefix>.<Model>DaoModules` (`GuiceHelper.guiceDaoProviderModuleName`; RackInspect:
  `hu.blackbelt.rackinspect.rackinspect.guice.RackinspectDaoModules`) (`AbstractModule` with `@Provides` per DAO / static navigation / static data);
  it references only `com.google.inject.*` and DAO / runtime API types. Every generated Karaf project already gets
  `guice:5.1.0` from the JUDO platform feature repository - `mvn dependency:tree` on the generated Northwind
  `karaf-features`: `judo-platform-karaf-features` (xml features) → `judo-services-dao-rdbms-osgi` →
  `judo-runtime-core-dao-rdbms` → `guice:5.1.0`; the platform's `judo-platform-karaf-features` bundle list and the
  `guice` feature required by `judo-meta-jql` install it, so the app's own feature does not inline it. It exports
  `com.google.inject;version="1.4"`, which satisfies the generated bundle's `[1.4,2)` import. RackInspect's
  `feature.xml` inlines `mvn:com.google.inject/guice/5.1.0` only because its own
  `generator-overrides/app/pom.xml.extra-dependencies.fragment.hbs` adds `judo-runtime-core-dispatcher` (compile) to
  `app` - project-specific, out of scope; no template change to `feature.xml` is needed.
- Test module: `PipelineLayoutTest.psmGeneratorsMatchTodaysModuleExecutions` asserts that each pipeline PSM generator
  has the same URIs and template parameters as the workflow layout's pom execution. TP-18
  (`overridingOneGeneratorFragmentChangesOnlyThatEntry`) uses an override fixture that adds exactly the guice URI.

## Goals / Non-Goals

**Goals:**
- One switch per concern; reuse the existing `StoredVariableHelper` flag pattern.
- Workflow and pipeline layouts stay equivalent (the existing PSM equivalence test keeps passing unchanged in spirit).

**Non-Goals:**
- Per-actor UI parameter values (projects usually have one actor; decided in explore).
- Passing through arbitrary root keys; resolving relative `model_dir` / `schema_dir` against the script directory.
- UI keys in the workflow layout (`usePipeline=false`): the actor parameter file is pipeline-only today and the workflow
  UI plugin never saw root keys either; unchanged.
- Escaping regex metacharacters in Docker names (see Risks).
- Migrating RackInspect itself (it can drop its override fragment and the ignored `internal/pom.xml` afterwards).

## Decisions

**D1 - Actor parameter file: root owns the keys, file stays generated.** Rename the template to
`frontend-react/actor/generator-parameter.properties.hbs`, drop `copy: true`, keep the registration conditions. It emits
`{{# if key }}key={{{ key }}}{{/ if }}` for the five keys - triple braces, because generator-commons keeps jknack's
default HTML escaping (`&`, `<`, `=`, quotes would be written escaped). Alternatives: write-once + `.generator-ignore` (per-actor values,
but later root edits are silently lost again and existing projects need a manual `.generator-ignore` edit - the actor
`.generator-ignore` ignores itself); pass the whole root file through (includes project-template keys the UI generators
do not understand; the generator cannot enumerate all parameters).

**D2 - `SCHEMA_DIR` defaults to `$APP_DIR`.** Fixes existing projects on regeneration because `judo.sh` is regenerated,
whereas `judo.properties` is user-owned. Alternative `schema_dir=application` in `judo.properties.hbs`: new projects only.

**D3 - Exact-name Docker checks via `-q --filter "name=^<n>$"`.** `docker ps -q`, `docker ps -aq`,
`docker volume ls -q`, `docker network ls -q`: the checks only test for non-empty output, and `-q` prints only IDs
(volume names) without any Go template, so the Handlebars template needs no `{{` escape. Docker's `name` filter is a
regex substring match, hence the anchors. Rejected during implementation: the ticket's `--format '{{.Name}}'` written as
`'\{{.Name}}'` - with handlebars 4.3.1 / 4.4.0 (not 4.1.2) the escapes on the volume / network lines make a later
standalone `{{# if shouldUsePipeline }}` line emit an empty line; the outcome depends on the handlebars version that wins
on the generator classpath. Alternative `grep -w` / `awk '$NF==n'`: column
layouts differ per command and `-w` still matches `name-e2e` (`-` is a word boundary).

**D4 - `*_dump_*.tar.gz`, unanchored, in the copied root `gitignore`.** Matches whatever `schema_name` is and wherever
the command ran. Alternative: render `<model>_dump_*` from a `.hbs` (breaks when `schema_name` is changed in the
user-owned `judo.properties`, and converts a copied file into a template).

**D5 - `generateGuiceModules` flag, default `true`.** `StoredVariableHelper.shouldGenerateGuiceModules()`, `false`
without the internal module. Used in `model/pipeline.yaml.generator-psm-internal.fragment.hbs` (URI + `guicePrefix`) and
in `internal/pom.xml.hbs` (workflow execution URI + `guicePrefix`, and the two dependencies). The flag is also written to
the generated root `generator-parameter.properties` (`generateGuiceModules=true`) so users see it. Dependencies as in the
ticket: `judo-psm-generator-sdk-core-guice` (compile, `${judo-psm-generator-sdk-core-version}`) and
`com.google.inject:guice` `provided`, version `5.1.0` - the version the runtime ships (RackInspect compiles against
`6.0.0`; compiling against the runtime's version avoids using API the runtime does not have).

**D6 - Tests.** L1 content assertions in the `-test` module for all five items; new variants `uikeys`
(sets `useTableRowHighlighting=true`, `tablePageLimit=25`) and `noguice` (`generateGuiceModules=false`). The variants
pass keys through `<templateParameters>` like every other test variant; the root-file → `parameterDirectory` hand-off
is existing generator behaviour and not re-tested.
L3 `JudoShDockerChecksTest` extracts the four functions from the generated `judo.sh` (`sed '/^<fn> () {/,/^}/'`) and
runs them through `bash` against real Docker with a unique prefix `<p>` (`jt6467-<random>`):
- **decoy-only phase** (the case that fails on today's script): only `<p>-e2e` resources exist (network, volume, a
  running container) → every check on `<p>` must report absent;
- **exact phase**: create `<p>` resources → present; a stopped container `<p>-stopped` → `docker_instance_exists`
  present, `docker_instance_running` absent (tells `ps` and `ps -a` apart).
Cleanup in `@AfterAll`. Skipped through `Assumptions` when `docker info` fails or the `busybox` image is neither present
nor pullable.
The TP-18 fixture becomes the new default fragment (guice URI + `guicePrefix`) plus one extra URI
(`judo-psm-generator-sdk-core-spring`); the assertion expects exactly that URI added.

**D7 - Baselines are patched, not regenerated.** `baseline-pipeline` / `baseline-workflow` must never be regenerated
from a changed template (their `AGENTS.md` rows). The intended deltas (judo.sh, `.gitignore`, root and actor
`generator-parameter.properties`, `model/pipeline.yaml`, `internal/pom.xml`) are applied to the baseline files by hand,
so the byte-identity tests still prove that nothing else changed.

## Risks / Trade-offs

- [Default-on Guice changes every generated `internal` bundle (new package, new `Import-Package com.google.inject`)] →
  Guice is already installed in every JUDO runtime through the platform feature repository; the template-test builds the generated Northwind project,
  and `generateGuiceModules=false` restores today's output.
- [`judo-psm-generator-sdk-core-guice` as compile dependency adds a generator-template bundle to the Karaf feature] →
  accepted (ticket, decided in explore); revisit only if it fails to resolve in Karaf.
- [Docker-based test flakiness / leftovers / CI without Docker] → unique prefix, cleanup in `@AfterAll`, skipped without
  Docker; CI runs on the self-hosted `judong` runner whose Docker availability is not visible from the repo.
- [Existing projects' `.gitignore` that is `.generator-ignore`d (RackInspect) does not get the pattern] → documented;
  they keep their own entry.
- [Baseline churn hides unintended changes] → D7: patch only the intended deltas; a byte-identity failure elsewhere is
  a bug, not a baseline update.
- [Docker's `name` filter is a regex; `^<n>$` does not escape `.` in a name, so `a.b` also matches `axb`] → accepted:
  judo.sh names are `<app>-postgres`-style without dots; same as the ticket's fix.
- [`mvn clean install` builds Northwind but does not start Karaf, so OSGi resolution of the Guice import is not
  exercised] → RackInspect runs Guice modules in Karaf; the build check verifies that the Northwind `karaf-features`
  dependency tree reaches `guice:5.1.0` through `judo-platform-karaf-features`.

## Migration Plan

Regenerating an existing project picks up `judo.sh`, the actor parameter files, Guice generation and (where not ignored)
`.gitignore`. Projects that already override the `psm-internal` fragment with the guice URI (RackInspect) should drop the
override, otherwise their override keeps working unchanged. Projects that followed the old actor-file comment and
added `generator-parameter.properties` to the actor `.generator-ignore` keep their hand-written file; they must remove
that line to get the rendered one. Rollback: `generateGuiceModules=false`; the other items have
no switch and are reverted by reverting the template version.
