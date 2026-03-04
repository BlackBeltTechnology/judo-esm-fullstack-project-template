# Technology Stack

**Analysis Date:** 2026-02-26

## Languages

**Primary:**
- Java 21 - Maven-based template helper implementation and project structure
- Handlebars (HBS) - Template engine syntax for code generation (180 `.hbs` files)

**Secondary:**
- Python 3 - Claude Code agent hooks and skill scripts (validation, guards, state management)
- Markdown - Agent documentation, specifications, and generated project docs
- YAML - Configuration files (`fullstack-project.yaml`, `openspec/config.yaml`)

## Runtime

**Environment:**
- Java Runtime Environment 21 (JRE 21)
- Maven 3.9.4+ (minimum version)

**Package Manager:**
- Maven - Java dependency management and build orchestration
- Lockfile: Not applicable (Maven uses `pom.xml` and transitive resolution)

## Frameworks

**Core:**
- Handlebars 4.1.2 - Template engine for code generation
- JUDO Generator Commons `1.0.0.20251205_002803_8f2ad582_develop` - Template utilities and execution
- JUDO Meta ESM `1.2.0.20260202_144251_87ad4b26_develop` - ESM metamodel for JUDO platform
- JUDO Tatami `1.1.0.20260203_104819_8c879552_develop` - JUDO platform runtime

**Testing:**
- JUnit (via Maven Surefire) 3.5.1 - Unit test execution
- JaCoCo 0.8.12 - Code coverage reporting

**Build/Dev:**
- Maven Bundle Plugin (Apache Felix) 5.1.9 - OSGi bundle packaging
- Maven Compiler Plugin 3.10.1 - Java compilation
- Flatten Maven Plugin 1.5.0 - CI-friendly version resolution (`${revision}`)
- Lombok Maven Plugin 1.18.20.0 - Code generation preprocessing

## Key Dependencies

**Critical:**
- `com.github.jknack:handlebars:4.1.2` - Powers all `.hbs` template rendering
- `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model:${judo-meta-esm-version}` - ESM metamodel access
- `hu.blackbelt.judo.generator:judo-generator-commons:${judo-generator-commons-version}` - Template helpers and execution engine

**Infrastructure:**
- `org.springframework:spring-expression:5.0.0.RELEASE` - SpEL for `conditionExpression` evaluation in template registry
- `org.projectlombok:lombok:1.18.34` - Annotation-based code generation for Java helpers
- `org.slf4j:jul-to-slf4j:2.0.16` - Logging facade
- `ch.qos.logback:logback-classic:1.5.12` - Logging implementation

**Development Tools:**
- OpenSpec (custom workflow system) - Spec-driven change management with artifact pipeline
- Claude Code Agent Framework - AI-orchestrated development with 15+ subagents

## Configuration

**Environment:**
- Maven properties in `pom.xml` define all version numbers via `${revision}` and dependency versions
- Template registry in `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- OpenSpec configuration in `openspec/config.yaml` (schema: spec-driven, context, rules)
- Logging via `logback-test.xml` in project root

**Build:**
- Root `pom.xml` - Parent POM with dependency management and profiles
- Module POMs in `judo-esm-fullstack-project-template-common/`, `-root/`, `-application/`, `-test/`
- `.mvn/jvm.config` - JVM configuration for Maven builds
- Conditional template generation via `conditionExpression: "#shouldGenerateAgentCli()"` in `fullstack-project.yaml`

## Platform Requirements

**Development:**
- Java Development Kit (JDK) 21
- Maven 3.9.4 or higher
- Git (tracked on branch `develop`, feature branches use `feature/JNG-XXXX_Description`)
- Optional: OpenSpec CLI for spec-driven workflow
- Optional: Claude Code for AI-assisted development

**Production:**
- This is a **template/archetype** - not deployed directly
- Produces consumer applications via Maven archetype generation
- Consumer projects target: Karaf/OSGi runtime, React/TypeScript frontend, PostgreSQL database

---

*Stack analysis: 2026-02-26*
