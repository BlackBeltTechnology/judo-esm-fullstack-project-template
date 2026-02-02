#!/usr/bin/env python3
"""
Validate and fix .claude/ entries in fullstack-project.yaml

This script:
1. Scans the .claude directory for all template files (.hbs)
2. Parses fullstack-project.yaml to find entries with name starting with ".claude/"
3. Compares actual files with registered entries
4. Reports mismatches (missing entries, wrong templateName, wrong pathExpression)
5. Can auto-fix the yaml file with --fix flag

Usage:
    python validate-claude-entries.py                    # Dry run - show issues
    python validate-claude-entries.py --fix             # Fix issues in-place
    python validate-claude-entries.py --output fixed.yaml  # Write fixed yaml to file
"""

import argparse
import os
import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple


def find_claude_files(base_dir: Path) -> Dict[str, str]:
    """
    Find all files in .claude directory and return mapping of:
    output_path (without .hbs) -> template_path (with .hbs)
    """
    claude_dir = base_dir / ".claude"
    if not claude_dir.exists():
        print(f"Error: .claude directory not found at {claude_dir}")
        sys.exit(1)

    files = {}
    for file_path in claude_dir.rglob("*"):
        if file_path.is_file():
            rel_path = file_path.relative_to(base_dir)
            template_name = str(rel_path)

            # Output name removes .hbs extension if present
            if template_name.endswith(".hbs"):
                output_name = template_name[:-4]  # Remove .hbs
            else:
                output_name = template_name

            files[output_name] = template_name

    return files


def normalize_path_expression(path_expr: str) -> str:
    """
    Normalize pathExpression by removing surrounding quotes.
    Handles formats like: "'.claude/path'" -> .claude/path
    """
    if path_expr is None:
        return None
    # Remove outer double quotes and inner single quotes
    path_expr = path_expr.strip()
    if path_expr.startswith('"') and path_expr.endswith('"'):
        path_expr = path_expr[1:-1]
    if path_expr.startswith("'") and path_expr.endswith("'"):
        path_expr = path_expr[1:-1]
    return path_expr


def format_path_expression(path: str) -> str:
    """Format a path as pathExpression value with proper quoting."""
    return f"\"'{path}'\""


def parse_yaml_entries(yaml_content: str) -> List[Dict]:
    """
    Parse the YAML content and extract all template entries.
    Returns list of dicts with: name, pathExpression, templateName, start_line, end_line
    """
    entries = []
    lines = yaml_content.split("\n")

    current_entry = None
    entry_start = None

    for i, line in enumerate(lines):
        # Check for new entry starting with "- name:"
        match = re.match(r"^  - name: (.+)$", line)
        if match:
            # Save previous entry if exists
            if current_entry:
                current_entry["end_line"] = i - 1
                entries.append(current_entry)

            current_entry = {
                "name": match.group(1).strip(),
                "start_line": i,
                "pathExpression": None,
                "pathExpression_raw": None,
                "templateName": None,
                "actorTypeBased": None,
                "copy": None,
                "permission": None,
            }
            entry_start = i
            continue

        if current_entry:
            # Parse pathExpression
            match = re.match(r"^    pathExpression: (.+)$", line)
            if match:
                raw_value = match.group(1).strip()
                current_entry["pathExpression_raw"] = raw_value
                current_entry["pathExpression"] = normalize_path_expression(raw_value)
                continue

            # Parse templateName
            match = re.match(r"^    templateName: (.+)$", line)
            if match:
                current_entry["templateName"] = match.group(1).strip()
                continue

            # Parse actorTypeBased
            match = re.match(r"^    actorTypeBased: (.+)$", line)
            if match:
                current_entry["actorTypeBased"] = match.group(1).strip()
                continue

            # Parse copy
            match = re.match(r"^    copy: (.+)$", line)
            if match:
                current_entry["copy"] = match.group(1).strip()
                continue

            # Parse permission
            match = re.match(r"^    permission: (.+)$", line)
            if match:
                current_entry["permission"] = match.group(1).strip()
                continue

    # Don't forget the last entry
    if current_entry:
        current_entry["end_line"] = len(lines) - 1
        entries.append(current_entry)

    return entries


