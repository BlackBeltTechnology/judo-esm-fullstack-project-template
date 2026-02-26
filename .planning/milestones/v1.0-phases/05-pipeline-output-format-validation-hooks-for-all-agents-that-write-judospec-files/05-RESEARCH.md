# Phase 5: Output Format Validation - Research

**Researched:** 2026-02-10
**Domain:** Claude Code PostToolUse hooks for validating agent output formats
**Confidence:** HIGH

## Summary

Phase 5 adds PostToolUse Write-matched validator hooks to every agent that writes judospec pipeline files. These validators check that the content written to research files, proposals, tasks, verification reports, and backpropagation outputs conforms to the required format defined in each agent's template. When the content is malformed, the hook exits with code 2, feeding stderr back to the agent as immediate feedback so it can self-correct.

The pattern is well-established in this codebase. The `docwriter/validator.py` demonstrates the exact approach: parse JSON input from stdin, extract `tool_input.file_path` to determine which file was written, read the file content (or use `tool_input.content`), validate required sections/structure, and exit 2 with a descriptive stderr message on failure. The guard hooks (PreToolUse, Phase 1-2) already use the `sys.exit(2)` convention extensively, and the `hook-conventions.md` document establishes the taxonomy. However, validators are a new hook *category* -- PostToolUse hooks that exit 2 for feedback (not tracking hooks that fail-open). The hook-conventions doc will need updating.

**Primary recommendation:** Create one validator Python script per agent group, registered as PostToolUse Write-matched hooks in each agent's frontmatter. Follow the `docwriter/validator.py` code structure (parse_hook_input, match file patterns, validate content, format errors, exit 2 on failure). Use `tool_input.content` to validate content directly (avoids filesystem reads and race conditions). Register each validator in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`.

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 (stdlib) | 3.12+ | Hook script runtime | All existing hooks use Python 3 |
| `json` | stdlib | Parse hook input from stdin | Required for Claude Code hook protocol |
| `sys` | stdlib | Exit codes and stderr output | Required for blocking feedback |
| `re` | stdlib | Regex-based section detection | Used in `docwriter/validator.py` for section matching |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `ast` | stdlib | Python syntax validation | Not needed for Phase 5 (only if validating Python files) |
| `os` | stdlib | Path operations | Only if reading files from disk (prefer `tool_input.content`) |
| `fnmatch` | stdlib | Glob-style path matching | If suffix matching is insufficient |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `tool_input.content` for validation | `read_file_content(file_path)` | Filesystem read is slower and has race conditions; `tool_input.content` is guaranteed to be what was written |
| One script per agent | Single mega-validator | Per-agent scripts are simpler, more maintainable, and match the guard hook pattern |
| `re` for YAML validation | `yaml` library (PyYAML) | `re` avoids external dependency; simple line-based YAML parsing is sufficient for tasks.md structure |

**Installation:** No external dependencies. Python 3 stdlib only.

## Architecture Patterns

### Recommended Project Structure

```
.claude/hooks/judospec/validators/
    researcher-validator.py.hbs       # Shared by model/backend/frontend researchers
    summarizer-validator.py.hbs       # Research summarizer specific
    proposal-writer-validator.py.hbs  # proposal.md + tasks.md validation
    verifier-validator.py.hbs         # verification.md validation
    backpropagator-validator.py.hbs   # Append-only + tasks.md validation
```

### Pattern 1: PostToolUse Validator Hook (primary pattern)

**What:** A Python script registered as PostToolUse hook on the Write tool matcher. It validates the content that was just written and exits 2 with stderr feedback if the format is wrong.

**When to use:** Every agent that produces judospec pipeline files.

**Key distinction from guards:** Guard hooks (PreToolUse) prevent the action. Validators (PostToolUse) give feedback after the action -- the file has already been written, but the agent receives the stderr message and can self-correct by re-writing.

