# Phase 2: Agent Creation - Research

**Researched:** 2026-02-10 (deep codebase analysis, cross-verified with Phase 1 completion)
**Domain:** Claude Code agent templates, guard hooks, template registration (Handlebars + Python)
**Confidence:** HIGH

## Summary

Phase 2 creates five new pipeline components as Handlebars templates (`.hbs`): four new agents (`judo-proposal-writer`, `judo-verifier`, `judo-change-backpropagator`, `judo-git-manager`) with their guard hooks, plus one new guard for the existing `judo-model-designer` agent. Each template generates into consumer projects when `enableAgentCli=true`. The work also includes updating `format-agent-decision.py` with new agent entries and registering all new templates in `fullstack-project.yaml`.

The project already has 10 agent templates and 3 guard hooks that serve as exact patterns to replicate. Every new agent and guard follows the same structural conventions, frontmatter schema, hook wiring, and Python guard architecture. No new libraries, frameworks, or tooling are needed -- this is purely template authoring following established patterns.

**Phase 1 is verified complete** (5/5 truths verified, committed as `6236f33` and `6cd3597`). All guard hooks now fail closed using `sys.exit(2)`. The `hook-conventions.md.hbs` convention document is registered and referenced by all guard hook docstrings.

**Primary recommendation:** Follow the existing researcher agent + guard hook pattern exactly. Each new agent gets a `.md.hbs` template (frontmatter + markdown body), a Python guard hook `.py.hbs` (stdin JSON, exit 0 allow / exit 2 block with stderr message), and entries in `fullstack-project.yaml`. The only structural variation is per-agent tool permissions, guard logic, and which hooks are wired.

## Standard Stack

### Core
| Library/Tool | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Handlebars | 4.1.2 (via jknack) | Template engine for `.hbs` files | Maven dependency; all templates use this |
| Python 3 | System python3 | Guard hook + decision hook scripts | All existing hooks use Python 3 |
| Claude Code Agent Frontmatter | N/A | YAML frontmatter defining agent config | Native Claude Code feature |
| fullstack-project.yaml | N/A | Template registry for code generation | Project's template registration system |

### Supporting
| Tool | Purpose | When to Use |
|------|---------|-------------|
| `judospec_registry.py` | Settings loading, file tracking | Import in hooks that need `load_settings()` |
| `format-agent-decision.py` | SubagentStop XML formatting | Wired to agents that output `<agent_result>` |
| `track_files.py` | PostToolUse file tracking in registry | Wired to agents that Write or Edit files |
| `@.claude/rules/xml-rule.md` | XML delegation rule | Referenced in agent body for XML output guidance |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Python guard hooks | Bash guard hooks | Python is established pattern; Bash would be inconsistent |
| Per-agent guard files | Shared parameterized guard | Existing pattern is per-agent; shared guard adds complexity |

## Architecture Patterns

### File Layout for New Templates

All templates live under:
```
judo-esm-fullstack-project-template-root/src/main/resources/
```

New files to create:
```
.claude/
  agents/
    judo-proposal-writer.md.hbs          # NEW - Plan 02-01
    judo-verifier.md.hbs                 # NEW - Plan 02-02
    judo-change-backpropagator.md.hbs    # NEW - Plan 02-03
    judo-git-manager.md.hbs             # NEW - Plan 02-04
  hooks/judospec/guards/
    proposal-writer-guard.py.hbs         # NEW - Plan 02-01
    verifier-guard.py.hbs                # NEW - Plan 02-02
    backpropagator-guard.py.hbs          # NEW - Plan 02-03
    git-manager-guard.py.hbs             # NEW - Plan 02-04
    model-designer-guard.py.hbs          # NEW - Plan 02-05

Modified files:
  hooks/judospec/decisions/format-agent-decision.py.hbs  # MODIFY - Plan 02-05
  fullstack-project.yaml                                 # MODIFY - Plan 02-05
```

### Pattern 1: Agent Template Structure (Frontmatter)

**What:** Every agent template is a `.md.hbs` file with YAML frontmatter defining configuration, followed by markdown body with instructions.

**When to use:** All 4 new agents.

**Exact frontmatter schema (from existing agents):**

```yaml
---
name: judo-agent-name
description: One-liner description of agent purpose.
tools: Read, Write, Glob, Grep, Bash    # comma-separated tool list
model: sonnet | haiku | inherit          # LLM model to use
permissionMode: default                  # always "default"
skills:                                  # optional; only if agent needs domain docs
  - skill-name-1
  - skill-name-2
disallowedTools:                         # optional; tools explicitly blocked
  - Edit
  - Task
hooks:                                   # optional; hook wiring
  PreToolUse:
    - matcher: "Bash|Write"              # regex matching tool names
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/agent-guard.py"
  PostToolUse:
    - matcher: "Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
---
```

**Key observations from existing agents:**
- `permissionMode: default` is on ALL agents
- `model: sonnet` for lightweight/focused agents (researchers, summarizer)
- `model: inherit` for developer agents that need full capability
- `model: haiku` planned for git-manager (cheap, fast, simple operations)
- Skills are comma-separated on one line OR YAML list syntax
- Hook commands always use `$CLAUDE_PROJECT_DIR` env var for portability
- `disallowedTools` uses YAML list syntax (one item per line with dash prefix)

### Pattern 2: Guard Hook Architecture (Python) -- Phase 1 Hardened Pattern

**What:** Python scripts that read JSON from stdin, validate the tool call, and exit 0 (allow) or exit 2 (block with stderr message).

**When to use:** All 5 new guard hooks.

**Exit Code Protocol (from hook-conventions.md):**

| Exit Code | Meaning | Effect |
|-----------|---------|--------|
| 0 | Success | Tool call proceeds (allow) |
| 1 | Non-blocking error | stderr shown in verbose mode, execution CONTINUES |
| 2 | Blocking error | Tool call BLOCKED, stderr message fed to Claude |

**CRITICAL:** `sys.exit(1)` does NOT block. It is a non-blocking error. Only `sys.exit(2)` blocks.

**Canonical structure (from model-researcher-guard.py.hbs -- Phase 1 hardened version):**

