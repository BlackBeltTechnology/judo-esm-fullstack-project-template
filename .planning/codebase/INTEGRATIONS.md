# External Integrations

**Analysis Date:** 2026-02-10

## APIs & External Services

**JUDO Generator Framework:**
- JUDO ESM Code Generator - Core code generation engine
  - SDK: `judo-esm-generator-maven-plugin` (invoked in `judo-esm-fullstack-project-template-test/pom.xml`)
  - Integration: Maven plugin configuration in `<plugin>` sections
  - Role: Transforms ESM models into Java/UI code

**JUDO CLI (judo-cli.jar):**
- Used by Python guard and researcher hooks for model queries
  - Command pattern: `judo-cli.jar --model model.xmi --query <path>`
  - Integration: Invoked from Python hooks in `.claude/hooks/judospec/guards/`
  - Restriction: Queries limited to `model/` paths via guard validation

**Claude Code Framework:**
- Agent/Command/Skill definitions (.hbs templates)
  - Integration: Generated as `.claude/agents/*.md`, `.claude/commands/*.md`, `.claude/skills/*/SKILL.md`
  - Hook system: Python hooks for workflow control
  - Settings: `.claude/settings.json` configures framework behavior
  - Location: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/`

## Data Storage

**Databases:**
- HSQLDB (in-memory, for testing) - Default SQL dialect
- Referenced as: `sqlDialects: hsqldb` in test generation
- Client: Generated via `judo-rdbms-schema` template
- No direct integration in template; database choice configured in generated projects

**File Storage:**
- Local filesystem only - generates files within project tree
- Output locations:
  - Root templates: `judo-esm-fullstack-project-template-root/src/main/resources/` → project root
  - Common templates: `judo-esm-fullstack-project-template-common/src/main/resources/` → shared code
  - Agent docs: `agent-docs/` directory → `generated-output/agent-docs/`

**State Management:**
- `openspec/state.md` - OpenSpec workflow state tracking (in consumer projects)
- Generated from: `judospec/state.md.hbs` template
- Registry: `.claude/scripts/judospec_registry.py` - Tracks change lifecycle
- Location: `.planning/codebase/` in generated projects

## Authentication & Identity

**Auth Provider:**
- Keycloak (built-in)
  - Integration: Template generates `application/keycloak-theme` module
  - Config: `authenticationUrl` parameter (default: `http://localhost:8080`)
  - Role: Identity provider for fullstack JUDO applications
  - Theme generation: See `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/` for auth configuration

**Custom Auth Support:**
- OAuth 2.0 / OpenID Connect configurations
  - Location: Generated project's `application/app/` module
  - Integration: Backend services configure Spring Security with Keycloak adapter

## Monitoring & Observability

**Error Tracking:**
- Logging only (no external error tracking)
  - Framework: Logback (ch.qos.logback:logback-classic 1.5.12)
  - Configuration: `logback-test.xml` for testing
  - SLF4J bridge: `org.slf4j:jul-to-slf4j` for Java logging unification

**Logs:**
- File-based logging via Logback
  - Consumer projects configured with `judo.properties` template
  - Directory structure: `.claude/hooks/` Python hooks log via stderr
  - State logs: `.planning/codebase/.logs/` for workflow tracking

**Code Quality:**
- SonarQube Scanner - Static analysis integration
  - Config: `sonar-maven-plugin` in parent pom.xml
  - Metrics: Java coverage via JaCoCo, code quality rules

## CI/CD & Deployment

**Hosting:**
- Maven Central (via Sonatype OSS) - Template distribution
- JUDONG Nexus - JUDO ecosystem artifact repository (`nexus.judo.technology`)
- GitHub - Source repository (`BlackBeltTechnology/judo-esm-fullstack-project-template`)

**CI Pipeline:**
- GitHub Actions (likely, based on `.github/` directory)
  - Repository: https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template
  - Profiles activated: `release-central`, `sign-artifacts` for releases

