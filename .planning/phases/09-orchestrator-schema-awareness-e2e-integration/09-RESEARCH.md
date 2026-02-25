# Phase 9: Orchestrator Schema Awareness & E2E Integration - Research

**Researched:** 2026-02-13
**Domain:** Command template updates for XML-aware orchestration + E2E pipeline integration
**Confidence:** HIGH

## Summary

Phase 9 transforms three orchestrator commands (`apply.md.hbs`, `research.md.hbs`, `proposal.md.hbs`) from text-pattern-matching to structured-XML-field-consuming dispatchers. Each command's workflow steps are updated with inline, action-oriented instructions that specify exactly which XML fields to parse from each agent type and what to do with the parsed data. Simultaneously, `judo-e2e-testing` is wired into the apply pipeline as a new task type with a backend build pre-flight check, and E2E tasks are auto-detected when frontend changes are present.

All prerequisite infrastructure is complete: every agent now has a `## Output Schema` with role-specific XML fields (Phases 6-8), the `format-agent-decision.py` validator is generic and field-list-driven, and the `xml-rule.md` protocol reference is already loaded by all three commands. The work in this phase is entirely within the Handlebars template layer -- modifying three `.hbs` command files and potentially the `xml-rule.md` protocol reference. No Python hook changes, no new agent creation, no new template registration in `fullstack-project.yaml`.

The CONTEXT.md decisions are clear and specific: inline field references at each dispatch step (not grouped in a reference section), agents already know their contracts (no output field expectations in dispatch prompts -- reversing ORCH-02 from the original requirements), `<domain>` for completion tracking in research, `<proposal>` for summary display in proposal, cumulative wave progress tracking in apply, and E2E as a final wave with backend build pre-flight.

**Primary recommendation:** Split into 3 plans by command: (1) apply.md.hbs with E2E integration, (2) research.md.hbs with `<domain>` completion tracking, (3) proposal.md.hbs with `<proposal>` summary display. The apply command plan is the largest since it touches Steps 5-10 plus adds E2E support.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**E2E pipeline lifecycle:**
- E2E tests run as a **final wave** in the apply pipeline -- after implementation waves, but can run alongside integration tests if both are ready
- **Backend build pre-flight** required before E2E dispatch -- verify the backend builds and starts successfully (integration test pass NOT required)
- E2E failures **create fix tasks** via backpropagator -- same loop as integration test failures, not a hard quality gate
- E2E tasks are **auto-detected** by the orchestrator when frontend changes are detected -- proposal-writer does not need to explicitly include them

**Schema reference strategy:**
- Orchestrator commands use **inline action-oriented field references** -- each dispatch step says what to parse and what to do with it (e.g., "parse `<gaps>` from verifier, pass to backpropagator")
- **Agents already know their contract** -- dispatch prompts do NOT include expected output fields, agents use their own ## Output Schema
- research.md.hbs uses `<domain>` for **completion tracking only** -- counts which researchers have reported, no content extraction
- proposal.md.hbs uses `<proposal>` to **display summary to user** -- extract and show a clean overview of what's proposed

**Agent output presentation:**
- All agents show **key-field summaries** after completion (e.g., "backend-developer completed T-03, modified 2 files: Foo.java, Bar.java")
- Verifier output: **brief gap summary + reference to full verification report** -- not overly detailed inline, but enough to understand pass/fail
- Backpropagator output: **verdict + task count** (e.g., "FAIL -- 3 fix tasks created") -- no task detail listing
- **Cumulative wave progress tracking** -- show wave number, total task progress, per-wave file counts (e.g., "Wave 3 of 4 -- 8/12 tasks complete")

**Cross-command consistency:**
- **xml-rule.md defines the general XML consumption protocol** -- loaded by all commands, consistent approach
- **Each command owns the specifics** -- per-agent field usage instructions are inline in each command's own workflow, NOT in xml-rule.md
- Instructions are **inline at each dispatch step** -- "Step 6: dispatch backend-developer -> parse `<task_id>`, `<files_modified>` -> update wave tracker"
- NOT grouped in a reference section -- each step is self-contained with its agent output handling

### Claude's Discretion

