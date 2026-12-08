## Why

This change is part of the multi-module feature: **system-actor-no-frontend**

### Master Feature Context
> Master change for feature `system-actor-no-frontend` (JNG-6466, branch `feature/JNG-6466_SystemActorNoFrontend`).
> Module change (created at ship time by the orchestra planner):
> `template/judo-esm-fullstack-project-template/openspec/changes/system-actor-no-frontend/`, carrying the
> template-local deltas for `template-helpers` (new parameter + helpers), `template-application`,
> `template-resources` (actor-based templates render per frontend actor) and `template-test` (fixtures,
> variants, pipeline byte identity). Scope: `judo-esm-fullstack-project-template` (rank 10),
> `judo-tatami-tests` (rank 11, version bump + regression build).

## Why

The ESM fullstack project template generates a React frontend, an e2e module, a Karaf frontend bundle, a
launcher and three pipeline UI generators for *every* actor, including `kind="SYSTEM"` actors. A SYSTEM
actor is an API-only client: its Keycloak client defaults to `BEARER_ONLY` (no browser login), ESM theme and
menu attributes do not apply to it, and an anonymous SYSTEM actor would get a browsable UI over an
unauthenticated API. The frontend is never used but costs a React build, an e2e module, a bundle and three
generator runs per build.

RackInspect works around it today (`AiService`): four hand-maintained files in `.generator-ignore`, three
overridden `pipeline.yaml.generator-ui-*` fragments with a name check, and generated `ai_service` frontend and
e2e folders committed because the template rewrites them on every generate. Every project with a SYSTEM actor
would have to repeat that.

## What Changes

- An actor is a **frontend actor** when its `kind` is `HUMAN`, or when it is a SYSTEM actor listed in the new
  generator parameter `systemActorFrontends` (comma-separated fully qualified actor names, default empty).
- Only frontend actors get, in both layouts (`usePipeline` true and false):
  - `frontend-react/<actor>/` (`pom.xml`, `.generator-ignore`, `generator-parameter.properties`),
  - `e2e/<actor>/pom.xml`,
  - the `Run And Open <model> <actor> Frontend.launch` launcher,
  - a `<module>` entry in `frontend-react/pom.xml` and `e2e/pom.xml`, the README actor list,
  - the frontend dependency in `karaf-features/pom.xml` and the bundle in `feature.xml`,
  - the `ui-react`, `ui-typescript-rest` and `ui-e2e` generators in `application/model/pipeline.yaml`.
- A model with no frontend actor is generated as if `generateFrontendModule=false` (and no e2e module), so no
  empty aggregator or dangling `<module>` is produced.
- When the frontend or e2e module is generated, a `systemActorFrontends` entry that names no SYSTEM actor of
  the model fails generation with a message listing the model's SYSTEM actors (catches typos and stale names).
- Backend modules (sdk, rest, internal, app, schema, docker, interceptors) are unchanged for all actors.
- **BREAKING (generated output)**: a project with SYSTEM actors loses their frontend/e2e/launcher/bundle/UI
  generators on the next generate. Restore them with `systemActorFrontends=<fqName>`. Previously generated
  per-actor poms, `.generator-ignore`, parameter file and launcher of a SYSTEM actor are removed by the
  generator's stale-file cleanup; the earlier UI-generator output left in `frontend-react/<system-actor>` and
  `e2e/<system-actor>` is inert and should be deleted. The release note states both options.
- Projects without SYSTEM actors (Northwind, all `judo-tatami-tests` models) generate byte-identical output.

## Capabilities

### New Capabilities
- `actor-frontend-selection`: which actors of an ESM model get frontend-side artifacts in a generated
  fullstack project, the `systemActorFrontends` opt-in, its validation, and the no-frontend-actor fallback.

### Modified Capabilities
- `model-build-pipeline`: the per-actor UI generators (`ui-react`, `ui-typescript-rest`, `ui-e2e`) and the
  per-actor `generator-parameter.properties` are emitted per *frontend* actor instead of per actor.

## Impact

- `template/judo-esm-fullstack-project-template`:
  - `-common`: `StoredVariableHelper` (new parameter constant, `isFrontendActor`, `frontendActorTypes`,
    `hasFrontendActors` helpers) + `StoredVariableHelperTest`.
  - `-application`: `fullstack-project.yaml` (5 actor-based entries + aggregator conditions),
    `frontend-react/pom.xml.hbs`, `frontend-react/README.adoc.hbs`, `e2e/pom.xml.hbs`,
    `karaf-features/pom.xml.hbs`, `feature.xml.model-bundles.fragment.hbs`, `model/pipeline.yaml.hbs`, and
    the application/root templates that list the frontend/e2e modules.
  - `-test`: build-time SYSTEM-actor fixtures derived from Northwind, generation-only variants (incl. opt-in, workflow, actor-filtered, SYSTEM-only, inert, upgrade),
    `SystemActorFrontendTest`, and a pipeline-layout baseline + `PipelineByteIdentityTest`.
  - Template repository docs (`README.md`, `doc/`) document `systemActorFrontends`; generated root files
    (`generator-parameter.properties`, `README.adoc`) stay unchanged to keep byte identity.
- `runtime/judo-tatami-tests`: template version bump; regression build (no SYSTEM actors, output unchanged).
- Not affected: `judo-meta-esm` (`ActorType.kind` already exists, default `HUMAN`), `judo-tatami-client`
  (esm2ui still builds a UI application per actor; it is simply not generated), `judo-ui-*` templates.
- Out of scope: `judo-jsl-fullstack-karaf-project-template` (same pattern; follow-up ticket).
- Downstream: RackInspect can drop its `.generator-ignore` entries, fragment overrides and `ai_service`
  frontend/e2e folders after upgrading.


### Module-Specific Context (judo-esm-fullstack-project-template)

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


## What Changes

Changes specific to `judo-esm-fullstack-project-template` as part of the system-actor-no-frontend feature.
See design.md and tasks.md for implementation details.