**Maven Plugins for Deployment:**
- `maven-bundle-plugin` - OSGi bundle generation and distribution
- `nexus-staging-maven-plugin` - Sonatype OSS staging and release
- `sign-maven-plugin` - GPG signature generation
- `flatten-maven-plugin` - POM flattening for CI-friendly version variables

**Generated Project Deployment:**
- Docker support via `application/docker/` module (template)
- Karaf container via `application/karaf-offline/` module
- Deployment config: `compose-dev.properties` and `compose-full.properties`

## Environment Configuration

**Required env vars (for template generation):**
- `CLAUDE_PROJECT_DIR` - Project root (used by Python hooks for relative path resolution)
- Template generation parameters (passed to Maven generator):
  - `groupId`, `artifactId`, `version` - Project identification
  - `modelGroupId`, `modelArtifactId`, `modelVersion` - Domain model coordinates
  - `frontendType` - UI framework (e.g., "react")
  - `sqlDialects` - Database dialect selection

**Secrets location:**
- `.env` file (not committed, application-level secrets)
- No secrets in template repository itself
- Generated projects configure secrets via:
  - `judo.properties` - Application settings
  - Keycloak instance configuration
  - CI/CD environment variables (GitHub Actions, Nexus credentials)

## Webhooks & Callbacks

**Incoming:**
- Claude Code command hooks (PreToolUse, PostToolUse, PreCommand, PostCommand)
  - Guard hooks: `.claude/hooks/judospec/guards/*.py` - Validate tool usage
  - Context injection: `.claude/hooks/judospec/context/inject-change-context.py` - Add workflow context
  - Lifecycle hooks: `.claude/hooks/judospec/lifecycle/*.py` - Phase transitions

**Outgoing:**
- Python hooks trigger workflow transitions:
  - `archive-change.py` - Marks change as archived
  - `phase-complete.py` - Updates phase completion status
  - `register_change.py` - Registers change in state registry
  - `track_files.py` - Tracks file modifications during change

## Claude Code Integration Points

**Template Registry:**
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- Entries: 44+ template definitions with conditional generation
- Conditions: `conditionExpression: "#shouldGenerateAgentCli()"` - Controls CLI vs. UI-only output

**Generated Claude Artifacts:**
- **Agents**: 8 domain-specific agents for backend, frontend, E2E testing, etc.
  - Location: `.claude/agents/*.md.hbs`
  - Generated variants: CLI-only (model-designer, researchers) and UI/CLI (developers, testers)

- **Commands**: Workflow commands for documentation, feature implementation, and OpenSpec
  - Location: `.claude/commands/*.md.hbs`
  - Generated variants: `judo-help.md`, `judo-model-documentation.md`, `judo-implement-feature.md`, judospec commands

- **Skills**: 15+ skill definitions for documentation, CLI tools, and domain knowledge
  - Location: `.claude/skills/*/*.md.hbs`
  - Variants: `judo-model-cli` (read-write), `judo-model-cli-readonly` (read-only), domain docs

- **Hooks**: Python scripts for workflow control (6 categories, 11+ hooks)
  - Guard hooks: `*.py` - Validate tool access per agent
  - Context hooks: Inject change metadata
  - Decision hooks: Format agent recommendations
  - Lifecycle hooks: Archive and phase completion
  - Mermaid hooks: Inject/strip diagram markup
  - Registry hooks: Track state changes

- **Scripts**: Utility scripts for state management
  - `add-spec.py` - Register new specifications
  - `judospec_registry.py` - State registry management
  - `get_tasks.py` - Extract task list from change proposals

- **Rules**: XML delegation rules for custom Claude processing
  - Location: `.claude/rules/xml-rule.md.hbs`
  - Purpose: Define XML entity handling

- **Settings**: Framework configuration
  - Location: `.claude/settings.json.hbs`
  - Controls: Agent tool restrictions, hook matchers, command bindings

---

*Integration audit: 2026-02-10*
