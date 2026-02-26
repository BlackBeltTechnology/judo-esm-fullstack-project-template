# Phase 20: File Lifecycle Manager - Research

**Researched:** 2026-02-23
**Domain:** Python CLI script consolidation, template-driven file scaffolding, LLM marker protocols
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- Single unified script: `template_manager.py` (replaces `add_spec.py`, `scaffold_mini_apply.py`, and the wrongly-added `validate_prerequisites.py`)
- `judospec_registry.py` stays separate -- template_manager imports from it when scaffolding needs registration
- ALL file creation across the entire pipeline must go through template_manager -- commands, agents, pipe files, build logs, everything
- Subcommand-style invocation: `template_manager --command research --domains model,backend --create`
- `--create` flag: if set, creates missing files from templates; if not set, validates and returns JSON status
- `--timestamp` flag: explicitly requested by caller for files that need timestamps (build logs, pipe outputs)
- `--domains` flag: selective file creation (e.g., only scaffold model.md if model research is needed)
- JSON output (like current validate_prerequisites): structured status with missing files, producer commands, exit codes
- Gate behavior preserved: validation without `--create` returns structured JSON so commands can route user to prerequisites
- External templates at `.claude/templates/*.md.hbs` -- registered in `fullstack-project.yaml` for HBS generation
- Script copies exactly the generated templates -- modifying an HBS template regenerates without interfering with the running pipeline (detached)
- Templates contain inline custom markers telling LLMs what to fill in each segment (format: Claude's discretion during planning)
- Templates are grepable: other commands/agents can grep into specific sections without reading entire files
- New shared rule at `rules/templating-rule.md` (like xml-rule.md) -- documents the marker protocol
- Does NOT list individual templates -- all templates use the same protocol
- All commands that write into template-generated files reference this rule via `@.claude/rules/templating-rule.md`
- Commands inline the exact `template_manager` call with optional parts marked
- Commands can't read/write files -- they only pass `@` args, run scripts, delegate subagents, or ask user questions
- Each command knows its own invocation; no template discovery needed
- Remove `validate_prerequisites.py.hbs` (wrongly added, untracked)
- Remove `file-validation.md.hbs` (already deleted in git status, confirm removal)
- Remove corresponding `fullstack-project.yaml` registration for validate_prerequisites.py
- Remove references in commands that call validate_prerequisites.py (proposal, apply, archive, research)

### Claude's Discretion
- Custom marker syntax design (format for fill-in markers in templates)
- Internal subcommand structure of template_manager.py
- Template manifest format (how script discovers which templates belong to which command)
- How to handle append/replace modes (currently in add_spec.py -- needs equivalent in template_manager)

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

## Summary

Phase 20 consolidates three separate Python scripts (`add_spec.py`, `scaffold_mini_apply.py`, `validate_prerequisites.py`) into a single `template_manager.py` that handles all file lifecycle operations: validation (checking if prerequisite files exist), scaffolding (creating files from external templates), and timestamping (for build logs and pipe outputs). This script becomes the single entry point for every file creation operation in the JUDOSPEC pipeline.

The key architectural shift is moving template content out of Python f-strings (as in `add_spec.py` today) and into external `.md.hbs` templates at `.claude/templates/`. These templates are Handlebars-generated at build time (registered in `fullstack-project.yaml`), and the script reads them as static files at runtime. Templates use a custom LLM marker protocol so agents know which sections to fill in, and a new `templating-rule.md` shared rule documents this protocol.

**Primary recommendation:** Build `template_manager.py` as a single-file script with subcommand-style `--command` flag, an internal template manifest mapping commands to their files, and a dual-mode interface (validate-only JSON output by default, `--create` flag to actually scaffold). External templates use a simple, grepable `<!-- FILL: section-name -->` marker format for LLM fill-in sections.

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 (stdlib only) | 3.8+ | CLI script with argparse, pathlib, json, datetime | All existing scripts use stdlib-only Python; no pip dependencies in this project |
| Handlebars (.hbs templates) | Build-time | Template generation from `.hbs` to `.md` at Maven build | Already the template engine for the entire project (fullstack-project.yaml) |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `judospec_registry.py` | Project-local | Registry operations for mini-apply registration | When `--command mini-apply` needs to register a new change in the SQLite registry |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| HTML comment markers (`<!-- FILL: ... -->`) | Jinja2-style `{{ }}` markers | HTML comments are invisible in rendered markdown, less collision risk with HBS `{{ }}` syntax |
| Single manifest dict in Python | External JSON manifest file | External JSON adds a file; inline dict keeps everything in one script (simpler, consistent with existing patterns) |

## Architecture Patterns

### Recommended Project Structure
```
.claude/scripts/template_manager.py      # NEW: unified file lifecycle script
.claude/scripts/add_spec.py              # REMOVED: absorbed into template_manager
.claude/scripts/scaffold_mini_apply.py   # REMOVED: absorbed into template_manager
.claude/scripts/validate_prerequisites.py # REMOVED: absorbed into template_manager
.claude/templates/                        # NEW: external template directory
  research-summary.md                     # Generated from .hbs at build time
  research-model.md                       #   "
  research-backend.md                     #   "
  research-frontend.md                    #   "
  mini-apply-proposal.md                  #   "
.claude/rules/templating-rule.md          # NEW: marker protocol documentation
```

### Pattern 1: Dual-Mode CLI (Validate vs Create)
**What:** The script operates in two modes based on `--create` flag presence. Without `--create`, it checks file existence and returns structured JSON (gate mode). With `--create`, it creates missing files from templates.
**When to use:** Every command invocation. Proposal/apply/archive validate prerequisites; research/mini-apply scaffold files.
**Example:**

```python
# Gate mode (validation only): returns JSON, exit 0 = pass, exit 1 = missing
# python3 template_manager.py --command apply --change-id "my-change"
# Output: {"status": "pass", "command": "apply", ...}

# Scaffold mode: creates files from templates, returns JSON with created paths
# python3 template_manager.py --command research --change-id "my-change" --domains model,backend --create
# Output: {"status": "created", "files": [...]}
```

### Pattern 2: Internal Template Manifest
**What:** A Python dict in `template_manager.py` maps each command to its file requirements -- template source path, output path pattern, check type, and producer command hint.
**When to use:** This is the single source of truth for what files each command needs.
**Example:**

```python
MANIFEST = {
    "research": {
        "prerequisites": [],  # Research has no prerequisites
        "outputs": [
            {
                "template": ".claude/templates/research-summary.md",
                "output": "judospec/changes/{change_id}/research.md",
                "artifact": "research summary",
                "domain": None,  # Always created
            },
            {
                "template": ".claude/templates/research-model.md",
                "output": "judospec/changes/{change_id}/research/model.md",
                "artifact": "model research",
                "domain": "model",  # Only when --domains includes model
            },
            # ...
        ],
    },
    "proposal": {
        "prerequisites": [
            {
                "path": "judospec/changes/{change_id}/research.md",
                "type": "file",
                "artifact": "research",
                "producer": "/judospec:research",
                "error_message": "No research found for change '{change_id}'. Run `/judospec:research` first.",
            },
        ],
        "outputs": [],  # Proposal writer agent creates proposal.md/tasks.md
    },
    "apply": {
        "prerequisites": [
            {
                "path": "judospec/changes/{change_id}/tasks.md",
                "type": "file",
                "artifact": "task plan",
                "producer": "/judospec:proposal",
                "error_message": "No task plan found for change '{change_id}'. Run `/judospec:proposal` first.",
            },
        ],
        "outputs": [],
    },
    "archive": {
        "prerequisites": [
            {
                "path": "judospec/changes/{change_id}",
                "type": "directory",
                "artifact": "change directory",
                "producer": "/judospec:research",
                "error_message": "Change directory does not exist.",
                "fallback_path": "judospec/archived-changes/{change_id}",
            },
            {
                "path": "judospec/summaries/{change_id}.md",
                "type": "file",
                "artifact": "summary",
                "producer": "/judospec:apply",
                "error_message": "Summary not found. Run `/judospec:apply` first.",
            },
        ],
        "outputs": [],
    },
    "mini-apply": {
        "prerequisites": [],
        "outputs": [
            {
                "template": ".claude/templates/mini-apply-proposal.md",
                "output": "judospec/quick/{slug}/proposal.md",
                "artifact": "mini-apply proposal",
                "domain": None,
            },
        ],
    },
}
```

### Pattern 3: LLM Fill-In Markers (HTML Comment Convention)
**What:** External templates use HTML comment markers `<!-- FILL: section-name -->` to tell LLMs which sections to populate. The markers are invisible in rendered markdown, grepable, and collision-free with Handlebars `{{ }}` syntax.
**When to use:** Every external template in `.claude/templates/`.
**Example:**

```markdown
# Model Research: <!-- FILL: topic -->

**Date:** <!-- FILL: timestamp -->
**Researcher:** judo-model-researcher

## Summary

<!-- FILL: model-summary -->

## Entities

| Entity | Namespace | Description |
|--------|-----------|-------------|
<!-- FILL: entity-rows -->
```

### Pattern 4: Append Mode via Section Separator
**What:** For research files that already exist, `--mode append` adds a new timestamped section delimited by `---`. This preserves all previous content.
**When to use:** When the research command detects existing research files and user chooses append mode.
**Example:**

```python
# Template manager reads the existing file, appends:
# \n\n---\n\n
# Then appends a fresh section from the template (with timestamp substitution)
```

### Anti-Patterns to Avoid
- **Inline template content in Python f-strings:** This is exactly what `add_spec.py` does today -- ~250 lines of scaffold generators embedded in Python. External templates eliminate this.
- **Multiple scripts for the same lifecycle concern:** Currently three scripts handle overlapping concerns. The manifest pattern makes one script authoritative.
- **LLM-instruction-based validation:** The old `file-validation.md` rule told LLMs to check files themselves. The script does it deterministically.
- **Marker formats that collide with HBS:** Using `{{ }}` markers in `.md.hbs` templates would collide with Handlebars processing. HTML comments are inert to HBS.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Template variable substitution | Custom regex-based substitution engine | Simple `.replace()` on known placeholders (`{change_id}`, `{topic}`, `{slug}`, `{timestamp}`) | Only 4-5 variables, no conditionals needed at runtime. HBS handles the complex stuff at build time. |
| YAML parsing for manifest | External YAML parser | Python dict literal in the script | Zero external dependencies; consistent with project convention (all scripts are stdlib-only) |
| File existence checking | Complex filesystem traversal | `Path.is_file()` / `Path.is_dir()` | Already proven in `validate_prerequisites.py`; simple and reliable |

**Key insight:** The heavy template processing (Handlebars variables, conditionals) happens at build time. At runtime, `template_manager.py` only needs simple string replacement of a few known placeholders -- no template engine needed.

## Common Pitfalls

### Pitfall 1: Handlebars Marker Collision
**What goes wrong:** Using `{{ }}` syntax in `.md.hbs` templates for LLM markers causes Handlebars to try processing them at build time, producing empty strings or errors.
**Why it happens:** `.hbs` files are processed by the Maven Handlebars engine before being output as `.md` files.
**How to avoid:** Use HTML comment syntax `<!-- FILL: name -->` which Handlebars ignores completely. The `{{model.name}}` variable (the only HBS variable) uses standard HBS syntax; LLM markers use a different syntax.
**Warning signs:** Template output files contain empty strings where markers should be, or build errors referencing unknown helpers.

### Pitfall 2: Research Probe vs Validation Conflation
**What goes wrong:** The research command needs a "probe" mode (check what files exist, report status) that is distinct from validation (check prerequisites, fail if missing). Conflating these produces wrong exit codes.
**Why it happens:** `validate_prerequisites.py` already separates these -- research returns `"status": "empty"/"exists"` with exit 0, while proposal/apply/archive return `"status": "pass"/"fail"` with exit 0/1. The new script must preserve this distinction.
**How to avoid:** Research uses a separate code path that always exits 0 (probe), while other commands use the prerequisite validation path (exit 1 on missing). Document this clearly in the manifest.
**Warning signs:** Research command fails when no files exist (exit 1 instead of 0 with "empty" status).

### Pitfall 3: Mini-Apply Registry Import Side Effect
**What goes wrong:** The mini-apply scaffolder imports `judospec_registry.py` and calls `upsert_change()` to register the new change. If `template_manager.py` doesn't replicate this, mini-apply changes won't appear in the dashboard.
**Why it happens:** `scaffold_mini_apply.py` combines file creation with registry registration. The new script must do both.
**How to avoid:** For the `mini-apply` command specifically, after creating files with `--create`, also call `upsert_change()` from `judospec_registry.py`. This is the only command that needs registry interaction in template_manager.
**Warning signs:** Mini-apply changes don't appear in `/judospec:resume` dashboard.

### Pitfall 4: Global Research Path Variance
**What goes wrong:** Research supports three destination modes: `--global` (writes to `judospec/research/`), `--change-id` (writes to `judospec/changes/<id>/research/`), and `--new-change` (auto-generates slug). The output path templates must be parameterized correctly.
**Why it happens:** `add_spec.py` uses `--global`, `--change-id`, and `--new-change` flags to determine the base directory. The manifest needs to support this routing.
**How to avoid:** The research manifest entries use a `{destination}` placeholder that the script resolves based on flags before applying to output paths. The `--command research` flag works with `--global` or `--change-id` to set the destination.
**Warning signs:** Files created in wrong directories; global research overwrites change-specific research or vice versa.

### Pitfall 5: fullstack-project.yaml Registration Mismatch
**What goes wrong:** Adding new template files at `.claude/templates/*.md.hbs` without registering them in `fullstack-project.yaml` means they won't be generated at build time.
**Why it happens:** The HBS-to-MD generation requires explicit YAML registration.
**How to avoid:** Every `.hbs` template in `.claude/templates/` must have a corresponding entry in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`.
**Warning signs:** Template files don't appear in the generated consumer project.

### Pitfall 6: Forgetting to Update Command Templates
**What goes wrong:** Replacing three scripts with one means every command that calls the old scripts must be updated. Missing a reference leaves the command calling a non-existent script.
**Why it happens:** References are scattered across 5+ `.md.hbs` command/agent files.
**How to avoid:** Use grep to find all references before starting: `add_spec.py` (research.md.hbs, judo-archiver.md.hbs), `scaffold_mini_apply.py` (AGENTS.md.hbs), `validate_prerequisites.py` (apply.md.hbs, proposal.md.hbs, archive.md.hbs, research.md.hbs). Update all in the same plan wave.
**Warning signs:** Commands fail at runtime with "file not found" for the old script names.

## Code Examples

### Example 1: template_manager.py Core Structure

```python
#!/usr/bin/env python3
"""
JUDOSPEC Template Manager - Centralized file lifecycle (validate/scaffold).

Usage:
    # Validate prerequisites (gate mode)
    python3 template_manager.py --command apply --change-id "my-change"

    # Scaffold files from templates
    python3 template_manager.py --command research --change-id "my-change" --domains model,backend --create

    # Mini-apply scaffold with registry registration
    python3 template_manager.py --command mini-apply --slug "fix-search" --title "Fix search" --create

    # Research probe (check existing files)
    python3 template_manager.py --command research --change-id "my-change" --destination "judospec/changes/my-change"
"""

import argparse
import json
import os
import re
import sys
from datetime import datetime, date
from pathlib import Path
from typing import Any, Dict, List, Optional

# Import judospec_registry for mini-apply registration
sys.path.insert(0, os.path.join(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()), ".claude", "scripts"))

