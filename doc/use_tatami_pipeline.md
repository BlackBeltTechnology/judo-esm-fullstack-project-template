# Use judo-tatami-pipeline as the Unified Generation Engine

## Goal / Vision

Refactor the **judo-esm-fullstack-project-template** so that **all model
transformations and template/code generation are driven from the root project
in a single `generate` command**, using `judo-tatami-pipeline` as the unified
engine.

Currently generation is scattered across submodules, each with its own Maven
plugin. The target is to merge `generate-root`, `generate`, and the per-module
tatami workflows into one pipeline-driven generate phase that runs from the
root project. After generate, `build` becomes pure compile+package — no
generation happens during the application build.

---

## Current Architecture (As-Is)

### `judo.sh.hbs` Commands

The `judo.sh` script in the generated root project currently exposes three
generation-related commands:

| Command | What it does |
|---|---|
| `update` | `mvnd clean compile -DgenerateRoot -DskipApplicationBuild -DupdateJudoVersions=true` |
| `generate-root` | `mvnd clean compile -DgenerateRoot -DskipApplicationBuild` |
| `generate` | `mvnd clean compile -DgenerateApplication -DskipApplicationBuild` |
| `build` | `mvnd install` (runs full reactor including all per-module generation) |

So the user must run **two separate generate steps** (`generate-root` then
`generate`), and on top of that the `build` triggers **another set of
generation** inside each submodule's lifecycle.

### Generation Flow Today

```
ROOT PROJECT (model project)
├── Profile: generate-root
│   └── judo-esm-generator-maven-plugin
│       Template: fullstack-project-template-root
│       Generates: pom.xml, judo.sh, configs, agent-docs, etc.
│
└── Profile: generate-application
    └── judo-esm-generator-maven-plugin
        Template: fullstack-project-template-application
        Destination: ./application
        Generates: application/ structure (per-module pom.xml files, configs)

APPLICATION SUBPROJECT (./application/)
├── model/
│   └── judo-tatami-workflow-maven-plugin (phase: generate-resources)
│       ESM → PSM → ASM → RDBMS → Liquibase → Script → Operation
│
├── sdk/
│   └── judo-psm-generator-maven-plugin (phase: generate-sources)
│       PSM → SDK Java code (API, operations)
│       URIs: sdk-core-common, sdk-core-api, sdk-core-operation
│
├── internal/
│   └── judo-psm-generator-maven-plugin (phase: generate-sources)
│       PSM → Internal OSGi Java code
│
├── app/
│   └── judo-psm-generator-maven-plugin (phase: generate-sources)
│       PSM → App Java stubs (custom operation skeletons)
│       URIs: sdk-core-common, sdk-core-empty-custom-operation-osgi
│
├── frontend-react/model/
│   └── judo-tatami-client-workflow-maven-plugin (phase: compile)
│       ESM → UI model
│
├── frontend-react/<actor>/
│   └── judo-ui-generator-maven-plugin + frontend-maven-plugin
│       UI model → React/TypeScript
│
└── schema/, karaf-features/, karaf-offline/, docker/, ...
```

### Key Files in the Template Repo

| Path | Purpose |
|---|---|
| `judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` | Generated `judo.sh` (1000+ lines, has `generate`/`generate-root`/`build` commands) |
| `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs` | Root POM template — defines `generate-root` and `generate-application` profiles |
| `judo-esm-fullstack-project-template-application/src/main/resources/pom.xml.hbs` | Application POM template — composes per-module profiles (build-model, build-sdk, build-frontend-react, etc.) |
| `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs` | Model module POM — invokes `judo-tatami-workflow-maven-plugin` |
| `judo-esm-fullstack-project-template-application/src/main/resources/sdk/pom.xml.hbs` | SDK module POM — invokes `judo-psm-generator-maven-plugin` (sdk-core URIs) |
| `judo-esm-fullstack-project-template-application/src/main/resources/app/pom.xml.hbs` | App module POM — invokes `judo-psm-generator-maven-plugin` (empty-custom-operation URIs) |
| `judo-esm-fullstack-project-template-application/src/main/resources/frontend-react/model/pom.xml.hbs` | Frontend model POM — invokes `judo-tatami-client-workflow-maven-plugin` |