```python
#!/usr/bin/env python3
"""
Agent Guard Hook

PreToolUse hook for agent-name.
- [describe what is allowed/blocked]

Generated from judo-esm-fullstack-project-template.

HOOK CONVENTION: GUARD (fail-closed)
On any error (parse failure, missing fields, unexpected input), this hook
blocks the tool call. See .claude/docs/hook-conventions.md for details.
"""

import json
import sys


# Allowed path suffix for this agent
ALLOWED_SUFFIX = "path/to/allowed/file.md"

# Domain-specific guidance message
GUIDANCE = """Helpful message about what the agent should do instead."""


def block_response(reason: str, allowed_paths: str = None) -> None:
    """Output block response to stderr and exit with non-zero status."""
    response = {
        "decision": "block",
        "reason": reason
    }
    if allowed_paths:
        response["allowed_paths"] = allowed_paths

    # Output as XML format for consistency with agent_result
    xml = f"""<hook_response>
  <decision>block</decision>
  <reason>{reason}</reason>
  {"<allowed_paths>" + allowed_paths + "</allowed_paths>" if allowed_paths else ""}
</hook_response>"""

    print(xml, file=sys.stderr)
    sys.exit(2)


def allow_response() -> None:
    """Allow the tool call by exiting with status 0."""
    sys.exit(0)


def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # GUARD CONVENTION: Fail closed on parse errors
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    # GUARD-02: Validate required fields exist before processing
    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name:
        block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

    if tool_input is None:
        block_response("Guard hook received input without tool_input. Tool call blocked for safety.")

    # Tool-specific validation logic here...

    # Unknown tool - allow by default (for guards with narrow matchers)
    # OR block by default (for guards with broad matchers)
    allow_response()


if __name__ == "__main__":
    main()
```

**Phase 1 hardening details that ALL new guards MUST follow:**
1. `sys.exit(2)` in `block_response()` -- NOT `sys.exit(1)`
2. Docstring includes `HOOK CONVENTION: GUARD (fail-closed)` banner
3. `json.JSONDecodeError` handler calls `block_response()` (fail closed)
4. Field validation uses `.get("tool_name")` with no default -- then explicit `if not tool_name:` check
5. `tool_input` checked with `is None` (not truthy) to allow empty dicts
6. `GUARD-02:` comment tag marks the field validation block
7. XML stderr format with `<hook_response>` wrapper for consistency with `<agent_result>`

### Pattern 3: Template Registration in fullstack-project.yaml

**What:** Each template file needs a YAML entry in `fullstack-project.yaml` to be generated into consumer projects.

**Agent template registration pattern (from existing entries):**
```yaml
  - name: .claude/agents/judo-agent-name.md
    pathExpression: "'.claude/agents/judo-agent-name.md'"
    templateName: .claude/agents/judo-agent-name.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

**Guard hook registration pattern (from existing entries):**
```yaml
  - name: .claude/hooks/judospec/guards/agent-guard.py
    pathExpression: "'.claude/hooks/judospec/guards/agent-guard.py'"
    templateName: .claude/hooks/judospec/guards/agent-guard.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

**Key conventions verified against fullstack-project.yaml:**
- `actorTypeBased: false` on all agent/hook templates
- `conditionExpression: "#shouldGenerateAgentCli()"` on all JUDOSPEC-specific templates
- `permission: rwxrwx---` on all Python hooks (executable)
- `pathExpression` uses single-quoted string literal for the output path
- Agent templates do NOT have `permission` field (markdown files)
- Guard hooks are registered in the `# JUDOSPEC - Per-Agent Guard Hooks` section
- Agent templates are registered in the `# JUDOSPEC - Agents` section

### Pattern 4: format-agent-decision.py AGENT_ARTIFACTS mapping

**What:** The `AGENT_ARTIFACTS` dict in `format-agent-decision.py` maps agent names to their output artifact paths. Agents not in this dict are silently ignored by the hook (line 139: `if agent_name not in AGENT_ARTIFACTS: sys.exit(0)`).

**Current mapping:**
```python
AGENT_ARTIFACTS = {
    "judo-model-researcher": "research/model.md",
    "judo-backend-researcher": "research/backend.md",
    "judo-frontend-researcher": "research/frontend.md",
    "judo-research-summarizer": "research.md",
}
```

**New entries needed (INTEG-01):**
```python
AGENT_ARTIFACTS = {
    # Existing
    "judo-model-researcher": "research/model.md",
    "judo-backend-researcher": "research/backend.md",
    "judo-frontend-researcher": "research/frontend.md",
    "judo-research-summarizer": "research.md",
    # New (Phase 2)
    "judo-proposal-writer": "proposal.md",
    "judo-verifier": "verification.md",
    "judo-change-backpropagator": "tasks.md",
}
```

**Note:** `judo-git-manager` does NOT need an entry -- it produces no file artifact (it produces git commits, not files). Its output is communicated via stdout XML, not via file convention.

### Pattern 5: Agent Body Content Structure

**What:** The markdown body after frontmatter follows a consistent structure across all agents.

**Standard sections (derived from judo-model-researcher.md.hbs and judo-research-summarizer.md.hbs):**
1. Role statement (1 line, bold)
2. `@.claude/rules/xml-rule.md` reference (for JUDOSPEC agents that output XML)
3. `## Your Domain` -- what the agent focuses on
4. `## Output File` -- where to write and what path pattern
5. `## [Process/Workflow]` -- step-by-step instructions
6. `## Output Format` -- structured format for the artifact
7. `## Constraints` -- restrictions summary
8. `## Completion` -- `<agent_result>` XML template for success/error

### Pattern 6: Hook Stacking -- Skill Hooks Plus Agent Guard Hooks

**What:** When an agent has both a skill with hooks AND agent-level hooks, BOTH sets of hooks fire. This means a verifier with `judo-model-cli-readonly` skill gets the mermaid PreToolUse/PostToolUse hooks from the skill IN ADDITION to its own guard hook on Bash.

**Verified from `judo-model-cli-readonly/SKILL.md.hbs` frontmatter:**
```yaml
hooks:
  PreToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/inject.py"
  PostToolUse:
    - matcher: "Bash"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/mermaid/strip.py"
```

**Impact on verifier:** Both the mermaid inject hook AND the verifier-guard hook will fire on Bash commands. Order is: skill hooks first, then agent hooks (or vice versa depending on Claude Code internals). The mermaid hooks are utility hooks (fail-open) so they do not interfere with guard behavior.

**Impact on other new agents:** proposal-writer, backpropagator, and git-manager do NOT have skills with hooks, so no stacking concern for them.

### Pattern 7: judo_cli Alias vs java -jar Command Pattern

**What:** Agent body markdown and skill docs reference `judo_cli` as a shorthand (e.g., `judo_cli graphql '{ ... }'`). This is an alias/function that expands to `java -jar application/model/target/judo-cli.jar -m model/{{ model.name }}.model`. Guard hooks validate the RAW command before shell expansion.

**Guard impact:** The existing researcher guards check for `java` as the first word and `judo-cli.jar` in the command string. The `judo_cli` shorthand starts with `judo_cli` not `java`. The verifier guard must handle BOTH patterns:
- `java -jar application/model/target/judo-cli.jar ...` (full path pattern)
- `judo_cli ...` (alias pattern, used in agent markdown examples)

**Existing researcher guards handle this correctly** -- they check `first_word == "java"` for the full path pattern. But they do NOT check for `judo_cli`. This is acceptable for researchers because their Bash whitelist includes `python3` and read-only commands that cover most needs. However, the verifier ALSO needs `judo_cli` in its whitelist for direct CLI invocations.