**Example (from official Claude Code docs + codebase convention):**
```python
#!/usr/bin/env python3
"""
PostToolUse validator hook for <agent-name>.
Validates output format of <file-type> after Write tool execution.

Exit codes:
  0 - Allow (validation passed or file not applicable)
  2 - Feedback (validation failed, error message on stderr fed to Claude)
"""
import json
import sys
import re


def parse_hook_input():
    """Parse PostToolUse JSON input from stdin."""
    try:
        data = json.load(sys.stdin)
        tool_input = data.get("tool_input", {})
        return tool_input.get("file_path", ""), tool_input.get("content", "")
    except (json.JSONDecodeError, AttributeError):
        return "", ""


def validate_content(content, file_path):
    """Validate file content. Returns list of errors."""
    errors = []
    # Check required sections
    if "## Summary" not in content:
        errors.append("Missing required section: ## Summary")
    return errors


def main():
    file_path, content = parse_hook_input()

    if not file_path:
        sys.exit(0)  # Cannot validate without path

    # Only validate files this agent writes
    if not file_path.endswith("research/model.md"):
        sys.exit(0)

    if not content:
        sys.exit(0)  # No content to validate

    errors = validate_content(content, file_path)
    if errors:
        msg = f"Output format validation failed for {file_path}:\n"
        for error in errors:
            msg += f"  - {error}\n"
        msg += "\nFix these issues and re-write the file."
        print(msg, file=sys.stderr)
        sys.exit(2)

    sys.exit(0)


if __name__ == "__main__":
    main()
```

### Pattern 2: Frontmatter Hook Registration

**What:** Register the validator as a PostToolUse hook in the agent's YAML frontmatter.

**When to use:** For every agent `.md.hbs` template that writes pipeline files.

**Example (adding to existing agent frontmatter):**
```yaml
hooks:
  PreToolUse:
    - matcher: "Bash|Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-researcher-guard.py"
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/validators/researcher-validator.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
```

**Important:** Agents that already have PostToolUse Write hooks (track_files.py) need the validator added as a second hook entry in the same matcher group. Multiple hooks under the same matcher run in parallel.

### Pattern 3: Multi-file Validators (proposal-writer, backpropagator)

**What:** Agents that write multiple file types need one validator script that dispatches based on the file path suffix.

**When to use:** proposal-writer (writes proposal.md, tasks.md, spec.md) and backpropagator (writes proposal.md, tasks.md).

**Example:**
```python
# Dispatch based on file suffix
if file_path.endswith("proposal.md"):
    errors = validate_proposal(content)
elif file_path.endswith("tasks.md"):
    errors = validate_tasks(content)
elif file_path.endswith("spec.md"):
    sys.exit(0)  # spec.md has no strict format
else:
    sys.exit(0)
```

### Pattern 4: Existing PostToolUse Hook Coexistence

**What:** Several agents already have `track_files.py` as a PostToolUse Write hook. The validator must coexist alongside it.

**When to use:** judo-research-summarizer, judo-proposal-writer, judo-verifier, judo-change-backpropagator all have track_files.py already registered.

**Example (two hooks under same matcher):**
```yaml
PostToolUse:
  - matcher: "Write"
    hooks:
      - type: command
        command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
      - type: command
        command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/validators/proposal-writer-validator.py"
```

Both hooks run in parallel. `track_files.py` always exits 0 (tracking, fail-open). The validator may exit 2 for feedback. The exit 2 does not affect `track_files.py`'s execution.

### Anti-Patterns to Avoid

