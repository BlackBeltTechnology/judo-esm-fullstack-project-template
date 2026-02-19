# Testing Patterns

**Analysis Date:** 2026-02-13

## Test Framework

**Runner:**
- Maven Surefire Plugin
- Config: `pom.xml` (Maven lifecycle)

**Build Commands:**
```bash
mvn clean test              # Run all tests
mvn clean install           # Build + test full project
mvn test -pl module-name    # Test specific module
```

## Test File Organization

**Location:**
- Standard Maven structure: `src/test/java/` parallel to `src/main/java/`
- Template tests: `judo-esm-fullstack-project-template-test/`

**Naming:**
- Pattern: `*Test.java` (Maven Surefire convention)
- Co-located with main code in module structure

**Structure:**
```
judo-esm-fullstack-project-template/
├── judo-esm-fullstack-project-template-common/
│   ├── src/main/java/
│   └── src/test/java/
├── judo-esm-fullstack-project-template-root/
│   └── src/main/resources/  # Template files (.hbs)
└── judo-esm-fullstack-project-template-test/
    └── src/test/java/       # Template generation tests
```

## Template System Testing

**Framework:**
- Maven archetype testing (doctester pattern)
- Generates consumer project from template, validates output

**Test Pattern:**
```xml
<!-- pom.xml test configuration -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <includes>
            <include>**/*Test.java</include>
        </includes>
    </configuration>
</plugin>
```

**Validation Approach:**
1. Generate project from template (archetype execution)
2. Verify generated files exist in `target/test-classes/`
3. Check file structure matches expectations
4. Validate template variable substitution

**Test Output Location:**
- Generated projects: `judo-esm-fullstack-project-template-test/target/test-classes/esm/root/`
- Build artifacts: `target/` directories (Maven convention)

## Hook Validation

**Format-Agent-Decision Hook:**
- File: `.claude/hooks/judospec/decisions/format-agent-decision.py`
- Type: SubagentStop hook (fail-open validator)
- Purpose: Validates agent XML output against expected schema

**Validation Pattern:**
```python
# 1. Parse expected fields from CLI argument
expected_fields = parse_args()  # From --output-fields

# 2. Find agent XML in transcript JSONL
xml_output = find_agent_xml(transcript_path)

# 3. Validate field presence
warnings = validate_xml(xml_output, expected_fields)

# 4. Output warnings to orchestrator (never blocks)
if warnings:
    print(json.dumps({"systemMessage": format_warnings_xml(warnings)}))
sys.exit(0)  # Always exit 0, fail-open
```

**Key Validation Checks:**
- XML root element is `<agent_result>`
- All expected fields present as direct children
- NO type checking, NO enum validation, NO internal structure checks
- Only presence validation

**Common Expected Fields:**
```bash
# Backend developer
--output-fields "agent,status,artifacts,reason,task_id,files_modified"

# Model designer
--output-fields "agent,status,artifacts,reason,task_id,files_modified,affected_models"

# Verifier
--output-fields "agent,status,reason,verification_results"
```

## Guard Hook Testing

**Pattern:** Guard hooks are fail-closed, tested via boundary conditions

**Test Scenarios:**
```python
# .model file protection (guard_common.py)
# - Read .model file → BLOCKED
# - Write .model file → BLOCKED
# - Grep content mode on .model → BLOCKED
# - Grep files_with_matches on .model → ALLOWED
# - Bash cat *.model → BLOCKED
# - Bash ls *.model → ALLOWED

# Shell metacharacter rejection
# - Command with semicolon → BLOCKED
# - Command with && → BLOCKED
# - Command with $() → BLOCKED
# - Simple command → ALLOWED

# Supervision level enforcement
# - Level 0, any tool → ALLOWED
# - Level 2, Write/Edit/Bash → BLOCKED
# - Level 2, Read/Glob → ALLOWED
# - Level 3, any tool → BLOCKED
```

**Guard Hook Structure:**
```python
def main():
    # Parse input (fail-closed on error)
    input_data = parse_hook_input()  # Blocks if JSON invalid
    tool_name, tool_input = validate_required_fields(input_data)

    # Apply checks
    check_supervision(tool_name)  # Blocks at high supervision levels
    check_model_file_access(tool_name, tool_input)  # Blocks .model access

    # Allow if all checks pass
    allow_response()  # sys.exit(0)
```