**Recommendation for verifier guard:** Add `judo_cli` to `ALLOWED_BASH_PREFIXES` alongside the `java` + `judo-cli.jar` check.

### Anti-Patterns to Avoid

- **Using `sys.exit(1)` to block:** Exit code 1 is non-blocking. Use `sys.exit(2)`. This was the primary Phase 1 fix.
- **Mixing tool permissions between frontmatter and body:** If a tool is blocked, use `disallowedTools` in frontmatter AND enforce in guard hook. Do not rely on only one.
- **Allowing Read/Write/Edit on git-manager:** The git-manager should only have Bash and AskUserQuestion. All file operations are done by other agents before git-manager runs.
- **Using `model: inherit` for infrastructure agents:** git-manager uses `haiku` (cheap, fast). Verifier/proposal-writer/backpropagator use `sonnet` (focused reasoning, not full development).
- **Forgetting `permissionMode: default`:** Must be on ALL agents.
- **Using `.get("tool_name", "")` with empty string default:** The hardened pattern uses `.get("tool_name")` with no default, then checks `if not tool_name:`. This distinguishes between missing field and empty string.
- **Guard hooks allowing on unknown tools when matcher is broad:** If matcher covers many tools (e.g., model-designer with `"Write|Edit"`), unknown tools that match should still be blocked.
- **Forgetting to handle `judo_cli` alias in Bash whitelist:** The verifier guard must allow both `java -jar ...judo-cli.jar...` and `judo_cli` as valid CLI invocation patterns.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| File tracking | Custom tracking in each agent | `track_files.py` PostToolUse hook | Already handles dedup, registry update, concurrent access |
| Agent result formatting | Inline XML generation in each agent | `format-agent-decision.py` SubagentStop hook | Consistent XML format, supervision level, error handling |
| Settings loading | Read settings.json manually | `from judospec_registry import load_settings` | Single source of truth, already handles defaults |
| Branch detection | Custom git parsing in agent body | Guard hook `git branch --show-current` via subprocess | Centralized policy enforcement, cannot be bypassed |
| Block/allow response helpers | New helper functions per guard | Copy `block_response()` / `allow_response()` from existing guards | Identical pattern across all guards, proven by Phase 1 |

**Key insight:** The hook system provides centralized, reusable behavior. Agents should focus on their domain logic. Security enforcement, file tracking, result formatting, and settings loading are all handled by hooks and scripts.

## Agent-Specific Research

### Agent 1: judo-proposal-writer (PROP-02, PROP-03, PROP-04, PROP-05)

**Purpose:** Reads research artifacts and produces `proposal.md` + `tasks.md`

**Configuration:**
| Field | Value | Rationale |
|-------|-------|-----------|
| tools | Read, Write, Glob | Needs Read for research files, Write for output, Glob for file discovery |
| model | sonnet | Focused reasoning task, not full development |
| disallowedTools | Edit, Task, Bash | No file editing, no subagent spawning, no shell access |
| skills | (none) | Reads research artifacts directly, no domain CLI needed |
| hooks | PreToolUse guard + PostToolUse track_files + SubagentStop decision | Full hook suite |

**Guard hook (proposal-writer-guard.py):**
- Matcher: `"Write"` (only Write needs guarding; Read/Glob are safe)
- Write allowed to paths ending with: `proposal.md`, `tasks.md`, `spec.md`
- Block everything else
- No Bash validation needed (Bash is disallowed in frontmatter)
- Uses `sys.exit(2)` to block

**Output artifacts:**

1. **proposal.md** -- frozen design document with:
   - Approach section
   - YAML model requirements
   - Acceptance criteria (consumed by verifier)

2. **tasks.md** -- machine-readable YAML with:
```yaml
tasks:
  - id: T1
    subject: "Task description"
    agent: judo-model-designer
    blockedBy: []
  - id: T-FINALIZE
    subject: "Model finalization"
    agent: judo-model-designer
    blockedBy: [T1, T2]  # all model tasks
  - id: T3
    subject: "Backend implementation"
    agent: judo-backend-developer
    blockedBy: [T-FINALIZE]  # code tasks depend on finalize
```

**T-FINALIZE sentinel (PROP-05):**
- Included ONLY when `tasks.md` contains model tasks (agent: `judo-model-designer`)
- All model tasks listed in its `blockedBy` (T-FINALIZE waits for all model work)
- All code/test tasks list `T-FINALIZE` in their `blockedBy` (code waits for finalize)
- The apply engine in Phase 4 uses this sentinel to trigger the model finalize sequence

### Agent 2: judo-verifier (VERIFY-01 through VERIFY-05)

**Purpose:** Reads acceptance criteria from proposal.md, checks implementation, writes verification.md

**Configuration:**
| Field | Value | Rationale |
|-------|-------|-----------|
| tools | Read, Write, Glob, Grep, Bash | Needs Read for files, Bash for `judo-cli graphql` + build checks |
| model | sonnet | Analytical task requiring reasoning |
| disallowedTools | Edit, Task | No file editing, no subagent spawning |
| skills | judo-model-cli-readonly | Needs CLI queries for model verification |
| hooks | PreToolUse guard + PostToolUse track_files + SubagentStop decision | Full hook suite |

**IMPORTANT -- Skill hook stacking:** The `judo-model-cli-readonly` skill adds its own mermaid PreToolUse/PostToolUse hooks on Bash. These fire IN ADDITION to the verifier guard hook. The mermaid hooks are utility (fail-open) and do not conflict with guard behavior.

**Guard hook (verifier-guard.py):**
- Matcher: `"Bash|Write"` (same pattern as researcher guards)
- Write allowed to paths ending with: `verification.md`
- Bash whitelist: same as researcher whitelist (`ls`, `cat`, `grep`, `find`, `head`, `tail`, `wc`, `python3`, `test`, `echo`, `stat`, `file`, `diff`) PLUS `judo-cli.jar` with model/ reference (for model state queries) PLUS `judo_cli` as an allowed prefix (alias pattern)
- Additionally allow: `mvn` (for build/test status checks), `./judo.sh` (for build verification)
- Uses `sys.exit(2)` to block

**Output artifact -- verification.md:**
```markdown
# Verification Report

**Date:** <timestamp>
**Change:** <change-id>
**Verifier:** judo-verifier

## Acceptance Criteria Checks

| # | Criterion | Status | Evidence |
|---|-----------|--------|----------|
| 1 | Entity X exists with attributes a,b,c | PASS | GraphQL query returned expected structure |
| 2 | Interceptor Y registered | FAIL | Service not found in bundle list |

## Summary

- Total checks: N
- Passed: X
- Failed: Y

## Gap List

### Gap 1: Interceptor Y not registered
- **Expected:** ...
- **Actual:** ...
- **Suggested fix:** ...
```

