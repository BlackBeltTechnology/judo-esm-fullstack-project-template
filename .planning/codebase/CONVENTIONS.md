# Coding Conventions

**Analysis Date:** 2026-02-10

## Naming Patterns

**Files:**
- Handlebars templates: `<filename>.hbs` (e.g., `pom.xml.hbs`)
- Template fragments: `<base>.fragment.hbs` (e.g., `pom.xml.extra-plugins.fragment.hbs`)
- Python scripts: `<function>.py` (e.g., `validate-claude-entries.py`, `pretooluse-validator.py`)
- Documentation: `SKILL.md`, `README.md`, markdown files with dashes for multi-word names
- Commands: `.md.hbs` extension for orchestrator command templates
- Java classes: PascalCase (e.g., `EsmProjectHelper`, `StoredVariableHelper`)

**Functions/Methods (Java):**
- camelCase for method names: `plainName()`, `pathName()`, `filePathName()`
- Helper methods: `public static` with `@TemplateHelper` annotation for Handlebars access
- Method naming reflects transformation: `packageName()` converts FQN to package format, `modelName()` extracts model name
- Null-safe methods check for null/empty and return sensible defaults

**Variables (Java):**
- camelCase for local variables and fields
- UPPER_SNAKE_CASE for constants (e.g., `GENERATE_MODEL_MODULE`, `GENERATE_KEYCLOAK_THEME`)
- Single-letter loop variables acceptable for streams: `stream(splitted).map(s -> ...)`

**Template Variables (Handlebars):**
- camelCase for template variables: `{{ version }}`, `{{ projectName }}`, `{{ generateModelModule }}`
- Partials use path notation: `{{> pom.xml.project-definition.fragment.hbs }}`
- Condition expressions use helper functions: `#shouldGenerateAgentCli()`, `#isReact(frontend)`

**Python Hook Scripts:**
- UPPER_SNAKE_CASE for configuration lists: `BLOCKED_PATTERNS`, `ALLOWED_PATTERNS`, `PROTECTED_PATHS`
- snake_case for functions: `validate_bash_command()`, `validate_write_operation()`, `read_hook_input()`
- snake_case for variables: `file_path`, `hook_input`, `session_id`

## Code Style

**Java:**
- Source: Java 21 (maven.compiler.source=21, maven.compiler.target=21)
- Encoding: UTF-8
- Imports: Use `import static` for utility methods (e.g., `import static java.util.Arrays.stream`)
- No formatting tool configured (no checkstyle, no spotbugs in main pom)
- Javadoc: disabled (`<doclint>none</doclint>`)
- License header: EPL-2.0 with GPL-2.0 Classpath Exception alternatives (see files for full header)

**Handlebars Templates:**
- Plain text output with variable substitution
- Use conditional blocks for feature flags: `{{#if condition}}...{{/if}}` and `{{#eq variable value}}...{{/eq}}`
- Include fragments with: `{{> path/to/fragment.hbs }}`
- Comments: Use HTML-style `{{!-- comment --}}`
- Helpers invoked with `#` prefix: `{{#shouldGenerateAgentCli}}`

**Python:**
- Python 3 (shebang: `#!/usr/bin/env python3`)
- Standard library: json, sys, re, os, ast, argparse
- No external dependencies (standard library only)
- Type hints: modern syntax with `tuple[str, str | None]` (Python 3.10+)
- Module docstring at top describing purpose
- Function docstrings with parameter and return documentation

**YAML (Handlebars frontmatter):**
- Two-space indentation
- Required fields: `name`, `description`, `user-invocable`
- Optional fields: `argument-hint`, `disable-model-invocation`, `hooks`
- Boolean values: `true`/`false` (lowercase)
- Hooks structure: `hooks:` → event name → `- matcher:` → `hooks:` → `- type:` and `command:`/`prompt:`

## Import Organization

**Java:**
- Group 1: Package declaration
- Group 2: Standard Java imports
- Group 3: Third-party imports (com.github, org.springframework, etc.)
- Group 4: Project imports (hu.blackbelt)
- Group 5: Static imports at end

Example from `EsmProjectHelper.java`:
```java
package hu.blackbelt.judo.esm.fullstack.project.archetype;

import com.github.jknack.handlebars.internal.lang3.StringUtils;
import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import lombok.extern.java.Log;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;
```

**Python:**
- Standard library imports first
- Third-party imports second
- No project-local imports (single-file scripts)

Example from `validator.py`:
```python
import json
import sys
import re
import fnmatch
import ast
```

## Error Handling

**Java Patterns:**
- Check for null before operations: `if (variable == null) return defaultValue;`
- Broad exception catching for defensive operations: `try { ... } catch (Exception e) {}` with comment explaining why
- Throw `IllegalArgumentException` for invalid state combinations (e.g., conflicting configuration flags)
- Silent failures acceptable for helper methods that transform optional values

Example from `EsmProjectHelper.capitalizeEL()`:
```java
public static String capitalizeEL(String str) {
    if (str == null) {
        return null;
    }
    String retStr = str;
    try { // We can face index out of bound exception if the string is null
        retStr = str.substring(0, 1).toUpperCase() + str.substring(1);
    } catch (Exception e) {}
    return retStr;
}
```

**Python Hook Scripts:**
- Exit code 0: Success (JSON output processed normally)
- Exit code 2: Blocking error (stderr shown to Claude, action blocked)
- Other codes: Non-blocking errors (stderr in verbose mode)
- Validation errors: Collect all errors and report in list format
- JSON parse errors: Catch and output to stderr, exit appropriately