- Whether xml-rule.md needs a brief "Adding agents to commands" guide note for extensibility
- Exact cumulative progress display format
- How auto-detection of frontend changes works (heuristic for deciding E2E is needed)

### Deferred Ideas (OUT OF SCOPE)

None -- discussion stayed within phase scope.
</user_constraints>

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Handlebars templates (.hbs) | N/A | Command definition files that generate Claude Code slash commands | Project's template layer; all command definitions are .hbs files |
| xml-rule.md.hbs | N/A | Shared XML delegation protocol reference loaded via `@` by all commands | Established in Phase 6; commands already load this via `@.claude/rules/xml-rule.md` |
| YAML frontmatter | N/A | Command metadata (tools, hooks, disallowedTools) | Claude Code command format standard |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Python 3 (inline) | 3.x | Bash inline Python for parsing tasks.md YAML and backend pre-flight | Already used in apply.md.hbs Steps 4 and 5 |
| fullstack-project.yaml | N/A | Template registration | No new templates in this phase -- existing command files modified in place |

### Alternatives Considered

None -- this phase modifies existing files within the established stack. No new libraries or tools needed.

## Architecture Patterns

### Recommended Structure

All work is in the same directory:
```
judo-esm-fullstack-project-template-root/src/main/resources/
└── .claude/
    ├── commands/judospec/
    │   ├── apply.md.hbs       # ORCH-01, ORCH-02, E2E-01, E2E-02, E2E-03
    │   ├── research.md.hbs    # ORCH-03
    │   └── proposal.md.hbs    # ORCH-04
    └── rules/
        └── xml-rule.md.hbs    # Optional extensibility note
```

### Pattern 1: Inline Action-Oriented Field Reference

**What:** Each dispatch step in a command specifies exactly which XML fields to parse from the agent's output and what action to take with them. No separate reference section.

**When to use:** Every agent dispatch step in all three commands.

**Example (apply Step 5 wave loop agent completion):**
```markdown
   d. Parse `<agent_result>` from the agent response:
      - Extract `<status>` to determine success/failure
      - Extract `<task_id>` to validate it matches the dispatched task
      - Extract `<files_modified>` to update the cumulative file tracker
      - If agent is judo-frontend-developer, extract `<components_affected>` to track frontend coverage

      Display agent summary:
      > backend-developer completed T-03, modified 2 files: Foo.java, Bar.java

   e. On SUCCESS:
      - TaskUpdate(taskId: <id>, status: "completed")
      ...
```

**Why this works:** The LLM orchestrator receives structured XML from each agent. By telling it exactly what to extract at each step, we avoid ambiguity. The LLM does not need to remember which fields each agent has -- the instruction is right there at the point of use.

**Source:** CONTEXT.md decision: "Instructions are inline at each dispatch step"

### Pattern 2: Cumulative Wave Progress Tracker

**What:** After each wave of tasks completes, the orchestrator displays a cumulative progress summary showing wave number, total task progress, and per-wave file counts.

**When to use:** In the apply command's wave loop (Step 5), after each batch of agents complete.

**Example display format:**
```
Wave 2 of 4 -- 5/12 tasks complete
  T-01: model-designer -- Customer entity created (2 model files)
  T-02: model-designer -- Order entity created (1 model file)
  T-FINALIZE: model-designer -- Model finalized, build passed
  T-03: backend-developer -- CreateCustomerImpl (2 files)
  T-04: frontend-developer -- CustomerForm hook (2 files, 1 component)
Files modified this wave: 4
Total files modified: 7
```

**When to use:** After each wave completes, not after each individual task.

### Pattern 3: E2E Backend Pre-Flight Check

**What:** Before dispatching E2E testing agents, verify the backend builds and starts successfully. This is a lightweight check -- not a full integration test pass, just build + start.

**When to use:** In apply command, after implementation tasks complete but before E2E agents are dispatched.

**Example implementation:**
```markdown
Before dispatching E2E tasks, run backend pre-flight:
1. Check that backend build succeeded (T-FINALIZE passed, or `./judo.sh build` exit 0)
2. Check that backend starts (`./judo.sh start` or verify Karaf is running)
3. If pre-flight fails: skip E2E tasks and report "E2E skipped: backend pre-flight failed"
4. If pre-flight passes: dispatch E2E tasks normally
```