### Common Plugin Pattern in Sub-Modules

Each generation plugin invocation has **four Maven executions**:

1. `generate` (phase: `generate-sources`) — produces files
2. `synchronizeGitignore` (phase: `process-sources`) — updates `.gitignore`
3. `resetChecksum` (phase: `process-sources`) — clears stale checksums
4. `checksum` (phase: `compile` / `package`) — computes new checksums

This lifecycle must be preserved or relocated when migrating to the pipeline.

---

## Target Architecture (To-Be)

### New `judo.sh` Flow

```
judo.sh generate                    # ONE command does everything
    │
    ▼
┌─────────────────────────────────────────────────────────────────┐
│ Phase 1: Pipeline Execute (root pom, single Maven goal)         │
│                                                                  │
│  Reads: ./pipeline.yaml                                          │
│                                                                  │
│  Stages (model transformations):                                 │
│   esm2psm → psm2asm → asm2rdbms → rdbms2liquibase               │
│   asm2script → script2operation                                  │
│   esm2ui (parallel with PSM/ASM branch)                          │
│                                                                  │
│  Generators (template/code generation):                          │
│   esm-template-root       → ./                                   │
│   esm-template-app        → ./application/                       │
│   psm-sdk-core (api)      → ./application/sdk/target/...         │
│   psm-sdk-core (app)      → ./application/app/src/main/java      │
│   psm-sdk-core (internal) → ./application/internal/...           │
│   ui-react-template       → ./application/frontend-react/        │
└─────────────────────────────────────────────────────────────────┘

judo.sh build                       # Pure compile + package, NO generation
    │
    ▼
┌─────────────────────────────────────────────────────────────────┐
│ Phase 2: Compile + Package                                       │
│   application/model/    → bundle pre-generated models            │
│   application/sdk/      → compile pre-generated Java             │
│   application/app/      → compile pre-generated Java             │
│   application/frontend/ → npm build pre-generated TypeScript     │
│   application/karaf*/   → package                                │
│   application/docker/   → build images                           │
└─────────────────────────────────────────────────────────────────┘
```

### `judo.sh` Command Changes

**Remove**:
- `generate-root` command (merged into `generate`)
- `-DgenerateRoot` / `-DgenerateApplication` profile activation logic

**Modify `generate`** to:
```bash
mvnd judo-pipeline:execute -f ${MODEL_DIR}
# OR equivalent: mvnd clean compile via a new "generate" profile that runs the pipeline
```

**Modify `build`** to:
- Skip all generation plugins
- Just compile + package the already-generated sources

---

## judo-tatami-pipeline Project Overview

Location: `/Users/robson/Project/judo-ng/runtime/judo-tatami-pipeline/`

### Module Structure

| Module | Status | Purpose |
|---|---|---|
| `judo-pipeline-api` | Active | Core interfaces, config types, `PipelineAggregatorImpl` |
| `judo-pipeline-core` | **Empty placeholder** | Reserved for future core extraction |
| `judo-pipeline-generators` | Active | Generator adapters (Esm, Psm, Ui, Jsl) using reflection |
| `judo-pipeline-maven-plugin` | Active | Mojos: `execute`, `generate`, `validate`, `compare`, `benchmark`, `aggregate` |
| `judo-pipeline-examples` | Active | Example `pipeline.yaml` configs |
| `judo-pipeline-testing` | Active | ETL vs Zeta comparison framework |
| `judo-pipeline-performance` | Active | Benchmarking |
| `judo-pipeline-scripts` | Active | Helper bash scripts |
| `judo-tatami-workflow-pipeline` | **Legacy (still used)** | The actual transformation engine — `AbstractTatamiPipelineWorkflow`, `WorkflowHelper`, `DefaultWorkflow` |
| `judo-tatami-workflow-pipeline-maven-plugin` | **Legacy (still used)** | `DefaultWorkflowMojo` — what the current template invokes |

### Key API Classes (`judo-pipeline-api`)

