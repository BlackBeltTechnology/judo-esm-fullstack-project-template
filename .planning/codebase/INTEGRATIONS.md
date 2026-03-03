# External Integrations

**Analysis Date:** 2026-02-26

## APIs & External Services

**Maven Central / Sonatype OSS Repository:**
- JUDO platform artifacts - Template dependencies and JUDO runtime libraries
  - Accessed via: Maven dependency resolution
  - Release profile: `release-central` (configured in `pom.xml`)

**JUDO Nexus Repository:**
- BlackBelt Technology internal artifacts - SNAPSHOT builds and development versions
  - URL: `https://nexus.judo.technology/repository/maven-judong-snapshots/`
  - Release profile: `release-judong` (configured in `pom.xml`)
  - Repository ID: `judong-nexus-distribution`

**GitHub:**
- Source repository: `BlackBeltTechnology/judo-esm-fullstack-project-template`
  - Issue tracking: `https://github.com/BlackBeltTechnology/judo-esm-fullstack-project-template/issues`
  - SCM connection: `scm:git:git@github.com:BlackBeltTechnology/judo-esm-fullstack-project-template.git`

**Claude Code Agent Framework:**
- AI-assisted development platform - Orchestrates 15+ specialized agents
  - Agents: Research (3), Proposal writer, Verifier, Backpropagator, Git manager, Summarizer, Archiver, etc.
  - Configuration: `.claude/settings.json.hbs`, `.claude/agents/*.md.hbs`, `.claude/commands/*.md.hbs`
  - Skills: 100+ skill template files in `.claude/skills/`

**OpenSpec Workflow System:**
- Spec-driven change management - Custom artifact pipeline for proposals, designs, tasks
  - CLI: `openspec` command-line tool (referenced in `.github/prompts/opsx-*.prompt.md`)
  - Configuration: `openspec/config.yaml`
  - Specs: `openspec/specs/` (10 capability specs: state-management, apply-engine, agent-fleet, etc.)
  - No external service - local tooling

## Data Storage

**Databases:**
- None (this is a template archetype)
  - Generated consumer projects use PostgreSQL via Docker Compose
  - Generated projects include schema generation in `application/schema/` module

**File Storage:**
- Local filesystem only
  - Templates: `judo-esm-fullstack-project-template-root/src/main/resources/`
  - Generated output: Consumer project directories via Maven archetype plugin
  - Build artifacts: `target/` directories (excluded from git via `.gitignore`)

**Caching:**
- Maven local repository cache (`~/.m2/repository/`)
- No application-level caching

## Authentication & Identity

**Auth Provider:**
- None for template itself
  - Generated consumer projects support Keycloak integration (optional via `generateKeycloakTheme` flag)
  - Implementation: Template generation conditional on `#shouldGenerateKeycloakTheme()` helper

**Build Authentication:**
- Maven repository credentials via `settings.xml` (`~/.m2/settings.xml`)
  - Server IDs: `ossrh` (Sonatype), `judong-nexus-distribution` (JUDO Nexus)
- GPG signing for releases via `sign-artifacts` profile
  - Plugin: `org.simplify4u.plugins:sign-maven-plugin:1.1.0`

## Monitoring & Observability

**Error Tracking:**
- None (template archetype)

**Logs:**
- Development: Logback via `logback-test.xml`
- Build logs: Maven standard output
- Test reports: `target/surefire-reports/` (JUnit XML and text)

**Code Quality:**
- JaCoCo code coverage - Reports in `target/site/jacoco/`
  - Plugin: `org.jacoco:jacoco-maven-plugin:0.8.12`
  - Property: `jacoco.agent` for test instrumentation
- SonarQube integration (optional)
  - Plugin: `org.sonarsource.scanner.maven:sonar-maven-plugin:3.9.1.2184`
  - Properties: `sonar.java.coveragePlugin=jacoco`, `sonar.language=java`

## CI/CD & Deployment

**Hosting:**
- Not applicable (template source, not deployed)
  - Source: GitHub repository
  - Artifacts: Published to Maven Central and JUDO Nexus

**CI Pipeline:**
- Not explicitly configured in repository
  - CI workflow files not present (no `.github/workflows/`)
  - Likely uses external CI system (Jenkins, GitHub Actions) for BlackBelt Technology org

**Release Profiles:**
- `release-dummy` - Local file system deployment for testing (`file:///tmp/...`)
- `release-judong` - JUDO Nexus snapshot deployment
- `release-central` - Maven Central via Nexus Staging Plugin
  - Plugin: `org.sonatype.plugins:nexus-staging-maven-plugin:1.6.8`
  - Auto-release: `autoReleaseAfterClose=true`

## Environment Configuration

**Required env vars:**
- None for template development
  - Maven settings in `~/.m2/settings.xml` for repository authentication
  - GPG passphrase for artifact signing (if using `sign-artifacts` profile)

**Secrets location:**
- Maven `settings.xml` - Repository credentials
- GPG keyring - Signing keys
- **IMPORTANT:** `.env*` files listed in `.gitignore`, never committed

**Template Variables (for generated projects):**
- `generateAgentCli` - Enables Claude Code agent templates (boolean)
- `generateKeycloakTheme` - Enables Keycloak integration (boolean)
- `generateE2eModule`, `generateDockerModule`, etc. - Module toggles
- Configured via: `StoredVariableHelper.java` with `ThreadLocalContextHolder`

## Webhooks & Callbacks

**Incoming:**
- None

**Outgoing:**
- None

## Version Control Integration

**Git:**
- Repository: `BlackBeltTechnology/judo-esm-fullstack-project-template`
- Main branch: `develop`
- Feature branches: `feature/JNG-XXXX_Description` (JIRA ticket reference required)
- `.gitignore` excludes:
  - Maven build artifacts (`target/`, `*.versionsBackup`)
  - IDE files (`.idea/`, `.vscode/`, `.settings/`)
  - GSD (get-shit-done) Claude Code plugin files
  - OpenSpec archive directory (`openspec/changes/archive/`)
  - Obsidian editor config (`.obsidian/`)

## Documentation Generation

**AsciiDoc:**
- Profile: `generate-github-asciidoc-diagrams`
- Plugin: `org.asciidoctor:asciidoctor-maven-plugin:2.2.2`
- Dependencies: JRuby 9.3.4.0, AsciidoctorJ 2.5.6, Diagram support 2.2.3
- Generates: PNG diagrams from `.adoc` files in `.github/` directory
- PlantUML and ditaa support included

**Javadoc:**
- Plugin: `maven-javadoc-plugin:3.4.1`
- Source: Delombok output (`target/delombok/`) for Lombok-processed classes
- Execution: `attach-javadocs` goal

**License Headers:**
- Profile: `update-source-code-license`
- Plugin: `org.codehaus.mojo:license-maven-plugin:2.0.0`
- License: Eclipse Public License 2.0 (EPL-2.0)
- Organization: BlackBelt Technology
- Inception year: 2018

---

*Integration audit: 2026-02-26*