- **Reading from filesystem instead of `tool_input.content`:** The PostToolUse hook receives the content that was written in `tool_input.content`. Reading from disk adds latency and risks reading stale content if another hook modified the file.
- **Blocking too aggressively on minor issues:** Validators should focus on structural requirements (missing sections, invalid YAML structure). Minor formatting issues should not trigger exit 2 -- the agent will waste tokens retrying.
- **Full YAML parsing with PyYAML:** The tasks.md YAML is simple enough for regex/line-based validation. Adding PyYAML dependency creates deployment complexity.
- **Failing closed on parse errors:** Unlike guard hooks (PreToolUse), validators should fail open on JSON parse errors. If the hook cannot parse its input, the file was already written -- blocking with an unhelpful error wastes agent tokens. Exit 0 silently.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Hook input parsing | Custom JSON parser | `json.load(sys.stdin)` with try/except | Established pattern in all existing hooks |
| Section detection | Custom Markdown parser | `re.search(r'^## Section Name', content, re.MULTILINE)` | Simple regex is sufficient, used in docwriter/validator.py |
| YAML task validation | Full YAML parser | Line-based regex: `re.findall(r'- id:\s*"?(\S+)"?', content)` | tasks.md is simple flat YAML, no nested structures to parse |
| Error formatting | Ad-hoc string building | `format_error_message(file_path, errors, help_text)` helper | Consistent with docwriter/validator.py pattern |
| Hook exit protocol | Custom signaling | `sys.exit(2)` + `print(msg, file=sys.stderr)` | Official Claude Code documented exit code for feedback |

**Key insight:** PostToolUse exit code 2 does NOT prevent the write from happening (the file was already written). It feeds stderr back to Claude as feedback, prompting self-correction. This is explicitly documented: "PostToolUse: No [cannot block] -- Shows stderr to Claude (tool already ran)."

## Common Pitfalls

### Pitfall 1: Confusing PostToolUse exit 2 with PreToolUse blocking

**What goes wrong:** Developers assume exit 2 in PostToolUse prevents the file from being written.
**Why it happens:** Exit 2 in PreToolUse does block the tool call. Exit 2 in PostToolUse does not -- the tool already executed.
**How to avoid:** Understand that PostToolUse exit 2 provides *feedback* to the agent. The file is already written. The agent receives the stderr message and should re-write the file correctly. This is exactly what the success criteria mean: "giving agents immediate feedback to self-correct."
**Warning signs:** Validator logic that tries to "undo" the write or assumes the file does not exist.

### Pitfall 2: Researchers do not have existing PostToolUse hooks

**What goes wrong:** Adding a new PostToolUse section to researcher agents that currently lack one requires adding a new `PostToolUse:` block to the frontmatter -- not just appending to an existing one.
**Why it happens:** The 3 researcher agents (model, backend, frontend) only have PreToolUse (guard) and SubagentStop (decision) hooks. They have NO PostToolUse hooks currently.
**How to avoid:** When editing researcher frontmatter, add a new `PostToolUse:` section between `PreToolUse:` and `SubagentStop:`.
**Warning signs:** YAML parse errors in agent frontmatter; hooks silently not firing.

### Pitfall 3: Handlebars escaping in .hbs templates

**What goes wrong:** Python string formatting with curly braces `{}` conflicts with Handlebars template syntax `{{}}`.
**Why it happens:** All hook scripts are `.hbs` templates. Python f-strings or `.format()` with single braces are fine (Handlebars uses double braces). But Python dict literals like `{"key": "value"}` must be checked carefully.
**How to avoid:** Use single-brace Python syntax only for string operations. The existing guard hooks demonstrate this safely -- they use f-strings and tuples, not dict comprehensions.
**Warning signs:** Template generation errors; `{{model.name}}` style placeholders appearing in Python string contexts.

### Pitfall 4: tasks.md YAML validation edge cases

**What goes wrong:** tasks.md has YAML inside a markdown code fence. The validator regex misses the fence delimiters and validates the wrong content.
**Why it happens:** The apply command already handles this with `re.search(r'\`\`\`ya?ml\n(.*?)\`\`\`', content, re.DOTALL)` to extract YAML from the fence.
**How to avoid:** Reuse the same extraction pattern from the apply command for tasks.md validation.
**Warning signs:** False positive validation errors when tasks.md has valid content wrapped in code fences.

