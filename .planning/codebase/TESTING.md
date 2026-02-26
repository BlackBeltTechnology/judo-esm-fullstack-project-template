# Testing Patterns

**Analysis Date:** 2026-02-24

## Test Framework

**Runner:**
- Maven Surefire Plugin 3.5.1
- Config: `pom.xml` (properties: `<surefire-version>3.5.1</surefire-version>`)

**Assertion Library:**
- JUnit (implied by Maven Surefire configuration)

**Run Commands:**
```bash
mvn clean test              # Run all tests
mvn clean install          # Build + test
mvn clean install -DskipTests  # Skip tests
```

## Test File Organization

**Location:**
- Separate test module: `judo-esm-fullstack-project-template-test/`
- Integration tests for generated project validation
- No unit test files found in codebase (template-focused project)

**Naming:**
- Pattern: Not detected (test module exists but files not examined in detail)

**Structure:**
```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-test/
│   ├── pom.xml                  # Test module configuration
│   └── src/test/java/           # (Test sources location)
└── pom.xml                      # Root POM with test configuration
```

## Test Structure

**Suite Organization:**
Not applicable - This is a template project focused on code generation. Testing strategy:

1. **Template Build Verification:** Maven build ensures all `.hbs` templates compile
2. **Helper Method Verification:** Java compilation validates helper method signatures
3. **Integration Testing:** Test module validates generated project output

**Patterns:**
- Build-time validation: Templates must parse during `mvn install`
- No runtime unit tests for helpers (static utility methods)
- Consumer project testing: Generated projects have their own test infrastructure

## Mocking

**Framework:** Not applicable

**Patterns:**
Not used in this template project. The repository generates test infrastructure for consumer projects.

**What to Mock:**
Not applicable - template-focused repository

**What NOT to Mock:**
Not applicable

## Fixtures and Factories

**Test Data:**
Not detected - Test module focuses on integration testing of generated output

**Location:**
- Test module: `judo-esm-fullstack-project-template-test/`
- Test resources: Standard Maven `src/test/resources/` structure

## Coverage

**Requirements:** Not enforced

**View Coverage:**
```bash
# Jacoco plugin configured but not enforced
mvn clean test jacoco:report
```

**Configuration:**
- Plugin: Jacoco 0.8.12
- Properties: `<jacoco.version>0.8.12</jacoco.version>`
- Sonar integration: `<sonar.java.coveragePlugin>jacoco</sonar.java.coveragePlugin>`

## Test Types

**Unit Tests:**
- Not applicable for template project
- Helper methods are static utilities (no state, minimal logic)
- Template syntax validated at build time

**Integration Tests:**
- Module: `judo-esm-fullstack-project-template-test/`
- Purpose: Validate generated project structure and content
- Approach: Generate test project, verify output matches expectations

**E2E Tests:**
- Not applicable
- Consumer projects generated from this template have their own E2E testing infrastructure

## Testing Philosophy

This repository follows a **template validation** approach rather than traditional unit testing:

1. **Build-Time Validation:**
   - Maven build fails if templates have syntax errors
   - Handlebars compilation during `mvn install`
   - Java helper class compilation ensures type safety

2. **Integration Testing:**
   - Test module generates sample projects
   - Validates output structure, content, configuration
   - Ensures template registry (`fullstack-project.yaml`) is correct

3. **Consumer Project Testing:**
   - Generated projects include full testing infrastructure
   - Frontend: Jest/Vitest (React component testing)
   - Backend: JUnit (Java service testing)
   - E2E: Playwright/Cypress (configured in generated output)

## Testing Template Changes

**Workflow:**
1. Modify template file: `judo-esm-fullstack-project-template-root/src/main/resources/*.hbs`
2. Build template: `mvn clean install`
3. Test in consumer project:
   - Create test project with `judo-esm-generator-maven-plugin`
   - Verify generated output
   - Run consumer project's test suite
4. Iterate until correct

**Validation Checklist:**
- [ ] Template builds without errors
- [ ] Generated file has correct content
- [ ] Helper methods accessible in templates
- [ ] Template registry entry correct
- [ ] Consumer project tests pass

## Common Testing Patterns

**Template Helper Testing:**
Manual verification via consumer project generation. Example:
```java
// Helper method in EsmProjectHelper.java
public static String plainName(String input) {
    return input.replaceAll("[^\\.A-Za-z0-9_]", "_").toLowerCase();
}
```

Used in template:
```handlebars
{{! pom.xml.hbs }}
<artifactId>{{ plainName model.name }}</artifactId>
```

Verified by:
1. Building template: `mvn clean install`
2. Generating test project
3. Inspecting output: `test-project/pom.xml`

**Hook Testing:**
Python hooks in generated projects (`.claude/hooks/`) are tested via:
- Syntax validation: `python3 -m py_compile script.py`
- Integration testing: Run hook in test environment with mock stdin
- Consumer project validation: Generate project, verify hooks fire correctly

**Agent/Command Testing:**
Claude Code agents and commands (`.claude/agents/*.md`, `.claude/commands/gsd/*.md`) are tested via:
- Markdown syntax validation (build-time)
- YAML frontmatter parsing
- Integration testing in generated projects

## Debugging Tests

**Maven Debug:**
```bash
mvn clean test -X              # Debug output
mvn clean test -Dtest=TestName # Run specific test
```

**Verbose Output:**
- Surefire reports: `target/surefire-reports/`
- Logback configuration: `logback-test.xml`
- Log location: `${maven.multiModuleProjectDirectory}/logback-test.xml`

**Common Issues:**
- Template syntax errors: Check Maven build output for Handlebars errors
- Helper method not found: Verify `@TemplateHelper` annotation and `public static` signature
- Template not generated: Check `fullstack-project.yaml` registration

## Continuous Integration

**Configuration:**
- Maven enforcer: Minimum Maven version 3.9.4
- Java version: 21 (enforced in POM)
- Profiles: `sign-artifacts`, `release-*` for deployment

**CI Workflow:**
```bash
# Standard CI build
mvn clean install

# Release build with signing
mvn clean install -Psign-artifacts

# Deployment
mvn clean deploy -Prelease-judong
mvn clean deploy -Prelease-central
```

---

*Testing analysis: 2026-02-24*
