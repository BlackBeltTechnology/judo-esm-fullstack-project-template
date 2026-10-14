# Phase 19: Extract common judospec orchestrator patterns into shared scripts and rule files - Research

**Researched:** 2026-02-23
**Domain:** Claude Code command template refactoring (`.claude/rules/` pattern extraction)
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Extraction scope -- these 4 patterns are extracted:**
1. Task management protocol (6/7 commands, 40-60 lines each) -- TaskCreate/TaskUpdate/TaskList workflow tracking boilerplate
2. Argument parsing + change ID resolution (5/7 commands, 30-40 lines each) -- parse args, query registry for active change, validate change directory
3. Agent dispatch + XML result parsing (4/7 commands, 20-50 lines each) -- goes into existing `xml-rule.md` as new section
4. File validation checks (4/7 commands, 5-10 lines each) -- prerequisite file existence checks (research.md, tasks.md, summary.md, etc.)

**Keep inline (no extraction):**
- Hook declarations in frontmatter -- explicit per-command, stay as-is
- Registry phase transitions -- 3 short lines, readable inline
- Registry query commands -- self-documenting script calls

**Skip entirely (no extraction):**
- AskUserQuestion patterns
- Wave-loop state management (apply-specific)
- Bash script reference patterns

**Organization model:**
- 3 separate rule files in `.claude/rules/`:
  - `task-protocol.md` -- task management protocol (needed by help without arg parsing)
  - `arg-resolution.md` -- argument parsing + change ID resolution (needed by resume without file validation)
  - `file-validation.md` -- prerequisite file checks (always used WITH arg-resolution but not vice versa)
- Agent dispatch pattern: new section in existing `xml-rule.md` -- no file split, stays unified

**Command simplification:**
- `@` reference only -- commands include `@.claude/rules/<rule>.md`, no summary text
- Rule file style: prescriptive -- step-by-step instructions with bash examples, same detail level as current inline blocks
- Apply command: just swap shared rules -- replace duplicated blocks with @ references, leave wave-loop and unique complexity untouched
- Delegation level: Claude's discretion
- Docwriter update: in scope
- No lint guard -- convention-based
- Track line counts -- before/after per command

### Claude's Discretion
- How much step-level prose to keep in commands vs delegate fully to rule files (balance readability vs DRY)
- Internal organization within each rule file (sections, examples, etc.)
- Whether any additional patterns emerge during implementation that should be extracted

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope
</user_constraints>

## Summary

Phase 19 is a refactoring phase with no new functionality. The goal is to extract 4 duplicated patterns from 7 judospec orchestrator commands (`.claude/commands/judospec/*.md.hbs`) into shared rule files in `.claude/rules/`. Each affected command then replaces its inline copy of the pattern with an `@.claude/rules/<rule>.md` reference.

The current codebase has 2,610 total lines across 7 commands. The 4 extractable patterns account for an estimated 600-800 lines of duplication (summed across all occurrences). After extraction, each command will be noticeably shorter and new commands authored via the docwriter skill will automatically reference the shared rules rather than duplicating the patterns.

**Primary recommendation:** Create 3 new `.claude/rules/` files + 1 new section in existing `xml-rule.md.hbs`. Update all 7 commands. Update docwriter `command-template.md`. Register new rule files in `fullstack-project.yaml`. Track before/after line counts per command.

## Current State Analysis

### Command Line Counts (Before)

