# Phase 27: Discuss Auto-Research - Context

**Gathered:** 2026-03-03
**Status:** Ready for planning

<domain>
## Phase Boundary

Enhance the `/judospec:discuss` command to prioritize important design decisions, auto-fill delegated questions via proposal-writer self-answers, and reduce total user interaction count. No researcher agents are spawned from discuss — existing research artifacts are leveraged through the proposal-writer. Requirements DISC-01 through DISC-04 will be rewritten to reflect this approach.

</domain>

<decisions>
## Implementation Decisions

### Priority-based question flow
- Proposal-writer adds `<priority>high|low</priority>` per `<question>` in `<gap_questions>` XML
- High-priority = architecture/domain decisions (entity design, backend behavior, data flow)
- Low-priority = UI details, naming, cosmetic choices, button labels
- Orchestrator presents ALL high-priority questions first, flat priority-sorted (no category headers)
- High-priority questions grouped by category for AskUserQuestion (up to 4 per call), split into pages of 4 if overflow
- "You decide" option kept on all questions including high-priority — user can delegate anything
- After high-priority answered, batch summary of all remaining low-priority questions shown
- User picks which low-priority to answer manually via multiSelect, rest auto-marked "Claude's Discretion"

### No category selection step
- Remove the current Step 3.5 category selection (AskUserQuestion multiSelect)
- ALL categories processed automatically — priority system handles what gets asked vs delegated
- Categories still exist internally (proposal-writer decomposes into them) but user never selects/deselects
- Category names preserved in design.md structure but not in user-facing question flow

### Expand deeper behavior
- "Expand deeper" offered after high-priority questions are done (before low-priority batch)
- Expand re-dispatches proposal-writer with accumulated answers for second-order questions
- Expanded questions also get `<priority>` tags — same flow: high first, low batched
- Low-priority batch comes after expansion is complete

### Proposal-writer self-answers (no researcher spawning)
- Discuss NEVER spawns researcher agents — `/judospec:research` must run first (already enforced)
- DISC-02 reinterpreted: proposal-writer self-answers delegated questions using existing research artifacts it already reads (@research/model.md, @research/backend.md, @research/frontend.md)
- DISC-03 reinterpreted: unselected categories and bulk-delegated low-priority questions are ALL auto-filled by proposal-writer in the finalization dispatch
- No changes to `allowed-tools` in discuss.md.hbs (no researcher agent additions needed)

### Single final dispatch for design.md
- One final proposal-writer dispatch after ALL decisions are in:
  - User-answered high-priority questions (as settled decisions)
  - User-answered selected low-priority questions (as settled decisions)
  - Remaining delegated questions (with instruction to self-answer from research)
  - Unselected categories' questions (with instruction to self-answer from research)
- Proposal-writer writes everything to design.md in one pass
- Fewest LLM round-trips — 2 dispatches total: initial decomposition + final write

### Design.md format with source marking
- Same `### Category: [Name] / #### Decision: [Topic]` structure as current
- Add `**Source:** User` or `**Source:** Claude's discretion` field per decision
- Downstream agents (planner, developers) treat both equally — source field for human reviewers
- Both user and Claude decisions appear under their respective category headings

### Completion summary with Claude's decisions
- Summary shows Claude's auto-filled decisions briefly: "Entity Design: status field = Enum (Claude's decision)"
- After summary, optional override gate: "Override any? (Select to change, or continue)" via multiSelect
- If overrides selected, present AskUserQuestion for each, then re-run finalization dispatch
- If no overrides, proceed to next steps

### Requirements update
- DISC-01 through DISC-04 will be rewritten in REQUIREMENTS.md to reflect:
  - DISC-01: Priority-based question flow (high vs low priority, user answers important ones)
  - DISC-02: Proposal-writer self-answers delegated questions from existing research (no researcher spawning)
  - DISC-03: Unselected categories and bulk-delegated questions auto-filled in finalization
  - DISC-04: Question batching (multi-question AskUserQuestion, flat priority sort, no category selection step)

### Claude's Discretion
- Exact heuristic for proposal-writer to classify questions as high vs low priority
- Wording of the batch delegation AskUserQuestion prompt
- How to serialize accumulated answers in the finalization dispatch prompt
- Whether to add priority to the existing `<question>` schema or create a new wrapper element
- Exact format of the override gate AskUserQuestion prompt
- How proposal-writer structures its "Rationale" field when self-answering (what constitutes sufficient justification)

</decisions>

<specifics>
## Specific Ideas

- The flow removes category selection entirely — ALL categories processed, priority handles what gets asked
- Questions are presented in a flat priority-sorted list, not grouped under category headers in the UX
- User only answers what matters (architecture, entity design, data flow) — mundane decisions (button text, labels) delegated
- "Expand deeper" is the granularity knob — users who want more control expand, users who want speed skip
- The single finalization dispatch is key to reducing LLM round-trips: initial decomposition + final write = 2 dispatches vs current N+1 (decomposition + per-category)
- Override gate after summary gives users a safety net without forcing review

</specifics>

<code_context>
## Existing Code Insights

### Reusable Assets
- `discuss.md.hbs`: Current discuss command — Steps 3-4 will be restructured, Step 5 summary updated. `allowed-tools` stays unchanged (only `Task(judo-proposal-writer)`)
- `judo-proposal-writer.md.hbs`: Already supports "Category gap analysis" mode with `<gap_questions>` XML. Needs `<priority>` field added to `<question>` schema and self-answer instructions
- `format_agent_decision.py`: SubagentStop hook with `--output-fields` — no changes needed (gap_questions field already registered)
- `context_files.py.hbs`: AGENT_CONTEXT mapping — proposal-writer already gets research artifacts (research.md, research/model.md, research/backend.md, research/frontend.md, design.md)
- `design-scaffold.md.hbs`: Design template with Category/Decision structure — add `**Source:**` field to Decision template

### Established Patterns
- Proposal-writer dispatch from discuss: Task prompt includes MODE, accumulated answers, context @-references
- `<gap_questions>` XML: `<category name="...">` with `<question>` children containing `<text>`, `<options>`, `<context>`, `<domain>` — add `<priority>` sibling element
- AskUserQuestion multi-question: supports 1-4 questions per call — discuss will use this for per-category batching
- Proposal-writer validator: checks for required fields in `<agent_result>` — no changes needed (gap_questions already handled)

### Integration Points
- `discuss.md.hbs` Step 3.5: Remove category selection AskUserQuestion entirely
- `discuss.md.hbs` Step 4: Restructure inner loop — sort by priority, batch high-priority by category (up to 4), then batch low-priority for delegation
- `discuss.md.hbs` Step 4 finalization: New all-in-one dispatch replacing per-category writes
- `discuss.md.hbs` Step 5: Update summary to show Claude decisions + override gate
- `judo-proposal-writer.md.hbs` Category Gap Analysis Mode: Add `<priority>` tag instructions and self-answer mode instructions
- `judo-proposal-writer.md.hbs` Output Schema: Add `<priority>` to `<question>` example in gap_questions XML
- `design-scaffold.md.hbs`: Add `**Source:**` field to Decision Template section
- `REQUIREMENTS.md`: Rewrite DISC-01 through DISC-04

</code_context>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 27-discuss-auto-research*
*Context gathered: 2026-03-03*
