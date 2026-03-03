# Coding Conventions

**Analysis Date:** 2026-02-26

## Naming Patterns

**Files:**
- Java classes: `PascalCase.java` (e.g., `EsmProjectHelper.java`, `StoredVariableHelper.java`)
- Handlebars templates: `kebab-case.hbs` or `PascalCase.hbs` (e.g., `pom.xml.hbs`, `AGENTS.md.hbs`)
- Python scripts: `snake_case.py` (e.g., `validate-claude-entries.py`, `pretooluse-validator.py`)
- Markdown documentation: `UPPERCASE.md` for root docs (e.g., `AGENTS.md`, `CLAUDE.md`), `kebab-case.md` for skills (e.g., `propose.md`, `apply.md`)
- Template fragments: `base-name.fragment-purpose.fragment.hbs` (e.g., `pom.xml.extra-plugins.fragment.hbs`)

**Functions/Methods:**
- Java: `camelCase` (e.g., `plainName()`, `pathName()`, `shouldGenerateE2EModule()`)
- Python: `snake_case` (e.g., `read_hook_input()`, `validate_bash_command()`, `parse_hook_input()`)

**Variables:**
- Java constants: `UPPER_SNAKE_CASE` (e.g., `GENERATE_MODEL_MODULE`, `BASE_URL`)
- Java instance/local: `camelCase` (e.g., `currentSkill`, `targetPath`)
- Python: `snake_case` (e.g., `file_path`, `hook_text`, `current_entry`)

**Classes:**
- Java: `PascalCase` (e.g., `EsmProjectHelper`, `StoredVariableHelper`, `StaticMethodValueResolver`)

**Packages:**
- Java: Dot-separated lowercase (e.g., `hu.blackbelt.judo.esm.fullstack.project.archetype`)

## Code Style

**Formatting:**
- Tool: Maven enforced (via `maven.compiler.source` and `maven.compiler.target` properties)
- Java version: 21
- Encoding: UTF-8 (enforced via `project.build.sourceEncoding`)
- Line endings: Unix LF (enforced via `.gitignore` for `.orig` files)

**Linting:**
- No explicit linter config (`.eslintrc`, `.prettierrc`) detected
- Code quality: Jacoco for coverage (`jacoco.version=0.8.12`), SonarQube integration (`sonar-maven-plugin-version=3.9.1.2184`)
- Javadoc: Errors disabled (`<doclint>none</doclint>`)

## Import Organization

**Java:**
- Static imports: Use `static` keyword, group at top (e.g., `import static java.util.Arrays.stream`)
- Standard library: `java.*` imports first
- Third-party: Framework imports (e.g., `com.github.jknack.handlebars`, `hu.blackbelt.judo.*`)
- Local: Project imports last (e.g., `hu.blackbelt.judo.esm.fullstack.project.archetype.*`)

**Python:**
- Standard library first: `json`, `sys`, `os`, `re`
- Third-party: (none observed in this codebase)
- Local: Relative imports (none observed)

**Path Aliases:**
- None detected (no `tsconfig.json` or Python path aliases)

## Error Handling

**Java:**
- Exception catching: Use try-catch with empty catch or minimal handling (e.g., `try { retStr = str.substring(0, 1).toUpperCase() + str.substring(1); } catch (Exception e) {}`)
- Return nulls: Methods return `null` for invalid input (e.g., `if (str == null) { return null; }`)
- Validation: Guard clauses at method start (e.g., check for null, empty strings)

**Python:**
- Exit codes: 0 for success, 2 for blocking error, other for non-blocking
- stderr for errors: Error messages printed to `sys.stderr`
- JSON parsing: Wrap in try-except, exit gracefully on failure

## Logging

**Framework:**
- Java: `lombok.extern.java.Log` annotation (e.g., `@Log` on `EsmProjectHelper`)
- Configuration: `logback-test.xml` for test logging

**Patterns:**
- Use `log` instance from Lombok (e.g., `log.info()`, `log.debug()`)
- Logback config property: `logback-test-config` points to `${maven.multiModuleProjectDirectory}/logback-test.xml`

## Comments

**When to Comment:**
- License headers: All Java files include Eclipse Public License 2.0 header (lines 3-21 in source files)
- Method documentation: Use Javadoc for public helper methods (e.g., `/** Generates a documentation link... */`)
- Complex logic: Inline comments for non-obvious transformations (e.g., `// The skill context parameter determines the output mode:`)
- Deprecation: Mark deprecated methods with `@Deprecated` annotation (e.g., `@Deprecated public static String fqClass(String fqName)`)

