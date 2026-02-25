# Coding Conventions

**Analysis Date:** 2026-02-24

## Naming Patterns

**Files:**
- Handlebars templates: `kebab-case.hbs` - e.g., `pom.xml.hbs`, `judo-model-designer.md.hbs`
- Python scripts: `snake_case.py` - e.g., `judospec_registry.py`, `whole_model.py`
- Java classes: `PascalCase.java` - e.g., `EsmProjectHelper.java`, `StoredVariableHelper.java`
- Claude agents/commands: `kebab-case.md` - e.g., `gsd-executor.md`, `execute-phase.md`
- Template fragments: `*.fragment.hbs` - e.g., `pom.xml.extra-modules.fragment.hbs`

**Functions:**
- Java: `camelCase` - e.g., `plainName()`, `pathName()`, `fqClass()`
- Python: `snake_case` - e.g., `ensure_registry()`, `get_change_by_session()`, `execute_with_retry()`
- Handlebars helpers: `camelCase` - e.g., `{{plainName}}`, `{{pathName}}`, `{{filePathName}}`

**Variables:**
- Java: `camelCase` - e.g., `fqName`, `nameTokens`, `retStr`
- Python: `snake_case` - e.g., `change_id`, `session_uuid`, `last_error`
- Constants (Python): `UPPER_SNAKE_CASE` - e.g., `REGISTRY_DIR`, `MERMAID_MARKER`, `MAX_RETRIES`
- Environment variables: `UPPER_SNAKE_CASE` - e.g., `CLAUDE_PROJECT_DIR`, `JUDOSPEC_CHANGE_ID`

**Types:**
- Python type hints: Standard library types, `Optional[Type]`, `Dict[str, Any]`, `List[Dict]`

## Code Style

**Formatting:**
- No JavaScript/TypeScript linter configured (no `.prettierrc`, `.eslintrc`)
- Python: Follows PEP 8 conventions (4-space indentation, snake_case)
- Java: Standard Java conventions (4-space indentation, camelCase)

**Linting:**
- No automated linting configured for this template repository
- Generated projects may have their own linting rules

## File Organization

**Handlebars Templates:**
- Location: `judo-esm-fullstack-project-template-root/src/main/resources/`
- Subdirectories by function: `agent-docs/`, `openspec/`, `.claude/`
- Template registration: `fullstack-project.yaml` with `pathExpression`, `templateName`, `conditionExpression`
- Template variables: `{{ model.name }}`, `{{ variable.name }}`, `{{#if condition}}`
- Helpers called with: `{{ helperName arg }}` or `{{# helperName arg }}`

**Python Scripts:**
- Shebang: `#!/usr/bin/env python3` (required for hooks/scripts)
- Docstring at top: Triple-quoted docstring with purpose, hook type, behavior, project name
- Imports: Standard library first, then third-party, then local (path injection)
- sys.path manipulation: `sys.path.insert(0, os.path.join(os.environ.get("CLAUDE_PROJECT_DIR", ...), ".claude", "scripts"))`

**Java Helper Classes:**
- Annotation: `@TemplateHelper` on class for Handlebars registration
- Methods: `public static` for template accessibility
- Lombok: `@Log` for logging, implicit via delombok in build
- Package: `hu.blackbelt.judo.esm.fullstack.project.archetype`

**Claude Agents/Commands:**
- YAML frontmatter with fields: `name`, `description`, `tools`, `model`, `permissionMode`, `skills`, `hooks`
- Markdown content with XML-like tags: `<role>`, `<process>`, `<step>`, `<critical_rules>`
- Hooks in frontmatter: Regex `matcher` (e.g., `"Bash|Write"`, `"Read|Grep|Bash"`)

## Import Organization

**Python:**
1. Standard library: `import json`, `import os`, `import sys`, `import subprocess`
2. Standard library (from): `from datetime import datetime`, `from pathlib import Path`, `from typing import Any, Dict, List, Optional`
3. Third-party: (none in analyzed files)
4. Local: `from judospec_registry import ...` (after sys.path injection)

**Java:**
1. Standard library: `import java.io.File`, `import java.util.Arrays`, `import java.util.List`
2. Third-party: `import com.github.jknack.handlebars.internal.lang3.StringUtils`
3. Internal: `import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver`
4. Lombok: `import lombok.extern.java.Log`

**Path Aliases:**
- Template access via environment variable: `$CLAUDE_PROJECT_DIR` (quoted in hooks)
- Python: `Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))`

## Error Handling

