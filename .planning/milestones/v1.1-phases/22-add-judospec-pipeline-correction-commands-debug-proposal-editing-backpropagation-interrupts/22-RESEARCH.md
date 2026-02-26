# Phase 22: Pipeline Correction Commands - Research

**Researched:** 2026-02-24
**Domain:** JUDOSPEC pipeline correction (discuss command, backpropagation-on-resume, template scaffolding)
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**New command: judospec:discuss**
- Separate purpose-built command (not a flag on proposal)
- Auto-detects active change from registry (3-step resolution: argument > registry get-active > prompt user)
- Uses AskUserQuestion to interactively gather decisions with suggestions
- Proposal writer agent MUST never assume -- always find questions to ask the user, mark unspecified parts as gaps
- **Pre-proposal mode:** discuss calls the judospec-proposal subagent but tells it to ONLY scaffold and fill design.md. design.md stores Q&A pairs (decision + alternatives considered) that define how to create the proposal
- **Post-proposal mode:** discuss fills inline gap markers in existing proposal/design files, then auto-regenerates tasks.md via the proposal writer subagent

**Proposal template scaffolding**
- ALL pipeline output files (proposal.md, design.md, tasks.md) must be added to template_manager MANIFEST with scaffold templates
- Use existing `<!-- FILL: section-name -->` comment pattern where agents are instructed what to write and where
- Proposal writer calls template_manager and has the rule that describes how to write into these templates
- design.md contains structured Q&A pairs: decision + alternatives considered (not just raw decisions, not full verbose Q&A)

**Proposal writer "never assume" behavior**
- Enforced via the proposal writer's Output Schema / agent instructions (not a guard hook)
- When a decision has no backing from design.md or research.md, the proposal MUST mark it as an inline gap marker rather than assuming
- Gap markers are inline in the document text (e.g., `<!-- GAP: description of what needs clarification -->`)
- No separate gaps summary section -- inline only
- Gaps serve as input for post-proposal judospec:discuss

**Apply fix-on-resume (backpropagation interrupts)**
- Commands don't read files -- subagents read files
- `--resume` flag does NOT exist -- apply reads registry state and automatically detects whether to start fresh or resume
- When apply detects `in_progress` state from registry, it asks the user: "Continue normally or describe an issue?"
- If user describes an issue -> apply dispatches the **backpropagator agent** to:
  - Insert fix tasks inline in tasks.md
  - Rewrite remaining (not-yet-executed) pending tasks that are affected by the fix
  - Full correction power: insert + rewrite (not insert-only)
- Only the backpropagator agent can update tasks.md -- no command directly modifies tasks
- Apply then continues execution from the fix point

**No judospec:debug command**
- Originally scoped but determined unnecessary during discussion
- Apply handles in_progress fixes via backpropagation-on-resume
- Discuss handles proposal gaps and design revision
- For completed changes with bugs: user creates a new change (standard research -> proposal -> apply flow)

