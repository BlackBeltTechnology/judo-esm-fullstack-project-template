# External Integrations

**Analysis Date:** 2026-02-24

## APIs & External Services

**Build & Artifact Management:**
- Maven Central / Sonatype OSSRH - Public artifact deployment
  - Distribution: `https://oss.sonatype.org/content/repositories/snapshots`
  - Staging: `https://oss.sonatype.org/service/local/staging/deploy/maven2/`
  - Plugin: `org.sonatype.plugins:nexus-staging-maven-plugin:1.6.8`
  - Auth: Maven settings.xml (`ossrh` server ID)

- JUDO NG Nexus - Internal snapshot repository
  - Distribution: `https://nexus.judo.technology/repository/maven-judong-snapshots/`
  - Auth: Maven settings.xml (`judong-nexus-distribution` server ID)

**Code Quality & Monitoring:**
- SonarQube - Code quality analysis
  - Plugin: `org.sonarsource.scanner.maven:sonar-maven-plugin:3.9.1.2184`
  - Configuration: Via Maven properties (`sonar.java.coveragePlugin`, `sonar.language`)

**Web Search (Optional):**
- Brave Search API - Web search for GSD workflows
  - Integration: `gsd-tools.cjs websearch` command
  - Auth: API key (if configured)
  - Usage: Research phase information gathering

## Data Storage

**Databases:**
- Not applicable - This is a template source project, not a runtime application
  - Generated projects use PostgreSQL/HSQLDB (configured in generated templates)

**File Storage:**
- Local filesystem only
  - Template resources: `judo-esm-fullstack-project-template-root/src/main/resources/`
  - Generated outputs: Maven `target/` directories (build artifacts)
  - Claude Code state: `.planning/`, `.claude/` directories

**Caching:**
- Maven local repository (`~/.m2/repository/`) - Dependency caching
- Maven build cache (implicit via incremental compilation)

## Authentication & Identity

**Auth Provider:**
- Custom (project-specific)
  - Implementation: Maven repository authentication via `settings.xml`
  - Code signing: PGP keys for artifact signing (profile: `sign-artifacts`)
  - GitHub Actions: Repository secrets for CI/CD pipelines

**Claude Code:**
- No external authentication
  - Local tool execution only (Bash, Python, Node.js)
  - Permissions defined in `.claude/settings.json`

## Monitoring & Observability

**Error Tracking:**
- None (build-time project)

**Logs:**
- Build logs: Maven output (stdout/stderr)
- Test logs: Logback configuration (`logback-test.xml`)
- Claude Code hooks: Script stdout/stderr (ephemeral)

**Code Coverage:**
- JaCoCo reports generated to `target/site/jacoco/`
- SonarQube integration for centralized coverage tracking

## CI/CD & Deployment

**Hosting:**
- GitHub - Source code repository
  - Repository: `BlackBeltTechnology/judo-esm-fullstack-project-template`
  - Issues: GitHub Issues

**CI Pipeline:**
- Not detected in repository
  - Likely uses GitHub Actions (workflow files not visible in current structure)
  - Profiles suggest automated builds: `release-central`, `release-judong`, `sign-artifacts`

**Artifact Deployment:**
- Maven Deploy Plugin 2.8.2
- Nexus Staging Plugin 1.6.8 (for OSSRH releases)
- Automated deployment via Maven profiles

## Environment Configuration

**Required env vars:**
- Maven settings.xml credentials:
  - `ossrh` server ID (username, password)
  - `judong-nexus-distribution` server ID (username, password)
- PGP signing (profile `sign-artifacts`):
  - Keystore location and credentials (via plugin configuration)

**Secrets location:**
- Maven `settings.xml` - Repository credentials
- PGP private keys - For artifact signing
- GitHub repository secrets - For CI/CD workflows

**Optional env vars:**
- `BRAVE_API_KEY` - For web search in GSD workflows
- Sonar credentials - For code quality analysis

## Webhooks & Callbacks

**Incoming:**
- None (build-time project)

**Outgoing:**
- None (build-time project)

## Claude Code Tool Integrations