### Agent 3: judo-change-backpropagator (BKPROP-01, BKPROP-02, BKPROP-03, BKPROP-05)

**Purpose:** When verification finds gaps, creates fix tasks and appends Gap Fixes to proposal.md

**Configuration:**
| Field | Value | Rationale |
|-------|-------|-----------|
| tools | Read, Write, Glob | Needs Read for verification.md/proposal.md/tasks.md, Write for appending |
| model | sonnet | Analytical task |
| disallowedTools | Edit, Task, Bash | Append-only via Write (not Edit); no shell access |
| skills | (none) | Works with pipeline artifacts, no domain CLI needed |
| hooks | PreToolUse guard + PostToolUse track_files + SubagentStop decision | Full hook suite |

**Guard hook (backpropagator-guard.py):**
- Matcher: `"Write"` (only Write needs guarding)
- Write allowed to paths ending with: `proposal.md`, `tasks.md`
- Block everything else
- Uses `sys.exit(2)` to block

**CRITICAL CONSTRAINT -- Append-only for proposal.md (BKPROP-02):**
- The agent uses Write (not Edit) to preserve the original proposal
- When writing `proposal.md`, the agent must Read the current content first, then Write the full content with the new `## Gap Fixes` section appended
- This is an append-only convention enforced by the agent instructions (not the guard hook)
- The guard only validates the file path, not the content

**Gap Fixes section format (appended to proposal.md):**
```markdown
## Gap Fixes

### Gap Fix 1: Missing Customer -> Address relation
- **Gap found:** Query returned totalCount: 0 for Customer relations
- **Found by:** judo-verifier (verification.md)
- **Fix task added:** T15 - Create relation via mutation
- **Agent:** judo-model-designer
- **Attempt:** 1/3
```

**New task entries in tasks.md:**
```yaml
  - id: T15
    subject: "Fix: Create Customer -> Address relation"
    agent: judo-model-designer
    blockedBy: []
    fix_for: "Gap Fix 1"
```

### Agent 4: judo-git-manager (GIT-01 through GIT-06)

**Purpose:** Commits changes using only `git add` + `git commit`, with branch policy enforcement

**Configuration:**
| Field | Value | Rationale |
|-------|-------|-----------|
| tools | Bash, AskUserQuestion | Only git commands and user interaction |
| model | haiku | Cheap, fast -- only does git operations |
| disallowedTools | Read, Write, Edit, Grep, Glob, Task | No file access at all |
| skills | (none) | No domain knowledge needed |
| hooks | PreToolUse guard only | Guard only -- no track_files, no decision |
| permissionMode | default | Standard |

**Why no SubagentStop decision hook:** The git-manager is not a JUDOSPEC workflow agent that produces file artifacts. It produces git commits. Its completion is observed by the orchestrator directly (apply/archive command).

**Why no PostToolUse track_files hook:** The git-manager does not Write or Edit files. It only runs Bash commands (`git add`, `git commit`).

**Guard hook (git-manager-guard.py):**
- Matcher: `"Bash"` (only tool that needs guarding; AskUserQuestion is always safe)
- Bash allowed ONLY for commands starting with `git add` or `git commit`
- Block ALL other commands
- ADDITIONAL CHECK: Detect current branch via `subprocess.run(["git", "branch", "--show-current"])` within the hook itself
- If branch is `develop`, `main`, or `master` -- block with reason: "Cannot commit directly to {branch}. Switch to a feature branch first."
- Block `git add -A` and `git add .` explicitly (GIT-05)
- Uses `sys.exit(2)` to block

**Branch detection approach (verified pattern using subprocess):**

```python
import subprocess
import os

def get_current_branch():
    """Get current git branch. Returns None on failure (fail-closed)."""
    try:
        result = subprocess.run(
            ["git", "branch", "--show-current"],
            capture_output=True, text=True, timeout=5,
            cwd=os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())
        )
        return result.stdout.strip() if result.returncode == 0 else None
    except Exception:
        return None  # Unknown branch -- block for safety

def validate_bash_command(command):
    """Validate git commands against whitelist + branch policy."""
    stripped = command.strip()

    if stripped.startswith("git add "):
        # Block "git add -A" and "git add ."
        if " -A" in stripped or stripped.endswith(" .") or " --all" in stripped:
            block_response(
                "git add -A / git add . / git add --all not allowed. "
                "Use git add <specific-files> instead."
            )
        allow_response()

    if stripped.startswith("git commit"):
        # Check branch policy
        branch = get_current_branch()
        if branch in ("develop", "main", "master"):
            block_response(
                f"Cannot commit directly to {branch}. "
                "Switch to a feature branch first."
            )
        if branch is None:
            block_response(
                "Could not determine current branch. "
                "Refusing to commit for safety."
            )
        allow_response()

    block_response(
        f"Command not allowed. git-manager can only run "
        "'git add <files>' and 'git commit'."
    )
```

**Commit message format (GIT-04):**
- Pattern: `<ticket-number> <one-liner description>`
- Ticket number extracted from branch name matching `feature/<ticket>_<description>` or `feature/<ticket>-<description>`
- Agent instructions tell it how to extract the ticket number

**AskUserQuestion usage (GIT-06):**
- If branch detection returns no feature branch pattern, agent uses AskUserQuestion to ask user to create/switch to a feature branch
- Agent NEVER creates branches itself

### Guard 5: model-designer-guard.py (MDSAFE-01, MDSAFE-02)

**Purpose:** Block Write and Edit tools on existing `judo-model-designer` agent while allowing unrestricted Bash

**Configuration change to judo-model-designer.md.hbs:**
Add hooks section to existing frontmatter:
```yaml
hooks:
  PreToolUse:
    - matcher: "Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/model-designer-guard.py"
```

**Current model-designer frontmatter (verified from source):**
```yaml
---
name: judo-model-designer
description: Execute model mutations, validate transformations, and query JUDO models using the CLI.
tools: Read, Grep, Glob, Bash
model: inherit
permissionMode: default
skills: judo-model-cli
---
```

Note: The current frontmatter does NOT have `disallowedTools` or `hooks`. Phase 2 adds the PreToolUse hook. Write and Edit are not in the `tools` list already, but the guard provides defense-in-depth.

**Guard hook (model-designer-guard.py):**
- Matcher: `"Write|Edit"` (Bash is unrestricted, Read/Grep/Glob are safe)
- BLOCK Write and Edit always -- unconditional
- Reason: "Model files should only be modified via CLI commands, not direct file writing."
- This is the simplest guard -- no whitelist, no path checking, just unconditional block
- Uses `sys.exit(2)` to block