### Pitfall 5: Backpropagator append-only validation

**What goes wrong:** The validator incorrectly rejects a valid append-only write to proposal.md because it cannot detect what was "original" vs "appended."
**Why it happens:** PostToolUse sees the complete new file content, not a diff. The validator cannot compare with the previous version unless it reads the file from disk first.
**How to avoid:** The append-only constraint should be validated structurally: check that `## Approach` and `## Acceptance Criteria` sections exist (original content preserved) AND a `## Gap Fixes` section exists at the end. Do NOT try to diff -- validate the structural invariant instead.
**Warning signs:** Validator reading previous file versions from disk; complex diffing logic.

### Pitfall 6: Template registration forgotten

**What goes wrong:** Validator scripts are created as `.py.hbs` templates but not registered in `fullstack-project.yaml`, so they are never generated into consumer projects.
**Why it happens:** Each new file requires a `fullstack-project.yaml` entry with correct path, template name, permission, and condition expression.
**How to avoid:** Every new validator `.py.hbs` file needs a corresponding entry in `fullstack-project.yaml` under the JUDOSPEC hooks section, with `permission: rwxrwx---`, `actorTypeBased: false`, and `conditionExpression: "#shouldGenerateAgentCli()"`.
**Warning signs:** Hooks defined in frontmatter but scripts missing at runtime in consumer projects.

## Code Examples

### PostToolUse Hook Input (from official Claude Code docs)

```json
{
  "session_id": "abc123",
  "transcript_path": "/Users/.../.claude/projects/.../transcript.jsonl",
  "cwd": "/Users/...",
  "permission_mode": "default",
  "hook_event_name": "PostToolUse",
  "tool_name": "Write",
  "tool_input": {
    "file_path": "/path/to/research/model.md",
    "content": "# Model Research: customer\n\n**Date:** 2026-02-10T12:00:00Z\n..."
  },
  "tool_response": {
    "filePath": "/path/to/research/model.md",
    "success": true
  },
  "tool_use_id": "toolu_01ABC123..."
}
```

### Research Validator - Required Sections (from agent templates)

**Model researcher sections:**
```python
REQUIRED_SECTIONS_MODEL = [
    "# Model Research:",
    "## Summary",
    "## Entities",
    "## Relations",
]

OPTIONAL_SECTIONS_MODEL = [
    "## Enums",
    "## Operations",
    "## Model Queries Used",
]
```

**Backend researcher sections:**
```python
REQUIRED_SECTIONS_BACKEND = [
    "# Backend Research:",
    "## Summary",
    "## Interceptors",
]
```

**Frontend researcher sections:**
```python
REQUIRED_SECTIONS_FRONTEND = [
    "# Frontend Research:",
    "## Summary",
    "## Components",
]
```

### Research Summarizer Validator - Required Sections

```python
REQUIRED_SECTIONS_SUMMARY = [
    "# Research:",
    "## Summary",
    "## Affected Domains",
    "## Domain Research",
]
```

### Proposal Validator - proposal.md Required Sections

```python
REQUIRED_SECTIONS_PROPOSAL = [
    "# Proposal:",
    "## Approach",
    "## Acceptance Criteria",
]
```

### Proposal Validator - tasks.md Structure

