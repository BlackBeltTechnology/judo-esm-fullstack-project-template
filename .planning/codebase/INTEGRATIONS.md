# External Integrations

**Analysis Date:** 2026-02-13

## APIs & External Services

**Claude Code Agent SDK:**
- Platform: Anthropic Claude Code (claude.ai/code)
- Integration: Agent definitions (`.claude/agents/*.md`), commands (`.claude/commands/**/*.md`)
- Hook system: PreToolUse, PostToolUse, SubagentStop, SessionStart hooks
- Agent frontmatter: YAML frontmatter with `matcher:` (regex), `tools:`, `hooks:`, `model:`, `skills:` fields
- Settings: `.claude/settings.json` (permissions, output style, status line command)

**GSD (Get Shit Done) Workflow:**
- Type: Internal workflow system (bundled in `.claude/get-shit-done/`)
- Version: 1.18.0
- Components: Node.js CLI tools, orchestrator agents, planning/execution lifecycle
- File manifest: `.claude/gsd-file-manifest.json` tracks GSD infrastructure files
- Integration: Commands invoke `gsd-tools.js` for state management, phase operations, commits

**JUDO Generator Commons:**
- Type: Code generation framework
- Version: 1.0.0.20251205_002803_8f2ad582_develop
- Purpose: Template helper framework, provides `@TemplateHelper` annotation and base classes
- Artifact: `hu.blackbelt.judo.generator:judo-generator-commons`

**JUDO Meta ESM:**
- Type: JUDO metamodel library
- Version: 1.2.0.20260202_144251_87ad4b26_develop
- Purpose: Entity Service Model (ESM) metamodel classes used by template helpers
- Artifact: `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model`

**JUDO Tatami:**
- Type: JUDO runtime platform
- Version: 1.1.0.20260203_104819_8c879552_develop
- Purpose: Runtime infrastructure for generated applications
- Artifact: `hu.blackbelt.judo:judo-tatami` (referenced in generated project dependencies)

## Data Storage

**Databases:**
- Template itself: None (template generator)
- Generated projects: PostgreSQL (default), HSQLDB (dev mode)
  - Connection: Configured in generated `judo.properties`, `docker-compose.yml`
  - Client: Generated with JUDO SDK

**File Storage:**
- Template source: Git repository
- Generated templates: Maven target directories (`target/classes/`)
- Consumer projects: Generated to filesystem via Maven archetype or direct generation

**Caching:**
- Maven local repository: `~/.m2/repository/`
- Template artifacts cached after `mvn install`
- No runtime caching in template generator

## Authentication & Identity

**Auth Provider:**
- Template itself: None (no runtime authentication)
- Generated projects: JUDO Actor-based authentication system
  - Implementation: Generated interceptors (`LogAuthenticationInterceptor.java.default.hbs`)
  - Actor types: Defined in ESM model, generate separate frontend/backend modules per actor

**Claude Code Permissions:**
- Location: `.claude/settings.json` → `permissions.allow[]`
- Allowed commands:
  - `Bash(openspec list:*)` - JUDOSPEC CLI operations
  - `Bash(openspec init:*)`, `Bash(openspec show:*)`, `Bash(openspec archive:*)`
  - `Bash(java -jar:*)` - JUDO CLI jar execution
  - `Bash(mvn clean install:*)` - Maven builds
  - `Bash(git ls-tree:*)` - Git file listing
  - `Bash(./judo.sh:*)` - JUDO project scripts
  - `WebSearch` - Claude web search
  - `mcp__gemini-cli__ask-gemini` - Gemini MCP integration
  - `mcp__acp__Bash`, `mcp__acp__Edit` - Agent Communication Protocol tools

**Supervision Levels (Guard Hooks):**
- Level 0: Auto (no gating)
- Level 2: Gate mutating tools (`Write`, `Edit`, `Bash`)
- Level 3: Gate ALL tool calls (debug mode)
- Configured in: `.claude/settings.json` → `workflow.supervision_level`

## Monitoring & Observability

**Error Tracking:**
- Template build: Maven Surefire test reports (`target/surefire-reports/`)
- Hook execution: Stderr from Python hooks shown in Claude Code UI
- GSD workflow: Decision tracking in `SUMMARY.md`, blocker tracking in `STATE.md`

**Logs:**
- Maven build: Console output, `build.log` (not committed)
- Logback test config: `logback-test.xml` (root level)
- Generated projects: Logback configuration in generated application templates