**Patterns:**
- Python hooks: Try/except with `sys.exit(0)` (hooks must NEVER exit non-zero in outer wrapper)
- Python functions: Try/except with informative `print(f"...", file=sys.stderr)` and re-raise or return None
- Exponential backoff for database locks: `RETRY_DELAYS_MS = [50, 100, 200, 400, 800]`
- Java: Try/catch with empty blocks for expected exceptions (e.g., `except Exception e{}` for string operations)

**Hook Exit Codes:**
- Exit 0: Success (always, even on errors - wrapped in main() to ensure)
- Exit 2: Blocking error (only for decision hooks, not used in analyzed Stop hooks)
- Python hook convention: `sys.exit(0)  # Hooks must always exit 0 (TRACKING convention)`

**Database Retry Logic:**
```python
for attempt, delay_ms in enumerate(RETRY_DELAYS_MS):
    try:
        # Operation
        return result
    except sqlite3.OperationalError as e:
        if "database is locked" in str(e):
            print(f"Warning: Database locked, retry {attempt + 1}/{MAX_RETRIES} after {delay_ms}ms", file=sys.stderr)
            time.sleep(delay_ms / 1000.0)
        else:
            raise
```

## Logging

**Framework:**
- Python: `print(..., file=sys.stderr)` for warnings/errors
- Java: `@Log` annotation (Lombok) - `log.info()`, `log.warning()`

**Patterns:**
- Informative messages: Include context (file path, operation, error message)
- stderr for diagnostics: `print(f"Registry lookup failed: {e}", file=sys.stderr)`
- No logging for successful operations (quiet by default)

## Comments

**When to Comment:**
- Python docstrings: Required for all modules, classes, functions (triple-quoted)
- Inline comments: Explain WHY, not WHAT (e.g., "# Column already exists, this is expected")
- Hook headers: Standardized format with Hook Type, Binding, Behavior, Project name
- Java: Minimal inline comments, rely on method names

**Docstring Format (Python):**
```python
"""
Short description (one line).

Longer explanation of behavior, context, or purpose.

Hook Type: [Stop|PreToolUse|etc.]
Binding: [skill name or frontmatter location]

Args:
    param_name: Description

Returns:
    Type: Description

Raises:
    ErrorType: When this error occurs
"""
```

**Claude Agent Conventions:**
- Critical sections: `<critical_rules>` XML tag
- Step-by-step processes: `<step name="...">` tags
- Code examples: Use markdown code blocks with language hints

## Function Design

**Size:**
- Python: Single-responsibility functions, typically 20-50 lines
- Helper functions: Prefixed with `_` for internal use (e.g., `_deep_merge()`, `_create_schema()`)
- Main entry points: Named `main()` with error-wrapped `_run()` pattern

**Parameters:**
- Python type hints: Always use for function signatures
- Optional parameters: Use `Optional[Type]` for nullable values
- Default values: Prefer `= None` with type `Optional[Type]` over complex defaults

**Return Values:**
- Python: Use tuples for multiple values (e.g., `tuple[bool, str, str]` for `(success, content, error)`)
- Explicit None returns: Document when function returns None vs raising exception

## Module Design

**Exports:**
- Python: Define module-level functions, rely on import statements (no `__all__`)
- Java: Public static methods in helper classes with `@TemplateHelper`

**Barrel Files:**
- Not used (no index.py or equivalent)

**Configuration:**
- Constants at module top: `REGISTRY_DIR`, `REGISTRY_DB_PATH`, `DEFAULT_SETTINGS`
- Environment variable usage: `os.environ.get("VAR", default_value)`
- Settings loading: Deep merge pattern for defaults + overrides

## Template-Specific Patterns

**Handlebars Conventions:**
- Template variables: `{{ model.name }}` (dot notation for object properties)
- Conditionals: `{{#if condition}}...{{/if}}`
- Helpers: `{{ helperName arg }}` - space-separated arguments
- Comments: `{{!-- Comment --}}` for template-only comments

**Template Registration (fullstack-project.yaml):**
```yaml
- name: template-name
  pathExpression: "'path/to/output'"
  templateName: path/to/template.hbs
  conditionExpression: "#shouldGenerateAgentCli()"
  actorTypeBased: false
```

**Hook Frontmatter in Agents:**
```yaml
hooks:
  PreToolUse:
    - matcher: "Bash|Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
```

**Helper Method Registration:**
- Java class: Annotate with `@TemplateHelper`
- Method signature: `public static ReturnType methodName(ArgType arg)`
- Handlebars usage: `{{ methodName arg }}`

---

*Convention analysis: 2026-02-24*
