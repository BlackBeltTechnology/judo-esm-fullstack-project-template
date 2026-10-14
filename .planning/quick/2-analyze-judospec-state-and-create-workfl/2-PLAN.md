---
phase: quick-2
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - .planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md
autonomous: true
must_haves:
  truths:
    - "Workflow document contains complete judospec pipeline knowledge (all 5 commands)"
    - "Workflow document includes decision tree routing user intents to correct commands"
    - "Workflow document is formatted for /docwriter consumption (answers its Step 1-3 questions)"
    - "Workflow document specifies judospec:help as a SKILL (not command/orchestrator)"
    - "Workflow document addresses judo-help deprecation strategy"
  artifacts:
    - path: ".planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md"
      provides: "Complete /docwriter input specification for judospec:help skill"
  key_links: []
---

<objective>
Create a comprehensive workflow document that contains all the information needed to drive the `/docwriter` skill to produce the new `judospec:help` command.

Purpose: The current `judo-help` command is outdated -- it only documents 2 legacy commands and knows nothing about the judospec pipeline (research, proposal, apply, resume, archive). A new `judospec:help` skill is needed that understands the full pipeline and routes users to the right command based on their intent.

Output: A single `docwriter-workflow.md` file that pre-answers all /docwriter questions and provides the complete content specification.
</objective>

<execution_context>
This is a quick task -- no orchestrator workflow needed.
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-help.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
@.claude/skills/docwriter/SKILL.md
</context>

<tasks>

<task type="auto">
  <name>Task 1: Create docwriter-workflow.md with complete judospec:help specification</name>
  <files>.planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md</files>
  <action>
Create a workflow document at the path above that contains everything needed for the `/docwriter` skill to produce `judospec:help`. Structure it as follows:

## Section 1: Docwriter Pre-Answers

Pre-answer the docwriter's Step 1-3 questions:
- **Artifact type:** Skill (NOT command -- judospec:help is guidance/routing, not task execution with Task Management Protocol)
- **Skill name:** `judospec-help` (kebab-case for directory name)
- **File location:** `.claude/skills/judospec-help/SKILL.md.hbs` (template file)
- **Hooks:** No -- this is a read-only routing skill, no file writes or tool interception needed
- **Description:** Provide the full natural language description (Step 3 answer) covering:
  - Purpose: help users navigate the judospec spec-driven development pipeline
  - Behavior: interpret user's question/intent, route to correct judospec: command
  - Constraint: read-only, does not execute any pipeline steps itself

## Section 2: Frontmatter Specification

Specify exact frontmatter fields for the generated skill:
```yaml
name: judospec-help
description: Get help on JUDOSPEC commands, understand the spec-driven workflow, and find the right command for your task.
argument-hint: "[question or 'what should I do next?']"
user-invocable: true
disable-model-invocation: true
allowed-tools: Read, Glob, Grep
model: sonnet
```

Key rationale:
- `disable-model-invocation: true` -- user-only, not auto-triggered by other agents
- `allowed-tools: Read, Glob, Grep` -- read-only access to check judospec state files
- `model: sonnet` -- lightweight model sufficient for routing/help

## Section 3: Complete JUDOSPEC Pipeline Knowledge

Document all 5 commands with the following for each:

### /judospec:research [topic]
- **Purpose:** Research the JUDO codebase before making changes
- **When to use:** Starting a new feature or change; need to understand existing code
- **What it does:** Spawns domain researchers (model, backend, frontend) in parallel, produces research.md
- **Flags:** `--global`, `--new-change`, `--change <id>`
- **Output:** `judospec/changes/<id>/research.md` + domain-specific files in `research/`
- **Next step after:** `/judospec:proposal` to create an execution plan

### /judospec:proposal [change-id]
- **Purpose:** Transform research into a structured execution plan
- **When to use:** After research is complete; before implementing changes
- **What it does:** Spawns proposal-writer to create proposal.md (design) and tasks.md (execution plan)
- **Prerequisites:** research.md must exist for the change
- **Output:** `judospec/changes/<id>/proposal.md` + `tasks.md`
- **Next step after:** Review proposal, then `/judospec:apply` to execute

### /judospec:apply [change-id] [--user-check] [--skip-verify]
- **Purpose:** Execute the task plan from a proposal
- **When to use:** After proposal is approved; ready to implement
- **What it does:** Reads tasks.md, dispatches domain agents wave-by-wave, runs model finalize, verification, backpropagation
- **Flags:** `--user-check` (forces manual review), `--skip-verify` (bypass verification)
- **Prerequisites:** tasks.md must exist for the change
- **Output:** Implemented code changes, verification.md, git commit
- **Next step after:** `/judospec:archive` when satisfied

### /judospec:resume [change-id]
- **Purpose:** Resume an interrupted change session
- **When to use:** Returning to work after context window expired or session interrupted
- **What it does:** Hydrates tasks from previous session into current session using Clone & Hydrate pattern
- **Output:** Restored task state in current session
- **Next step after:** Continue where you left off (the command tells you which phase)

### /judospec:archive <change-id>
- **Purpose:** Archive a completed change
- **When to use:** After change is fully implemented and verified
- **What it does:** Marks change as archived in registry
- **Prerequisites:** Change should be in completed state
- **Output:** Registry updated, change marked archived

## Section 4: Workflow Flow Diagram

Include the canonical pipeline flow:
```
research --> proposal --> apply --> archive
                           |
                           +--> resume (if session interrupted)
```

