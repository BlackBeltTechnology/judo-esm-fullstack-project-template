# Technology Stack

**Analysis Date:** 2026-02-10

## Languages

**Primary:**
- Java 21 - Core template helper classes and build tooling
- Handlebars 4.1.2 - Template engine for generating code artifacts (`.hbs` files)
- Python 3 - Generated hook scripts for Claude Code framework integration

**Secondary:**
- XML/YAML - Configuration and template registry
- Markdown - Documentation templates and Agent/Command definitions

## Runtime

**Environment:**
- Java Runtime Environment (JRE) 21+
- Maven 3.9.4 (for template generation and testing)
- Python 3.6+ (for hook execution in generated projects)

**Package Manager:**
- Maven - Java dependency management and build orchestration
- Lockfile: `pom.xml` (with flattened view in `.flattened-pom.xml`)

## Frameworks

**Core:**
- Handlebars (com.github.jknack:handlebars 4.1.2) - Template processing engine
- JUDO Generator Commons - Archetype generation framework
- JUDO Meta ESM Model - Enterprise Service Model metamodel for code generation
- JUDO Tatami (1.1.0) - Example model (Northwind) used for testing

**Build/Dev:**
- Maven Bundle Plugin (org.apache.felix:maven-bundle-plugin 5.1.9) - OSGi bundle generation
- Maven Compiler Plugin 3.10.1 - Java compilation
- Maven Resources Plugin 3.1.0 - Resource handling
- Flatten Maven Plugin 1.5.0 - POM flattening for CI-friendly versioning
- Lombok Maven Plugin 1.18.20.0 - Annotation processing for generated code

**Testing:**
- Maven Invoker Plugin 3.6.0 - Integration testing of generated projects
- Maven Surefire Plugin 3.5.1 - Unit test execution

**Code Quality:**
- JaCoCo (jacoco-maven-plugin 0.8.12) - Code coverage analysis
- SonarQube Scanner (sonar-maven-plugin 3.9.1.2184) - Static analysis

**Documentation:**
- Asciidoctor Maven Plugin 2.2.2 (profile) - AsciiDoc documentation generation
- PlantUML/Ditaa - Diagram generation for documentation

## Key Dependencies

**Critical:**
- `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model` (1.2.0.20260116_082329_f62dadb8_feature_JNG_6354_CliUpdates) - ESM metamodel defining domain structure
- `hu.blackbelt.judo.generator:judo-generator-commons` (1.0.0.20251205_002803_8f2ad582_develop) - Generator framework and utilities
- `com.github.jknack:handlebars` (4.1.2) - Template rendering engine
- `hu.blackbelt.judo.tatami:judo-tatami` (1.1.0.20260128_043826_3ab8fd22_develop) - Reference models for testing

**Infrastructure:**
- `org.springframework:spring-expression` (5.0.0.RELEASE) - SpEL for template expressions
- `org.projectlombok:lombok` (1.18.34) - Annotation processing for helper classes
- `ch.qos.logback:logback-classic` (1.5.12) - Logging framework
- `org.slf4j:jul-to-slf4j` (2.0.16) - Java logging bridge

**Maven Plugins:**
- `hu.blackbelt.judo.meta:judo-esm-generator-maven-plugin` - ESM-to-code generator
- `hu.blackbelt.judo:judo-version-updater-maven-plugin` (1.0.0.20251018_144638_43e5ded4_develop) - Version management

## Configuration

**Environment:**
- `.env` file structure: Project properties loaded into generation context (see `generator-parameter.properties.hbs`)
- Key configs required:
  - Maven group/artifact/version identifiers
  - Frontend type selection (React)
  - SQL dialect configuration (default: HSQLDB for testing)
  - Domain model references (ESM model URIs)
  - JUDO dependency versions

**Build:**
- `pom.xml` - Root parent POM with modules, plugins, profiles
- `judo-esm-fullstack-project-template-root/pom.xml` - Bundle for root template
- `judo-esm-fullstack-project-template-common/pom.xml` - Common helpers and utilities
- `judo-esm-fullstack-project-template-application/pom.xml` - Application-specific templates
- `judo-esm-fullstack-project-template-test/pom.xml` - Integration test configuration

**Profiles:**
- `modules` - Activates all Maven modules (default)
- `release-dummy` - Dummy distribution for local testing
- `release-judong` - JUDONG Nexus distribution
- `release-central` - Maven Central / Sonatype OSS deployment
- `sign-artifacts` - GPG artifact signing
- `generate-github-asciidoc-diagrams` - Documentation with PlantUML diagrams
- `update-source-code-license` - License header management
- `generatorTest` - Integration testing of generated archetype

## Platform Requirements

**Development:**
- Java 21+ JDK (for compilation and generation)
- Maven 3.9.4+
- Python 3.6+ (for generated hook execution)
- Git (for version control)

**Generated Project Output:**
- Produces Maven-based fullstack JUDO ESM projects
- Generates `.claude/` directory structure with:
  - `agents/` - Claude Code AI agents (agent definitions)
  - `commands/` - Workflow commands (CLI-based workflow)
  - `skills/` - Claude Code skills and documentation
  - `hooks/` - Python hook scripts for workflow control
  - `scripts/` - Python utilities for state management and registry
  - `rules/` - Claude Code rules (XML delegation rules)
  - `settings.json` - Configuration for Claude Code framework

**Generated Project Versions:**
- References template dependency versions via properties:
  - `judo-dao-api-version`
  - `judo-dispatcher-api-version`
  - `judo-sdk-common-version`
  - `mapper-version`
  - `judo-tatami-version`
  - `judo-platform-version`
  - `judo-rdbms-schema-version`
  - `judo-tatami-client-version`
  - `judo-meta-ui-version`
  - `judo-ui-typescript-rest-template-version`
  - `judo-ui-react-template-version`

---

*Stack analysis: 2026-02-10*
