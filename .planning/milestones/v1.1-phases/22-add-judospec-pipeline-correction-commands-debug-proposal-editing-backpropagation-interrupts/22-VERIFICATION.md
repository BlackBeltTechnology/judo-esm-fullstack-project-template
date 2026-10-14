---
phase: 22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts
verified: 2026-02-24T15:30:00Z
status: passed
score: 25/25 must-haves verified
re_verification: false
---

# Phase 22: Pipeline Correction Commands Verification Report

**Phase Goal:** Enable pipeline error recovery and mid-flight correction: a new `/judospec:discuss` command for interactive design Q&A (pre-proposal and post-proposal modes), enhanced apply with backpropagation-on-resume for interrupted executions, and template scaffolding for all proposal output files

**Verified:** 2026-02-24T15:30:00Z
**Status:** PASSED
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

All 25 truths from the 5 plans verified against the actual codebase.

#### Plan 22-01: Template Scaffolding

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | template_manager.py MANIFEST has 'proposal' entry with outputs for proposal.md, design.md, tasks.md | ✓ VERIFIED | Lines 89-122: proposal entry with 3 outputs (proposal-scaffold.md, design-scaffold.md, tasks-scaffold.md) |
| 2 | template_manager.py MANIFEST has 'discuss' entry with output for design.md only | ✓ VERIFIED | Lines 123-142: discuss entry with 1 output (design-scaffold.md) |
| 3 | Three new scaffold templates exist in .claude/templates/ with FILL markers | ✓ VERIFIED | All 3 templates exist with 5 total FILL markers (3 in proposal, 1 in design, 1 in tasks) |
| 4 | templating-rule.md documents both FILL markers and GAP markers with clear distinction | ✓ VERIFIED | Lines 57-85: GAP Markers section with FILL vs GAP distinction table |
| 5 | All new templates are registered in fullstack-project.yaml with shouldGenerateAgentCli condition | ✓ VERIFIED | Lines 965-979: 3 template registrations with shouldGenerateAgentCli() |

#### Plan 22-02: Agent Updates

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 6 | Proposal writer agent instructions enforce 'never assume' behavior with inline GAP markers for unresolved decisions | ✓ VERIFIED | Lines 60-90 in judo-proposal-writer.md.hbs: Gap Marker Protocol section with "CRITICAL: Never assume" |
| 7 | Proposal writer guard allows writing to design.md in addition to proposal.md, tasks.md, spec.md | ✓ VERIFIED | Line 31: ALLOWED_SUFFIXES includes "design.md" |
| 8 | inject_change_context.py includes design.md in CONTEXT_FILES between research files and proposal.md | ✓ VERIFIED | Line 36: "design.md" in pipeline order after research files |
| 9 | Backpropagator agent has insert + rewrite power for pending tasks (not just append-only) | ✓ VERIFIED | Lines 53-71: Mode 2 (Issue Correction) with read-then-rewrite for pending tasks |

#### Plan 22-03: Discuss Command

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 10 | judospec:discuss command exists with pre-proposal and post-proposal operating modes | ✓ VERIFIED | discuss.md.hbs Lines 125-126, 172, 216: both modes documented |
| 11 | Pre-proposal mode scaffolds design.md and dispatches proposal writer to fill Q&A pairs only | ✓ VERIFIED | Lines 128-172: scaffold via template_manager --command discuss, dispatch with MODE: Design Q&A only |
| 12 | Post-proposal mode scans for GAP markers and dispatches proposal writer to fill them interactively then regenerate tasks.md | ✓ VERIFIED | Lines 203-216: MODE: Gap resolution with scan/fill/regenerate |
| 13 | discuss command uses standard 3-step change ID resolution | ✓ VERIFIED | Line 98: @.claude/rules/arg-resolution.md reference |
| 14 | discuss command dispatches only judo-proposal-writer (no new agents) | ✓ VERIFIED | Line 6 frontmatter: Task(judo-proposal-writer) only |
| 15 | discuss command is registered in fullstack-project.yaml | ✓ VERIFIED | Lines 1005-1007: discuss.md.hbs registration |

