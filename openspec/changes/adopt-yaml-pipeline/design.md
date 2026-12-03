## Context

Today the generated project builds models in three places:

```
 application/model           judo-tatami-workflow-maven-plugin:default-workflow   (server models)
 frontend-react/model        judo-tatami-client-workflow-maven-plugin             (esm2ui, again)
 e2e/model                   judo-tatami-client-workflow-maven-plugin             (esm2ui, again)
 sdk|internal|rest|app       judo-*-generator-maven-plugin:generate               (PSM generators)
 frontend-react/<actor>      generate x2 (ui-react, ui-typescript-rest)
 e2e/<actor>                 generate x1 (playwright-e2e)
```

The reference implementation is RackInspect develop `c7e8f227` (#259):

```
 application/model           judo-pipeline-maven-plugin:execute  <- pipeline.yaml
                               stages: esm2psm .. rdbms2liquibase, esm2ui   (engine ZETA, parallel)
                               generators: psm-sdk, psm-internal, psm-rest, psm-app,
                                           ui-react, ui-typescript-rest, ui-e2e
                               targetDirectory = each old destination
 frontend-react/model,       maven-resources-plugin:copy-resources of <model>-ui.{model,json}
 e2e/model                     + provided dep on -application-model (reactor order only)
 module poms                 checksum / resetChecksum / synchronizeGitignore only
```

Measured there: full build about 2:20 down to about 1:47. The model files are equal to the workflow output,
except DB table and foreign-key order and the UI model `version` field. All upstream blockers (JNG-6445,
6446, 6450, 6451, 6452, 6454) are merged on judo-ng develop. `versions` develop pins
`judo-tatami-pipeline-version` `603b8be0`.

Constraints:
- Every generated file is checksum-tracked through `.generated-files*`. Projects protect hand edits with
  `.generator-ignore`.
- The pipeline's `${...}` expansion reads raw Maven pom properties, then Java system properties. A `-D` given
  to Maven is not seen as the raw property value.

## Goals / Non-Goals

**Goals:**
- Generated projects use the RackInspect pipeline layout by default (`usePipeline=true`), with no hand edits.
- `usePipeline=false` renders exactly what the template renders today.
- Generated sources stay in the same files: same `targetDirectory`, same `.generator-ignore` and
  `.generated-files-*`.
- `judo.sh` build modes (`-i`, quick `validateModels=false`, reckless `validateChecksum=false`,
  frontend-only) keep working.

**Non-Goals:**
- Changing `judo-tatami-pipeline` or any generator.
- RackInspect-specific edits: scheduler `osgi-liquibase`, test-pom `judo.queryModel.mode`, ai_service module
  removal, Karaf `epsilon-runtime` fragment.
- Removing the workflow layout. That is a later change, once `usePipeline=false` is unused.
- Template-side UI validation. The pipeline has no UI validation stage. This is a known gap, documented in
  RackInspect's `judo-model-docs`.

## Decisions

### D1: One flag, `usePipeline`, default `true`, through `StoredVariableHelper`
It follows the `shouldGenerate*` pattern: a ThreadLocal variable with a default. Templates use
`{{# if shouldUsePipeline }}` and the registry uses `#shouldUsePipeline()`. The root
`generator-parameter.properties.hbs` gets a commented `#usePipeline=true` line, so the switch is
discoverable.
*Alternative:* two template sets selected by parameter. Rejected: the files would be duplicated and drift
apart.

### D2: Branch inside the existing templates, not in separate files
Each affected `pom.xml.hbs` wraps only the differing blocks in `{{# if shouldUsePipeline }} … {{ else }} …`.
The `else` branch is the current text, byte for byte, so the D6 regression check can compare it.
*Alternative:* fragments per mode. Rejected: more files for the same branch.

### D3: `pipeline.yaml.hbs` mirrors RackInspect's file, parameterised
The shape is taken from RackInspect's 194-line `application/model/pipeline.yaml`, with these substitutions:
- **Stages:** fixed list, `engine: ZETA`, `parallel: true`. `asm2rdbms.dialects` comes from `sqlDialects`
  (`{{#each}}` over the split list). `properties` maps the eight `rdbms*` keys to `${rdbms…}`.
- **Validation:** `enabled: ${pipeline.validateModels}`, `framework: zeta`.
- **PSM generators:** the `uris` and `templateParameters` are copied from today's `generate` executions in
  `sdk|internal|rest|app` `pom.xml.hbs` (the source of truth, not RackInspect). Each block is guarded by its
  module flag (`shouldGenerateSdkModule` …).
- **Helper classpath:** `psm-internal` and `psm-app` need the `classpath:` helper URIs that the old plugin
  realm supplied implicitly (`sdk-core-operation`, and `sdk-core-osgi` for app). RackInspect found this
  empirically; keep it.
- **UI generators:** `{{# each actorTypes as |actorType| }}`, with `applications: [<actor name>]`,
  `targetDirectory: ../frontend-react/{{ pathName actorType.fQName }}` (`/src/services` for ts-rest),
  `parameterFiles` pointing to that actor's `generator-parameter.properties`, and `templateParameters` copied
  from today's actor pom (`uiMetaVersion`, `nodeInstallDir`, `appModelName`, `appVersion`, `nodeVersion`,
  `pnpmVersion`, `muiLicensePlan`).