```python
def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # GUARD CONVENTION: Fail closed on parse errors
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    # GUARD-02: Validate required fields exist before processing
    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name:
        block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

    if tool_input is None:
        block_response("Guard hook received input without tool_input. Tool call blocked for safety.")

    if tool_name in ("Write", "Edit"):
        block_response(
            "Write/Edit not allowed for judo-model-designer. "
            "Model files should only be modified via CLI commands (judo-cli)."
        )

    # Other tools that reach this guard (shouldn't happen with "Write|Edit" matcher)
    # But fail closed for safety
    block_response(f"Unexpected tool '{tool_name}' in model-designer guard. Blocking for safety.")
```

## Common Pitfalls

### Pitfall 1: Using sys.exit(1) Instead of sys.exit(2) for Blocking
**What goes wrong:** Guard hook appears to work but actually allows tool calls through. Exit code 1 is a non-blocking error -- stderr is shown in verbose mode but execution continues.
**Why it happens:** Confusion between exit codes. Many Python scripts use `sys.exit(1)` for errors. Claude Code hook protocol is different.
**How to avoid:** Always use `sys.exit(2)` in `block_response()`. Reference `hook-conventions.md` for the exit code table. This was the primary Phase 1 fix.
**Warning signs:** Agent performs operations that the guard should block. Guard stderr messages appear but tool call still executes.

### Pitfall 2: Guard Matcher Not Matching Intended Tools
**What goes wrong:** A guard registered with matcher `"Write"` will not fire for `Bash` or `Edit` tools. If the agent also needs Bash guarding, the matcher must be `"Bash|Write"`.
**Why it happens:** Matcher is a regex against tool names. It only fires when the tool name matches.
**How to avoid:** Match the guard's matcher to exactly the set of tools that need validation. For proposal-writer/backpropagator (no Bash tool), use `"Write"`. For verifier (has Bash), use `"Bash|Write"`. For model-designer guard (blocks Write+Edit), use `"Write|Edit"`.
**Warning signs:** Guard hook never executes during testing; agent can perform operations it should not.

### Pitfall 3: Git-Manager Guard Allowing Destructive Git Commands
**What goes wrong:** A naive `startswith("git")` check would allow `git push --force`, `git reset --hard`, `git checkout .`, etc.
**Why it happens:** Insufficient command validation.
**How to avoid:** Whitelist only `git add` and `git commit`. Everything else is blocked. Additionally block `git add -A`, `git add .`, and `git add --all` explicitly.
**Warning signs:** Agent commits to wrong branch or runs destructive commands.

### Pitfall 4: Backpropagator Overwriting Proposal Instead of Appending
**What goes wrong:** The agent uses Write to replace the entire proposal.md, losing original content.
**Why it happens:** Write tool overwrites by default. The agent must Read first, then Write the full content with additions.
**How to avoid:** Agent instructions must clearly state: "Read the current content of proposal.md first, then Write the complete content with the new Gap Fixes section appended at the end."
**Warning signs:** Proposal.md shrinks after backpropagation; original design section disappears.

### Pitfall 5: Missing conditionExpression in fullstack-project.yaml
**What goes wrong:** Templates generate into ALL consumer projects, even those without `enableAgentCli=true`.
**Why it happens:** Forgetting to add `conditionExpression: "#shouldGenerateAgentCli()"` to the YAML entry.
**How to avoid:** Every new JUDOSPEC-specific template MUST have this condition. Copy from existing entries.
**Warning signs:** Consumer projects without agent CLI get unexpected `.claude/` files.

### Pitfall 6: T-FINALIZE Sentinel Missing Dependencies
**What goes wrong:** Code tasks start before model finalization completes, leading to stale generated code.
**Why it happens:** Proposal-writer forgets to wire T-FINALIZE as dependency for code/test tasks.
**How to avoid:** Agent instructions must explicitly state the T-FINALIZE wiring rule: ALL model tasks in T-FINALIZE's blockedBy, ALL code/test tasks list T-FINALIZE in their blockedBy.
**Warning signs:** Backend developer tries to implement interceptors before model entities exist.

### Pitfall 7: Guard Hook Permission Not Set to rwxrwx---
**What goes wrong:** Guard hook file is not executable; Python cannot run it.
**Why it happens:** Missing `permission: rwxrwx---` in fullstack-project.yaml entry.
**How to avoid:** All `.py.hbs` hook templates need this permission setting.
**Warning signs:** Hook execution fails with permission denied error.

### Pitfall 8: Fail-Open on JSONDecodeError
**What goes wrong:** Guard hook allows tool calls through when it cannot parse the input JSON.
**Why it happens:** Using `allow_response()` or `sys.exit(0)` in the `except json.JSONDecodeError` handler.
**How to avoid:** Guard hooks MUST call `block_response()` on JSONDecodeError. This is the Phase 1 fail-closed convention. Only tracking/utility hooks fail open.
**Warning signs:** Corrupted or unexpected input silently allows tool calls.

### Pitfall 9: Verifier Guard Not Recognizing judo_cli Alias
**What goes wrong:** Verifier agent uses `judo_cli graphql ...` (from the skill docs) but the guard only recognizes `java -jar ...judo-cli.jar...`.
**Why it happens:** The skill documentation uses a shell alias/function `judo_cli` that expands to the full `java -jar` invocation. The guard sees the raw command string before shell expansion if the agent uses the shorthand directly in its Bash command.
**How to avoid:** The verifier guard must include `judo_cli` in `ALLOWED_BASH_PREFIXES` so both invocation patterns work.
**Warning signs:** Verifier gets blocked on valid CLI queries. Agent cannot run model verification.

### Pitfall 10: Skill Hooks Conflicting with Agent Guard Hooks
**What goes wrong:** The `judo-model-cli-readonly` skill adds mermaid hooks on Bash that fire alongside the agent's guard hook. If not understood, developers may think the guard is not firing or that there are unexpected hook behaviors.
**Why it happens:** Hook stacking -- both skill-level and agent-level hooks fire for the same tool.
**How to avoid:** Understand that utility hooks (mermaid) are fail-open and do not interfere with guard hooks. The guard makes the blocking/allowing decision; mermaid hooks just inject/strip metadata. No action needed beyond awareness.
**Warning signs:** Extra stderr output from mermaid hooks during verifier operations. Not harmful but may confuse debugging.

## Code Examples

Verified patterns from Phase 1 hardened source files and deep codebase analysis.

### Example 1: Complete Guard Hook (Proposal Writer -- Multi-Path Validation)

