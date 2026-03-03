# Codebase Structure

**Analysis Date:** 2026-02-26

## Directory Layout

```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/     # Helper classes
│   └── src/main/java/.../archetype/               # Template helper methods
├── judo-esm-fullstack-project-template-root/      # Root-level templates
│   └── src/main/resources/                        # 180+ .hbs templates
│       ├── fullstack-project.yaml                 # Template registry
│       ├── .claude/                               # Agent system templates
│       │   ├── agents/                            # 15 subagent definitions
│       │   ├── commands/                          # 8 orchestrator commands
│       │   ├── hooks/judospec/                    # 27 Python hooks
│       │   │   ├── guards/                        # PreToolUse guards
│       │   │   ├── validators/                    # PostToolUse validators
│       │   │   ├── registry/                      # State tracking hooks
│       │   │   ├── mermaid/                       # Visualization hooks
│       │   │   └── decisions/                     # Decision validation
│       │   ├── scripts/                           # 10 Python utilities
│       │   ├── rules/                             # 3 shared protocol docs
│       │   ├── skills/                            # 3 skill bundles
│       │   └── templates/                         # 12 scaffold templates
│       ├── agent-docs/                            # 88 AI assistant guides
│       ├── openspec/                              # OpenSpec templates
│       └── [app-specific]/                        # Application templates
├── judo-esm-fullstack-project-template-application/ # App-level templates
│   └── src/main/resources/                        # Backend, frontend, testing
├── judo-esm-fullstack-project-template-test/      # Test infrastructure
│   └── src/test/java/                             # Integration tests
├── .claude/                                       # Development-time agents
│   ├── agents/                                    # 11 GSD subagents
│   ├── commands/gsd/                              # 30 GSD commands
│   ├── commands/opsx/                             # 4 OpenSpec commands
│   ├── skills/                                    # Development skills
│   └── hooks/                                     # Development hooks
├── .planning/                                     # Development planning
│   ├── STATE.md                                   # Project state tracker
│   ├── milestones/v1.0-phases/                    # Phase 1-5 plans
│   ├── milestones/v1.1-phases/                    # Phase 6-22 plans
│   └── debug/                                     # Issue investigation
├── openspec/                                      # OpenSpec specs (this project)
│   ├── config.yaml                                # Schema: spec-driven
│   ├── specs/                                     # 12 capability specs
│   └── changes/                                   # Active/archived changes
├── .github/                                       # CI/CD workflows
│   ├── workflows/                                 # Build, release, PR automation
│   ├── skills/                                    # Skill definitions
│   └── prompts/                                   # OpenSpec prompts
└── pom.xml                                        # Root Maven configuration
```

## Directory Purposes

**judo-esm-fullstack-project-template-common:**
- Purpose: Reusable template helper methods
- Contains: Java classes with `@TemplateHelper` annotation
- Key files: `EsmProjectHelper.java` (string transformations), `StoredVariableHelper.java` (state storage)

**judo-esm-fullstack-project-template-root/src/main/resources:**
- Purpose: All Handlebars templates for root-level files
- Contains: 180+ `.hbs` files, `fullstack-project.yaml` registry
- Key files: `pom.xml.hbs`, `README.adoc.hbs`, `AGENTS.md.hbs`, `judo.sh.hbs`, `.gitignore`

**judo-esm-fullstack-project-template-root/src/main/resources/.claude:**
- Purpose: Templates for embedded JUDOSPEC agent system
- Contains: 91 templates (agents, commands, hooks, scripts, rules, skills)
- Key files: `settings.json.hbs`, `agents/`, `commands/judospec/`, `hooks/judospec/`

**judo-esm-fullstack-project-template-application/src/main/resources:**
- Purpose: Templates for application modules (backend, frontend, Docker, e2e)
- Contains: Karaf configs, React components, Docker Compose, test scaffolds
- Key files: `karaf-offline/`, `docker/`, `e2e/`, `app/`, `sdk/`

**judo-esm-fullstack-project-template-test:**
- Purpose: Integration tests for template generation
- Contains: Test classes that verify generated output
- Key files: `pom.xml`, `src/test/java/`

**.claude/ (this repo):**
- Purpose: Development-time agent system for working on the template itself
- Contains: GSD (Get Shit Done) agents, OpenSpec commands, hooks
- Key files: `agents/gsd-executor.md`, `commands/gsd/`, `commands/opsx/`

**.planning:**
- Purpose: Development planning artifacts
- Contains: State tracking, milestone plans, phase documentation
- Key files: `STATE.md`, `milestones/`, `debug/`

**openspec/ (this repo):**
- Purpose: Specifications for JUDOSPEC capabilities
- Contains: 12 capability specs, config, changes
- Key files: `config.yaml`, `specs/pipeline-overview/spec.md`

## Key File Locations

**Entry Points:**
- `pom.xml`: Maven build configuration (L1-733, defines 4 modules, dependencies, profiles)
- `AGENTS.md`: AI assistant guide (auto-points to this file)
- `CLAUDE.md`: Claude Code pointer (L1-32, references AGENTS.md)
- `.claude/commands/opsx/propose.md`: OpenSpec propose entry (L1-111)