```
PipelineConfig         — top-level YAML config (engine, parallel, stages, generators, validation, metrics)
StageConfig            — per-stage config (stage enum, enabled, engine override, parallel, dialects)
GeneratorConfig        — per-generator config (engine, template, discriminator, targetDirectory, config map)
PipelineStage          — enum: ESM2PSM, JSL2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK,
                         ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2UI
TransformationEngine   — enum: ETL, ZETA, JAVA
TransformationAdapter  — SPI: execute(stage, config) → ExecutionResult
GeneratorAdapter       — SPI: generate(config, context) → GeneratorResult
PipelineAggregator     — orchestrator interface (execute, executeStage)
PipelineAggregatorImpl — default implementation
YamlConfigLoader       — loads pipeline.yaml with ${...} property expansion
```

### Generator Adapters (`judo-pipeline-generators`)

All adapters use **reflection** to invoke the underlying generator engines, avoiding
compile-time deps:

- `EsmGeneratorAdapter` — supports `judo-esm-fullstack-project-template` + any `*esm*`
- `PsmGeneratorAdapter` — supports `judo-psm-generator-sdk-core`, `-jaxrs`, `-restassured`, `-report`, any `*psm*`
- `UiGeneratorAdapter` — UI generation
- `JslGeneratorAdapter` — JSL generation
- `TemplateLoader` — resolves template URIs

### Maven Plugin Goals (`judo-pipeline-maven-plugin`)

| Goal | Default Phase | Purpose |
|---|---|---|
| `pipeline:execute` | `compile` | Run full pipeline (stages + generators) |
| `pipeline:generate` | `generate-sources` | Run generators only |
| `pipeline:validate` | `validate` | Validate models |
| `pipeline:compare` | `test` | Compare ETL vs ZETA output |
| `pipeline:benchmark` | `test` | Performance benchmarks |
| `pipeline:aggregate` | `verify` | Aggregate multi-module results |

### Example `pipeline.yaml`

```yaml
engine: ZETA
parallel: true

stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
    enabled: true
  - name: psm2measure
    enabled: true
  - name: asm2keycloak
    enabled: true
  - name: asm2script
    enabled: true
  - name: asm2rdbms
    enabled: true
    dialects:
      - { name: hsqldb, enabled: true }
      - { name: postgresql, enabled: true }
  - name: rdbms2liquibase
    enabled: true
    dialects:
      - { name: hsqldb, enabled: true }
      - { name: postgresql, enabled: true }
  - name: script2operation
    enabled: true

generators:
  - template: judo-psm-generator-sdk-core
    targetDirectory: ${project.build.directory}/generated-sources/sdk
  - template: judo-psm-generator-jaxrs
    targetDirectory: ${project.build.directory}/generated-sources/jaxrs
```

---

## Gap Analysis: What Needs to Change in `judo-tatami-pipeline`

### Gap 1: Model Context Flow Between Stages and Generators (CRITICAL)

**Problem**: `PipelineAggregatorImpl.execute()` line 105 passes `null` as the
context argument when invoking generators:

```java
ga.generate(genConfig, null);  // ← models produced by stages are LOST
```

There is **no shared context** linking stage outputs (PsmModel, AsmModel,
UiModel, etc.) to generator inputs.

**Where models exist**: The legacy `AbstractTatamiPipelineWorkflow` holds a
`TransformationContext` populated by `Work` objects with `EsmModel`, `PsmModel`,
`AsmModel`, `RdbmsModel` (per-dialect), `ScriptModel`, etc.

**Required change**: Introduce a `PipelineContext` (or reuse legacy
`TransformationContext`) that:

- Stages **write into** as they complete (`context.put("psmModel", psm)`)
- Generators **read from** when invoked (`context.get("psmModel")`)
- Is propagated by `PipelineAggregatorImpl` from stage execution into
  `GeneratorAdapter.generate(config, context)`

**Decision point**: Two options:
- **Option A**: Pass legacy `TransformationContext` through the new API
  (pragmatic, reuses existing infra, couples API to legacy)
