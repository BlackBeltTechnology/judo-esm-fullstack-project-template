---
phase: quick-1
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
autonomous: true
must_haves:
  truths:
    - "Step 7 verifier prompt does NOT request gaps in agent_result format"
    - "Step 7 result parsing does NOT extract/store gaps from agent_result"
    - "Step 8 backpropagator prompt does NOT pass an explicit gap list"
    - "Step 8 re-verification matches the simplified Step 7 format (no gaps)"
    - "Verifier only returns status: pass/fail and artifacts in agent_result"
    - "Backpropagator relies on verification.md for gap details (injected automatically)"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"
      provides: "Fixed apply orchestrator with simplified verification flow"
      contains: "status: pass/fail"
  key_links:
    - from: "Step 7 (verification)"
      to: "Step 8 (backpropagation)"
      via: "status: fail triggers Step 8, no explicit gap data passed"
      pattern: "status: fail"
---

<objective>
Fix apply.md.hbs Steps 7 and 8 to simplify the verification-to-backpropagation data flow.

Purpose: The verifier writes detailed gaps to verification.md, which the backpropagator receives automatically via context injection. The orchestrator should not duplicate this by extracting/passing gaps through agent_result. It only needs status: pass/fail to decide whether to proceed to backpropagation.

Output: Updated apply.md.hbs with simplified verification flow.
</objective>

<execution_context>
@/home/botond/.claude/get-shit-done/workflows/execute-plan.md
@/home/botond/.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Simplify verification and backpropagation data flow in apply.md.hbs</name>
  <files>judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs</files>
  <action>
Edit apply.md.hbs to make four targeted changes. All changes are in Steps 7 and 8 (lines ~488-613).

**Change 1 - Step 7 verifier prompt (lines 500-505):**
Remove the line `- gaps: array of { criterion, reason, severity } for any failures` from the agent_result format block. The verifier prompt should request only:
```
When complete, output an <agent_result> XML element with:
- status: pass/fail
- artifacts: [verification.md path]
```

**Change 2 - Step 7 result parsing (lines 511-530):**
- For `status: fail` block: Remove the line "Store the `gaps` array from the verification result for use in Step 8."
- For `supervision_level` 1 display (lines 521-527): Replace the gap display that references criterion/reason/severity from agent_result with a simpler message that points to verification.md:
  ```
  Verification found gaps. See: judospec/changes/<change-id>/verification.md
  Proceeding to backpropagation (Step 8) to address gaps.
  ```
- Keep the structural flow: level 1 displays info then proceeds to Step 8, level 0 proceeds silently.

**Change 3 - Step 8 backpropagator prompt (lines 559-574):**
Replace the current prompt that includes explicit gap list with a simplified version. Remove:
- "Verification found the following gaps:" and the gap list placeholder
- The metadata sentence about context injection hook providing files

New backpropagator prompt should be:
```
Fix verification gaps for change: <change-id>

Analyze verification.md for gaps and:
1. Append a '## Gap Fixes (Retry <retry_count + 1>)' section to proposal.md
2. Add fix tasks to tasks.md with appropriate agent assignments

Output destination: judospec/changes/<change-id>/

When complete, output an <agent_result> XML element with:
- status: success/failure
- new_tasks: array of { id, subject, agent, blockedBy } for created fix tasks
```

Keep the note after the prompt about context injection being automatic (the one at lines 576-578 that says "The context injection hook automatically provides..."). This is useful guidance for the orchestrator. But remove any mention of specific files the hook provides -- just say context injection provides change context files automatically.

**Change 4 - Step 8 re-verification (lines 601-606):**
Update the re-verification parsing to match the simplified format. Currently line 605 says `If status: fail -> verification_gaps = new gaps from result`. Change to:
```
- If status: pass -> Break loop (success!)
- If status: fail -> Continue to next retry iteration
```
Remove any reference to extracting gaps from the re-verification result.

Also: At the top of Step 8's retry loop (line 557), the condition `while verification_gaps exist` should be changed to `while verification_status == fail` since we no longer track gaps as a variable.

**What NOT to change:**
- Do NOT change Step 7's supervision level check structure (the Check 1-4 priority order)
- Do NOT change Step 8's supervision level gating (level 3 skip, level 2 ask, level 0-1 auto)
- Do NOT change the MAX_RETRIES=3 or retry loop structure
- Do NOT change Steps 1-6, 9-10
- Do NOT change the four exit condition messages at the bottom of Step 8 (lines 615-649), except: the "Remaining gaps" display in the MAX_RETRIES exceeded message can reference verification.md instead of listing individual gaps
  </action>
  <verify>
Manually verify the file with these checks:
1. `grep -c "gaps:" apply.md.hbs` -- should find 0 occurrences of "gaps:" in Step 7's agent_result format (note: "gaps" may still appear in prose references like "verification gaps" which is fine)
2. `grep "criterion, reason, severity" apply.md.hbs` -- should return NO matches (this pattern only existed in the gap array format)
3. `grep "Store the .gaps. array" apply.md.hbs` -- should return NO matches
4. `grep "verification.md" apply.md.hbs` -- should find references in Steps 7 and 8
5. `grep "verification_status" apply.md.hbs` -- should find the new loop condition
6. The file should still have all 10 steps intact
  </verify>
  <done>
- Step 7 verifier prompt requests only status and artifacts (no gaps array)
- Step 7 result parsing does not extract or store gaps
- Step 7 supervision_level 1 display references verification.md instead of agent_result gaps
- Step 8 backpropagator prompt references verification.md instead of passing explicit gap list
- Step 8 re-verification does not extract gaps from result
- Step 8 retry loop condition uses verification_status instead of verification_gaps
- All other orchestrator logic unchanged
  </done>
</task>

</tasks>

<verification>
- File parses correctly as a Handlebars template (no syntax errors in the YAML frontmatter or markdown)
- All 10 steps remain present and properly numbered
- The word "gaps" no longer appears as a structured data field in agent_result formats
- The word "verification.md" appears as the canonical source for gap details
- The retry loop logic is internally consistent (condition, body, exit conditions all reference status not gaps)
</verification>

<success_criteria>
The orchestrator (apply.md.hbs) treats verification as a binary pass/fail signal, with verification.md as the single source of truth for gap details. No gap data flows through agent_result or orchestrator variables.
</success_criteria>

<output>
After completion, create `.planning/quick/1-fix-apply-md-hbs-step-7-to-read-verifica/1-SUMMARY.md`
</output>