TIMESTAMP_FMT = "%Y-%m-%dT%H:%M:%S"
SECTION_SEPARATOR = "\n\n---\n\n"
TEMPLATES_DIR = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())) / ".claude" / "templates"

# Internal manifest -- maps commands to prerequisites and output templates
MANIFEST = { ... }  # As shown in Pattern 2 above

def validate(command, change_id):
    """Check prerequisites, return JSON with status pass/fail."""
    ...

def probe_research(destination, change_id):
    """Check which research outputs exist, return JSON with status empty/exists."""
    ...

def scaffold(command, change_id, domains, mode, topic, slug, title, description, timestamp):
    """Create files from templates, return JSON with created file list."""
    ...

def load_template(template_name):
    """Read a template from .claude/templates/ directory."""
    path = TEMPLATES_DIR / template_name
    return path.read_text()

def fill_placeholders(content, **kwargs):
    """Replace {key} placeholders in template content."""
    for key, value in kwargs.items():
        content = content.replace(f"{{{key}}}", str(value))
    return content
```

### Example 2: External Template with LLM Markers

```markdown
# Research: {topic}

**Date:** {timestamp}

## Summary

<!-- FILL: research-summary -->

## Affected Domains

| Domain | Status | Key Findings |
|--------|--------|--------------|
<!-- FILL: domain-table -->