```python
#!/usr/bin/env python3
"""
Proposal Writer Guard Hook

PreToolUse hook for judo-proposal-writer agent.
- Allows Read, Glob tools immediately (not matched by guard)
- Allows Write only to paths ending with proposal.md, tasks.md, or spec.md
- Blocks all other Write paths

Generated from judo-esm-fullstack-project-template.

HOOK CONVENTION: GUARD (fail-closed)
On any error (parse failure, missing fields, unexpected input), this hook
blocks the tool call. See .claude/docs/hook-conventions.md for details.
"""

import json
import sys


# Allowed path suffixes for this agent
ALLOWED_SUFFIXES = ("proposal.md", "tasks.md", "spec.md")

# Domain-specific guidance message
GUIDANCE = """Write your proposal, tasks, and spec to the designated output paths."""


def block_response(reason: str, allowed_paths: str = None) -> None:
    """Output block response to stderr and exit with blocking status."""
    response = {
        "decision": "block",
        "reason": reason
    }
    if allowed_paths:
        response["allowed_paths"] = allowed_paths

    # Output as XML format for consistency with agent_result
    xml = f"""<hook_response>
  <decision>block</decision>
  <reason>{reason}</reason>
  {"<allowed_paths>" + allowed_paths + "</allowed_paths>" if allowed_paths else ""}
</hook_response>"""

    print(xml, file=sys.stderr)
    sys.exit(2)


def allow_response() -> None:
    """Allow the tool call by exiting with status 0."""
    sys.exit(0)


def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        # GUARD CONVENTION: Fail closed on parse errors
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    # GUARD-02: Validate required fields exist before processing
    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name:
        block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

    if tool_input is None:
        block_response("Guard hook received input without tool_input. Tool call blocked for safety.")

    # Check Write tool path
    if tool_name == "Write":
        file_path = tool_input.get("file_path", "")

        # Allow if path ends with any allowed suffix
        if any(file_path.endswith(suffix) for suffix in ALLOWED_SUFFIXES):
            allow_response()

        # Block with helpful message
        allowed_display = ", ".join(f"**/{s}" for s in ALLOWED_SUFFIXES)
        block_response(
            f"Write blocked: judo-proposal-writer can only write to paths ending with "
            f"{', '.join(ALLOWED_SUFFIXES)}. {GUIDANCE}",
            allowed_display
        )

    # Unknown tool reaching this guard - block for safety
    block_response(f"Unexpected tool '{tool_name}' in proposal-writer guard. Blocking for safety.")


if __name__ == "__main__":
    main()
```

### Example 2: Complete Agent Template Frontmatter (Proposal Writer)

```yaml
---
name: judo-proposal-writer
description: Reads research artifacts and produces proposal.md with acceptance criteria and tasks.md with execution plan.
tools: Read, Write, Glob
model: sonnet
permissionMode: default
disallowedTools:
  - Edit
  - Task
  - Bash
hooks:
  PreToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/guards/proposal-writer-guard.py"
  PostToolUse:
    - matcher: "Write"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
---
```

### Example 3: fullstack-project.yaml Registration Block

```yaml
  # JUDOSPEC - Proposal Writer Agent (only when enableAgentCli=true)
  - name: .claude/agents/judo-proposal-writer.md
    pathExpression: "'.claude/agents/judo-proposal-writer.md'"
    templateName: .claude/agents/judo-proposal-writer.md.hbs
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"

  # JUDOSPEC - Proposal Writer Guard Hook (only when enableAgentCli=true)
  - name: .claude/hooks/judospec/guards/proposal-writer-guard.py
    pathExpression: "'.claude/hooks/judospec/guards/proposal-writer-guard.py'"
    templateName: .claude/hooks/judospec/guards/proposal-writer-guard.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

### Example 4: Updated AGENT_ARTIFACTS in format-agent-decision.py

```python
AGENT_ARTIFACTS = {
    "judo-model-researcher": "research/model.md",
    "judo-backend-researcher": "research/backend.md",
    "judo-frontend-researcher": "research/frontend.md",
    "judo-research-summarizer": "research.md",
    "judo-proposal-writer": "proposal.md",
    "judo-verifier": "verification.md",
    "judo-change-backpropagator": "tasks.md",
}
```

### Example 5: Git-Manager Guard with Subprocess Branch Detection

```python
#!/usr/bin/env python3
"""
Git Manager Guard Hook

PreToolUse hook for judo-git-manager agent.
- Allows only 'git add <specific-files>' and 'git commit' commands
- Blocks git add -A, git add ., git add --all
- Blocks commits to develop, main, master branches

Generated from judo-esm-fullstack-project-template.

HOOK CONVENTION: GUARD (fail-closed)
On any error (parse failure, missing fields, unexpected input), this hook
blocks the tool call. See .claude/docs/hook-conventions.md for details.
"""

import json
import os
import subprocess
import sys


GUIDANCE = """Use 'git add <specific-files>' then 'git commit -m "<message>"'."""

PROTECTED_BRANCHES = ("develop", "main", "master")


def block_response(reason: str, allowed_paths: str = None) -> None:
    """Output block response to stderr and exit with blocking status."""
    response = {
        "decision": "block",
        "reason": reason
    }
    if allowed_paths:
        response["allowed_paths"] = allowed_paths

    xml = f"""<hook_response>
  <decision>block</decision>
  <reason>{reason}</reason>
  {"<allowed_paths>" + allowed_paths + "</allowed_paths>" if allowed_paths else ""}
</hook_response>"""

    print(xml, file=sys.stderr)
    sys.exit(2)


def allow_response() -> None:
    """Allow the tool call by exiting with status 0."""
    sys.exit(0)


def get_current_branch():
    """Get current git branch. Returns None on failure (fail-closed)."""
    try:
        result = subprocess.run(
            ["git", "branch", "--show-current"],
            capture_output=True, text=True, timeout=5,
            cwd=os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())
        )
        return result.stdout.strip() if result.returncode == 0 else None
    except Exception:
        return None


def validate_bash_command(command):
    """Validate git commands against whitelist + branch policy."""
    stripped = command.strip()

    if stripped.startswith("git add "):
        if " -A" in stripped or stripped.endswith(" .") or " --all" in stripped:
            block_response(
                "git add -A / git add . / git add --all not allowed. "
                "Use git add <specific-files> instead."
            )
        allow_response()

    if stripped.startswith("git commit"):
        branch = get_current_branch()
        if branch in PROTECTED_BRANCHES:
            block_response(
                f"Cannot commit directly to {branch}. "
                "Switch to a feature branch first."
            )
        if branch is None:
            block_response(
                "Could not determine current branch. "
                "Refusing to commit for safety."
            )
        allow_response()

    block_response(
        f"Command not allowed. git-manager can only run "
        f"'git add <files>' and 'git commit'. {GUIDANCE}"
    )


def main():
    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        block_response("Guard hook failed to parse input JSON. Tool call blocked for safety.")

    tool_name = input_data.get("tool_name")
    tool_input = input_data.get("tool_input")

    if not tool_name:
        block_response("Guard hook received input without tool_name. Tool call blocked for safety.")

    if tool_input is None:
        block_response("Guard hook received input without tool_input. Tool call blocked for safety.")

    if tool_name == "Bash":
        validate_bash_command(tool_input.get("command", "").strip())

    block_response(f"Unexpected tool '{tool_name}' in git-manager guard. Blocking for safety.")


if __name__ == "__main__":
    main()