| Command | Lines | Has Task Protocol | Has Arg Resolution | Has File Validation | Has Agent Dispatch |
|---------|-------|-------------------|--------------------|--------------------|-------------------|
| apply.md.hbs | 818 | Yes (97 lines) | Yes (43 lines) | Yes (tasks.md, 8 lines) | Yes (extensive, inline in wave loop) |
| research.md.hbs | 452 | Yes (87 lines) | Yes (38 lines) | No (creates files, does not validate) | Yes (Step 7-8, ~40 lines) |
| proposal.md.hbs | 236 | Yes (75 lines) | Yes (28 lines) | Yes (research.md, 8 lines) | Yes (Step 4, ~25 lines) |
| archive.md.hbs | 207 | No (no TaskCreate/Update/List) | Yes (24 lines) | Yes (summary, change dir, 15 lines) | Yes (Step 6, ~20 lines) |
| resume.md.hbs | 498 | Yes (62 lines) | Partial (unique menu flow) | No | No (no agent dispatch) |
| help.md.hbs | 325 | Yes (32 lines) | No (reads pipeline state, not change args) | No | No |
| config.md.hbs | 74 | No | No | No | No |
| **TOTAL** | **2,610** | 5 commands | 5 commands | 3 commands | 4 commands |

### Pattern 1: Task Management Protocol

**Present in:** apply, research, proposal, resume, help (5/7 commands)
**Absent from:** archive (no TaskCreate/TaskUpdate/TaskList in allowed-tools), config (simple 2-step)
**Estimated duplicated lines per occurrence:** 32-97 (variable -- the task list itself is command-specific, but the protocol boilerplate is shared)

**Shared boilerplate across all 5 (extractable):**
- The "CRITICAL: You are an ORCHESTRATOR" callout block
- State Management Rules (4 numbered rules: starting, completing, blocked, context refresh)
- Settings-Driven Limits (max_concurrent reference)
- Completion Requirement (DO NOT STOP, TaskList loop, all completed)
- State Management (registry phase transitions -- decided to KEEP INLINE per CONTEXT.md)