**JSDoc/TSDoc:**
- Not applicable (no TypeScript in template source)

**TODO Comments:**
- Format: Not standardized (no TODO comments found in core Java/Python code)
- Pattern observed in documentation: `TODO:` prefix with description

## Function Design

**Size:**
- Prefer small, focused functions (most methods in `EsmProjectHelper.java` are 5-20 lines)
- Longer methods allowed for complex logic (e.g., `docLink()` at 20 lines, validation functions at 50+ lines)

**Parameters:**
- Use type-safe parameters (Java)
- Accept `null` as valid input, handle gracefully with guards
- Multiple parameters okay (e.g., `docLink(String targetPath, String linkText, String currentSkill)`)

**Return Values:**
- Return `null` for invalid/missing data
- Return primitive wrappers (`Boolean`, `String`) not primitives
- Use `Optional` sparingly (not observed in this codebase)
- Python: Return tuples for multiple values (e.g., `tuple[str, str | None]`)

## Module Design

**Exports:**
- Java: Use `public static` methods in helper classes (e.g., all methods in `EsmProjectHelper` are `public static`)
- Require `@TemplateHelper` annotation for Handlebars exposure
- Extend `StaticMethodValueResolver` base class

**Packaging:**
- Maven bundle type: `<packaging>bundle</packaging>`
- Modular structure: Separate `-common`, `-root`, `-application`, `-test` modules

## Handlebars Template Conventions

**Variables:**
- Access context: `{{ variableName }}`
- Helper methods: `{{ #helperName argument }}`
- Conditional: `{{ #if condition }}...{{ /if }}`

**File Registration:**
- All templates must be registered in `fullstack-project.yaml`
- Include `conditionExpression` for conditional generation (e.g., `#shouldGenerateAgentCli()`)
- Specify `templateName`, `pathExpression`, and optional `actorTypeBased`

## Python Script Conventions (Hooks/Validators)

**Shebang:**
- Always include: `#!/usr/bin/env python3`

**Required Imports:**
- `sys`: For exit codes and stderr
- `json`: For parsing stdin input

**Input/Output:**
- Read from stdin: `json.load(sys.stdin)`
- Write errors to stderr: `print(msg, file=sys.stderr)`
- Exit codes: 0 (allow), 2 (block), other (non-blocking error)

**Hook Structure:**
```python
def parse_hook_input():
    """Parse JSON input from stdin."""
    try:
        data = json.load(sys.stdin)
        return data.get("tool_input", {}).get("file_path")
    except (json.JSONDecodeError, AttributeError):
        return None

def main():
    file_path = parse_hook_input()
    if file_path is None:
        sys.exit(0)  # Allow on parse error

    # Validation logic
    errors = validate_something(file_path)
    if errors:
        print(format_errors(errors), file=sys.stderr)
        sys.exit(2)
    sys.exit(0)

if __name__ == "__main__":
    main()
```

## OpenSpec Conventions

**Change Names:**
- Use kebab-case (e.g., `add-user-auth`, `fix-validation-bug`)

**Artifact Structure:**
- `proposal.md`: What and why
- `design.md`: How to implement
- `tasks.md`: Implementation steps
- `specs/*.md`: Capability-specific delta specs

**Command Pattern:**
- Commands live in `.claude/commands/opsx/`
- Format: `command-name.md` with YAML frontmatter
- Include `name`, `description`, `category`, `tags`

## Git Conventions

**Branch Names:**
- Feature branches: `feature/JNG-XXXX_Description` (JIRA ticket required)
- All commits must reference JIRA ticket in message (e.g., `JNG-6373 Removed todo list`)

**Commit Messages:**
- Format: `JNG-XXX Description` (imperative mood)
- Examples: `JNG-6373 Added openspec and gsd spec docs`, `JNG-6373 Updated help with discuss and mini-apply suggestions`

**Files to Ignore:**
- Target directories: `**/target/`
- IDE files: `**/.idea/`, `**/*.iml`
- Build artifacts: `**/.flattened-pom.xml`
- Local configs: `**/lombok.config` (except `!**/config/lombok.config`)
- GSD workflow: `.claude/agents/gsd-*`, `.claude/commands/gsd/`, `.claude/get-shit-done/`

---

*Convention analysis: 2026-02-26*