```

### Example 6: Verifier Guard with Extended Bash Whitelist

```python
# Verifier-specific Bash whitelist (extends researcher pattern)
ALLOWED_BASH_PREFIXES = (
    # Standard read-only commands (same as researcher guards)
    "ls", "cat", "grep", "find", "head", "tail", "wc",
    "python3", "test", "echo", "stat", "file", "diff",
    # Verifier additions: build/test status checking
    "mvn", "judo_cli",
)

# Also allow ./judo.sh as a special case
ALLOWED_SCRIPT_PREFIXES = ("./judo.sh",)

def validate_bash_command(command: str) -> None:
    """Validate a Bash command against the verifier whitelist."""
    if not command:
        block_response(f"Empty Bash command not allowed. {GUIDANCE}")

    pipe_segments = command.split("|")
    first_segment = pipe_segments[0].strip()
    first_word = first_segment.split()[0] if first_segment else ""
    first_word_basename = first_word.rsplit("/", 1)[-1]

    # Allow judo-cli.jar commands (full java -jar invocation)
    if first_word_basename == "java" and ALLOWED_CLI_JAR in first_segment:
        allow_response()

    # Allow ./judo.sh commands
    if any(first_segment.startswith(prefix) for prefix in ALLOWED_SCRIPT_PREFIXES):
        allow_response()

    # Standard whitelist check
    if first_word_basename in ALLOWED_BASH_PREFIXES:
        allow_response()

    block_response(
        f"Bash command '{first_word}' not allowed. "
        f"Permitted: {', '.join(ALLOWED_BASH_PREFIXES)}, "
        f"java -jar ...{ALLOWED_CLI_JAR}, or ./judo.sh. {GUIDANCE}"
    )
