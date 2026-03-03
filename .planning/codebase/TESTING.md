# Testing Patterns

**Analysis Date:** 2026-02-26

## Test Framework

**Runner:**
- Maven Surefire Plugin 3.5.1
- Config: `pom.xml` (root and module-level)
- Test resources: `logback-test.xml` for logging during tests

**Assertion Library:**
- JUnit (inferred from Surefire usage)
- Version managed through Maven parent POM

**Run Commands:**
```bash
mvn clean test                          # Run all tests
mvn clean test -pl <module>             # Run tests for specific module
mvn clean install -DskipTests           # Build without running tests
mvn clean test -Dtest=ClassName         # Run specific test class
```

## Test File Organization

**Location:**
- Tests live in `<module>/src/test/java/` directory structure
- Test resources in `<module>/src/test/resources/`
- Generated test artifacts in `<module>/target/test-classes/`

**Naming:**
- Pattern: `*Test.java` (standard JUnit convention)
- No test files currently present in source (template project generates tests in consumer apps)

**Structure:**
```
judo-esm-fullstack-project-template-test/
├── pom.xml                              # Test module configuration
├── target/
│   └── test-classes/
│       └── esm/
│           └── root/                    # Generated test project
│               ├── agent-docs/
│               ├── .claude/
│               └── openspec/
```

## Test Structure

**Suite Organization:**
- Test module: `judo-esm-fullstack-project-template-test`
- Purpose: End-to-end validation of template generation
- Configuration via Maven plugin executions

**Build-Time Testing:**
```xml
<plugin>
    <groupId>hu.blackbelt.judo.meta</groupId>
    <artifactId>judo-esm-generator-maven-plugin</artifactId>
    <version>${judo-meta-esm-version}</version>
    <configuration>
        <esm>mvn:hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model.northwind</esm>
        <contextAccessor>hu.blackbelt.judo.esm.fullstack.project.archetype.StoredVariableHelper</contextAccessor>
        <templateParameters>
            <artifactId>${project.artifactId}.itest.northwind</artifactId>
            <type>fullstack-project</type>
            <validateModels>false</validateModels>
        </templateParameters>
    </configuration>
</plugin>
```

**Patterns:**
- Template generation testing: Execute generator with test model (Northwind ESM)
- Validate output structure and artifacts
- Test helper methods indirectly through template rendering

## Mocking

**Framework:**
- Not explicitly configured (no Mockito or equivalent in POMs)

**Patterns:**
- Template testing uses real ESM models (`judo-tatami-northwind-esm`)
- Integration-style testing preferred over unit + mocking

**What to Mock:**
- Not applicable (no mocking framework detected)

**What NOT to Mock:**
- ESM models: Use real test models from `judo-tatami` artifacts
- Template engine: Use actual Handlebars rendering
- Helper methods: Test with real implementations

## Fixtures and Factories

**Test Data:**
- ESM model fixtures: Northwind model from Maven artifact
- Location: `mvn:hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.esm.model.northwind:${judo-meta-esm-version}!northwind-esm.model`

**Template Parameters:**
```xml
<templateParameters>
    <groupId>${project.groupId}</groupId>
    <artifactId>${project.artifactId}.itest.northwind</artifactId>
    <version>${project.version}</version>
    <modelGroupId>hu.blackbelt.judo.tatami</modelGroupId>
    <modelArtifactId>judo-tatami-northwind-esm</modelArtifactId>
    <modelVersion>${judo-tatami-version}</modelVersion>
    <sqlDialects>hsqldb</sqlDialects>
    <frontendType>${frontendType}</frontendType>
    <generateInterceptorModule>true</generateInterceptorModule>
    <generateE2eModule>true</generateE2eModule>
</templateParameters>
```

**Location:**
- Test parameters defined in `judo-esm-fullstack-project-template-test/pom.xml`
- Generated output in `target/test-classes/esm/root/`

## Coverage

**Requirements:**
- Jacoco plugin version: 0.8.12
- SonarQube integration enabled
- Coverage plugin: `sonar.java.coveragePlugin=jacoco`
- Target not explicitly set (no minimum threshold enforced)

**View Coverage:**
```bash
mvn clean test jacoco:report          # Generate coverage report
open target/site/jacoco/index.html    # View HTML report (on Mac)
```

**Configuration:**
```xml
<sonar.java.coveragePlugin>jacoco</sonar.java.coveragePlugin>
<sonar.language>java</sonar.language>
<sonar.java.source>${maven.compiler.source}</sonar.java.source>
```

## Test Types

**Unit Tests:**
- Scope: Individual helper methods (e.g., `EsmProjectHelper.plainName()`, `StoredVariableHelper.shouldGenerateE2EModule()`)
- Approach: Not explicitly present (testing via integration)

**Integration Tests:**
- Scope: Full template generation from ESM model to project structure
- Approach: Maven plugin execution during test phase
- Test model: Northwind ESM (business domain model)
- Output validation: Generated files in `target/test-classes/`

**E2E Tests:**
- Framework: Generated consumer projects include E2E module (when `generateE2eModule=true`)
- Consumer project concern, not template testing

## Common Patterns

**Template Generation Testing:**
```xml
<execution>
    <id>generate-test-project</id>
    <phase>generate-test-resources</phase>
    <goals>
        <goal>generate</goal>
    </goals>
    <configuration>
        <esm>mvn:path:to:model</esm>
        <templateParameters>
            <!-- Test parameters -->
        </templateParameters>
    </configuration>
</execution>
```

**Helper Method Testing:**
- Test indirectly through template rendering
- Validate output contains expected transformations
- Example: `EsmProjectHelper.pathName("Test::Class")` → verify `test__class` appears in generated files

**Validation Script Testing:**
```python
# Python validator scripts include self-contained test logic
def main():
    file_path = parse_hook_input()
    if file_path is None:
        sys.exit(0)

    errors = validate_command_file(file_path)
    if errors:
        print(format_error_message(file_path, errors), file=sys.stderr)
        sys.exit(2)
    sys.exit(0)
```

**Build Verification:**
```bash
# Full build with tests
mvn clean install

# Verify test output structure
ls -la judo-esm-fullstack-project-template-test/target/test-classes/esm/root/

# Check generated project validity (consumer project can build)
cd judo-esm-fullstack-project-template-test/target/test-classes/esm/root/
mvn clean verify
```

## Test Configuration

**Logback Test Config:**
- Location: `${maven.multiModuleProjectDirectory}/logback-test.xml`
- Purpose: Control logging verbosity during test execution
- Version: Logback 1.5.12

**Surefire Configuration:**
- System property for logback: `<logback-test-config>${maven.multiModuleProjectDirectory}/logback-test.xml</logback-test-config>`
- Version: 3.5.1

## Special Testing Considerations

**Template Testing Strategy:**
1. Define test ESM model (use existing Northwind model)
2. Configure generator plugin with test parameters
3. Execute during `generate-test-resources` phase
4. Validate output structure and content
5. Optionally: Build generated project to verify it compiles

**Helper Method Validation:**
- Use `@TemplateHelper` annotation for Handlebars exposure
- Test via template rendering, not direct JUnit tests
- Validate output files contain expected transformations

**Python Validator Testing:**
- Run validator scripts with test input via stdin
- Check exit codes: 0 (pass), 2 (fail)
- Verify error messages on stderr

**No Traditional Unit Tests:**
This is a code generation template project. Testing focuses on:
- Template rendering correctness
- Generated project structure
- Helper method transformations (tested via generation)
- Validator script behavior (exit codes + stderr)

---

*Testing analysis: 2026-02-26*
