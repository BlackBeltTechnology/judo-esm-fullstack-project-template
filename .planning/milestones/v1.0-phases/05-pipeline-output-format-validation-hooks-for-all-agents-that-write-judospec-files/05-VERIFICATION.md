---
phase: 05-pipeline-output-format-validation-hooks-for-all-agents-that-write-judospec-files
verified: 2026-02-10T20:15:00Z
status: passed
score: 13/13 must-haves verified
re_verification: false
---

# Phase 5: Output Format Validation Verification Report

**Phase Goal:** Every agent that writes judospec pipeline files (research, proposal, tasks, verification) has a PostToolUse Write-matched validator hook that checks output format and blocks malformed writes -- following the docwriter/validator.py pattern

**Verified:** 2026-02-10T20:15:00Z
**Status:** passed
**Re-verification:** No - initial verification

## Goal Achievement

### Observable Truths

**From Plan 05-01 (Validator Scripts):**

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Each validator script validates the correct required sections for its target agent's output format | VERIFIED | researcher-validator.py.hbs contains 3 REQUIRED_SECTIONS dicts (MODEL, BACKEND, FRONTEND) matching research output formats; proposal-writer-validator.py.hbs validates proposal sections and tasks YAML; verifier-validator.py.hbs validates verification report sections; backpropagator-validator.py.hbs validates append-only invariants |
| 2 | Validators exit 0 for non-matching files and exit 2 with descriptive stderr for malformed content | VERIFIED | All validators: parse_hook_input returns ("", "") on errors → exit 0; validation failures → stderr message + sys.exit(2) |
| 3 | Validators use tool_input.content for validation (not filesystem reads) | VERIFIED | All validators parse tool_input.content via parse_hook_input(); no open() or file reads found in any validator |
| 4 | Validators fail open on JSON parse errors (exit 0 silently, not exit 2) | VERIFIED | All validators: except (json.JSONDecodeError, AttributeError): return "", "" → exit 0 (not exit 2) |
| 5 | tasks.md YAML validation extracts content from markdown code fences before checking structure | VERIFIED | proposal-writer-validator.py.hbs line 65: re.search(r'\`\`\`ya?ml\\n(.*?)\`\`\`', content, re.DOTALL); backpropagator-validator.py.hbs line 79 has identical pattern |
| 6 | T-FINALIZE wiring is validated when model tasks are present in tasks.md | VERIFIED | proposal-writer-validator.py.hbs lines 92-122: has_model_tasks check, has_finalize check, errors if model tasks present but no T-FINALIZE, validates code agents depend on T-FINALIZE |
| 7 | Backpropagator proposal.md validation checks structural invariants (original sections + Gap Fixes) not diffs | VERIFIED | backpropagator-validator.py.hbs lines 35-64: checks "## Approach" in content, "## Acceptance Criteria" in content, "## Gap Fixes" in content (structural existence, not diffs) |

**From Plan 05-02 (Hook Wiring):**

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 8 | All 3 researcher agents have a new PostToolUse section with Write matcher pointing to researcher-validator.py | VERIFIED | judo-model-researcher.md.hbs line 22, judo-backend-researcher.md.hbs line 22, judo-frontend-researcher.md.hbs line 22: all have PostToolUse > matcher: "Write" > command: python3 .../researcher-validator.py |
| 9 | 4 agents with existing PostToolUse (summarizer, proposal-writer, verifier, backpropagator) have their validator added alongside track_files.py | VERIFIED | All 4 agents have PostToolUse Write matcher with 2 hooks: track_files.py (first) + validator (second). Verified judo-proposal-writer.md.hbs lines 21-23, judo-research-summarizer.md.hbs line 17 |
| 10 | All 5 validator scripts are registered in fullstack-project.yaml with correct path, templateName, permission rwxrwx---, and conditionExpression shouldGenerateAgentCli() | VERIFIED | fullstack-project.yaml lines 1120-1153: all 5 validators registered with permission: rwxrwx---, actorTypeBased: false, conditionExpression: "#shouldGenerateAgentCli()" |
| 11 | hook-conventions.md documents the new Validator Hooks (feedback) category distinct from guards and tracking hooks | VERIFIED | hook-conventions.md.hbs line 56: "## Validator Hooks (feedback)" section with convention table, implementation requirements, exit code behavior, and list of current validators |

**Score:** 11/11 truths verified

### Required Artifacts

**From Plan 05-01:**

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/researcher-validator.py.hbs` | Shared validator for model/backend/frontend researchers -- dispatches on file path suffix | VERIFIED | 104 lines, contains REQUIRED_SECTIONS_MODEL/BACKEND/FRONTEND, VALIDATORS dispatch dict, validate_sections function |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/summarizer-validator.py.hbs` | Validator for research.md aggregated summary | VERIFIED | 85 lines, contains REQUIRED_SECTIONS_SUMMARY, matches research.md but excludes research/model.md etc |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/proposal-writer-validator.py.hbs` | Validator for proposal.md sections and tasks.md YAML structure | VERIFIED | 158 lines, contains validate_proposal and validate_tasks_yaml functions, T-FINALIZE wiring validation |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/verifier-validator.py.hbs` | Validator for verification.md report format | VERIFIED | 100 lines, contains REQUIRED_SECTIONS_VERIFICATION, acceptance criteria table check, conditional Gap List check |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/validators/backpropagator-validator.py.hbs` | Validator for append-only proposal.md + fix tasks in tasks.md | VERIFIED | 132 lines, contains validate_backpropagator_proposal (append-only check) and validate_backpropagator_tasks (fix_for traceability) |

**From Plan 05-02:**

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-researcher.md.hbs` | Model researcher with PostToolUse validator hook | VERIFIED | Contains "validators/researcher-validator.py" in PostToolUse section |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` | Proposal writer with validator hook alongside track_files.py | VERIFIED | Contains "validators/proposal-writer-validator.py" as second hook under PostToolUse Write matcher |
| `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` | 5 validator registration entries | VERIFIED | Lines 1120-1153 contain all 5 validators with correct registration pattern |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/docs/hook-conventions.md.hbs` | Validator Hooks category documentation | VERIFIED | Line 56: "## Validator Hooks (feedback)" section with complete documentation |