```python
def validate_tasks_yaml(content):
    """Validate tasks.md has valid YAML task entries."""
    errors = []

    # Extract YAML from code fence if present
    yaml_match = re.search(r'```ya?ml\n(.*?)```', content, re.DOTALL)
    yaml_text = yaml_match.group(1) if yaml_match else content

    # Find all task entries
    task_ids = re.findall(r'- id:\s*"?([^"\s]+)"?', yaml_text)
    if not task_ids:
        errors.append("No task entries found (expected '- id: T<N>' entries)")
        return errors

    # Check each task has required fields
    task_blocks = re.split(r'(?=- id:)', yaml_text)
    for block in task_blocks:
        if not block.strip():
            continue
        id_match = re.search(r'- id:\s*"?([^"\s]+)"?', block)
        if not id_match:
            continue
        task_id = id_match.group(1)

        if "subject:" not in block:
            errors.append(f"Task {task_id}: missing required field 'subject'")
        if "agent:" not in block:
            errors.append(f"Task {task_id}: missing required field 'agent'")
        if "blockedBy:" not in block:
            errors.append(f"Task {task_id}: missing required field 'blockedBy'")

    # Validate T-FINALIZE wiring if model tasks exist
    has_model_tasks = bool(re.search(r'agent:\s*judo-model-designer', yaml_text))
    has_finalize = "T-FINALIZE" in yaml_text

    if has_model_tasks and not has_finalize:
        errors.append("Model tasks found but T-FINALIZE sentinel is missing")

    if has_finalize:
        # Check that T-FINALIZE blockedBy includes all model task IDs
        finalize_block = ""
        for block in task_blocks:
            if "T-FINALIZE" in block and "- id:" in block:
                finalize_block = block
                break

        if finalize_block:
            # Check code tasks depend on T-FINALIZE
            code_agents = ["judo-backend-developer", "judo-frontend-developer",
                           "judo-integration-testing", "judo-e2e-testing"]
            for block in task_blocks:
                for agent in code_agents:
                    if agent in block and "T-FINALIZE" not in block:
                        id_m = re.search(r'- id:\s*"?([^"\s]+)"?', block)
                        if id_m:
                            errors.append(
                                f"Task {id_m.group(1)} (agent: {agent}) "
                                f"must include T-FINALIZE in blockedBy"
                            )

    return errors
```

### Verification Validator - Required Structure

```python
REQUIRED_SECTIONS_VERIFICATION = [
    "# Verification Report",
    "## Acceptance Criteria Checks",
    "## Summary",
]

def validate_verification(content):
    errors = []

    for section in REQUIRED_SECTIONS_VERIFICATION:
        if section not in content:
            errors.append(f"Missing required section: {section}")

    # Check for pass/fail table
    if "| #" not in content or "| Criterion" not in content or "Status" not in content:
        errors.append("Missing acceptance criteria table (expected | # | Criterion | Status | Evidence |)")

    # Check for gap list if failures detected
    if "FAIL" in content and "## Gap List" not in content:
        errors.append("FAIL criteria found but no ## Gap List section (required when failures exist)")

    return errors
```

### Backpropagator Validator - Append-Only Check

```python
def validate_backpropagator_proposal(content):
    """Validate proposal.md preserves original + has Gap Fixes."""
    errors = []

    # Must have original sections preserved
    if "## Approach" not in content:
        errors.append("Original '## Approach' section missing (append-only violation)")
    if "## Acceptance Criteria" not in content:
        errors.append("Original '## Acceptance Criteria' section missing (append-only violation)")

    # Must have gap fixes section appended
    if "## Gap Fixes" not in content:
        errors.append("Missing '## Gap Fixes' section (backpropagator must append gap fixes)")

    return errors


def validate_backpropagator_tasks(content):
    """Validate tasks.md has fix tasks with fix_for field."""
    errors = []

    # Must have at least one fix task
    fix_tasks = re.findall(r'subject:\s*"Fix:', content)
    if not fix_tasks:
        errors.append("No fix tasks found (expected 'subject: \"Fix: ...\"' entries)")

    # Each fix task should have fix_for traceability
    task_blocks = re.split(r'(?=- id:)', content)
    for block in task_blocks:
        if "Fix:" in block and "fix_for:" not in block:
            id_match = re.search(r'- id:\s*"?([^"\s]+)"?', block)
            if id_match:
                errors.append(f"Fix task {id_match.group(1)}: missing 'fix_for' traceability field")

    return errors
```

### Frontmatter Addition for Researchers (no existing PostToolUse)