## E2E Testing Patterns

**Auto-Detection Logic:**
- Orchestrator detects frontend changes via `judo-frontend-developer` task completion
- Triggers E2E test dispatch after wave loop completes
- Backend pre-flight check before E2E: build + start verification

**E2E Test Flow:**
```bash
# 1. Backend pre-flight (conditional)
./judo.sh build   # If T-FINALIZE not present
./judo.sh start   # Always check backend starts

# 2. Dispatch E2E agent
Task: judo-e2e-testing
Prompt: "Execute E2E tests for change: <change-id>"

# 3. Parse E2E result
<agent_result>
  <status>complete|error</status>
  <test_results>
    <passed>N</passed>
    <failed>M</failed>
    <skipped>K</skipped>
  </test_results>
  <failures>M</failures>  # If > 0, route to backpropagation
  <components_tested>list</components_tested>
</agent_result>
```

**E2E Failure Handling:**
- Failures DO NOT block pipeline
- Route to backpropagation (judo-change-backpropagator) for fix tasks
- Max 3 retry cycles

## Integration Testing (JUDO Backend)

**Framework:**
- Custom `@JudoTest` annotation
- OSGi container for service injection
- ReferenceInjector for DAO access

**Test Structure:**
```java
@JudoTest
public class CreateOrderTest {
    @Inject
    private OrderDao orderDao;

    @Test
    public void testCreateOrder() {
        // Arrange
        OrderMask mask = OrderMask.builder()
            .allAttributes()
            .build();

        // Act
        Order order = orderDao.create(/* ... */);

        // Assert
        assertNotNull(order);
        assertEquals(expectedTotal, order.getTotal());
    }
}
```

**Test Data:**
- Created via DAOs in test setup
- Masks define which fields to load/create
- No fixture files detected in templates

## Coverage

**Requirements:** Not enforced (no coverage plugin configuration detected)

**View Coverage:**
- No coverage reporting configured in Maven pom.xml
- Would require JaCoCo or similar plugin

## Test Types

**Unit Tests:**
- Not explicitly present (template is an archetype, not application code)
- Application tests would be in generated consumer projects

**Integration Tests:**
- JUDO backend integration tests with `@JudoTest`
- Full OSGi container lifecycle

**Template Generation Tests:**
- Validate archetype output via Maven test framework
- Check generated file structure and variable substitution

**Hook Tests:**
- Manual/script-based testing (no formal test suite detected)
- Validators are fail-open (warnings only)
- Guards are fail-closed (block on errors)

## Common Patterns

**Maven Test Execution:**
```bash
# Full build with tests
mvn clean install

# Test single module
mvn test -pl judo-esm-fullstack-project-template-common

# Skip tests (for fast builds)
mvn clean install -DskipTests

# Verbose test output
mvn test -X
```

**Hook Testing (manual):**
```bash
# Test a guard hook
echo '{"tool_name":"Read","tool_input":{"file_path":"model.model"}}' | \
  python3 .claude/hooks/judospec/guards/model-designer-guard.py
# Expected: Exit code 2, stderr with block message

# Test a tracker hook
echo '{"tool_name":"Write","tool_input":{"file_path":"test.java"},"session_id":"123"}' | \
  python3 .claude/hooks/judospec/registry/track_files.py
# Expected: Exit code 0, silent success
```

**XML Validation Testing:**
```bash
# Test format-agent-decision.py
echo '{"agent_type":"judo-backend-developer","agent_transcript_path":"transcript.jsonl"}' | \
  python3 .claude/hooks/judospec/decisions/format-agent-decision.py \
    --output-fields "agent,status,reason"
# Expected: Exit code 0, warnings if fields missing
```

## Test Organization Best Practices

**Template Testing:**
1. Define test archetype properties in pom.xml
2. Execute archetype generation in test phase
3. Verify generated files via assertions
4. Clean up test output in target/

**Hook Testing:**
1. Unit test individual validation functions
2. Integration test with sample stdin JSON
3. Verify exit codes and stderr/stdout
4. Test both success and failure paths

**Agent Testing:**
1. Validation via format-agent-decision.py hook
2. Schema enforcement through --output-fields
3. Orchestrator integration tests (full workflow)
4. Manual smoke testing of agent dispatch

---

*Testing analysis: 2026-02-13*