**Configuration:**
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`: Template registry (180+ entries)
- `.claude/settings.json`: GSD workflow settings (L1-19)
- `openspec/config.yaml`: OpenSpec schema config (L1-21, schema: spec-driven)
- `.planning/STATE.md`: Project state (L1-57, tracks milestones, decisions, todos)

**Core Logic:**
- `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`: Template helpers (L43-98 show string transformations)
- `.claude/scripts/judospec_registry.py.hbs`: SQLite state management (26,243 lines)
- `.claude/agents/gsd-executor.md`: Plan execution agent (L1-100+)

**Testing:**
- `judo-esm-fullstack-project-template-test/pom.xml`: Test module config
- `judo-esm-fullstack-project-template-test/src/test/java/`: Integration test classes

## Naming Conventions

**Files:**
- Templates: `filename.ext.hbs` (e.g., `pom.xml.hbs`, `AGENTS.md.hbs`)
- Static copies: `filename` without `.hbs`, marked `copy: true` in YAML
- Agents: `system-name-role.md` (e.g., `gsd-executor.md`, `judo-backend-developer.md`)
- Hooks: `hook_type_target.py.hbs` (e.g., `guard_model_query.py.hbs`, `researcher_validator.py.hbs`)
- Commands: `action.md` or `action.command.md` (e.g., `propose.md`, `execute-phase.md`)

**Directories:**
- Maven modules: `judo-esm-fullstack-project-template-<module-name>/`
- Template subdirs: Match output structure (e.g., `.claude/agents/`, `agent-docs/frontend/`)
- Planning: Kebab-case with version prefix (e.g., `v1.0-phases/`, `v1.1-phases/`)
- OpenSpec: `changes/<name>/`, `specs/<capability>/`

**Variables (in templates):**
- Model properties: `{{ model.name }}`, `{{ actor.fqName }}`
- Helper calls: `{{ plainName string }}`, `{{ pathName fqName }}`
- Conditionals: `{{#if frontendType}}`, `{{#each actors}}`
- Spring EL: `#shouldGenerateAgentCli()` in `conditionExpression`

**Java classes:**
- PascalCase: `EsmProjectHelper`, `StoredVariableHelper`
- Package: `hu.blackbelt.judo.esm.fullstack.project.archetype`

## Where to Add New Code

**New Template:**
- Primary code: `judo-esm-fullstack-project-template-root/src/main/resources/<category>/filename.ext.hbs`
- Registration: Add entry to `fullstack-project.yaml` with `name`, `pathExpression`, `templateName`
- Condition: Add `conditionExpression: "#shouldGenerateAgentCli()"` if only for agent CLI users
- Tests: Update test expectations in `judo-esm-fullstack-project-template-test/`

**New JUDOSPEC Agent:**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/<agent-name>.md.hbs`
- Hook guards: `.claude/hooks/judospec/guards/<agent-name>_guard.py.hbs`
- Hook validators: `.claude/hooks/judospec/validators/<agent-name>_validator.py.hbs`
- Registration: Add to `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`

**New JUDOSPEC Command:**
- Implementation: `.claude/commands/judospec/<command-name>.md.hbs`
- Hooks (if needed): `.claude/hooks/judospec/guards/command_<command-name>.py.hbs`
- Registration: Add to `fullstack-project.yaml` with agent CLI condition

**New Template Helper:**
- Implementation: Edit `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
- Method signature: `public static <ReturnType> methodName(<ParamType> param)`
- Build sequence: `cd judo-esm-fullstack-project-template-common && mvn clean install`, then root module

**New OpenSpec Capability Spec:**
- Implementation: `openspec/specs/<capability>/spec.md`
- Reference: Update `openspec/config.yaml` if new context needed
- Changes: Create via `openspec new change <name>`

**New GSD Agent (for this repo):**
- Implementation: `.claude/agents/gsd-<agent-name>.md`
- Commands: `.claude/commands/gsd/<command-name>.md`
- Skills: `.claude/skills/<skill-name>/SKILL.md`

## Special Directories

**target/:**
- Purpose: Maven build output
- Generated: Yes (during `mvn clean install`)
- Committed: No (in `.gitignore`)

**.claude/hooks/judospec/guards/__pycache__/:**
- Purpose: Python bytecode cache
- Generated: Yes (when hooks execute)
- Committed: No (in `.gitignore`)

**judo-esm-fullstack-project-template-test/target/test-classes/esm/root/:**
- Purpose: Generated test project output
- Generated: Yes (during test runs)
- Committed: No (cleared on `mvn clean`)

**.planning/milestones/:**
- Purpose: Historical planning artifacts
- Generated: No (manually created by GSD workflow)
- Committed: Yes (preserved for context)

**openspec/changes/archive/:**
- Purpose: Archived completed changes
- Generated: Yes (via `/opsx:archive` command)
- Committed: Yes (knowledge retention)

## Where Templates Generate Output

**Consumer Project Root:**
- `pom.xml.hbs` → `pom.xml`
- `README.adoc.hbs` → `README.adoc`
- `AGENTS.md.hbs` → `AGENTS.md`
- `judo.sh.hbs` → `judo.sh` (executable)
- `.gitignore` → `.gitignore` (copied)

**Consumer Project .claude/:**
- `.claude/agents/*.md.hbs` → `.claude/agents/*.md` (15 agents)
- `.claude/commands/judospec/*.md.hbs` → `.claude/commands/judospec/*.md` (8 commands)
- `.claude/hooks/judospec/**/*.py.hbs` → `.claude/hooks/judospec/**/*.py` (27 hooks)
- `.claude/scripts/*.py.hbs` → `.claude/scripts/*.py` (10 scripts)
- `.claude/settings.json.hbs` → `.claude/settings.json`

**Consumer Project agent-docs/:**
- `agent-docs/**/*.md.hbs` → `agent-docs/**/*.md` (88 documentation files)

**Consumer Project application/:**
- Application-specific templates generate backend, frontend, Docker, e2e, SDK modules

**Template Generation Trigger:**
- Maven: `mvn generate-sources` with `judo-esm-generator-maven-plugin`
- Output: Complete project structure in `target/generated-sources/` or specified output directory

---

*Structure analysis: 2026-02-26*
