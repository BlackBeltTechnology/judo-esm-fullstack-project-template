# Codebase Structure

**Analysis Date:** 2026-02-13

## Directory Layout

```
judo-esm-fullstack-project-template/
├── .claude/                                  # Consumer project agent framework (GSD system)
│   ├── agents/                               # GSD agent definitions (codebase-mapper, executor, planner, etc.)
│   ├── commands/                             # User-invocable orchestrators
│   │   ├── gsd/                              # Get Shit Done framework commands
│   │   └── opsx/                             # Operations/maintenance commands
│   ├── get-shit-done/                        # GSD framework infrastructure
│   │   ├── bin/                              # Node.js utilities (gsd-tools.js)
│   │   ├── references/                       # Reusable guidance docs
│   │   ├── templates/                        # Document templates (summary, plan, state)
│   │   └── workflows/                        # Step-by-step orchestration logic
│   ├── hooks/                                # Session-level hooks (statusline, update checker)
│   ├── skills/                               # Reusable tool bundles (docwriter, openspec skills)
│   ├── settings.json                         # Agent configuration (model tiers, permissions)
│   └── gsd-file-manifest.json                # GSD framework file inventory
├── .planning/                                # Project state and roadmap
│   ├── codebase/                             # Codebase analysis docs (STACK, ARCHITECTURE, etc.)
│   ├── phases/                               # Phase directories with plans and summaries
│   ├── milestones/                           # Milestone tracking
│   ├── PROJECT.md                            # Project overview and goals
│   ├── ROADMAP.md                            # Phase breakdown and progress
│   └── STATE.md                              # Current position and decisions
├── judo-esm-fullstack-project-template-root/ # Template source (generates consumer projects)
│   └── src/main/resources/                   # Template files
│       ├── .claude/                          # JUDOSPEC agent framework (templates)
│       │   ├── agents/                       # 14 domain-specific agent templates (.md.hbs)
│       │   ├── commands/judospec/            # JUDOSPEC command templates (apply, research, proposal, etc.)
│       │   ├── docs/                         # Framework documentation templates
│       │   ├── hooks/judospec/               # Hook templates organized by function
│       │   │   ├── context/                  # Context injection hooks
│       │   │   ├── decisions/                # Output validation hooks
│       │   │   ├── guards/                   # Permission enforcement hooks
│       │   │   ├── lifecycle/                # Phase lifecycle hooks
│       │   │   ├── mermaid/                  # Mermaid diagram injection/stripping
│       │   │   ├── registry/                 # File tracking hooks
│       │   │   └── validators/               # Input validation hooks
│       │   ├── rules/                        # XML output protocol definitions
│       │   ├── scripts/                      # Python utilities (registry, tier resolution, task parsing)
│       │   └── skills/                       # JUDO CLI integration skills
│       ├── agent-docs/                       # Consumer project documentation (88 .hbs files)
│       ├── judospec/                         # JUDOSPEC state templates
│       ├── openspec/                         # OpenSpec integration templates
│       ├── AGENTS.md.hbs                     # Meta-agent routing entry point
│       ├── fullstack-project.yaml            # Template registry (defines all .hbs files to generate)
│       └── *.hbs                             # Root-level project templates (pom.xml, judo.sh, etc.)
├── judo-esm-fullstack-project-template-common/ # Helper classes for template rendering
│   └── src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/
│       ├── EsmProjectHelper.java             # Template helper methods (@TemplateHelper)
│       └── StoredVariableHelper.java         # Variable storage utilities
├── judo-esm-fullstack-project-template-application/ # Application templates
├── judo-esm-fullstack-project-template-test/   # Test infrastructure
├── pom.xml                                   # Root Maven configuration
├── AGENTS.md                                 # This repository's AI assistant guide
└── README.adoc                               # User-facing documentation
```

## Directory Purposes

**.claude/ (Consumer Project Framework):**
- Purpose: GSD and OpenSpec framework for this development project
- Contains: Commands, agents, workflows, hooks for managing this template repository
- Key files:
  - `.claude/settings.json` - Configuration for model tiers, permissions
  - `.claude/agents/gsd-codebase-mapper.md` - Analyzes codebases
  - `.claude/commands/gsd/execute-phase.md` - Wave-based plan execution
  - `.claude/get-shit-done/workflows/execute-phase.md` - Orchestration logic

**.planning/ (Project State):**
- Purpose: Track development progress, decisions, and roadmap for this repository
- Contains: State files, phase plans, milestones, research
- Key files:
  - `.planning/STATE.md` - Current phase, decisions, metrics
  - `.planning/ROADMAP.md` - Phase breakdown and task lists
  - `.planning/phases/XX-phase-name/XX-YY-PLAN.md` - Individual plan definitions

