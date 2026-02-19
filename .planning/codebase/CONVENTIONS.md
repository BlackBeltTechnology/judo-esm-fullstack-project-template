# Coding Conventions

**Analysis Date:** 2026-02-13

## Agent Frontmatter Conventions

**File Pattern:** `.claude/agents/*.md` or `.hbs` templates

**Required Fields:**
```yaml
---
name: agent-name-kebab-case
description: One-sentence description ending with period. Use "Spawned by" pattern for subagents.
tools: Read, Write, Edit, Bash, Grep, Glob  # Comma-separated, no quotes
model: sonnet  # Model tier (opus/sonnet/haiku)
permissionMode: default  # or "custom" for restricted agents
skills: skill-name, other-skill  # Optional, comma-separated
hooks:  # Hook definitions
  PreToolUse:
    - matcher: "ToolName|OtherTool"  # Regex pattern - fires for ANY matching tool
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
  PostToolUse:
    - matcher: "Write|Edit"  # Multiple tools via pipe
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py" --output-fields "field1,field2"
---
```

**Matcher Patterns:**
- Use regex syntax: `"Bash|Write"` fires for BOTH tools
- Just `Write` (no pipe) = fires ONLY for Write, misses Bash entirely
- Common patterns: `"Write|Edit"`, `"Read|Write|Edit|Grep|Bash"`, `"Bash"`
- Matcher MUST be in PreToolUse/PostToolUse, NOT in SubagentStop hooks

**Description Conventions:**
- Start with role/capability, end with period
- Subagents use "Spawned by X" pattern: `"Explores codebase and writes structured analysis documents. Spawned by map-codebase with a focus area."`
- Orchestrators describe dispatch: `"Transform a proposal's task plan into working code by orchestrating domain-specific agents."`
- Include specialization: `"Expert in Java backend development for JUDO platform. Specialized in custom operations, interceptors, OSGi services."`

**Model Assignment:**
- `opus`: High-context orchestrators, complex planning (gsd-planner, gsd-executor)
- `sonnet`: Domain-specific agents, code generation (judo-backend-developer, judo-model-designer)
- `haiku`: Simple validators, checkers (not yet present in codebase)

**Color Convention:**
- cyan: Mappers/explorers (gsd-codebase-mapper)
- yellow: Executors (gsd-executor)
- green: Planners (gsd-planner)
- (Not enforced programmatically, visual organization only)

## Hook Patterns

**File Pattern:** `.claude/hooks/**/*.py` or `.hbs` templates

**Structure:**
```python
#!/usr/bin/env python3
"""
Hook Name

Hook event type (PreToolUse/PostToolUse/SubagentStop).
One-sentence description.

Project: {{model.name}}
"""

import json
import sys
# Other imports

def main():
    """Main hook handler."""
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # Fail-open or fail-closed depending on hook type
        sys.exit(0)  # or sys.exit(2)

    # Hook logic
    # ...

    sys.exit(0)  # or sys.exit(2) to block

if __name__ == "__main__":
    main()
```

**Input Parsing (stdin JSON):**
- ALWAYS use `json.load(sys.stdin)` - never `sys.stdin.read()`
- Defensive parsing with try/except JSONDecodeError
- Extract fields: `tool_name`, `tool_input`, `session_id`, `cwd`, `agent_type`, `agent_transcript_path`
- Validate required fields before proceeding

**Exit Codes:**
```python
# PreToolUse guards (fail-closed):
sys.exit(0)   # Allow tool call
sys.exit(2)   # Block tool call (stderr contains reason)

# PostToolUse trackers (fail-open):
sys.exit(0)   # Always exit 0, never block

# SubagentStop validators (fail-open):
sys.exit(0)   # Always exit 0, log warnings to stdout JSON
```

**Error Communication:**
```python
# To block a tool call (PreToolUse guards):
print("Reason for blocking", file=sys.stderr)
sys.exit(2)

# To warn about validation issues (SubagentStop):
print(json.dumps({"systemMessage": "<validation_warnings>...</validation_warnings>"}))
sys.exit(0)  # Still exit 0, don't block
```

