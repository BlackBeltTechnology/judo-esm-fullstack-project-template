# Docwriter Workflow: judospec-help Skill

This document contains everything needed for the `/docwriter` skill to produce the `judospec:help` skill. It pre-answers all interactive prompts and provides complete content specification.

---

## Section 1: Docwriter Pre-Answers

Pre-answer the docwriter's Step 1-3 questions:

### Step 1: Artifact Type

**Select:** Skill

Rationale: `judospec:help` is a guidance/routing skill, not a command that orchestrates multi-step workflows. It does NOT execute pipeline steps itself -- it helps users understand and navigate the pipeline. Skills do NOT use Task Management Protocol, which is correct for a read-only help system.

### Step 2: Skill Details

- **Skill name:** `judospec-help` (kebab-case for directory name)
- **File location:** `.claude/skills/judospec-help/SKILL.md.hbs` (template file, generated via fullstack-project.yaml)

### Step 2.5: Hooks

**Select:** No

Rationale: This is a read-only routing skill. It reads `judospec/state.md` and `judospec/changes/` to provide context-aware recommendations, but it never writes files, intercepts tools, or modifies behavior. No hooks needed.

### Step 3: Natural Language Description

> Create a skill that helps users navigate the JUDOSPEC spec-driven development pipeline. It should:
>
> 1. **Understand the full pipeline**: Know all 5 judospec commands (research, proposal, apply, resume, archive) with their purpose, flags, prerequisites, outputs, and next steps.
> 2. **Route user intent**: When a user asks "I want to add a feature" or "my session expired", recommend the correct judospec command with the right flags.
> 3. **Be state-aware**: Check `judospec/state.md` and `judospec/changes/<id>/meta.json` to understand the current pipeline state and provide context-specific recommendations (e.g., "you have an active change in the proposal phase -- run `/judospec:apply` next").
> 4. **Know about legacy commands**: Mention `/judo-model-documentation` and `/judo-implement-feature` when appropriate, but focus on the judospec pipeline.
> 5. **Be read-only**: Never execute pipeline steps, only explain and route.

---

## Section 2: Frontmatter Specification

The generated skill MUST use this exact frontmatter:

```yaml
name: judospec-help
description: Get help on JUDOSPEC commands, understand the spec-driven workflow, and find the right command for your task.
argument-hint: "[question or 'what should I do next?']"
user-invocable: true
disable-model-invocation: true
allowed-tools: Read, Glob, Grep
model: sonnet
```

### Rationale for each field:

| Field | Value | Why |
|-------|-------|-----|
| `name` | `judospec-help` | Kebab-case convention, matches directory name |
| `description` | (above) | Concise but covers all 3 functions: help, understand, route |
| `argument-hint` | `"[question or 'what should I do next?']"` | Shows both question and state-check usage |
| `user-invocable` | `true` | Users invoke directly via `/judospec:help` |
| `disable-model-invocation` | `true` | User-only, should not be auto-triggered by other agents |
| `allowed-tools` | `Read, Glob, Grep` | Read-only access to check judospec state files (state.md, meta.json) |
| `model` | `sonnet` | Lightweight model sufficient for routing/help -- no code generation needed |

---

## Section 3: Complete JUDOSPEC Pipeline Knowledge

Document all 5 commands. The skill body must contain this information so it can answer user questions accurately.

### /judospec:research [topic]

- **Purpose:** Research the JUDO codebase before making changes
- **When to use:** Starting a new feature or change; need to understand existing code; exploring how something works
- **What it does:** Spawns domain-specific researchers (model, backend, frontend) in parallel. Each researcher investigates its domain and produces domain-specific research files. A summarizer then creates a unified `research.md`.
- **Flags:**
  - `--global` -- Output to `judospec/research/` (project-level, not tied to a change)
  - `--new-change` -- Create a new change and output research there
  - `--change <id>` -- Output to existing change `judospec/changes/<id>/research/`
  - (no flag) -- Auto-detect from `judospec/state.md` active change, or prompt user
- **Prerequisites:** None -- this is the starting command
- **Output:**
  - `judospec/changes/<id>/research.md` (unified summary)
  - `judospec/changes/<id>/research/model.md` (if model content exists)
  - `judospec/changes/<id>/research/backend.md` (if backend content exists)
  - `judospec/changes/<id>/research/frontend.md` (if frontend content exists)
- **Next step after:** `/judospec:proposal [change-id]` to create an execution plan

### /judospec:proposal [change-id]

