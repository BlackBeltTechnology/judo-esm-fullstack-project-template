# Codebase Structure

**Analysis Date:** 2026-02-24

## Directory Layout

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/    # Template helper classes
│   └── src/main/java/...archetype/
│       ├── EsmProjectHelper.java                  # Name transformation utilities
│       └── StoredVariableHelper.java              # Variable storage for templates
├── judo-esm-fullstack-project-template-root/      # Template files (167+ .hbs files)
│   └── src/main/resources/
│       ├── fullstack-project.yaml                 # Template registry (1336 entries)
│       ├── *.hbs                                  # Root templates (pom.xml, README, judo.sh)
│       ├── .claude/                               # Claude Code integration templates
│       │   ├── agents/                            # 15 agent templates
│       │   ├── commands/                          # 9 command templates
│       │   ├── hooks/judospec/                    # Python hook templates
│       │   │   ├── guards/                        # PreToolUse guards
│       │   │   ├── validators/                    # PostToolUse validators
│       │   │   ├── registry/                      # State tracking hooks
│       │   │   ├── mermaid/                       # Diagram generation
│       │   │   ├── decisions/                     # Agent decision formatting
│       │   │   ├── context/                       # Context injection
│       │   │   └── lifecycle/                     # Workflow lifecycle hooks
│       │   ├── scripts/                           # 10 Python utility scripts
│       │   ├── skills/                            # 3 skill sets (CLI, documenter)
│       │   ├── templates/                         # Markdown templates for workflows
│       │   ├── docs/                              # Hook conventions documentation
│       │   └── rules/                             # Agent behavior rules
│       ├── agent-docs/                            # AI assistant documentation (88+ files)
│       │   ├── backend/                           # Backend development guides
│       │   ├── frontend/                          # Frontend development guides
│       │   ├── model/                             # ESM metamodel reference
│       │   ├── integration-testing/               # Integration test patterns
│       │   └── e2e-testing/                       # E2E test patterns
│       ├── openspec/                              # OpenSpec proposal system templates
│       ├── generator-overrides/                   # User customization hooks
│       ├── mvn/                                   # Maven wrapper config
│       └── scripts/                               # Utility scripts for generated projects
├── judo-esm-fullstack-project-template-application/ # Application-layer templates
├── judo-esm-fullstack-project-template-test/      # Test infrastructure
├── pom.xml                                        # Parent POM with dependency management
├── AGENTS.md                                      # AI assistant guide (this repo)
├── CLAUDE.md                                      # Claude Code pointer
├── README.adoc                                    # User documentation
├── CONTRIBUTING.adoc                              # Contribution guidelines
└── .claude/                                       # GSD workflow (THIS repo)
    ├── commands/gsd/                              # GSD commands (for template dev)
    ├── get-shit-done/                             # GSD framework
    └── skills/docwriter/                          # Documentation skills
