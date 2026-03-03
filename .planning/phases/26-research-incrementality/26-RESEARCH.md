# Phase 26: Research Incrementality - Research

**Researched:** 2026-03-03
**Domain:** Research pipeline delta detection, domain selection, incremental file analysis
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **Delta computation mechanism**: Registry.db `files_touched` PLUS `git diff` since last research timestamp to catch manual edits outside the pipeline. Baseline = parse `## Files Analyzed` section from each domain's existing research output. New standalone `research_delta.py` in `.claude/scripts/`. Delta output is a single flat list per domain (new + changed combined). Model domain is binary (changed vs. unchanged)
- **Domain selection flow**: After mode choice (append/merge/replace), not before. Only for non-global + append mode. Unified selection merging domain researchers and web topics (Phase 25) into one AskUserQuestion (multiSelect: true). Delta shown as informational hint per domain. All domains selectable regardless of delta. Zero-delta domains dispatch without warning
- **No-delta experience**: When ALL selected domains have zero delta, show summary with last research date and file counts, then offer three options via AskUserQuestion: "Force re-analyze anyway" / "Switch to merge mode" / "Cancel". Force re-analyze = full source file list. Switch to merge = seamlessly changes mode, dispatches immediately. Cancel = exit cleanly
- **Files Analyzed section (RSCH-05)**: Format = `- \`path/to/file.java\` -- Brief description`. ALL researcher agent templates including web researcher. Domain researchers list source file paths; web researcher lists URLs. In append mode each timestamped section gets its own list. Validation = warn-only (fail-open). File paths in backticks for regex extraction
- **research_delta.py**: Must be a template (.hbs) like all other scripts, registered in fullstack-project.yaml with `conditionExpression: "#shouldGenerateAgentCli()"`

### Claude's Discretion
- Exact placement of ## Files Analyzed section within researcher output (top vs. bottom)
- Exact regex pattern for extracting file paths from ## Files Analyzed
- Git diff strategy: how to determine the "last research timestamp" for comparison (git log, file mtime, or research section timestamp)
- How research_delta.py structures its JSON output (keys, nesting)
- How web topic auto-detection results integrate into the unified domain selection prompt formatting

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|-----------------|
| RSCH-01 | When user selects append mode, research command queries `files_touched` from registry.db and compares against source files in previous research output to build a delta list (new + changed files only) | Delta computation via `research_delta.py` script calling registry.db + git log + parsing ## Files Analyzed. Architecture pattern: standalone script returns JSON, research command consumes it |
| RSCH-02 | When not in global mode, research command presents available domains via AskUserQuestion (multiSelect: true) so user picks which domains to research | Domain selection step inserted after Step 3 (mode choice) in research.md.hbs. Unified prompt includes domain researchers + web topics with delta context hints |
| RSCH-03 | In append mode, researchers receive the delta file list and only analyze new/changed source files. If no delta exists, inform user and ask for guidance | No-delta UX flow with three options (Force/Merge/Cancel). Delta passed in researcher Task prompts as explicit file list |
| RSCH-04 | Global mode auto-detects domains as today; targeted mode uses user-selected domains only | Global mode skips domain selection entirely (existing behavior preserved). Non-global mode uses AskUserQuestion selection to filter which domains dispatch |
| RSCH-05 | Researchers include a `## Files Analyzed` section in their output listing source file paths they examined | Add section to all 3 domain researcher templates + web researcher. Backtick-enclosed paths. Validator warns if missing (fail-open). Both replace and append scaffold templates updated |
</phase_requirements>

## Summary

Phase 26 adds incremental research capability to the existing research pipeline. The core mechanism is a new `research_delta.py` script that computes which source files have changed since the last research run by combining two sources: (1) `files_touched` from registry.db (tracking apply-time modifications via the `track_files.py` PostToolUse hook on Write/Edit) and (2) `git log --name-only --since=<date>` to catch manual edits outside the pipeline. The delta is compared against file paths listed in the `## Files Analyzed` section of existing research output (added by RSCH-05) to determine what needs re-investigation.

The implementation touches 12-14 template files across three categories: (1) the research command orchestrator (`research.md.hbs`) gains a domain selection step and delta-aware dispatch logic, (2) all researcher agent templates and their scaffold templates gain `## Files Analyzed` output sections, and (3) new infrastructure (`research_delta.py.hbs`) provides the delta computation. The approach is straightforward because all building blocks exist: registry.db already tracks `files_touched`, the research command already has the append/merge/replace mode flow, and the researcher validator already uses a warn-only pattern for missing sections.