- **Purpose:** Transform research into a structured execution plan
- **When to use:** After research is complete; before implementing changes; when you want to plan before coding
- **What it does:** Spawns `judo-proposal-writer` subagent to create a design document (`proposal.md`) and a task plan (`tasks.md`) based on research artifacts.
- **Flags:** None -- only takes an optional change-id
- **Prerequisites:** `research.md` must exist for the change. If not, you'll get an error telling you to run `/judospec:research` first.
- **Output:**
  - `judospec/changes/<id>/proposal.md` (design document with approach, acceptance criteria)
  - `judospec/changes/<id>/tasks.md` (YAML task list with IDs, agents, dependencies)
- **Next step after:** Review the proposal, then `/judospec:apply [change-id]` to execute it

### /judospec:apply [change-id] [--user-check] [--skip-verify]

- **Purpose:** Execute the task plan from a proposal
- **When to use:** After proposal is approved and you're ready to implement; after reviewing proposal.md and tasks.md
- **What it does:** Reads `tasks.md`, creates execution entries with dependency tracking, dispatches domain-specific agents (model-designer, backend-developer, frontend-developer, etc.) wave-by-wave. After all tasks complete, optionally runs model finalization, verification against acceptance criteria, and backpropagation for gaps.
- **Flags:**
  - `--user-check` -- Forces manual review mode (supervision level 3). Skips auto-verification, gives you control.
  - `--skip-verify` -- Bypass verification and backpropagation entirely. Use when you trust the implementation or want to verify manually.
  - (no flags) -- Fully automatic: implement, verify, fix gaps, commit
- **Prerequisites:** `tasks.md` must exist for the change. If not, you'll get an error telling you to run `/judospec:proposal` first.
- **Output:**
  - Implemented code changes across model, backend, frontend
  - `judospec/changes/<id>/verification.md` (if verification ran)
  - `judospec/changes/<id>/logs/build.log` (if model finalize ran)
  - Git commit (if auto_commit enabled in settings)
- **Next step after:** `/judospec:archive <change-id>` when satisfied with the result

### /judospec:resume [change-id]

- **Purpose:** Resume an interrupted change session
- **When to use:** Returning to work after context window expired, session interrupted, or Claude Code restarted. Your previous tasks are gone from the current session but preserved in the registry.
- **What it does:** Queries the registry for active changes, fetches task state from the previous session using the Clone & Hydrate pattern, and replays those tasks into the current session. Provides phase-specific context so you can continue where you left off.
- **Flags:** None -- only takes an optional change-id. If omitted, shows a selection menu of active changes.
- **Prerequisites:** An active (non-archived) change must exist in the registry
- **Output:** Restored task state in current session, phase context message
- **Next step after:** Continue where you left off -- the command tells you which phase you were in and what to do next

### /judospec:archive <change-id>

- **Purpose:** Archive a completed change
- **When to use:** After change is fully implemented and verified; when you're done and want to clean up
- **What it does:** Marks the change as archived in the registry. The change directory and files remain but the change is no longer considered "active."
- **Prerequisites:** Change should be in a completed state (all tasks done, verification passed). The change-id is required (not optional).
- **Output:** Registry updated, change marked as archived
- **Next step after:** Nothing -- the change lifecycle is complete. Start a new change with `/judospec:research` if needed.

---

## Section 4: Workflow Flow Diagram

Include this canonical pipeline flow in the skill body:

```
Pipeline Flow:

  research ──> proposal ──> apply ──> archive
                              |
                              └──> resume
                                   (if session
                                    interrupted)
```

**Detailed flow:**

```
1. /judospec:research <topic>
   ├── Spawns: model-researcher, backend-researcher, frontend-researcher
   ├── Produces: research.md + domain files
   └── Next: /judospec:proposal

2. /judospec:proposal [change-id]
   ├── Spawns: proposal-writer
   ├── Produces: proposal.md + tasks.md
   └── Next: /judospec:apply

3. /judospec:apply [change-id]
   ├── Dispatches: domain agents wave-by-wave
   ├── Runs: model finalize, verification, backpropagation
   ├── Produces: code changes + verification.md + git commit
   └── Next: /judospec:archive

4. /judospec:resume [change-id]
   ├── Hydrates: tasks from previous session
   └── Next: continue from interrupted phase

5. /judospec:archive <change-id>
   └── Marks change as archived in registry
```

---

## Section 5: Decision Tree / Intent Router

The skill must include this comprehensive routing table that maps user intents to the correct command:

