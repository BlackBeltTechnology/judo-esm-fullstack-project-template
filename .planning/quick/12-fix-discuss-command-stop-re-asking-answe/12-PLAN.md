---
phase: quick-12
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs
autonomous: true
requirements: [QUICK-12]
must_haves:
  truths:
    - "Re-running /judospec:discuss does not re-ask questions already answered in design.md"
    - "Proposal-writer receives existing design.md decisions as context before generating gap questions"
    - "Gap analysis prompts explicitly instruct proposal-writer to generate ONLY new questions"
    - "Priority definitions (high = big impact, low = minor impact) are included in dispatch prompts"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs"
      provides: "Fixed discuss command with no-re-ask behavior and priority definitions"
      contains: "Priority Definitions"
  key_links:
    - from: "Step 3.3 dispatch prompts"
      to: "design.md existing decisions"
      via: "Read + serialize before dispatch"
      pattern: "design\\.md"
---

<objective>
Fix the /judospec:discuss command so that re-running it does not re-ask questions already answered in design.md. Add existing design decisions as context to all proposal-writer dispatch prompts, add explicit no-re-ask instructions, and include priority definitions (high = architecture/data model/core behavior impact, low = cosmetic/naming/minor details).

Purpose: Prevent frustrating UX where users must re-answer the same design questions every time they re-run discuss. Ensure priority classification is well-defined rather than left ambiguous.
Output: Updated discuss.md.hbs with all 4 fixes applied.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Add design.md pre-read, no-re-ask instructions, and priority definitions to all dispatch prompts</name>
  <files>judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs</files>
  <action>
Make the following targeted edits to discuss.md.hbs:

**Edit A -- Add Priority Definitions section (insert before Step 3, around line 143):**

Add a new section "### Priority Definitions" that defines:
- **High priority**: Decisions that CASCADE through JUDO's generation pipeline or are hard to reverse. The JUDO platform generates backend SDK, REST endpoints, AND React frontend from a single ESM model -- so model-level decisions (entity shape, relation cardinality, Transfer Object structure, operation signatures) propagate to hundreds of generated files. Also high: decisions affecting shared UI patterns used across many views (card layouts, table column sets, theming strategy), access/security boundaries (ActorType permissions, Access links), and architectural patterns (interceptor strategy, hook registration approach). Wrong = regenerate and rework across layers.
- **Low priority**: Decisions that are LOCALIZED and easily changed without regeneration. Examples: a single button's label, one tooltip text, a specific i18n translation key value, one field's placeholder, a single hook's internal logic, one page's `.generator-ignore` entry, cosmetic spacing in one form. These live in `src/custom/` or single config files and can be tweaked anytime with minimal effort.

State that these definitions must be included in all gap analysis dispatch prompts so the proposal-writer classifies questions correctly.

**Edit B -- Add Step 3.2b: Read existing design decisions (insert between current 3.2 and 3.3, around line 159):**

Add a new sub-step "3.2b. Load existing design decisions:" that:
1. Uses Read tool to check if `judospec/changes/<change-id>/design.md` exists
2. If it exists, reads the file and serializes all existing `#### Decision:` entries into a markdown block stored as `existing_decisions`
3. If it does not exist, sets `existing_decisions` to empty string
4. Notes this block will be injected into all subsequent dispatch prompts

**Edit C -- Update Step 3.3 pre-proposal mode Task prompt (lines 164-177):**

After the line "Do NOT call AskUserQuestion. Return all questions in <gap_questions> XML.", add:

```
Do NOT create proposal.md or tasks.md. Write accumulated decisions to design.md.

**Priority Definitions (use these to classify each question):**
- High priority: Cascades through JUDO generation pipeline or hard to reverse. Model-level (entity shape, relations, TOs, operations) propagates to backend SDK + REST + React. Also: shared UI patterns across views, access/security boundaries, architectural patterns. Wrong = rework across layers.
- Low priority: Localized, no regeneration needed. Single button label, one tooltip, one i18n value, one hook's internal logic, cosmetic spacing in one form. Lives in src/custom/ or single config files. Tweakable anytime.

{IF existing_decisions is not empty:}
**Existing Design Decisions (already settled -- do NOT re-ask these):**
{existing_decisions}

Generate ONLY new questions not already covered by the existing decisions above.
{END IF}
```

Remove the separate "Do NOT create proposal.md or tasks.md. Write accumulated decisions to design.md." line that currently exists at line 174 since it's now included in the block above.

