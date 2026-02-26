# Phase 6: Schema Foundation & Validation Hook - Research

**Researched:** 2026-02-13
**Domain:** Claude Code SubagentStop hooks, XML validation, Handlebars template agent frontmatter
**Confidence:** HIGH (verified against live codebase + official Claude Code docs)

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Schema registry approach
- No separate `agent-schemas.json.hbs` file -- schema is NOT centralized
- Each agent's frontmatter declares its own expected output fields via `--output-fields` CLI argument passed to the SubagentStop hook
- Example: `command: python3 "...format-agent-decision.py" --output-fields "agent,status,artifacts,reason,gaps"`
- The hook is generic -- it validates whatever fields it's told to expect, with no agent-specific logic

#### Validation hook behavior
- `format-agent-decision.py` becomes a **pure validator** -- no more XML generation
- Agents are fully responsible for producing their own XML output (instructions in each agent's `## Output Schema` section)
- Hook performs: XML parse check (well-formed?) + presence check (expected elements exist?)
- No type checking, enum validation, or internal structure validation -- presence only
- Validation warnings go to **stdout as `<validation_warnings>` XML section** (orchestrator can programmatically see what was missing)
- Fail-open: malformed XML or missing fields trigger warnings but never block (exit 0)

#### Documentation strategy -- three layers
- **xml-rule.md.hbs** -> Core fields only (agent, status, reason, artifacts, delegate_to, error_context). Loaded by commands only, NOT agents. Full protocol reference for orchestrator parsing.
- **Each command** (apply.md.hbs, research.md.hbs, etc.) -> Documents what to do with extension fields from its own subagents. E.g., apply.md documents how to parse verifier's `<gaps>`, model-designer's `<build>`.
- **Each agent** .md.hbs -> New `## Output Schema` section documenting what it produces. Agents only see their own output contract.
- Remove `@.claude/rules/xml-rule.md` references from all 7 agents that currently load it

#### Transition rollout
- Phase 6 adds SubagentStop hook with `--output-fields` to ALL 14 agents (not incrementally)
- Phase 6 adds `## Output Schema` documentation section to ALL 14 agents (core fields for now, extensions added in Phases 7-8)
- Before switching hook to validate-only mode: verify that all 7 existing AGENT_ARTIFACTS agents already have correct XML output instructions in their templates -- fix any that don't
- Agents without SubagentStop hooks today (model-designer, backend-developer, frontend-developer, git-manager, integration-testing, e2e-testing, deployment) get the hook added in Phase 6

### Claude's Discretion
- Exact `<validation_warnings>` XML format and content
- How the hook discovers/parses the agent's XML output from SubagentStop input
- Whether to rename `format-agent-decision.py` to reflect its new validate-only role
- Ordering and grouping within the `## Output Schema` sections

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

## Summary

Phase 6 transforms `format-agent-decision.py` from an XML generator into a generic validator, makes all 14 agents self-describing through `## Output Schema` documentation sections, and scopes `xml-rule.md` to commands-only. The core technical mechanism is straightforward: the hook's `command` string in each agent's frontmatter includes `--output-fields "field1,field2,..."` as a CLI argument, and the hook uses Python's `argparse` to parse it. The hook then reads the agent's XML output from the SubagentStop input and validates field presence.

Three critical technical findings inform planning:

1. **The `--output-fields` CLI argument pattern works.** Claude Code hook `command` fields are static strings defined in frontmatter YAML. The string `python3 "...format-agent-decision.py" --output-fields "agent,status,artifacts,reason"` is valid -- the hook receives these as argv, not from stdin. The stdin JSON provides `agent_type`, `agent_transcript_path`, and session context separately.

2. **XML output discovery requires reading agent transcript.** The SubagentStop stdin JSON does NOT include the agent's text output. To find the agent's `<agent_result>` XML, the hook must read `agent_transcript_path` (a JSONL file in `~/.claude/projects/.../subagents/`) and scan for the XML block in the agent's messages. Alternatively, the hook can simply validate whatever XML the orchestrator will eventually see -- but the most reliable approach is transcript scanning.

3. **7 agents currently reference `@.claude/rules/xml-rule.md` and must have that reference removed.** These are: judo-model-researcher, judo-backend-researcher, judo-frontend-researcher, judo-research-summarizer, judo-proposal-writer, judo-verifier, judo-change-backpropagator. The apply.md.hbs command also references it and should KEEP it (commands are the audience for xml-rule.md going forward).

**Primary recommendation:** Implement in three waves: (1) rewrite hook as generic validator with `--output-fields` support, (2) update all 14 agent frontmatters with SubagentStop hook + `--output-fields` and `## Output Schema` sections, (3) update xml-rule.md to command-facing only and remove agent references.

## Standard Stack

### Core
| Component | Version | Purpose | Why Standard |
|-----------|---------|---------|--------------|
| Python 3 | System | Hook implementation language | All existing hooks use Python 3 |
| `argparse` | stdlib | Parse `--output-fields` CLI argument | Standard library, no dependencies |
| `xml.etree.ElementTree` | stdlib | Parse and validate XML from agent output | Standard library, lightweight XML parser |
| Handlebars (.hbs) | 4.1.2 | Template engine for all agent/hook/command files | Existing project stack |

### Supporting
| Component | Version | Purpose | When to Use |
|-----------|---------|---------|-------------|
| `json` | stdlib | Parse SubagentStop stdin JSON | Always -- all hooks receive JSON stdin |
| `re` | stdlib | Extract XML blocks from agent transcript text | When scanning transcript for `<agent_result>` |
| `pathlib` | stdlib | File path handling for transcript reading | When resolving `agent_transcript_path` |
| `logging` | stdlib | Warning output for validation failures | Always -- consistent with existing hook pattern |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `xml.etree.ElementTree` | `lxml` | lxml has better validation but requires pip install -- unacceptable for hooks |
| `argparse` for `--output-fields` | Environment variables | Env vars would work but CLI args are explicit and visible in frontmatter YAML |
| Transcript scanning for XML | Rely on orchestrator to pass XML | Orchestrator doesn't pass agent output to SubagentStop hooks -- stdin only has metadata |

## Architecture Patterns

### Current State: Files That Change

```
.claude/
├── hooks/judospec/decisions/
│   └── format-agent-decision.py.hbs    # REWRITE: generator -> validator
├── rules/
│   └── xml-rule.md.hbs                 # MODIFY: scope to commands only
├── agents/
│   ├── judo-model-researcher.md.hbs    # MODIFY: add --output-fields, add ## Output Schema, REMOVE @xml-rule.md
│   ├── judo-backend-researcher.md.hbs  # MODIFY: same
│   ├── judo-frontend-researcher.md.hbs # MODIFY: same
│   ├── judo-research-summarizer.md.hbs # MODIFY: same
│   ├── judo-proposal-writer.md.hbs     # MODIFY: same
│   ├── judo-verifier.md.hbs            # MODIFY: same
│   ├── judo-change-backpropagator.md.hbs # MODIFY: same
│   ├── judo-model-designer.md.hbs      # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   ├── judo-backend-developer.md.hbs   # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   ├── judo-frontend-developer.md.hbs  # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   ├── judo-git-manager.md.hbs         # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   ├── judo-integration-testing.md.hbs # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   ├── judo-e2e-testing.md.hbs         # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
│   └── judo-deployment.md.hbs          # MODIFY: add SubagentStop hook + --output-fields + ## Output Schema
└── commands/judospec/
    ├── apply.md.hbs                    # KEEP @xml-rule.md reference (commands are the audience)
    └── research.md.hbs                 # KEEP @xml-rule.md reference if present
```

### Pattern 1: `--output-fields` via Static Command String

**What:** Each agent's SubagentStop hook command includes the field list as a CLI argument. The hook uses `argparse` to extract it.

**When to use:** Every agent's SubagentStop configuration in frontmatter YAML.

**Frontmatter example:**
```yaml
hooks:
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason,gaps"
```

**Hook parsing example:**
```python
import argparse
import json
import sys

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--output-fields', default='agent,status,reason')
    args, _ = parser.parse_known_args()

    expected_fields = [f.strip() for f in args.output_fields.split(',')]

    # Read SubagentStop input from stdin
    input_data = json.load(sys.stdin)
    agent_type = input_data.get('agent_type', 'unknown')

    # ... validate XML against expected_fields ...
    sys.exit(0)  # Always exit 0 (fail-open)
```

**Source:** Verified against Claude Code hooks docs -- `command` is a static string, supports arguments.

### Pattern 2: XML Discovery from Agent Transcript

**What:** The hook reads `agent_transcript_path` from SubagentStop stdin to find the agent's `<agent_result>` XML output.

**When to use:** Inside the rewritten `format-agent-decision.py` to locate what the agent produced.

**Example:**
```python
import json
import re
from pathlib import Path

def find_agent_xml(transcript_path: str) -> str | None:
    """Scan agent transcript JSONL for <agent_result> XML block."""
    path = Path(transcript_path)
    if not path.exists():
        return None

    xml_pattern = re.compile(r'<agent_result>.*?</agent_result>', re.DOTALL)

    # Read JSONL backwards (most recent messages first)
    lines = path.read_text().strip().split('\n')
    for line in reversed(lines):
        try:
            entry = json.loads(line)
            # Look in assistant message content
            content = entry.get('content', '') or entry.get('message', {}).get('content', '')
            if isinstance(content, str):
                match = xml_pattern.search(content)
                if match:
                    return match.group(0)
        except (json.JSONDecodeError, AttributeError):
            continue
    return None
```

**Source:** Claude Code docs confirm `agent_transcript_path` points to subagent's JSONL transcript. Confidence: MEDIUM -- exact JSONL schema not fully documented; may need runtime testing.

### Pattern 3: Presence-Only Validation with Warning Output

**What:** The hook checks only that expected XML elements exist at top level (no type/enum/structure validation). Warnings go to stdout as XML that the orchestrator can see.

**When to use:** The core validation logic in the rewritten hook.

**Example:**
```python
import xml.etree.ElementTree as ET

def validate_xml(xml_string: str, expected_fields: list[str]) -> tuple[bool, list[str]]:
    """Validate XML presence of expected fields. Returns (valid, warnings)."""
    warnings = []

    try:
        root = ET.fromstring(xml_string)
    except ET.ParseError as e:
        return False, [f"XML parse error: {e}"]

    if root.tag != 'agent_result':
        warnings.append(f"Expected <agent_result> root, found <{root.tag}>")

    found_fields = {child.tag for child in root}

    for field in expected_fields:
        if field not in found_fields:
            warnings.append(f"Missing expected field: <{field}>")

    return len(warnings) == 0, warnings

def format_warnings(warnings: list[str]) -> str:
    """Format warnings as XML section for orchestrator visibility."""
    if not warnings:
        return ""
    lines = ["<validation_warnings>"]
    for w in warnings:
        escaped = w.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        lines.append(f"  <warning>{escaped}</warning>")
    lines.append("</validation_warnings>")
    return "\n".join(lines)
```

**Source:** Locked decision from CONTEXT.md. Validation is presence-only, fail-open, warnings to stdout as XML.

### Pattern 4: `## Output Schema` Documentation Section in Agent Templates

**What:** Each agent gets a new documentation section that serves as its output contract. The agent sees ONLY its own schema, not other agents' schemas.

**When to use:** Added to all 14 agent `.md.hbs` templates.

**Example (for judo-model-researcher):**
```markdown
## Output Schema

When you complete your task, output an `<agent_result>` XML block to stdout:

```xml
<agent_result>
  <agent>judo-model-researcher</agent>
  <status>complete|blocked|error</status>
  <artifacts>
    <artifact>research/model.md</artifact>
  </artifacts>
  <reason>Brief description of what was accomplished or what went wrong</reason>
</agent_result>
```

### Required Fields
| Field | Description |
|-------|-------------|
| `agent` | Your agent name: `judo-model-researcher` |
| `status` | One of: `complete` (success), `blocked` (guard hook prevented work), `error` (failure) |
| `artifacts` | Files you produced (paths relative to change directory) |
| `reason` | Human-readable explanation of outcome |
```

**Source:** Locked decision -- agents produce their own XML, documented per-agent.

### Anti-Patterns to Avoid

- **Centralized schema registry file:** CONTEXT.md explicitly rules out `agent-schemas.json.hbs`. Each agent declares its fields via `--output-fields` in frontmatter.
- **Hook generates XML for agents:** The hook was an XML generator in v1.0. In v1.1 it becomes validator-only. Agents must produce their own XML.
- **Type/enum validation in hook:** Decision locks validation to presence-only. No checking that `<status>` contains "complete|blocked|error" etc.
- **Blocking on validation failure:** Hook must ALWAYS exit 0. Warnings go to stdout, never exit 2.
- **Loading xml-rule.md from agents:** The three-layer documentation strategy means agents see their own `## Output Schema`, NOT the full protocol reference. Remove all `@.claude/rules/xml-rule.md` references from agents.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| XML parsing | Custom regex parser for XML | `xml.etree.ElementTree` | Handles edge cases (namespaces, CDATA, encoding), stdlib |
| CLI argument parsing | Manual `sys.argv` parsing | `argparse` | Handles quoted strings, defaults, help text properly |
| JSON reading from stdin | Custom line reading | `json.load(sys.stdin)` | Claude Code guarantees JSON on stdin for hooks |
| JSONL transcript reading | Custom binary reader | Line-by-line `json.loads()` | JSONL is line-delimited JSON, simple to parse |

**Key insight:** The hook is intentionally simple -- presence-only XML validation with CLI-provided field lists. Resist adding complexity (type checking, schema registry, nested validation). The user's decision was explicit: keep it generic and dumb.

## Common Pitfalls

### Pitfall 1: SubagentStop Exit Code 2 Creates Infinite Loops
**What goes wrong:** If the hook exits with code 2 ("block"), it prevents the subagent from stopping. The subagent continues indefinitely, trying to produce output that satisfies the hook.
**Why it happens:** Developers confuse SubagentStop blocking (which prevents stopping) with PreToolUse blocking (which prevents an action).
**How to avoid:** The hook MUST always `sys.exit(0)`. Validation failures produce warnings, never blocks. This is a locked decision.
**Warning signs:** Agent sessions that never complete; "stop_hook_active" becoming true in subsequent hook calls.

### Pitfall 2: Agent Transcript JSONL Format May Vary
**What goes wrong:** The hook reads `agent_transcript_path` to find `<agent_result>` XML, but the JSONL entry structure is not fully documented. Different Claude Code versions may store messages differently.
**Why it happens:** Claude Code's internal transcript format is an implementation detail, not a stable API.
**How to avoid:** Use defensive parsing -- try multiple known entry structures (`.content`, `.message.content`, `.text`). If XML not found, log a warning and exit 0 without validation. Never crash on unexpected transcript format.
**Warning signs:** Hook logs "could not find agent XML in transcript" consistently.

### Pitfall 3: Quoted Strings in YAML Frontmatter Command
**What goes wrong:** The `--output-fields` argument value contains commas. If YAML interprets the command string incorrectly, the argument gets truncated.
**Why it happens:** YAML has special characters (`:`, `,`, `{`, `}`) that can interfere with unquoted strings.
**How to avoid:** The entire command must be a properly quoted YAML string. Use double quotes around the command value:
```yaml
command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason"
```
The outer YAML string and inner shell quoting must both be correct. Test with `echo` first.
**Warning signs:** Hook receives truncated or empty `--output-fields` value.

### Pitfall 4: Removing xml-rule.md Reference Breaks Agent XML Instructions
**What goes wrong:** Agents that currently load `@.claude/rules/xml-rule.md` get their XML output instructions from it. If the reference is removed BEFORE adding the `## Output Schema` section, agents lose all XML output guidance and stop producing XML.
**Why it happens:** The `@.claude/rules/xml-rule.md` reference is both documentation (what to output) and protocol (how orchestrators parse). Removing it from agents removes both.
**How to avoid:** Add `## Output Schema` to an agent template FIRST, then remove the `@xml-rule.md` reference. Never leave an agent with neither.
**Warning signs:** Agent stops including `<agent_result>` in its output after template update.

### Pitfall 5: Hook Gets Called for Non-JUDOSPEC Agents
**What goes wrong:** If the hook is registered in global settings (not agent frontmatter), it fires for ALL subagents including built-in ones (Explore, Plan, Bash). The hook fails to parse their output.
**Why it happens:** SubagentStop hooks defined in settings.json fire globally. Agent frontmatter hooks fire only for that agent.
**How to avoid:** The hook is defined PER-AGENT in frontmatter YAML, not in settings.json. This is already the pattern used by all existing JUDOSPEC hooks. Each agent's frontmatter has its own SubagentStop entry.
**Warning signs:** Hook errors for agent_type "Explore" or "Plan" in debug logs.

### Pitfall 6: `format-agent-decision.py` Currently GENERATES XML -- Agents That Rely on It Break
**What goes wrong:** The current hook generates `<agent_result>` XML as a "backup signal" for 7 agents in `AGENT_ARTIFACTS`. Converting it to validator-only means those agents must now generate their own XML. If an agent's template lacks XML output instructions, the orchestrator gets no XML.
**Why it happens:** The v1.0 design used the hook as both generator and validator. v1.1 separates these roles.
**How to avoid:** The locked decision says: "Before switching hook to validate-only mode: verify that all 7 existing AGENT_ARTIFACTS agents already have correct XML output instructions in their templates -- fix any that don't." This is a prerequisite check, not an assumption.
**Warning signs:** Orchestrator receives empty/missing `<agent_result>` from agents that previously worked.

## Code Examples

### Example 1: Complete Rewritten format-agent-decision.py (Validator Mode)

```python
#!/usr/bin/env python3
"""
Agent Decision Validator (v1.1)

SubagentStop hook that validates agent XML output against expected fields.
Receives --output-fields as CLI argument, reads agent transcript for XML,
validates field presence, outputs warnings to stdout.

Always exits 0 (fail-open). Never blocks agent completion.
"""
import argparse
import json
import logging
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

logging.basicConfig(level=logging.INFO, format='%(levelname)s: %(message)s')
log = logging.getLogger(__name__)


def parse_args():
    parser = argparse.ArgumentParser(description='Validate agent XML output')
    parser.add_argument('--output-fields', default='agent,status,reason',
                        help='Comma-separated list of expected XML fields')
    args, _ = parser.parse_known_args()
    return [f.strip() for f in args.output_fields.split(',')]


def find_agent_xml(transcript_path: str) -> str | None:
    """Scan agent transcript JSONL for <agent_result> XML block."""
    path = Path(transcript_path)
    if not path.exists():
        log.warning(f"Transcript not found: {transcript_path}")
        return None

    xml_pattern = re.compile(r'<agent_result>.*?</agent_result>', re.DOTALL)

    try:
        lines = path.read_text().strip().split('\n')
        for line in reversed(lines):
            try:
                entry = json.loads(line)
                # Try multiple content locations (defensive)
                for key_path in [
                    lambda e: e.get('content', ''),
                    lambda e: e.get('message', {}).get('content', ''),
                    lambda e: str(e.get('text', '')),
                ]:
                    content = key_path(entry)
                    if isinstance(content, list):
                        content = ' '.join(
                            item.get('text', '') for item in content
                            if isinstance(item, dict)
                        )
                    if content:
                        match = xml_pattern.search(str(content))
                        if match:
                            return match.group(0)
            except (json.JSONDecodeError, AttributeError, TypeError):
                continue
    except Exception as e:
        log.warning(f"Error reading transcript: {e}")

    return None


def validate_xml(xml_string: str, expected_fields: list[str]) -> list[str]:
    """Validate XML presence of expected fields. Returns list of warnings."""
    warnings = []

    try:
        root = ET.fromstring(xml_string)
    except ET.ParseError as e:
        return [f"XML parse error: {e}"]

    if root.tag != 'agent_result':
        warnings.append(f"Expected <agent_result> root, found <{root.tag}>")
        return warnings

    found_fields = {child.tag for child in root}

    for field in expected_fields:
        if field not in found_fields:
            warnings.append(f"Missing expected field: <{field}>")

    return warnings


def format_warnings_xml(warnings: list[str]) -> str:
    """Format warnings as XML for orchestrator visibility."""
    if not warnings:
        return ""
    lines = ["<validation_warnings>"]
    for w in warnings:
        escaped = w.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        lines.append(f"  <warning>{escaped}</warning>")
    lines.append("</validation_warnings>")
    return "\n".join(lines)


def main():
    expected_fields = parse_args()

    try:
        input_data = json.load(sys.stdin)
    except json.JSONDecodeError:
        sys.exit(0)  # Fail-open: can't parse input, skip validation

    agent_type = input_data.get('agent_type', 'unknown')
    transcript_path = input_data.get('agent_transcript_path', '')

    if not transcript_path:
        log.info(f"No transcript path for {agent_type}, skipping validation")
        sys.exit(0)

    # Find agent's XML output in transcript
    xml_output = find_agent_xml(transcript_path)

    if xml_output is None:
        # Agent didn't output XML -- warn but don't block
        warnings = [f"Agent {agent_type} did not output <agent_result> XML"]
        print(format_warnings_xml(warnings))
        sys.exit(0)

    # Validate field presence
    warnings = validate_xml(xml_output, expected_fields)

    if warnings:
        log.info(f"Validation warnings for {agent_type}: {warnings}")
        print(format_warnings_xml(warnings))

    sys.exit(0)  # Always exit 0


if __name__ == "__main__":
    main()
```

### Example 2: Agent Frontmatter with SubagentStop + --output-fields (New Agent)

```yaml
---
name: judo-backend-developer
description: Expert in Java backend development for JUDO platform.
tools: Read, Write, Edit, Grep, Glob, Bash
model: inherit
permissionMode: default
skills: judo-backend-docs, judo-model-cli-readonly
hooks:
  PostToolUse:
    - matcher: "Write|Edit"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py"
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason"
---
```

### Example 3: Agent Frontmatter with SubagentStop + --output-fields (Existing Agent Upgrade)

```yaml
---
name: judo-model-researcher
description: Research JUDO model layer.
tools: Read, Grep, Glob, Bash, Write
model: sonnet
permissionMode: default
skills:
  - judo-model-docs
  - judo-model-cli-readonly
disallowedTools:
  - Edit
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
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason"
---
```

Note: The `@.claude/rules/xml-rule.md` reference that currently appears in the agent body is REMOVED, and a `## Output Schema` section is added instead.

### Example 4: Per-Agent `--output-fields` Values (Phase 6 -- Core Fields Only)

In Phase 6, ALL agents get the same core fields. Phases 7-8 expand these per-agent.

```yaml
# Phase 6 core fields for all 14 agents:
--output-fields "agent,status,artifacts,reason"

# (Phases 7-8 will expand to per-agent fields like:)
# judo-verifier:              "agent,status,artifacts,reason,gaps"
# judo-model-designer:        "agent,status,task_id,artifacts,files_modified,reason,build,affected_models"
# judo-backend-developer:     "agent,status,task_id,artifacts,files_modified,reason"
# etc.
```

## State of the Art

| Old Approach (v1.0) | Current Approach (v1.1 Phase 6) | When Changed | Impact |
|---------------------|-------------------------------|--------------|--------|
| Hook generates XML for known agents via `AGENT_ARTIFACTS` dict | Hook validates agent-produced XML against `--output-fields` | Phase 6 | Hook becomes generic; no agent-specific logic in hook |
| 7 agents in `AGENT_ARTIFACTS`, others silently skipped | All 14 agents have SubagentStop hook with `--output-fields` | Phase 6 | Universal coverage |
| Agents load `@.claude/rules/xml-rule.md` for output format | Agents have `## Output Schema` section in their own template | Phase 6 | Agents only see their own contract; reduced token usage |
| `xml-rule.md` loaded by both agents and commands | `xml-rule.md` loaded by commands only | Phase 6 | Commands get full protocol reference; agents get focused schema |
| `format-agent-decision.py` has hardcoded agent knowledge | Hook is completely generic -- validates whatever `--output-fields` says | Phase 6 | Adding new agents requires zero hook changes |

## Existing Codebase Inventory

### Agents WITH SubagentStop Hook (7 agents -- already have format-agent-decision.py)

| Agent | Has @xml-rule.md? | Has XML Output Instructions? | Needs ## Output Schema? |
|-------|-------------------|------------------------------|------------------------|
| judo-model-researcher | YES | YES (lines 117-140) | YES (replace XML section + remove @ref) |
| judo-backend-researcher | YES | YES (similar pattern) | YES |
| judo-frontend-researcher | YES | YES (similar pattern) | YES |
| judo-research-summarizer | YES | YES (lines 117-141) | YES |
| judo-proposal-writer | YES | YES (lines 203-227) | YES |
| judo-verifier | YES | YES (lines 122-145) | YES |
| judo-change-backpropagator | YES | YES (lines 125-148) | YES |

### Agents WITHOUT SubagentStop Hook (7 agents -- need hook added)

| Agent | Has @xml-rule.md? | Has XML Output Instructions? | Has Any Hooks? |
|-------|-------------------|------------------------------|----------------|
| judo-model-designer | NO | NO | PreToolUse guard only |
| judo-backend-developer | NO | NO | PostToolUse track_files only |
| judo-frontend-developer | NO | NO | PostToolUse track_files only |
| judo-git-manager | NO | NO (plain text output) | PreToolUse guard only |
| judo-integration-testing | NO | NO | PostToolUse track_files only |
| judo-e2e-testing | NO | NO | PostToolUse track_files only |
| judo-deployment | NO | NO | No hooks at all |

### Commands That Reference @xml-rule.md

| Command | Should Keep Reference? |
|---------|----------------------|
| apply.md.hbs | YES -- commands are the audience for xml-rule.md |
| research.md.hbs | Check -- may not reference it currently |
| proposal.md.hbs | Check -- may not reference it currently |

## Discretion Recommendations

### 1. `<validation_warnings>` XML Format

**Recommended format:**
```xml
<validation_warnings>
  <warning>Missing expected field: &lt;artifacts&gt;</warning>
  <warning>Missing expected field: &lt;reason&gt;</warning>
</validation_warnings>
```

**Rationale:** Simple list of `<warning>` elements inside a container. Each warning is a human-readable string with XML-escaped content. The orchestrator can check for `<validation_warnings>` presence programmatically (same pattern as checking for `<gaps>`). If absent, validation passed.

### 2. XML Discovery from SubagentStop Input

**Recommended approach:** Read `agent_transcript_path` from stdin JSON, scan JSONL for `<agent_result>` XML using regex pattern matching on message content.

**Fallback:** If transcript is unreadable or XML not found, output a single warning and exit 0. The orchestrator will still receive whatever the agent produced in its direct output -- the hook's validation is supplementary, not gatekeeping.

**Alternative considered:** Print raw stdout passthrough (the orchestrator sees agent output regardless of hook). This makes the hook purely advisory -- it validates and warns but doesn't need to "find" the XML at all, since the orchestrator already has it in the Task tool response. However, transcript scanning gives the hook access to the actual output for validation purposes.

### 3. Whether to Rename `format-agent-decision.py`

**Recommended: Do NOT rename.** Reasons:
- The file is referenced in 7+ agent frontmatters already. Renaming requires updating all of them plus `fullstack-project.yaml`.
- The name is still accurate -- it handles "agent decisions" (their completion signals).
- Renaming adds risk (broken references) with minimal benefit.
- A comment at the top of the file clarifying "v1.1: validator-only mode" is sufficient.

### 4. Ordering Within `## Output Schema` Sections

**Recommended ordering:**
1. Brief intro sentence ("When you complete your task, output...")
2. Complete XML example with all fields for this agent
3. Table of field descriptions (Field | Description)
4. Status code reference (complete/blocked/error)
5. Error example (shorter, showing error status)

Group the XML example FIRST because agents pattern-match from examples more reliably than from field tables.

## Open Questions

1. **Transcript JSONL Schema**
   - What we know: `agent_transcript_path` points to a JSONL file in `~/.claude/projects/.../subagents/`
   - What's unclear: Exact structure of each JSONL entry -- is agent output in `.content`, `.message.content`, or another field? Does it differ for assistant vs tool messages?
   - Recommendation: Implement defensive parsing that tries multiple paths. Test with actual Claude Code runtime to verify. If transcript reading proves unreliable, fall back to "warn if no XML found" without attempting validation.

2. **Does the Orchestrator Already See Agent XML Without the Hook?**
   - What we know: The Task tool returns the subagent's response. The SubagentStop hook's stdout is appended to the orchestrator's context.
   - What's unclear: If the agent outputs `<agent_result>` XML as its response text, does the orchestrator (apply.md.hbs) receive it directly from the Task tool response, or only via the hook's stdout?
   - Recommendation: Test both paths. The v1.0 codebase has the hook printing XML to stdout, which the orchestrator sees. In v1.1, agents produce XML directly in their response -- verify the orchestrator sees it in the Task tool result even without hook intervention. This affects whether the hook needs to "pass through" the XML.

3. **`artifacts` Field With No Expected Value**
   - What we know: For 7 agents without XML output today, `--output-fields` will include "artifacts" but the agents don't yet document what artifacts they produce.
   - What's unclear: Should Phase 6 add artifact documentation to all 14 agents, or leave artifact values as "whatever the agent reports"?
   - Recommendation: Phase 6 adds `## Output Schema` with core fields including `artifacts`. The example XML shows typical artifacts for each agent (e.g., "verification.md" for verifier). This is documentation, not enforcement -- the hook only checks presence of `<artifacts>`, not its content.

## Sources

### Primary (HIGH confidence)
- [Claude Code Hooks Reference](https://code.claude.com/docs/en/hooks) -- SubagentStop input schema (agent_type, agent_transcript_path), exit code semantics, command field format, matcher patterns
- Direct examination of 14 agent templates in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/` -- verified current hook configurations, @xml-rule.md references, XML output instructions
- Direct examination of `format-agent-decision.py.hbs` (174 lines) -- verified current XML generation logic, AGENT_ARTIFACTS dict, SubagentStop handling
- Direct examination of `xml-rule.md.hbs` (116 lines) -- verified current content scope (agent_result format, elements, status codes, examples)
- Direct examination of `fullstack-project.yaml` (1273 lines) -- verified template registration patterns, conditionExpression usage
- CONTEXT.md locked decisions -- all implementation decisions verified and incorporated

### Secondary (MEDIUM confidence)
- `openspec/changes/xml-schema-additions/design.md` -- per-agent field definitions used for `--output-fields` reference (Phases 7-8 expansion values)
- `openspec/changes/xml-schema-additions/judo-model-designer-design.md` -- model-designer gap analysis
- `openspec/changes/xml-schema-additions/judo-verifier-design.md` -- verifier gap analysis
- `.planning/research/ARCHITECTURE.md` -- v1.1 architecture patterns and build order

### Tertiary (LOW confidence)
- Claude Code JSONL transcript format -- exact entry structure inferred from docs but not directly verified against runtime output; flagged as open question

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- all components are Python stdlib or existing project patterns
- Architecture: HIGH -- verified against live codebase, all file paths confirmed, hook API verified against official docs
- Pitfalls: HIGH -- pitfalls derived from actual codebase examination and documented Claude Code behavior
- Transcript reading: MEDIUM -- approach is sound but JSONL format needs runtime verification

**Research date:** 2026-02-13
**Valid until:** 2026-03-13 (stable -- Claude Code hook API is mature, codebase patterns well-established)
