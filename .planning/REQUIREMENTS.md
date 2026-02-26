# Requirements: JUDOSPEC v1.1 Structured Agent Intelligence

**Defined:** 2026-02-12
**Core Value:** Structured, safe agent orchestration with schema-validated XML communication across all pipeline agents.

## v1 Requirements

Requirements for v1.1 release. Each maps to roadmap phases.

### Schema Foundation

- [x] **SCHEMA-01**: Each agent's SubagentStop hook declares `--output-fields` as decentralized schema definition (replaces centralized registry -- research decision)
- [x] **SCHEMA-02**: Each agent has `## Output Schema` section documenting its XML contract; `xml-rule.md.hbs` scoped to commands-only as protocol reference
- [x] **SCHEMA-03**: Agents are sole XML source -- `format-agent-decision.py` converted from generator to pure validator (resolves dual XML writer conflict)

### Agent XML Schemas

- [x] **XML-01**: `judo-verifier` outputs `<gaps>` and `<verification_results>` elements enabling orchestrator to determine pass/fail and gap count
- [x] **XML-02**: `judo-model-designer` outputs `<task_id>`, `<files_modified>`, and `<affected_models>` enabling wave loop task tracking and finalize readiness
- [x] **XML-03**: `judo-backend-developer` outputs `<task_id>` and `<files_modified>` enabling wave loop task tracking
- [x] **XML-04**: `judo-frontend-developer` outputs `<task_id>`, `<files_modified>`, and `<components_affected>` enabling wave loop tracking with component coverage
- [x] **XML-05**: `judo-change-backpropagator` outputs `<verdict>`, `<task_count>`, and `<new_tasks>` enabling orchestrator to determine pass/fail and create fix tasks via TaskCreate
- [x] **XML-06**: `judo-proposal-writer` outputs `<proposal>` with approach, task_count, has_finalize, domains
- [x] **XML-07**: Three researcher agents each output `<domain>` field (model/backend/frontend) for orchestrator completion tracking
- [x] **XML-08**: `judo-research-summarizer` outputs `<domains_synthesized>` for cross-domain coverage tracking
- [x] **XML-09**: `judo-git-manager` outputs `<commit>` with hash, branch, files_committed, and message
- [x] **XML-10**: `judo-integration-testing` outputs `<test_results>`, `<failures>`, and `<services_tested>` with SubagentStop hook wired
- [x] **XML-11**: `judo-e2e-testing` outputs `<test_results>`, `<failures>`, and `<components_tested>` with SubagentStop hook wired

### Validation Hook

- [x] **VALID-01**: `format-agent-decision.py` accepts `--output-fields` CLI argument and validates per-agent XML field presence (generic, no agent-type lookup)
- [x] **VALID-02**: Validation is fail-open (exit 0 with warnings) -- never blocks agent completion for malformed XML
- [x] **VALID-03**: Hook is fully generic -- accepts any field list via CLI, handles any agent's XML output without version distinction

### Orchestrator Schema Awareness

- [x] **ORCH-01**: `apply.md.hbs` Steps 5-10 include per-agent schema documentation -- orchestrator knows which fields to parse from each agent type
- [x] **ORCH-02**: Agents know their XML contract via `## Output Schema` sections (Phases 6-8); dispatch prompts focus on the task, not the output format
- [x] **ORCH-03**: `research.md.hbs` uses `<domain>` field for researcher completion tracking
- [x] **ORCH-04**: `proposal.md.hbs` uses `<proposal>` field for summary display

### Meta-Agent Entry Point

- [x] **META-01**: `AGENTS.md.hbs` serves as main entry point -- routes user requests to appropriate commands/agents
- [x] **META-02**: Meta-agent performs scope-check research to determine change size (small vs large)
- [x] **META-03**: Small changes execute via mini-apply (simplified 1-2 task execution, skipping proposal)
- [x] **META-04**: Large changes route to `/judospec:research` -> `/judospec:proposal` -> `/judospec:apply` pipeline

### Model Tier Propagation

- [x] **TIER-01**: `settings.json` defines model tier categories (reasoning=opus, implementation=sonnet, utility=haiku, research=sonnet)
- [x] **TIER-02**: Each agent's `model:` frontmatter field set to tier-appropriate model (static, build-time)
- [~] **TIER-03**: Orchestrator passes `model` parameter via Task tool for runtime tier override when settings differ from defaults *(Modified: Task tool model parameter broken in Claude Code; using build-time frontmatter + resolve_tier.py for display/logging)*