### Pattern 4: E2E Auto-Detection Heuristic

**What:** The orchestrator automatically detects when E2E tests should run, without requiring the proposal-writer to explicitly include them.

**When to use:** In apply command's wave loop, after implementation waves complete.

**Recommended heuristic (Claude's Discretion):**
```
E2E auto-detection triggers when:
1. Frontend tasks exist in the task list (any task with agent: judo-frontend-developer)
   OR
2. Frontend files were modified (check <files_modified> from completed tasks for paths matching
   `application/frontend-react/**` or `application/e2e/**`)

If triggered AND no explicit E2E tasks exist in tasks.md:
- Create auto-generated E2E task via TaskCreate
- subject: "Auto-detected E2E tests for frontend changes"
- agent: judo-e2e-testing
- blockedBy: all frontend tasks + T-FINALIZE (if present)
```

**Why this heuristic:** Frontend changes are the primary trigger for E2E tests. Backend-only changes do not need E2E coverage. The orchestrator checks completed task output for frontend file paths as a second signal.

### Anti-Patterns to Avoid

- **Grouping field references in a lookup table section**: CONTEXT.md explicitly says "NOT grouped in a reference section." Each step is self-contained.
- **Including expected output fields in dispatch prompts**: CONTEXT.md says "Agents already know their contract." Dispatch prompts do NOT tell agents what XML to produce.
- **Parsing full agent_result text instead of specific fields**: Use field extraction at each step, not generic "parse agent_result" instructions.
- **Making E2E a hard quality gate**: E2E failures create fix tasks via the same backpropagation loop as other failures. They do not block completion.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| XML field reference tables | Centralized agent-schema lookup table in xml-rule.md | Inline field refs at each dispatch step | CONTEXT.md decision: each command owns specifics |
| E2E scheduling logic | Complex scheduling algorithm | Simple auto-detection heuristic based on frontend task presence | CONTEXT.md: auto-detected when frontend changes present |
| Backend pre-flight verification | Full integration test pass | Build + start check only | CONTEXT.md: integration test pass NOT required |
| Agent output format instructions | Expected fields in dispatch prompts | Agent's own ## Output Schema | CONTEXT.md: agents already know their contract |

**Key insight:** The orchestrator is an LLM (Claude) that cannot reliably do programmatic XML parsing. Inline, step-by-step "extract X, do Y with it" instructions work far better than reference tables or complex parsing logic.

## Common Pitfalls

### Pitfall 1: ORCH-02 Conflict with CONTEXT.md

**What goes wrong:** The original ORCH-02 requirement says "Agent dispatch prompts in apply command include expected output fields so agents know their XML contract." CONTEXT.md explicitly decided the opposite: "Agents already know their contract -- dispatch prompts do NOT include expected output fields."

**Why it happens:** ORCH-02 was written before the user made schema reference strategy decisions.

**How to avoid:** ORCH-02 must be reinterpreted or updated. The agents already have `## Output Schema` sections from Phases 6-8. The dispatch prompts should NOT repeat those field lists. Instead, ORCH-02's intent (agents know their contract) is already satisfied by the existing `## Output Schema` sections. The requirement should be marked as "satisfied by Phase 6-8" or reworded.

**Warning signs:** Dispatch prompts in apply.md.hbs that list "output an <agent_result> with: - task_id, - files_modified, - ..." -- this duplicates agent documentation and creates drift.

### Pitfall 2: Verifier Status vs Pass/Fail Confusion

**What goes wrong:** The current apply.md.hbs Step 7 dispatch prompt says "output an <agent_result> XML element with: - status: pass/fail" but the verifier's actual `<status>` element uses `complete/error/blocked` (standard across all agents). The pass/fail signal comes from presence/absence of `<gaps>`.

**Why it happens:** apply.md.hbs was written before Phase 7 established the verifier's actual Output Schema.

**How to avoid:** Update Step 7 to parse `<gaps>` for pass/fail detection instead of relying on the status field text. Use the Phase 7 convention: gap absence = pass.

**Warning signs:** Any reference to `status: pass` or `status: fail` in the verifier dispatch -- these are not valid status values.

### Pitfall 3: Backpropagator Dispatch Prompt Still Requesting Prose-Format new_tasks

**What goes wrong:** The current apply.md.hbs Step 8 dispatch prompt says "output an <agent_result> XML element with: - new_tasks: array of { id, subject, agent, blockedBy }." This is a prose description of what new_tasks should contain. The backpropagator now has structured XML with `<verdict>`, `<task_count>`, and `<new_tasks>` with child elements (`<id>`, `<description>`, `<severity>`, `<agent>`, `<source>`).

**Why it happens:** apply.md.hbs was written before Phase 8 gave the backpropagator its structured XML.

**How to avoid:** Update Step 8 to parse `<verdict>` for pass/fail, `<task_count>` for expected count, and iterate `<new_tasks>` child `<task>` elements for TaskCreate. Remove the prose-format request from the dispatch prompt.

**Warning signs:** Dispatch prompts that describe agent output format instead of referencing the agent's own schema.

### Pitfall 4: Forgetting to Remove Output Format Instructions from Dispatch Prompts

**What goes wrong:** The current dispatch prompts in apply.md.hbs tell agents what XML to output: "When complete, output an <agent_result> XML element with: - status: success or failure - artifacts: list of files - summary: brief description." With CONTEXT.md's decision that agents already know their contract, these instructions should be removed or simplified.

**Why it happens:** The dispatch prompts were written before agents had `## Output Schema` sections.

**How to avoid:** Simplify dispatch prompts to focus on the task, not the output format. The agent already knows its XML contract from its own template's `## Output Schema` section.

**Warning signs:** Dispatch prompts with "When complete, output an <agent_result> XML element with:" followed by field lists.

### Pitfall 5: E2E Tasks Without Backend Pre-Flight Gate

**What goes wrong:** E2E tests are dispatched without verifying the backend builds and starts. Tests fail with infrastructure errors rather than test failures.

**Why it happens:** E2E tasks look like any other task to the wave loop. Without explicit pre-flight logic, they get dispatched as soon as their dependencies are met.

**How to avoid:** Add explicit pre-flight logic in the wave loop: when the next unblocked task has `agent: judo-e2e-testing`, run backend pre-flight check first. If pre-flight fails, mark E2E tasks as failed with reason "Backend pre-flight failed."

**Warning signs:** E2E agent returning `status: error` with "Backend must be running" -- the orchestrator should have caught this before dispatch.

### Pitfall 6: Cumulative Progress Tracker Using Raw File Counts from XML

**What goes wrong:** The orchestrator tries to sum `<files_modified>` counts across waves by counting `<file>` child elements. LLMs are unreliable at counting XML elements.

**Why it happens:** Expecting programmatic precision from the LLM.

**How to avoid:** Track file counts incrementally in prose. After each agent completes, note "N files" from a quick count of the `<file>` elements listed. The LLM can handle small counts (1-5 files per agent) but should not be asked to sum across many agents. Instead, maintain a running list and report the total at the end.

**Warning signs:** Instructions asking the LLM to "count the total number of files across all waves" or "sum up files_modified from all agents."

## Code Examples

### Example 1: Apply Wave Loop with Inline Field Parsing (Step 5)

Current pattern (generic, no XML field awareness):
```markdown
   c. Spawn agent via Task tool:
      "Execute task: <subject>
       Agent: <agent-name>
       Task ID: <original T-id from tasks.md>
       <task description>
       When complete, output an <agent_result> XML element with:
       - status: success or failure
       - artifacts: list of files
       - summary: brief description"

   d. Parse <agent_result> from the agent response
   e. On SUCCESS: TaskUpdate(taskId: <id>, status: "completed")
```

Updated pattern (inline field-aware, no output instructions):
```markdown
   c. Spawn agent via Task tool:
      "Execute task: <subject>
       Agent: <agent-name>
       Task ID: <original T-id from tasks.md>
       <task description>"

      The inject-change-context.py hook automatically prepends @path references.
      Do NOT manually add these references.
      Do NOT include output format instructions -- agents know their own XML contract.

   d. Parse `<agent_result>` from the agent response:
      - Extract `<status>`: must be `complete`, `error`, or `blocked`
      - Extract `<task_id>`: validate it matches the dispatched task's T-id
      - Extract `<files_modified>`: note file count and names for wave progress
      - If agent is judo-frontend-developer: extract `<components_affected>` for coverage tracking
      - If agent is judo-model-designer: extract `<affected_models>` for finalize tracking

      Display key-field summary:
      > <agent-name> completed <task-id>, modified N files: <file1>, <file2>

   e. On SUCCESS (status == "complete"):
      - TaskUpdate(taskId: <id>, status: "completed")
      - Add files from `<files_modified>` to cumulative file tracker
      ...

   f. On FAILURE (status == "error"):
      - Log the failure reason from `<reason>`
      - CASCADE FAIL dependent tasks
      ...
```

### Example 2: Research Command with Domain Completion Tracking (Step 7)

Current pattern:
```markdown
Wait for all spawned researchers to complete. Parse each `<agent_result>` XML
to track completions and failures.
```

Updated pattern:
```markdown
Wait for all spawned researchers to complete. Parse each `<agent_result>` XML:

For each completed researcher:
  - Extract `<domain>` to identify which domain reported (model, backend, or frontend)
  - Extract `<status>` to determine success/failure
  - Track: domains_completed = list of `<domain>` values from successful researchers

Completion check: Compare domains_completed against domains_dispatched.
  - If all dispatched domains are in domains_completed: all researchers finished
  - If a domain is missing: that researcher failed -- note in partial failures

Display domain completion status:
> Researchers complete: [model, backend] reported (frontend failed)
```

### Example 3: Proposal Command with Proposal Summary Display (Step 5)

Current pattern:
```markdown
Replace `<change-id>` with the actual change ID. Extract the approach summary
and task count from the `<agent_result>` XML returned by the proposal-writer.
```

Updated pattern:
```markdown
Parse `<agent_result>` from the proposal-writer:
  - Extract `<status>` to determine success/failure
  - Extract `<proposal>` to get the proposal.md path for display
  - Extract `<reason>` for approach summary and task count

Display:
  Proposal Summary:
    Path: <value from `<proposal>`>
    Details: <value from `<reason>`>
```

### Example 4: Verifier Output Handling in Apply (Step 7)

Current pattern (wrong status values):
```markdown
   - If `status: pass`: Log verification passed
   - If `status: fail`: Proceed to backpropagation
```

Updated pattern (using Phase 7 gap convention):
```markdown
Parse `<agent_result>` from the verifier:
  - Extract `<status>`: must be `complete`, `error`, or `blocked`
  - If status is `error` or `blocked`: report the error and skip backpropagation
  - If status is `complete`: check for `<gaps>` element
    - If `<gaps>` is ABSENT: verification PASSED -- all criteria met
      Display: "Verification PASSED: <reason>"
      Reference: judospec/changes/<change-id>/verification.md
    - If `<gaps>` is PRESENT: verification FAILED
      Extract gap count from number of `<gap>` child elements
      Display brief gap summary:
      > Verification found N gaps. See: judospec/changes/<change-id>/verification.md
      > Gap 1: <description> (severity: <critical|minor>)
      Proceed to Step 8 (backpropagation)
```

### Example 5: Backpropagator Output Handling in Apply (Step 8)

Current pattern (prose-format new_tasks):
```markdown
   2. Parse <agent_result> from the backpropagator response:
      - If success: Parse new_tasks array from the result.
   3. Create new TaskCreate entries for fix tasks
```

Updated pattern (structured XML):
```markdown
   2. Parse `<agent_result>` from the backpropagator:
      - Extract `<status>`: must be `complete` or `error`
      - If status is `error`: break loop, escalate to user
      - Extract `<verdict>`: `pass` or `fail`
        - If verdict is `pass`: verification gaps resolved, break loop (success)
      - Extract `<task_count>`: number of fix tasks created
      - Extract `<new_tasks>`: iterate `<task>` child elements

      Display: "FAIL -- <task_count> fix tasks created"

   3. For each `<task>` in `<new_tasks>`:
      - Read `<id>`, `<description>`, `<agent>`, `<severity>`, `<source>`
      - Call TaskCreate with:
        - subject: value from `<description>`
        - description: "Fix task (severity: <severity>). Agent: <agent>. Source: <source>"
        - activeForm: derived from description
      - Add to ID mapping table: { "<id>": "<new-session-id>" }
```

### Example 6: E2E Auto-Detection and Pre-Flight

```markdown
### Step 5b: E2E Auto-Detection (after wave loop exit)

After the wave loop completes (all implementation tasks done), check if E2E testing is needed:

1. **Check for explicit E2E tasks:** If tasks.md already contains tasks with
   `agent: judo-e2e-testing`, they were handled in the wave loop. Skip auto-detection.

2. **Check for frontend changes:** Scan completed task results for evidence of frontend work:
   - Any task with `agent: judo-frontend-developer` that completed successfully, OR
   - Any task's `<files_modified>` containing paths matching `application/frontend-react/**`

3. **If frontend changes detected AND no explicit E2E tasks:**
   Create auto-detected E2E task:
   ```
   TaskCreate:
     subject: "Auto-detected E2E tests for frontend changes"
     description: "Agent: judo-e2e-testing. Frontend changes detected -- running E2E validation."
     activeForm: "Running E2E tests"
   ```

4. **Backend pre-flight check** (before dispatching E2E):
   ```bash
   # Verify backend builds and starts
   ./judo.sh build 2>&1 | tail -5
   echo "BUILD_EXIT=$?"
   ```
   - If build fails: mark E2E task as failed with reason "Backend pre-flight failed"
   - If build passes: check backend is running (or start it)
   ```bash
   ./judo.sh start 2>&1 | tail -5
   echo "START_EXIT=$?"
   ```
   - If start fails: mark E2E task as failed with reason "Backend start failed"
   - If both pass: dispatch E2E agent normally via Task

5. **E2E task dispatch:** Same pattern as other wave loop tasks, but with
   backend pre-flight gate. Parse `<agent_result>` from E2E agent:
   - Extract `<test_results>` for pass/fail/skip counts
   - Extract `<failures>` count
   - Extract `<components_tested>` for coverage summary
   - If failures > 0: E2E failures create fix tasks via backpropagation (same loop)
```

### Example 7: Cumulative Wave Progress Display

```markdown
After each wave of dispatched tasks completes, display cumulative progress:

```
============================================================
Wave <N> of <estimated-total> -- <completed>/<total> tasks complete
============================================================

Completed this wave:
  <task-id>: <agent> -- <reason> (<file-count> files)
  <task-id>: <agent> -- <reason> (<file-count> files)

Files modified this wave: <count>
Total files modified: <running-total>
============================================================
```

Update wave count:
- Wave 1: first batch of unblocked tasks
- Wave N+1: next batch after Wave N completes
- Estimated total waves: calculated from task dependency depth (Claude's Discretion -- rough estimate is fine)
```

### Example 8: Git Manager Output in Apply Step 9

Current pattern:
```markdown
   3. Parse `<agent_result>` from the git-manager response:
      - Success: Note the commit hash in the summary for Step 10.
      - Failure: Warn the user
```

Updated pattern:
```markdown
   3. Parse `<agent_result>` from the git-manager:
      - Extract `<status>`: `complete`, `blocked`, or `error`
      - If status is `complete`:
        - Extract `<commit>` sub-elements:
          - `<hash>`: store for completion summary
          - `<branch>`: store for completion summary
          - `<files_committed>`: store for completion summary
          - `<message>`: store for completion summary
      - If status is `blocked` or `error`:
        - Extract `<reason>`: display to user
        - Suggest manual commit
```

## Detailed Change Analysis Per Command

### apply.md.hbs Changes

This is the largest change. The following steps need updates:

| Step | Current State | Phase 9 Change |
|------|---------------|----------------|
| Step 5 (wave loop) | Generic `<agent_result>` parsing, dispatch prompts include output format | Inline field parsing per agent type, remove output format from dispatch, add wave progress display |
| Step 5 (new) | No E2E awareness | Add E2E auto-detection + backend pre-flight check (Step 5b) |
| Step 6 (model finalize) | Generic `<agent_result>` parsing | Inline field parsing for `<task_id>`, `<files_modified>`, `<affected_models>` |
| Step 7 (verification) | Parses `status: pass/fail` (wrong values) | Parse `<gaps>` absence/presence for pass/fail, display gap summary |
| Step 8 (backpropagation) | Requests prose-format new_tasks | Parse `<verdict>`, `<task_count>`, structured `<new_tasks>` |
| Step 9 (git commit) | Generic success/failure | Parse `<commit>` sub-elements for summary |
| Step 10 (summary) | Generic counts | Enhanced with per-agent field data, wave counts, E2E results |

**New content to add:**
- E2E auto-detection logic (Step 5b or integrated into Step 5)
- Backend pre-flight check before E2E dispatch
- Cumulative wave progress display format
- Key-field summary format per agent type

**Content to remove/simplify:**
- Output format instructions from all dispatch prompts ("When complete, output an <agent_result> XML element with: ...")
- `status: pass/fail` references in verifier handling
- Prose-format new_tasks request in backpropagator handling

### research.md.hbs Changes

Smaller change focused on Step 7 and Step 9:

| Step | Current State | Phase 9 Change |
|------|---------------|----------------|
| Step 7 (researchers) | "Parse each `<agent_result>` XML to track completions and failures" | Parse `<domain>` field for completion tracking, display domain list |
| Step 8 (summarizer) | Parse status and artifact path | Parse `<domains_synthesized>` for cross-domain coverage |
| Step 9 (summary) | Static domain display format | Dynamic domain list from `<domain>` values |

### proposal.md.hbs Changes

Smallest change focused on Step 4 and Step 5:

| Step | Current State | Phase 9 Change |
|------|---------------|----------------|
| Step 4 (spawn) | Generic dispatch | No change to dispatch (agent knows its contract) |
| Step 5 (summary) | Extract approach summary and task count from text | Parse `<proposal>` path for display |

## ORCH-02 Requirement Resolution

ORCH-02 as originally written says: "Agent dispatch prompts in apply command include expected output fields so agents know their XML contract."

CONTEXT.md explicitly decided the opposite: "Agents already know their contract -- dispatch prompts do NOT include expected output fields."

**Resolution:** ORCH-02 is satisfied by a different mechanism than originally envisioned. The intent (agents know their contract) is already met by Phases 6-8 which gave every agent a `## Output Schema` section. The requirement should be reworded to: "Agents know their XML contract via `## Output Schema` sections (Phases 6-8). Dispatch prompts focus on the task, not the output format."

This should be updated in REQUIREMENTS.md as part of Phase 9 execution.

## E2E-02 Requirement Status

E2E-02 says: "Proposal writer knows `judo-e2e-testing` agent exists and can include E2E test tasks in proposals."

**Current state:** Already partially satisfied. The proposal-writer's `## Tasks Format` section already lists `judo-e2e-testing` as a valid agent assignment (line 127 of judo-proposal-writer.md.hbs) and includes it in the T-FINALIZE wiring rules (line 144). This means the proposal-writer CAN already include E2E tasks in proposals.

However, CONTEXT.md also says "E2E tasks are auto-detected by the orchestrator when frontend changes are detected -- proposal-writer does not need to explicitly include them." This means E2E-02 is satisfied whether the proposal-writer includes them or not -- the orchestrator auto-generates them.

No changes needed to the proposal-writer agent for E2E-02.

## Open Questions

1. **Wave total estimation accuracy**
   - What we know: The orchestrator needs to display "Wave N of M" but M is not known upfront -- it depends on how many dependency levels exist in the task graph
   - What's unclear: Should M be an estimate (from initial task analysis) or should the display just show "Wave N" without a total?
   - Recommendation: Show "Wave N" without an estimated total if accurate calculation is complex. Alternatively, calculate the depth of the dependency DAG from tasks.md at parse time and use that as the estimate. The LLM can count dependency levels from the parsed YAML.

2. **Backend pre-flight: ./judo.sh build vs ./judo.sh start**
   - What we know: E2E tests require the backend to be running. The pre-flight check must verify build + start.
   - What's unclear: Whether the build step is redundant if T-FINALIZE already passed (which includes `./judo.sh build`). Also whether the orchestrator should run `./judo.sh start` or just check if the backend is already running.
   - Recommendation: If T-FINALIZE passed, skip the build step in pre-flight (it already built). Only check/start the backend. If T-FINALIZE was skipped (no model changes), run full build + start.

3. **Should xml-rule.md get an extensibility note?**
   - What we know: CONTEXT.md lists this as Claude's Discretion
   - What's unclear: Whether a brief "Adding agents to commands" guide is useful or premature
   - Recommendation: Add a brief 3-4 line note at the end of xml-rule.md explaining the pattern: "When adding a new agent to a command workflow, add inline field parsing at the dispatch step where the agent is spawned. Do not add agent-specific sections to this protocol -- each command owns its agent-specific handling." This costs nothing and prevents future confusion.

4. **E2E auto-detection: what if model-only changes trigger frontend regeneration?**
   - What we know: Model changes trigger `./judo.sh build` which regenerates frontend code. This might mean frontend changes exist even without explicit frontend tasks.
   - What's unclear: Whether auto-detection should check git diff for frontend file changes (which would catch regenerated files) or only check task agent types
   - Recommendation: Keep it simple -- only check for `agent: judo-frontend-developer` tasks or explicit `application/frontend-react/**` in `<files_modified>`. Regenerated frontend code from model changes is not "custom frontend work" and does not need E2E coverage of custom components.

## Recommended Plan Structure

Based on the scope analysis, recommend 3 plans:

**Plan 09-01: Apply Command Schema Awareness + E2E Integration**
- Largest plan -- touches Steps 5, 5b (new), 6, 7, 8, 9, 10
- Adds E2E auto-detection and backend pre-flight
- Adds cumulative wave progress tracking
- Updates all dispatch/parse sections with inline field references
- Removes output format instructions from dispatch prompts
- Adds key-field summaries after each agent completion
- Updates REQUIREMENTS.md for ORCH-02 reinterpretation

**Plan 09-02: Research Command Domain Tracking**
- Small plan -- updates Steps 7, 8, and 9
- Adds `<domain>` field parsing for completion tracking
- Adds `<domains_synthesized>` parsing for summary
- Updates summary display to use domain data

**Plan 09-03: Proposal Command Summary Display + xml-rule.md Extensibility Note**
- Smallest plan -- updates Step 5
- Adds `<proposal>` path extraction for display
- Optionally adds extensibility note to xml-rule.md

## Sources

### Primary (HIGH confidence)

- All three command .hbs files verified in codebase (apply, research, proposal)
- All 14 agent .hbs files verified -- Output Schema sections confirmed
- xml-rule.md.hbs verified -- protocol reference content confirmed
- CONTEXT.md decisions -- authoritative user decisions (read in full)
- REQUIREMENTS.md -- all 7 requirements (ORCH-01 through E2E-03) verified
- ROADMAP.md Phase 9 section -- success criteria verified
- state.md -- agent tool matrix and command dispatch patterns verified
- Phase 8 RESEARCH.md -- orchestrator-agent interaction analysis reused

### Secondary (MEDIUM confidence)

- Phase 7 and 8 SUMMARYs -- pattern context for plan structure

### Tertiary (LOW confidence)

- None -- all findings from direct codebase verification

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- identical to Phases 6-8, no new tools
- Architecture: HIGH -- all current dispatch patterns verified, inline field references are straightforward template edits
- Pitfalls: HIGH -- derived from actual current-vs-required analysis of command templates
- E2E integration: HIGH -- agent already exists with full schema, auto-detection heuristic is simple, pre-flight logic is standard
- ORCH-02 resolution: HIGH -- CONTEXT.md decision is unambiguous, conflict with original requirement is clear

**Research date:** 2026-02-13
**Valid until:** Indefinite -- this is internal project documentation, not external dependency