- **Option B**: New `PipelineContext` (Map-like façade) with adapters bridging
  to/from legacy (clean separation, more code)

The current adapter implementations already expect a `Map<String, Object>` —
e.g. `EsmGeneratorAdapter.extractModel()` does `context instanceof Map`. So
Option B is closer to the current direction.

### Gap 2: Richer `GeneratorConfig`

Current `GeneratorConfig` fields: `engine`, `template`, `discriminator`,
`targetDirectory`, `config` (Map<String, Object>).

The Maven plugin invocations in the current template provide far more:

| Existing plugin parameter | Currently in `GeneratorConfig`? | Notes |
|---|---|---|
| `template` | ✅ | OK |
| `targetDirectory` / `destination` | ✅ | OK |
| `discriminator` (actor type filter) | ✅ | OK |
| `config` map | ✅ | Generic catch-all |
| **`uris`** (List of `mvn:` URIs) | ❌ | Required: each generator has 2-4 template JAR URIs |
| **`templateParameters`** (Map) | ❌ | Required: `apiPrefix`, `operationPrefix`, `osgiPrefix`, etc. |
| **`parameterDirectory`** | ❌ | ESM generator reads `generator-parameter.properties` |
| **`esm` / `psm` / `model` reference** | ❌ | Which model from context to consume |
| **`validateChecksum`** | ❌ | Lifecycle flag |

**Required change**: Either add first-class fields to `GeneratorConfig`, or
formalize keys inside `config` map and have adapters read them. Adding
first-class fields is cleaner for YAML schema validation.

### Gap 3: Multiple Generator Instances of Same Template

The current template uses `judo-psm-generator-sdk-core` **three different
ways**:

```
sdk/      → URIs: sdk-core-common + sdk-core-api + sdk-core-operation
            → Output: sdk/target/generated-sources

internal/ → URIs: sdk-core-common + sdk-core-osgi
            → Output: internal/...

app/      → URIs: sdk-core-common + sdk-core-empty-custom-operation-osgi
            → Output: app/src/main/java
            → templateParameters: emptyCustomOperationOsgiPrefix
```

**Status**: Structurally already supported — `PipelineConfig.generators` is a
`List<GeneratorConfig>`, so multiple entries with the same `template` and
different `uris` / `targetDirectory` / `templateParameters` will work.

**Required change**: `GeneratorAdapter.supports(template)` matching is
template-name based; that's fine, but the adapter must use `config.uris`
rather than hardcoded URI lookup via `TemplateLoader`.

### Gap 4: ESM Template/Scaffold Generation (Two-Pass)

The current `generate-root` and `generate-application` profiles invoke the
**same** `judo-esm-generator-maven-plugin` with **different** parameters:

| | generate-root | generate-application |
|---|---|---|
| `uris` | template-common + template-root | template-common + template-application |
| `destination` | `${basedir}` | `${basedir}/application` |
| `parameterDirectory` | `${basedir}` | `${basedir}` |
| Override dir | `${basedir}/generator-overrides` | `${basedir}/application/generator-overrides` |
| `templateParameters.projectPostfix` | `-application` | `-application` |
| Gitignore exclusions | `pom.xml,**/pom.xml,judo.sh,.mvn/jvm.config` | `pom.xml,**/pom.xml,**/gitkeep,karaf-features/.../feature.xml` |

These are **two distinct generator invocations** sharing only the engine. In
`pipeline.yaml` they will be **two separate entries** in the `generators:` list.

**Required change**: `EsmGeneratorAdapter` must accept these per-invocation
parameters from `GeneratorConfig` (currently it has them partially via
reflection-based parameter building, but `uris`/`parameterDirectory` are not
first-class). Lifecycle hooks (gitignore sync, checksum) need to be reachable.

### Gap 5: Checksum / Gitignore Lifecycle

Each generator currently has 4 distinct Maven executions (generate,
synchronizeGitignore, resetChecksum, checksum). The pipeline currently only
has a single `generate` step.

**Required change**: Either
- (a) Bake the lifecycle into each `GeneratorAdapter` as post-generate hooks
  controlled by config flags, OR
