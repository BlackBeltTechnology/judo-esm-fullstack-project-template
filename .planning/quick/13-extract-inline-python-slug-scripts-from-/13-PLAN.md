---
phase: quick-13
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
autonomous: true
requirements: [QUICK-13]

must_haves:
  truths:
    - "Slug generation logic exists in exactly one place (slugify.py)"
    - "research.md.hbs uses the shared script instead of inline Python"
    - "template_manager.py imports slugify from the shared script instead of defining its own"
    - "slugify.py is registered in fullstack-project.yaml"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs"
      provides: "Standalone slugify CLI script"
      contains: "def slugify"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"
      provides: "Template registry entry for slugify.py"
      contains: ".claude/scripts/slugify.py"
  key_links:
    - from: "research.md.hbs"
      to: "slugify.py"
      via: "python3 .claude/scripts/slugify.py CLI call"
      pattern: "python3 .claude/scripts/slugify.py"
    - from: "template_manager.py.hbs"
      to: "slugify.py"
      via: "Python import"
      pattern: "from slugify import slugify"
---

<objective>
Extract duplicated inline Python slug generation into a shared `.claude/scripts/slugify.py.hbs` script, then replace the inline code in `research.md.hbs` with a CLI call and the duplicate in `template_manager.py.hbs` with an import.

Purpose: Eliminate three copies of slug generation logic (inline Python in research.md.hbs, descriptive text in research.md.hbs, and function in template_manager.py.hbs) by creating a single source of truth.
Output: One new script, two modified files, one YAML registration.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml

<interfaces>
<!-- Cross-script import pattern (established in codebase) -->
From research_delta.py.hbs line 35:
```python
from judospec_registry import get_change
```

From update_quick_state.py.hbs line 34:
```python
from judospec_registry import ensure_registry, execute_with_retry
```

<!-- Existing slugify function to extract (template_manager.py.hbs lines 208-217) -->
```python
def slugify(text: str, max_length: int = 50) -> str:
    """Convert text to a URL-safe slug."""
    slug = text.lower()
    slug = re.sub(r'[\s_]+', '-', slug)
    slug = re.sub(r'[^a-z0-9-]', '', slug)
    slug = re.sub(r'-+', '-', slug)
    slug = slug.strip('-')
    if len(slug) > max_length:
        slug = slug[:max_length].rsplit('-', 1)[0]
    return slug or 'research'
```

<!-- YAML registration pattern (from ensure_blueprint_cache.py entry, lines 1470-1475) -->
```yaml
  - name: .claude/scripts/ensure_blueprint_cache.py
    pathExpression: "'.claude/scripts/ensure_blueprint_cache.py'"
    templateName: .claude/scripts/ensure_blueprint_cache.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

<!-- Inline Python to replace (research.md.hbs lines 407-420) -->
Lines 407-420 of research.md.hbs:
```
For each confirmed topic, generate a slug using the same slugify approach used elsewhere:
\```bash
SLUG=$(python3 -c "
import re
topic = '<topic-text>'
...
print(slug or 'web-research')
")
\```
```

<!-- Descriptive text to update (research.md.hbs line 157) -->
Line 157: **Slug generation:** Convert topic to lowercase, replace spaces with hyphens, remove special characters, truncate to 50 chars.

<!-- Second slugify reference (research.md.hbs line 274) -->
Line 274: "then slugify and add to `web_topics`"
</interfaces>
</context>

<tasks>