**Code Quality:**
- JaCoCo code coverage: 0.8.12
- SonarQube plugin: 3.9.1.2184 (optional)
- Coverage reports: `target/site/jacoco/`

## CI/CD & Deployment

**Hosting:**
- Source repository: GitHub (`BlackBeltTechnology/judo-esm-fullstack-project-template`)
- Artifact repositories:
  - JUDO NG Nexus: `https://nexus.judo.technology/repository/maven-judong-snapshots/`
  - Maven Central: `https://oss.sonatype.org/` (releases)
  - Local dummy: `file:///tmp/...` (testing)

**CI Pipeline:**
- GitHub Actions workflow location: `.github/workflows/` (detected from `.github/` directory presence)
- Maven profiles:
  - `release-judong` - Deploy to JUDO Nexus
  - `release-central` - Deploy to Maven Central with Nexus Staging plugin
  - `release-dummy` - Local file deployment for testing
  - `sign-artifacts` - GPG signing with sign-maven-plugin 1.1.0

**Deployment Artifacts:**
- Maven bundle: OSGi bundle with maven-bundle-plugin
- Template JAR: Contains `.hbs` files and `fullstack-project.yaml` registry
- Helper classes JAR: Java helper classes with `@TemplateHelper` annotations

## Environment Configuration

**Template Generation:**
- `generator-parameter.properties` - Consumer project configuration (name, package, version, features)
- `enableAgentCli` - Boolean flag controlling JUDOSPEC workflow generation
- `model` - ESM model reference for template rendering

**Consumer Project Environment:**
- `.env` files - Not generated (user-provided)
- `judo.properties.hbs` - Generated JUDO configuration template
- `judo-karaf.env.hbs` - Generated Karaf environment template
- `compose-dev.properties`, `compose-full.properties` - Docker Compose environment templates

**Secrets location:**
- Template source: None (no secrets)
- Generated projects: `.env` files (added to `.gitignore`)
- Maven credentials: `~/.m2/settings.xml`

## Webhooks & Callbacks

**Incoming:**
- None (template generator has no runtime webhooks)

**Outgoing:**
- None

## Claude Code Hook System

**Hook Categories:**

**1. Guards (PreToolUse - Fail-Closed):**
- `model-designer-guard.py.hbs` - Protects `.model` files from direct manipulation
- `model-researcher-guard.py.hbs` - Enforces CLI-only model queries
- `backend-researcher-guard.py.hbs` - Backend-specific protections
- `frontend-researcher-guard.py.hbs` - Frontend-specific protections
- `proposal-writer-guard.py.hbs` - Proposal phase gating
- `verifier-guard.py.hbs` - Verification phase gating
- `backpropagator-guard.py.hbs` - Backpropagation phase gating
- `git-manager-guard.py.hbs` - Git operation safety checks

**2. Validators (PostToolUse - Fail-Closed):**
- `researcher-validator.py.hbs` - Validates researcher output format
- `summarizer-validator.py.hbs` - Validates research summary structure
- `proposal-writer-validator.py.hbs` - Validates proposal.md format
- `verifier-validator.py.hbs` - Validates verification report format
- `backpropagator-validator.py.hbs` - Validates backpropagation results

**3. Context Injection (PreToolUse on Task):**
- `inject-change-context.py.hbs` - Auto-injects change context files into subagent prompts
  - Reads `judospec/state.md` for active change ID
  - Falls back to scanning `judospec/changes/*/meta.json` for most recent change
  - Injects: `description.md`, `research.md`, `proposal.md`, `tasks.md`, spec files
  - Prevents double-injection with marker

**4. Lifecycle Hooks:**
- `archive-change.py.hbs` - Archives completed changes (PostToolUse)
- `phase-complete.py.hbs` - Marks phases complete, updates state (PostToolUse)

**5. Mermaid Diagram Hooks:**
- `inject.py.hbs` (PreToolUse on Bash) - Injects Mermaid diagram into model CLI responses
- `strip.py.hbs` (PostToolUse on Bash) - Strips internal markers from responses
- `whole-model.py.hbs` (SubagentStop) - Generates full model diagram on agent completion

**6. Decision Formatters:**
- `format-agent-decision.py.hbs` (SubagentStop) - Formats agent decisions with structured fields
  - Fields: `agent`, `status`, `artifacts`, `reason`, `task_id`, `files_modified`, `affected_models`