```yaml
# BEFORE (current state)
hooks:
  PreToolUse:
    - matcher: "Bash|Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-researcher-guard.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"

# AFTER (with validator added)
hooks:
  PreToolUse:
    - matcher: "Bash|Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-researcher-guard.py"
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/validators/researcher-validator.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
```

### Frontmatter Addition for Agents with Existing PostToolUse (track_files.py)

```yaml
# BEFORE (current state - e.g., judo-proposal-writer)
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"

# AFTER (validator added alongside track_files)
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/validators/proposal-writer-validator.py"
```

### fullstack-project.yaml Registration Entry

```yaml
  # JUDOSPEC - Output Format Validator Hooks (only when enableAgentCli=true)
  - name: .claude/hooks/judospec/validators/researcher-validator.py
    pathExpression: "'.claude/hooks/judospec/validators/researcher-validator.py'"
    templateName: .claude/hooks/judospec/validators/researcher-validator.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| No output validation | Guard hooks only (PreToolUse) | Phase 1-2 | Guards control WHERE agents write, not WHAT they write |
| Agent instructions only | Agent instructions + PostToolUse validators | Phase 5 | Programmatic enforcement catches format drift |

**Key insight:** Guards (PreToolUse) control **where** agents can write. Validators (PostToolUse) control **what** agents write. This is defense-in-depth for output quality.

## Critical Semantics: PostToolUse Exit Code 2

Per the official Claude Code docs (verified 2026-02-10):

| Hook Event | Can Block? | Exit Code 2 Behavior |
|------------|-----------|---------------------|
| PreToolUse | **Yes** | Blocks the tool call |
| PostToolUse | **No** | Shows stderr to Claude (tool already ran) |

**What this means for Phase 5:**
- The file IS already written when the validator runs
- Exit 2 sends the stderr message to the agent as feedback
- The agent sees the error and should re-write the file correctly
- This is a **feedback loop**, not a hard block
- The `decision: "block"` JSON output pattern also works and "prompts Claude with the reason"
- The success criteria "exit 2 to block malformed writes, giving agents immediate feedback to self-correct" refers to this feedback mechanism

**Recommendation:** Use exit 2 with descriptive stderr (matching guard hook convention) rather than JSON `decision: "block"` output. This is simpler, consistent with all existing hooks in the project, and the success criteria explicitly call for exit 2.

## Agent-to-Validator Mapping

| Agent | Files Written | Validator Script | New PostToolUse Section? |
|-------|---------------|------------------|--------------------------|
| judo-model-researcher | research/model.md | researcher-validator.py | YES (new) |
| judo-backend-researcher | research/backend.md | researcher-validator.py | YES (new) |
| judo-frontend-researcher | research/frontend.md | researcher-validator.py | YES (new) |
| judo-research-summarizer | research.md | summarizer-validator.py | NO (append to existing) |
| judo-proposal-writer | proposal.md, tasks.md | proposal-writer-validator.py | NO (append to existing) |
| judo-verifier | verification.md | verifier-validator.py | NO (append to existing) |
| judo-change-backpropagator | proposal.md, tasks.md | backpropagator-validator.py | NO (append to existing) |

**Shared validator:** All 3 researchers share one validator script that dispatches based on file path suffix (model.md, backend.md, frontend.md). Each domain has its own required sections.

**Total new files:** 5 validator `.py.hbs` templates + 5 `fullstack-project.yaml` entries + 7 agent frontmatter edits + 1 hook-conventions.md update

## Required Format Specifications (from Agent Templates)

### Model Researcher Output (research/model.md)

Required: `# Model Research:`, `**Date:**`, `**Researcher:**`, `## Summary`, `## Entities`, `## Relations`

### Backend Researcher Output (research/backend.md)

Required: `# Backend Research:`, `**Date:**`, `**Researcher:**`, `## Summary`, `## Interceptors`

### Frontend Researcher Output (research/frontend.md)

Required: `# Frontend Research:`, `**Date:**`, `**Researcher:**`, `## Summary`, `## Components`

