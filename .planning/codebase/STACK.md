# Technology Stack

**Analysis Date:** 2026-02-24

## Languages

**Primary:**
- Java 21 - Template logic, helper classes, Maven build system
- Handlebars (HBS) - Template files for code generation
- Python 3.12+ - Claude Code hooks, scripts, and automation
- JavaScript (Node.js) - GSD tooling, status line, context monitoring

**Secondary:**
- YAML - Template registry configuration (`fullstack-project.yaml`)
- Markdown - Agent documentation, specifications, generated docs
- Bash - Shell scripts for template generation and utilities

## Runtime

**Environment:**
- OpenJDK 21 (Zulu21.28+85-CA)
- Node.js (for Claude Code integration layer)
- Python 3.12.3 (for hooks and scripts)

**Package Manager:**
- Maven 3.9.4+
- Lockfile: Not applicable (Maven uses `pom.xml` dependency declarations)
- Node package manager: npm (for `.claude/package.json`)

## Frameworks

**Core:**
- Maven 3.9.4+ - Build system and project structure
- Handlebars 4.1.2 - Template engine for code generation
- Spring Expression Language 5.0.0.RELEASE - Conditional template rendering
- Apache Felix Maven Bundle Plugin 5.1.9 - OSGi bundle packaging

**Template System:**
- JUDO Generator Commons 1.0.0.20251205_002803_8f2ad582_develop - Template helper framework
- JUDO Meta ESM 1.2.0.20260202_144251_87ad4b26_develop - Entity Service Model metadata
- JUDO Tatami 1.1.0.20260203_104819_8c879552_develop - Code generation framework

**Build/Dev:**
- Maven Compiler Plugin 3.10.1 - Java compilation
- Maven Surefire 3.5.1 - Test execution
- Flatten Maven Plugin 1.5.0 - POM flattening for CI-friendly versions
- Lombok Maven Plugin 1.18.20.0 - Delombok for javadoc generation

**Testing:**
- JUnit (via maven-surefire-plugin) - Unit testing framework
- JaCoCo 0.8.12 - Code coverage analysis

**Code Quality:**
- JaCoCo 0.8.12 - Coverage reporting
- SonarQube Maven Plugin 3.9.1.2184 - Code quality analysis
- Lombok 1.18.34 - Boilerplate reduction via annotations

## Key Dependencies

**Critical:**
- `com.github.jknack:handlebars:4.1.2` - Template rendering engine for `.hbs` files
- `hu.blackbelt.judo.generator:judo-generator-commons` - Custom Handlebars helpers via `@TemplateHelper` annotation
- `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model` - ESM metamodel for template context
- `org.springframework:spring-expression:5.0.0.RELEASE` - SpEL for `conditionExpression` in template registry

**Infrastructure:**
- `org.projectlombok:lombok:1.18.34` - `@Log`, `@Getter`, `@Setter` annotations for helper classes
- `org.slf4j:jul-to-slf4j:2.0.16` - Logging facade
- `ch.qos.logback:logback-classic:1.5.12` - Logging implementation
- `org.apache.felix:maven-bundle-plugin:5.1.9` - OSGi bundle generation

**Claude Code Integration:**
- GSD (Get Shit Done) v1.20.6 - Project management workflow framework
- Custom Node.js hooks: `gsd-statusline.js`, `gsd-context-monitor.js`, `gsd-check-update.js`
- Custom Python scripts: Template managers, registry tools, validation hooks

## Configuration

**Environment:**
- Configuration via `fullstack-project.yaml` - Template registry with paths, conditions, permissions
- Build configuration via `pom.xml` hierarchy (parent + 4 modules)
- Conditional template generation via SpEL: `#shouldGenerateAgentCli()` enables JUDOSPEC workflows
- Maven profiles: `modules`, `sign-artifacts`, `release-dummy`, `release-judong`, `release-central`, `generate-github-asciidoc-diagrams`, `update-source-code-license`

**Build:**
- `pom.xml` - Maven parent POM with 4 modules
- `judo-esm-fullstack-project-template-common/pom.xml` - Helper classes module
- `judo-esm-fullstack-project-template-root/pom.xml` - Template resources module
- `judo-esm-fullstack-project-template-application/pom.xml` - Application templates module
- `judo-esm-fullstack-project-template-test/pom.xml` - Test module
- `.mvn/jvm.config` - JVM arguments for Maven wrapper
- `logback-test.xml` - Test logging configuration

**Template Registry:**
- `fullstack-project.yaml` - 1300+ lines defining all generated files
- Supports: path expressions, template names, permissions, conditional generation, actor-based routing

**Claude Code:**
- `.claude/settings.json` - Claude Code project settings (permissions, hooks, statusline)
- `.claude/package.json` - Node.js type declaration (`"type": "commonjs"`)
- `.claude/get-shit-done/templates/config.json` - GSD workflow configuration

## Platform Requirements

**Development:**
- Java 21+ (OpenJDK recommended)
- Maven 3.9.4+
- Python 3.12+ (for Claude Code hooks)
- Node.js (for GSD tools and hooks)
- Git (for version control)

**Production:**
- Maven repository (Nexus or Maven Central)
- Deployment targets: JUDO NG Nexus (snapshots), Sonatype OSSRH (releases)
- CI/CD: Compatible with any Maven-based pipeline
- Code signing: PGP signing via `sign-maven-plugin` (profile: `sign-artifacts`)

## Special Integrations

**Handlebars Template System:**
- Custom helpers via `@TemplateHelper` annotation in `EsmProjectHelper.java`
- Helper methods: `plainName()`, `pathName()`, `filePathName()`, `modelName()`, `packageName()`
- Template context includes ESM model metadata for code generation

**Claude Code Framework:**
- Hook system: PreToolUse, PostToolUse, SessionStart, Stop hooks
- Guard hooks: Python scripts that validate tool usage based on agent context
- Validator hooks: Output format validation for agent responses
- Mermaid diagram generation: Dynamic model visualization
- Registry system: State tracking for JUDOSPEC workflows

**Get Shit Done (GSD) System:**
- CLI tools: `gsd-tools.cjs` - Centralized project management operations
- State management: `.planning/STATE.md`, `.planning/config.json`
- Roadmap tracking: Phase management, milestone archiving
- Requirements management: Task completion tracking
- Git integration: Automated commits with co-authoring

---

*Stack analysis: 2026-02-24*