<task type="auto">
  <name>Task 1: Create slugify.py.hbs and register in YAML</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs,
    judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml
  </files>
  <action>
    1. Create `slugify.py.hbs` in `.claude/scripts/` as a standalone CLI script:
       - Shebang: `#!/usr/bin/env python3`
       - Docstring explaining it is the single source of truth for slug generation, used both as CLI (`python3 .claude/scripts/slugify.py "text"`) and as a Python import (`from slugify import slugify`)
       - `import re`, `import sys`
       - Extract the `slugify()` function from `template_manager.py.hbs` lines 208-217 verbatim (same signature: `def slugify(text: str, max_length: int = 50) -> str`)
       - IMPORTANT: The default fallback must be `'web-research'` (not `'research'` as in template_manager.py). The inline code in research.md.hbs uses `'web-research'` as fallback. Since slugify.py is a general-purpose script, use the more generic default `'untitled'` and let callers pass their own fallback if needed. Actually -- looking more carefully, keep the current behavior: the function returns a slug or a default. The template_manager default is `'research'`, the inline code default is `'web-research'`. Make the function return `slug or 'untitled'` as a safe generic default. Callers who need a specific default can do `slugify(text) or 'web-research'`.
       - Wait -- simpler approach: keep the function signature as `def slugify(text: str, max_length: int = 50, default: str = 'untitled') -> str` and return `slug or default`. This way template_manager can call `slugify(topic, default='research')` and research.md.hbs bash call gets `'untitled'` by default (or we pass a flag). Actually this overcomplicates things.
       - FINAL DECISION: Keep the function exactly as template_manager.py.hbs has it: `return slug or 'research'`. The inline code's `'web-research'` default was specific to that one context. The function's `'research'` default is fine for all callers. The CLI `__main__` block can accept an optional second argument for the default.
       - Add `if __name__ == '__main__':` block that:
         - Takes first positional arg as text to slugify
         - Takes optional `--max-length N` (default 50)
         - Prints the slug to stdout
         - Exits 1 with usage message if no argument provided
       - No Handlebars template variables needed (this is pure Python utility)

    2. Register in `fullstack-project.yaml`:
       - Insert AFTER the `ensure_blueprint_cache.py` entry (after line 1475) and BEFORE `update_task_status.py` (line 1477)
       - Use the exact same pattern as other scripts:
         ```yaml
           - name: .claude/scripts/slugify.py
             pathExpression: "'.claude/scripts/slugify.py'"
             templateName: .claude/scripts/slugify.py.hbs
             permission: rwxrwx---
             actorTypeBased: false
             conditionExpression: "#shouldGenerateAgentCli()"
         ```
  </action>
  <verify>
    <automated>python3 -c "import sys; sys.path.insert(0, 'judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts'); exec(open('judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/slugify.py.hbs').read().replace('{{','').replace('}}','')); assert slugify('Customer Entity Relationships') == 'customer-entity-relationships'; assert slugify('') == 'research'; assert slugify('A' * 100)[-1] != '-'; print('OK')"</automated>
  </verify>
  <done>slugify.py.hbs exists with CLI interface and importable function; registered in fullstack-project.yaml</done>
</task>

<task type="auto">
  <name>Task 2: Replace inline slug code in research.md.hbs and DRY template_manager.py.hbs</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs,
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs
  </files>
  <action>
    1. In `research.md.hbs`, replace the inline Python block at lines 407-420:
       - Replace the entire block (from "For each confirmed topic, generate a slug..." through the closing triple-backtick after the Python code) with:
         ```
         For each confirmed topic, generate a slug:
         ```bash
         SLUG=$(python3 .claude/scripts/slugify.py "<topic-text>")
         ```
         ```
       - This is much cleaner -- one line instead of 13 lines of inline Python.

    2. In `research.md.hbs`, update the descriptive text at line 157:
       - Change from: `**Slug generation:** Convert topic to lowercase, replace spaces with hyphens, remove special characters, truncate to 50 chars. Example: "Customer Entity Relationships" -> "customer-entity-relationships"`
       - Change to: `**Slug generation:** Use the shared slugify script: \`python3 .claude/scripts/slugify.py "<topic>"\`. Example: "Customer Entity Relationships" -> "customer-entity-relationships"`

    3. In `research.md.hbs`, line 274 references "slugify" descriptively:
       - "then slugify and add to `web_topics`" -- update to: "then generate a slug via `python3 .claude/scripts/slugify.py "<topic>"` and add to `web_topics`"

    4. In `template_manager.py.hbs`:
       - Remove the local `slugify()` function definition (lines 208-217)
       - Add import near the top (after existing imports, around line 44): `from slugify import slugify`
       - The existing call at line 545 (`change_id = slugify(args.topic)`) remains unchanged since the function signature is identical
  </action>
  <verify>
    <automated>grep -c "python3 -c" judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs | grep -q "^0$" && grep -c "slugify.py" judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs | grep -qv "^0$" && grep -c "from slugify import slugify" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs | grep -q "^1$" && grep -c "def slugify" judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/template_manager.py.hbs | grep -q "^0$" && echo "ALL CHECKS PASSED"</automated>
  </verify>
  <done>
    - research.md.hbs has zero inline Python slug code (no `python3 -c` for slugify)
    - research.md.hbs references `slugify.py` script in all three locations (line ~157, ~274, ~407)
    - template_manager.py.hbs imports slugify from the shared module (no local definition)
    - template_manager.py.hbs still calls `slugify(args.topic)` at line ~545 (unchanged)
  </done>
</task>

</tasks>

<verification>
1. `slugify.py.hbs` exists and is executable as CLI: `python3 slugify.py "Test Topic"` prints `test-topic`
2. No inline Python slug generation remains in research.md.hbs (zero `python3 -c` calls related to slugify)
3. `template_manager.py.hbs` imports from slugify module, does not define its own `slugify()` function
4. `fullstack-project.yaml` has the new slugify.py entry with correct conditionExpression
5. `mvn clean install` passes (template registration is valid)
</verification>

<success_criteria>
- Single source of truth: slug generation lives only in slugify.py.hbs
- All three prior locations (inline code, descriptive text, template_manager function) replaced with references to the shared script
- No behavioral change: same slug output for same input across all callers
</success_criteria>

<output>
After completion, create `.planning/quick/13-extract-inline-python-slug-scripts-from-/13-SUMMARY.md`
</output>