def filter_claude_entries(entries: List[Dict]) -> List[Dict]:
    """Filter entries that have name starting with .claude/"""
    return [e for e in entries if e["name"].startswith(".claude/")]


def compute_expected_values(output_name: str, template_name: str) -> Dict:
    """
    Given an output file name and template name, compute expected YAML values.
    """
    return {
        "name": output_name,
        "pathExpression": output_name,
        "templateName": template_name,
    }


def find_issues(
    actual_files: Dict[str, str], yaml_entries: List[Dict]
) -> Tuple[List[str], List[Dict], List[Dict]]:
    """
    Compare actual files with YAML entries.
    Returns:
    - missing_in_yaml: files that exist but aren't registered
    - wrong_entries: entries with incorrect templateName or pathExpression
    - extra_in_yaml: entries for files that don't exist
    """
    registered_names = {e["name"] for e in yaml_entries}
    actual_names = set(actual_files.keys())

    # Files missing from YAML
    missing_in_yaml = sorted(actual_names - registered_names)

    # Entries for non-existent files
    extra_in_yaml = []
    for entry in yaml_entries:
        if entry["name"] not in actual_names:
            extra_in_yaml.append(entry)

    # Entries with wrong values
    wrong_entries = []
    for entry in yaml_entries:
        name = entry["name"]
        if name not in actual_files:
            continue  # Already handled in extra_in_yaml

        expected_template = actual_files[name]
        issues = []

        # Check templateName
        if entry["templateName"] != expected_template:
            issues.append(
                f"templateName: expected '{expected_template}', got '{entry['templateName']}'"
            )

        # Check pathExpression (normalized should match name)
        if entry["pathExpression"] != name:
            issues.append(
                f"pathExpression: expected '{name}', got '{entry['pathExpression']}'"
            )

        if issues:
            wrong_entries.append(
                {
                    "entry": entry,
                    "expected_template": expected_template,
                    "issues": issues,
                }
            )

    return missing_in_yaml, wrong_entries, extra_in_yaml


def generate_yaml_entry(
    output_name: str, template_name: str, actor_type_based: str = "false"
) -> str:
    """Generate a YAML entry for a template file."""
    path_expr = format_path_expression(output_name)
    return f"""  - name: {output_name}
    pathExpression: {path_expr}
    templateName: {template_name}
    actorTypeBased: {actor_type_based}
"""


def fix_yaml_content(
    yaml_content: str,
    actual_files: Dict[str, str],
    yaml_entries: List[Dict],
    missing_in_yaml: List[str],
    wrong_entries: List[Dict],
    extra_in_yaml: List[Dict],
) -> str:
    """
    Fix the YAML content by:
    1. Correcting wrong templateName/pathExpression values
    2. Adding missing entries
    3. Optionally removing extra entries (commented out)
    """
    lines = yaml_content.split("\n")

    # Fix wrong entries by replacing lines
    for wrong in wrong_entries:
        entry = wrong["entry"]
        expected_template = wrong["expected_template"]
        expected_path_expr = format_path_expression(entry["name"])

        # Find and fix the lines
        for i in range(entry["start_line"], entry["end_line"] + 1):
            line = lines[i]

            # Fix templateName
            if line.strip().startswith("templateName:"):
                lines[i] = f"    templateName: {expected_template}"

            # Fix pathExpression
            if line.strip().startswith("pathExpression:"):
                lines[i] = f"    pathExpression: {expected_path_expr}"

    # Reconstruct content
    fixed_content = "\n".join(lines)

    # Add missing entries at the end (before any trailing content)
    if missing_in_yaml:
        # Find where to insert - look for the last .claude entry or end of templates section
        new_entries = []
        for name in missing_in_yaml:
            template = actual_files[name]
            new_entries.append(generate_yaml_entry(name, template))

        # Insert before the last empty lines
        fixed_lines = fixed_content.rstrip().split("\n")

        # Add a comment and the new entries
        fixed_lines.append("")
        fixed_lines.append("  # Auto-generated entries for .claude files")
        for entry in new_entries:
            fixed_lines.extend(entry.rstrip().split("\n"))

        fixed_content = "\n".join(fixed_lines) + "\n"

    return fixed_content