```

## Per-Agent Configuration Summary

| Agent | Tools | Model | disallowedTools | Guard Matcher | Guard Logic | SubagentStop | track_files | Skills |
|-------|-------|-------|-----------------|---------------|-------------|-------------|-------------|--------|
| proposal-writer | Read, Write, Glob | sonnet | Edit, Task, Bash | `"Write"` | paths: proposal.md, tasks.md, spec.md | YES | YES (Write) | none |
| verifier | Read, Write, Glob, Grep, Bash | sonnet | Edit, Task | `"Bash\|Write"` | Write: verification.md; Bash: whitelist + CLI + mvn/judo.sh | YES | YES (Write) | judo-model-cli-readonly |
| backpropagator | Read, Write, Glob | sonnet | Edit, Task, Bash | `"Write"` | paths: proposal.md, tasks.md | YES | YES (Write) | none |
| git-manager | Bash, AskUserQuestion | haiku | Read, Write, Edit, Grep, Glob, Task | `"Bash"` | git add/commit only; branch policy; blocks git add -A/. | NO | NO | none |
| model-designer (guard only) | Read, Grep, Glob, Bash | inherit | (none in frontmatter) | `"Write\|Edit"` | block Write and Edit always | NO (existing) | NO (existing) | judo-model-cli |

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Guards used sys.exit(1) to block | Guards use sys.exit(2) to block | Phase 1 (COMPLETED, verified) | All new guards MUST use sys.exit(2) |
| Guards failed open on JSON parse error | Guards fail CLOSED on parse error | Phase 1 (COMPLETED, verified) | block_response() on JSONDecodeError |
| No field validation in guards | GUARD-02 field validation pattern | Phase 1 (COMPLETED, verified) | tool_name and tool_input validated before logic |
| No hook convention docs | hook-conventions.md documents exit codes | Phase 1 (COMPLETED, verified) | Reference doc for all hook authors |
| Direct git add -A in lifecycle hooks | Delegation to judo-git-manager | Phase 2 (this phase creates the agent) | Git operations become branch-aware with policy enforcement |
| Model-designer has unrestricted Write/Edit | Guard blocks Write/Edit | Phase 2 (this phase) | Model files only changeable via CLI |
| 4 agents in AGENT_ARTIFACTS | 7 agents in AGENT_ARTIFACTS | Phase 2 (this phase) | New agents get consistent SubagentStop formatting |

## Open Questions

1. **Verifier Bash whitelist scope**
   - What we know: Verifier needs `judo-cli graphql` for model checks and `mvn test` / `./judo.sh build` for build/test checks
   - What's unclear: Should the whitelist include `mvn` and `./judo.sh` directly, or should those be via `java -jar` paths? Existing researcher guards only allow `judo-cli.jar` + read-only commands.
   - Recommendation: Add `mvn`, `judo_cli`, and `./judo.sh` to the Bash whitelist for verifier. The verifier needs to check build/test status, which requires running these commands. This is a wider whitelist than researchers but appropriate for verification duties.

2. **Backpropagator artifact in AGENT_ARTIFACTS**
   - What we know: The backpropagator writes to both `proposal.md` and `tasks.md`
   - What's unclear: Which should be the primary artifact in `AGENT_ARTIFACTS`?
   - Recommendation: Use `tasks.md` as the primary artifact since that is the actionable output the apply engine consumes. The `proposal.md` append is for audit trail.

3. **Git-manager branch pattern regex**
   - What we know: Branch pattern is `feature/<ticket-number>_<description>` per state.md WIP #14
   - What's unclear: Are there other valid patterns (e.g., `feature/<ticket>-<description>`, `bugfix/<ticket>_<desc>`)?
   - Recommendation: Start with `feature/` prefix matching. The agent instructions should extract the ticket number from any branch matching `feature/<anything>`. For non-feature branches, use AskUserQuestion.

4. **Model-designer guard vs disallowedTools**
   - What we know: Current model-designer frontmatter lists `tools: Read, Grep, Glob, Bash` -- Write and Edit are already NOT in the tools list
   - What's unclear: Is the guard redundant if Write/Edit are not listed in tools?
   - Recommendation: Add the guard for defense-in-depth. The tools list is the primary control, but the guard provides a fail-safe if the frontmatter is ever modified to add Write/Edit. The guard should also block for safety even if the tool should not reach it.

5. **Hook stacking order with skill hooks**
   - What we know: The verifier uses `judo-model-cli-readonly` skill which adds mermaid hooks on Bash PreToolUse/PostToolUse. The verifier also has its own guard hook on Bash via PreToolUse.
   - What's unclear: The exact execution order when both skill-level and agent-level hooks fire for the same tool.
   - Recommendation: This is a non-issue for correctness because the mermaid hooks are utility (fail-open) and do not make blocking decisions. The guard hook's exit code is what determines allow/block. Document this stacking for awareness but no code changes needed.

## Requirements Coverage Matrix

All 21 Phase 2 requirements have been researched and mapped to implementation plans:

| Requirement | Agent/Guard | Status | Notes |
|-------------|------------|--------|-------|
| PROP-02 | proposal-writer agent | RESEARCHED | Reads research artifacts, produces proposal.md |
| PROP-03 | proposal-writer agent | RESEARCHED | YAML tasks.md with IDs, agents, blockedBy |
| PROP-04 | proposal-writer-guard.py | RESEARCHED | Write restricted to proposal.md, tasks.md, spec.md |
| PROP-05 | proposal-writer agent | RESEARCHED | T-FINALIZE sentinel logic in agent instructions |
| VERIFY-01 | verifier agent | RESEARCHED | Reads proposal.md acceptance criteria |
| VERIFY-02 | verifier agent + guard | RESEARCHED | judo-cli graphql allowed in Bash whitelist |
| VERIFY-03 | verifier agent + guard | RESEARCHED | mvn/judo.sh in Bash whitelist for build checks |
| VERIFY-04 | verifier agent | RESEARCHED | Structured verification.md format |
| VERIFY-05 | verifier-guard.py | RESEARCHED | Write restricted to verification.md |
| BKPROP-01 | backpropagator agent | RESEARCHED | Creates fix tasks from verification gaps |
| BKPROP-02 | backpropagator agent | RESEARCHED | Append-only Write to proposal.md |
| BKPROP-03 | backpropagator agent | RESEARCHED | Fix tasks in tasks.md with blockedBy |
| BKPROP-05 | backpropagator-guard.py | RESEARCHED | Write restricted to proposal.md, tasks.md |
| GIT-01 | git-manager agent | RESEARCHED | Branch-aware commit policy |
| GIT-02 | git-manager-guard.py | RESEARCHED | Only git add + git commit allowed |
| GIT-03 | git-manager-guard.py | RESEARCHED | Branch check via subprocess, blocks protected branches |
| GIT-04 | git-manager agent | RESEARCHED | Ticket extraction from branch name |
| GIT-05 | git-manager-guard.py | RESEARCHED | Blocks git add -A/./--all |
| GIT-06 | git-manager agent | RESEARCHED | AskUserQuestion when no feature branch |
| MDSAFE-01 | model-designer-guard.py | RESEARCHED | Blocks Write and Edit unconditionally |
| MDSAFE-02 | model-designer-guard.py | RESEARCHED | Bash unrestricted (not matched by guard) |
| INTEG-01 | format-agent-decision.py | RESEARCHED | 3 new entries in AGENT_ARTIFACTS |
| TMPL-01 | fullstack-project.yaml | RESEARCHED | conditionExpression pattern verified |
| TMPL-02 | fullstack-project.yaml | RESEARCHED | permission: rwxrwx--- pattern verified |

## Sources

### Primary (HIGH confidence)
- `model-researcher-guard.py.hbs` (Phase 1 hardened, verified in Phase 1 VERIFICATION.md) -- Canonical guard pattern with sys.exit(2), fail-closed, GUARD-02 validation
- `backend-researcher-guard.py.hbs` (Phase 1 hardened) -- Confirms identical pattern across guards
- `frontend-researcher-guard.py.hbs` (Phase 1 hardened) -- Confirms identical pattern across guards
- `hook-conventions.md.hbs` (Phase 1 created) -- Exit code protocol: 0=allow, 1=non-blocking error, 2=block
- `format-agent-decision.py.hbs` -- AGENT_ARTIFACTS dict structure, SubagentStop handler
- `judo-model-researcher.md.hbs` -- Agent frontmatter schema, hook wiring syntax, full body structure
- `judo-backend-researcher.md.hbs` -- Confirms identical frontmatter pattern for researcher agents
- `judo-frontend-researcher.md.hbs` -- Confirms identical frontmatter pattern for researcher agents
- `judo-research-summarizer.md.hbs` -- Non-researcher agent with track_files + decision hooks
- `judo-model-designer.md.hbs` -- Current frontmatter needing guard addition (no hooks currently)
- `judo-backend-developer.md.hbs` -- Developer agent pattern (inherit model, PostToolUse track_files)
- `judo-frontend-developer.md.hbs` -- Developer agent pattern confirmation
- `judo-deployment.md.hbs` -- Lightweight agent pattern (sonnet model, no hooks)
- `judo-e2e-testing.md.hbs` -- Testing agent pattern (inherit model, PostToolUse track_files)
- `judo-integration-testing.md.hbs` -- Testing agent pattern confirmation
- `fullstack-project.yaml` (1168 lines) -- Template registration patterns, ALL entries verified
- `settings.json.hbs` -- Settings structure including `auto_commit`, `supervision_level`, permissions
- `track_files.py.hbs` -- PostToolUse hook pattern for file tracking (fail-open)
- `judospec_registry.py.hbs` -- Registry module with load_settings() function
- `inject-change-context.py.hbs` -- PreToolUse utility hook pattern (updatedInput)
- `xml-rule.md.hbs` -- XML delegation protocol for agent_result format
- `judo-model-cli-readonly/SKILL.md.hbs` -- Skill with mermaid hooks (hook stacking evidence)
- `judo-model-cli/SKILL.md.hbs` -- Full skill with mermaid hooks
- `Phase 1 VERIFICATION.md` -- Confirms 5/5 truths verified, all guard hardening complete

### Secondary (MEDIUM confidence)
- `.planning/ROADMAP.md` -- Phase dependencies and success criteria
- `.planning/REQUIREMENTS.md` -- Full requirement specifications (24 Phase 2 requirements)
- `AGENTS.md` -- Build commands and project structure reference
- `commands/judospec/research.md.hbs` -- Orchestrator command pattern showing Task management
- `commands/judospec/apply.md.hbs` -- Command frontmatter with hooks and disallowedTools

## Metadata

**Confidence breakdown:**
- Guard hook patterns (exit codes, block_response): HIGH -- Verified directly from Phase 1 hardened source code + Phase 1 verification report (5/5 truths)
- Agent template patterns: HIGH -- Derived directly from ALL 10 existing agent templates (read and analyzed each one)
- Template registration: HIGH -- Derived directly from existing entries in fullstack-project.yaml (1168 lines reviewed)
- format-agent-decision.py updates: HIGH -- Direct code inspection, simple dict addition
- Agent-specific configurations: HIGH -- Derived from requirements with detailed specs, cross-referenced with existing agent patterns
- Hook stacking behavior: HIGH -- Verified from judo-model-cli-readonly/SKILL.md.hbs frontmatter showing mermaid hooks
- judo_cli alias handling: HIGH -- Verified from skill docs using judo_cli shorthand, guard code checking java + judo-cli.jar
- T-FINALIZE sentinel logic: MEDIUM -- Specified in requirements but no existing implementation to verify against
- Git-manager branch detection via subprocess: MEDIUM -- Approach is sound but subprocess call in guard hook is an untested pattern in this codebase
- Verifier Bash whitelist (mvn/judo.sh additions): MEDIUM -- Logical extension of researcher pattern but wider scope needs validation

**Research date:** 2026-02-10
**Valid until:** 2026-03-10 (stable domain -- Handlebars templates and Python hooks, no external API dependencies)