**Guard Hook Pattern (fail-closed):**
```python
# From guard_common.py
def block_response(reason: str) -> None:
    """Block by printing to stderr and exit 2."""
    print(reason, file=sys.stderr)
    sys.exit(2)

def allow_response() -> None:
    """Allow by exit 0."""
    sys.exit(0)

def parse_hook_input() -> dict:
    """Parse stdin JSON. Fail closed on error."""
    try:
        return json.load(sys.stdin)
    except (json.JSONDecodeError, Exception):
        block_response("Guard hook failed to parse input. Blocked for safety.")
```

**Common Guard Patterns:**
- `.model` file protection: Block Read/Write/Edit, allow Glob/ls/find
- Shell metacharacter rejection: Block `;`, `&&`, `||`, `$()`, backticks
- Supervision level enforcement: Block mutating tools at level 2, all tools at level 3

**PreToolUse Hook Response (updatedInput):**
```python
# To modify tool input before execution (inject-change-context.py):
response = {
    "hookSpecificOutput": {
        "hookEventName": "PreToolUse",
        "permissionDecision": "allow",
        "updatedInput": modified_tool_input  # Updated dict
    }
}
print(json.dumps(response))
sys.exit(0)
```

**PostToolUse Hook Pattern:**
```python
# Tracking hooks - always fail-open, never block
try:
    from judospec_registry import update_files_touched
    update_files_touched(session_id, file_path)
except Exception:
    pass  # Silent failure
sys.exit(0)
```

## XML Output Schema Conventions

**Location:** Bottom of agent markdown files, in `## Output Schema` section

**Format:**
```xml
<agent_result>
  <agent>agent-name</agent>
  <status>complete|error|blocked</status>
  <artifacts>
    <artifact>path/to/file</artifact>
  </artifacts>
  <reason>Human-readable outcome summary</reason>

  <!-- Domain-specific fields -->
  <task_id>T-001</task_id>
  <files_modified>
    <file>path/to/modified/file</file>
  </files_modified>
</agent_result>
```

**Required Fields (all agents):**
- `<agent>`: Agent name (matches frontmatter `name`)
- `<status>`: `complete`, `error`, or `blocked`
- `<reason>`: Always present, even on error (human-readable outcome)

**Domain-Specific Fields:**
- Model agents: `<affected_models>` (list of entity/operation names)
- Code agents: `<files_modified>`, `<task_id>`, `<components_affected>` (frontend)
- Verifier: `<gaps>` (only present on failure), `<verification_results>`
- Backpropagator: `<verdict>`, `<task_count>`, `<new_tasks>`

**Validation:**
- Agents MUST output XML wrapped in `<agent_result>` tags
- format-agent-decision.py hook validates presence via `--output-fields` CLI argument
- Validation is fail-open (warnings, not blocking)

## Command Template Patterns

**File Pattern:** `.claude/commands/**/*.md.hbs`

**Frontmatter:**
```yaml
---
description: One-sentence command description
argument-hint: "<arg-name>"  # Optional placeholder shown in UI
disable-model-invocation: true  # Prevents auto-routing to base model
user-invocable: true  # Shows in command palette
disallowedTools:
  - Read
  - Write
  - Edit
hooks:  # Same structure as agent hooks
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/path/to/hook.py"
---
```

**Body Structure:**
```markdown
# Command Name

Brief command purpose.

@.claude/rules/xml-rule.md  # Reference shared rules

## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR. You must use task management tools...**

[TaskCreate initialization requirements]

## Usage

```
/command:name [flags] <args>
```

## Orchestrator Instructions

### Step 1: Parse Arguments
[Step-by-step execution protocol]
```

**Orchestrator Patterns:**
- Always include Task Management Protocol section with TaskCreate initialization
- Use numbered steps (Step 1, Step 2...) for execution flow
- Reference external files with `@` syntax (loaded by Claude automatically)
- Include examples, flag tables, completion summaries
- Use settings-driven limits: `max_iterations`, `max_concurrent`, `supervision_level`

## Python Hook Conventions

**Imports:**
```python
import json
import os
import sys
from pathlib import Path
from typing import List, Optional
```

