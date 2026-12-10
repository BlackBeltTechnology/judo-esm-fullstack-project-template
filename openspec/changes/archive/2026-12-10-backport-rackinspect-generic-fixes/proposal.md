# Proposal: Back-port generic fixes kept outside the template by RackInspect (JNG-6467)

## Why

RackInspect keeps several fixes that every generated project needs outside this template, in
`.generator-ignore`-protected files or `generator-overrides` fragments. Fresh projects therefore start with silently lost
UI parameters, a failing `./judo.sh schema-upgrade`, Docker checks that confuse similarly named resources, untracked
database dumps and no Guice wiring for backend tests.

## What Changes

1. **Actor UI parameters** (pipeline layout): `frontend-react/<actor>/generator-parameter.properties` becomes a rendered
   template. It writes the UI generator keys `useTableRowHighlighting`, `useTableContextMenus`, `useInlineColumnFilters`,
   `customComponentAnnotationPrefix` and `debugPrint` from the root generation parameters, each only when set, and stays
   regenerated on every generation (the root `generator-parameter.properties` is the single place to set them).
   `tablePageLimit` is not carried over: the UI generator derives the page size from the UI model
   (`table.getRowsPerPage()`, fallback `10`), so the README row describing it as "Default table pagination size" is corrected.
2. **`judo.sh` `SCHEMA_DIR`**: defaults to `APP_DIR` (`application/`) instead of `MODEL_DIR` (project root), so
   `./judo.sh schema-upgrade` works in a fresh project. An explicit `schema_dir` in `judo.properties` still wins.
3. **`judo.sh` Docker existence checks**: the network, container-running, container-exists and volume checks match the
   exact name (`-q --filter "name=^<name>$"`) instead of a substring `grep`. The ticket names only the network
   check; the other three have the same defect and are included by decision.
4. **Root `.gitignore`**: ignores `*_dump_*.tar.gz`, the archives `./judo.sh dump` writes and `./judo.sh restore` reads.
5. **Guice modules for the internal SDK**: new generation parameter `generateGuiceModules` (default `true`, always `false`
   without the internal module). When on, the `psm-internal` generator gets the `judo-psm-generator-sdk-core-guice` URI and
   `guicePrefix` (pipeline layout and workflow layout alike), and `internal/pom.xml` gets
   `judo-psm-generator-sdk-core-guice` and `com.google.inject:guice` (`provided`). Generated projects then contain
   `<groupId>.<model>.guice.<Model>DaoModules`.

Out of scope: frontend / e2e modules for SYSTEM actors (own ticket); RackInspect-specific content (AGENTS.md,
`judo-karaf.env` values, `judo.properties` `dbtype`, parameter values, docker-compose services and their `judo.sh` start
logic, other `.gitignore` entries, extra dependency / module / profile fragments); resolving relative `model_dir` /
`schema_dir` against the script directory.

## Capabilities

### New Capabilities

- `project-scripts`: behaviour of the generated `judo.sh` that generated projects rely on (schema directory default,
  exact-name Docker resource checks).

### Modified Capabilities

- `template-resources`: actor `generator-parameter.properties` becomes rendered from root UI keys; root `.gitignore`
  ignores dump archives; `psm-internal` generator and `internal/pom.xml` carry the Guice generation when enabled.
  All `.hbs` changes keep their `fullstack-project.yaml` registration; the actor parameter file entry changes from
  `copy: true` to a rendered template (`templateName` gains `.hbs`).
- `template-helpers`: new flag `generateGuiceModules` / `shouldGenerateGuiceModules()` with its default.
- `template-test`: Guice generation, actor UI keys and `judo.sh` checks are asserted; the TP-18 override fixture no
  longer uses the Guice URI (now a default); baselines are patched with exactly the intended deltas (never regenerated).

## Impact

- `judo-esm-fullstack-project-template-common`: `StoredVariableHelper` (new constant + flag method).
- `judo-esm-fullstack-project-template-root`: `judo.sh.hbs`, `gitignore`, `generator-parameter.properties.hbs`.
- `judo-esm-fullstack-project-template-application`: `fullstack-project.yaml`,
  `frontend-react/actor/generator-parameter.properties` (→ `.hbs`), `model/pipeline.yaml.generator-psm-internal.fragment.hbs`,
  `internal/pom.xml.hbs`.
- `judo-esm-fullstack-project-template-test`: `pom.xml` variants, `PipelineLayoutTest`, new judo.sh test class,
  `src/test/resources/overrides`, `baseline-pipeline`, `baseline-workflow`.
- Docs: `README.md` (parameter table), `doc/use_tatami_pipeline.md`, directory `AGENTS.md` rows.
- Generated projects: new `guice` package in `internal`; Guice already reaches every JUDO runtime through the platform
  feature repository (`judo-platform-karaf-features` → … → `judo-runtime-core-dao-rdbms` → `guice:5.1.0`), so no
  `feature.xml` change and no new runtime bundle source. Existing projects pick up `judo.sh`,
  actor parameter file and Guice on the next generation; `.gitignore` only where it is not `.generator-ignore`d.

## Discipline Skills

`doubt-driven-review` (default-on Guice generation changes every generated project's `internal` bundle),
`systematic-debugging` (if a baseline or generated-project build fails mid-implementation).