The unified domain selection prompt (merging Phase 25 web topics and Phase 26 domain selection into one AskUserQuestion) is the most architecturally significant addition. It replaces the current auto-dispatch-all-detected-domains behavior with user-curated domain selection for non-global append mode.

**Primary recommendation:** Implement bottom-up: first add `## Files Analyzed` to all researchers and scaffold templates (RSCH-05), then create `research_delta.py`, then modify `research.md.hbs` for domain selection and delta-aware dispatch.

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Python 3 (stdlib) | 3.x | Delta script implementation | All existing scripts use Python 3 stdlib (json, sqlite3, subprocess, pathlib, re, argparse) |
| SQLite3 | Built-in | Registry.db access for files_touched | Already used by judospec_registry.py |
| git CLI | System | `git log --name-only` for detecting manual changes | Already available in consumer project environment |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `re` (stdlib) | Built-in | Regex extraction of file paths from ## Files Analyzed | Parsing backtick-enclosed paths from markdown |
| `subprocess` (stdlib) | Built-in | Running git log commands | Delta computation in research_delta.py |
| `pathlib` (stdlib) | Built-in | Path resolution and comparison | Normalizing paths between registry and research output |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Standalone research_delta.py | Extending template_manager.py | Standalone is cleaner -- template_manager handles lifecycle (scaffold/probe/validate), delta is a different concern |
| git log --name-only for manual change detection | File mtime comparison | git log is authoritative for VCS-tracked changes; mtime can drift with build tools |
| Parsing ## Files Analyzed markdown | Structured JSON sidecar files | Markdown parsing is simpler, self-documenting, and consistent with the existing human-readable output philosophy |

## Architecture Patterns

### Recommended Flow for Research Command (Append Mode with Delta)

```
Step 1: Parse arguments (existing)
Step 2: Determine output destination (existing)
Step 3: Check for existing research + mode choice (existing)
Step 3.5: [NEW] Domain selection (non-global + append only)
  - Call research_delta.py to get per-domain delta info
  - Build unified AskUserQuestion with domain + web topic options
  - Each option shows delta context: "Backend (3 new/changed files)"
  - User multiSelects which domains to investigate
Step 3.6: [NEW] No-delta check
  - If ALL selected domains have zero delta -> show summary -> offer Force/Merge/Cancel
Step 4: Run setup script (existing, scoped to selected domains)
Step 5: Detect project content (existing, scoped to selected domains)
Step 6: Handle empty project (existing)
Step 7: Spawn domain researchers (existing, but with delta file list in prompts)
Step 8: Spawn research summarizer (existing)
Step 9: Display summary (existing)
```

### Pattern 1: Delta Script Interface
**What:** `research_delta.py` is called by the research command orchestrator via Bash and returns structured JSON
**When to use:** In Step 3.5, after mode is determined to be `append`

```python
# Invocation:
# python3 .claude/scripts/research_delta.py \
#   --change-id "<id>" \
#   --destination "<destination>" \
#   --domains model,backend,frontend

# Output JSON:
{
  "domains": {
    "model": {
      "status": "changed",        # "changed" | "unchanged" | "new"
      "delta_files": ["model/MyModel.model"],
      "previously_analyzed": ["model/MyModel.model"],
      "last_research_date": "2026-03-03T10:30:00",
      "analyzed_count": 1
    },
    "backend": {
      "status": "changed",
      "delta_files": [
        "application/app/src/main/java/.../NewInterceptor.java",
        "application/app/src/main/java/.../ModifiedService.java"
      ],
      "previously_analyzed": [
        "application/app/src/main/java/.../ExistingInterceptor.java"
      ],
      "last_research_date": "2026-03-03T10:30:00",
      "analyzed_count": 1
    },
    "frontend": {
      "status": "unchanged",
      "delta_files": [],
      "previously_analyzed": [
        "frontend/src/components/CustomWidget.tsx"
      ],
      "last_research_date": "2026-03-03T10:30:00",
      "analyzed_count": 1
    }
  }
}
```

### Pattern 2: Files Analyzed Section in Researcher Output
**What:** Each researcher includes a `## Files Analyzed` section listing the source files it examined
**When to use:** At the end of every research output, in both initial and append modes

For domain researchers (model, backend, frontend):
```markdown
## Files Analyzed

- `application/app/src/main/java/com/example/interceptors/CustomerInterceptor.java` -- Customer entity interceptor
- `application/app/src/main/java/com/example/services/OrderService.java` -- Order processing service
- `application/app/src/main/java/com/example/hooks/ValidationHook.java` -- Pre-save validation hook
```