**argparse for CLI flags:**
```python
import argparse

def parse_args():
    """Parse CLI arguments."""
    parser = argparse.ArgumentParser(description='Hook description')
    parser.add_argument('--output-fields', default='agent,status,reason',
                        help='Comma-separated expected fields')
    args, _ = parser.parse_known_args()  # Use parse_known_args for flexibility
    return [f.strip() for f in args.output_fields.split(',')]
```

**Defensive Parsing:**
```python
# Try multiple content field paths (JSONL schema not fully documented)
for extract in [
    lambda e: e.get('content', ''),
    lambda e: e.get('message', {}).get('content', ''),
    lambda e: str(e.get('text', '')),
]:
    try:
        content = extract(entry)
    except (AttributeError, TypeError):
        continue

    # Handle list content (Claude API format)
    if isinstance(content, list):
        content = ' '.join(
            item.get('text', '') for item in content
            if isinstance(item, dict)
        )
```

**Environment Variables:**
```python
project_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))
settings_path = project_dir / ".claude" / "settings.json"
```

**Registry Access:**
```python
# Add scripts directory to path
scripts_dir = os.path.join(
    os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()),
    ".claude", "scripts"
)
sys.path.insert(0, scripts_dir)

try:
    from judospec_registry import update_files_touched
except ImportError:
    sys.exit(0)  # Graceful degradation
```

## File Naming Conventions

**Agents:**
- Format: `{domain}-{role}.md` or `{project}-{role}.md`
- Examples: `judo-backend-developer.md`, `gsd-executor.md`, `judo-model-designer.md`
- Use kebab-case, not camelCase or snake_case

**Hooks:**
- Format: `{purpose}-{type}.py` or `{component}-{action}.py`
- Examples: `format-agent-decision.py`, `inject-change-context.py`, `track_files.py`
- Mix of kebab-case and snake_case (historical inconsistency)

**Commands:**
- Format: `{namespace}/{action}.md.hbs`
- Examples: `judospec/apply.md.hbs`, `judospec/research.md.hbs`
- Namespace separates command families

**Template Registration:**
- All `.hbs` files MUST be registered in `fullstack-project.yaml`
- Use `conditionExpression: "#shouldGenerateAgentCli()"` for agent templates

## Error Handling Patterns

**Guard Hooks (fail-closed):**
```python
# Block on any validation failure
if invalid_condition:
    print("Clear error message", file=sys.stderr)
    sys.exit(2)

# Allow if all checks pass
sys.exit(0)
```

**Tracker Hooks (fail-open):**
```python
# Never block, silent failure
try:
    risky_operation()
except Exception:
    pass  # Log if needed, but don't exit non-zero
sys.exit(0)
```

**Validator Hooks (fail-open with warnings):**
```python
# Validate but don't block
warnings = validate_output(data)
if warnings:
    xml = format_warnings_xml(warnings)
    print(json.dumps({"systemMessage": xml}))
sys.exit(0)  # Always exit 0
```

## Logging Patterns

**Hook Logging:**
```python
import logging
logging.basicConfig(level=logging.INFO, format='%(levelname)s: %(message)s')
log = logging.getLogger(__name__)

log.info("Validation complete: %s", result)
log.warning("Unexpected condition: %s", condition)
```

**Agent/Command Output:**
- Use structured markdown with headers
- Use code blocks for examples
- Use tables for comparisons
- NO emoji unless explicitly requested by user

## Comments

**Docstrings (always include):**
```python
def function_name(param: str) -> bool:
    """Brief one-line summary.

    Longer explanation if needed. Describe parameters,
    return values, and any important behavior.

    Args:
        param: Description of parameter

    Returns:
        Description of return value
    """
```

**Inline Comments:**
- Use sparingly - prefer self-documenting code
- Explain WHY, not WHAT
- Good: `# Fail-open for supervision only`
- Bad: `# Load settings from JSON file`

## Module Design

**Script Entry Points:**
```python
def main() -> int:
    """Main entry point. Returns exit code."""
    # Implementation
    return 0

if __name__ == "__main__":
    sys.exit(main())
```

**Shared Utilities:**
```python
# guard_common.py provides reusable functions
from guard_common import (
    block_response,
    allow_response,
    check_model_file_access,
    get_supervision_level
)
```

---

*Convention analysis: 2026-02-13*