### Resume Enhancement

- [x] **RESUME-01**: `/judospec:resume` displays rich per-change status (phase, task progress X/Y, files touched, last activity)
- [x] **RESUME-02**: Resume includes "just checking -- don't restore" exit option for status-only viewing

### E2E Testing Integration

- [x] **E2E-01**: `judo-e2e-testing` agent is spawnable by apply command's wave execution loop
- [x] **E2E-02**: Proposal writer knows `judo-e2e-testing` agent exists and can include E2E test tasks in proposals
- [x] **E2E-03**: Apply orchestrator handles E2E task backend pre-flight check before dispatching E2E agents

### Pipeline Cleanup

- [x] **CLEAN-01**: Dead `judo-deployment` agent removed -- template, registration, and docs skill deleted *(Completed in Phase 12)*
- [x] **CLEAN-02**: Settings consumption audit -- hooks that should read settings.json actually do *(Completed in Phase 12)*
- [x] **CLEAN-03**: Lifecycle hooks (`phase-complete.py`, `archive-change.py`) standardized for git-manager delegation pattern *(Completed in Phase 12)*

### Permission Migration (added Phase 12)

- [x] **PERM-01**: All 6 JUDOSPEC commands use `allowed-tools:` with filtered tool expressions instead of `disallowedTools`
- [x] **PERM-02**: All 13 JUDOSPEC agents use granular `tools:` declarations with `permissionMode: dontAsk` instead of `disallowedTools`
- [x] **PERM-03**: Docwriter skill templates teach the new `allowed-tools` / filtered `tools:` format and no longer reference `disallowedTools`

### Wiring Fixes (added Phase 16)

- [x] **FIX-01**: `research.md.hbs` calls `add_spec.py` (underscore) not `add-spec.py` (hyphen) -- script name matches fullstack-project.yaml registration
- [x] **FIX-02**: `judo-e2e-testing.md.hbs` has `guard_model_query.py` as Bash PreToolUse hook -- query guard wired for E2E agent model access
- [x] **FIX-03**: `resume.md.hbs` @-reference uses `@.claude/rules/xml-rule.md` (no `.hbs` suffix) -- correct generated file path

### Hook Protocol Standardization (added Phase 16)

- [x] **DENY-01**: All guard hooks use XML `<denial>` format via centralized `block_response()` in guard_common.py -- consistent with Hook Denial Protocol from Phase 15

### Script Consolidation (added Phase 16)

- [x] **CONSOL-01**: `scan_active_change.py` merged into `manage_registry.py` as `--scan-active` / `--scan-active-fallback` subcommands -- reduces script count
- [x] **CONSOL-02**: `update_state.py` elimination *(Deferred to Phase 17 -- depends on REG-02 state.md elimination; 10+ components still read state.md)*

### Registry & Protocol Consolidation (reserved Phase 17)

- [x] **REG-01**: All meta.json data moved to registry.db; meta.json file eliminated from change lifecycle
- [x] **REG-02**: All state.md parsing eliminated; `update_state.py` eliminated (absorbs CONSOL-02)
- [x] **SUP-01**: supervision_level unified with XML deny protocol -- `<delegate_to>user</delegate_to>` signals replace inline if/else blocks

### Archive Enhancement (added Phase 18)

- [x] **ARCH-01**: `judo-summarizer` agent generates `judospec/summaries/<change-id>.md` from change artifacts (proposal.md, tasks.md, verification.md) as final step of apply command
- [x] **ARCH-02**: `judo-archiver` agent merges change knowledge into global `judospec/research/` files and appends structured changelog entry to `judospec/CHANGELOG.md`
- [x] **ARCH-03**: `judospec/CHANGELOG.md` maintained in keep-a-changelog format with Model/Frontend/Backend categories, date-grouped entries, and summary links
- [x] **ARCH-04**: Archive command rewritten as Task-dispatching orchestrator with judo-archiver dispatch, judo-git-manager integration, and inline registry state transitions
- [x] **ARCH-05**: Both new agents (judo-summarizer, judo-archiver) have guard hooks, SubagentStop validators, and proper fullstack-project.yaml registration