## Cross-Domain Relationships

<!-- FILL: cross-domain -->

## Knowledge References

Skills used by researchers:
- judo-model-researcher: judo-model-docs, judo-model-cli-readonly
- judo-backend-researcher: judo-backend-docs, judo-model-cli-readonly
- judo-frontend-researcher: judo-frontend-docs, judo-model-cli-readonly

## Spec References

<!-- FILL: spec-references -->
```

### Example 3: Command Integration (research.md.hbs updated call)

```markdown
### Step 3: Check for Existing Research

Probe for existing research files at the destination:

\`\`\`bash
PROBE=$(python3 .claude/scripts/template_manager.py --command research --change-id "<change-id>" --destination "<destination>")
\`\`\`

### Step 4: Run Setup Script

**For replace mode:**
\`\`\`bash
python3 .claude/scripts/template_manager.py --command research \
  --change-id "<id>" --topic "<topic>" --mode replace --create \
  [--domains model,backend,frontend] [--global]
\`\`\`

**For append mode:**
\`\`\`bash
python3 .claude/scripts/template_manager.py --command research \
  --change-id "<id>" --topic "<topic>" --mode append --create \
  [--domains model,backend,frontend]
\`\`\`

**For merge mode:** Skip -- proceed directly to Step 5.
```

### Example 4: templating-rule.md Shared Rule Content