**7. Registry Hooks:**
- `register_change.py.hbs` - Registers new changes in registry
- `track_files.py.hbs` - Tracks file modifications across change lifecycle

**Hook Matcher Patterns:**
- Agent frontmatter uses regex: `matcher: "Read|Write"` fires for both Read and Write tools
- Just `Write` misses Bash calls entirely
- Common patterns: `"Read|Write|Edit|Grep|Bash"`, `"Bash"`, `"Task"`

**Hook Execution Flow:**
1. Claude Code detects tool call matching `matcher:` regex
2. Executes hook command with JSON input on stdin
3. Hook processes input, exits 0 (allow) or 1 (block)
4. PreToolUse hooks can return `updatedInput` JSON to modify tool parameters
5. PostToolUse hooks receive tool output for validation
6. SubagentStop hooks format final agent output

## Agent Infrastructure

**Agent Types:**

**Development Agents (Always Generated):**
- `judo-backend-developer.md.hbs` - Backend code development
- `judo-frontend-developer.md.hbs` - Frontend code development
- `judo-deployment.md.hbs` - Deployment and configuration
- `judo-e2e-testing.md.hbs` - End-to-end testing
- `judo-integration-testing.md.hbs` - Integration testing

**JUDOSPEC Workflow Agents (Conditional - `enableAgentCli=true`):**
- Research phase:
  - `judo-model-researcher.md.hbs` - Model/metamodel research
  - `judo-backend-researcher.md.hbs` - Backend implementation research
  - `judo-frontend-researcher.md.hbs` - Frontend implementation research
  - `judo-research-summarizer.md.hbs` - Aggregate research findings
- Pipeline phase:
  - `judo-proposal-writer.md.hbs` - Write change proposals
  - `judo-verifier.md.hbs` - Verify implementation correctness
  - `judo-change-backpropagator.md.hbs` - Backpropagate changes to specs
  - `judo-git-manager.md.hbs` - Git operations and branch management
- Model design:
  - `judo-model-designer.md.hbs` - Execute model CLI commands

**GSD Agents (Template Source Only):**
- `gsd-codebase-mapper.md` - Codebase exploration and documentation
- `gsd-executor.md` - Plan execution with atomic commits
- `gsd-debugger.md` - Debugging and error resolution
- `gsd-plan-checker.md` - Plan verification
- `gsd-integration-checker.md` - Integration verification
- `gsd-phase-researcher.md` - Phase research
- `gsd-project-researcher.md` - Project-wide research
- `gsd-planner.md` - Phase plan creation
- `gsd-research-synthesizer.md` - Research synthesis
- `gsd-verifier.md` - Verification
- `gsd-roadmapper.md` - Roadmap management

**Agent Frontmatter Structure:**
```yaml
---
name: agent-name
description: Agent purpose
tools: Read, Write, Edit, Bash, Grep, Glob, Task
model: sonnet|haiku|opus
permissionMode: default|experimental
skills: skill-name
hooks:
  PreToolUse:
    - matcher: "Read|Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
  PostToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/decisions/format-agent-decision.py"
---
```

**Agent Spawning:**
- Commands use `Task` tool to spawn agents
- Orchestrator agents spawn specialized agents for parallel execution
- Context passed via prompt, auto-injected via `inject-change-context.py` hook

**Model Tier Resolution:**
- Script: `.claude/scripts/resolve_tier.py.hbs`
- Profiles: `.planning/profiles.json` (consumer project)
- Tiers: `research`, `planning`, `execution`, `verification`, `debug`
- Models: `sonnet`, `haiku`, `opus` mapped to tiers

## Skills System

**Skill Types:**

**CLI Skills (Conditional - `enableAgentCli=true`):**
- `judo-model-cli` - Full model CLI (queries + mutations)
- `judo-model-cli-readonly` - Read-only model CLI (queries only)
- Components: `querying.md`, `mutations.md`, `tracing.md`, `transform.md`

**Documentation Skills (Conditional - `enableAgentCli=true`):**
- `judo-backend-docs` - Backend implementation docs
- `judo-deployment-docs` - Deployment guides
- `judo-domain-docs` - Domain model documentation
- `judo-e2e-testing-docs` - E2E testing patterns
- `judo-frontend-docs` - Frontend development guides
- `judo-integration-testing-docs` - Integration testing patterns
- `judo-model-docs` - Model development and metamodel reference