**Native Tools:**
- `Bash` - Shell command execution (permitted with restrictions)
  - Allowed: `openspec`, `java -jar`, `mvn clean install`, `git ls-tree`, `./judo.sh`
  - Integration: `.claude/settings.json` permissions whitelist
- `Read` - File reading (implicit, always available)
- `Write` - File writing (implicit, always available)
- `Grep` - Content search (implicit, always available)
- `Glob` - File pattern matching (implicit, always available)

**External MCP Servers:**
- `mcp__gemini-cli__ask-gemini` - Gemini AI integration (permitted)
- `mcp__acp__Bash` - Alternative command processor (permitted)
- `mcp__acp__Edit` - Alternative edit tool (permitted)

**Custom Hooks:**
- PreToolUse hooks: Guard validation before tool execution
  - Location: `.claude/hooks/judospec/guards/`
  - Purpose: Validate agent permissions, file access, model mutations
- PostToolUse hooks: Post-processing and state updates
  - `gsd-context-monitor.js` - Context usage tracking
  - Location: `.claude/hooks/judospec/validators/`
  - Purpose: Validate agent output formats, update state files
- SessionStart hooks: Initialization
  - `gsd-check-update.js` - Check for GSD framework updates
- Stop hooks: Cleanup
  - Registry tracking: Update session metadata

**Custom Scripts:**
- `.claude/scripts/judospec_registry.py` - Change registry management
- `.claude/scripts/template_manager.py` - Template rendering for artifacts
- `.claude/scripts/get_tasks.py` - Task extraction from TASKS.md
- `.claude/scripts/parse_tasks.py` - Task parsing utilities
- `.claude/scripts/update_task_status.py` - Task status management
- `.claude/scripts/update_settings.py` - Settings file manipulation
- `.claude/scripts/update_quick_state.py` - Quick state updates
- `.claude/scripts/generate_summary.py` - Summary generation
- `.claude/scripts/manage_changelog.py` - Changelog management
- `.claude/scripts/resolve_tier.py` - Tier resolution for research

**GSD Tools:**
- `.claude/get-shit-done/bin/gsd-tools.cjs` - Centralized CLI for:
  - State management (`state load`, `state update`, `state get`)
  - Model resolution (`resolve-model`)
  - Phase operations (`phase add`, `phase insert`, `phase remove`, `phase complete`)
  - Roadmap analysis (`roadmap analyze`, `roadmap update-plan-progress`)
  - Requirements tracking (`requirements mark-complete`)
  - Milestone management (`milestone complete`)
  - Git operations (`commit`)
  - Verification (`verify-summary`, `verify-path-exists`)
  - Web search (`websearch`)

**Status Line:**
- `.claude/hooks/gsd-statusline.js` - Custom statusline showing:
  - Current model
  - Active task/phase
  - Working directory
  - Context usage (scaled to 80% limit)
  - Bridge file for context monitoring: `/tmp/claude-ctx-{session_id}.json`

## Build Tool Integration

**Maven Ecosystem:**
- Maven Central - Dependency resolution
- JUDO NG Nexus - Snapshot dependencies
- Maven wrapper - Bundled Maven version (`.mvn/wrapper/`)

**Documentation Generation:**
- AsciiDoctor (profile `generate-github-asciidoc-diagrams`)
  - Plugin: `org.asciidoctor:asciidoctor-maven-plugin:2.2.2`
  - Diagram support: PlantUML, Ditaa
  - Purpose: Generate diagrams from `.adoc` files in `.github/`

**License Management:**
- License Maven Plugin 2.0.0 (profile `update-source-code-license`)
  - License: Eclipse Public License 2.0 (EPL-2.0)
  - Auto-update file headers with license text

## Version Control Integration

**Git:**
- GitHub repository integration
- Git commands via Bash tool (permitted: `git ls-tree`)
- GSD automated commits with co-authoring:
  - Co-Author: `Claude Opus 4.6 <noreply@anthropic.com>`

**Version Strategy:**
- CI-friendly versions: `${revision}` property (1.0.0-SNAPSHOT)
- Flatten Maven Plugin ensures proper POM resolution in CI

---

*Integration audit: 2026-02-24*