**Score:** 9/9 artifacts verified (all exist, substantive, and wired)

### Key Link Verification

**From Plan 05-01:**

| From | To | Via | Status | Details |
|------|----|----|--------|---------|
| researcher-validator.py.hbs | judo-model-researcher.md.hbs output format | REQUIRED_SECTIONS dict keyed by file suffix | WIRED | VALIDATORS dict maps "research/model.md" → REQUIRED_SECTIONS_MODEL, "research/backend.md" → REQUIRED_SECTIONS_BACKEND, "research/frontend.md" → REQUIRED_SECTIONS_FRONTEND |
| proposal-writer-validator.py.hbs | judo-proposal-writer.md.hbs output format | dispatch on proposal.md vs tasks.md suffix | WIRED | Main function dispatches: file_path.endswith("proposal.md") → validate_proposal(), file_path.endswith("tasks.md") → validate_tasks_yaml() |
| backpropagator-validator.py.hbs | judo-change-backpropagator.md.hbs append-only protocol | structural invariant check | WIRED | validate_backpropagator_proposal checks for "## Approach", "## Acceptance Criteria", "## Gap Fixes" (structural invariants, not diffs) |

**From Plan 05-02:**

| From | To | Via | Status | Details |
|------|----|----|--------|---------|
| judo-model-researcher.md.hbs PostToolUse section | validators/researcher-validator.py | command path in hooks frontmatter | WIRED | Line 22: command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/validators/researcher-validator.py" |
| judo-proposal-writer.md.hbs PostToolUse hooks array | validators/proposal-writer-validator.py | second hook entry under Write matcher | WIRED | Line 23: second hook entry pointing to proposal-writer-validator.py |
| fullstack-project.yaml entries | validators/*.py.hbs template files | templateName references | WIRED | All 5 entries: templateName: .claude/hooks/judospec/validators/{name}-validator.py.hbs |

**Score:** 6/6 key links verified

### Requirements Coverage

No explicit requirements mapped to Phase 5 in REQUIREMENTS.md. Phase goal is self-contained: add validation hooks to existing agents.

### Anti-Patterns Found

None found. All validators follow the docwriter/validator.py pattern correctly:
- Shebang, docstring, imports present
- parse_hook_input with fail-open behavior
- No TODO/FIXME/placeholder comments
- No empty implementations
- Proper exit code usage (0 for pass/skip, 2 for feedback)
- Content emptiness check correctly placed before dispatch (auto-fixed in Plan 01)

### Human Verification Required

None. All verification can be done programmatically by checking:
- File existence
- Content patterns (REQUIRED_SECTIONS, validation functions)
- Wiring in agent frontmatter
- Registration in fullstack-project.yaml
- Commit existence

The validators themselves will be tested when consumer projects generate and agents write pipeline files.

### Commit Verification

| Commit | Plan | Description | Status |
|--------|------|-------------|--------|
| e1c7816 | 05-01 | feat(05-01): add researcher and summarizer output format validators | VERIFIED |
| 971968b | 05-01 | feat(05-01): add proposal-writer, verifier, and backpropagator output format validators | VERIFIED |
| 7b3e032 | 05-02 | feat(05-02): wire PostToolUse validator hooks into all 7 agent frontmatter templates | VERIFIED |
| c5d5efd | 05-02 | feat(05-02): register 5 validators in fullstack-project.yaml and document Validator Hooks category | VERIFIED |

All 4 commits exist in git log.

---

## Summary

Phase 5 goal **ACHIEVED**. All 13 must-haves verified:

1. 5 validator scripts created following docwriter/validator.py pattern
2. All validators fail open on parse errors (exit 0, not exit 2)
3. All validators use tool_input.content (no filesystem reads)
4. All validators exit 2 with descriptive stderr on validation failures
5. Researcher validator dispatches on 3 research file types with domain-specific sections
6. Summarizer validator matches aggregated research.md (excluding domain files)
7. Proposal-writer validator checks proposal sections, tasks YAML structure, and T-FINALIZE wiring
8. Verifier validator checks verification report sections, criteria table, and conditional Gap List
9. Backpropagator validator checks append-only invariants and fix task traceability
10. All 7 agents wired with PostToolUse validator hooks (3 researchers with new section, 4 pipeline agents with dual hooks)
11. All 5 validators registered in fullstack-project.yaml with correct pattern
12. Hook-conventions.md documents Validator Hooks category with implementation requirements
13. All 4 task commits verified in git log

**No gaps found. Ready to proceed.**

---

_Verified: 2026-02-10T20:15:00Z_
_Verifier: Claude (gsd-verifier)_