| # | User Intent | Command | Notes |
|---|-------------|---------|-------|
| 1 | "I want to add a new feature" | `/judospec:research <topic>` | Always start with research |
| 2 | "I want to understand the codebase" | `/judospec:research --global <topic>` | Global research, not tied to a change |
| 3 | "I want to explore how X works" | `/judospec:research --global <topic>` | Use `--global` for exploratory research |
| 4 | "I have research, now what?" | `/judospec:proposal [change-id]` | Create an execution plan from research |
| 5 | "I want to plan before coding" | `/judospec:proposal [change-id]` | Proposal creates design + task list |
| 6 | "I want to implement my proposal" | `/judospec:apply [change-id]` | Execute the approved plan |
| 7 | "I want to review before auto-implementing" | `/judospec:apply [change-id] --user-check` | Manual review mode, no auto-verification |
| 8 | "I want to skip verification" | `/judospec:apply [change-id] --skip-verify` | Bypass verification + backpropagation |
| 9 | "My session expired, how do I continue?" | `/judospec:resume [change-id]` | Hydrate previous session tasks |
| 10 | "I came back after a break" | `/judospec:resume [change-id]` | Same as session expired |
| 11 | "I'm done with this change" | `/judospec:archive <change-id>` | Archive completed change |
| 12 | "What changes are active?" | Check `judospec/state.md` | Direct file check, no command needed |
| 13 | "What's the status of my change?" | Check `judospec/changes/<id>/meta.json` | Direct file check for phase/status |
| 14 | "I want to modify a model entity" | `/judospec:research <entity-topic>` | Start pipeline: research the entity first |
| 15 | "I need to fix a bug in my change" | `/judospec:apply [change-id]` | Re-apply with updated tasks |
| 16 | "I want to generate model docs/diagrams" | `/judo-model-documentation [type]` | Non-judospec command, still available |
| 17 | "What commands are available?" | List all `/judospec:*` commands | This help skill handles it |
| 18 | "I want a full feature workflow (legacy)" | `/judo-implement-feature <description>` | Legacy pre-judospec command |

---

## Section 6: State-Aware Routing Logic

The skill should check `judospec/state.md` and `judospec/changes/` to provide context-aware recommendations. Include this logic in the skill body:

### State Detection Algorithm

```
1. Read judospec/state.md
   - Look for "## Current Change" section
   - Extract change_id from "change_id:" line

2. If active change found:
   - Read judospec/changes/<id>/meta.json
   - Extract "phase" field
   - Route based on phase (see table below)

3. If no active change:
   - Suggest /judospec:research to start a new one
   - Or suggest /judospec:resume if user mentions previous work

4. If user asks about non-judospec commands:
   - /judo-model-documentation -- generate model docs/diagrams
   - /judo-implement-feature -- legacy full-feature workflow (pre-judospec)
```

### Phase-Based Recommendations

| Current Phase | Recommendation | Command |
|---------------|---------------|---------|
| `research` | Research is in progress or complete. Review research.md, then create a proposal. | `/judospec:proposal [change-id]` |
| `proposal` | Proposal exists. Review proposal.md and tasks.md, then apply. | `/judospec:apply [change-id]` |
| `apply` | Implementation is in progress. If session was interrupted, resume. If apply completed, check verification. | `/judospec:resume [change-id]` or check `verification.md` |
| `verify` | Verification ran. Check verification.md for results. If passed, archive. If gaps remain, re-apply. | `/judospec:archive <change-id>` or `/judospec:apply [change-id]` |
| `completed` | Change is done. Archive it to clean up. | `/judospec:archive <change-id>` |
| `archived` | Change is archived. Nothing more to do. Start a new change if needed. | `/judospec:research <new-topic>` |

### File Existence Checks

The skill should use its allowed tools (Read, Glob, Grep) to check:

| Check | Glob/Read Pattern | Interpretation |
|-------|-------------------|----------------|
| Any active changes? | `judospec/changes/*/meta.json` | Glob for change directories |
| Research done? | `judospec/changes/<id>/research.md` | Read to verify content |
| Proposal done? | `judospec/changes/<id>/proposal.md` | Read to verify content |
| Tasks planned? | `judospec/changes/<id>/tasks.md` | Read to verify content |
| Verification results? | `judospec/changes/<id>/verification.md` | Read for pass/fail status |
| State file? | `judospec/state.md` | Read for active change ID |

---

## Section 7: Legacy judo-help Deprecation Strategy

Document the plan for transitioning from `judo-help` to `judospec:help`:

### Phase 1 (this task): Create `judospec:help` skill

- Create the `judospec-help` skill with full pipeline knowledge
- Register in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`
- The skill only generates when `enableAgentCli=true` in the consumer project

### Phase 2 (future): Update `judo-help.md.hbs`

- Add a notice to `judo-help.md.hbs`: "For spec-driven development workflow, use `/judospec:help`"
- Keep `judo-help` fully functional -- it still serves non-judospec commands
- `judo-help` remains registered WITHOUT `conditionExpression` (always generated)

### Phase 3 (future): Consider unification

- Evaluate merging both into a single unified help command
- If merged, the unified command would need BOTH: legacy commands (model-docs, implement-feature) AND judospec pipeline
- Decision depends on whether `judo-implement-feature` is deprecated in favor of judospec

### Registration Differences

| Help Command | Condition | When Generated |
|-------------|-----------|----------------|
| `judo-help` | None (always) | Every consumer project |
| `judospec:help` | `#shouldGenerateAgentCli()` | Only when `enableAgentCli=true` |

This is correct because:
- `judo-help` covers base JUDO commands that exist regardless of agent CLI
- `judospec:help` covers the spec-driven pipeline which requires agent CLI infrastructure

---

## Section 8: Registration in fullstack-project.yaml

The generated skill MUST be registered in `fullstack-project.yaml`. Add this entry:

```yaml
# JUDOSPEC - Help Skill (only when enableAgentCli=true)
- name: .claude/skills/judospec-help/SKILL.md
  pathExpression: "'.claude/skills/judospec-help/SKILL.md'"
  templateName: .claude/skills/judospec-help/SKILL.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

### Placement

Add this entry in the JUDOSPEC section of `fullstack-project.yaml`, alongside the other judospec command registrations. It should appear near the judospec commands (research, proposal, apply, resume, archive) since it is part of the same family.

### Condition

Uses `#shouldGenerateAgentCli()` -- same condition as all other judospec commands. This ensures the help skill is only generated when the consumer project has `enableAgentCli=true`.

---

## Section 9: Docwriter Invocation Instructions

When ready to generate the skill, invoke docwriter with this prompt:

```
/docwriter Create a judospec-help skill that helps users navigate the JUDOSPEC spec-driven development pipeline
```

Then at each docwriter interactive prompt, provide the following answers:

### Prompt 1: Artifact Type
**Select:** "Skill"

### Prompt 2: Skill Name
**Enter:** `judospec-help`

### Prompt 2.5: Hooks
**Select:** "No"

### Prompt 3: Description
Paste the following as the natural language description:

> Create a skill that helps users navigate the JUDOSPEC spec-driven development pipeline. The skill should:
>
> 1. Display a pipeline overview showing the flow: research -> proposal -> apply -> archive (with resume for interrupted sessions)
> 2. Include a complete command reference for all 5 judospec commands: /judospec:research, /judospec:proposal, /judospec:apply, /judospec:resume, /judospec:archive -- with purpose, flags, prerequisites, outputs, and next steps for each
> 3. Include a decision tree / intent router that maps "I want to..." scenarios to the correct command (at least 15 scenarios)
> 4. Be state-aware: use Read/Glob/Grep to check judospec/state.md and judospec/changes/*/meta.json, then recommend the next step based on the current pipeline phase
> 5. Mention legacy commands (/judo-model-documentation, /judo-implement-feature) when relevant
> 6. Use the argument $ARGUMENTS to answer the user's specific question
> 7. Be read-only: never execute pipeline steps, never write files, only explain and route
>
> Frontmatter must include: allowed-tools: Read, Glob, Grep / model: sonnet / disable-model-invocation: true

### Prompt 6: Additional Artifacts
**Select:** "None"

### Post-Generation Verification Checklist

After docwriter generates the file, manually verify:

- [ ] File is at `.claude/skills/judospec-help/SKILL.md.hbs`
- [ ] No Task Management Protocol section (skills never have this)
- [ ] Frontmatter matches Section 2 specification exactly
- [ ] All 5 judospec commands are documented (research, proposal, apply, resume, archive)
- [ ] Decision tree from Section 5 is included with at least 15 intent scenarios
- [ ] State-aware routing from Section 6 is included
- [ ] Pipeline flow diagram from Section 4 is included
- [ ] `$ARGUMENTS` is used to receive the user's question
- [ ] No `@.claude/rules/xml-rule.md` reference (skills don't need this)
- [ ] Legacy commands mentioned (judo-model-documentation, judo-implement-feature)