For web researcher (Phase 25):
```markdown
## Files Analyzed

- `https://docs.example.com/api/auth` -- Authentication API reference
- `https://example.com/guides/setup` -- Getting started guide
```

**Regex for extraction:** `^- \x60([^\x60]+)\x60` (captures content between backticks on lines starting with `- `). In Python: `` re.compile(r'^- `([^`]+)`', re.MULTILINE) ``

### Pattern 3: Unified Domain Selection Prompt
**What:** Single AskUserQuestion combining domain researchers and web topics
**When to use:** After mode choice in non-global append mode

```
AskUserQuestion:
  question: "Which domains should be researched? (Delta info shown for context)"
  multiSelect: true
  options:
    - label: "Model (model file changed)"
      description: "Re-analyze model layer -- 1 file changed since last research"
    - label: "Backend (3 new/changed files)"
      description: "Analyze backend changes -- 3 files new or modified"
    - label: "Frontend (unchanged)"
      description: "Frontend layer -- no changes detected since last research"
    - label: "Web: React Query"
      description: "Research external library: React Query documentation"
    - label: "Web: Keycloak"
      description: "Research external library: Keycloak integration"
```

### Pattern 4: Delta-Aware Researcher Prompt
**What:** Researcher Task prompts include delta file list when in append mode
**When to use:** Step 7 when dispatching researchers

```
Research topic: <topic>
Output destination: <destination>/research/backend.md
Write mode: append

Delta files to analyze (focus on these new/changed files):
- application/app/src/main/java/.../NewInterceptor.java
- application/app/src/main/java/.../ModifiedService.java

The file already contains a new timestamped section template.
Fill in that section with your findings about the delta files above.
Include a ## Files Analyzed section listing all source files you examined.
```

### Anti-Patterns to Avoid
- **Over-filtering delta**: Do NOT remove domains from the selection list based on zero delta. The user decides. Delta is informational context, not a gatekeeper.
- **Modifying template_manager.py for delta logic**: Delta computation is a separate concern. Keep it in `research_delta.py`. Template_manager handles file lifecycle only.
- **Blocking on missing ## Files Analyzed**: The validator must warn-only (exit 0 with stderr message), not block (exit 2). This is different from existing required section validation which uses exit 2. A separate check with exit 0 is needed.
- **Hard-coding domain detection in research_delta.py**: Use the same glob patterns from the research command (Step 5) for domain detection. Don't duplicate domain detection logic.
- **Using `git diff --since`**: This flag does NOT exist on `git diff`. Use `git log --since=<date> --name-only --pretty=format:""` to get files changed since a date, or find the closest commit and diff against it.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Slug generation | Custom slugify | `slugify()` from `template_manager.py` | Already handles edge cases (line 201-210) |
| Registry access | Direct SQLite queries | `judospec_registry.py` functions (`get_change()`) | Handles retry logic, connection management, schema migration |
| File path normalization | String manipulation | `pathlib.Path` | OS-independent path resolution, avoids trailing slash issues |
| Git operations | Custom git wrappers | Direct `git log` via subprocess | Simple one-liner, no wrapper needed |
| Hook input parsing | Manual JSON parsing | `guard_common.py` functions | `parse_hook_input()`, `validate_required_fields()` already handle error cases |

**Key insight:** The delta computation is the only truly new logic. Everything else reuses existing patterns (registry queries, AskUserQuestion prompts, Task dispatch, validator hooks).

## Common Pitfalls

### Pitfall 1: Path Normalization Mismatch
**What goes wrong:** `files_touched` in registry stores absolute paths (set by `track_files.py` which resolves relative paths using cwd), `## Files Analyzed` stores project-relative paths, and `git log --name-only` returns repo-relative paths. Comparison fails due to different path formats.
**Why it happens:** Three different path sources with different conventions. The `track_files.py` hook resolves paths via `os.path.normpath(os.path.join(cwd, file_path))` or `os.path.abspath()`, producing absolute paths. Research output uses project-relative paths. Git uses repo-relative paths.
**How to avoid:** Normalize ALL paths to project-relative in `research_delta.py` before comparison. Use `os.path.relpath(absolute_path, project_dir)` for registry paths. For git paths, they are already repo-relative (which equals project-relative in standard layouts).
**Warning signs:** Delta shows "everything changed" when nothing actually changed -- indicates path format mismatch.

### Pitfall 2: No Previous Research on First Run
**What goes wrong:** First research run has no `## Files Analyzed` section to compare against, so delta computation has no baseline.
**Why it happens:** No previous research means no baseline to diff against.
**How to avoid:** On first run (no `## Files Analyzed` section found in any domain), the delta script should return `status: "new"` for domains with no previous research output. The research command treats `"new"` domains as needing full analysis. The delta label in domain selection should show "Model (new -- not yet researched)" instead of file counts.
**Warning signs:** First append run shows delta of 0 files instead of treating as fresh.

### Pitfall 3: files_touched Tracks by session_uuid, Not change_id
**What goes wrong:** The `update_files_touched()` function in `judospec_registry.py` uses `session_uuid` to find the record (line 314: `WHERE session_uuid = ?`), but the delta script will query by `change_id` using `get_change(change_id)`. This works because `get_change()` returns the full record including `files_touched`, but the `files_touched` data may be incomplete if the session_uuid changed between apply runs.
**Why it happens:** Files are tracked per-session, but the change record has a single `files_touched` JSON column. If the session changes (new Claude Code session), the existing `files_touched` from the previous session remains in the record, but new writes go untracked until the session_uuid is updated.
**How to avoid:** The delta script should use `get_change(change_id)` to get whatever `files_touched` is stored, then ALSO use git diff to catch anything the registry missed. This is exactly the dual-source approach specified in the CONTEXT.md. The two sources are complementary, not redundant.
**Warning signs:** Delta misses files that were changed in a different Claude session.

### Pitfall 4: Append Template Already Has Section Separator
**What goes wrong:** The `research_delta.py` output or the domain selection logic runs AFTER template_manager has already appended the timestamped section template, causing the new section to exist with no delta context.
**Why it happens:** Step ordering in the research command -- if delta check happens after scaffold, the scaffold has already appended a template that may not be needed.
**How to avoid:** Run delta computation (Step 3.5) BEFORE scaffold (Step 4). This way, if all-zero-delta leads to Cancel, no scaffold was created. If Force leads to replace-like behavior, scaffold is run after decision.
**Warning signs:** Empty timestamped sections left in research files after Cancel.

### Pitfall 5: Web Topic Confirmation Duplication with Phase 25
**What goes wrong:** Phase 25 adds web topic confirmation as a separate step. Phase 26 merges it into the unified domain selection. If both are implemented independently, user gets prompted twice.
**Why it happens:** Phase 25 and 26 both modify the research command flow. If Phase 25 adds its own AskUserQuestion for web topics, Phase 26 must replace it with the unified prompt, not add another one.
**How to avoid:** Phase 26 implementation MUST account for Phase 25's web topic confirmation step. The unified AskUserQuestion in Step 3.5 replaces Phase 25's separate topic confirmation. Coordinate both phases in the research.md.hbs modifications.
**Warning signs:** Two separate AskUserQuestion prompts for web topics and domain selection.

### Pitfall 6: Validator Exit Code Confusion
**What goes wrong:** Existing required section validation in `researcher_validator.py` uses `sys.exit(2)` to provide feedback (not blocking -- exit 2 means "feedback to Claude" per the hook protocol). Adding `## Files Analyzed` as warn-only with `sys.exit(0)` + stderr is a different pattern.
**Why it happens:** The exit code semantics are subtle. Exit 0 = allow silently. Exit 2 = provide feedback (message shown to Claude but doesn't block). The CONTEXT.md says "warn-only (fail-open)" for ## Files Analyzed, but the existing validators already use exit 2 which IS warn-only (it warns Claude but doesn't prevent the write).
**How to avoid:** Use `sys.exit(2)` for `## Files Analyzed` validation, consistent with how other required sections work. The "fail-open" aspect means it warns but doesn't stop the pipeline. Exit 2 is already fail-open in this context (PostToolUse feedback, not PreToolUse blocking).
**Warning signs:** Silent missing sections with no feedback to the researcher agent.

### Pitfall 7: git log --since Does Not Catch Uncommitted Changes
**What goes wrong:** `git log --since=<date> --name-only` only shows files changed in COMMITS since that date. It does NOT include uncommitted modifications in the working tree.
**Why it happens:** `git log` only shows committed history. Staged or unstaged changes are invisible to it.
**How to avoid:** Combine `git log --since=<date> --name-only` for committed changes with `git diff --name-only` for uncommitted working tree changes. Merge both lists. This catches: (a) committed changes since last research, (b) uncommitted manual edits.
**Warning signs:** User edits a file but doesn't commit -- delta misses it.

## Code Examples

### research_delta.py Core Logic (Recommended Structure)

```python
#!/usr/bin/env python3
"""
Research Delta Calculator -- computes file changes since last research run.

Called by research command to determine which files are new/changed per domain.

Usage:
    python3 research_delta.py --change-id "my-change" \
      --destination "judospec/changes/my-change" \
      --domains model,backend,frontend

Output: JSON with per-domain delta information to stdout.

Project: {{model.name}}
"""

import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path
from typing import Dict, List, Optional, Set

# Add scripts directory to path for judospec_registry import
scripts_dir = os.path.join(
    os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()), ".claude", "scripts"
)
sys.path.insert(0, scripts_dir)

from judospec_registry import get_change

# Domain -> research file path suffix mapping
DOMAIN_RESEARCH_FILES = {
    "model": "research/model.md",
    "backend": "research/backend.md",
    "frontend": "research/frontend.md",
}

# Domain -> glob patterns for source file detection (matches Step 5 in research.md.hbs)
DOMAIN_SOURCE_PATTERNS = {
    "model": ["model/*.model"],
    "backend": [
        "application/**/interceptors/*.java",
        "application/**/services/*.java",
        "application/**/hooks/*.java",
    ],
    "frontend": [
        "frontend/src/components/**/*.tsx",
        "frontend/src/hooks/**/*.ts",
    ],
}

# Regex to extract backtick-enclosed file paths from ## Files Analyzed sections
FILES_ANALYZED_PATTERN = re.compile(r"^- `([^`]+)`", re.MULTILINE)


def parse_files_analyzed(research_file: Path) -> List[str]:
    """Extract previously analyzed file paths from ## Files Analyzed section(s).

    Parses the LAST ## Files Analyzed section (most recent in append mode).
    Returns list of file paths extracted from backtick-enclosed entries.
    """
    if not research_file.is_file():
        return []

    content = research_file.read_text(encoding="utf-8")

    # Find the last ## Files Analyzed section (most recent in append mode)
    sections = content.split("## Files Analyzed")
    if len(sections) < 2:
        return []

    last_section = sections[-1]
    # Take content until next ## heading or end of file
    next_heading = re.search(r"\n## ", last_section)
    if next_heading:
        last_section = last_section[: next_heading.start()]

    return FILES_ANALYZED_PATTERN.findall(last_section)


def get_last_research_date(research_file: Path) -> str:
    """Extract the last research run timestamp from a research file.

    Tries: (1) **Date:** field, (2) file modification time.
    """
    if not research_file.is_file():
        return ""

    content = research_file.read_text(encoding="utf-8")
    date_match = re.search(r"\*\*Date:\*\*\s*(\S+)", content)
    if date_match:
        return date_match.group(1)

    # Fallback: use file modification time
    mtime = research_file.stat().st_mtime
    from datetime import datetime

    return datetime.fromtimestamp(mtime).isoformat()


def get_git_changed_files(since_date: str) -> List[str]:
    """Get files changed since a date using git log + git diff.

    Combines committed changes (git log) and uncommitted changes (git diff)
    to catch both committed and working-tree modifications.

    IMPORTANT: git diff does NOT have a --since flag.
    Use git log --since for committed changes, git diff for uncommitted.
    """
    changed: Set[str] = set()

    if since_date:
        # Committed changes since date
        try:
            result = subprocess.run(
                [
                    "git", "log", "--since", since_date,
                    "--name-only", "--pretty=format:",
                ],
                capture_output=True,
                text=True,
                timeout=10,
            )
            if result.returncode == 0:
                for f in result.stdout.strip().split("\n"):
                    f = f.strip()
                    if f:
                        changed.add(f)
        except (subprocess.TimeoutExpired, FileNotFoundError):
            pass

    # Uncommitted changes (staged + unstaged)
    try:
        result = subprocess.run(
            ["git", "diff", "--name-only", "HEAD"],
            capture_output=True,
            text=True,
            timeout=10,
        )
        if result.returncode == 0:
            for f in result.stdout.strip().split("\n"):
                f = f.strip()
                if f:
                    changed.add(f)
    except (subprocess.TimeoutExpired, FileNotFoundError):
        pass

    return sorted(changed)


def get_registry_files_touched(change_id: str) -> List[str]:
    """Get files_touched from registry for a specific change.

    Note: files_touched stores absolute paths (set by track_files.py).
    This function normalizes them to project-relative paths.
    """
    try:
        change = get_change(change_id)
        if change and change.get("files_touched"):
            files = json.loads(change["files_touched"])
            project_dir = os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())
            return [
                os.path.relpath(f, project_dir) if os.path.isabs(f) else f
                for f in files
            ]
    except Exception:
        pass
    return []


def is_domain_file(file_path: str, domain: str) -> bool:
    """Check if a file belongs to a domain based on path patterns."""
    patterns = DOMAIN_SOURCE_PATTERNS.get(domain, [])
    for pattern in patterns:
        # Simple prefix matching (not full glob) for speed
        prefix = pattern.split("*")[0]  # e.g., "model/", "application/"
        if file_path.startswith(prefix):
            return True
    return False


def compute_domain_delta(
    domain: str,
    destination: str,
    change_id: str,
    all_changed_files: Set[str],
) -> Dict:
    """Compute delta for a single domain."""
    research_file = Path(destination) / DOMAIN_RESEARCH_FILES.get(domain, "")
    previously_analyzed = parse_files_analyzed(research_file)
    last_date = get_last_research_date(research_file)
    analyzed_count = len(previously_analyzed)

    if not previously_analyzed:
        return {
            "status": "new",
            "delta_files": [],
            "previously_analyzed": [],
            "last_research_date": "",
            "analyzed_count": 0,
        }

    prev_set = set(previously_analyzed)

    # Delta = changed files that were previously analyzed (re-analyze)
    #       + changed files that belong to this domain (new files)
    delta = sorted(
        {
            f
            for f in all_changed_files
            if f in prev_set or is_domain_file(f, domain)
        }
    )

    status = "changed" if delta else "unchanged"
    return {
        "status": status,
        "delta_files": delta,
        "previously_analyzed": sorted(previously_analyzed),
        "last_research_date": last_date,
        "analyzed_count": analyzed_count,
    }


def main():
    parser = argparse.ArgumentParser(description="Research Delta Calculator")
    parser.add_argument("--change-id", required=True)
    parser.add_argument("--destination", required=True)
    parser.add_argument("--domains", required=True,
                        help="Comma-separated domain list")
    args = parser.parse_args()

    domains = [d.strip() for d in args.domains.split(",")]

    # Gather all changed files from both sources
    registry_files = set(get_registry_files_touched(args.change_id))

    # Get earliest last_research_date across all domains for git query
    earliest_date = ""
    for domain in domains:
        rf = Path(args.destination) / DOMAIN_RESEARCH_FILES.get(domain, "")
        d = get_last_research_date(rf)
        if d and (not earliest_date or d < earliest_date):
            earliest_date = d

    git_files = set(get_git_changed_files(earliest_date))
    all_changed = registry_files | git_files

    # Compute per-domain deltas
    result = {"domains": {}}
    for domain in domains:
        result["domains"][domain] = compute_domain_delta(
            domain, args.destination, args.change_id, all_changed
        )

    print(json.dumps(result, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
```

### Unified Domain Selection in research.md.hbs (Conceptual)

```markdown
### Step 3.5: Domain Selection (Non-Global Append Only)

**Condition:** Only run this step if `research_mode == "append"` AND mode is NOT global.

1. Compute delta:
\`\`\`bash
DELTA_JSON=$(python3 .claude/scripts/research_delta.py \
  --change-id "<change-id>" \
  --destination "<destination>" \
  --domains model,backend,frontend)
\`\`\`

2. Parse the JSON to get per-domain status and file counts.

3. Build AskUserQuestion options:
   - For each detected domain (from Step 5 detection), create an option:
     - If status == "new": label = "<Domain> (new -- not yet researched)"
     - If status == "changed": label = "<Domain> (<N> new/changed files)"
     - If status == "unchanged": label = "<Domain> (unchanged)"
     - description: "Last researched: <date>, <count> files analyzed"
   - For each auto-detected web topic (Phase 25): add option with "Web: <topic>" label

4. Present to user as multiSelect.

5. Store selected domains as `selected_domains`.

### Step 3.6: No-Delta Check

If ALL selected domains have `status == "unchanged"`:

Display context:
> Model: <N> files analyzed (<date>)
> Backend: <N> files analyzed (<date>)
> Frontend: <N> files analyzed (<date>)

Use AskUserQuestion:
> All selected domains are up to date. No new or changed files detected.
>
> - **Force re-analyze** -- Researchers analyze all source files (most thorough)
> - **Switch to merge mode** -- Researchers read existing research and integrate findings
> - **Cancel** -- Exit research command

Based on choice:
- Force: Keep `research_mode = "append"`, clear delta (pass full file list to researchers)
- Merge: Set `research_mode = "merge"` and proceed to Step 7 (skip Step 4)
- Cancel: Exit cleanly
```

### Validator Update for ## Files Analyzed (researcher_validator.py.hbs)

```python
# Add "## Files Analyzed" as an optional section check for all domains.
# Uses exit(2) for feedback (consistent with existing required section validation).
# PostToolUse exit(2) = feedback to Claude (warning), does not block the write.

OPTIONAL_SECTIONS = ["## Files Analyzed"]

def validate_optional_sections(content, optional_sections):
    """Check optional sections exist. Return warnings (not errors)."""
    warnings = []
    for section in optional_sections:
        if section not in content:
            warnings.append(f"Recommended section missing: {section}")
    return warnings

# In main(), after required section validation passes:
warnings = validate_optional_sections(content, OPTIONAL_SECTIONS)
if warnings:
    # Print warnings to stderr (feedback) but exit 0 (allow)
    for w in warnings:
        print(w, file=sys.stderr)
    # Don't exit(2) for optional sections -- exit(0) to truly warn-only
```

**Note on exit codes:** After reviewing the CONTEXT.md more carefully, `## Files Analyzed` validation should be truly warn-only. This means `exit(0)` with stderr warnings, NOT `exit(2)`. Exit 2 is "feedback" which causes Claude to retry/fix. Exit 0 with stderr is a silent warning that doesn't trigger retry behavior. For optional sections, exit 0 is the right choice -- we want to inform but not pressure the agent into adding the section if it has no files to list.

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Always research all domains | Delta-aware: only new/changed files | Phase 26 | Faster re-research, less token waste |
| Auto-dispatch all detected domains | User selects domains (non-global) | Phase 26 | User control over research scope |
| No record of what was analyzed | ## Files Analyzed section | Phase 26 | Enables future delta comparison |
| Separate web topic confirmation (P25) | Unified domain + web topic selection | Phase 26 | Single prompt, better UX |

## Implementation Inventory

### Files to CREATE (new)

| File | Template Path | Purpose |
|------|---------------|---------|
| `research_delta.py.hbs` | `.claude/scripts/research_delta.py.hbs` | Delta computation script |

### Files to MODIFY (existing)

| File | Template Path | Change |
|------|---------------|--------|
| `research.md.hbs` | `.claude/commands/judospec/research.md.hbs` | Add Step 3.5 (domain selection), Step 3.6 (no-delta check), modify Step 7 (delta-aware dispatch) |
| `judo-model-researcher.md.hbs` | `.claude/agents/judo-model-researcher.md.hbs` | Add ## Files Analyzed section instruction to output format |
| `judo-backend-researcher.md.hbs` | `.claude/agents/judo-backend-researcher.md.hbs` | Add ## Files Analyzed section instruction to output format |
| `judo-frontend-researcher.md.hbs` | `.claude/agents/judo-frontend-researcher.md.hbs` | Add ## Files Analyzed section instruction to output format |
| `judo-web-researcher.md.hbs` | `.claude/agents/judo-web-researcher.md.hbs` | Add ## Files Analyzed section instruction for URLs |
| `researcher_validator.py.hbs` | `.claude/hooks/judospec/validators/researcher_validator.py.hbs` | Add ## Files Analyzed warn-only check (exit 0 + stderr) |
| `fullstack-project.yaml` | Root YAML | Register research_delta.py.hbs |
| `research-model.md.hbs` | `.claude/templates/research-model.md.hbs` | Add ## Files Analyzed placeholder to replace template |
| `research-backend.md.hbs` | `.claude/templates/research-backend.md.hbs` | Add ## Files Analyzed placeholder to replace template |
| `research-frontend.md.hbs` | `.claude/templates/research-frontend.md.hbs` | Add ## Files Analyzed placeholder to replace template |
| `research-web.md.hbs` | `.claude/templates/research-web.md.hbs` | Add ## Files Analyzed placeholder to replace template |
| `research-model-append.md.hbs` | `.claude/templates/research-model-append.md.hbs` | Add ## Files Analyzed placeholder to append template |
| `research-backend-append.md.hbs` | `.claude/templates/research-backend-append.md.hbs` | Add ## Files Analyzed placeholder to append template |
| `research-frontend-append.md.hbs` | `.claude/templates/research-frontend-append.md.hbs` | Add ## Files Analyzed placeholder to append template |
| `research-web-append.md.hbs` | `.claude/templates/research-web-append.md.hbs` | Add ## Files Analyzed placeholder to append template |

### Files Modified by Phase 25 (must coordinate)

| File | Phase 25 Change | Phase 26 Interaction |
|------|-----------------|----------------------|
| `research.md.hbs` | Add web researcher dispatch + topic confirmation | Phase 26 merges topic confirmation into unified domain selection |
| `judo-web-researcher.md.hbs` (NEW in P25) | New agent template | Phase 26 adds ## Files Analyzed instruction (URLs) |
| `researcher_validator.py.hbs` | Add `research/web/` validator entry | Phase 26 adds ## Files Analyzed optional check to ALL domain validators |
| `template_manager.py.hbs` | Add web MANIFEST entry + scaffold changes | Phase 26 does NOT modify template_manager |
| `fullstack-project.yaml` | Register web researcher agent + templates | Phase 26 registers research_delta.py |

### Registration in fullstack-project.yaml

```yaml
  - name: .claude/scripts/research_delta.py
    pathExpression: "'.claude/scripts/research_delta.py'"
    templateName: .claude/scripts/research_delta.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

## Open Questions

1. **Git diff baseline strategy**
   - What we know: Need a "since" date for `git log --name-only` to detect committed changes, plus `git diff --name-only HEAD` for uncommitted changes
   - What's unclear: Best source for the "since" timestamp -- the `**Date:**` field in research output, the file mtime, or the `last_updated` field in registry.db
   - Recommendation: Use the `last_research_date` extracted from the research output file (parsed by `get_last_research_date()`). For the git query, use the EARLIEST date across all domains to ensure nothing is missed. For global research (no change_id), use the research output file mtime as fallback.

2. **Domain-file association for delta**
   - What we know: The delta script needs to know which changed files belong to which domain
   - What's unclear: Should it use the same glob patterns as Step 5 detection, or a separate mapping?
   - Recommendation: Hard-code domain file patterns in `research_delta.py` using prefix-based matching (not full glob evaluation). Use `model/` prefix for model, `application/` prefix for backend, `frontend/src/` prefix for frontend. This is simpler than running glob and sufficient for delta classification. The patterns intentionally match the Step 5 patterns in research.md.hbs.

3. **Force re-analyze scope**
   - What we know: Force re-analyze should pass "the full source file list" to researchers
   - What's unclear: Does "full" mean all files matching the domain glob, or all previously-analyzed files?
   - Recommendation: Pass ALL files matching the domain glob pattern (not just previously-analyzed). This is the "most thorough" option per CONTEXT.md. The researcher gets a comprehensive file list and can discover files missed in prior runs. The research command already has the glob detection in Step 5 -- reuse those results.

4. **Web domain delta handling**
   - What we know: Web researcher topics are external URLs, not local files. They don't appear in git diff or files_touched.
   - What's unclear: How should delta computation work for web topics? They don't have local source files to diff.
   - Recommendation: Web topics always show as "new" in the domain selection (since they have no local delta). The unified selection prompt includes them alongside domain researchers. Web researchers always get their full topic -- no delta narrowing. The `## Files Analyzed` section for web topics lists URLs, which enables future "has this URL been researched?" checks but isn't used for delta in Phase 26.

## Sources

### Primary (HIGH confidence)
- Codebase analysis of `judospec_registry.py.hbs` -- `files_touched` column, `update_files_touched()` (uses session_uuid lookup), `get_change()` (uses change_id lookup)
- Codebase analysis of `track_files.py.hbs` -- PostToolUse hook that populates `files_touched` via `update_files_touched(session_id, file_path)`, resolves paths to absolute
- Codebase analysis of `template_manager.py.hbs` -- MANIFEST structure including web entry, scaffold/probe/validate modes, slugify(), web-specific probe logic
- Codebase analysis of `research.md.hbs` -- Complete research command flow (9 steps), mode handling, Task dispatch pattern
- Codebase analysis of all 4 researcher agent templates (model, backend, frontend, web) -- Output format, guard hooks, validator hooks, `<agent_result>` XML
- Codebase analysis of `researcher_validator.py.hbs` -- VALIDATORS dict pattern, exit(2) for PostToolUse feedback, file path matching
- Codebase analysis of `guard_common.py.hbs` -- Shared guard utilities, `parse_hook_input()`, `block_response()`/`allow_response()`
- Codebase analysis of `fullstack-project.yaml` -- Registration pattern with conditionExpression, permission rwxrwx--- for scripts
- Codebase analysis of all scaffold templates (replace + append for model, backend, frontend, web, summary) -- Section structure
- Phase 25 CONTEXT.md -- Web researcher dispatch pattern, topic confirmation, summarizer integration
- Phase 26 CONTEXT.md -- All locked decisions, code context, integration points
- Git CLI verification -- `git diff` does NOT support `--since` flag; `git log --name-only --since` is the correct approach for time-based file change detection; `git diff --name-only HEAD` catches uncommitted changes

### Secondary (MEDIUM confidence)
- Git log `--name-only` with `--since` flag -- standard git functionality, verified locally
- Git diff `--name-only HEAD` -- standard git functionality for uncommitted changes

### Tertiary (LOW confidence)
- None

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all Python stdlib, no external dependencies, existing patterns
- Architecture: HIGH -- direct codebase analysis of all affected files, clear integration points
- Pitfalls: HIGH -- identified from reading actual code paths, data flow, and git CLI verification
- Phase 25 coordination: MEDIUM -- Phase 25 not yet implemented, coordination based on CONTEXT.md plans

**Research date:** 2026-03-03
**Valid until:** 2026-04-03 (stable domain, no external dependencies)