**Utility Skills (Conditional - `enableAgentCli=true`):**
- `judo-agent-documenter` - Agent documentation generation

**Skill Structure:**
```
.claude/skills/<skill-name>/
├── SKILL.md           # Main skill definition
├── querying.md        # Component (optional)
├── mutations.md       # Component (optional)
└── ...
```

**Skill Usage:**
- Agent frontmatter: `skills: skill-name` (single) or `skills: [skill-1, skill-2]` (multiple)
- Skills provide reusable knowledge snippets injected into agent context
- Skills can reference other files with `@./path/to/file.md` pattern

## Template-to-Consumer Integration

**Generation Flow:**
1. Consumer runs: `mvn archetype:generate -DarchetypeGroupId=hu.blackbelt.judo.template -DarchetypeArtifactId=judo-esm-fullstack-project-template`
2. Maven unpacks template JAR from `.m2/repository/`
3. Handlebars engine renders `.hbs` files with parameters from `generator-parameter.properties`
4. SpEL evaluates `conditionExpression` to determine which templates to generate
5. Output written to consumer project directory structure

**Template Variables:**
- `{{ model.name }}` - Model name from ESM
- `{{ projectGroupId }}` - Maven groupId
- `{{ projectArtifactId }}` - Maven artifactId
- `{{ projectVersion }}` - Version string
- `{{ enableAgentCli }}` - Boolean for JUDOSPEC workflow generation
- Helper functions: `{{plainName x}}`, `{{pathName x}}`, `{{filePathName x}}`

**Consumer Project Structure:**
```
consumer-project/
├── pom.xml                         # Generated from pom.xml.hbs
├── README.adoc                     # Generated from README.adoc.hbs
├── AGENTS.md                       # Generated from AGENTS.md.hbs
├── CLAUDE.md                       # Generated from CLAUDE.md.hbs
├── .claude/                        # Conditionally generated
│   ├── settings.json               # Claude configuration
│   ├── agents/*.md                 # Agent definitions
│   ├── commands/**/*.md            # Command definitions
│   ├── skills/**/SKILL.md          # Skill definitions
│   ├── hooks/**/*.py               # Python hooks
│   └── scripts/*.py                # Utility scripts
├── agent-docs/                     # Always generated
│   ├── model/                      # Model documentation templates
│   ├── backend/                    # Backend documentation templates
│   ├── frontend/                   # Frontend documentation templates
│   ├── deployment/                 # Deployment documentation templates
│   └── e2e-testing/                # E2E testing documentation templates
├── application/                    # Generated application code
│   ├── pom.xml
│   ├── sdk/                        # Generated SDK
│   ├── docker/                     # Docker configurations
│   ├── e2e/                        # E2E test modules per actor
│   └── interceptors/               # Custom interceptors
└── openspec/                       # Conditionally generated (enableAgentCli=true)
    ├── AGENTS.md                   # OpenSpec workflow guide
    ├── project.md                  # Project context
    └── state.md                    # Workflow state tracking
```

**Feature Flags:**
- `enableAgentCli` - Primary feature flag controlling JUDOSPEC/OpenSpec workflow generation
- Condition function: `#shouldGenerateAgentCli()` in SpEL
- Affects: 200+ templates (agents, hooks, commands, scripts, skills)

## Version Control Integration

**Git Operations:**
- GSD workflow: `gsd-tools.js commit` commits `.planning/` docs
- Git manager agent: Handles branch operations, PR creation via `gh` CLI
- Hook tracking: `track_files.py` monitors file changes across change lifecycle

**Ignored Patterns (`.gitignore`):**
- Maven: `**/target/`, `**/.flattened-pom.xml`
- IDEs: `**/.idea/`, `**/*.iml`, `**/.settings/`
- Build artifacts: `**/gen/`, `.output`, `build.log`
- Runtime: `**/.runtime`, `**/data/localmodel`, `**/stamp.dat`
- OpenSpec: `openspec/changes/archive/`
- Planning: `.planning/`
- Credentials: `**/.credentials`

**Repository Structure:**
- Monorepo with 4 Maven modules
- Branch strategy: Feature branches, develop branch (main), release tags
- Issue tracking: GitHub Issues

---

*Integration audit: 2026-02-13*
