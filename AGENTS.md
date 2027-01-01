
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

- `{{ model.name }}` - The ESM model name (**guaranteed PascalCase** — see below)
- `{{ lowerCase model.name }}` - Lowercase model name (jammed, no separators; `NewTestModel` → `newtestmodel`)
- `{{ upperCase model.name }}` - Uppercase model name
- Template parameters from generator configuration (groupId, artifactId, version, etc.)

#### `model.name` is canonical PascalCase (JNG-6395)

As of JNG-6395, the user-supplied `-DmodelName=...` value is canonicalized to PascalCase **upstream** by the `create-judo-project` / `create-jsl-judo-karaf-project` Mojos in [`judo-version-updater-maven-plugin`](https://github.com/BlackBeltTechnology/judo-version-updater-maven-plugin). Every input casing (`New_test_model`, `new-test-model`, `newTestModel`, `NEW_TEST_MODEL`, ...) reaches the templates as the same canonical form (e.g. `NewTestModel`).

Consequences for `.hbs` authors in this repo:

- `{{ model.name }}` SHOULD be used directly in identifier slots. **No further normalization is necessary.**
- `{{ lowerCase model.name }}` produces a deterministic, jammed lowercase form (`newtestmodel`). The previous JNG-6395 attempt added per-slot helpers (`kebabName` / `snakeName` / `pascalName`) to repair separator-bearing inputs; that approach was superseded once the upstream Mojos took ownership of canonicalization.
- Hyphenated artifactIds (`new-test-model`) are NOT produced today. The Mojo passes an `artifactId` parameter derived via `modelName.toLowerCase()` for compatibility, but the templates derive Maven coordinates from `{{ lowerCase model.name }}` directly. A future template sweep can swap the derivation to honor the upstream `ModelNameNormalizer.toArtifactId(...)`; until then, accept `newtestmodel` as the canonical artifactId base.

For the full cross-repo design, see `openspec/changes/pascalcase-model-name-standardization-noop/` in this repo and `openspec/changes/pascalcase-model-name-standardization/` in `judo-version-updater-maven-plugin`.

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

## Build tool versions (JNG-6500)

Lombok 1.18.48, JaCoCo 0.8.16, explicit `<proc>full</proc>` on `maven-compiler-plugin` (root `pom.xml` and generated root + application poms, ecj and javac branch). Generated poms: Lombok 1.18.48, Mockito 5.25.0 (`mockito-core` + `mockito-junit-jupiter`). JDK stays 21. Change of a version in a `pom.xml.hbs` needs the same change in `src/test/resources/baseline-*`.

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.

<!-- dox-check -->
## Pull request check for `AGENTS.md` rows

Which files need a row: files in a directory that has an `AGENTS.md`. Files in the repository root need none, and files
in an existing directory without an `AGENTS.md` need none until it gets one; never add them to this file. A new source
directory gets its own `AGENTS.md`. Without the `kb_*` tools, search with `rg` and read the files directly.

`.github/workflows/dox.yml` reports on a pull request: a changed file whose row was not updated, a deleted file that still
has a row, and in `src/` also a new file without a row, a new directory without an `AGENTS.md`, and a new row that
names a missing file. It does not ask for changes to `pom.xml` rows. With `--mode warn` in the workflow it only reports, with `--mode fail` it fails the pull request.
Run it before you push: `python3 .github/scripts/check-dox.py --base origin/develop` (`origin/master` in a repository
without `develop`).

Rows still right after the change? End a commit message with an empty line and then this line:
`Dox-Unchanged: <reason>`
It counts for every unchanged row of the pull request, so read them all first.
