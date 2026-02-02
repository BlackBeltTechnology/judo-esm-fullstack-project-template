# Project Context

## Purpose

The **JUDO ESM Fullstack Project Template** is a Maven-based code generation archetype that produces complete, production-ready JUDO applications from ESM (Editor Specific Model) definitions. This repository contains the **template source code** used to generate fullstack projects - it is not itself a consumer application.

### What This Template Generates

From a single ESM model, this template produces:
- **Backend (Java/OSGi)**: RESTful services, data access layer, business logic framework
- **Frontend (React/TypeScript)**: Complete UI with Material-UI components, routing, state management
- **Database Schema**: Liquibase migration scripts for PostgreSQL and HSQLDB
- **REST API**: JAX-RS endpoints with OpenAPI documentation
- **Authentication**: Keycloak integration with JWT/OIDC
- **Build System**: Maven multi-module setup with optimized profiles
- **Deployment**: Docker containerization with Karaf runtime
- **AI Assistant Integration**: CLI-driven architecture with agents, skills, and commands
- **JUDO Model CLI**: Command-line interface for model querying and manipulation

### Key Distinction

- **This repository**: Template/archetype for code generation (88+ Handlebars templates)
- **Generated projects**: Consumer applications built with JUDO platform

## Tech Stack

- **Java 21** - Template helper implementation
- **Maven 3.9.4+** - Build system and project structure
- **Handlebars 4.1.2** - Template engine for code generation
- **JUDO Generator Commons** - Template utilities
- **JUDO Meta ESM** - Model metamodel
- **Lombok** - Code generation for Java helpers
- **JUnit/Surefire** - Testing framework
- **OSGi/Felix Bundle Plugin** - All modules are OSGi bundles

## Project Conventions

### Code Style

**Java Code:**
- Follow standard Java conventions
- Use **Lombok** annotations where appropriate (`@TemplateHelper` on helper classes)
- Add JavaDoc comments for public methods
- Ensure OSGi bundle compatibility
- Helper methods must be `public static` to be accessible in templates

**Template Code (.hbs files):**
- Use clear, descriptive variable names
- Add comments for complex logic: `{{! Comment }}`
- Follow existing template patterns
- Test templates with multiple model configurations
- Avoid hardcoded values - use template parameters

**Documentation:**
- Use AsciiDoc format for `.adoc` files
- Use Markdown for AI assistant documentation
- Include table of contents for long documents
- Provide code examples where applicable

### Architecture Patterns

**Multi-Module Maven Project:**
```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/    # Helper classes (EsmProjectHelper, StoredVariableHelper)
├── judo-esm-fullstack-project-template-root/      # Handlebars templates (88+ .hbs files)
│   └── src/main/resources/
│       └── .claude/                               # AI assistant integration
│           ├── agents/                            # Domain-specific agents (with skills: metadata)
│           ├── commands/                          # Custom slash commands
│           └── skills/                            # Skill-based documentation (folder hierarchy)
├── judo-esm-fullstack-project-template-application/  # Application-level templates
└── judo-esm-fullstack-project-template-test/      # Test infrastructure
```

**Template Registration:**
- Templates are registered in `fullstack-project.yaml`
- Each template has: name, pathExpression, templateName, actorTypeBased flag
- Templates can be copied (static) or generated (processed through Handlebars)

**Helper System:**
- Helper classes in `-common` module
- Methods annotated and `public static`
- Available in templates via `{{ helperMethod parameter }}`

**CLI-Driven Architecture (.claude/):**
Generated projects include a comprehensive AI assistant integration:

- **Agents** (`agents/`): Domain-specific agents with skill auto-loading
  - Agents use `skills:` metadata header to declare which skills to auto-load
  - Agent bodies contain only metadata headers and system prompts (no inline docs)
  - `judo-backend-development` - Backend Java/OSGi development (skills: judo-backend, judo-model)
  - `judo-frontend-development` - React/TypeScript UI development (skills: judo-frontend)
  - `judo-model-development` - ESM model modifications (skills: judo-model)
  - `judo-integration-testing` - Backend integration tests (skills: judo-integration-testing, judo-model)
  - `judo-e2e-testing` - Playwright E2E tests (skills: judo-e2e-testing)
  - `judo-deployment` - Build and deployment operations (skills: judo-deployment)
  - `judo-agent-documentation` - Documentation generation
  - `judo-model-cli-operator` - JUDO Model CLI operations (restricted Bash permissions)

- **Commands** (`commands/`): Custom slash commands for common tasks
  - `/judo-build`, `/judo-start`, `/judo-stop` - Project lifecycle
  - `/judo-query-model`, `/judo-get-element` - Model interrogation via CLI
  - `/judo-backend-operation`, `/judo-frontend-hook` - Implementation
  - `/judo-integration-test`, `/judo-generate-docs` - Testing and docs

