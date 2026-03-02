# Contributing to JUDO ESM Fullstack Project Template

Thank you for your interest in contributing to the JUDO ESM Fullstack Project Template! This guide walks you through everything you need to know -- from setting up your development environment to submitting a pull request.

## Table of Contents

- [Overview](#overview)
- [Development Environment](#development-environment)
- [Project Structure](#project-structure)
- [Making Changes](#making-changes)
  - [Template Development](#template-development)
  - [Helper Class Development](#helper-class-development)
  - [Documentation Updates](#documentation-updates)
- [Coding Standards](#coding-standards)
- [Testing Changes](#testing-changes)
- [Git Workflow](#git-workflow)
- [Contribution Process](#contribution-process)
- [Submitting Issues](#submitting-issues)
- [Submitting Pull Requests](#submitting-pull-requests)
- [Build Profiles](#build-profiles)
- [Release Process](#release-process)
- [License](#license)
- [Getting Help](#getting-help)

---

## Overview

This project is a **Maven-based code generation archetype** that produces complete fullstack JUDO applications. It is the **template source**, not a consumer application. When the JUDO ESM generator plugin processes an ESM model, it uses the Handlebars templates (`.hbs` files) in this repository to produce a fully functioning fullstack project -- backend, frontend, database schemas, REST APIs, and documentation.

Understanding this distinction is essential: you are editing the templates that _generate_ code, not the generated code itself. Changes you make here will affect every project generated from these templates.

---

## Development Environment

### Required Tools

| Tool | Version | Purpose |
|------|---------|---------|
| Java | 21 | Building template helper classes |
| Maven | 3.9.4+ | Build system and dependency management |
| Git | Latest | Version control |
| IDE | IntelliJ IDEA or Eclipse | Development (Maven support required) |

> **Note:** Please also review the parent project's [CONTRIBUTING guide](https://github.com/BlackBeltTechnology/judo-community/blob/develop/CONTRIBUTING.adoc) for additional environment requirements.

### Installing Java 21

[SDKMAN](https://sdkman.io/) is the recommended way to manage Java installations:

```bash
# Install Java 21 via SDKMAN
sdk install java 21-open

# Verify installation
java -version
```

### Installing Maven 3.9.4+

```bash
# Install Maven via SDKMAN
sdk install maven 3.9.4

# Verify installation
mvn -version
```

### Configuring Maven Settings

The project's dependencies are hosted on a private Nexus repository. You need to configure your `~/.m2/settings.xml` with the appropriate credentials so Maven can download them during the build:

```xml
<settings>
    <servers>
        <server>
            <id>judong-nexus-distribution</id>
            <username>YOUR_USERNAME</username>
            <password>YOUR_PASSWORD</password>
        </server>
    </servers>
</settings>
```

> **Important:** Replace `YOUR_USERNAME` and `YOUR_PASSWORD` with the credentials provided by the project maintainers. Never commit this file to version control.

### Clone and Build

Once your tools are installed and Maven is configured, clone the repository and verify that everything builds successfully:

```bash
# Clone the repository
git clone https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template.git
cd judo-esm-fullstack-project-template

# Build all modules
mvn clean install

# Run tests
mvn clean test
```

A successful build confirms that your environment is correctly set up.

---

## Project Structure

This project contains the **template source code** -- over 88 Handlebars templates, Java helper classes, and configuration files that together define how JUDO fullstack applications are generated.

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/    # Java helper classes
│   └── src/main/java/.../
│       ├── EsmProjectHelper.java                  # Template helper methods
│       └── StoredVariableHelper.java              # Variable storage utilities
├── judo-esm-fullstack-project-template-root/      # Handlebars templates
│   └── src/main/resources/
│       ├── fullstack-project.yaml                 # Template registry
│       ├── *.hbs                                  # Root-level templates
│       ├── agent-docs/*.hbs                       # AI documentation templates
│       └── [subdirectories]/*.hbs                 # Module-specific templates
├── judo-esm-fullstack-project-template-application/  # Application templates
├── judo-esm-fullstack-project-template-test/         # Test infrastructure
└── pom.xml                                           # Root build configuration
```

| Module | Role |
|--------|------|
| **common** | Java helper classes used during template rendering. These provide string manipulation, path conversion, and other utilities. |
| **root** | The Handlebars templates (`.hbs` files) and the `fullstack-project.yaml` registry that defines which templates to generate. |
| **application** | Application-specific template resources. |
| **test** | Test infrastructure for validating template output. |

---

## Making Changes

### Template Development

Templates are the heart of this project. Each `.hbs` file is a Handlebars template that produces one or more files in the generated project.

```mermaid
flowchart LR
  A[Locate or create .hbs file] --> B[Edit template content]
  B --> C[Register in fullstack-project.yaml]
  C --> D["Build: mvn clean install"]
  D --> E[Test with consumer project]
  E --> F[Verify generated output]
```

**Step-by-step workflow:**

1. **Locate or create the template file** in `judo-esm-fullstack-project-template-root/src/main/resources/`. Templates are organized into subdirectories by concern (e.g., `agent-docs/` for documentation templates). Choose the appropriate subdirectory for your change, or create a new one if none fits.

2. **Edit the Handlebars template** (`.hbs` file). Use Handlebars syntax for dynamic content (`{{ }}`, `{{#if}}`, `{{#each}}`, etc.) and add comments for complex logic using `{{! Comment }}`. Study existing templates to understand the conventions in use.

3. **Register the template** in `fullstack-project.yaml` if it is new. Each entry specifies the template name, output path expression, and whether it is actor-type-based:

   ```yaml
   - name: my-new-template
     pathExpression: "'path/to/output'"
     templateName: path/to/template.hbs
     actorTypeBased: false
   ```

   For static files that should be copied as-is rather than processed through Handlebars, add `copy: true`.

4. **Build the project** to package the templates:

   ```bash
   mvn clean install
   ```

5. **Test with a consumer project** by configuring the `judo-esm-generator-maven-plugin` to use your SNAPSHOT version, running `mvn generate-sources`, and inspecting the output in `target/classes/`.

6. **Verify the generated output** to ensure it produces valid, well-formatted code.

### Helper Class Development

Helper classes provide reusable methods that templates can call. For example, `{{ plainName string }}` converts a string to lowercase with underscores. All helper logic lives in the `common` module.

**Step-by-step workflow:**

1. **Edit the helper class** at `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`.

2. **Ensure the class uses the `@TemplateHelper` annotation** and that each helper method is `public static`. This is a hard requirement -- Handlebars can only invoke static methods, and the annotation is what registers the class with the template engine.

   ```java
   @TemplateHelper
   public class EsmProjectHelper {
       public static String plainName(String input) {
           // implementation
       }
   }
   ```

3. **Build the common module first**, then the root module so it picks up the changes:

   ```bash
   cd judo-esm-fullstack-project-template-common && mvn clean install
   cd .. && mvn clean install
   ```

4. **Use the helper in a template**:

   ```handlebars
   {{ plainName variableName }}
   ```

**Available helpers** (from `EsmProjectHelper`):

| Helper | Usage | Description |
|--------|-------|-------------|
| `plainName` | `{{ plainName string }}` | Convert to lowercase with underscores |
| `pathName` | `{{ pathName fqName }}` | Convert fully qualified name to path-safe name |
| `filePathName` | `{{ filePathName fqName }}` | Convert fully qualified name to file system path |
| `packageName` | `{{ packageName name }}` | Extract package name from namespace |

### Documentation Updates

When updating project documentation, be aware of which files belong to this repository and which are templates for generated projects:

| File | Scope | Format |
|------|-------|--------|
| `README.adoc` | This repository | AsciiDoc |
| `AGENTS.md` | This repository | Markdown |
| `CLAUDE.md` | This repository | Markdown |
| `CONTRIBUTING.md` | This repository | Markdown |
| `agent-docs/*.hbs` | Generated projects | Handlebars/Markdown |
| `AGENTS.md.hbs` | Generated projects | Handlebars/Markdown |

> **Important:** The `.hbs` files under `agent-docs/` and at the root level (like `AGENTS.md.hbs`) are templates that produce documentation in generated consumer projects. They are not documentation for this repository.

---

## Coding Standards

### Java Code

- Follow standard Java naming and formatting conventions.
- Use **Lombok** annotations where appropriate to reduce boilerplate.
- Add JavaDoc comments for all public methods, especially helper methods that templates will call.
- Ensure OSGi bundle compatibility -- all modules are packaged as OSGi bundles via the Felix Bundle Plugin.
- Use the `@TemplateHelper` annotation on every helper class so the template engine registers it.

### Template Code

- Use clear, descriptive variable names in Handlebars expressions.
- Add comments for complex logic: `{{! This block handles actor-specific routing }}`.
- Follow existing template patterns -- study similar templates before creating new ones.
- Test templates with multiple model configurations to catch edge cases.
- Avoid hardcoded values -- use template parameters or helper methods instead.
- Set file permissions via `permission: rwxrwx---` in `fullstack-project.yaml` when the generated file needs to be executable.

### Documentation

- Use Markdown format for `.md` files and AsciiDoc for `.adoc` files.
- Include a table of contents for long documents.
- Provide code examples where applicable.
- Cross-reference related documentation.
- Keep examples up to date with current versions.

---

## Testing Changes

### Unit Tests

Run the full test suite or target a specific module:

```bash
# Run all tests
mvn clean test

# Run tests for the common module only
cd judo-esm-fullstack-project-template-common
mvn clean test
```

### Integration Testing

Because this project produces templates rather than a running application, integration testing means generating a project and inspecting the output. Follow these steps:

1. **Build the template** to produce a SNAPSHOT artifact:

   ```bash
   mvn clean install
   ```

2. **Note the SNAPSHOT version** printed in the build output (e.g., `1.2.3-SNAPSHOT`).

3. **Create or use an existing test project** that depends on the `judo-esm-generator-maven-plugin`.

4. **Configure the plugin** in the test project's `pom.xml` to reference your SNAPSHOT version:

   ```xml
   <plugin>
       <groupId>hu.blackbelt.judo.generator</groupId>
       <artifactId>judo-esm-generator-maven-plugin</artifactId>
       <version>YOUR-SNAPSHOT</version>
   </plugin>
   ```

5. **Generate the project**:

   ```bash
   mvn generate-sources
   ```

6. **Verify the output** in `target/classes/`. Check that your template changes produce the expected files with correct content.

7. **Build the generated project** to confirm it compiles and passes its own tests.

### Test Coverage

JaCoCo is configured for code coverage reporting. After running tests, find the reports at:

```bash
mvn clean test
# Reports generated at target/site/jacoco/
```

---

## Git Workflow

This project follows the **GitFlow** branching model. All development happens on `develop`, and stable releases are tagged on `master`.

### Branching Model

```mermaid
gitGraph
  commit id: "initial"
  branch develop
  checkout develop
  commit id: "dev work"
  branch feature/JNG-100_new-feature
  checkout feature/JNG-100_new-feature
  commit id: "JNG-100: add feature"
  commit id: "JNG-100: tests"
  checkout develop
  merge feature/JNG-100_new-feature id: "merge feature"
  branch release/1.0
  checkout release/1.0
  commit id: "bump version"
  checkout master
  merge release/1.0 id: "v1.0.0" tag: "v1.0.0"
  checkout develop
  merge release/1.0 id: "back-merge release"
  commit id: "continued dev"
  branch bugfix/JNG-200_fix-typo
  checkout bugfix/JNG-200_fix-typo
  commit id: "JNG-200: fix typo"
  checkout develop
  merge bugfix/JNG-200_fix-typo id: "merge bugfix"
  checkout master
  branch hotfix/JNG-300_critical
  checkout hotfix/JNG-300_critical
  commit id: "JNG-300: critical fix"
  checkout master
  merge hotfix/JNG-300_critical id: "v1.0.1" tag: "v1.0.1"
  checkout develop
  merge hotfix/JNG-300_critical id: "back-merge hotfix"
```

### Branch Types

| Branch Pattern | Base Branch | Purpose |
|----------------|-------------|---------|
| `develop` | -- | Main development branch. All feature branches merge here. This is the default branch. |
| `master` | -- | Stable releases only. Never commit directly to master. |
| `feature/JNG-XXX_description` | `develop` | New features and enhancements. |
| `bugfix/JNG-XXX_description` | `develop` or `release/*` | Bug fixes for upcoming releases. |
| `hotfix/JNG-XXX_description` | `master` | Critical production fixes that cannot wait for the next release. Merged back to both master and develop. |
| `release/X.Y` | `develop` | Release preparation. Only version bumps and final fixes go here. |

> **Mandatory:** Every commit must include a JIRA ticket reference in the format `JNG-XXX`. Commits without a ticket reference will be rejected during review.

### Commit Message Format

Use this format for all commit messages:

```
JNG-XXX: Brief description of the change

Longer description if needed, explaining:
- What was changed
- Why it was changed
- Any side effects or related changes

Fixes #123
```

The first line should be concise (under 72 characters). The body is optional but encouraged for non-trivial changes. Reference GitHub issues with `Fixes #123` or `Relates to #456` when applicable.

---

## Contribution Process

The following diagram shows the end-to-end contribution workflow:

```mermaid
sequenceDiagram
  participant Dev as Developer
  participant Fork as GitHub Fork
  participant PR as Pull Request
  participant CI as GitHub Actions
  participant Main as develop branch

  Dev->>Fork: Fork repository & clone locally
  Dev->>Fork: Create feature branch (feature/JNG-XXX_description)
  Dev->>Fork: Make changes, build & test locally
  Dev->>Fork: Commit with JNG-XXX ticket reference
  Dev->>Fork: Push feature branch to fork
  Dev->>PR: Open Pull Request targeting develop
  CI->>PR: Automated build & test suite runs
  PR-->>Dev: Review feedback (if any)
  Dev->>Fork: Address feedback & push updates
  CI->>PR: Re-run checks on updated code
  PR->>Main: Maintainer approves & merges
```

**Step by step:**

1. **Fork the repository** on GitHub.

2. **Clone your fork** locally:

   ```bash
   git clone https://github.com/YOUR_USERNAME/judo-esm-fullstack-project-template.git
   cd judo-esm-fullstack-project-template
   ```

3. **Create a feature branch** from `develop`:

   ```bash
   git checkout develop
   git pull origin develop
   git checkout -b feature/JNG-XXX_short_description
   ```

4. **Make your changes** and commit them with a JIRA ticket reference:

   ```bash
   git add -A
   git commit -m "JNG-XXX: Description of changes"
   ```

5. **Push to your fork**:

   ```bash
   git push origin feature/JNG-XXX_short_description
   ```

6. **Open a Pull Request** targeting the `develop` branch.

7. **Wait for CI checks** to pass and for a maintainer to review your code. Address any feedback promptly.

---

## Submitting Issues

Before opening a new issue, search the [existing issues](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues) to see if your problem has already been reported.

### Gathering Information

When filing an issue, include the following details so maintainers can reproduce and diagnose the problem:

- **Java version**: output of `java -version`
- **Maven version**: output of `mvn -version`
- **Template version** being used
- **ESM model version** (if applicable)
- **Full error messages and stack traces**
- **Steps to reproduce** the problem

### Issue Template

Use the [issue form](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues/new/choose) and fill in the following sections:

| Section | What to Include |
|---------|-----------------|
| **Description** | Clear summary of the problem or request. |
| **Steps to Reproduce** | Detailed, numbered steps to trigger the issue. |
| **Expected Behavior** | What should happen. |
| **Actual Behavior** | What actually happens. |
| **Environment** | Java version, Maven version, OS. |
| **Additional Context** | Error logs, screenshots, links to related issues. |

---

## Submitting Pull Requests

### PR Checklist

Before submitting your pull request, verify the following:

- [ ] Code builds successfully: `mvn clean install`
- [ ] All tests pass: `mvn clean test`
- [ ] Changes follow the [coding standards](#coding-standards) described above
- [ ] Documentation is updated (if behavior changes)
- [ ] All commit messages reference a JIRA ticket (`JNG-XXX`)
- [ ] No merge conflicts with the `develop` branch
- [ ] PR is focused -- one feature or fix per pull request

### PR Description

Every pull request should include:

1. **Title** in the format `JNG-XXX: Description` referencing the JIRA ticket.
2. **Description** covering:
   - What changes were made and why
   - How the changes were tested
   - Any breaking changes or migration notes
3. **Linked issues** using `Fixes #123` or `Relates to #456`.

### Code Review Process

After you submit a pull request, this is what happens:

1. **Automated checks** run via GitHub Actions (build, tests, linting).
2. A **maintainer reviews** the code for correctness, style, and compatibility.
3. **Feedback** is provided via PR comments.
4. You **address the feedback** by pushing additional commits to the same branch.
5. The maintainer **approves** the changes once everything looks good.
6. The PR is **merged** into the target branch.

---

## Build Profiles

Maven profiles let you customize the build for different scenarios. The table below lists all available profiles:

| Profile | Default | Description |
|---------|---------|-------------|
| `modules` | Yes | Builds all project modules. Active by default. |
| `sign-artifacts` | No | Signs build artifacts with GPG for release deployment. |
| `release-dummy` | No | Deploys artifacts to a local filesystem directory for testing the release process. |
| `release-judong` | No | Deploys artifacts to the JUDO Nexus repository. |
| `release-central` | No | Deploys artifacts to Maven Central via Sonatype. |
| `generate-github-asciidoc-diagrams` | No | Generates PNG diagram images from AsciiDoc sources. |
| `update-source-code-license` | No | Updates EPL-2.0 license headers in all source files. |

### Using Profiles

```bash
# Build with a specific profile
mvn clean install -Prelease-dummy

# Combine multiple profiles
mvn clean install -Psign-artifacts,release-judong

# Skip the modules profile
mvn clean install -DskipModules=true

# Update license headers
mvn clean process-sources -Pupdate-source-code-license
```

---

## Release Process

Releases are managed by project maintainers using GitHub Actions. See [CIFLOW.adoc](.github/CIFLOW.adoc) for the complete CI/CD workflow documentation.

### Version Numbering

This project uses **semantic versioning**: `MAJOR.MINOR.PATCH`

| Component | When to Increment |
|-----------|-------------------|
| **MAJOR** | Breaking changes that require consumer projects to update their configuration or code. |
| **MINOR** | New features that are backward compatible. |
| **PATCH** | Bug fixes and minor corrections. |

Development (SNAPSHOT) versions include a timestamp suffix:

```
MAJOR.MINOR.PATCH.YYYYMMDD_HHMMSS_COMMITID_BRANCH
```

---

## License

By contributing to this project, you agree that your contributions will be licensed under the **Eclipse Public License 2.0** (EPL-2.0).

See [LICENSE.txt](LICENSE.txt) for the full license text.

---

## Getting Help

- **Documentation**: [README.adoc](README.adoc), [AGENTS.md](AGENTS.md)
- **Issues**: [GitHub Issues](https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues)
- **JIRA**: [BlackBelt Atlassian](https://blackbelt.atlassian.net/jira/dashboards)
- **Community**: [JUDO Community](https://github.com/BlackBeltTechnology/judo-community)

### Additional Resources

- [JUDO Community Guidelines](https://github.com/BlackBeltTechnology/judo-community)
- [JUDO Meta ESM Documentation](https://github.com/BlackBeltTechnology/judo-meta-esm)
- [JUDO Platform Documentation](https://internal-documentation.judo.technology)
- [CI/CD Workflow Documentation](.github/CIFLOW.adoc)

---

Thank you for contributing to the JUDO ESM Fullstack Project Template!