### Orchestrator DRY Refactoring (added Phase 19)

- [x] **DRY-01**: Task management protocol extracted to `.claude/rules/task-protocol.md` and referenced by 5 commands (apply, research, proposal, resume, help)
- [x] **DRY-02**: Argument parsing and change ID resolution extracted to `.claude/rules/arg-resolution.md` and referenced by 4 commands (apply, research, proposal, archive)
- [x] **DRY-03**: Agent dispatch protocol documented in `xml-rule.md` Agent Dispatch Protocol section, referenced by 4 commands (apply, research, proposal, archive) via existing `@.claude/rules/xml-rule.md`
- [x] **DRY-04**: Prerequisite file validation extracted to `.claude/rules/file-validation.md` and referenced by 3 commands (apply, proposal, archive)

### File Lifecycle Management (added Phase 20)

- [ ] **LIFE-01**: Single `template_manager.py` script replaces `add_spec.py`, `scaffold_mini_apply.py`, and `validate_prerequisites.py` with subcommand-style CLI, dual-mode (validate/scaffold), and internal manifest
- [ ] **LIFE-02**: External `.md.hbs` templates at `.claude/templates/` registered in `fullstack-project.yaml`, using `<!-- FILL: section-name -->` markers for LLM fill-in sections
- [ ] **LIFE-03**: `templating-rule.md` shared rule documents the marker protocol and is referenced by commands whose agents write template-generated files
- [ ] **LIFE-04**: All 7 callers (research, proposal, apply, archive, AGENTS.md, judo-archiver, docwriter) migrated from old scripts to `template_manager.py` calls
- [x] **LIFE-05**: Old scripts (`add_spec.py.hbs`, `scaffold_mini_apply.py.hbs`, `validate_prerequisites.py.hbs`) deleted with YAML registrations removed

### Pipeline Correction Commands (added Phase 22)

- [x] **CORR-01**: All proposal output files (proposal.md, design.md, tasks.md) added to template_manager.py MANIFEST with scaffold templates using `<!-- FILL: -->` markers
- [x] **CORR-02**: Proposal writer enforces "never assume" behavior via inline `<!-- GAP: -->` markers for unresolved decisions; templating-rule.md documents GAP protocol
- [x] **CORR-03**: `/judospec:discuss` command with pre-proposal mode (scaffold and fill design.md) and post-proposal mode (fill GAP markers, regenerate tasks.md)
- [x] **CORR-04**: Apply command Step 4b has third "Describe an issue" option that dispatches backpropagator for mid-execution correction
- [x] **CORR-05**: Backpropagator agent supports Mode 2 (insert fix tasks + rewrite affected pending tasks) preserving all completed task entries
- [x] **CORR-06**: AGENTS.md.hbs routing updated for discuss command; registry NEXT_STEP_MAP extended; proposal command scaffolds output files

## v2 Requirements

Deferred to future release. Tracked but not in current roadmap.

### Extended XML Schemas

- **EXT-01**: Full E2E schema extensions (10 fields: assertion_type, screenshots, browser metadata, API traces, retry markers)
- **EXT-02**: Backpropagator extensions (gap_analysis, dependency_check, model_impact, attempt_summary)
- **EXT-03**: Git manager enhanced commit schema (files_added/modified/deleted breakdown, branch_policy_enforced)
- **EXT-04**: Per-failure child elements for testing agents (artifact, url, model_element, api_calls, test_data)

### Advanced Features

- **ADV-01**: Dynamic model tier switching at runtime (currently build-time only)
- **ADV-02**: Agent-type context filtering in inject-change-context.py (selective @-path injection)
- **ADV-03**: Schema versioning for forward/backward compatibility

## Out of Scope

| Feature | Reason |
|---------|--------|
| Separate `/judospec:status` command | Resume enhancement (RESUME-01) subsumes this with "just checking" option |
| Runtime model resolution via hooks | SubagentStart cannot modify model parameter; build-time + Task param sufficient |
| Agent-to-agent direct communication | Breaks orchestrator sandbox pattern; commands must mediate |
| XML schema versioning | Single template version generates all components; schema changes are template changes |
| Full E2E schema (all 10 fields) | Core test_results + failures sufficient; battle-test E2E agent first |
| Automatic schema migration tooling | Single-use meta-tool; manual updates guided by 14 design documents |
| `judospec:help` as separate skill | AGENTS.md meta-agent (META-01) subsumes this role |