#### Plan 22-04: Apply Backpropagation-on-Resume

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 16 | Apply Step 4b has a third option: 'Describe an issue' alongside existing Continue and Start fresh | ✓ VERIFIED | Lines 222-229: third option with "Describe an issue" label |
| 17 | Describing an issue dispatches judo-change-backpropagator in Mode 2 (insert + rewrite) | ✓ VERIFIED | Line 324: "Issue reported by user (Mode 2: Issue Correction)" dispatch |
| 18 | After backpropagation-on-resume, apply continues execution from the fix point with updated tasks | ✓ VERIFIED | Lines 299-355: Step 4e routes to 4c (fresh apply) after backpropagation |
| 19 | Completed tasks are explicitly preserved in the backpropagator dispatch prompt | ✓ VERIFIED | Line 340: "PRESERVE all completed task entries verbatim" instruction |
| 20 | The --resume flag behavior is NOT affected (auto-detection is the mechanism) | ✓ VERIFIED | No changes to resume logic; backpropagation-on-resume is via Step 4b auto-detection |

#### Plan 22-05: Wiring + Docs

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 21 | AGENTS.md.hbs routes discuss scenarios to /judospec:discuss command | ✓ VERIFIED | Lines 63, 184-186, 209: discuss routing in scope signals, state detection, and command table |
| 22 | AGENTS.md.hbs command reference table includes discuss command | ✓ VERIFIED | Line 209: discuss entry in command table |
| 23 | judospec_registry.py NEXT_STEP_MAP has discuss phase entries | ✓ VERIFIED | Lines 598-599: discuss active/completed entries |
| 24 | Proposal command Step 4 calls template_manager.py --create to scaffold proposal output files before dispatching writer | ✓ VERIFIED | Line 120: template_manager.py --command proposal --create scaffolding step |
| 25 | REQUIREMENTS.md has CORR-01 through CORR-06 with traceability | ✓ VERIFIED | Lines 125-131, 229-234: all 6 CORR requirements defined and mapped |

**Score:** 25/25 truths verified

### Required Artifacts

All 20 artifacts from the must_haves across 5 plans verified.

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `.claude/templates/proposal-scaffold.md.hbs` | Proposal scaffold with FILL markers | ✓ VERIFIED | 20 lines, 3 FILL markers (approach, model-requirements, acceptance-criteria) |
| `.claude/templates/design-scaffold.md.hbs` | Design scaffold with FILL markers | ✓ VERIFIED | 22 lines, 1 FILL marker (decisions), includes Decision Template |
| `.claude/templates/tasks-scaffold.md.hbs` | Tasks scaffold with FILL markers | ✓ VERIFIED | 10 lines, 1 FILL marker (task-entries) inside YAML code fence |
| `.claude/scripts/template_manager.py.hbs` | Updated MANIFEST with proposal and discuss entries | ✓ VERIFIED | Lines 89-142: proposal (3 outputs), discuss (1 output) |
| `.claude/rules/templating-rule.md.hbs` | GAP marker protocol documentation | ✓ VERIFIED | Lines 57-85: GAP Markers section with FILL vs GAP table |
| `.claude/agents/judo-proposal-writer.md.hbs` | Updated with GAP marker protocol | ✓ VERIFIED | Lines 32, 60-90: @templating-rule reference, Gap Marker Protocol section |
| `.claude/hooks/judospec/guards/proposal_writer_guard.py.hbs` | Updated guard allowing design.md writes | ✓ VERIFIED | Line 31: design.md in ALLOWED_SUFFIXES |
| `.claude/hooks/judospec/context/inject_change_context.py.hbs` | Updated context injection with design.md | ✓ VERIFIED | Line 36: design.md in CONTEXT_FILES |
| `.claude/agents/judo-change-backpropagator.md.hbs` | Mode 2 operating mode | ✓ VERIFIED | Lines 51-71, 165-170: Mode 1/Mode 2 sections |
| `.claude/commands/judospec/discuss.md.hbs` | New discuss command template | ✓ VERIFIED | 247 lines, two-mode orchestration |
| `fullstack-project.yaml` (templates) | 3 new template registrations | ✓ VERIFIED | Lines 965-979: proposal-scaffold, design-scaffold, tasks-scaffold |
| `fullstack-project.yaml` (discuss) | discuss.md.hbs registration | ✓ VERIFIED | Lines 1005-1007: discuss command registration |
| `.claude/commands/judospec/apply.md.hbs` | Enhanced Step 4b with backpropagation-on-resume | ✓ VERIFIED | Lines 222-238, 299-355: third option and Step 4e |
| `AGENTS.md.hbs` | Updated meta-agent routing | ✓ VERIFIED | Lines 63, 184-186, 209: discuss routing and command table |
| `.claude/scripts/judospec_registry.py.hbs` | NEXT_STEP_MAP with discuss entries | ✓ VERIFIED | Lines 598-599: discuss phase entries |
| `.claude/commands/judospec/proposal.md.hbs` | Scaffolding step added | ✓ VERIFIED | Line 120: template_manager.py --create call |
| `.planning/REQUIREMENTS.md` | CORR-01 through CORR-06 definitions | ✓ VERIFIED | Lines 125-131: 6 requirements, Lines 229-234: traceability |
| `.planning/ROADMAP.md` | Phase 22 with real goal | ✓ VERIFIED | Phase 22 section with goal, 5 plans, success criteria |