**Edit D -- Update Step 3.3 post-proposal mode Task prompt (lines 179-192):**

After the line "Do NOT resolve gaps yourself. Do NOT call AskUserQuestion. Return all questions in <gap_questions> XML.", add:

```
Write accumulated decisions to design.md.

**Priority Definitions (use these to classify each question):**
- High priority: Cascades through JUDO generation pipeline or hard to reverse. Model-level (entity shape, relations, TOs, operations) propagates to backend SDK + REST + React. Also: shared UI patterns across views, access/security boundaries, architectural patterns. Wrong = rework across layers.
- Low priority: Localized, no regeneration needed. Single button label, one tooltip, one i18n value, one hook's internal logic, cosmetic spacing in one form. Lives in src/custom/ or single config files. Tweakable anytime.

{IF existing_decisions is not empty:}
**Existing Design Decisions (already settled -- do NOT re-ask these):**
{existing_decisions}

Generate ONLY new questions not already covered by the existing decisions above. Scan for GAP markers that are NOT already resolved by existing decisions.
{END IF}
```

Remove the separate "Write accumulated decisions to design.md." line that currently exists at line 189 since it's now included in the block above.

**Edit E -- Update Step 4.2 expand deeper dispatch (lines 275-290):**

The existing prompt already has "Do NOT re-ask any question whose answer is already provided above." which covers accumulated_answers. But it does NOT include existing design.md decisions from prior sessions. Add after the accumulated answers block and before the "Go deeper" instruction:

```
{IF existing_decisions is not empty:}
**Prior session decisions from design.md (also settled -- do NOT re-ask):**
{existing_decisions}
{END IF}
```

Also add the priority definitions block to this dispatch prompt (same as Edits C/D) so expanded questions are also correctly classified.

**Important implementation notes:**
- Use Handlebars-style pseudocode for the conditionals (the file is .hbs but the conditionals here are orchestrator instructions, not Handlebars -- they are plain markdown instructions the orchestrator follows at runtime)
- Keep the existing structure and formatting style of the file
- Do not modify any other steps (Steps 1, 2, 4.1, 4.3, 4.4, 4b, 5)
- The `existing_decisions` variable is an orchestrator-level concept (the orchestrator reads design.md and serializes it), not a Handlebars template variable
  </action>
  <verify>
    <automated>grep -c "Priority Definitions" "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs" | grep -q "[3-9]" && grep -c "existing_decisions" "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs" | grep -q "[4-9]" && grep -c "do NOT re-ask" "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/discuss.md.hbs" | grep -q "[3-9]" && echo "PASS: All 4 fixes present" || echo "FAIL: Missing expected patterns"</automated>
  </verify>
  <done>
    - "Priority Definitions" section exists with high=big impact and low=minor impact definitions
    - Step 3.2b reads existing design.md decisions before dispatching
    - Pre-proposal mode dispatch prompt (Step 3.3) includes existing decisions, no-re-ask instruction, and priority definitions
    - Post-proposal mode dispatch prompt (Step 3.3) includes existing decisions, no-re-ask instruction, and priority definitions
    - Expand deeper dispatch prompt (Step 4.2) includes existing design.md decisions and priority definitions
    - All other steps remain unchanged
  </done>
</task>

</tasks>

<verification>
1. The file parses correctly (no broken Handlebars syntax): `grep -c '{{' discuss.md.hbs` should return the same count as before (no new Handlebars expressions added/removed)
2. "Priority Definitions" appears at least 3 times (section header + in pre-proposal prompt + in post-proposal prompt + in expand deeper prompt)
3. "existing_decisions" appears at least 4 times (definition step + pre-proposal + post-proposal + expand deeper)
4. "do NOT re-ask" appears at least 3 times (pre-proposal + post-proposal + expand deeper, which already had one)
5. No steps other than 3.2b (new), 3.3, and 4.2 were modified
</verification>

<success_criteria>
- Re-running /judospec:discuss will pass existing design.md decisions to the proposal-writer, preventing re-asked questions
- Priority definitions are based on blast radius (many files/hard to change = high, localized/easy to change = low) not domain type
- All three dispatch prompts (pre-proposal, post-proposal, expand deeper) include the fixes
- The discuss command's overall flow and structure remain intact
</success_criteria>

<output>
After completion, create `.planning/quick/12-fix-discuss-command-stop-re-asking-answe/12-SUMMARY.md`
</output>