### Research Summarizer Output (research.md)

Required: `# Research:`, `**Date:**`, `## Summary`, `## Affected Domains`, `## Domain Research`

### Proposal Writer Output - proposal.md

Required: `# Proposal:`, `**Date:**`, `## Approach`, `## Acceptance Criteria`

### Proposal Writer Output - tasks.md

Required: At least one `- id:` entry, each with `subject:`, `agent:`, `blockedBy:`; T-FINALIZE wiring when model tasks present

### Verifier Output (verification.md)

Required: `# Verification Report`, `**Date:**`, `## Acceptance Criteria Checks` (with table), `## Summary`; `## Gap List` when FAILs exist

### Backpropagator Output - proposal.md (append-only)

Required: Original `## Approach` and `## Acceptance Criteria` preserved, plus `## Gap Fixes` appended

### Backpropagator Output - tasks.md (fix tasks)

Required: Fix task entries with `subject: "Fix: ..."` pattern and `fix_for:` traceability

## Open Questions

1. **Should spec.md writes be validated?**
   - What we know: proposal-writer can write spec.md, but there is no format specification for it
   - What's unclear: Whether delta specs have a required structure
   - Recommendation: Skip spec.md validation for now (exit 0 passthrough). Add later when spec format is defined.

2. **Should the hook-conventions.md be updated with a new "Validator" hook category?**
   - What we know: Current categories are Guard (fail-closed), Tracking (fail-open), and Utility (fail-open, may modify). Validators don't fit neatly -- they are PostToolUse but use exit 2 for feedback.
   - What's unclear: Whether to add a 4th category or subsume under existing ones
   - Recommendation: Add a "Validator Hooks (feedback)" category to hook-conventions.md. They are PostToolUse hooks that provide format feedback via exit 2, distinct from tracking hooks that fail-open.

3. **Performance target for validators**
   - What we know: track_files.py has a `<100ms` target. Validators parse content with regex.
   - What's unclear: Whether large research files slow down regex matching
   - Recommendation: Content validation via regex is O(n) in file size and should be well under 100ms for typical markdown files (< 50KB). No special optimization needed.

## Sources

### Primary (HIGH confidence)
- Claude Code Hooks Reference (official docs): https://code.claude.com/docs/en/hooks -- Full PostToolUse input schema, exit code semantics, and decision control
- Codebase: `.claude/skills/docwriter/validator.py` -- Reference implementation of PostToolUse Write-matched validator
- Codebase: `.claude/docs/hook-conventions.md.hbs` -- Hook categorization (guard, tracking, utility)
- Codebase: Agent templates in `.claude/agents/judo-*.md.hbs` -- Output format specifications
- Codebase: Guard hooks in `.claude/hooks/judospec/guards/*.py.hbs` -- exit(2), stderr, JSON parsing patterns
- Codebase: `fullstack-project.yaml` -- Template registration pattern and conditionExpression

### Secondary (MEDIUM confidence)
- Codebase: `.claude/hooks/judospec/registry/track_files.py.hbs` -- PostToolUse hook coexistence pattern
- Codebase: `.claude/hooks/judospec/mermaid/strip.py.hbs` -- PostToolUse hook that reads tool_response

### Tertiary (LOW confidence)
- None. All findings verified against official docs and codebase.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - Python stdlib only, all patterns verified in existing codebase
- Architecture: HIGH - Direct extension of established guard/tracking hook patterns
- Pitfalls: HIGH - Derived from actual codebase structure and official documentation
- PostToolUse semantics: HIGH - Verified against official Claude Code docs (exit 2 = feedback, not block)
- Format specifications: HIGH - Extracted directly from committed agent templates
- T-FINALIZE wiring validation: HIGH - Logic extracted from apply command (04-01)

**Research date:** 2026-02-10
**Valid until:** 2026-03-10 (stable -- hook API unlikely to change)
