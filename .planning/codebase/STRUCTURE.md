# Codebase Structure

**Analysis Date:** 2026-02-10

## Directory Layout

```
judo-esm-fullstack-project-template/
├── .claude/                                           # Agent orchestration (template root)
│   ├── agents/                                        # Agent definitions (generated into projects)
│   ├── commands/                                      # Orchestrator commands
│   ├── hooks/                                         # Hook implementations (template)
│   ├── rules/                                         # XML and other rules
│   ├── scripts/                                       # Python scripts for registry/tasks
│   └── skills/                                        # OpenSpec skills
│
├── .planning/                                         # Planning artifacts
│   └── codebase/                                      # This directory: ARCHITECTURE.md, STRUCTURE.md, etc.
│
├── .obsidian/                                         # Obsidian vault config
├── .zed/                                              # Zed editor config
│
├── en/                                                # Documentation (English)
│
├── judo-esm-fullstack-project-template-common/       # Shared helper classes (Maven module)
│   ├── src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/
│   │   ├── EsmProjectHelper.java                      # String transformations (pathName, filePathName, etc.)
│   │   └── StoredVariableHelper.java                  # Template variable management
│   └── pom.xml                                        # Maven build config
│
├── judo-esm-fullstack-project-template-root/         # Template definitions (Maven module)
│   ├── src/main/resources/
│   │   ├── .claude/                                   # Agent/command templates (Handlebars)
│   │   │   ├── agents/*.md.hbs                        # 10 agent definitions (backend-dev, model-researcher, etc.)
│   │   │   ├── commands/                              # Command templates
│   │   │   │   └── opsx/                              # JUDOSPEC orchestrator commands
│   │   │   ├── hooks/                                 # Hook Python scripts (Handlebars)
│   │   │   │   ├── judospec/                          # JudoSpec hooks (guards, decisions, registry)
│   │   │   │   │   ├── guards/                        # Tool access guards (model-researcher-guard.py, etc.)
│   │   │   │   │   ├── decisions/                     # Agent decision gates
│   │   │   │   │   └── registry/                      # File tracking, mermaid injection
│   │   │   │   └── mermaid/                           # Diagram injection hooks
│   │   │   ├── rules/*.md.hbs                         # Rule definitions (xml-rule.md, etc.)
│   │   │   ├── scripts/*.py.hbs                       # Helper scripts (get_tasks.py, registry.py, add-spec.py)
│   │   │   └── skills/                                # Skill definitions
│   │   │       ├── judo-model-cli/                    # Read-write model CLI skill
│   │   │       ├── judo-model-cli-readonly/           # Read-only model CLI skill
│   │   │       └── openspec-*/                        # OpenSpec management skills (apply, verify, sync, archive)
│   │   │
│   │   ├── agent-docs/                                # AI documentation templates (Handlebars)
│   │   │   ├── backend/                               # Backend development guides
│   │   │   │   ├── architectural-patterns.md.hbs
│   │   │   │   ├── authentication-guide.md.hbs
│   │   │   │   ├── custom-operations.md.hbs
│   │   │   │   ├── data-access-guide.md.hbs
│   │   │   │   ├── error-handling-guide.md.hbs
│   │   │   │   ├── interceptors.md.hbs
│   │   │   │   ├── internationalization-guide.md.hbs
│   │   │   │   ├── type-system-guide.md.hbs
│   │   │   │   └── *.md.hbs (15 guides total)
│   │   │   ├── frontend/                              # Frontend development guides
│   │   │   │   ├── esm-to-ui-mappings/                # ESM→UI mapping guides
│   │   │   │   ├── hooks/                             # React hooks documentation
│   │   │   │   └── *.md.hbs
│   │   │   ├── deployment/                            # Deployment guides
│   │   │   │   ├── application-config.md.hbs
│   │   │   │   ├── build-process.md.hbs
│   │   │   │   ├── local-development.md.hbs
│   │   │   │   ├── production.md.hbs
│   │   │   │   ├── schema-evolution.md.hbs
│   │   │   │   └── tooling-guide.md.hbs
│   │   │   ├── domain/                                # Model-derived documentation
│   │   │   ├── integration-testing/                   # Integration test guides
│   │   │   ├── e2e-testing/                           # E2E test guides
│   │   │   └── model/                                 # Model development guides
│   │   │       ├── esm_metamodel/
│   │   │       └── model-development.md.hbs
│   │   │
│   │   ├── generator-overrides/                       # Override mechanism files
│   │   │   └── .gitignore
│   │   │
│   │   ├── judospec/                                  # JudoSpec infrastructure (generated into projects)
│   │   │   └── .logs/                                 # Hook log directory
│   │   │
│   │   ├── mvn/                                       # Maven configuration templates
│   │   │   └── jvm.config
│   │   │
│   │   ├── openspec/                                  # OpenSpec templates (spec tracking)
│   │   │   └── AGENTS.md.hbs, project.md.hbs, etc.
│   │   │
│   │   ├── scripts/                                   # Standalone scripts (not Handlebars)
│   │   │   └── *.py, *.sh
│   │   │
│   │   ├── *.hbs                                      # Root templates
│   │   │   ├── pom.xml.hbs                            # Main project POM
│   │   │   ├── pom.xml.*.fragment.hbs                 # POM fragments (modules, plugins, etc.)
│   │   │   ├── AGENTS.md.hbs                          # AI guide for generated projects
│   │   │   ├── CLAUDE.md.hbs                          # Quick ref (points to AGENTS.md)
│   │   │   ├── README.adoc.hbs                        # Generated project README
│   │   │   ├── judo.sh.hbs                            # Build/run helper script
│   │   │   ├── judo.properties.hbs                    # Project properties
│   │   │   ├── judo-karaf.env.hbs                     # Karaf environment
│   │   │   ├── generator-parameter.properties.hbs     # Generator config
│   │   │   ├── logback-test.xml.hbs                   # Test logging config
│   │   │   └── .gitignore, .sdkmanrc, etc. (copy:true)
│   │   │
│   │   └── fullstack-project.yaml                     # Template registry
│   │       (88+ template definitions with pathExpression, conditionExpression)
│   │
│   └── pom.xml                                        # Root module POM
│
├── judo-esm-fullstack-project-template-application/  # Application template module (Maven)
│   └── pom.xml
│
├── judo-esm-fullstack-project-template-test/         # Test infrastructure (Maven)
│   └── pom.xml
│
├── openspec/                                          # Specification-driven workflow tracking
│   ├── specs/                                         # Finalized specifications
│   │   ├── agent-decision-hooks/spec.md
│   │   ├── agent-documentation/spec.md
│   │   ├── agent-logging-hooks/spec.md
│   │   ├── agents-md-command-reference/spec.md
│   │   ├── backend-researcher-agent/spec.md
│   │   ├── file-tracker-hook/spec.md
│   │   ├── frontend-researcher-agent/spec.md
│   │   ├── frontmatter-conventions/spec.md
│   │   ├── mermaid-*.../spec.md
│   │   ├── model-researcher-agent/spec.md
│   │   ├── orchestrator-task-protocol/spec.md
│   │   ├── phase-context-tracker/spec.md
│   │   ├── phase-state-generator/spec.md
│   │   ├── registry-indexer-hook/spec.md
│   │   ├── research-artifact-format/spec.md
│   │   ├── research-command/spec.md
│   │   ├── researcher-guard-hooks/spec.md
│   │   ├── research-summarizer-agent/spec.md
│   │   ├── session-registry/spec.md
│   │   ├── session-resume-command/spec.md
│   │   ├── skill-diagram-generator/spec.md
│   │   ├── task-fetcher-script/spec.md
│   │   ├── workflow-settings-config/spec.md
│   │   ├── xml-delegation-rule/spec.md
│   │   └── ... (30+ specs)
│   │
│   ├── changes/                                       # Active and archived changes
│   │   ├── model-designer-guard-hook/
│   │   │   ├── proposal.md                            # Change proposal
│   │   │   ├── design.md                              # Design details
│   │   │   ├── tasks.md                               # Implementation tasks
│   │   │   └── specs/                                 # Delta specs for this change
│   │   │       ├── model-researcher-agent.md
│   │   │       ├── researcher-guard-hooks.md
│   │   │       └── ... (capabilities affected)
│   │   │
│   │   ├── remove-judo-deployment/
│   │   ├── settings-json-consumption/
│   │   ├── ... (other changes)
│   │   │
│   │   └── archive/                                   # Completed changes (historical)
│   │
│   └── state.md                                       # Implementation status tracking (CRITICAL)
│       (Agent tiers, tool permissions, spec status, architectural principles)
│
├── .github/
│   ├── workflows/                                     # GitHub Actions CI/CD
│   ├── CIFLOW.adoc                                    # CI/CD documentation
│   └── ...
│
├── pom.xml                                            # Root multi-module POM
├── README.adoc                                        # User-facing documentation
├── AGENTS.md                                          # AI assistant guide (618 lines, comprehensive)
├── CLAUDE.md                                          # Quick reference to AGENTS.md
├── CONTRIBUTING.adoc                                  # Contribution guidelines
├── LICENSE.txt                                        # Eclipse Public License 2.0
└── .mvn/wrapper/                                      # Maven wrapper
```

