# Architecture

**Analysis Date:** 2026-02-24

## Pattern Overview

**Overall:** Template-Driven Code Generation Architecture

**Key Characteristics:**
- Maven-based multi-module build system for template packaging
- Handlebars template engine processes ESM metamodel inputs to generate complete fullstack projects
- Helper classes provide template utilities for name transformation and model navigation
- Template registry (YAML) defines output paths, conditions, and permissions for all generated files
- Generated projects include integrated Claude Code agent system with hooks, scripts, and workflows

## Layers

**Template Definition Layer:**
- Purpose: Define what gets generated and where
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- Contains: YAML manifest with 1336+ template definitions, path expressions, conditions
- Depends on: Spring Expression Language for conditions, Handlebars template names
- Used by: JUDO ESM Generator Maven Plugin during code generation phase

**Template Implementation Layer:**
- Purpose: Implement actual file content using Handlebars syntax
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/`
- Contains: 167+ `.hbs` template files for Java, TypeScript, Python, Markdown, YAML, shell scripts
- Depends on: ESM metamodel context, helper classes, Handlebars partials
- Used by: Handlebars engine during template processing

**Helper Layer:**
- Purpose: Provide template utilities for string transformation and model traversal
- Location: `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/`
- Contains: `EsmProjectHelper.java` (name transformations), `StoredVariableHelper.java` (variable storage)
- Depends on: JUDO Generator Commons, JUDO Meta ESM model
- Used by: Handlebars templates via `{{ helperName args }}`

**Build/Packaging Layer:**
- Purpose: Compile helpers, package templates, publish Maven artifacts
- Location: Root `pom.xml`, module `pom.xml` files
- Contains: Maven configurations, dependency management, OSGi bundle metadata
- Depends on: Maven 3.9.4+, Java 21, Felix Bundle Plugin
- Used by: CI/CD pipelines, local development builds

**Claude Code Integration Layer (Generated):**
- Purpose: Provide AI-assisted development capabilities in generated projects
- Location: `.claude/` subdirectory templates
- Contains: Agents (15 templates), commands (9 templates), hooks (Python guards/validators), scripts (10 templates), skills (3 template sets)
- Depends on: JUDOSPEC registry (SQLite), template_manager.py, Claude Code SDK
- Used by: Claude Code in generated consumer projects

## Data Flow

**Template Build Flow:**

1. Developer edits `.hbs` file in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Developer registers template in `fullstack-project.yaml` with pathExpression and conditions
3. Maven build compiles helper classes in `-common` module
4. Maven build packages templates and YAML into `-root` module JAR
5. Artifact published to Maven repository (Nexus/Central)

**Code Generation Flow:**

1. Consumer project runs `judo-esm-generator-maven-plugin` in Maven build
2. Plugin loads ESM model (`.model` file) and parses metamodel
3. Plugin reads `fullstack-project.yaml` from template JAR classpath
4. Plugin evaluates `conditionExpression` for each template (e.g., `#shouldGenerateAgentCli()`)
5. For each active template: Plugin loads `.hbs` file, creates Handlebars context with model + parameters
6. Handlebars engine processes template, calling helper methods (e.g., `{{ pathName fqName }}`)
7. Plugin writes output to path from `pathExpression`, applying file permissions if specified
8. Generated project contains: Java backend, React frontend, documentation, Claude agents/hooks/scripts

**State Management:**
- Template build state: Maven target directories, local repository cache
- Generation state: ESM model metamodel instances passed to template context
- JUDOSPEC state (in generated projects): SQLite registry at `~/.claude/judospec/state/registry.db`

## Key Abstractions

**Template Entry:**
- Purpose: Define single file to generate
- Examples: Lines 86-90 in `fullstack-project.yaml` (`.claude/settings.json` entry)
- Pattern: YAML object with `name`, `pathExpression`, `templateName`, `actorTypeBased`, optional `conditionExpression`/`permission`/`copy`

**Helper Method:**
- Purpose: Reusable transformation logic callable from templates
- Examples: `EsmProjectHelper.plainName()` (line 43), `pathName()` (line 49), `filePathName()` (line 59)
- Pattern: `public static` methods annotated with `@TemplateHelper`, callable as `{{ methodName arg }}`

**Handlebars Template:**
- Purpose: File content with dynamic placeholders
- Examples: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs`
- Pattern: Markdown/code with `{{ variable }}`, `{{# if }}`, `{{# each }}` directives

**Claude Code Agent:**
- Purpose: Specialized AI assistant for specific development tasks
- Examples: `judo-model-designer` (ESM model mutations), `judo-backend-developer` (Java backend), `judo-frontend-developer` (React/TypeScript)
- Pattern: Frontmatter (YAML) + Markdown prompt, hooks for PreToolUse/PostToolUse/SubagentStop

**JUDOSPEC Hook:**
- Purpose: Intercept Claude Code tool calls to enforce constraints or inject context
- Examples: `guard_model_read.py.hbs` (blocks direct `.model` file reads), `register_change.py.hbs` (tracks session state)
- Pattern: Python script reading JSON from stdin, exits 0 (allow) or 1 (block), optional JSON stdout for tool modification

## Entry Points

**Maven Build Entry Point:**
- Location: Root `pom.xml`
- Triggers: `mvn clean install`, CI/CD pipelines
- Responsibilities: Orchestrate multi-module build, compile helpers, package templates, run tests

**Template Processing Entry Point:**
- Location: `fullstack-project.yaml` template list
- Triggers: JUDO ESM Generator Maven Plugin execution in consumer project
- Responsibilities: Iterate template definitions, evaluate conditions, invoke Handlebars engine

**Helper Method Invocation:**
- Location: Within `.hbs` template files (e.g., `{{ plainName model.name }}`)
- Triggers: Handlebars engine processing template expressions
- Responsibilities: Transform strings, navigate model, compute output paths

**Claude Agent Entry Point (Generated Projects):**
- Location: `.claude/agents/*.md` in generated projects
- Triggers: User invokes agent via Claude Code UI or `/agent-name` command
- Responsibilities: Execute domain-specific development tasks with tool access and hook enforcement

**JUDOSPEC Command Entry Point (Generated Projects):**
- Location: `.claude/commands/judospec/*.md` in generated projects
- Triggers: User runs `/judospec:proposal`, `/judospec:apply`, etc.
- Responsibilities: Orchestrate multi-agent workflows for model-driven development

## Error Handling

**Strategy:** Fail-fast during build, defensive during generation

**Patterns:**
- Maven build failures: Compilation errors in helpers abort build, missing templates detected by YAML parser
- Template processing errors: Handlebars syntax errors logged by generator plugin, missing helper methods throw exceptions
- Hook failures: Guard hooks exit 1 to block disallowed operations (e.g., direct `.model` file writes)
- Registry errors: SQLite operations use exponential backoff retry (judospec_registry.py lines 80+)
- Validation hooks: PostToolUse validators check agent output format, exit 1 if malformed

## Cross-Cutting Concerns

**Logging:**
- Template build: Maven/SLF4J (logback-test.xml)
- Generated projects: Python scripts use stderr for warnings, stdout for structured JSON
- Agents: Decision logging via `format_agent_decision.py` SubagentStop hook

**Validation:**
- Template syntax: Handlebars engine validates during generation
- Hook conventions: Guard hooks (fail-closed), validators (check output), trackers (always succeed)
- File permissions: `permission: rwxrwx---` in YAML enforced during file write

**Authentication:**
- Not applicable (template repository is build-time only)
- Generated projects: Keycloak integration via templates in `application/keycloak-theme/`

---

*Architecture analysis: 2026-02-24*