Example pattern:
```python
def output_blocking_error(message: str) -> None:
    """Output a blocking error (exit code 2)."""
    print(message, file=sys.stderr)
    sys.exit(2)
```

**Template Error Handling:**
- Conditional rendering: Use `{{#if condition}}` to avoid rendering invalid templates
- Default values via condition expressions: Use `#shouldGenerateXXX()` helpers that return defaults

## Logging

**Framework:** Lombok `@Log` annotation (wraps Java logging) in Java code

**Patterns:**
- Declare at class level: `@Log` annotation from `lombok.extern.java`
- Logger is auto-generated as `log` field
- Example usage pattern (not found in helper code, but available via annotation):
  ```java
  @Log
  public class MyClass {
      public void someMethod() {
          log.info("Processing: " + value);
      }
  }
  ```

**In Templates:**
- No logging in Handlebars templates (output-only)
- Build system handles logging via logback configuration in `logback-test.xml`

**In Python Scripts:**
- Print to stdout for JSON output (required)
- Print to stderr for errors and diagnostics: `print(message, file=sys.stderr)`
- Optional verbose logging: some scripts support `-v` flag for additional stderr output
- Avoid logging in production paths; use structured JSON output only

## Comments

**When to Comment:**
- Complex algorithms: String transformation logic with multiple regex operations
- Non-obvious null checks: Comments explain why null is safe to ignore
- Business logic: Configuration flag relationships (e.g., "conflicting with generateWebrootModule")
- Commented-out code: Only if kept for reference (e.g., profile definitions in pom.xml)

**JSDoc/Javadoc:**
- Enabled in project but javadoc generation disabled (`doclint=none`)
- Present on public methods: Parameter descriptions, return types, purpose
- Multi-line: Standard JavaDoc format with `@param`, `@return`

Example from `EsmProjectHelper.docLink()`:
```java
/**
 * Generates a documentation link that transforms based on the output context.
 *
 * When enableAgentCli=false: always returns standard markdown link
 * When enableAgentCli=true AND currentSkill is provided:
 *   - Cross-skill references become skill text references
 *   - All README.md references are transformed to SKILL.md
 * When generating to agent-docs (currentSkill is null/empty/"agent-docs"): returns standard markdown link
 *
 * @param targetPath The relative path to the target document (e.g., "../frontend/README.md")
 * @param linkText The text to display for the link
 * @param currentSkill The current skill context (e.g., "backend") or null/empty for agent-docs output
 * @return Formatted link or skill reference
 */
```

**Python Docstrings:**
- Module-level docstrings at file top: Describe overall script purpose
- Function docstrings: Parameters and return documentation
- Format: Triple-quote strings with Returns/Raises sections

Example from `validator.py`:
```python
"""
Validator hook script for docwriter skill.
Validates that command files in .claude/commands/ have required structure.
Also validates Python hook scripts and hook frontmatter in .md files.

Exit codes:
  0 - Allow (validation passed or file not applicable)
  2 - Block (validation failed, error message on stderr)
"""
```

## Function Design

**Size Guidelines (Java):**
- Single-responsibility: Each method does one transformation
- Short, focused: Helper methods typically 1-20 lines
- No side effects: Pure functions that return transformed values
- Composable: Can be chained in streams and method calls

**Parameters:**
- Accept sensible defaults: Optional parameters often checked against null in body
- String transformations: Single string input, transformed string output
- Collections: Accept Collection or specific interface (List, Set)
- Model objects: Take domain models like `Model` from ESM metamodel

**Return Values:**
- Null-safe: Methods return null if input is null (consistent behavior)
- Collections: Return List/Collection for flexibility
- Strings: Return transformed strings with safe fallback to original
- Booleans: Return Boolean for three-state logic (true/false/null)

Example from `StoredVariableHelper.shouldGenerateXXX()`:
```java
public static synchronized Boolean shouldGenerateE2EModule() {
    if (ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE) == null) {
        return false;  // Default: false
    }
    return Boolean.parseBoolean((String) ThreadLocalContextHolder.getVariable(GENERATE_E2E_MODULE));
}
```

## Module Design

**Java Exports (Helper Classes):**
- Public static methods only (no instance methods)
- All helper methods available to templates
- Use annotations to mark helpers: `@TemplateHelper`, `@ContextAccessor`
- Extend `StaticMethodValueResolver` for integration with template engine

**Template Fragments:**
- Partial files (`.fragment.hbs`) are included, not executed directly
- Include path uses angle-bracket syntax: `{{> path/to/file.hbs }}`
- Fragments contain reusable XML/configuration blocks

**Python Modules:**
- Single-file scripts (no imports of other project modules)
- Self-contained validation logic
- Export via exit codes and stderr/stdout, not module exports

**Barrel Files:**
- Not applicable (Java helpers are loaded by framework)
- Templates included explicitly with full paths

## Template Registration

**Location:** `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml`

**Pattern:**
```yaml
- name: <output-name>
  pathExpression: "'<output-path>'"
  templateName: <template-file-with-.hbs>
  actorTypeBased: false
  copy: [true|false]                    # If true, file is copied verbatim
  permission: [rwxrwx---|...]           # Optional file permissions
  conditionExpression: "#shouldGenerateXXX()"  # Optional: render only if condition true
```

**Naming Convention:**
- `name`: matches the output file path (without .hbs)
- `pathExpression`: quoted path string: `"'path/to/file'"`
- `templateName`: the source template file including `.hbs`
- Template files stored in `src/main/resources/`
- Condition expressions use helper functions from `StoredVariableHelper`

---

*Convention analysis: 2026-02-10*