### Key Link Verification

All 11 key links from must_haves verified.

| From | To | Via | Status | Details |
|------|----|----|--------|---------|
| template_manager.py | proposal-scaffold.md | MANIFEST outputs | ✓ WIRED | Line 101: template: "proposal-scaffold.md" |
| template_manager.py | design-scaffold.md | MANIFEST outputs | ✓ WIRED | Lines 108, 135: both proposal and discuss reference design-scaffold.md |
| judo-proposal-writer.md.hbs | templating-rule.md | @ reference | ✓ WIRED | Line 32: @.claude/rules/templating-rule.md |
| proposal_writer_guard.py | judo-proposal-writer.md.hbs | ALLOWED_SUFFIXES | ✓ WIRED | Line 31: design.md matches agent's Output Files section |
| discuss.md.hbs | template_manager.py | Bash call | ✓ WIRED | Lines 103, 133: template_manager.py --command discuss |
| discuss.md.hbs | judo-proposal-writer.md.hbs | Task dispatch | ✓ WIRED | Lines 137-170, 203-228: Task(judo-proposal-writer) dispatches |
| discuss.md.hbs | arg-resolution.md | @ reference | ✓ WIRED | Line 98: @.claude/rules/arg-resolution.md |
| apply.md.hbs | judo-change-backpropagator.md.hbs | Task dispatch with Mode 2 context | ✓ WIRED | Line 324: "Issue reported by user (Mode 2: Issue Correction)" |
| AGENTS.md.hbs | discuss.md.hbs | Command reference routing | ✓ WIRED | Lines 63, 184-186, 209: discuss routing paths |
| judospec_registry.py | discuss.md.hbs | NEXT_STEP_MAP | ✓ WIRED | Lines 598-599: discuss phase tracking |
| proposal.md.hbs | template_manager.py | Scaffolding call | ✓ WIRED | Line 120: template_manager.py --command proposal --create |

### Requirements Coverage

All 6 requirement IDs from PLAN frontmatter verified against REQUIREMENTS.md.

| Requirement | Source Plan | Description | Status | Evidence |
|-------------|------------|-------------|--------|----------|
| CORR-01 | 22-01 | All proposal output files added to template_manager.py MANIFEST with scaffold templates using FILL markers | ✓ SATISFIED | Lines 89-122 in template_manager.py: proposal MANIFEST entry with 3 outputs; 3 scaffold templates with 5 FILL markers |
| CORR-02 | 22-01, 22-02 | Proposal writer enforces "never assume" via inline GAP markers; templating-rule.md documents GAP protocol | ✓ SATISFIED | Lines 60-90 in judo-proposal-writer.md.hbs: Gap Marker Protocol; Lines 57-85 in templating-rule.md.hbs: GAP Markers section |
| CORR-03 | 22-03 | /judospec:discuss command with pre-proposal mode and post-proposal mode | ✓ SATISFIED | discuss.md.hbs Lines 125-172 (pre-proposal), Lines 203-216 (post-proposal) |
| CORR-04 | 22-04 | Apply command Step 4b has third "Describe an issue" option | ✓ SATISFIED | Lines 222-238 in apply.md.hbs: third option; Lines 299-355: Step 4e issue correction flow |
| CORR-05 | 22-02 | Backpropagator supports Mode 2 (insert + rewrite) preserving completed tasks | ✓ SATISFIED | Lines 51-71 in judo-change-backpropagator.md.hbs: Mode 2 with completed task preservation |
| CORR-06 | 22-05 | AGENTS.md.hbs routing updated; registry NEXT_STEP_MAP extended; proposal scaffolding | ✓ SATISFIED | AGENTS.md.hbs Lines 63, 184-186, 209; judospec_registry.py Lines 598-599; proposal.md.hbs Line 120 |