## Section 5: Decision Tree / Intent Router

Provide a comprehensive "I want to..." routing table that maps user intents to commands:

| User Intent | Command | Notes |
|-------------|---------|-------|
| "I want to add a new feature" | `/judospec:research <topic>` | Start with research |
| "I want to understand the codebase" | `/judospec:research --global <topic>` | Global research, not tied to change |
| "I have research, now what?" | `/judospec:proposal [change-id]` | Create execution plan |
| "I want to implement my proposal" | `/judospec:apply [change-id]` | Execute the plan |
| "I want to review before auto-implementing" | `/judospec:apply --user-check` | Manual review mode |
| "I want to skip verification" | `/judospec:apply --skip-verify` | Skip auto-verify |
| "My session expired, how do I continue?" | `/judospec:resume [change-id]` | Hydrate previous session |
| "I'm done with this change" | `/judospec:archive <change-id>` | Clean up |
| "What changes are active?" | Check `judospec/state.md` | Direct file check |
| "What's the status of my change?" | Check `judospec/changes/<id>/meta.json` | Direct file check |

## Section 6: State-Aware Routing Logic

The skill should check `judospec/state.md` and `judospec/changes/` to provide context-aware recommendations:

1. If `judospec/state.md` has an active change:
   - Check phase in `meta.json` and recommend next step
   - If phase = research -> suggest `/judospec:proposal`
   - If phase = proposal -> suggest reviewing proposal, then `/judospec:apply`
   - If phase = apply -> suggest `/judospec:resume` or check verification status
   - If phase = completed -> suggest `/judospec:archive`

2. If no active change:
   - Suggest `/judospec:research` to start a new one

3. If user asks about non-judospec commands:
   - `/judo-model-documentation` -- generate model docs/diagrams
   - `/judo-implement-feature` -- legacy full-feature workflow (pre-judospec)

## Section 7: Legacy judo-help Deprecation Strategy

Document the plan for transitioning from `judo-help` to `judospec:help`:

1. **Phase 1 (this task):** Create `judospec:help` skill with full pipeline knowledge
2. **Phase 2 (future):** Update `judo-help.md.hbs` to add a notice: "For spec-driven development workflow, use `/judospec:help`"
3. **Phase 3 (future):** Consider merging both into a single unified help command

Note that `judo-help` is registered WITHOUT `conditionExpression` (always generated), while judospec commands use `conditionExpression: "#shouldGenerateAgentCli()"`. The new `judospec:help` skill should also use the `shouldGenerateAgentCli` condition since it's part of the judospec family.

## Section 8: Registration in fullstack-project.yaml

Document the required registry entry:
```yaml
# JUDOSPEC - Help Skill (only when enableAgentCli=true)
- name: .claude/skills/judospec-help/SKILL.md
  pathExpression: "'.claude/skills/judospec-help/SKILL.md'"
  templateName: .claude/skills/judospec-help/SKILL.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

## Section 9: Docwriter Invocation Instructions

When ready to generate, invoke docwriter with:
```
/docwriter Create a judospec-help skill that helps users navigate the JUDOSPEC spec-driven development pipeline
```

Then at each docwriter prompt:
1. **Artifact type:** Select "Skill"
2. **Skill name:** `judospec-help`
3. **Hooks:** Select "No"
4. **Description:** Paste the content from Section 3-6 above as the natural language description
5. **Additional artifacts:** Select "None"

After docwriter generates the file, manually verify:
- File is at `.claude/skills/judospec-help/SKILL.md.hbs`
- No Task Management Protocol section (skills never have this)
- Frontmatter matches Section 2 specification
- Decision tree from Section 5 is included
- State-aware routing from Section 6 is included
  </action>
  <verify>
Verify the file exists and contains all required sections:
- `grep -c "Section" .planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md` returns 9 (all 9 sections present)
- File contains all 5 judospec command names: research, proposal, apply, resume, archive
- File contains the decision tree / intent router table
- File contains frontmatter specification
- File contains deprecation strategy
- File contains registration YAML for fullstack-project.yaml
  </verify>
  <done>
A complete docwriter-workflow.md exists that:
1. Pre-answers all /docwriter interactive questions
2. Documents all 5 judospec pipeline commands with purpose, usage, prerequisites, and outputs
3. Includes a decision tree routing user intents to correct commands
4. Includes state-aware routing logic (check judospec/state.md for context)
5. Specifies exact frontmatter for the skill
6. Documents the judo-help deprecation strategy
7. Documents the fullstack-project.yaml registration entry
8. Provides step-by-step docwriter invocation instructions
  </done>
</task>

</tasks>

<verification>
- docwriter-workflow.md exists at `.planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md`
- Document is self-contained: a user could hand it to `/docwriter` and produce the skill without additional research
- All 5 judospec commands are documented with enough detail for the skill to route correctly
- Decision tree covers common user intents (at least 10 scenarios)
- State-aware logic covers all pipeline phases
</verification>

<success_criteria>
A single docwriter-workflow.md file that contains everything needed to produce `judospec:help` via the `/docwriter` skill, including pre-answered prompts, complete pipeline knowledge, decision tree routing, state-aware logic, and registration details.
</success_criteria>

<output>
After completion, the workflow document will be at:
`.planning/quick/2-analyze-judospec-state-and-create-workfl/docwriter-workflow.md`

No SUMMARY needed for quick tasks.
</output>
