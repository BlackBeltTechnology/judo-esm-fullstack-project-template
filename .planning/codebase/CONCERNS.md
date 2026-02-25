# Codebase Concerns

**Analysis Date:** 2026-02-24

## Tech Debt

### Template Registry Fragmentation
- Issue: 1,336 line `fullstack-project.yaml` is the single source of truth for 533+ templates with manual registration
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- Impact: High risk of registration errors; missing `conditionExpression: "#shouldGenerateAgentCli()"` on new templates causes silent failures in consumer projects; tedious manual maintenance
- Fix approach: Create schema validation for YAML entries; consider auto-discovery for templates in standard directories; add pre-commit hook to validate template paths exist

### Deprecated Helper Method Still In Use
- Issue: `@Deprecated` annotation on `fqClass()` method without migration path documented
- Files: `judo-esm-fullstack-project-template-common/src/main/java/hu/blackbelt/judo/esm/fullstack/project/archetype/EsmProjectHelper.java:107`
- Impact: Templates may still call deprecated method; no clear alternative documented
- Trigger: New templates copy patterns from old ones
- Workaround: Method still functional but marked deprecated
- Fix approach: Audit all `.hbs` files for `fqClass` usage; document replacement method; create migration guide; remove deprecation once migrated

### Hook System Matcher Gaps
- Issue: Hook `matcher:` regex only fires for matching tools — dead code in hooks for unmatched tools is silent
- Files: Template hooks in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/*.py.hbs`, `.claude/settings.json`
- Impact: Guards written for Bash won't fire if matcher only specifies Write; debugging why hooks don't run is time-consuming
- Trigger: Developer writes hook logic without testing matcher coverage
- Workaround: Memory document notes: "Hook matchers only fire for matching tools — dead code in hooks for unmatched tools is a common gap"
- Fix approach: Add hook testing framework; create linter to detect unmatched tool logic in hooks; document matcher requirements in hook templates

### Exception Swallowing in Python Hooks
- Issue: 73 try/except blocks found in 24 Python hook templates, many with bare `except:` or `except Exception: pass`
- Files: All `.py.hbs` files in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/` and `.claude/hooks/`
- Impact: Failures fail silently; debugging hook issues requires adding manual logging; hard to trace why expected behavior doesn't happen
- Trigger: Any error in hook logic (JSON parsing, file I/O, registry calls)
- Workaround: Developers add print statements to stderr manually
- Fix approach: Standardize error logging pattern; create hook test suite; require stderr logging on all caught exceptions; add hook debug mode

### Agent Documentation Sprawl
- Issue: 11 large agent files (6KB-38KB each) with embedded procedural logic mixed with documentation
- Files: `.claude/agents/gsd-*.md` (largest: `gsd-planner.md` 38KB, `gsd-debugger.md` 36KB)
- Impact: Changes to workflow require editing multiple agent files; version skew between agents; hard to find canonical process
- Trigger: Adding new feature requires updating 5+ agent files
- Fix approach: Extract common procedures to shared reference docs; reduce agent files to role/interface definitions; create workflow DAG documentation

### SNAPSHOT Dependency Pins
- Issue: Production templates depend on timestamped SNAPSHOT versions of JUDO platform components
- Files: `pom.xml:49-51` (`judo-generator-commons-version`, `judo-meta-esm-version`, `judo-tatami-version`)
- Impact: Builds may break if SNAPSHOT artifacts are deleted from repository; non-reproducible builds; version updates require manual coordination
- Trigger: SNAPSHOT artifacts aged out of Nexus
- Workaround: SNAPSHOTs are timestamped (e.g., `1.2.0.20260202_144251_87ad4b26_develop`)
- Fix approach: Migrate to release versions or use ranges; automate dependency updates; document SNAPSHOT rotation policy

## Known Bugs

### Build Command Blocking Not Applied Universally
- Issue: Recent commit `0ea5f36` added "explicit build command blocking to researcher guard hooks" but this was a targeted fix
- Files: Guard hooks in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/`
- Symptoms: Some agents may still attempt direct builds when they should delegate to verifier
- Trigger: Agent calls `mvn clean install` or `./judo.sh build` directly
- Workaround: Added guards to researcher hooks specifically
- Fix needed: Audit all agent templates for build command usage; ensure delegation pattern is enforced

### Registry State Transitions Unreliable via Hooks
- Issue: Memory document states "Never use hooks for registry state transitions — hook-based phase changes don't work reliably"
- Files: Previous implementations in deleted hooks (`lifecycle/archive_change.py.hbs`, `lifecycle/phase_complete.py.hbs`)
- Symptoms: Phase transitions executed via hooks would occasionally fail silently or execute out of order
- Trigger: Hook execution timing, concurrent state changes
- Workaround: All judospec commands now use inline `judospec_registry.py update-phase` script calls
- Fix needed: Document this constraint in hook development guide; add check to prevent registry mutations in hooks

### File-Based Logging Removed Without Replacement
- Issue: Commit `85ab170` removed file-based logging from mermaid hooks and registry module
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/*.py.hbs`, `judospec_registry.py.hbs`
- Symptoms: Debugging these components now requires modifying code to add print statements
- Trigger: Hook failures in production
- Workaround: Developers add temporary logging and rebuild
- Fix needed: Add standardized stderr logging framework; support DEBUG environment variable

### Mermaid Whole Model `-q` Flag Bug
- Issue: Fixed in commit `32cac81` — `-q` flag bug in `whole-model.py` caused silent failures
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/mermaid/whole_model.py.hbs`
- Symptoms: Model diagram generation would fail without error message
- Trigger: Using quiet flag with specific model structures
- Workaround: Error logging was added
- Status: Fixed but indicates fragility in CLI argument handling

## Security Considerations

### Template Injection Risk
- Risk: Handlebars templates with user-controlled model inputs could inject malicious code into generated projects
- Files: All 533 `.hbs` templates in `judo-esm-fullstack-project-template-root/src/main/resources/`
- Current mitigation: None documented; assumes model inputs are trusted
- Recommendations: Document input sanitization requirements; add template linting for dangerous patterns; consider sandboxed template rendering in test suite

### SNAPSHOT Artifact Supply Chain
- Risk: SNAPSHOT dependencies could be replaced with malicious versions in Maven repository
- Files: `pom.xml` SNAPSHOT version properties
- Current mitigation: Using timestamped SNAPSHOTs provides some protection
- Recommendations: Pin to checksums; use release versions; implement artifact signing verification

### Secret Leakage in Templates
- Risk: Template-generated `.env` or config files could contain hardcoded secrets if template variables aren't properly scoped
- Files: Templates generating environment files (e.g., `judo-karaf.env.hbs`, `compose-*.properties`)
- Current mitigation: Templates use placeholder patterns
- Recommendations: Audit generated projects for secret leakage; add validation that no literal credentials appear in templates

## Performance Bottlenecks

### Full Template Registry Parse on Every Build
- Problem: 1,336 line YAML file parsed on every Maven build
- Files: `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`
- Cause: No caching mechanism for template registry
- Improvement path: Profile build times; consider template registry compilation step; cache parsed YAML

### 533 Template Files Copied/Processed Per Generation
- Problem: Large template count increases generation time for consumer projects
- Files: All `.hbs` files across repository
- Cause: No incremental generation; all templates processed even if model hasn't changed
- Improvement path: Implement template-level change detection; skip unchanged templates; parallelize template rendering

### Serial Template Processing
- Problem: Templates appear to be processed sequentially
- Files: Maven archetype generation logic
- Cause: Default JUDO generator behavior
- Improvement path: Profile generation; add parallel template rendering; batch I/O operations

## Fragile Areas

### Template Condition Expressions
- Files: Entries in `fullstack-project.yaml` with `conditionExpression` (e.g., line 90: `conditionExpression: "#shouldGenerateAgentCli()"`)
- Why fragile: Conditional logic uses string-based expression language; typos or missing helper methods cause silent skip
- Safe modification: Always test with both `enableAgentCli=true` and `enableAgentCli=false` consumer projects
- Test coverage: No automated tests for condition expression evaluation

### Python Hook Templates with Handlebars Escaping
- Files: All `.py.hbs` files in `.claude/hooks/` and `.claude/scripts/`
- Why fragile: Python f-strings, JSON, and Handlebars syntax all use `{}` braces; escaping conflicts common
- Safe modification: Test template rendering manually; check that `{{model.name}}` doesn't conflict with Python dictionaries
- Test coverage: No syntax validation in CI

### Multi-Layer Build Dependencies
- Files: `judo-esm-fullstack-project-template-common/pom.xml`, `judo-esm-fullstack-project-template-root/pom.xml`
- Why fragile: Common module must be built before root; changes to helper methods require two-stage build
- Safe modification: Always `cd judo-esm-fullstack-project-template-common && mvn clean install` before building root
- Test coverage: Partial — test module exists but doesn't catch all integration issues

### Generated Project Hook Registration
- Files: `.claude/settings.json.hbs` template in resources
- Why fragile: Hook paths are hardcoded; file moves break all hooks in consumer projects; no validation that hook files exist
- Safe modification: Test in generated project; check all hook paths resolve; verify matcher regex works
- Test coverage: No automated hook execution tests

## Scaling Limits

### Template Registry Manual Maintenance
- Current capacity: 533 templates, 1,336 YAML lines
- Limit: Human error rate increases linearly with template count; 1000+ templates likely unmaintainable manually
- Scaling path: Auto-discovery; schema validation; template grouping/namespacing

### Agent File Size
- Current capacity: Largest agent `gsd-planner.md` at 38KB (1,194 lines)
- Limit: LLM context limits; agent files become too large to reason about above ~50KB
- Scaling path: Modularize agent procedures; use dynamic context injection; split mega-agents into role-specific sub-agents

### Hook Execution Overhead
- Current capacity: ~35 Python hook templates registered in consumer projects
- Limit: Each hook adds latency to tool execution; 100+ hooks would noticeably slow Claude interactions
- Scaling path: Batch hook execution; async hooks; hook priority system

## Dependencies at Risk

### Handlebars Template Engine 4.1.2
- Risk: Version from 2017; no updates since then; potential security issues in template parser
- Impact: Core template rendering could break; security vulnerabilities unpatched
- Migration plan: Evaluate migration to Handlebars 4.3.x or alternative (Mustache, Thymeleaf); requires compatibility testing

### Lombok 1.18.34
- Risk: IDE compatibility issues; generates code at compile time which complicates debugging
- Impact: Helper class development requires delombok step; not all IDEs handle Lombok correctly
- Migration plan: Consider manual getter/setter/builder implementations; reduces magic but improves transparency

### JUDO Platform SNAPSHOTs
- Risk: Dependent on external SNAPSHOT artifacts that may be deleted or changed
- Impact: Builds break if SNAPSHOTs unavailable; version drift between components
- Migration plan: Coordinate JUDO platform releases; pin to stable versions; document compatibility matrix

## Missing Critical Features

### Template Validation Framework
- Problem: No automated validation that templates produce valid output
- Blocks: Catching template syntax errors before consumer project generation; ensuring all condition expressions work
- Priority: High — current manual testing is time-consuming and error-prone

### Hook Testing Infrastructure
- Problem: No test framework for Python hooks; all testing is manual in consumer projects
- Blocks: Confident hook refactoring; catching matcher gaps; ensuring error handling works
- Priority: High — hooks are critical for judospec workflow

### Template Change Impact Analysis
- Problem: No tooling to determine which templates are affected by helper method changes
- Blocks: Safe refactoring of `EsmProjectHelper` methods; understanding blast radius of changes
- Priority: Medium — manual grep works but is tedious

### Consumer Project Regression Tests
- Problem: Test module exists but doesn't validate generated project builds/runs
- Blocks: Catching breaking changes before release; ensuring template changes don't break downstream
- Priority: High — currently relying on manual testing in consumer projects

## Test Coverage Gaps

### Template Rendering Tests
- What's not tested: Individual template rendering with various model inputs; condition expression evaluation; permission bits
- Files: All 533 `.hbs` files
- Risk: Template changes could break generation silently; only discovered when consumer project is generated
- Priority: High

### Python Hook Execution
- What's not tested: Hook stdin/stdout protocol; error handling; JSON schema compliance; matcher regex correctness
- Files: All `.py.hbs` hook templates
- Risk: Hook failures in production are silent; debugging requires reproducing in consumer project
- Priority: High

### Helper Method Template Usage
- What's not tested: Which templates use which helper methods; output correctness across edge cases
- Files: `EsmProjectHelper.java:311`, `StoredVariableHelper.java:201`
- Risk: Refactoring helper methods could break unknown templates
- Priority: Medium

### Multi-Module Build Order
- What's not tested: Failures when building modules out of order; missing dependency declarations
- Files: Root `pom.xml` module declarations
- Risk: New developers may build incorrectly; CI could fail on clean checkout
- Priority: Low — documentation exists in AGENTS.md

### Generated Project Integration
- What's not tested: Whether generated projects build successfully; runtime behavior; integration test execution
- Files: `judo-esm-fullstack-project-template-test/` module
- Risk: Breaking changes to templates only discovered in production use
- Priority: High — this is the ultimate deliverable

### GSD Command Integration
- What's not tested: GSD agent execution in context of generated projects; workflow completeness; hook interactions
- Files: `.claude/agents/gsd-*.md`, `.claude/commands/gsd/*.md`
- Risk: GSD workflow could break for specific project types; only tested manually
- Priority: Medium — GSD is developer tooling, not runtime

---

*Concerns audit: 2026-02-24*