**judo-esm-fullstack-project-template-root/src/main/resources/ (Template Source):**
- Purpose: Master templates that generate consumer JUDO projects
- Contains: 65+ .hbs Handlebars templates for agent framework distribution
- Key files:
  - `fullstack-project.yaml` - Template registry (maps .hbs → output paths)
  - `AGENTS.md.hbs` - Meta-agent with routing logic (generated into consumer projects)
  - `.claude/agents/*.md.hbs` - 14 JUDOSPEC agent templates
  - `.claude/commands/judospec/apply.md.hbs` - Main orchestrator (1150+ lines)
  - `.claude/hooks/judospec/guards/*.py.hbs` - Guard hooks per agent type
  - `.claude/scripts/judospec_registry.py.hbs` - SQLite state management

**judo-esm-fullstack-project-template-common/ (Helper Implementation):**
- Purpose: Java helper methods for Handlebars template rendering
- Contains: Public static methods annotated with @TemplateHelper
- Key files:
  - `src/main/java/.../EsmProjectHelper.java` - String transformations (plainName, pathName, etc.)
  - `src/main/java/.../StoredVariableHelper.java` - Variable storage for templates

**judo-esm-fullstack-project-template-test/ (Testing):**
- Purpose: Maven test infrastructure for template validation
- Contains: Test resources and generated project snapshots

## Key File Locations

**Entry Points:**
- `.claude/commands/gsd/execute-phase.md` - Execute phase plans with wave-based parallelization
- `.claude/commands/gsd/map-codebase.md` - Analyze codebase and write structured docs
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` - Apply JUDOSPEC changes (orchestrator template)
- `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` - Consumer project entry point (meta-agent)

**Configuration:**
- `.claude/settings.json` - Model tiers, permissions, hooks (this project)
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Template registry (defines 200+ template mappings)
- `pom.xml` - Maven build configuration
- `.planning/config.json` - GSD framework configuration

**Core Agent Definitions:**
- `.claude/agents/gsd-codebase-mapper.md` - Explores and documents codebase
- `.claude/agents/gsd-executor.md` - Executes individual plans
- `.claude/agents/gsd-planner.md` - Creates implementation plans
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-backend-developer.md.hbs` - Backend implementation agent (template)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs` - ESM model design agent (template)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs` - Acceptance criteria verification (template)

**Hook Infrastructure:**
- `.claude/hooks/gsd-statusline.js` - Session status display
- `.claude/hooks/gsd-check-update.js` - Framework update checker
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/git-manager-guard.py.hbs` - Git permission enforcement
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/inject.py.hbs` - Invisible --mermaid flag injection
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/registry/track_files.py.hbs` - File modification tracking
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/decisions/format-agent-decision.py.hbs` - XML output validation

**Utilities:**
- `.claude/get-shit-done/bin/gsd-tools.js` - Node.js utilities for GSD commands
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/judospec_registry.py.hbs` - SQLite registry with self-healing (550+ lines)
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/resolve_tier.py.hbs` - Model tier resolution and sync
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/parse_tasks.py.hbs` - YAML task parser for apply command

**Testing:**
- `judo-esm-fullstack-project-template-test/src/test/` - Test infrastructure

## Naming Conventions

**Files:**
- Commands: `kebab-case.md` (e.g., `execute-phase.md`, `map-codebase.md`)
- Agents: `kebab-case.md` (e.g., `gsd-executor.md`, `judo-backend-developer.md.hbs`)
- Hooks: `snake_case.py` or `kebab-case.js` (e.g., `track_files.py.hbs`, `gsd-statusline.js`)
- Templates: `*.hbs` extension for Handlebars templates
- State files: `UPPERCASE.md` (e.g., `STATE.md`, `ROADMAP.md`, `ARCHITECTURE.md`)
- Plans: `NN-NN-PLAN.md` (e.g., `10-03-PLAN.md`)
- Summaries: `NN-NN-SUMMARY.md` (e.g., `10-03-SUMMARY.md`)

**Directories:**
- Framework directories: `kebab-case` (e.g., `get-shit-done`, `judo-esm-fullstack-project-template-root`)
- Maven modules: `judo-esm-fullstack-project-template-*` prefix
- Hidden directories: `.claude`, `.planning`, `.obsidian`

**Agents:**
- GSD agents: `gsd-<role>` (e.g., `gsd-executor`, `gsd-planner`)
- JUDOSPEC agents: `judo-<domain>-<role>` (e.g., `judo-backend-developer`, `judo-model-designer`)

**Commands:**
- GSD commands: `gsd:<action>` (e.g., `/gsd:execute-phase`, `/gsd:map-codebase`)
- JUDOSPEC commands: `judospec:<action>` (e.g., `/judospec:apply`, `/judospec:research`)

## Where to Add New Code

**New GSD Command:**
- Primary code: `.claude/commands/gsd/<command-name>.md`
- Workflow logic: `.claude/get-shit-done/workflows/<workflow-name>.md` (if complex)
- Tests: Not applicable (commands are markdown definitions)

**New GSD Agent:**
- Implementation: `.claude/agents/gsd-<agent-name>.md`
- Register in orchestrator: Reference agent in command via `Task(subagent_type="gsd-<agent-name>")`

**New JUDOSPEC Agent Template:**
- Implementation: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-<domain>-<role>.md.hbs`
- Register in template registry: Add entry to `fullstack-project.yaml` with path `.claude/agents/judo-<domain>-<role>.md`
- Guard hook (if needed): `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/<agent-name>-guard.py.hbs`
- Tests: Build template and test in consumer project

