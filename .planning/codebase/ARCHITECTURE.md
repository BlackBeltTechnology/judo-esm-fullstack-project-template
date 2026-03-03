# Architecture

**Analysis Date:** 2026-02-26

## Pattern Overview

**Overall:** Multi-tiered code generation architecture with embedded AI orchestration

**Key Characteristics:**
- Template-driven code generation using Handlebars
- Maven archetype pattern for project scaffolding
- Embedded JUDOSPEC/OpenSpec workflow system in generated output
- ESM metamodel-driven generation from JUDO models
- Multi-agent orchestration with hook-based guardrails

## Layers

**Template Source Layer:**
- Purpose: Define Handlebars templates that generate target project structure
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/`
- Contains: 180+ `.hbs` template files, `fullstack-project.yaml` registry
- Depends on: Helper classes, ESM metamodel
- Used by: Maven build process, JUDO generator plugin

**Helper Layer:**
- Purpose: Provide transformation utilities for template rendering
- Location: `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/`
- Contains: `EsmProjectHelper.java` (string transformations), `StoredVariableHelper.java` (variable storage)
- Depends on: Handlebars API, JUDO generator commons
- Used by: Template engine during rendering

**Build/Packaging Layer:**
- Purpose: Compile and package templates as Maven artifacts
- Location: Root `pom.xml` and module `pom.xml` files
- Contains: Maven configurations, dependency management, build profiles
- Depends on: Maven plugins, OSGi bundle plugin
- Used by: CI/CD pipelines, local development builds

**Agent Orchestration Layer (Generated Output):**
- Purpose: Embedded AI development workflow in consumer projects
- Location: `.claude/` in generated projects (91 template files)
- Contains: 8 commands, 15 agents, 27 hooks, 10 scripts, 3 skills
- Depends on: Claude Code SDK, Python 3, SQLite
- Used by: Developers working in generated JUDO projects

**Application Layer (Generated Output):**
- Purpose: Complete fullstack JUDO application structure
- Location: Generated project modules (backend, frontend, testing, deployment)
- Contains: Java/Karaf backend, React/TypeScript frontend, database schemas, Docker configs
- Depends on: JUDO runtime platform, Karaf/OSGi
- Used by: End users of generated applications

## Data Flow

**Template Generation Flow:**

1. Maven build invokes generator plugin with ESM model input
2. Generator reads `fullstack-project.yaml` for template registry
3. For each template entry, evaluate `conditionExpression` (e.g., `#shouldGenerateAgentCli()`)
4. Template engine loads `.hbs` file and injects model context + helper methods
5. Handlebars renders template with ESM model data (actors, entities, operations)
6. Output written to target directory with specified permissions
7. Process repeats for 180+ templates to create complete project structure

**JUDOSPEC Workflow (in Consumer Projects):**

1. Developer sends natural language request to `AGENTS.md` entry point
2. Entry point routes to orchestrator command (`/opsx:propose`, `/opsx:apply`, etc.)
3. Command spawns specialized agents via XML delegation protocol
4. Hooks intercept agent tool calls (PreToolUse guards, PostToolUse validators)
5. Registry tracks state transitions in `judospec/registry.db` SQLite database
6. Agents write artifacts to `openspec/changes/<name>/` directory
7. Apply engine executes tasks with wave-based parallelization
8. Verification agent validates outputs, integration tests run
9. Archive command merges knowledge back to specs and generates changelog
10. State stored for resumability across sessions

**State Management:**
- Template state: Build-time evaluation of Spring EL expressions in `fullstack-project.yaml`
- Runtime state: SQLite registry (`judospec/registry.db`) for change lifecycle tracking
- Session state: `.claude/settings.json` for model tier and workflow configuration

## Key Abstractions

**Template Registry:**
- Purpose: Declarative mapping of templates to output paths
- Examples: `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- Pattern: YAML entries with `name`, `pathExpression`, `templateName`, `conditionExpression`, `permission`, `actorTypeBased`, `copy`

**Template Helper:**
- Purpose: Static methods accessible in Handlebars templates
- Examples: `EsmProjectHelper.java` (L43-98 show `plainName()`, `pathName()`, `filePathName()`, `packageName()`)
- Pattern: `@TemplateHelper` annotation on class, `public static` methods called via `{{ helperName param }}`

**OpenSpec Change:**
- Purpose: Container for all artifacts related to a single code change
- Examples: `openspec/changes/<name>/` with `proposal.md`, `design.md`, `tasks.md`, `specs/`
- Pattern: Directory-based artifact collection with `.openspec.yaml` manifest

**Agent Protocol:**
- Purpose: Standardized XML-based delegation between orchestrator and subagent
- Examples: Commands spawn agents via `<agent name="..."><task>...</task></agent>` blocks
- Pattern: Orchestrator writes XML, agent reads from `<files_to_read>`, returns structured output

**Hook System:**
- Purpose: Fail-closed guards and fail-open validators for agent tool calls
- Examples: `guard_model_query.py.hbs` (guard), `researcher_validator.py.hbs` (validator)
- Pattern: Python scripts read JSON stdin, exit 0/1, write to stderr for blocks

## Entry Points

**Maven Build Entry:**
- Location: `pom.xml` (L1-733)
- Triggers: `mvn clean install` or generator plugin invocation
- Responsibilities: Compile helpers, package templates, run tests, deploy artifacts

**Consumer Project Entry (AGENTS.md):**
- Location: `AGENTS.md.hbs` template → `AGENTS.md` in generated project
- Triggers: Developer natural language request
- Responsibilities: Route to appropriate JUDOSPEC command, provide system overview

**JUDOSPEC Commands:**
- Location: `.claude/commands/judospec/*.md.hbs` templates
- Triggers: Slash commands (`/judospec:research`, `/judospec:proposal`, `/judospec:apply`, etc.)
- Responsibilities: Orchestrate multi-agent workflows, manage state, delegate to subagents

**OpenSpec Commands:**
- Location: `.claude/commands/opsx/*.md` (L1-80 examples)
- Triggers: Slash commands (`/opsx:propose`, `/opsx:apply`, `/opsx:explore`, `/opsx:archive`)
- Responsibilities: Simplified workflow for single-change development, artifact generation

## Error Handling

**Strategy:** Multi-layer validation with fail-closed guards and fail-open validators

**Patterns:**
- Template generation errors: Maven build fails if template syntax invalid or helper method missing
- Guard hooks (PreToolUse): Block tool call execution if preconditions not met (exit 1), write reason to stderr
- Validator hooks (PostToolUse): Check output format, warn on issues but don't block (exit 0 always)
- Agent deviation handling: Executor agent auto-corrects minor deviations, escalates major issues
- Registry state errors: SQLite transactions ensure atomic state updates, rollback on failure
- Resume protocol: Checkpoint tasks pause execution, fresh agent spawned to continue with full context

## Cross-Cutting Concerns

**Logging:**
- Template generation: Maven build output (INFO, DEBUG levels)
- JUDOSPEC execution: Hook stderr for errors, agent output for progress
- Registry operations: SQLite logging to `judospec/registry.db` with timestamps

**Validation:**
- Template syntax: Handlebars parser validates at build time
- Output format: PostToolUse validator hooks check artifact structure
- Model schema: JUDO ESM metamodel validation before generation
- Task plans: `parse_tasks.py` validates YAML syntax and required fields
- Gap closure: Discuss mode iterates until all proposal gaps resolved

**Authentication:**
- No authentication in template layer (build-time only)
- Consumer project auth: Generated from ESM model (Keycloak/JWT patterns)
- Agent execution: Claude Code API key in user environment

---

*Architecture analysis: 2026-02-26*