## Directory Purposes

**judo-esm-fullstack-project-template-common:**
- Purpose: Shared helper classes compiled to OSGi bundle
- Contains: EsmProjectHelper (static transformation methods), StoredVariableHelper
- Key files: `EsmProjectHelper.java` (methods: plainName, pathName, filePathName, packageName, lowerCase, upperCase)
- Built as: OSGi bundle
- Consumed by: Handlebars templates during code generation

**judo-esm-fullstack-project-template-root:**
- Purpose: Master template collection; defines all code generation outputs
- Contains: 88+ Handlebars templates, fullstack-project.yaml registry, agent/command/skill definitions
- Structure: Organized by purpose (pom templates, agent docs, .claude infrastructure, openspec)
- Key file: `fullstack-project.yaml` — registry of all templates with pathExpression (when to generate), templateName, conditionExpression (guards like #shouldGenerateAgentCli())
- Output: All templates rendered → consumer project structure

**.claude/ directories (template):**
- Purpose: Defines agent orchestration for generated projects
- Contents:
  - `agents/*.md.hbs` → Rendered to generated project's `.claude/agents/` (10 agents with tiered permissions)
  - `commands/opsx/*.md` → JUDOSPEC orchestrator commands
  - `hooks/judospec/*.py.hbs` → Guard, decision, registry hooks (Handlebars-templated Python)
  - `scripts/*.py.hbs` → Registry/task helper scripts
  - `skills/*/*.md` → Skill definitions (OpenSpec management)

**agent-docs/ directory:**
- Purpose: AI assistant documentation templates for generated projects
- Contains: Comprehensive guides (88+ documents) covering:
  - Backend development (Java, custom operations, interceptors, DAO patterns, error handling, auth, i18n, type system)
  - Frontend development (React, hooks, Material-UI, theming, ESM→UI mappings)
  - Deployment (build process, Docker, Karaf, schema evolution, local dev, production)
  - Model development (ESM editor guide, metamodel)
  - Testing (integration, E2E)
  - Domain documentation (generated from model)

**openspec/ directory (project root):**
- Purpose: Specification-driven workflow tracking (NOT generated; part of template source)
- `specs/` → Finalized specs (30+ covering agents, hooks, commands, protocol definitions)
- `changes/` → Active proposals and delta specs (in `{id}/specs/`, one delta per capability affected)
- `changes/archive/` → Completed changes (historical reference)
- `state.md` → Master document tracking agent tiers, tool permissions, implementation status (CRITICAL for understanding architecture)

**.planning/codebase/ directory:**
- Purpose: Codebase analysis documents (this repository)
- Contains: ARCHITECTURE.md, STRUCTURE.md, CONVENTIONS.md, TESTING.md, CONCERNS.md
- Usage: Loaded by `/gsd:plan-phase` to inform implementation planning; referenced by `/gsd:execute-phase` for code generation guidance

## Key File Locations

**Entry Points:**

- `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/EsmProjectHelper.java` — Template helper methods (static, @TemplateHelper)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` — Template registry (defines all 88+ outputs)
- `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs` — Master POM template
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-*.md.hbs` — Agent definitions (10 files)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/opsx/*.md` — Orchestrator commands

**Configuration:**

- `pom.xml` (root) — Multi-module Maven configuration, dependency versions, CI-friendly versioning
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/settings.json.hbs` — Permissions, workflow settings (generated)
- `judo-esm-fullstack-project-template-root/src/main/resources/judo.properties.hbs` — Project runtime properties template
- `openspec/state.md` — Agent permissions, implementation status (master reference)

**Core Logic:**

- `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java` — String transformations
  - `plainName()`: lowercase with underscores
  - `pathName()`: FQN to path-safe name (:: → __)
  - `filePathName()`: FQN to file system path (:: → /)
  - `packageName()`: Extract package from namespace
  - `lowerCase()`, `upperCase()`: Case conversions

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/*.py` — Tool access control
  - `model-researcher-guard.py`: Whitelist Bash commands, restrict Write to research/model.md
  - `backend-researcher-guard.py`: Similar for backend research
  - `frontend-researcher-guard.py`: Similar for frontend research

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/*.py` — Agent lifecycle gates
  - `format-agent-decision.py`: Evaluate agent completion, prevent unintended task chains

- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py` — File tracking
  - Records all Write/Edit operations to `.planning/phases/*/files.json`

**Testing:**

- `judo-esm-fullstack-project-template-test/` — Test infrastructure (Maven module)
- Tests validate template generation (not shown in detail; likely surefire tests)

## Naming Conventions

**Files:**

- `.hbs` — Handlebars templates (rendered during generation)
- `.yaml` → Configuration files (fullstack-project.yaml registry)
- `.md` → Documentation/agent definitions (rendered from `.md.hbs`)
- `.py` → Python scripts (hooks, guards, registry) — rendered from `.py.hbs` during generation
- `.java` → Java helper classes (EsmProjectHelper)
- `pom.xml` → Maven build configuration

**Directories:**

- `.claude/` → Agent orchestration (special directory, recognized by Claude Code)
- `src/main/resources/` → Maven template resources (packaged into JAR)
- `src/main/java/` → Java source code
- `agent-docs/` → AI documentation templates
- `openspec/specs/` → Specification definitions
- `openspec/changes/` → Active change proposals
- `openspec/changes/archive/` → Historical changes
- `.planning/codebase/` → Codebase analysis documents

**Variables (Template Parameters):**

- Passed to generator: `groupId`, `artifactId`, `version`, `modelGroupId`, `modelVersion`, `judoTatamiVersion`
- Used in templates: `{{ version }}`, `{{ groupId }}`, `{{ model.name }}` (lowercase camelCase)
- Helper transformations: `{{ plainName "Com::Example" }}` (function call syntax in Handlebars)

## Where to Add New Code

**New Template:**
1. Create `.hbs` file in `judo-esm-fullstack-project-template-root/src/main/resources/{subdirectory}/`
   - Example: `agent-docs/backend/custom-logging-guide.md.hbs`
2. Register in `fullstack-project.yaml`:
   ```yaml
   - name: custom-logging-guide
     pathExpression: "'agent-docs/backend/custom-logging-guide.md'"
     templateName: agent-docs/backend/custom-logging-guide.md.hbs
     actorTypeBased: false
   ```
3. Build: `mvn clean install`
4. Test in consumer project

**New Agent:**
1. Create `.md.hbs` in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/`
   - Example: `judo-new-role.md.hbs`
2. Define YAML frontmatter with tools, model, skills, hooks, disallowedTools, permissionMode
3. Register in fullstack-project.yaml (similar to template registration above)
4. If guard hook needed, create `.py.hbs` in `hooks/judospec/guards/`
5. Build and test

**New Hook (Guard/Decision/Registry):**
1. Create `.py.hbs` in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/{guards|decisions|registry}/`
   - Example: `new-validator-hook.py.hbs`
2. Implement Python script that:
   - Reads JSON from stdin (hook invocation context)
   - Exits 0 (allow) or 1 (deny) for guard hooks
   - Returns `{ "continue": true/false }` for decision hooks
   - Appends to files for registry hooks
3. Register in agent frontmatter or skill frontmatter:
   ```yaml
   hooks:
     PreToolUse:
       - matcher: "Bash"
         hooks:
           - type: command
             command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/new-validator-hook.py"
   ```
4. Build and test

**New Skill:**
1. Create directory: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/skills/{skill-name}/`
2. Create `SKILL.md.hbs` with YAML frontmatter (name, description, commands, icons, etc.)
3. Create Python implementation(s) or reference existing helpers
4. Register in fullstack-project.yaml as a template
5. Reference in agent skills list: `skills: judo-model-cli-readonly, my-new-skill`

**New Specification:**
1. Create directory: `openspec/specs/{capability-name}/`
2. Create `spec.md` with:
   - Overview and design decisions
   - Data structures and interfaces
   - Implementation guidelines
   - Acceptance criteria
3. If proposing change:
   - Create `openspec/changes/{JNG-XXXX_description}/`
   - Create `proposal.md`, `design.md`, `tasks.md`
   - Create delta specs in `specs/{capability-name}.md` for each affected spec
4. Track status in `openspec/state.md`

**Utilities/Helpers:**
1. New Java helper methods → `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/EsmProjectHelper.java`
   - Must be `public static`
   - Annotate with `@TemplateHelper`
   - Use in templates via `{{ methodName arg }}`
2. New Python scripts → `judo-esm-fullstack-project-template-root/src/main/resources/scripts/` (or hooks subdirectories)
   - Auto-rendered with Handlebars (`.py.hbs`)

## Special Directories

**generator-overrides/:**
- Purpose: Override mechanism for customizations
- Generated: No
- Committed: Yes
- Used by: Consumer projects to inject custom generator logic

**judospec/:
- Purpose: JudoSpec infrastructure for spec-driven workflow
- Generated: Partially (settings.json generated, logs created at runtime)
- Committed: No (`.logs/` in .gitignore)
- Path: Becomes `.claude/judospec/` in generated projects

**mvn/:**
- Purpose: Maven wrapper configuration templates
- Contains: `jvm.config` template
- Generated: Yes, becomes `.mvn/jvm.config` in project
- Purpose: JVM options for Maven builds

**target/:
- Purpose: Maven build output
- Generated: Yes (via `mvn clean install`)
- Committed: No (.gitignore)
- Contains: Compiled modules, packaged JARs/bundles

---

*Structure analysis: 2026-02-10*