**New Hook Template:**
- PreToolUse hook: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/<category>/<hook-name>.py.hbs`
- PostToolUse hook: Same location pattern
- SubagentStop hook: `.claude/hooks/judospec/decisions/<validator-name>.py.hbs`
- Register in agent: Add to agent frontmatter `hooks:` section with matcher and command

**New Template Helper:**
- Implementation: `judo-esm-fullstack-project-template-common/src/main/java/.../EsmProjectHelper.java`
- Add `public static` method with `@TemplateHelper` annotation
- Build common module: `cd judo-esm-fullstack-project-template-common && mvn clean install`
- Build root module to package: `cd .. && mvn clean install`

**Utilities:**
- GSD utilities: `.claude/get-shit-done/bin/<utility-name>.js`
- JUDOSPEC script templates: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/<script-name>.py.hbs`
- Shared Python modules: Same location (e.g., `judospec_registry.py.hbs`, `guard_common.py.hbs`)

**New Workflow:**
- Implementation: `.claude/get-shit-done/workflows/<workflow-name>.md`
- Reference in command: Add `@./.claude/get-shit-done/workflows/<workflow-name>.md` to command execution_context

**New Phase/Plan:**
- Phase directory: `.planning/phases/NN-phase-name/`
- Plan file: `.planning/phases/NN-phase-name/NN-MM-PLAN.md`
- Summary file: `.planning/phases/NN-phase-name/NN-MM-SUMMARY.md` (generated by executor)
- Register in roadmap: Update `.planning/ROADMAP.md` phase list

## Special Directories

**.claude/:**
- Purpose: Claude Code agent framework configuration and definitions
- Generated: No (manually curated for this project)
- Committed: Yes (version controlled)

**.planning/:**
- Purpose: Project state, roadmap, phase plans, codebase documentation
- Generated: Partially (STATE.md updated by commands, codebase/ written by mapper agents)
- Committed: Yes (tracks project progress)

**judo-esm-fullstack-project-template-root/target/:**
- Purpose: Maven build output (compiled templates)
- Generated: Yes (Maven build)
- Committed: No (excluded by .gitignore)

**judo-esm-fullstack-project-template-common/target/:**
- Purpose: Compiled Java helper classes
- Generated: Yes (Maven build)
- Committed: No (excluded by .gitignore)

**.obsidian/:**
- Purpose: Obsidian editor configuration (note-taking)
- Generated: No (Obsidian creates)
- Committed: Yes (partial - plugins tracked)

**~/.claude/judospec/state/ (User Home):**
- Purpose: SQLite registry database for session state (not in project directory)
- Generated: Yes (created by judospec_registry.py on first use)
- Committed: No (outside project, user-specific state)

**judo-esm-fullstack-project-template-test/target/test-classes/:**
- Purpose: Generated test project snapshots
- Generated: Yes (Maven test phase)
- Committed: No (test artifacts)

## Template Distribution Flow

**Development (This Repository):**
1. Edit `.hbs` files in `judo-esm-fullstack-project-template-root/src/main/resources/`
2. Register new templates in `fullstack-project.yaml` with path, templateName, conditionExpression
3. Build: `mvn clean install` (packages templates into JAR)
4. Artifact: `judo-esm-fullstack-project-template-root-<version>.jar` contains all templates

**Consumer Project Generation:**
1. Consumer project declares dependency on `judo-esm-fullstack-project-template-root` in pom.xml
2. Consumer invokes `judo-esm-generator-maven-plugin:generate`
3. Plugin reads `fullstack-project.yaml` from template JAR
4. Plugin processes each .hbs template with model variables
5. Plugin writes generated files to consumer project (e.g., `.claude/agents/judo-backend-developer.md`)
6. Result: Consumer project has complete JUDOSPEC agent framework

**Template Registry Structure (fullstack-project.yaml):**
```yaml
- name: .claude/agents/judo-backend-developer.md
  pathExpression: "'.claude/agents/judo-backend-developer.md'"
  templateName: .claude/agents/judo-backend-developer.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

## Hook Registration Pattern

**Agent Frontmatter Example:**
```yaml
hooks:
  PreToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/inject.py"
  PostToolUse:
    - matcher: "Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason"
```

**Matcher Behavior:**
- Matcher uses regex: `"Bash|Write"` fires for both tools
- Single tool name: `"Write"` only fires for Write tool (not Bash)
- No matcher in SubagentStop: fires unconditionally when agent completes

---

*Structure analysis: 2026-02-13*
