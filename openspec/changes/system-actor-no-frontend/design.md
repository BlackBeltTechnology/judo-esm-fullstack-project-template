## Context

Part of feature: **system-actor-no-frontend**

## Module: judo-esm-fullstack-project-template

### Module Architecture (from AGENTS.md)


# AI Assistant Guide for JUDO ESM Fullstack Project Template

This file provides comprehensive guidance for AI coding assistants (Claude Code, Cursor, GitHub Copilot, etc.) when working with code in this repository.

## Project Overview


This is the **judo-esm-fullstack-project-template** - a Maven-based code generation archetype that produces complete fullstack JUDO applications. This is NOT a consumer application, but rather the template/generator that creates them.

### What This Repository Does

- Generates complete JUDO fullstack project structures from ESM models
- Uses Handlebars templates (`.hbs` files) to generate Java, TypeScript, configuration, and documentation
- Provides helper classes (`EsmProjectHelper`, `StoredVariableHelper`) for template rendering
- Produces projects with: backend (Karaf/OSGi), frontend (React/TypeScript), database schemas, REST APIs, and documentation

### Key Distinction

**This repository**: Template/archetype for code generation
**Generated projects**: Consumer applications built with JUDO platform

The `AGENTS.md.hbs` file in `judo-esm-fullstack-project-template-root/src/main/resources/` is a template that gets included in **generated projects**, not documentation for this repository. JUDO development guides (formerly `agent-docs/`) live in [judo-blueprint](https://github.com/BlackBeltTechnology/judo-blueprint). Generated projects contain no agent-harness configuration (no `.claude/`, skills, subagents or hooks); JUDO agent behaviour is delivered by a separate pi plugin.

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Tech Stack

- **Java 21** - Template helper implementation
- **Maven** - Build system and project structure
- **Handlebars** - Template engine for code generation
- **JUDO Generator Commons** - Template utilities
- **JUDO Meta ESM** - Model metamodel
- **Lombok** - Code generation for Java helpers
- **JUnit/Surefire** - Testing framework

## Project Structure

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/
│   └── src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/
│       ├── EsmProjectHelper.java          # Template helper methods
│       └── StoredVariableHelper.java      # Variable storage utilities
├── judo-esm-fullstack-project-template-root/
│   └── src/main/resources/
│       ├── fullstack-project.yaml         # Template definitions
│       ├── *.hbs                          # Root-level templates
│       └── [subdirectories]/*.hbs         # Module-specific templates
├── judo-esm-fullstack-project-template-application/
│   └── (Application-specific templates)
├── judo-esm-fullstack-project-template-test/
│   └── (Test infrastructure)
└── pom.xml                                # Root build configuration
```

## Build Commands

### Full Build
```bash
mvn clean install
```

### Run Tests Only
```bash
mvn clean test
```

### Build Without Tests
```bash
mvn clean install -DskipTests
```

### Build Specific Module
```bash
cd judo-esm-fullstack-project-template-common
mvn clean install
```

### Profile-Based Builds
```bash
# Skip module builds
mvn clean install -DskipModules=true

# Sign artifacts (for release)
mvn clean install -Psign-artifacts

# Deploy to specific repository
mvn clean deploy -Prelease-judong
mvn clean deploy -Prelease-central
```

## Development Workflow

### Modifying Template Files

1. Template files are located in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Use `.hbs` extension for Handlebars templates
3. Template configuration is in `fullstack-project.yaml`
4. Build the project to package templates: `mvn clean install`

### Adding New Templates

1. Create `.hbs` file in appropriate subdirectory under `src/main/resources/`
2. Register template in `fullstack-project.yaml`:
   ```yaml
   - name: my-new-template
     pathExpression: "'path/to/output'"
     templateName: path/to/template.hbs
     actorTypeBased: false
   ```
3. Build project: `mvn clean install`
4. Test with JUDO ESM generator plugin in a consumer project

### Modifying Template Helpers

1. Edit helper classes in `judo-esm-fullstack-project-template-common/src/main/java/`
2. Helper methods must be `public static` to be accessible in templates
3. Use `@TemplateHelper` annotation on helper classes
4. Build common module: `cd judo-esm-fullstack-project-template-common && mvn clean install`
5. Build root module to pick up changes

### Template Helper Usage in .hbs Files

Available helper methods (from `EsmProjectHelper`):
- `{{ plainName string }}` - Convert to lowercase with underscores
- `{{ pathName fqName }}` - Convert FQN to path-safe name
- `{{ filePathName fqName }}` - Convert FQN to file system path
- `{{ packageName name }}` - Extract package name from namespace

### Testing Changes

This project uses Maven test infrastructure:
- Test module: `judo-esm-fullstack-project-template-test/`
- Run tests: `mvn clean test`
- Test reports: `target/surefire-reports/`

To test template changes in a real project:
1. Build this template: `mvn clean install`
2. Use the SNAPSHOT version in a test project's `pom.xml`
3. Run `judo-esm-generator-maven-plugin` with the test project
4. Verify generated output

## Important Constraints

### Template Development Rules

- **Never edit generated projects directly** - Changes must be made in `.hbs` templates here
- **Template syntax**: Use Handlebars syntax (`{{ }}`, `{{# }}`, etc.)
- **Helper methods**: Must be static and annotated with `@TemplateHelper`
- **Version management**: Use `${revision}` property for CI-friendly versioning
- **File permissions**: Set via `permission: rwxrwx---` in `fullstack-project.yaml`

### Build Constraints

- **Java 21 required** - Set in `maven.compiler.source` and `maven.compiler.target`
- **Maven 3.9.4+** - Minimum version specified in properties
- **OSGi/Felix Bundle Plugin** - All modules are OSGi bundles
- **Flatten Maven Plugin** - Resolves CI-friendly versions

### Dependency Management

- Parent POM manages all dependency versions
- JUDO platform versions locked in properties:
  - `judo-generator-commons-version`
  - `judo-meta-esm-version`
  - `judo-tatami-version`
- Update versions in root `pom.xml` properties section

## Maven Profiles

### Available Profiles

- **modules** (active by default) - Builds all modules
- **sign-artifacts** - Signs artifacts with GPG for release
- **release-dummy** - Deploys to local file system for testing
- **release-judong** - Deploys to JUDO Nexus repository
- **release-central** - Deploys to Maven Central via Sonatype
- **generate-github-asciidoc-diagrams** - Generates PNG diagrams from AsciiDoc
- **update-source-code-license** - Updates license headers in source files

### Using Profiles

```bash
# Build with specific profile
mvn clean install -Prelease-dummy

# Multiple profiles
mvn clean install -Psign-artifacts,release-central

# Skip modules profile
mvn clean install -DskipModules=true
```

## Common Tasks

### Update JUDO Platform Versions

1. Edit root `pom.xml` properties:
   ```xml
   <judo-generator-commons-version>NEW_VERSION</judo-generator-commons-version>
   <judo-meta-esm-version>NEW_VERSION</judo-meta-esm-version>
   <judo-tatami-version>NEW_VERSION</judo-tatami-version>
   ```
2. Build: `mvn clean install`
3. Test with sample project

### Update License Headers

```bash
mvn clean process-sources -Pupdate-source-code-license
```

### Generate Code Coverage Report

```bash
mvn clean test
# Reports in target/site/jacoco/
```

### Create Release

1. Ensure clean working directory: `git status`
2. Update version: Edit `<revision>` in root `pom.xml`
3. Build and test: `mvn clean install`
4. Sign and deploy: `mvn clean deploy -Psign-artifacts,release-judong`
5. Tag release: `git tag -a v1.0.0 -m "Release 1.0.0"`
6. Push: `git push && git push --tags`

## Template Variables

Templates have access to model-based variables through the JUDO ESM generator:

### Common Variables in Templates

- `{{ model.name }}` - The ESM model name
- `{{ lowerCase model.name }}` - Lowercase model name
- `{{ upperCase model.name }}` - Uppercase model name
- Template parameters from generator configuration (groupId, artifactId, version, etc.)

### Conditional Logic in Templates

```handlebars
{{#if frontendType}}
  Frontend type is: {{frontendType}}
{{/if}}

{{#each actors}}
  Actor: {{this.name}}
{{/each}}
```

## File Organization

### Template Categories

1. **Root templates** - Core project files (pom.xml, README, judo.sh)
2. **generator-overrides/** - User override mechanisms

### Copy vs Generate

Templates can be:
- **Generated** (`.hbs` processed) - Default behavior
- **Copied** (`copy: true` in yaml) - Static files (e.g., `.gitignore`)

## Git Workflow

- **Main branch**: `develop`
- **Feature branches**: `feature/JNG-XXXX_Description`
- This repository tracks template source, not generated output
- `.gitignore` excludes: `target/`, `.settings/`, `*.iml`, etc.
- **All commits must reference JIRA ticket**: `JNG-XXX` in commit message

## Documentation

### Repository Documentation (this repo)

- `README.md` - User-facing archetype usage guide
- `CONTRIBUTING.md` - Contribution guidelines
- `AGENTS.md` (this file) - AI assistant guidance for template development
- `CLAUDE.md` - Pointer to this file for Claude Code compatibility

### Generated Project Documentation (templates)

- `AGENTS.md.hbs` - Minimal, harness-agnostic AI assistant guide (generated once, then user-owned via `.generator-ignore`)

## Key Dependencies

```xml
<!-- Template Engine -->
<dependency>
  <groupId>com.github.jknack</groupId>
  <artifactId>handlebars</artifactId>
  <version>4.1.2</version>
</dependency>

<!-- JUDO Metamodel -->
<dependency>
  <groupId>hu.blackbelt.judo.meta</groupId>
  <artifactId>hu.blackbelt.judo.meta.esm.model</artifactId>
  <version>${judo-meta-esm-version}</version>
</dependency>

<!-- JUDO Generator Commons -->
<dependency>
  <groupId>hu.blackbelt.judo.generator</groupId>
  <artifactId>judo-generator-commons</artifactId>
  <version>${judo-generator-commons-version}</version>
</dependency>
```

## Troubleshooting

### Build Failures

**"Cannot resolve ${revision}"**
- Run: `mvn clean install` from root (flatten-maven-plugin will resolve)

**"Class not found: EsmProjectHelper"**
- Build common module first: `cd judo-esm-fullstack-project-template-common && mvn clean install`

**"Template not found"**
- Check `fullstack-project.yaml` for correct path
- Verify `.hbs` file exists in `src/main/resources/`

### Testing Generated Projects

1. Build template: `mvn clean install`
2. Note SNAPSHOT version from build output
3. Create test project with `judo-esm-generator-maven-plugin`
4. Point plugin to template: `<version>YOUR-SNAPSHOT</version>`
5. Generate: `mvn generate-sources`
6. Inspect: `target/classes/` for generated files

## Best Practices

1. **Test template changes** - Always generate a test project after modifications
2. **Use helper methods** - Don't duplicate string transformation logic in templates
3. **Document template parameters** - Add comments in `.hbs` files
4. **Follow existing patterns** - Study similar templates before creating new ones
5. **Version control** - Commit template changes with descriptive messages
6. **Build incrementally** - Build and test each module after changes
7. **Review generated output** - Ensure templates produce valid, formatted code

## Additional Resources

- **README.md** - Comprehensive project documentation with usage examples
- **CONTRIBUTING.md** - Detailed contribution guidelines and workflow
- **.github/CIFLOW.md** - CI/CD workflows and release process
- https://github.com/BlackBeltTechnology/judo-meta-esm - ESM metamodel documentation
- https://github.com/BlackBeltTechnology/judo-community - JUDO community hub
- https://internal-documentation.judo.technology - JUDO platform documentation

## commons-lang3 (JNG-6430)

Helpers use `org.apache.commons.lang3.StringUtils` (`capitalize`/`uncapitalize`); root `pom.xml` shared `<dependencies>` adds `commons-lang3:3.14.0` next to `handlebars`. Was handlebars' shaded `com.github.jknack.handlebars.internal.lang3`, absent in handlebars 4.4.0 → `NoClassDefFoundError` when a newer handlebars wins on the generator classpath.


## Design

# Design

## Context

See proposal.md for motivation; requirements are in `specs/actor-frontend-selection` and the
`specs/model-build-pipeline` delta.

Current state (template develop `661100c5`, after JNG-6460):

- The ESM generator engine (`judo-meta-esm` `EsmGenerator` over `judo-generator-commons`) iterates the ESM
  `ActorType`s. Templates see `model`, `actorTypes` and, for `actorTypeBased` entries, `actorType` — in
  Handlebars as `actorTypes` / `actorType`, in SpEL (`pathExpression`, `conditionExpression`) as
  `#actorTypes` / `#actorType`.
- ESM `ActorType.kind` is an `ActorKind` enum (`HUMAN` default, `SYSTEM`). Nothing in the template reads it.
- `StoredVariableHelper` (`-common`, `@TemplateHelper` + `@ContextAccessor`) exposes the `generateXxx`
  generator parameters as no-arg static helpers usable from both Handlebars and SpEL
  (`shouldGenerateFrontendModule()`, `shouldGenerateE2EModule()`, `shouldUsePipeline()` …), reading the
  parameters from a `ThreadLocalContextHolder` map.
- Per-actor frontend artifacts come from 5 `actorTypeBased: true` entries in
  `-application/src/main/resources/fullstack-project.yaml` and from 6 Handlebars `{{# each actorTypes }}` loops
  (`frontend-react/pom.xml.hbs`, `frontend-react/README.adoc.hbs`, `e2e/pom.xml.hbs`,
  `karaf-features/pom.xml.hbs`, `feature.xml.model-bundles.fragment.hbs`, `model/pipeline.yaml.hbs`).
- `shouldGenerateFrontendModule` / `shouldGenerateE2EModule` appear 20 times: 14 in `fullstack-project.yaml`
  (4 of them on the `actorTypeBased` entries above, 10 on aggregator/model entries), 2 in `pom.xml.hbs`, 2 in
  `model/pipeline.yaml.hbs`, 1 each in `karaf-features/pom.xml.hbs` and `feature.xml.model-bundles.fragment.hbs`.
  The 16 non-actor sites gate the frontend/e2e *aggregators, model modules and module lists*.
- `EsmGenerator` passes templates the actor types *after* the `actors` filter (`-Dactors=…`,
  `AbstractEsmProjectMojo` discriminator predicate), so `actorTypes` can be a subset of the model's actors.
- Generator parameters reach `StoredVariableHelper` through the `ThreadLocalContextHolder` map; the `-test`
  module runs every generation as a Maven plugin execution in `generate-sources` (`validateModels=false`) and
  only invoker-builds `esm/root` (Northwind) in the `generatorTest` profile.
- esm2ui (`judo-tatami-client`) builds a UI `Application` for every actor, SYSTEM included; that stays. The UI
  model may contain an application nobody generates code for; that is harmless.

## Goals / Non-Goals

**Goals:**
- One place decides "is this actor a frontend actor"; every per-actor frontend site and every frontend/e2e
  aggregator site asks it.
- Byte-identical output for models without SYSTEM actors (Northwind, all `judo-tatami-tests` models), in both
  layouts.
- Fail fast on a mistyped or stale `systemActorFrontends` entry.

**Non-Goals:**
- Deleting the *remaining* content of `frontend-react/<system-actor>` / `e2e/<system-actor>` (see Risks).
- Changing esm2ui, the UI model, Keycloak client generation or any backend module.
- The JSL fullstack Karaf template (follow-up ticket).
- `judo.sh` build modes: the frontend-only mode on a project without frontend actors is a user error and keeps
  failing as it does today with `generateFrontendModule=false`.

## Decisions

**D1 — Pure selection helpers plus one validating gate, all in `StoredVariableHelper`.**
`ModelGenerator.generateFile` evaluates every entry's `conditionExpression` but renders the Handlebars template
of *every* entry regardless of the result (the condition only decides whether the file is written). Anything a
Handlebars helper does therefore happens on every generation. Hence the split:
- constant `SYSTEM_ACTOR_FRONTENDS = "systemActorFrontends"` and list parsing (trim, drop empties, de-duplicate);
- *pure, never throw* (usable from Handlebars and SpEL): `isFrontendActor(ActorType)` (`kind != SYSTEM` or its
  `fQName` listed), `frontendActorTypes(Collection<ActorType>)` (filter, order preserved), and
  `hasFrontendActors(model)`: false only when *the model* (all `ActorType`s of the model's ResourceSet, never the
  `actors`-filtered `actorTypes`) has at least one SYSTEM actor and no frontend actor; a model with no actor at
  all keeps today's output (true). Aggregators are model-level so a run limited to a SYSTEM actor cannot switch
  off (and let the generator delete) the HUMAN actors' aggregators;
- *validating* (SpEL only): `systemActorFrontendsValid(model)` returns `true` or throws (D3). It is called only
  from `conditionExpression`s, after the module flag, so SpEL `&&` short-circuiting decides whether validation
  runs.
No caching: the actor set is recomputed per call from the ResourceSet (a handful of actors, cheap). `ModelCache`
deliberately joins the scopes of runs that share a ResourceSet, so it must not hold anything that depends on a
generator parameter (selection results, "already logged" flags). The actor collection is an explicit argument
(`#actorTypes` / `actorTypes`, `#model` / `model`) rather than read from the ThreadLocal map, which is an engine
detail. *Alternative:* the existing `EsmProjectHelper` (`-common`, model-derived helpers such as `pathName`) —
rejected, these are driven by a generator parameter like every other `StoredVariableHelper` method, and
`StoredVariableHelperTest` already covers parameter parsing. *Alternative:* filter actors in `EsmGenerator` via
`actorTypePredicate` — rejected: it would also drop backend per-actor output and change `judo-meta-esm`.

**D2 — Sites switch from "all actors" to "frontend actors".**
- The 5 frontend `actorTypeBased` entries (`frontend-react/actor/*` ×3, `e2e/actor/pom.xml`,
  `launcher/RunFrontend.launch`) get `&& #systemActorFrontendsValid(#model) && #isFrontendActor(#actorType)`
  after their existing module flag.
- The 10 frontend/e2e aggregator/model entries in `fullstack-project.yaml` get
  `&& #systemActorFrontendsValid(#model) && #hasFrontendActors(#model)` after their existing flag.
- Handlebars: the 6 loops become `{{# each (frontendActorTypes actorTypes) as |actorType| }}`; the 6 frontend/e2e
  conditions in `pom.xml.hbs`, `model/pipeline.yaml.hbs`, `karaf-features/pom.xml.hbs` and
  `feature.xml.model-bundles.fragment.hbs` also require `(hasFrontendActors model)`. Handlebars never calls the
  validating helper.
- Whitespace of the edited Handlebars blocks must render unchanged for HUMAN-only models (D4 byte identity).
  The no-arg `shouldGenerateFrontendModule()` keeps meaning "the user flag"; root templates are untouched.
Fragment partials (`pipeline.yaml.generator-ui-*`) are only reached through the filtered loop, so project
overrides of those fragments (RackInspect) keep working and their name checks become redundant.

**D3 — `systemActorFrontends` format and validation.**
Comma-separated fully qualified actor names, the same `fQName` string the templates already render for the
actor (`actorType.fQName`, e.g. `rackinspect::services::ai_service::AiService`). `systemActorFrontendsValid`
throws `IllegalArgumentException` when an entry is not the `fQName` of a SYSTEM actor among *all* actor types
of the model; the message names the entry and lists the SYSTEM actors' `fQName`s. Because `ModelGenerator`
rethrows a failed SpEL condition as "Could not evaluate condition expression" *without* the cause, the helper
logs the same message at ERROR before throwing; several entries may evaluate it in parallel, so the line may
appear more than once (accepted; no shared "logged" state, see D1). Validation runs exactly when at least one
frontend-side module flag (frontend, e2e, launcher) is on, independent of the model's actors; with all three off
the parameter is inert. *Alternative:* validate from an always-evaluated root entry — rejected, it would add a
helper call to every project for a parameter that has no effect there. *Alternative:* silently ignore unknown
names — rejected, a typo would silently drop a wanted frontend. *Alternative:* match simple `name` too —
rejected, ambiguous across packages.

**D4 — Tests: build-time SYSTEM fixtures, generation-only variants, a pipeline baseline.**
Northwind (`judo-meta-esm` northwind-model) has five HUMAN actors and no SYSTEM actor; changing it would ripple
through every Northwind consumer. In the `-test` module:
- *Fixtures*: new executions in the `initialize` phase (before every `generate-sources` generation) unpack
  `northwind-esm.model` into their **own** directory (`target/fixtures/`, never `esm/root/model/`, which the
  Northwind invoker build uses) and rewrite `kind="HUMAN"` → `kind="SYSTEM"` for `ExternalUser`
  (`northwind-system.model`) and for all actors (`northwind-systemonly.model`). Variants reference them with a
  plain file path in `<esm>` (`getArtifact` accepts non-`mvn:` paths).
- *Variants* (application templates only, `validateModels=false`, generation-only like `nofrontend`), all with
  `generateLauncherModule=true` and `generateE2eModule=true` (both default `false`) so launcher and e2e sites are
  exercised: `systemactor`, `systemactor-optin` (`systemActorFrontends=<ExternalUser fQName>`),
  `systemactor-workflow` (`usePipeline=false`) with its reference `northwind-launcher-workflow` (Northwind,
  `usePipeline=false`, same flags), `systemactor-filtered` (`actors=<ExternalUser>`), `systemonly`,
  `inert` (all frontend-side modules off, bogus list), `upgrade` (Northwind, then `northwind-system.model` into
  the same directory), and `northwind-launcher` (HUMAN-only Northwind, same flags) as the reference for the
  opt-in comparison and for HUMAN launcher/e2e byte identity. They are never invoker-built, so ESM validation rules on SYSTEM actors
  sharing access points with HUMAN actors (`relationFeature.evl`) do not apply to the fixtures.
- *Assertions*: new `SystemActorFrontendTest` (modelled on `PipelineLayoutTest`, `GeneratedTrees`, `Poms`):
  presence/absence per spec, opt-in tree equals Northwind's tree for `ExternalUser` paths, workflow variant
  omissions, `systemonly` has no `frontend-react/`/`e2e/` and every listed `<module>` exists, backend files equal
  between `systemactor` and `systemactor-optin` (excluding `.generated-files*`, as `GeneratedTrees.files` does),
  and between `systemactor` and `northwind-launcher` (same model except `ExternalUser.kind`): every file outside
  `frontend-react/`, `e2e/`, `launcher/` identical, and `model/pipeline.yaml` / Karaf files identical after
  removing exactly `ExternalUser`'s UI generators / frontend dependency and bundle lines. This catches a
  backend regression that the opt-in comparison (same template on both sides) cannot.
  `GeneratedTrees.frontendActors()` lists `application/frontend-react` and must tolerate its absence.
- *Byte identity, both layouts*: `WorkflowByteIdentityTest` already covers the workflow layout. Before any
  template edit, the template-generated files of the pipeline-layout tree `esm/root` (+ `application`) and of
  `northwind-launcher` are captured from the current template into `src/test/resources/baseline-pipeline/`; a
  `PipelineByteIdentityTest` compares against it with the same normalisation as `WorkflowByteIdentityTest`
  (root `<revision>`) and excludes files the template does not generate (`verify.groovy`, `model/*.model`,
  `judo-version.properties`).
- *Unit*: `StoredVariableHelperTest` covers parsing (trim, empty, duplicates), `isFrontendActor`, filtering order,
  `hasFrontendActors`, the unknown-entry and HUMAN-entry exceptions and their message, and validation against
  the ResourceSet rather than the passed subset (EMF actors built in-memory).
- *Not automated*: the end-to-end generation-failure message through the Maven plugin, and a full reactor build
  of a SYSTEM-only project (manual-only rows in `test-plan.md`).
- *Documentation*: `systemActorFrontends` is documented in the template repository (`README.md` parameter table,
  `doc/`), **not** in generated root files (`generator-parameter.properties.hbs`, `README.adoc.hbs`), which would
  break byte identity.

**D5 — `judo-tatami-tests` only bumps the template version.**
Its models have no SYSTEM actor (checked: no `kind="SYSTEM"`), so generated projects must not change; its
regular generate-and-build is the product-level regression gate (green build). Byte identity is proven in the
template module (TP-15/TP-16), not here: the product harness has no develop-tree comparison. No new test model there.

## Risks / Trade-offs

- [Existing projects lose a SYSTEM-actor frontend they used] → on regeneration the engine deletes every file
  listed in the previous `.generated-files-<actor>` that is no longer produced (unless `.generator-ignore`
  covers it): the SYSTEM actor's `frontend-react/<S>/pom.xml`, `generator-parameter.properties`,
  `e2e/<S>/pom.xml` and its launcher go away, its `<module>` and bundle entries disappear.
  `frontend-react/<S>/.generator-ignore` lists itself, so it protects itself and stays. What remains is that file
  plus the earlier UI-generator output in `frontend-react/<S>/` and `e2e/<S>/`, with no pom — inert (not in the reactor, not matched by `judo.sh`'s `find … -name pom.xml`) but clutter.
  **BREAKING** in proposal + release note: delete both folders, or set `systemActorFrontends` before
  regenerating to keep the frontend. A `SystemActorFrontendTest` case regenerates the `systemactor` variant over
  a Northwind-generated tree to pin this behaviour.
- [Template overrides of `frontend-react/pom.xml`, `e2e/pom.xml`, `karaf-features/pom.xml`, `feature.xml` in a
  project's `.generator-ignore`] → unaffected (ignored files are not regenerated); documented in the release
  note that they can be dropped.
- [The helper exception surfaces wrapped in a Handlebars/SpEL exception] → unit test asserts the message;
  the end-to-end failure output is a manual-only check.
- [Handlebars sub-expression helpers with collection arguments] → `StaticMethodValueResolver` helpers already
  take model arguments (`plainName actorType.fQName`); a collection argument is new and is covered by the
  `systemactor` variant failing loudly if unsupported. Fallback: a block helper
  `{{# eachFrontendActor actorTypes }}` or a SpEL-computed context variable via the entry's factory expression.
- [Launcher path uses the actor's short `name`] → two actors with the same short name in different packages
  already share one launcher path today; with a HUMAN/SYSTEM pair the SYSTEM actor's stale-file pass could delete
  the shared file. Pre-existing path collision, not introduced here; out of scope (recorded for a follow-up).
- [A model with no frontend actor] → the root `README.adoc` and `judo.sh` still describe frontend build modes
  (known limitation, spec'd).
- [esm2ui still emits a UI application for SYSTEM actors] → accepted; nothing consumes it. Filtering there would
  widen scope to `judo-tatami-client`.

## Migration Plan

1. Merge template PR, then `judo-tatami-tests` version bump (rank order), then superproject develop versions.
2. Projects with SYSTEM actors: either set `systemActorFrontends` before regenerating (keeps the frontend), or
   regenerate and delete the remaining `frontend-react/<actor>` / `e2e/<actor>` folders plus any
   `.generator-ignore` entries / fragment overrides that only existed as the workaround. Entries in
   `.generator-ignore` protect their files from deletion, so the workaround files stay until removed by hand.
3. Rollback: revert the template PR; output returns to "frontend for every actor"; no data or schema impact.

## Doubt Review

Three fresh-context `doubt-reviewer` cycles (single-model, author's model, no inherited context), then one
cross-model cycle on `@propose-review-3` (GPT family; first attempt hit the Codex usage limit, retried after a
successful probe; `@propose-review-1` model-not-available, `@propose-review-2` stalled on the first attempt).
No unresolved blocker or major finding.

| cycle | # | severity | finding | resolution |
|---|---|---|---|---|
| 1 | 1 | blocker | SYSTEM fixture produced after generation (`process-test-resources`) and over the Northwind invoker model | D4: own `initialize` executions into `target/fixtures/`, file path in `<esm>` |
| 1 | 2 | major | documenting the parameter in generated root files breaks byte identity | D4: document in template repo only |
| 1 | 3 | major | no byte-identity check for the pipeline layout | D4/TP-15: `baseline-pipeline` + `PipelineByteIdentityTest` |
| 1 | 4 | major | validation against `actors`-filtered subset | D1/D3: validate against the ResourceSet; TP-7 |
| 1 | 5 | major | validation short-circuited when frontend off, spec said unconditional | spec: inert when no frontend-side module; TP-19 |
| 1 | 6 | major | stale-folder consequences misdescribed | Risks + Migration rewritten (see cycle 2 #1) |
| 1 | 7 | major | SYSTEM-only reactor build not executable in `-test` | spec: structural "every module exists"; build → TP-22 manual-only |
| 1 | 8 | major | generation-failure test impossible in `-test` | unit (TP-5/6) + TP-21 manual-only |
| 1 | 9–14 | minor | SpEL `#` syntax, site count, fixture validation, Keycloak claim, module-change wording, root README | fixed in D2/Context/D4/spec/proposal; README = known limitation |
| 2 | 1 | major | engine *does* delete stale `.generated-files-<actor>` entries | Risks/Migration/spec requirement "Regeneration…"; TP-17 |
| 2 | 2 | major | aggregator rule on filtered `actorTypes` would delete HUMAN aggregators | D1: `hasFrontendActors(model)` model-level; TP-18 |
| 2 | 3 | major | launcher (default off) never exercised | variants enable launcher + e2e; `northwind-launcher` baseline |
| 2 | 4 | major | launcher condition validates although spec said frontend/e2e only | spec trigger = frontend, e2e or launcher |
| 2 | 5–9 | minor | D3 wording, wrapped SpEL cause, baseline exclusions, template-local spec deltas, memo leak | ERROR log, exclusions, module deltas listed, `ModelCache` scope |
| 3 | 1 | major | `frontend-react/<S>/.generator-ignore` protects itself, never deleted | spec/Risks/TP-17 corrected |
| 3 | 2 | major | zero-actor model would lose aggregators (byte identity) | rule = "has SYSTEM actor and no frontend actor"; TP-4, new spec scenario |
| 3 | 3 | major | backend-equality scenario fails on `.generated-files*` | excluded in spec + TP-12 |
| 3 | 4–6 | minor | HUMAN-only launcher typo not validated; log spam; workflow requirement contradiction; `EsmProjectHelper` exists; `GeneratedTrees.frontendActors()` on missing dir | validate-first in `isFrontendActor`, once-per-run log, MODIFIED workflow requirement, D1 text, D4 note |

Cycle-3 fixes were applied without a fourth cycle (bounded loop, 3 cycles); they are textual corrections
verified against the cited source lines.
| X | 1 | blocker | engine renders every Handlebars template even when the condition is false, so validating helpers in Handlebars break `inert` | D1/D2/D3: Handlebars helpers pure; validation only via SpEL `systemActorFrontendsValid(#model)` after the module flag |
| X | 2 | major | TP-13 compared launcher-enabled variant with launcher-less `root-workflow` | new reference variant `northwind-launcher-workflow` |
| X | 3 | major | `actors`-filtered regeneration does not clean the SYSTEM actor | spec scoped to runs that include `S`; TP-17 extended |
| X | 4 | major | launcher path keyed on short name; HUMAN/SYSTEM same-name collision | pre-existing collision, accepted, recorded in Risks for follow-up |
| X | 5 | major | `ModelCache` joins scopes across runs; parameter-dependent caching / log flags unsafe | no caching, no shared log flag (duplicate ERROR lines accepted) |
| X | 6 | major | TP-20 claimed byte identity the product harness cannot check | TP-20 = green generate+build; byte identity stays in TP-15/16 |
| X | 7 | major | TP-12 compared two outputs of the changed template only | TP-12(b): `systemactor` vs `northwind-launcher` incl. `pipeline.yaml`/Karaf minus `E`'s lines |
| X | 8 | minor | pipeline-files requirement ignored `generateFrontendModule` | delta conditioned on frontend module + frontend actor |

(X = cross-model cycle.)

