#!/usr/bin/env python3
"""
Validator hook script for docwriter skill.
Validates that command files in .claude/commands/ have required structure.

Triggered via PostToolUse hook on Write tool.

Exit codes:
  0 - Allow (validation passed or file not a command)
  2 - Block (validation failed, error message on stderr)
"""

import json
import sys
import re
import fnmatch


def parse_hook_input():
    """Parse JSON input from stdin. Returns file_path or None on error."""
    try:
        data = json.load(sys.stdin)
        # Hook input structure: { "tool_input": { "file_path": "..." } }
        return data.get("tool_input", {}).get("file_path")
    except (json.JSONDecodeError, AttributeError):
        return None


def matches_command_pattern(file_path):
    """Check if file path matches .claude/commands/**/*.md.hbs pattern."""
    if not file_path:
        return False
    # Normalize path separators
    normalized = file_path.replace("\\", "/")
    # Check for .claude/commands/ anywhere in path with .md.hbs extension
    return ".claude/commands/" in normalized and normalized.endswith(".md.hbs")


def read_file_content(file_path):
    """Read file content. Returns None on error."""
    try:
        with open(file_path, "r", encoding="utf-8") as f:
            return f.read()
    except (IOError, OSError):
        return None


def extract_frontmatter(content):
    """Extract YAML frontmatter from content. Returns (frontmatter_str, has_frontmatter)."""
    if not content.startswith("---"):
        return None, False

    # Find the closing ---
    end_match = re.search(r"\n---\s*\n", content[3:])
    if not end_match:
        return None, False

    frontmatter = content[3:3 + end_match.start()]
    return frontmatter, True


def validate_frontmatter(frontmatter):
    """Validate required frontmatter fields. Returns list of errors."""
    errors = []

    if frontmatter is None:
        errors.append("Missing YAML frontmatter (must start with ---)")
        return errors

    # Check for required fields (simple string matching, not full YAML parsing)
    if "description:" not in frontmatter:
        errors.append("Missing required frontmatter field: description")

    if "user-invocable:" not in frontmatter:
        errors.append("Missing required frontmatter field: user-invocable")

    return errors


def validate_task_protocol(content):
    """Validate Task Management Protocol section. Returns list of errors."""
    errors = []

    # Check main section
    if "## Task Management Protocol" not in content:
        errors.append("Missing required section: ## Task Management Protocol")
        return errors  # Can't check subsections if main section missing

    # Check subsections
    if "### Initialization Requirement" not in content:
        errors.append("Missing required subsection: ### Initialization Requirement")

    if "### State Management Rules" not in content:
        errors.append("Missing required subsection: ### State Management Rules")

    if "### Completion Requirement" not in content:
        errors.append("Missing required subsection: ### Completion Requirement")

    return errors


def validate_orchestrator_instructions(content):
    """Validate Orchestrator Instructions section. Returns list of errors."""
    errors = []

    # Check main section
    if "## Orchestrator Instructions" not in content:
        errors.append("Missing required section: ## Orchestrator Instructions")
        return errors

    # Check for at least one Step
    if "### Step" not in content:
        errors.append("Orchestrator Instructions must have at least one ### Step subsection")

    return errors


def validate_no_absolute_paths(content):
    """Check for absolute paths that should use @ syntax. Returns list of errors."""
    errors = []

    # Patterns that indicate absolute paths
    absolute_patterns = [
        (r'/home/[^\s\'"]+', "Absolute path starting with /home/"),
        (r'/Users/[^\s\'"]+', "Absolute path starting with /Users/"),
    ]

    lines = content.split('\n')
    for line_num, line in enumerate(lines, 1):
        # Skip lines that are in code blocks showing examples
        # (simple heuristic: if line contains "SHALL" or is describing a pattern)
        if "SHALL" in line:
            continue

        for pattern, desc in absolute_patterns:
            matches = re.findall(pattern, line)
            for match in matches:
                # Ignore if it's in a "rejected" example context
                if "✗" in line or "rejected" in line.lower():
                    continue
                errors.append(f"Line {line_num}: {desc} found: {match[:50]}... (use @.claude/... syntax instead)")

    return errors


def validate_command_file(file_path):
    """Run all validations on a command file. Returns list of errors."""
    content = read_file_content(file_path)
    if content is None:
        # Can't read file, allow it (might be deleted or permission issue)
        return []

    errors = []

    # Extract and validate frontmatter
    frontmatter, has_frontmatter = extract_frontmatter(content)
    if not has_frontmatter:
        errors.append("Missing YAML frontmatter (file must start with ---)")
    else:
        errors.extend(validate_frontmatter(frontmatter))

    # Validate Task Management Protocol
    errors.extend(validate_task_protocol(content))

    # Validate Orchestrator Instructions
    errors.extend(validate_orchestrator_instructions(content))

    # Validate no absolute paths
    errors.extend(validate_no_absolute_paths(content))

    return errors


def format_error_message(file_path, errors):
    """Format validation errors into a readable message."""
    msg = f"Validation failed for {file_path}:\n"
    for error in errors:
        msg += f"  • {error}\n"
    msg += "\nFix these issues and try again. See @command-template.md for the required structure."
    return msg


def main():
    # Parse input
    file_path = parse_hook_input()

    if file_path is None:
        # JSON parse error - allow to avoid blocking on malformed input
        sys.exit(0)

    # Check if this is a command file
    if not matches_command_pattern(file_path):
        # Not a command file, allow
        sys.exit(0)

    # Validate the command file
    errors = validate_command_file(file_path)

    if errors:
        # Validation failed - block with error message
        print(format_error_message(file_path, errors), file=sys.stderr)
        sys.exit(2)

    # Validation passed - allow
    sys.exit(0)


if __name__ == "__main__":
    main()
