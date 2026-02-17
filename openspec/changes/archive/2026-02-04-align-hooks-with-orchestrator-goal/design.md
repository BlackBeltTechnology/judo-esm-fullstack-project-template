## Context

The JUDOSPEC architecture has a fundamental goal: **Infinite Orchestrator Loop** (documented in `judospec/README.md`). Orchestrators should stay lean (<15% context budget) while subagents do heavy lifting with fresh 200k context each.

Currently, this goal is undermined by:

1. **Hook output misdirection**: `format-agent-decision.py` outputs XML to stderr instead of stdout, making it invisible to orchestrators who capture stdout
2. **Logger pattern mismatch**: `agent-logger.py` uses `chat_*.jsonl` glob but Claude Code creates files matching `*.jsonl` (without `chat_` prefix in some cases)
3. **Orchestrator reading files**: The `/judospec:research` command reads artifact files directly instead of passing `@file.md` references to subagents
4. **Missing aggregation agent**: The orchestrator does file aggregation itself (reading and synthesizing research files) instead of delegating to a specialized agent

### Current Research Command Flow (Problematic)

```
Research Command (Orchestrator)
     │
     ├─ [Spawns in parallel] ─┬─ model-researcher ─────→ writes research/model.md
     │                        ├─ backend-researcher ──→ writes research/backend.md
     │                        └─ frontend-researcher ─→ writes research/frontend.md
     │
     └─ [Reads files directly] ─→ Creates aggregated research.md   ← VIOLATES GOAL
```

The orchestrator currently reads all research files to create the aggregate, consuming context.

## Goals / Non-Goals

**Goals:**

- Orchestrators MUST NOT read artifact files (use `@` references only)
- Orchestrators MUST NOT write artifact files (delegate to subagents)
- Hook XML output goes to stdout (parseable by orchestrator)
- Logger correctly identifies session files
- Subagent prompts include ONLY relevant file references (not all artifacts)
- Introduce `research-summarizer` agent to handle aggregation
- Research command becomes a pure orchestrator (no Read/Write tools)

**Non-Goals:**

- Changing the XML protocol itself (format is correct)
- Modifying agent domain expertise (model/backend/frontend scope unchanged)
- Adding new workflow phases
- Changing state.md structure

## Decisions

### Decision 1: Fix `format-agent-decision.py` Output Stream

**Change:** Line 135: `file=sys.stderr` → `file=sys.stdout`

**Rationale:** Orchestrators capture stdout from subagent execution. stderr is for errors/warnings that bypass capture. The XML result IS the primary output that orchestrators need to parse.

**Alternatives considered:**
- Parse stderr separately → Complex, non-standard, requires special handling
- Output to both streams → Redundant, pollutes error stream

### Decision 2: Fix `agent-logger.py` Session File Pattern

**Change:** Line 88: `"chat_*.jsonl"` → `"*.jsonl"`

**Rationale:** Claude Code's session file naming has evolved. The current pattern misses some session files, causing the logger to create new files instead of appending. Using `*.jsonl` is more permissive and future-proof.

**Alternatives considered:**
- Multiple patterns (`chat_*.jsonl` + `*.jsonl`) → Unnecessary complexity
- Exact filename from env var → CLAUDE_SESSION_ID is UUID only, not filename

### Decision 3: Block Read and Write from Research Command

**Change:** Research command becomes a pure orchestrator with no file access tools.

**Implementation:** Update research.md.hbs frontmatter:
```yaml
disallowedTools:
  - Read
  - Write
  - Edit
```

**Rationale:** The Infinite Orchestrator Loop explicitly states "Orchestrators MUST NOT use Read/Edit tools (except for state.md)". By blocking these tools, we force the command to work through delegation only.

**Note:** State management via Bash (reading/writing state.md) is still allowed as an exception per the architecture doc.

**Alternatives considered:**
- Leave tools available with "guidelines" → Too easy to violate accidentally
- Block only specific paths → Complex, doesn't enforce the pattern

### Decision 4: Pass File References via `@` Syntax

**Change:** When spawning subagents, the orchestrator includes `@path/to/file.md` in the prompt instead of reading file content.

**Example subagent prompt (before):**
```
Research topic: customer orders
Here is the existing research:
[reads and pastes 5000 chars of content]
```

**Example subagent prompt (after):**
```
Research topic: customer orders
Reference existing context: @research/model.md
```

**Rationale:** The `@` syntax triggers Claude Code to inject file content into the subagent's context, not the orchestrator's. This keeps orchestrator context minimal.

**Implementation:** Update Step 7 and Step 9 in research.md.hbs to use `@` syntax.

### Decision 5: Introduce `research-summarizer` Agent

**New agent:** `judo-research-summarizer.md.hbs`

**Purpose:** Aggregates domain research files into a unified `research.md` (previously done by orchestrator).