- (b) Add pipeline-level post-generation phases (e.g. `pre-generate`,
  `generate`, `post-generate`) that adapters opt into.

(a) is simpler and matches the current adapter shape.

### Gap 6: UI Client Workflow

Currently `frontend-react/model/pom.xml.hbs` invokes
`judo-tatami-client-workflow-maven-plugin` (legacy). The new pipeline already
has `ESM2UI` and `JSL2UI` stages — **functionally equivalent**, but:

**Required change**: Verify `ESM2UI` adapter exists and produces the same UI
model output that downstream `judo-ui-generator-maven-plugin` expects.
Verify the UI generator adapter (`UiGeneratorAdapter`) produces React output
compatible with current `judo-ui-react-template`.

### Gap 7: Empty `judo-pipeline-core` Module

The `judo-pipeline-core` module exists but contains no source files — only
`pom.xml`. README claims it holds the "Pipeline execution engine, YAML config
loader, adapter wiring", but those classes actually live in
`judo-pipeline-api`.

**Decision point**: Either populate this module by moving impl out of the API,
or delete it. Doesn't block the migration but should be resolved.

---

## Decisions & Open Questions

### Decisions Made During Exploration

1. **Direction confirmed**: All generation moves to root project, driven by
   single `pipeline.yaml`, executed by `judo-pipeline-maven-plugin:execute`.
2. **Submodules become build-only**: After migration, `application/sdk`,
   `application/app`, `application/frontend-react`, etc. contain **no
   generation plugins** — they only compile/package pre-generated sources.
3. **judo-tatami-pipeline is the integration target** — not creating new
   infrastructure; we extend what's there.
4. **Legacy plugins remain temporarily**: `judo-tatami-workflow-pipeline` and
   its Maven plugin stay during the transition; the new pipeline's
   transformation adapters wrap them.

### Open Questions

1. **Context bridge — Option A or B?** (legacy `TransformationContext`
   straight through, vs. new `PipelineContext` façade with bridging)
2. **Where do checksum lifecycle hooks live?** (per-adapter vs. pipeline phase)
3. **`judo-pipeline-core` — populate or delete?**
4. **What happens to `update` command?** Currently
   `mvnd clean compile -DgenerateRoot -DskipApplicationBuild
   -DupdateJudoVersions=true`. Need a pipeline-friendly equivalent.
5. **Per-actor frontend output dirs**: ESM generator splits output by actor
   type (`actorTypeTargetDirectoryResolver`). Confirm this still routes
   correctly when target is centralized at root level.
6. **`generator-overrides`**: The current template supports user override dirs
   at both root and application levels. Pipeline `GeneratorConfig` needs a way
   to pass per-generator override URIs.
7. **Build-time vs. generate-time properties**: Things like
   `${maven.multiModuleProjectDirectory}/model/${model-name}.model` resolve
   inside Maven. The pipeline's `${...}` expansion in `YamlConfigLoader` may
   need expansion of these multi-module-aware properties.

---

## Migration Plan (Outline — Not Implementation)

### Step 1: Pipeline Capability Work (in `judo-tatami-pipeline`)

1. Add `PipelineContext` and thread it through `PipelineAggregatorImpl`.
2. Extend `GeneratorConfig` with `uris`, `templateParameters`,
   `parameterDirectory`, model selector, override URIs.
3. Update each `GeneratorAdapter` (Esm, Psm, Ui) to consume the new fields.
4. Add post-generate hooks (gitignore sync, checksum) — opt-in via config.
5. Add example `pipeline.yaml` covering the fullstack template scenario.

### Step 2: Template Repo Work (in
`judo-esm-fullstack-project-template`)

1. Add a new template: `pipeline.yaml.hbs` at root level — declares stages
   and generators for the fullstack scenario.
2. Modify `judo-esm-fullstack-project-template-root/pom.xml.hbs`:
   - Replace `generate-root` and `generate-application` profiles with a
     single `generate` profile that invokes `judo-pipeline:execute`.
   - Keep `update-version` profile.