**Coverage:** 6/6 requirement IDs satisfied (100%)

**No orphaned requirements** — all 6 CORR requirements mapped to Phase 22 in REQUIREMENTS.md match the plan frontmatter declarations.

### Anti-Patterns Found

None. Comprehensive scan of all modified files:

| File | Pattern Scan | Result |
|------|--------------|--------|
| All scaffold templates | TODO/FIXME/PLACEHOLDER | Clean — FILL markers are intentional scaffolding, not anti-patterns |
| discuss.md.hbs | TODO/FIXME/PLACEHOLDER | Clean — no placeholders found |
| apply.md.hbs | Empty implementations | Clean — all steps have complete instructions |
| judo-proposal-writer.md.hbs | GAP marker usage | Clean — GAP markers are the designed pattern, not anti-patterns |
| judo-change-backpropagator.md.hbs | Mode 2 implementation | Clean — dual modes are complete with clear constraints |

**No blocker anti-patterns identified.**

### Human Verification Required

Phase 22 changes are template and orchestration updates with no runtime execution artifacts to verify. All changes are structural:

1. Template files (scaffolds) — verified by existence and FILL marker presence
2. Command orchestration logic (discuss, apply) — verified by instruction completeness
3. Agent instructions (proposal writer, backpropagator) — verified by section presence
4. Wiring (MANIFEST, registry, routing) — verified by pattern matching

**No human verification needed** — all observable truths are file-based and verified programmatically.

## Verification Summary

### All Success Criteria Met

From ROADMAP.md Phase 22 Success Criteria:

1. ✓ All proposal output files (proposal.md, design.md, tasks.md) scaffolded via template_manager.py with FILL markers
   - Evidence: MANIFEST entries (lines 89-122) + 3 scaffold templates with 5 FILL markers

2. ✓ Proposal writer enforces "never assume" with inline GAP markers for unresolved decisions
   - Evidence: Gap Marker Protocol section (lines 60-90) with "CRITICAL: Never assume"

3. ✓ /judospec:discuss command operates in pre-proposal and post-proposal modes
   - Evidence: discuss.md.hbs with mode detection (line 125-126) and two complete execution paths

4. ✓ Apply command offers "Describe an issue" option when partial state detected
   - Evidence: Step 4b third option (lines 222-238) + Step 4e issue correction flow

5. ✓ Backpropagator supports insert + rewrite of pending tasks while preserving completed task entries
   - Evidence: Mode 2 documentation (lines 53-71) with completed task preservation rule

### Phase Goal Achievement

**GOAL ACHIEVED:** All components for pipeline error recovery and mid-flight correction are present and wired:

- **Template scaffolding:** 3 scaffold templates with FILL markers, MANIFEST entries for proposal (3 outputs) and discuss (1 output)
- **/judospec:discuss command:** Two-mode orchestration (pre-proposal design Q&A, post-proposal gap filling)
- **Enhanced apply:** Third option "Describe an issue" with backpropagation-on-resume via Step 4e
- **Agent updates:** Proposal writer with GAP marker protocol, backpropagator with Mode 2 (insert + rewrite)
- **Wiring complete:** AGENTS.md routing, registry NEXT_STEP_MAP, proposal scaffolding, REQUIREMENTS.md traceability

All 5 plans executed successfully with 15 total commits (verified in SUMMARYs). No gaps, no blockers, no human verification needed.

---

_Verified: 2026-02-24T15:30:00Z_
_Verifier: Claude (gsd-verifier)_
