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

- [ ] **XML-01**: `judo-verifier` outputs `<gaps>` and `<verification_results>` elements enabling orchestrator to determine pass/fail and gap count
- [ ] **XML-02**: `judo-model-designer` outputs `<task_id>`, `<files_modified>`, and `<affected_models>` enabling wave loop task tracking and finalize readiness
- [ ] **XML-03**: `judo-backend-developer` outputs `<task_id>` and `<files_modified>` enabling wave loop task tracking
- [ ] **XML-04**: `judo-frontend-developer` outputs `<task_id>`, `<files_modified>`, and `<components_affected>` enabling wave loop tracking with component coverage
- [ ] **XML-05**: `judo-change-backpropagator` outputs `<verdict>`, `<task_count>`, and `<new_tasks>` enabling orchestrator to determine pass/fail and create fix tasks via TaskCreate
- [ ] **XML-06**: `judo-proposal-writer` outputs `<proposal>` with approach, task_count, has_finalize, domains
- [ ] **XML-07**: Three researcher agents each output `<domain>` field (model/backend/frontend) for orchestrator completion tracking
- [ ] **XML-08**: `judo-research-summarizer` outputs `<domains_synthesized>` for cross-domain coverage tracking
- [ ] **XML-09**: `judo-git-manager` outputs `<commit>` with hash, branch, files_committed, and message
- [ ] **XML-10**: `judo-integration-testing` outputs `<test_results>`, `<failures>`, and `<services_tested>` with SubagentStop hook wired
- [ ] **XML-11**: `judo-e2e-testing` outputs `<test_results>`, `<failures>`, and `<components_tested>` with SubagentStop hook wired

### Validation Hook

- [x] **VALID-01**: `format-agent-decision.py` accepts `--output-fields` CLI argument and validates per-agent XML field presence (generic, no agent-type lookup)
- [x] **VALID-02**: Validation is fail-open (exit 0 with warnings) -- never blocks agent completion for malformed XML
- [x] **VALID-03**: Hook is fully generic -- accepts any field list via CLI, handles any agent's XML output without version distinction

### Orchestrator Schema Awareness

- [ ] **ORCH-01**: `apply.md.hbs` Steps 5-10 include per-agent schema documentation -- orchestrator knows which fields to parse from each agent type
- [ ] **ORCH-02**: Agents know their XML contract via `## Output Schema` sections (Phases 6-8); dispatch prompts focus on the task, not the output format
- [ ] **ORCH-03**: `research.md.hbs` uses `<domain>` field for researcher completion tracking
- [ ] **ORCH-04**: `proposal.md.hbs` uses `<proposal>` field for summary display

### Meta-Agent Entry Point

- [ ] **META-01**: `AGENTS.md.hbs` serves as main entry point -- routes user requests to appropriate commands/agents
- [ ] **META-02**: Meta-agent performs scope-check research to determine change size (small vs large)
- [ ] **META-03**: Small changes execute via mini-apply (simplified 1-2 task execution, skipping proposal)
- [ ] **META-04**: Large changes route to `/judospec:research` -> `/judospec:proposal` -> `/judospec:apply` pipeline

### Model Tier Propagation

- [ ] **TIER-01**: `settings.json` defines model tier categories (reasoning=opus, implementation=sonnet, utility=haiku, research=sonnet)
- [ ] **TIER-02**: Each agent's `model:` frontmatter field set to tier-appropriate model (static, build-time)
- [ ] **TIER-03**: Orchestrator passes `model` parameter via Task tool for runtime tier override when settings differ from defaults

### Resume Enhancement

- [ ] **RESUME-01**: `/judospec:resume` displays rich per-change status (phase, task progress X/Y, files touched, last activity)
- [ ] **RESUME-02**: Resume includes "just checking -- don't restore" exit option for status-only viewing

### E2E Testing Integration

- [ ] **E2E-01**: `judo-e2e-testing` agent is spawnable by apply command's wave execution loop
- [ ] **E2E-02**: Proposal writer knows `judo-e2e-testing` agent exists and can include E2E test tasks in proposals
- [ ] **E2E-03**: Apply orchestrator handles E2E task backend pre-flight check before dispatching E2E agents

### Pipeline Cleanup

- [ ] **CLEAN-01**: Dead `judo-deployment` agent removed -- template, registration, and docs skill deleted *(Deferred to Phase 12)*
- [ ] **CLEAN-02**: Settings consumption audit -- hooks that should read settings.json actually do *(Deferred to Phase 12)*
- [ ] **CLEAN-03**: Lifecycle hooks (`phase-complete.py`, `archive-change.py`) standardized for git-manager delegation pattern *(Deferred to Phase 12)*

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
| XML-01 | Phase 7 | Pending |
| XML-02 | Phase 7 | Pending |
| XML-03 | Phase 8 | Pending |
| XML-04 | Phase 8 | Pending |
| XML-05 | Phase 8 | Pending |
| XML-06 | Phase 8 | Pending |
| XML-07 | Phase 8 | Pending |
| XML-08 | Phase 8 | Pending |
| XML-09 | Phase 8 | Pending |
| XML-10 | Phase 8 | Pending |
| XML-11 | Phase 8 | Pending |
| VALID-01 | Phase 6 | Complete |
| VALID-02 | Phase 6 | Complete |
| VALID-03 | Phase 6 | Complete |
| ORCH-01 | Phase 9 | Pending |
| ORCH-02 | Phase 9 | Pending |
| ORCH-03 | Phase 9 | Pending |
| ORCH-04 | Phase 9 | Pending |
| META-01 | Phase 10 | Pending |
| META-02 | Phase 10 | Pending |
| META-03 | Phase 10 | Pending |
| META-04 | Phase 10 | Pending |
| TIER-01 | Phase 10 | Pending |
| TIER-02 | Phase 10 | Pending |
| TIER-03 | Phase 10 | Pending |
| RESUME-01 | Phase 11 | Pending |
| RESUME-02 | Phase 11 | Pending |
| E2E-01 | Phase 9 | Pending |
| E2E-02 | Phase 9 | Pending |
| E2E-03 | Phase 9 | Pending |
| CLEAN-01 | Phase 12 | Pending |
| CLEAN-02 | Phase 12 | Pending |
| CLEAN-03 | Phase 12 | Pending |

**Coverage:**
- v1.1 requirements: 36 total
- Mapped to phases: 36
- Unmapped: 0

---
*Requirements defined: 2026-02-12*
*Last updated: 2026-02-12 after roadmap creation*
