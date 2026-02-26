# Phase 22: Pipeline Correction Commands - Context

**Gathered:** 2026-02-24
**Status:** Ready for planning

<domain>
## Phase Boundary

Add pipeline error recovery and mid-flight correction to the judospec workflow. Specifically: a new `judospec:discuss` command for interactive design Q&A, enhanced apply with backpropagation-on-resume for interrupted executions, and template scaffolding for all proposal output files. No separate debug command — apply and discuss cover all correction scenarios.

</domain>

<decisions>
## Implementation Decisions

### New command: judospec:discuss
- Separate purpose-built command (not a flag on proposal)
- Auto-detects active change from registry (3-step resolution: argument → registry get-active → prompt user)
- Uses AskUserQuestion to interactively gather decisions with suggestions
- Proposal writer agent MUST never assume — always find questions to ask the user, mark unspecified parts as gaps
- **Pre-proposal mode:** discuss calls the judospec-proposal subagent but tells it to ONLY scaffold and fill design.md. design.md stores Q&A pairs (decision + alternatives considered) that define how to create the proposal
- **Post-proposal mode:** discuss fills inline gap markers in existing proposal/design files, then auto-regenerates tasks.md via the proposal writer subagent

### Proposal template scaffolding
- ALL pipeline output files (proposal.md, design.md, tasks.md) must be added to template_manager MANIFEST with scaffold templates
- Use existing `<!-- FILL: section-name -->` comment pattern where agents are instructed what to write and where
- Proposal writer calls template_manager and has the rule that describes how to write into these templates
- design.md contains structured Q&A pairs: decision + alternatives considered (not just raw decisions, not full verbose Q&A)

### Proposal writer "never assume" behavior
- Enforced via the proposal writer's Output Schema / agent instructions (not a guard hook)
- When a decision has no backing from design.md or research.md, the proposal MUST mark it as an inline gap marker rather than assuming
- Gap markers are inline in the document text (e.g., `<!-- GAP: description of what needs clarification -->`)
- No separate gaps summary section — inline only
- Gaps serve as input for post-proposal judospec:discuss

### Apply fix-on-resume (backpropagation interrupts)
- Commands don't read files — subagents read files
- `--resume` flag does NOT exist — apply reads registry state and automatically detects whether to start fresh or resume
- When apply detects `in_progress` state from registry, it asks the user: "Continue normally or describe an issue?"
- If user describes an issue → apply dispatches the **backpropagator agent** to:
  - Insert fix tasks inline in tasks.md
  - Rewrite remaining (not-yet-executed) pending tasks that are affected by the fix
  - Full correction power: insert + rewrite (not insert-only)
- Only the backpropagator agent can update tasks.md — no command directly modifies tasks
- Apply then continues execution from the fix point

### No judospec:debug command
- Originally scoped but determined unnecessary during discussion
- Apply handles in_progress fixes via backpropagation-on-resume
- Discuss handles proposal gaps and design revision
- For completed changes with bugs: user creates a new change (standard research → proposal → apply flow)

### Claude's Discretion
- Template file content structure for proposal.md and tasks.md scaffolds
- Exact inline gap marker syntax (as long as it's HTML comment-based and invisible in rendered markdown)
- How discuss determines which questions to ask (analysis of research + proposal content)
- Backpropagator's algorithm for deciding which remaining tasks need rewriting vs. staying as-is

</decisions>

<specifics>
## Specific Ideas

- "The proposal should leave out undefined parts and ask user to run discuss to specify not-specified parts — it must produce these kind of gaps and use AskUserQuestion to question these from users with suggestions"
- "Always find these kind of questions to ask the user! Never assume anything"
- "Commands can't read! Tasks can't be updated only with backpropagator agent!"
- "ALL SHOULD BE TEMPLATE GENERATED" — every pipeline output file must use the existing templating pattern with `<!-- FILL -->` comments

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts*
*Context gathered: 2026-02-24*