## Traceability

Which phases cover which requirements. Updated during roadmap creation.

| Requirement | Phase | Status |
|-------------|-------|--------|
| SCHEMA-01 | Phase 6 | Complete |
| SCHEMA-02 | Phase 6 | Complete |
| SCHEMA-03 | Phase 6 | Complete |
| XML-01 | Phase 7 | Complete |
| XML-02 | Phase 7 | Complete |
| XML-03 | Phase 8 | Complete |
| XML-04 | Phase 8 | Complete |
| XML-05 | Phase 8 | Complete |
| XML-06 | Phase 8 | Complete |
| XML-07 | Phase 8 | Complete |
| XML-08 | Phase 8 | Complete |
| XML-09 | Phase 8 | Complete |
| XML-10 | Phase 8 | Complete |
| XML-11 | Phase 8 | Complete |
| VALID-01 | Phase 6 | Complete |
| VALID-02 | Phase 6 | Complete |
| VALID-03 | Phase 6 | Complete |
| ORCH-01 | Phase 9 | Complete |
| ORCH-02 | Phase 9 | Complete |
| ORCH-03 | Phase 9 | Complete |
| ORCH-04 | Phase 9 | Complete |
| META-01 | Phase 10 | Complete |
| META-02 | Phase 10 | Complete |
| META-03 | Phase 10 | Complete |
| META-04 | Phase 10 | Complete |
| TIER-01 | Phase 10 | Complete |
| TIER-02 | Phase 10 | Complete |
| TIER-03 | Phase 10 | Modified |
| RESUME-01 | Phase 11 | Complete |
| RESUME-02 | Phase 11 | Complete |
| E2E-01 | Phase 9 | Complete |
| E2E-02 | Phase 9 | Complete |
| E2E-03 | Phase 9 | Complete |
| CLEAN-01 | Phase 12 | Complete |
| CLEAN-02 | Phase 12 | Complete |
| CLEAN-03 | Phase 12 | Complete |
| PERM-01 | Phase 12 | Complete |
| PERM-02 | Phase 12 | Complete |
| PERM-03 | Phase 12 | Complete |
| FIX-01 | Phase 16 | Complete |
| FIX-02 | Phase 16 | Complete |
| FIX-03 | Phase 16 | Complete |
| DENY-01 | Phase 16 | Complete |
| CONSOL-01 | Phase 16 | Complete |
| CONSOL-02 | Phase 17 | Complete |
| REG-01 | Phase 17 | Complete |
| REG-02 | Phase 17 | Complete |
| SUP-01 | Phase 17 | Complete |
| ARCH-01 | Phase 18 | Complete |
| ARCH-02 | Phase 18 | Complete |
| ARCH-03 | Phase 18 | Complete |
| ARCH-04 | Phase 18 | Complete |
| ARCH-05 | Phase 18 | Complete |
| DRY-01 | Phase 19 | Complete |
| DRY-02 | Phase 19 | Complete |
| DRY-03 | Phase 19 | Complete |
| DRY-04 | Phase 19 | Complete |
| LIFE-01 | Phase 20 | Pending |
| LIFE-02 | Phase 20 | Pending |
| LIFE-03 | Phase 20 | Pending |
| LIFE-04 | Phase 20 | Pending |
| LIFE-05 | Phase 20 | Complete |
| CORR-01 | Phase 22 | Complete |
| CORR-02 | Phase 22 | Complete |
| CORR-03 | Phase 22 | Complete |
| CORR-04 | Phase 22 | Complete |
| CORR-05 | Phase 22 | Complete |
| CORR-06 | Phase 22 | Complete |

**Coverage:**
- v1.1 requirements: 68 total (62 prior + 6 Phase 22)
- Mapped to phases: 68
- Unmapped: 0
- Satisfied: 57 complete, 1 modified (TIER-03), 4 pending (LIFE-01..LIFE-04), 6 pending (CORR-01..CORR-06)

---
*Requirements defined: 2026-02-12*
*Last updated: 2026-02-24 after Phase 22 plan 05*