```markdown
# Template Marker Protocol

This rule defines how LLM agents interact with template-generated files.

## Marker Format

Templates use HTML comment markers to indicate fill-in sections:

\`\`\`
<!-- FILL: section-name -->
\`\`\`

## Agent Instructions

When writing to a template-generated file:
1. **Locate markers:** Search for `<!-- FILL: ... -->` comments
2. **Replace markers:** Replace each marker with your content
3. **Preserve structure:** Do not modify text outside marker locations
4. **Remove markers:** After filling, the marker comment should be gone (replaced by content)

## Grepping Templates

To find a specific section in a file without reading the whole thing:
\`\`\`bash
grep -n "FILL:" <file-path>
\`\`\`

This lists all unfilled sections with line numbers.
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Inline f-string templates in Python | External `.md` template files read at runtime | Phase 20 (this phase) | Decouples template content from script logic; templates editable without touching Python |
| Three separate scripts | Single `template_manager.py` | Phase 20 | Single entry point, consistent CLI interface, one manifest |
| LLM-instruction-based file validation (file-validation.md rule) | Script-based deterministic validation | Phase 19 introduced validate_prerequisites.py; Phase 20 consolidates | Deterministic, not prompt-dependent |

## Open Questions

1. **Marker syntax: HTML comments vs custom prefix**
   - What we know: HTML comments `<!-- FILL: name -->` are invisible in rendered markdown, ignored by Handlebars, and easily grepable
   - What's unclear: Whether `<!-- FILL: -->` is distinctive enough for LLMs to reliably detect, or if a more unique syntax (e.g., `%%FILL:name%%`) would be better
   - Recommendation: Use `<!-- FILL: name -->` -- HTML comments are a well-understood convention, LLMs handle them reliably, and they render cleanly. If issues arise, the marker format is defined in one place (templating-rule.md) and can be changed.

2. **Append section templates: separate or embedded in main template**
   - What we know: `add_spec.py` has separate `create_*_append_section()` functions for each file. The append section is a subset of the full template.
   - What's unclear: Should append templates be separate files (e.g., `research-model-append.md`) or should the script extract a subsection from the main template?
   - Recommendation: Use separate append template files. This keeps each file simple and the script logic trivial (read file, write content). The alternative (extracting subsections) adds complexity for minimal benefit.

3. **Archiver's add_spec.py call for global research bootstrap**
   - What we know: `judo-archiver.md.hbs` calls `add_spec.py --global --topic "<change-id>" --mode replace` to bootstrap global research files
   - What's unclear: Whether the archiver should also use `template_manager.py` or continue with a direct Write
   - Recommendation: Update archiver to call `template_manager.py --command research --global --topic "<change-id>" --create` for consistency. This aligns with the "ALL file creation goes through template_manager" decision.

## Existing Code Inventory

### Scripts to Remove
| Script | Lines | Callers | Absorbed By |
|--------|-------|---------|-------------|
| `add_spec.py.hbs` | 535 | research.md.hbs (2 calls), judo-archiver.md.hbs (1 call) | `template_manager.py` research/global commands |
| `scaffold_mini_apply.py.hbs` | 134 | AGENTS.md.hbs (1 call) | `template_manager.py` mini-apply command |
| `validate_prerequisites.py.hbs` | 223 | research.md.hbs, proposal.md.hbs, apply.md.hbs, archive.md.hbs | `template_manager.py` validate mode (no --create) |

### Files to Update (callers)
| File | Current Call | New Call |
|------|-------------|----------|
| `research.md.hbs` | `validate_prerequisites.py --command research` | `template_manager.py --command research` (probe) |
| `research.md.hbs` | `add_spec.py [flags] --topic "<topic>" --mode <mode>` | `template_manager.py --command research [flags] --topic "<topic>" --mode <mode> --create` |
| `proposal.md.hbs` | `validate_prerequisites.py --command proposal` | `template_manager.py --command proposal` |
| `apply.md.hbs` | `validate_prerequisites.py --command apply` | `template_manager.py --command apply` |
| `archive.md.hbs` | `validate_prerequisites.py --command archive` | `template_manager.py --command archive` |
| `AGENTS.md.hbs` | `scaffold_mini_apply.py --slug <slug>` | `template_manager.py --command mini-apply --slug <slug> --title "<title>" --create` |
| `judo-archiver.md.hbs` | `add_spec.py --global --topic "<id>"` | `template_manager.py --command research --global --topic "<id>" --create` |
| `command-template.md` (docwriter) | `validate_prerequisites.py` reference | `template_manager.py` reference |

### YAML Registration Changes
| Action | Entry |
|--------|-------|
| REMOVE | `.claude/scripts/validate_prerequisites.py` (lines 1222-1227) |
| REMOVE | `.claude/scripts/add_spec.py` (lines 933-938) |
| REMOVE | `.claude/scripts/scaffold_mini_apply.py` (lines 1243-1248) |
| ADD | `.claude/scripts/template_manager.py` |
| ADD | `.claude/templates/research-summary.md` |
| ADD | `.claude/templates/research-model.md` |
| ADD | `.claude/templates/research-backend.md` |
| ADD | `.claude/templates/research-frontend.md` |
| ADD | `.claude/templates/research-summary-append.md` |
| ADD | `.claude/templates/research-model-append.md` |
| ADD | `.claude/templates/research-backend-append.md` |
| ADD | `.claude/templates/research-frontend-append.md` |
| ADD | `.claude/templates/mini-apply-proposal.md` |
| ADD | `.claude/rules/templating-rule.md` |

## Sources

### Primary (HIGH confidence)
- Codebase analysis: `add_spec.py.hbs` (535 lines), `scaffold_mini_apply.py.hbs` (134 lines), `validate_prerequisites.py.hbs` (223 lines)
- Codebase analysis: `fullstack-project.yaml` registration patterns (1290 lines, well-established convention)
- Codebase analysis: All 4 command templates that call the scripts being replaced
- Codebase analysis: `xml-rule.md.hbs`, `task-protocol.md.hbs`, `arg-resolution.md.hbs` for shared rule pattern
- CONTEXT.md user decisions locked on 2026-02-23

### Secondary (MEDIUM confidence)
- Phase 19 patterns (DRY-01 through DRY-04) for shared rule creation and command integration patterns

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - stdlib-only Python, Handlebars templates -- no new dependencies, established patterns
- Architecture: HIGH - consolidation of well-understood scripts with clear interfaces; manifest pattern proven in validate_prerequisites.py
- Pitfalls: HIGH - all pitfalls identified from direct codebase analysis of existing scripts and their callers

**Research date:** 2026-02-23
**Valid until:** 2026-03-23 (stable -- internal tooling, no external dependency drift)