def main():
    parser = argparse.ArgumentParser(
        description="Validate and fix .claude/ entries in fullstack-project.yaml"
    )
    parser.add_argument(
        "--fix",
        action="store_true",
        help="Fix issues in-place in fullstack-project.yaml",
    )
    parser.add_argument(
        "--output",
        "-o",
        type=str,
        help="Write fixed YAML to specified file instead of in-place",
    )
    parser.add_argument(
        "--base-dir",
        type=str,
        default=".",
        help="Base directory containing .claude folder and fullstack-project.yaml",
    )
    parser.add_argument(
        "--verbose", "-v", action="store_true", help="Show detailed output"
    )

    args = parser.parse_args()

    base_dir = Path(args.base_dir).resolve()
    yaml_path = base_dir / "fullstack-project.yaml"

    if not yaml_path.exists():
        print(f"Error: fullstack-project.yaml not found at {yaml_path}")
        sys.exit(1)

    # Find all .claude files
    print("Scanning .claude directory...")
    actual_files = find_claude_files(base_dir)
    print(f"Found {len(actual_files)} files in .claude/")

    if args.verbose:
        print("\nActual files:")
        for name, template in sorted(actual_files.items()):
            print(f"  {name} -> {template}")

    # Parse YAML
    print("\nParsing fullstack-project.yaml...")
    with open(yaml_path, "r") as f:
        yaml_content = f.read()

    all_entries = parse_yaml_entries(yaml_content)
    claude_entries = filter_claude_entries(all_entries)
    print(f"Found {len(claude_entries)} .claude/ entries in YAML")

    # Find issues
    missing, wrong, extra = find_issues(actual_files, claude_entries)

    # Report issues
    has_issues = missing or wrong or extra

    if missing:
        print(f"\n❌ Missing entries ({len(missing)} files not in YAML):")
        for name in missing:
            print(f"  + {name}")
            if args.verbose:
                print(f"    templateName should be: {actual_files[name]}")

    if wrong:
        print(f"\n⚠️  Wrong entries ({len(wrong)} entries with incorrect values):")
        for item in wrong:
            entry = item["entry"]
            print(f"  ~ {entry['name']}")
            for issue in item["issues"]:
                print(f"      {issue}")

    if extra:
        print(f"\n🗑️  Extra entries ({len(extra)} entries for non-existent files):")
        for entry in extra:
            print(f"  - {entry['name']}")
            print(f"      templateName: {entry['templateName']}")

    if not has_issues:
        print("\n✅ All .claude/ entries are correct!")
        return 0

    # Fix if requested
    if args.fix or args.output:
        print("\nFixing issues...")
        fixed_content = fix_yaml_content(
            yaml_content, actual_files, claude_entries, missing, wrong, extra
        )

        output_path = args.output if args.output else yaml_path
        with open(output_path, "w") as f:
            f.write(fixed_content)

        print(f"✅ Fixed YAML written to: {output_path}")

        if missing:
            print(f"   Added {len(missing)} missing entries")
        if wrong:
            print(f"   Corrected {len(wrong)} entries")
        if extra:
            print(
                f"   Note: {len(extra)} extra entries were NOT removed (manual review needed)"
            )
    else:
        print(
            "\nRun with --fix to automatically fix issues, or --output FILE to write fixed version"
        )

    return 1 if has_issues else 0


if __name__ == "__main__":
    sys.exit(main())