**Command-specific (stays inline):**
- The actual TaskCreate calls list (unique per command: apply has 11 tasks, research has 8, proposal has 5, resume has 7, help has 2)
- Command-specific notes (e.g., apply's "Tasks 3-7 conditional on user selecting Yes")

**Extraction strategy:**
The rule file `task-protocol.md` contains the shared protocol boilerplate. Each command keeps its own `TaskCreate calls` list but replaces the surrounding protocol text with `@.claude/rules/task-protocol.md`.

### Pattern 2: Argument Parsing + Change ID Resolution

**Present in:** apply, research, proposal, archive, resume (5/7 commands)
**Absent from:** help (reads pipeline state differently), config (parses subcommands not change IDs)
**Estimated duplicated lines per occurrence:** 24-43

**Shared boilerplate (extractable):**
- The 3-step resolution order: argument provided > registry `get-active` query > AskUserQuestion prompt
- The `python3 .claude/scripts/judospec_registry.py get-active` bash invocation
- Change directory validation: `judospec/changes/<change-id>/` must exist
- Registry phase registration: `update-phase --change-id` (DECIDED TO KEEP INLINE per CONTEXT.md)

**Command-specific (stays inline):**
- Flag parsing details (research has `--global`, `--new-change`, `--change <id>`; apply has `--skip-verify`)
- research's slug generation logic
- resume's unique multi-step menu flow (dashboard > ask > select)
- archive's additional check for archived-changes directory

**Extraction strategy:**
The rule file `arg-resolution.md` contains the standard 3-step resolution protocol. Commands that have additional flags (research, apply) handle those inline BEFORE invoking the standard resolution. The rule file describes the resolution logic, but each command provides its own error messages and next-step guidance.

### Pattern 3: Agent Dispatch + XML Result Parsing

**Present in:** apply, research, proposal, archive (4/7 commands)
**Absent from:** resume (hydrates tasks, no agent dispatch), help (read-only), config (no agents)

**Shared boilerplate (extractable):**
- The dispatch prompt format: Task ID, Agent name, task description
- "inject_change_context.py hook automatically adds context" disclaimer
- "Do NOT include output format instructions -- the agent knows its XML contract" rule
- `<agent_result>` parsing: extract `<status>`, `<reason>`, `<artifacts>`
- Status-based branching: complete/blocked/error handling

**Command-specific (stays inline):**
- Per-agent field extraction (apply extracts `<files_modified>`, `<task_id>`, `<components_affected>`, etc.)
- Wave loop mechanics in apply
- Research's parallel dispatch + domain tracking
- Archive's specific two-agent sequence (archiver then git-manager)

**Extraction strategy:**
Add a new section to existing `xml-rule.md.hbs` titled "## Agent Dispatch Protocol" that documents the standard dispatch format, context injection disclaimer, and basic result parsing. Commands reference this via the existing `@.claude/rules/xml-rule.md` (already present in 4 of 4 affected commands). No new file needed.

### Pattern 4: File Validation Checks

**Present in:** apply (tasks.md), proposal (research.md), archive (summary, change dir) -- 3 commands with explicit checks
**Estimated duplicated lines per occurrence:** 5-15

**Shared boilerplate (extractable):**
- The pattern: `test -f <path>` + error message + STOP
- Standard error message format: "No [artifact] found for change '<change-id>'. Run `/judospec:[command]` first."
- Pipeline flow guidance in error messages

**Command-specific (stays inline):**
- Which files to check (different per command)
- Error message text (suggests different remediation commands)

**Extraction strategy:**
The rule file `file-validation.md` contains the standard validation pattern as a reusable recipe. It defines:
- The `test -f` pattern
- Standard error message format with placeholders
- The STOP convention (halt command on missing prerequisite)
- A table of common prerequisite files and their producer commands

Each command then references the rule and specifies which files to validate. The rule provides the pattern; the command provides the specifics.

## Architecture Patterns

### Recommended File Structure After Extraction

```
.claude/rules/
  task-protocol.md.hbs      # NEW: Task management protocol shared by 5 commands
  arg-resolution.md.hbs     # NEW: Argument parsing + change ID resolution shared by 5 commands
  file-validation.md.hbs    # NEW: Prerequisite file checks shared by 3 commands
  xml-rule.md.hbs           # EXISTING: Add "Agent Dispatch Protocol" section
```

### Pattern: @ Reference Only (No Summary Text)

Per the locked decision, commands include `@.claude/rules/<rule>.md` with no additional summary. This is the same pattern already used for `@.claude/rules/xml-rule.md` in all dispatch commands.

**Before (in each command, ~50 lines):**
```markdown
## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR...** [50 lines of shared boilerplate]

### Initialization Requirement

```
TaskCreate calls (execute sequentially):
1. subject: "Parse command arguments"
   [command-specific task list]
```
```

**After (in each command, ~15 lines):**
```markdown
@.claude/rules/task-protocol.md

### Initialization Requirement

```
TaskCreate calls (execute sequentially):
1. subject: "Parse command arguments"
   [command-specific task list]
```
```

### Pattern: Rule File as Prescriptive Recipe

Each rule file is a self-contained, prescriptive document. It reads like a recipe: "Do X, then Y, then Z." Same detail level as the current inline blocks. The LLM follows the recipe exactly.

Structure of each rule file:
1. Title + scope comment (which commands use this)
2. Step-by-step protocol with bash examples
3. Error handling conventions
4. What stays inline (explicit about non-extracted parts)

### Pattern: Registration in fullstack-project.yaml

Each new rule file needs a YAML entry with `conditionExpression: "#shouldGenerateAgentCli()"`:

```yaml
- name: .claude/rules/task-protocol.md
  pathExpression: "'.claude/rules/task-protocol.md'"
  templateName: .claude/rules/task-protocol.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

### Anti-Patterns to Avoid

- **Over-extraction:** Do NOT extract command-specific logic (wave loop, slug generation, menu flows). Only extract patterns that appear in 3+ commands with near-identical structure.
- **Partial references with summary text:** Per locked decision, use bare `@` reference with no inline summary. Adding summaries defeats the DRY purpose and creates drift risk.
- **Creating new patterns not in the 4 decided list:** Per CONTEXT.md, only these 4 patterns are in scope. If a new pattern emerges, it falls under "Claude's Discretion" but should be conservative.

## Common Pitfalls

### Pitfall 1: Breaking the @ Reference Path for Generated Files

**What goes wrong:** The template files use `.hbs` extension but the `@` reference in the generated output must NOT include `.hbs`. For example, `@.claude/rules/xml-rule.md` is correct (no `.hbs` suffix). This was the exact bug fixed in FIX-03 (Phase 16).
**Why it happens:** Template authors copy the filename from the filesystem (which has `.hbs`) into the `@` reference.
**How to avoid:** All `@` references must use the generated output path, not the template source path. Verify each `@` reference against the `pathExpression` in `fullstack-project.yaml`.
**Warning signs:** `@.claude/rules/task-protocol.md.hbs` instead of `@.claude/rules/task-protocol.md`

### Pitfall 2: Extracting Command-Specific Task Lists

**What goes wrong:** The task list (the numbered `TaskCreate calls` block) looks similar across commands but is actually unique per command. Trying to parameterize it would make the rule file overly complex.
**How to avoid:** The task protocol rule extracts only the SURROUNDING boilerplate (State Management Rules, Completion Requirement, Settings-Driven Limits). The task list itself stays inline in each command.

### Pitfall 3: Archive Command Has No Task Protocol

**What goes wrong:** Assuming all 7 commands get the task-protocol rule. Archive does not have TaskCreate/TaskUpdate/TaskList in its allowed-tools, so it MUST NOT reference the task protocol rule.
**How to avoid:** Check allowed-tools in each command's frontmatter before adding rule references. Archive only gets arg-resolution and file-validation rules (plus xml-rule.md).

### Pitfall 4: Inconsistent Phase Registration in Arg Resolution

**What goes wrong:** Moving the registry `update-phase` call into the arg-resolution rule file when the CONTEXT.md explicitly says to keep it inline.
**How to avoid:** The arg-resolution rule covers resolution only (arg > registry > prompt). Phase registration stays as a separate inline step after resolution.

### Pitfall 5: Breaking the Docwriter Template

**What goes wrong:** Updating commands to use `@` references but forgetting to update the docwriter command-template.md. New commands created by docwriter would still have the old inline patterns.
**How to avoid:** The docwriter update is explicitly in scope per CONTEXT.md. After updating rule files, update `command-template.md` to reference the new rules.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Task protocol standardization | A custom Python script that generates boilerplate | `.claude/rules/task-protocol.md` rule file | Claude Code's `@` reference mechanism already handles file inclusion -- no scripting needed |
| Drift detection between commands and rules | A lint script that checks for inline copies | Convention + docwriter template | CONTEXT.md explicitly says "no lint guard"; the docwriter template teaches the convention to new command authors |

## Code Examples

### Rule File: task-protocol.md.hbs (Approximate Structure)

```markdown
## Task Management Protocol

> **CRITICAL: You are an ORCHESTRATOR.** You must use task management tools to track workflow progress.

### State Management Rules

1. **Starting a task**: Call `TaskUpdate` with `status: "in_progress"` BEFORE beginning work.
2. **Completing a task**: Call `TaskUpdate` with `status: "completed"` ONLY after verifying the task output is correct.
3. **Blocked tasks**: If a task cannot proceed, mark it as `in_progress` and note the blocker. Create a new task if needed.
4. **Context refresh**: Call `TaskList` periodically to refresh your view of the global plan.

### Settings-Driven Limits

**Concurrency:** Spawn at most `max_concurrent` agents (default: 3) from `.claude/settings.json` when dispatching tasks in parallel.

### Completion Requirement

**DO NOT STOP** until ALL tasks are marked as `completed`.

After each task completion:
1. Call `TaskList` to see remaining work
2. Find the next `pending` task
3. Continue execution

The workflow is only complete when `TaskList` shows all tasks with `status: "completed"`.
```

### Rule File: arg-resolution.md.hbs (Approximate Structure)

```markdown
## Change ID Resolution

Standard 3-step resolution for determining the target change:

### Resolution Order

1. **Argument provided:** If the user passed a `change-id` argument, use that directly.
2. **Registry query:** If no argument, query the registry:
   ```bash
   CHANGE_ID=$(python3 .claude/scripts/judospec_registry.py get-active)
   ```
   If this succeeds (exit 0), use the result.
3. **Prompt user:** If no active change found, use AskUserQuestion to prompt:
   > No active change found. Please provide a change ID or run `/judospec:research` first.

### Change Directory Validation

After resolving the change ID, validate the directory exists:

```bash
test -d judospec/changes/<change-id>/
```

If the directory does not exist:
> Change directory `judospec/changes/<change-id>/` does not exist. Please check the change ID or run `/judospec:research` first.

**STOP** if validation fails.
```

### Rule File: file-validation.md.hbs (Approximate Structure)

```markdown
## Prerequisite File Validation

Before proceeding with command execution, validate that required prerequisite files exist.

### Validation Pattern

For each required file:

```bash
test -f <path>
```

If the file does NOT exist, inform the user with the standard format:

> No [artifact name] found for change '<change-id>'. Run `/judospec:[producing-command]` first.

Then **STOP** -- do not proceed to the next step.

### Common Prerequisites

| Artifact | Path | Producer Command |
|----------|------|------------------|
| Research | `judospec/changes/<id>/research.md` | `/judospec:research` |
| Tasks | `judospec/changes/<id>/tasks.md` | `/judospec:proposal` |
| Summary | `judospec/summaries/<id>.md` | `/judospec:apply` |
| Change directory | `judospec/changes/<id>/` | `/judospec:research` |
```

### xml-rule.md.hbs Addition: Agent Dispatch Protocol

```markdown
## Agent Dispatch Protocol

When dispatching a subagent via the Task tool, follow this standard format:

### Dispatch Prompt Format

```
[Task description for change: <change-id>]

Agent: <agent-name>
[Task-specific instructions]
```

### Context Injection

The `inject_change_context.py` hook automatically prepends `@path` references for change context files to each Task prompt. Do NOT manually add these references.

### Output Format

Do NOT include output format instructions in the dispatch prompt. Each agent knows its own XML contract via its `## Output Schema` section.

### Result Parsing

Parse `<agent_result>` from the agent response:
- Extract `<status>`: must be `complete`, `error`, or `blocked`
- Extract `<reason>`: human-readable explanation
- Extract `<artifacts>`: list of files produced

Handle by status:
- `complete`: proceed with workflow, extract agent-specific fields as needed
- `error`: log reason, consider retry or escalation
- `blocked`: check `<delegate_to>` hint, may need alternative routing
```

### Command After Refactoring (proposal.md.hbs example)

```markdown
---
[frontmatter unchanged]
---

# JUDOSPEC Proposal Skill

[brief description]

@.claude/rules/xml-rule.md
@.claude/rules/task-protocol.md
@.claude/rules/arg-resolution.md
@.claude/rules/file-validation.md

### Initialization Requirement

[command-specific TaskCreate calls list -- stays inline]

### State Management

[registry update-phase calls -- stays inline per CONTEXT.md]

---

## Usage
[unchanged]

## Orchestrator Instructions

### Step 1: Parse Arguments
[simplified -- references arg-resolution rule]

### Step 2: Resolve Active Change
[simplified -- references arg-resolution rule]

### Step 3: Validate Research Artifacts
[simplified -- references file-validation rule]

### Step 4: Spawn Proposal Writer
[simplified -- references agent dispatch protocol]

### Step 5: Display Completion Summary
[unchanged -- command-specific]
```

## Estimated Impact

### Line Count Reduction Estimates

| Command | Before | After (est.) | Saved | Notes |
|---------|--------|--------------|-------|-------|
| apply.md.hbs | 818 | ~730 | ~88 | Task protocol + arg resolution + file validation extracted; wave loop untouched |
| research.md.hbs | 452 | ~370 | ~82 | Task protocol + arg resolution extracted; domain detection untouched |
| proposal.md.hbs | 236 | ~160 | ~76 | Task protocol + arg resolution + file validation extracted; most benefits here proportionally |
| archive.md.hbs | 207 | ~175 | ~32 | Arg resolution + file validation extracted; no task protocol |
| resume.md.hbs | 498 | ~440 | ~58 | Task protocol extracted; unique menu flow stays |
| help.md.hbs | 325 | ~295 | ~30 | Task protocol extracted; pipeline reference stays |
| config.md.hbs | 74 | ~74 | 0 | No changes -- too simple, no shared patterns |
| **TOTAL** | **2,610** | **~2,244** | **~366** | ~14% total reduction |

New files add ~120 lines (3 rule files + xml-rule section), for a net reduction of ~246 lines across the system.

### Files Changed

| File | Change Type |
|------|-------------|
| `.claude/rules/task-protocol.md.hbs` | NEW -- task management protocol |
| `.claude/rules/arg-resolution.md.hbs` | NEW -- argument parsing + change ID resolution |
| `.claude/rules/file-validation.md.hbs` | NEW -- prerequisite file validation |
| `.claude/rules/xml-rule.md.hbs` | MODIFIED -- add Agent Dispatch Protocol section |
| `.claude/commands/judospec/apply.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `.claude/commands/judospec/research.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `.claude/commands/judospec/proposal.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `.claude/commands/judospec/archive.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `.claude/commands/judospec/resume.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `.claude/commands/judospec/help.md.hbs` | MODIFIED -- replace inline patterns with @ references |
| `fullstack-project.yaml` | MODIFIED -- register 3 new rule files |
| `.claude/skills/docwriter/command-template.md` | MODIFIED -- teach new command authors to use shared rules |

Total: 3 new files, 9 modified files.

## Open Questions

1. **Apply command's agent dispatch is deeply integrated into the wave loop.**
   - What we know: The dispatch code in apply.md.hbs is interleaved with wave loop logic (serial enforcement, T-VERIFY-MODEL handling, cascade failures). It cannot be cleanly separated.
   - What's unclear: How much of the "standard dispatch" portion can reference the xml-rule dispatch protocol vs must stay inline.
   - Recommendation: The xml-rule dispatch protocol section covers the COMMON pattern (prompt format, context injection, output format disclaimer, basic result parsing). Apply's wave-loop-specific dispatch logic (serial enforcement, dual-write, cascade fail) stays inline. This gives apply the protocol reference for format consistency without trying to extract its unique complexity.

2. **Resume command's argument resolution is structurally different.**
   - What we know: Resume uses a multi-step flow: dashboard > ask to resume > selection menu > fetch tasks. It does not follow the standard 3-step resolution (arg > registry > prompt).
   - What's unclear: Whether resume should reference arg-resolution at all.
   - Recommendation: Resume should NOT reference arg-resolution. Its resolution flow is unique enough that forcing it into the shared pattern would require awkward exceptions. Resume keeps its current inline flow intact.

3. **Help command does not parse change arguments.**
   - What we know: Help reads pipeline state (registry status query) rather than resolving a specific change ID.
   - Recommendation: Help references task-protocol only. No arg-resolution or file-validation.

## Sources

### Primary (HIGH confidence)
- Direct analysis of all 7 command templates in `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/`
- Direct analysis of existing `xml-rule.md.hbs` rule file
- `fullstack-project.yaml` registration patterns
- `19-CONTEXT.md` user decisions

### Secondary (MEDIUM confidence)
- Line count estimates are approximations based on current file sizes and pattern locations
- Reduction estimates assume clean extraction without needing to add bridge text

## Metadata

**Confidence breakdown:**
- Pattern identification: HIGH -- direct source code analysis of all 7 templates
- Extraction strategy: HIGH -- locked decisions in CONTEXT.md constrain approach
- Line count estimates: MEDIUM -- based on manual counting, actual may vary 10-15%
- Docwriter update scope: HIGH -- command-template.md structure is simple and well-understood

**Research date:** 2026-02-23
**Valid until:** 2026-03-23 (stable -- no external dependencies, purely internal refactoring)