### Claude's Discretion
- Template file content structure for proposal.md and tasks.md scaffolds
- Exact inline gap marker syntax (as long as it's HTML comment-based and invisible in rendered markdown)
- How discuss determines which questions to ask (analysis of research + proposal content)
- Backpropagator's algorithm for deciding which remaining tasks need rewriting vs. staying as-is

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

## Summary

This phase adds three interrelated capabilities to the JUDOSPEC pipeline: (1) a new `judospec:discuss` command for interactive design Q&A before and after proposal creation, (2) enhanced apply command with backpropagation-on-resume for mid-execution correction, and (3) template scaffolding for all proposal output files (proposal.md, design.md, tasks.md) via the existing template_manager.py infrastructure.

The design is intentionally command-light: no separate debug command exists. The `discuss` command handles pre-proposal design gaps and post-proposal clarification, while the `apply` command's existing resume detection (from Phase 21) handles mid-execution issues by routing to the backpropagator agent. This means Phase 22 extends existing patterns rather than creating new paradigms.

The template scaffolding work extends Phase 20's template_manager.py (LIFE-01/LIFE-02 already established the `<!-- FILL: section-name -->` marker protocol and MANIFEST-driven file lifecycle). Phase 22 adds proposal.md, design.md, and tasks.md scaffold templates to that infrastructure, and updates the proposal writer to call template_manager.py before writing.

**Primary recommendation:** Implement in three waves: (1) template scaffolding for proposal output files + gap marker protocol, (2) discuss command with pre/post-proposal modes, (3) apply backpropagation-on-resume enhancement.

## Standard Stack

### Core

| Library/Component | Location | Purpose | Why Standard |
|-------------------|----------|---------|--------------|
| `template_manager.py` | `.claude/scripts/` | Scaffold proposal.md, design.md, tasks.md | Already owns all file lifecycle operations (LIFE-01); adding manifest entries is the established pattern |
| `judospec_registry.py` | `.claude/scripts/` | Change ID resolution, phase tracking | Standard 3-step resolution per arg-resolution.md; discuss uses same pattern |
| `inject_change_context.py` | `.claude/hooks/judospec/context/` | Auto-inject @-references for subagent prompts | Must add design.md to CONTEXT_FILES list for proposal writer and discuss |
| `parse_tasks.py` | `.claude/scripts/` | Task state detection for apply resume | Already parses tasks.md YAML; apply uses it for resume detection |

### Supporting

| Component | Location | Purpose | When to Use |
|-----------|----------|---------|-------------|
| `arg-resolution.md` | `.claude/rules/` | Shared 3-step change ID resolution | discuss command follows same protocol |
| `templating-rule.md` | `.claude/rules/` | `<!-- FILL -->` marker protocol | Proposal writer references this for scaffold interaction |
| `task-protocol.md` | `.claude/rules/` | TaskCreate/TaskUpdate patterns | discuss command needs task protocol |
| `xml-rule.md` | `.claude/rules/` | Agent dispatch protocol | discuss dispatches proposal writer subagent |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Inline gap markers `<!-- GAP: ... -->` | Separate `gaps.md` file | CONTEXT.md locks inline-only; separate file adds orchestration complexity |
| Reuse proposal writer for discuss | New dedicated discuss agent | Proposal writer already knows proposal/design format; new agent would duplicate knowledge |
| Guard hook for "never assume" | Agent instruction enforcement | CONTEXT.md locks enforcement via instructions, not hooks |

## Architecture Patterns

### Recommended File Structure (new/modified files)

```
.claude/
├── commands/judospec/
│   └── discuss.md.hbs         # NEW: discuss command template
├── templates/
│   ├── proposal-scaffold.md.hbs  # NEW: proposal.md scaffold with FILL markers
│   ├── design-scaffold.md.hbs    # NEW: design.md scaffold with Q&A structure
│   └── tasks-scaffold.md.hbs     # NEW: tasks.md scaffold with YAML template
├── scripts/
│   └── template_manager.py.hbs   # MODIFIED: add proposal/discuss manifest entries
├── hooks/judospec/context/
│   └── inject_change_context.py.hbs  # MODIFIED: add design.md to CONTEXT_FILES
├── agents/
│   └── judo-proposal-writer.md.hbs   # MODIFIED: gap marker protocol, design.md awareness
└── rules/
    └── templating-rule.md.hbs     # MODIFIED: add GAP marker documentation
```

### Pattern 1: Two-Mode Discuss Command

**What:** The discuss command operates in two modes depending on pipeline state.

**Pre-proposal mode (no proposal.md exists):**
1. Resolve change ID (standard 3-step)
2. Call `template_manager.py --command discuss --change-id <id> --create` to scaffold design.md
3. Dispatch proposal writer with a modified prompt: "ONLY fill design.md with Q&A pairs from research context. Do NOT create proposal.md or tasks.md yet."
4. Proposal writer reads research.md, identifies decisions needed, uses AskUserQuestion for each
5. Stores results as structured Q&A pairs in design.md

**Post-proposal mode (proposal.md already exists):**
1. Resolve change ID (standard 3-step)
2. Scan proposal.md and design.md for `<!-- GAP: ... -->` markers
3. If gaps found: dispatch proposal writer with prompt to fill gaps interactively via AskUserQuestion
4. After gap-filling: dispatch proposal writer again to regenerate tasks.md from the updated proposal + design

**Detection logic:** Check `template_manager.py --command discuss --change-id <id>` (validate mode). If proposal.md exists -> post-proposal mode. If only research.md exists -> pre-proposal mode. If neither -> error (run research first).

### Pattern 2: Backpropagation-on-Resume (Apply Enhancement)

**What:** When apply detects partial task state (from Phase 21's resume detection), add a third option beyond "Continue" and "Start fresh": "Describe an issue."

**Current flow (Phase 21):**
```
4a. Detect existing task state (parse_tasks.py --pending-only)
4b. If partial state: AskUserQuestion with 2 options:
    - Continue where you left off
    - Start fresh
```

**Enhanced flow (Phase 22):**
```
4b. If partial state AND registry active_phase == "apply":
    AskUserQuestion with 3 options:
    - Continue where you left off
    - Start fresh
    - Describe an issue (backpropagation)

4e. Issue description path (NEW):
    1. AskUserQuestion: "Describe the issue you encountered"
    2. Dispatch judo-change-backpropagator with issue context:
       - Include issue description
       - Include current task state (completed/failed/pending)
       - Backpropagator has FULL correction power: insert fix tasks + rewrite pending tasks
    3. Parse backpropagator result: new/rewritten tasks
    4. Continue to step 4c (fresh apply with updated tasks.md)
```

### Pattern 3: Template Scaffolding for Proposal Outputs

**What:** Add proposal.md, design.md, and tasks.md to template_manager.py's MANIFEST.

**MANIFEST entry pattern (from existing research entries):**
```python
"proposal": {
    "prerequisites": [
        {
            "path": "judospec/changes/{change_id}/research.md",
            "type": "file",
            ...
        },
    ],
    "outputs": [
        {
            "template": "proposal-scaffold.md",
            "output": "{destination}/proposal.md",
            "artifact": "proposal",
            "domain": None,
        },
        {
            "template": "design-scaffold.md",
            "output": "{destination}/design.md",
            "artifact": "design",
            "domain": None,
        },
        {
            "template": "tasks-scaffold.md",
            "output": "{destination}/tasks.md",
            "artifact": "task plan",
            "domain": None,
        },
    ],
},
```

**Proposal writer flow change:**
Before: Writer creates proposal.md and tasks.md from scratch.
After: Proposal command calls `template_manager.py --command proposal --change-id <id> --create` to scaffold files, then dispatches writer to fill `<!-- FILL -->` markers.

### Pattern 4: Gap Marker Protocol

**What:** HTML-comment-based inline markers that signal unresolved decisions.

**Syntax (Claude's Discretion -- recommendation):**
```markdown
<!-- GAP: What database indexing strategy should be used for the Customer entity's search fields? -->
```

**Rules:**
- Gap markers are inline in document text, not in a separate section
- Markers use HTML comment format (invisible in rendered markdown, no HBS collision)
- Each gap describes what needs clarification, not just a label
- The discuss command's post-proposal mode scans for these markers
- Proposal writer MUST emit gap markers when a decision has no backing from design.md or research.md

**Difference from FILL markers:**
- `<!-- FILL: section-name -->` = structural placeholder in scaffold templates (agent replaces with content)
- `<!-- GAP: question -->` = semantic marker placed by proposal writer (discuss command fills via Q&A)

### Anti-Patterns to Avoid

- **Anti-pattern: Commands reading files directly.** Per CONTEXT.md: "Commands don't read files -- subagents read files." The discuss command MUST delegate file reading to the proposal writer subagent, not read proposal.md directly.
- **Anti-pattern: Direct task file modification from commands.** Per CONTEXT.md: "Only the backpropagator agent can update tasks.md -- no command directly modifies tasks." Apply and discuss must dispatch agents to write task files.
- **Anti-pattern: Guard hook for "never assume" enforcement.** CONTEXT.md explicitly says this is enforced via agent instructions, not hooks. Do not create a new guard hook for gap detection.
- **Anti-pattern: Separate gaps.md file.** CONTEXT.md locks inline-only gap markers. Do not create a separate file for tracking gaps.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Change ID resolution | Custom resolution logic in discuss | `arg-resolution.md` standard 3-step protocol | All 4 existing commands use this; discuss should too |
| File existence checks | Manual `test -d` checks in discuss | `template_manager.py --command discuss` validate mode | MANIFEST-driven validation is the Phase 20 pattern |
| Template scaffolding | Inline file creation in discuss/proposal commands | `template_manager.py --create` scaffold mode | Single source of truth for file lifecycle |
| Context injection | Manual @-references in discuss command | `inject_change_context.py` hook on Task | Hook handles discovery and deduplication automatically |
| Task state detection | Custom file parsing in apply | `parse_tasks.py --pending-only` | Already handles completed/failed/pending separation |

**Key insight:** Phase 22's value is connecting existing infrastructure in new ways, not building new infrastructure. The template_manager, registry, context injection, and parse_tasks systems already exist. The new discuss command is essentially an orchestrator that wires these together for a Q&A workflow.

## Common Pitfalls

### Pitfall 1: Discuss Command Scope Creep
**What goes wrong:** discuss becomes a general-purpose proposal editor instead of a focused Q&A command.
**Why it happens:** The two modes (pre-proposal and post-proposal) can tempt implementers to add "edit proposal.md directly" functionality.
**How to avoid:** discuss ONLY writes to design.md directly (pre-proposal) or fills GAP markers (post-proposal). Full proposal regeneration always goes through the proposal writer subagent.
**Warning signs:** If discuss has Write tool in its allowed-tools for paths other than design.md, scope has crept.

### Pitfall 2: Forgetting to Update CONTEXT_FILES
**What goes wrong:** design.md is created by discuss but never injected into subsequent agent prompts.
**Why it happens:** inject_change_context.py has a hardcoded CONTEXT_FILES list. New files must be added manually.
**How to avoid:** Add "design.md" to the CONTEXT_FILES list in inject_change_context.py, positioned after research files and before proposal.md (reflects the pipeline order: research -> design -> proposal -> tasks).
**Warning signs:** Proposal writer subagent dispatched by discuss doesn't receive design.md context.

### Pitfall 3: Backpropagation-on-Resume Overwrites Fresh Tasks
**What goes wrong:** When user describes an issue and backpropagator rewrites pending tasks, the rewritten tasks.md may lose completed task state.
**Why it happens:** Backpropagator currently does append-only to tasks.md (adds fix tasks). Phase 22 gives it insert + rewrite power, which is more destructive.
**How to avoid:** Backpropagator MUST preserve all completed task entries (status: completed) verbatim. Only pending/in_progress tasks are eligible for rewrite. The dispatch prompt should explicitly say "preserve all completed task entries."
**Warning signs:** After backpropagation-on-resume, completed_count from parse_tasks.py is lower than before.

### Pitfall 4: Template MANIFEST Overlap with Existing Proposal Command
**What goes wrong:** The proposal command already spawns the writer, and now both proposal and discuss create proposal output files via template_manager.
**Why it happens:** Both commands need scaffolding, but the MANIFEST must serve both without conflict.
**How to avoid:** Use a single MANIFEST entry for "proposal" command outputs (proposal.md, design.md, tasks.md) and add a separate "discuss" MANIFEST entry that only scaffolds design.md. The proposal command calls template_manager to scaffold all three; discuss only scaffolds design.md.
**Warning signs:** Running discuss after proposal overwrites the already-filled proposal.md with an empty scaffold.

### Pitfall 5: Two GAP Marker Syntaxes Collide
**What goes wrong:** FILL markers and GAP markers get confused by agents or grep patterns.
**Why it happens:** Both use HTML comment syntax. An agent might replace GAP markers thinking they're FILL markers.
**How to avoid:** FILL markers use `<!-- FILL: label -->` (colon separator), GAP markers use `<!-- GAP: question -->` (colon separator but different prefix). Document both in templating-rule.md with explicit distinction. The proposal writer's instructions must clarify: "Replace FILL markers with content. Emit GAP markers for unresolved decisions."
**Warning signs:** grep for "FILL:" finds GAP markers or vice versa.

### Pitfall 6: Proposal Writer Guard Blocks design.md Writes
**What goes wrong:** proposal_writer_guard.py only allows writes to proposal.md, tasks.md, spec.md. Writing design.md fails.
**Why it happens:** Guard's ALLOWED_SUFFIXES doesn't include design.md.
**How to avoid:** Add "design.md" to the proposal_writer_guard.py ALLOWED_SUFFIXES list.
**Warning signs:** Proposal writer dispatched by discuss fails with "Write blocked" when trying to fill design.md.

## Code Examples

### Example 1: Template MANIFEST Entry for Discuss

```python
# In template_manager.py MANIFEST
"discuss": {
    "prerequisites": [
        {
            "path": "judospec/changes/{change_id}/research.md",
            "type": "file",
            "artifact": "research",
            "producer": "/judospec:research",
            "error_message": "No research found for change '{change_id}'. Run `/judospec:research` first.",
        },
    ],
    "outputs": [
        {
            "template": "design-scaffold.md",
            "output": "{destination}/design.md",
            "artifact": "design",
            "domain": None,
        },
    ],
},
```

### Example 2: design.md Scaffold Template

```markdown
# Design: {topic}

**Date:** {timestamp}
**Change:** {change_id}

## Decisions

<!-- FILL: decisions -->

## Decision Template

Each decision should follow this format:

### Decision: [Topic]

**Question:** [What needs to be decided?]
**Decision:** [What was decided]
**Alternatives considered:**
- [Alternative 1]: [Why not chosen]
- [Alternative 2]: [Why not chosen]
**Rationale:** [Why this decision was made]
```

### Example 3: GAP Marker in proposal.md

```markdown
## Model Requirements

```yaml
entities:
  - name: Customer
    attributes:
      - name: displayName
        type: String
      - name: tier
        type: <!-- GAP: What enum type should customer tier use? Options: basic/premium/enterprise vs bronze/silver/gold -->
```

## Acceptance Criteria

| # | Criterion | Domain | Verification Method |
|---|-----------|--------|---------------------|
| 1 | Customer entity has displayName attribute | model | CLI query |
| 2 | <!-- GAP: Should there be a default tier value? If so, what? --> | model | CLI query |
```

### Example 4: Apply Step 4b Enhanced (Backpropagation-on-Resume)

```markdown
#### 4b. Auto-detection prompt (partial state)

Display a summary and ask the user how to proceed:

Use **AskUserQuestion**:
{
  "questions": [{
    "question": "How would you like to proceed?",
    "header": "Task state",
    "options": [
      {
        "label": "Continue where you left off",
        "description": "Skip completed tasks, execute only pending tasks"
      },
      {
        "label": "Start fresh",
        "description": "Re-execute all tasks from scratch"
      },
      {
        "label": "Describe an issue",
        "description": "Report a problem -- backpropagator will insert fix tasks and rewrite affected pending tasks"
      }
    ],
    "multiSelect": false
  }]
}
```

### Example 5: Discuss Command Frontmatter

```yaml
---
description: Interactive design Q&A for a JUDOSPEC change
argument-hint: "[change-id]"
disable-model-invocation: true
user-invocable: true
allowed-tools:
  - Task(judo-proposal-writer)
  - Bash
  - AskUserQuestion
  - TaskCreate
  - TaskUpdate
  - TaskList
hooks:
  PreToolUse:
    - matcher: "Task"
      hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/context/inject_change_context.py"
  Stop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/register_change.py"
---
```

### Example 6: inject_change_context.py Updated CONTEXT_FILES

```python
CONTEXT_FILES = [
    "description.md",
    "research.md",
    "research/model.md",
    "research/backend.md",
    "research/frontend.md",
    "design.md",       # NEW: Q&A pairs from discuss command
    "proposal.md",
    "tasks.md",
    "verification.md",
    "spec.md",
]
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Proposal writer creates files from scratch | template_manager scaffolds, writer fills FILL markers | Phase 20 (research templates) | Phase 22 extends this to proposal outputs |
| No design document in pipeline | design.md optional (openspec pattern) | Pre-Phase 22 (openspec heritage) | Phase 22 makes design.md a first-class citizen |
| Resume only offers continue/start-fresh | Resume adds "describe issue" with backpropagation | Phase 21 -> Phase 22 | Enables mid-execution correction without starting over |
| Backpropagator only appends fix tasks | Backpropagator can insert + rewrite pending tasks | Phase 22 | Full correction power for mid-flight issues |

## Open Questions

1. **Proposal command scaffolding integration timing**
   - What we know: proposal command currently validates prerequisites (research.md) then dispatches writer directly. Phase 22 inserts a scaffold step between validation and dispatch.
   - What's unclear: Should the proposal command ALWAYS scaffold, or only when files don't exist? If files exist from a previous run, scaffolding would overwrite them.
   - Recommendation: Scaffold only when files don't exist (check file existence before calling --create). If files already exist, skip scaffolding and dispatch writer to fill/update them. This matches the research command's probe-then-scaffold pattern.

2. **Backpropagator rewrite scope for resume**
   - What we know: CONTEXT.md says "Full correction power: insert + rewrite (not insert-only)." Current backpropagator only does append-only.
   - What's unclear: Does "rewrite remaining pending tasks" mean the backpropagator reads the full tasks.md and rewrites it entirely (preserving completed entries), or does it just modify specific pending entries?
   - Recommendation: Backpropagator writes the COMPLETE tasks.md file (read-then-rewrite pattern, same as its existing proposal.md append-only protocol). The dispatch prompt must specify: "Preserve all completed task entries verbatim. Insert fix tasks and rewrite any pending tasks affected by the issue."

3. **Discuss command's relationship to proposal command**
   - What we know: Both commands dispatch judo-proposal-writer. Discuss has two modes (pre/post-proposal).
   - What's unclear: In post-proposal mode, discuss fills gaps then regenerates tasks.md. Is this a full proposal rewrite or just a tasks.md regeneration?
   - Recommendation: Post-proposal discuss fills gaps in proposal.md/design.md, then dispatches the proposal writer a SECOND time with prompt: "Regenerate tasks.md based on the updated proposal.md and design.md. Do NOT modify proposal.md." This keeps proposal.md as the frozen design document (only gap fills change it).

4. **NEXT_STEP_MAP for discuss phase**
   - What we know: judospec_registry.py's NEXT_STEP_MAP has entries for idle, research, proposal, apply, verify, mini-apply phases.
   - What's unclear: Does discuss need its own phase in the registry, or does it operate within the existing proposal phase?
   - Recommendation: Discuss registers as `discuss` phase in registry (separate from proposal). This enables the status dashboard to show "discuss in progress..." and next-step routing. Add NEXT_STEP_MAP entries for `("discuss", "active")` and `("discuss", "completed")`.

## Sources

### Primary (HIGH confidence)
- Codebase analysis of all existing JUDOSPEC templates, scripts, hooks, and commands
- Phase 22 CONTEXT.md (user decisions from /gsd:discuss-phase)
- Phase 20 research and implementation (template_manager.py, templating-rule.md)
- Phase 21 research and implementation (apply resume, parse_tasks.py)

### Secondary (MEDIUM confidence)
- Claude Code SubagentTool/Task tool behavior: AskUserQuestion works within subagent context (verified in Phase 11 and Phase 21 implementations)
- Hook updatedInput pattern for inject_change_context.py (verified in codebase)

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH - all components already exist in the codebase; this phase wires them together
- Architecture: HIGH - two-mode discuss follows the existing command pattern exactly; backpropagation-on-resume extends existing Step 4b
- Pitfalls: HIGH - identified from direct codebase analysis of guard files, CONTEXT_FILES lists, and MANIFEST structure

**Research date:** 2026-02-24
**Valid until:** 2026-03-24 (stable -- internal architecture, no external dependencies)