3. Modify `judo.sh.hbs`:
   - Remove `generate-root` command.
   - Rewrite `generate` to invoke the pipeline.
   - Adjust `build` to skip generation.
4. Modify per-module POMs in
   `judo-esm-fullstack-project-template-application`:
   - `model/pom.xml.hbs` — remove `judo-tatami-workflow-maven-plugin`,
     just bundle pre-generated `target/generated-resources/model`.
   - `sdk/pom.xml.hbs` — remove `judo-psm-generator-maven-plugin`, add
     pre-generated source directory via `build-helper:add-source`.
   - `app/pom.xml.hbs` — same as sdk.
   - `internal/pom.xml.hbs` — same.
   - `frontend-react/model/pom.xml.hbs` — remove
     `judo-tatami-client-workflow-maven-plugin`.
   - `frontend-react/<actor>/pom.xml.hbs` — remove
     `judo-ui-generator-maven-plugin`.
5. Update `agent-docs` templates that reference the old commands.

### Step 3: Validation

1. Generate a sample project from the new template.
2. Run `judo.sh generate` from clean state — verify all expected files appear.
3. Run `judo.sh build` — verify compilation+packaging works without
   regeneration.
4. Run `judo.sh start` — verify runtime equivalence.
5. Compare generated artifact set vs. old flow for parity (file count,
   key Java classes, frontend bundles).

---

## References

### Source Files Inspected During Exploration

**Template repo** (`judo-esm-fullstack-project-template`):
- `judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs`
- `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs`
- `judo-esm-fullstack-project-template-application/src/main/resources/pom.xml.hbs`
- `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`
- `judo-esm-fullstack-project-template-application/src/main/resources/sdk/pom.xml.hbs`
- `judo-esm-fullstack-project-template-application/src/main/resources/app/pom.xml.hbs`
- `judo-esm-fullstack-project-template-application/src/main/resources/frontend-react/model/pom.xml.hbs`

**Pipeline repo** (`runtime/judo-tatami-pipeline`):
- `README.md`
- `docs/user-guide.md`
- `docs/migration-guide.md`
- `judo-pipeline-api/src/main/java/.../PipelineConfig.java`
- `judo-pipeline-api/src/main/java/.../GeneratorConfig.java`
- `judo-pipeline-api/src/main/java/.../StageConfig.java`
- `judo-pipeline-api/src/main/java/.../PipelineStage.java`
- `judo-pipeline-api/src/main/java/.../TransformationAdapter.java`
- `judo-pipeline-api/src/main/java/.../GeneratorAdapter.java`
- `judo-pipeline-api/src/main/java/.../PipelineAggregator.java`
- `judo-pipeline-api/src/main/java/.../PipelineAggregatorImpl.java`
- `judo-pipeline-api/src/main/java/.../ExecutionResult.java`
- `judo-pipeline-generators/src/main/java/.../EsmGeneratorAdapter.java`
- `judo-pipeline-generators/src/main/java/.../PsmGeneratorAdapter.java`
- `judo-pipeline-maven-plugin/src/main/java/.../PipelineMojo.java`
- `judo-pipeline-maven-plugin/src/main/java/.../GenerateMojo.java`
- `judo-tatami-workflow-pipeline/src/main/java/.../DefaultWorkflow.java`
- `judo-tatami-workflow-pipeline/src/main/java/.../AbstractTatamiPipelineWorkflow.java`
- `judo-tatami-workflow-pipeline-maven-plugin/src/main/java/.../DefaultWorkflowMojo.java`
- `judo-pipeline-examples/configs/pipeline-full.yaml`

### Key Code Findings

- **`PipelineAggregatorImpl.java:105`**:
  `ga.generate(genConfig, null)` — **the missing context flow**.
- **`EsmGeneratorAdapter.java`**: Already does
  `context instanceof Map` → `map.get("esmModel")`, so a Map-based context
  is the path of least resistance.
- **`AbstractTatamiPipelineWorkflow.java`**: The legacy
  `TransformationContext` is the rich source of model artifacts that needs
  bridging into the new pipeline.
- **`judo-pipeline-core/`**: Empty module — placeholder, README is
  aspirational.