- **Generator names:** the actor's path name is appended to the generator name (`ui-react-<actor>`), so
  names stay unique with several actors.
- **Checksums:** every generator gets `validateChecksum: ${pipeline.validateChecksum}`.

### D4: Alias properties for build switches
The model pom defines `pipeline.validateModels = ${validateModels}` and
`pipeline.validateChecksum = ${validateChecksum}`. Maven applies `-D` inside these values, which the plugin's
raw-property read would otherwise miss. The model pom also defines `node-version`, `pnpm-version` and
`node-install-dir` (the UI generators read them), with the same values and defaults as `frontend-react/pom.xml.hbs`.
*Alternative:* fix the plugin to read effective properties. Better long term, but out of scope. Worth
raising upstream.

### D5: Override folders are always generated
The pipeline fails on a template URI that doesn't resolve; the old plugin only warned. Generation can't see
the target project's file system, so the template emits
`frontend-react/generator-overrides/{ui-react,ui-typescript}/.gitkeep` (copy entries) when the frontend
module is on. The pipeline then always lists both URIs, which matches today's plugin configuration.
*Alternative:* omit the `ui-typescript` URI, as RackInspect did. Rejected: users would lose the override
hook.

### D6: Version wiring
- `judoTatamiPipelineVersion` goes into `pom.xml.judo-properties-definition.fragment.hbs` (both modes;
  harmless when unused).
- The template's root pom gets `judo-tatami-pipeline-version`, pinned like the other `judo-*` versions.
- The template-test passes the parameter.
- `judo.sh update` already writes the key into `judo-version.properties` from `versions`; RackInspect has it.
  A task verifies that it reaches regeneration.

### D7: Verification is a Northwind build in both modes
`mvn clean install` runs the invoker build on the default (pipeline) output. A second, generation-only
execution with `usePipeline=false` asserts the workflow layout (D2's byte-identical `else` branch): the
generated tree must equal the previous template release's output, apart from version values.

## Risks / Trade-offs

- [Multi-actor projects are untested by RackInspect, which has one frontend actor] → Northwind has several
  actor types; the D7 invoker build covers it. Also assert one `ui-react-*` entry per actor.
- [`psm-app` writes tracked sources into `app/src/main/java`; a wrong `targetDirectory` would scatter
  files] → keep the exact old destination; the D7 build fails on stray or missing generated sources.
- [Existing projects that hand-protected these poms in `.generator-ignore` keep the old layout silently]
  → migration note in the README / AGENTS template doc. RackInspect is the known case and drops 10 entries.
- [The pipeline has no UI validation] → state it in the generated docs; `validateModels` covers
  ESM/PSM/ASM/expression only.
- [Plugin log noise: `Yaml file not defined …/ui-react/ui-react`] → cosmetic, already in the JNG-6440 issue
  draft #4; no template workaround.
- [Default `true` changes every project's build on its next template bump] → `usePipeline=false` per
  project in `generator-parameter.properties`; release notes call it out.

## Migration Plan

1. Release the template with `usePipeline` defaulting to true.
2. Downstream project bumps `judo-esm-fullstack-project-template-version` (`judo.sh update`) and
   regenerates.
3. Projects that hand-edited model or module poms for the pipeline (RackInspect): remove those poms from
   `.generator-ignore` / `application/.generator-ignore`, delete their own `pipeline.yaml` (it is now
   generated), regenerate, and diff `pipeline.yaml` for project-specific additions. Re-add only real
   customisations, through `generator-overrides`.
4. Projects not ready: set `usePipeline=false` in `generator-parameter.properties`.

Rollback: `usePipeline=false`, or pin the previous template version. Generated sources and DB schema are the
same in both modes, so there is no data migration.

## Open Questions

- Should `useCache` and `dialectList` be dropped from generated poms in pipeline mode? They have no effect
  there (RackInspect docs). Proposal: keep them for now, add a comment.
- Should the pipeline's `asm2keycloak` stage be enabled only when the Keycloak/docker modules are on? Today's
  workflow always produces it, so the plan keeps it always on.