- **Skills** (`skills/`): Folder-hierarchy documentation (SKILL.md as metadata only)
  - Each skill has SKILL.md with YAML frontmatter (name, description)
  - Documentation files loaded on-demand when skill is invoked
  - Folder hierarchy preserved for organization
  - `judo-backend/` - Custom operations, interceptors, data access
  - `judo-frontend/` - Hooks, theming, i18n, development workflow
  - `judo-model/` - ESM metamodel with CLI subfolders:
    - `querying/` - CLI query documentation
    - `mutations/` - CLI mutation documentation
    - `tracing/` - CLI tracing documentation
    - `esm_metamodel/` - ESM metamodel reference
  - `judo-integration-testing/` - Test patterns and best practices
  - `judo-e2e-testing/` - Playwright helpers and patterns
  - `judo-deployment/` - Build, configuration, production setup
  - `judo-database/` - Schema evolution, database patterns
  - `judo-configuration/` - Application configuration
  - `judo-domain/` - Domain documentation and diagrams

- **CLI-Only Model Tooling**: JUDO Model CLI is generated unconditionally
  - No `enableModelCli` configuration flag needed
  - No conditional blocks in templates for model tooling
  - CLI agent has restricted Bash permissions for CLI-only commands

### Testing Strategy

**Unit Tests:**
- Run with: `mvn clean test`
- Test reports in: `target/surefire-reports/`
- Code coverage via JaCoCo: `target/site/jacoco/`

**Integration Testing (Template Validation):**
1. Build template: `mvn clean install`
2. Note SNAPSHOT version from build output
3. Create test project with `judo-esm-generator-maven-plugin`
4. Configure plugin to use SNAPSHOT version
5. Generate project: `mvn generate-sources`
6. Verify generated output in `target/classes/`
7. Test generated project build

### Git Workflow

**Branching Model:** GitFlow

- **develop** - Main development branch (default)
- **master** - Stable releases only
- **feature/JNG-XXX_description** - New features (branch from develop)
- **bugfix/JNG-XXX_description** - Bug fixes for releases
- **hotfix/JNG-XXX_description** - Critical production fixes
- **release/X.Y** - Release preparation

**Commit Convention:**
- **All commits must include a JIRA ticket reference**: `JNG-XXX` must appear in commit messages
- Format: `JNG-XXX: Brief description of change`

**Version Format:** `MAJOR.MINOR.PATCH.YYYYMMDD_HHMMSS_COMMITID_BRANCH` (for development)

## Domain Context

**JUDO Platform Concepts:**
- **ESM (Editor Specific Model)**: The domain model that defines entities, relationships, and operations
- **Tatami**: The runtime framework that powers generated JUDO applications
- **Actors**: User roles/personas defined in the model that drive UI generation
- **Transfer Objects**: Data transfer types for API communication
- **Custom Operations**: Business logic entry points implemented in Java
- **JUDO Model CLI**: Command-line interface for querying and manipulating ESM models

**Template Generation Flow:**
1. ESM model is parsed by `judo-esm-generator-maven-plugin`
2. Template parameters are passed (groupId, artifactId, version, etc.)
3. Handlebars templates are processed with model data and helpers
4. Generated output creates complete project structure

**Key Model Elements Available in Templates:**
- `{{ model.name }}` - The ESM model name
- `{{ actors }}` - Collection of actor definitions
- `{{ entities }}` - Entity definitions from the model
- Template parameters from generator configuration

**JUDO Model CLI Integration:**
Generated projects include CLI commands for model operations:
- `judo-cli query` - Query model elements with filters
- `judo-cli get` - Get specific element by XMI ID or path
- `judo-cli list` - List entities, operations, or actors
- Commands are wrapped by `.claude/commands/` for AI assistant use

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

### Dependency Version Management
All JUDO platform versions are managed in root `pom.xml` properties:
- `judo-generator-commons-version`
- `judo-meta-esm-version`
- `judo-tatami-version`

## External Dependencies

### JUDO Platform Components
- **judo-meta-esm** - ESM metamodel and generator plugin (https://github.com/BlackBeltTechnology/judo-meta-esm)
- **judo-generator-commons** - Template utilities and helper infrastructure
- **judo-tatami** - Runtime framework for generated applications
- **judo-model-cli** - Command-line interface for ESM model operations

### Third-Party Libraries
- **Handlebars (4.1.2)** - Template engine (com.github.jknack:handlebars)
- **Spring Expression (5.0.0)** - Expression language for path expressions
- **Lombok (1.18.34)** - Code generation for helper classes
- **SLF4J/Logback** - Logging infrastructure

### Build Infrastructure
- **GitHub Actions** - CI/CD workflows
- **JUDO Nexus** - Artifact repository (nexus.judo.technology)
- **Maven Central (Sonatype)** - Public release repository

### Maven Profiles
- **modules** (default) - Builds all modules
- **sign-artifacts** - Signs artifacts for release
- **release-dummy** - Test deployment to local filesystem
- **release-judong** - Deploy to JUDO Nexus
- **release-central** - Deploy to Maven Central
- **update-source-code-license** - Update license headers

### AI Assistant Integration
Generated projects include Claude Code integration:
- **Agents** - Domain-specific task specialists (8 agents)
- **Commands** - Custom slash commands (20+ commands)
- **Skills** - Organized documentation and knowledge base
- **OpenSpec** - Change proposal and specification system

## License

Eclipse Public License 2.0 (EPL-2.0)