**Tools:** `Read`, `Write`, `Glob` (needs to read the domain files to synthesize)

**Disallowed:** `Edit`, `Task` (should not spawn subagents or modify existing files)

**Input (via prompt):**
```
Topic: <topic>
Destination: <path>/research.md

Research files to synthesize:
@<path>/research/model.md
@<path>/research/backend.md
@<path>/research/frontend.md

Create a unified research.md following the standard format.
```

**Output:** Standard `<agent_result>` XML with `artifacts: [research.md]`

**Rationale:** Separates aggregation responsibility from orchestration. The summarizer has its own 200k context to read and process all research files without loading them into the orchestrator.

**Alternatives considered:**
- Keep aggregation in orchestrator → Violates Infinite Orchestrator Loop goal
- Have each researcher append to shared file → Race conditions, merge conflicts

### Decision 6: Selective File Reference Passing

**Principle:** Each subagent receives ONLY the file references relevant to its task.

**Examples:**

| Subagent | Receives | Does NOT Receive |
|----------|----------|------------------|
| model-researcher | topic, output path | other research files |
| backend-researcher | topic, output path, `@research/model.md` (for entity context) | frontend research |
| frontend-researcher | topic, output path, `@research/model.md` (for entity context) | backend research |
| research-summarizer | `@research/model.md`, `@research/backend.md`, `@research/frontend.md` | raw topic details |

**Rationale:** Reduces noise in subagent prompts. Each agent focuses on its domain without irrelevant information.

### Decision 7: Update Task List Structure

**Change:** Simplify task list for research command, emphasizing delegation.

**New structure (8 tasks instead of 10):**

1. Parse command arguments
2. Determine output destination
3. Check for existing research (prompt strategy)
4. Run setup script
5. Detect project content
6. Spawn domain researchers (with `@` references)
7. Spawn research-summarizer (with domain file `@` references)
8. Display completion summary

**Removed tasks:**
- "Wait and handle researcher results" → merged into spawning (Task tool handles)
- "Update judospec state" → delegated to summarizer or done via Bash

**Rationale:** Fewer explicit orchestrator tasks = less context usage. The Task tool already handles waiting for completion.

## Risks / Trade-offs

### Risk: `*.jsonl` Pattern Too Broad
**Risk:** May match unrelated files in sessions directory
**Mitigation:** The sessions directory is Claude Code managed; non-session files are unlikely. We also sort by mtime and take most recent.

### Risk: Orchestrator Can't Validate Artifacts
**Risk:** Without reading files, orchestrator can't verify subagent output quality
**Mitigation:** Trust the `<agent_result>` status. If status=complete, artifacts are assumed valid. For verification, spawn a separate verification agent.

### Risk: Increased Subagent Spawning
**Risk:** Adding research-summarizer means one more Task tool call
**Mitigation:** This is intentional. The extra agent spawn (~5-10 seconds) is negligible compared to context savings. One 200k context agent is better than an orchestrator gradually filling up.

### Trade-off: Orchestrator Loses Direct Visibility
**Trade-off:** Orchestrator no longer "sees" file contents, only paths
**Accepted:** This IS the Infinite Orchestrator Loop pattern. Orchestrators route, subagents work.

## New Research Command Flow

```
Research Command (Orchestrator) [Read/Write/Edit BLOCKED]
     │
     ├─ [Spawns parallel] ─┬─ model-researcher ─────────→ writes research/model.md
     │                     ├─ backend-researcher ───────→ writes research/backend.md
     │                     └─ frontend-researcher ──────→ writes research/frontend.md
     │
     │   Orchestrator receives:
     │   <agent_result>
     │     <artifact>research/model.md</artifact>
     │     <artifact>research/backend.md</artifact>
     │     <artifact>research/frontend.md</artifact>
     │   </agent_result>
     │
     └─ [Spawns summarizer] ─ research-summarizer ─────→ writes research.md
            Prompt includes: @research/model.md, @research/backend.md, @research/frontend.md
                            (ONLY the research files, nothing else)
     │
     Orchestrator receives final:
     <agent_result>
       <artifact>research.md</artifact>
     </agent_result>
     │
     └─ Displays summary (no file reading needed)
```

## File Changes Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `hooks/decisions/format-agent-decision.py.hbs` | Fix | `stderr` → `stdout` (line 135) |
| `hooks/logging/agent-logger.py.hbs` | Fix | `chat_*.jsonl` → `*.jsonl` (line 88) |
| `commands/judospec/research.md.hbs` | Refactor | Block Read/Write/Edit, use `@` syntax, add summarizer spawn |
| `agents/judo-research-summarizer.md.hbs` | New | Aggregation agent for research files |
| `rules/xml-rule.md.hbs` | Clarify | Add note that agents MUST output XML themselves |
| `hooks/decisions/format-agent-decision.py.hbs` | Update | Add research-summarizer to AGENT_ARTIFACTS map |