```

## Directory Purposes

**judo-esm-fullstack-project-template-common/**
- Purpose: Template helper implementation (Java)
- Contains: `@TemplateHelper` annotated classes with `public static` methods
- Key files: `EsmProjectHelper.java`, `StoredVariableHelper.java`
- Build first: Required by root module

**judo-esm-fullstack-project-template-root/src/main/resources/**
- Purpose: All Handlebars templates and template registry
- Contains: `.hbs` files for every generated file, `fullstack-project.yaml` registry
- Key files: `fullstack-project.yaml` (1336 lines), 167 `.hbs` template files
- Output: Packaged into JAR, consumed by judo-esm-generator-maven-plugin

**judo-esm-fullstack-project-template-root/src/main/resources/.claude/**
- Purpose: Claude Code agent system templates (generated into consumer projects)
- Contains: Agent definitions, commands, Python hooks, scripts, skills, workflow templates
- Key files:
  - `settings.json.hbs` - Hook configuration and agent tiers
  - `agents/judo-model-designer.md.hbs` - ESM model mutation agent
  - `scripts/judospec_registry.py.hbs` - SQLite session state registry
  - `scripts/template_manager.py.hbs` - File lifecycle management
  - `hooks/judospec/guards/*.py.hbs` - PreToolUse security guards
- Conditional: Most files gated by `conditionExpression: "#shouldGenerateAgentCli()"`

**judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/**
- Purpose: Comprehensive AI assistant documentation for generated projects
- Contains: 88+ Markdown templates covering backend, frontend, model, testing
- Key files:
  - `model/esm_metamodel/*.md.hbs` - ESM metamodel reference docs
  - `frontend/esm-to-ui-mappings/*.md.hbs` - ESM to React UI mappings
  - `backend/*.md.hbs` - Java backend patterns
- Generated into: `agent-docs/` in consumer projects

**judo-esm-fullstack-project-template-test/**
- Purpose: Test execution for template generation
- Contains: Maven test infrastructure, test output in `target/test-classes/esm/root/`
- Key files: Test POM, test resources
- Run: `mvn clean test`

**.claude/ (THIS repository)**
- Purpose: GSD workflow for template development (NOT generated into consumer projects)
- Contains: GSD commands, agents, workflows for managing this template repository
- Key files: Commands in `commands/gsd/`, agents in `agents/`, workflows in `get-shit-done/workflows/`
- Distinction: Separate from `.claude/` templates that get generated

## Key File Locations

**Entry Points:**
- `pom.xml`: Root build configuration (multi-module reactor)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`: Template registry
- `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/EsmProjectHelper.java`: Helper class entry

**Configuration:**
- `pom.xml`: Maven properties (Java 21, JUDO platform versions)
- `fullstack-project.yaml`: Template definitions (path expressions, conditions, permissions)
- `.claude/settings.json.hbs` (template): Generated project Claude Code configuration

**Core Logic:**
- `EsmProjectHelper.java`: Name transformation logic (`plainName`, `pathName`, `filePathName`, `packageName`)
- `StoredVariableHelper.java`: Template variable storage and retrieval
- `.hbs` templates: File content generation logic

**Testing:**
- `judo-esm-fullstack-project-template-test/`: Test module
- `target/surefire-reports/`: Test execution reports
- `target/test-classes/esm/root/`: Generated test output

## Naming Conventions

**Files:**
- Templates: `*.hbs` extension (Handlebars templates)
- Helpers: `*Helper.java` (template utility classes)
- Registry: `fullstack-project.yaml` (YAML template manifest)
- Generated agent hooks: `*_guard.py.hbs`, `*_validator.py.hbs`, `*_processor.py.hbs`

**Directories:**
- Maven modules: `judo-esm-fullstack-project-template-{module}`
- Template categories: `agent-docs/`, `.claude/`, `openspec/`, `generator-overrides/`
- Hook categories: `guards/`, `validators/`, `registry/`, `mermaid/`, `decisions/`, `lifecycle/`

**Template Entries:**
- Pattern: Dot-separated path (e.g., `agent-docs/model/README.md`)
- Agent templates: `judo-{role}.md.hbs` (e.g., `judo-model-designer.md.hbs`)
- Hook scripts: `{purpose}_{type}.py.hbs` (e.g., `model_designer_guard.py.hbs`)

**Helper Methods:**
- Pattern: camelCase (e.g., `plainName`, `pathName`, `filePathName`)
- Accessibility: Must be `public static` to work in templates
- Usage in templates: `{{ helperName arg }}` (Handlebars syntax)

## Where to Add New Code

**New Template Helper Method:**
- Primary code: `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/EsmProjectHelper.java`
- Pattern: Add `public static ReturnType methodName(ArgType arg)` with `@TemplateHelper` on class
- Build: `cd judo-esm-fullstack-project-template-common && mvn clean install`
- Test: Use in `.hbs` template as `{{ methodName value }}`

**New Handlebars Template:**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/{category}/{name}.hbs`
- Registry: Add entry to `fullstack-project.yaml`:
  ```yaml
  - name: path/to/output.ext
    pathExpression: "'path/to/output.ext'"
    templateName: category/name.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"  # if conditional
  ```
- Build: `cd judo-esm-fullstack-project-template-root && mvn clean install`

**New Claude Code Agent (for generated projects):**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-{role}.md.hbs`
- Registry: Add to `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- Guards: Create `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/{role}_guard.py.hbs`
- Settings: Add tier to `.claude/settings.json.hbs` `agent_tiers` section

**New Hook Script (for generated projects):**
- Guard (PreToolUse): `.claude/hooks/judospec/guards/{purpose}_guard.py.hbs`
- Validator (PostToolUse): `.claude/hooks/judospec/validators/{purpose}_validator.py.hbs`
- Tracker (PostToolUse): `.claude/hooks/judospec/registry/{purpose}.py.hbs`
- Registry: Add to `fullstack-project.yaml`, reference in agent's `hooks:` frontmatter

**New Python Script (for generated projects):**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/{script_name}.py.hbs`
- Registry: Add to `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- Usage: Called from agent prompts via `python3 .claude/scripts/{script_name}.py`

**New Agent Documentation:**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/{category}/{topic}.md.hbs`
- Registry: Add to `fullstack-project.yaml`
- Index: Reference in `agent-docs/{category}/README.md.hbs` if applicable

**Utilities:**
- Shared helpers: `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
- Template partials: None currently used (consider for repeated Handlebars snippets)

## Special Directories

**target/**
- Purpose: Maven build output
- Generated: Yes (by Maven)
- Committed: No (in `.gitignore`)
- Contents: Compiled classes, packaged JARs, test outputs

**judo-esm-fullstack-project-template-test/target/test-classes/esm/root/**
- Purpose: Example generated project from tests
- Generated: Yes (during `mvn test`)
- Committed: No
- Contents: Full generated project structure (backend, frontend, agents, hooks)

**judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/__pycache__/**
- Purpose: Python bytecode cache
- Generated: Yes (by Python)
- Committed: No (in `.gitignore`)
- Contents: Compiled `.pyc` files

**.settings/, .mvn/**
- Purpose: IDE and Maven wrapper configuration
- Generated: Mixed (IDE generates, wrapper is checked in)
- Committed: Wrapper yes, IDE settings no
- Contents: Eclipse settings, Maven JVM config

**generator-overrides/**
- Purpose: Mechanism for users to override generated files in consumer projects
- Generated: No (template only)
- Committed: Yes (template structure)
- Contents: `.gitignore` placeholder

**.claude/ (in THIS repository)**
- Purpose: GSD workflow for template development
- Generated: No (manually created for this repo)
- Committed: Yes
- Contents: GSD commands, agents, workflows (NOT part of generated output)

## Template Conditional Patterns

**Agent CLI Gating:**
- Condition: `conditionExpression: "#shouldGenerateAgentCli()"`
- Applied to: `.claude/` agents, commands, hooks, scripts, skills, rules
- Count: 50+ template entries gated by this condition
- Purpose: Only generate JUDOSPEC workflow files when `enableAgentCli=true` parameter

**Actor-Based Generation:**
- Pattern: `actorTypeBased: true` (currently not used in this template)
- Purpose: Generate separate files per ESM actor type
- Alternative: All templates use `actorTypeBased: false` (single output per template)

**Copy vs. Process:**
- Copy: `copy: true` (e.g., `.gitignore`, `sdkmanrc`)
- Process: Default (`.hbs` files processed through Handlebars)
- Purpose: Static files copied verbatim, templates processed for dynamic content

## File Permission Handling

**Executable Scripts:**
- Pattern: `permission: rwxrwx---` in YAML
- Applied to: `judo.sh.hbs` (line 33 in fullstack-project.yaml)
- Purpose: Generator sets file executable bit on output

**Default Permissions:**
- Pattern: No `permission` key in YAML
- Applied to: All other templates
- Result: Standard file permissions (rw-r--r--)

---

*Structure analysis: 2026-02-24*
