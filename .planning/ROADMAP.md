# Roadmap: JUDOSPEC Workflow Completion

## Milestones

- ✅ **v1.0 JUDOSPEC Execution Pipeline** -- Phases 1-5 (shipped 2026-02-11)
- **v1.1 Structured Agent Intelligence** -- Phases 6-17 (in progress)

## Phases

<details>
<summary>v1.0 JUDOSPEC Execution Pipeline (Phases 1-5) -- SHIPPED 2026-02-11</summary>

- [x] Phase 1: Guard Hardening (1/1 plan) -- completed 2026-02-10
- [x] Phase 2: Agent Creation (5/5 plans) -- completed 2026-02-10
- [x] Phase 3: Proposal Command (1/1 plan) -- completed 2026-02-10
- [x] Phase 4: Apply Execution Engine (5/5 plans) -- completed 2026-02-10
- [x] Phase 5: Output Format Validation (2/2 plans) -- completed 2026-02-10

See: `.planning/milestones/v1.0-ROADMAP.md` for full details.

</details>

### v1.1 Structured Agent Intelligence (In Progress)

**Milestone Goal:** Make every agent self-describing via customized XML schemas, make orchestrators schema-aware, add an intelligent entry point that triages work scope, and propagate model settings across relative tiers.

- [x] **Phase 6: Schema Foundation & Validation Hook** -- Decentralized schema via --output-fields, validation hook as generic presence validator, all 14 agents self-describing -- completed 2026-02-13
- [x] **Phase 7: Critical Blocker Agents** -- Verifier and model-designer get structured XML output, unblocking apply pipeline verification and task tracking -- completed 2026-02-13
- [x] **Phase 8: Pipeline Agent Schemas** -- Remaining 9 agents produce structured XML with role-specific fields -- completed 2026-02-13
- [x] **Phase 9: Orchestrator Schema Awareness & E2E Integration** -- Commands consume structured XML fields, E2E testing wired into apply pipeline -- completed 2026-02-13
- [x] **Phase 10: Meta-Agent & Model Tiers** -- Intelligent entry point routes work by scope, model tier propagation optimizes cost/quality -- completed 2026-02-13
- [x] **Phase 11: Resume Enhancement & Pipeline Cleanup** -- Rich status display, dead code removal, settings and lifecycle standardization (completed 2026-02-16)
- [x] **Phase 15: Apply inline Python extraction + retry counter fix** -- Extract meta.json inline Python to update_meta.py, auto-reset retry counters at apply start (completed 2026-02-18)
- [x] **Phase 16: Cross-cutting reference fixes + traceability update** -- Fix script name mismatch, E2E guard wiring, resume @-reference, REQUIREMENTS.md bookkeeping (completed 2026-02-19)

## Phase Details

### Phase 6: Schema Foundation & Validation Hook
**Goal**: Infrastructure exists for schema-validated XML communication -- each agent declares its fields via --output-fields, hook validates per-agent, agents self-document via ## Output Schema
**Depends on**: Phase 5 (v1.0 complete)
**Requirements**: SCHEMA-01, SCHEMA-02, SCHEMA-03, VALID-01, VALID-02, VALID-03
**Success Criteria** (what must be TRUE):
  1. Each agent's SubagentStop hook includes `--output-fields` defining its XML schema, providing decentralized schema definition across all 14 agents
  2. `format-agent-decision.py` accepts `--output-fields` CLI argument and validates XML field presence against those fields (generic, no agent-specific logic)
  3. Validation is fail-open -- malformed XML triggers stdout warnings but never blocks agent completion (exit 0 on all paths)
  4. Each agent has a `## Output Schema` section documenting its XML output contract; `xml-rule.md.hbs` is scoped to commands-only as protocol reference
  5. Hook is fully generic -- accepts any field list via CLI, no v1.0/v1.1 distinction needed
**Plans**: 3 plans

Plans:
- [x] 06-01-PLAN.md -- Rewrite format-agent-decision.py as generic validator with --output-fields
- [x] 06-02-PLAN.md -- Upgrade 7 existing SubagentStop agents (--output-fields + ## Output Schema + remove @xml-rule.md)
- [x] 06-03-PLAN.md -- Add SubagentStop to 7 new agents + scope xml-rule.md to commands-only

### Phase 7: Critical Blocker Agents
**Goal**: Apply pipeline's verification step and wave loop task tracking produce structured data -- verifier outputs gap counts and verification results, model-designer outputs task completion and affected models
**Depends on**: Phase 6
**Requirements**: XML-01, XML-02
**Success Criteria** (what must be TRUE):
  1. `judo-verifier` outputs `<gaps>` and `<verification_results>` elements so the orchestrator can programmatically determine pass/fail and gap count without parsing prose
  2. `judo-model-designer` outputs `<task_id>`, `<files_modified>`, and `<affected_models>` so the wave loop can track task completion and detect finalize readiness
  3. Both agents pass format-agent-decision.py schema validation (warnings only, no blocking)
**Plans**: 2 plans

Plans:
- [x] 07-01-PLAN.md -- Extend judo-verifier Output Schema with gaps and verification_results
- [x] 07-02-PLAN.md -- Extend judo-model-designer Output Schema with task tracking fields + doc corrections

### Phase 8: Pipeline Agent Schemas
**Goal**: Every pipeline agent produces self-describing XML with role-specific fields -- the full agent roster communicates via structured data
**Depends on**: Phase 6
**Requirements**: XML-03, XML-04, XML-05, XML-06, XML-07, XML-08, XML-09, XML-10, XML-11
**Success Criteria** (what must be TRUE):
  1. Implementation agents (`judo-backend-developer`, `judo-frontend-developer`) output `<task_id>` and `<files_modified>` enabling wave loop tracking; frontend-developer additionally outputs `<components_affected>` for coverage cross-referencing
  2. `judo-change-backpropagator` outputs `<verdict>`, `<task_count>`, and `<new_tasks>` enabling the orchestrator to determine pass/fail and create fix tasks via TaskCreate without parsing prose
  3. Planning agents (`judo-proposal-writer`, three researchers, `judo-research-summarizer`) output role-specific fields (`<proposal>`, `<domain>`, `<domains_synthesized>`)
  4. Operational agents (`judo-git-manager`, `judo-integration-testing`, `judo-e2e-testing`) output structured results (`<commit>`, `<test_results>`, `<failures>`, `<services_tested>`, `<components_tested>`)
  5. All 9 agents pass format-agent-decision.py schema validation
**Plans**: 4 plans

Plans:
- [x] 08-01-PLAN.md -- Extend implementation agents (backend-developer + frontend-developer) with task tracking XML
- [x] 08-02-PLAN.md -- Extend test agents (integration-testing + e2e-testing) with structured test results XML
- [x] 08-03-PLAN.md -- Extend planning agents (proposal-writer + 3 researchers + research-summarizer) with role-specific XML
- [x] 08-04-PLAN.md -- Extend operational agents (backpropagator + git-manager) with structured XML + update docs

### Phase 9: Orchestrator Schema Awareness & E2E Integration
**Goal**: Orchestrator commands parse structured XML fields from agents instead of pattern-matching text, and E2E testing is available as a pipeline task type
**Depends on**: Phase 7, Phase 8
**Requirements**: ORCH-01, ORCH-02, ORCH-03, ORCH-04, E2E-01, E2E-02, E2E-03
**Success Criteria** (what must be TRUE):
  1. `apply.md.hbs` Steps 5-10 reference per-agent schema documentation so the orchestrator knows which XML fields to parse from each agent type
  2. Agents know their XML contract via `## Output Schema` sections; dispatch prompts focus on the task, not the output format
  3. `research.md.hbs` uses `<domain>` field for researcher completion tracking (knows which domains have reported)
  4. `proposal.md.hbs` uses `<proposal>` field for summary display
  5. `judo-e2e-testing` agent is spawnable by apply command, proposal-writer can include E2E tasks, and apply handles backend pre-flight check before E2E dispatch
**Plans**: 3 plans

Plans:
- [x] 09-01-PLAN.md -- Apply command schema-aware wave loop + E2E auto-detection and pre-flight
- [x] 09-02-PLAN.md -- Research command domain completion tracking via `<domain>` and `<domains_synthesized>`
- [x] 09-03-PLAN.md -- Proposal command `<proposal>` display + xml-rule.md extensibility note + ORCH-02 update

### Phase 10: Meta-Agent & Model Tiers
**Goal**: Users interact with a single intelligent entry point that routes work by scope, and agents run on cost-appropriate models based on their tier
**Depends on**: Phase 9
**Requirements**: META-01, META-02, META-03, META-04, TIER-01, TIER-02, TIER-03
**Success Criteria** (what must be TRUE):
  1. `AGENTS.md.hbs` serves as main entry point -- user requests are routed to the appropriate command or agent based on scope assessment
  2. Meta-agent performs scope-check research and routes small changes to mini-apply (1-2 task simplified execution) and large changes to the full research/proposal/apply pipeline
  3. `settings.json` defines model tier categories and each agent's `model:` frontmatter field reflects its tier (reasoning=opus, implementation=sonnet, utility=haiku)
  4. Orchestrator can override agent model at runtime via Task tool's `model` parameter when settings differ from build-time defaults
**Plans**: 3 plans -- completed 2026-02-13

Plans:
- [x] 10-01-PLAN.md -- Model tier infrastructure (settings.json tiers, resolve_tier.py, setting-rule.md, agent frontmatter updates)
- [x] 10-02-PLAN.md -- Meta-agent entry point (AGENTS.md.hbs rewrite with routing logic and mini-apply)
- [x] 10-03-PLAN.md -- Config command + orchestrator tier preloads (judospec:config, setting-rule.md in apply/research/proposal)

### Phase 11: Resume Enhancement & Pipeline Cleanup
**Goal**: Rich status dashboard, dashboard-first resume flow, granular phase state tracking, and mini-apply registry integration
**Depends on**: Phase 6 (cleanup touches settings and hooks modified in Phase 6)
**Requirements**: RESUME-01, RESUME-02 (CLEAN-01, CLEAN-02, CLEAN-03 deferred to Phase 12)
**Success Criteria** (what must be TRUE):
  1. `/judospec:resume` displays per-change status (phase, task progress X/Y, files touched, last activity) in a readable dashboard format
  2. Resume includes a "just checking" exit option that shows status without restoring any session
  3. All pipeline commands (research, proposal, apply) record phase completion in the registry via generalized `phase-complete.py`
  4. Mini-apply changes are tracked in the registry and appear on the status dashboard
  5. AGENTS.md routes status queries directly to the dashboard script without requiring command invocation
  NOTE: CLEAN-01 (dead code), CLEAN-02 (settings audit), CLEAN-03 (lifecycle git delegation) deferred to Phase 12
**Plans**: 3 plans

Plans:
- [x] 11-01-PLAN.md -- Status dashboard subcommand + generalized phase-complete hook
- [x] 11-02-PLAN.md -- Resume dashboard-first flow + hook wiring + docs
- [x] 11-03-PLAN.md -- AGENTS.md routing + mini-apply registry tracking + roadmap updates

## Progress

**Execution Order:**
Phases execute in numeric order: 6 -> 7 -> 8 -> 9 -> 10 -> 11 -> 12 -> 13 -> 14 -> 15 -> 16 -> 17 -> 18 -> 19 -> 20 -> 21 -> 22
(Phases 7 and 8 can potentially run after 6 completes; both depend on 6 but not on each other.)
(Phase 12 can potentially run after Phase 10; it's independent of Phase 11.)

| Phase | Milestone | Plans Complete | Status | Completed |
|-------|-----------|----------------|--------|-----------|
| 1. Guard Hardening | v1.0 | 1/1 | Complete | 2026-02-10 |
| 2. Agent Creation | v1.0 | 5/5 | Complete | 2026-02-10 |
| 3. Proposal Command | v1.0 | 1/1 | Complete | 2026-02-10 |
| 4. Apply Execution Engine | v1.0 | 5/5 | Complete | 2026-02-10 |
| 5. Output Format Validation | v1.0 | 2/2 | Complete | 2026-02-10 |
| 6. Schema Foundation & Validation Hook | v1.1 | 3/3 | Complete | 2026-02-13 |
| 7. Critical Blocker Agents | v1.1 | 2/2 | Complete | 2026-02-13 |
| 8. Pipeline Agent Schemas | v1.1 | 4/4 | Complete | 2026-02-13 |
| 9. Orchestrator Awareness & E2E | v1.1 | 3/3 | Complete | 2026-02-13 |
| 10. Meta-Agent & Model Tiers | v1.1 | 3/3 | Complete | 2026-02-13 |
| 11. Resume & Cleanup | v1.1 | 3/3 | Complete | 2026-02-16 |
| 12. Migrate disallowedTools to allowed-tools | v1.1 | 4/4 | Complete | 2026-02-17 |
| 13. Consumer testing fixes | v1.1 | 6/6 | Complete | 2026-02-17 |
| 14. Serial designer + verifier validation | v1.1 | 5/5 | Complete | 2026-02-18 |
| 15. Apply inline Python + retry fix | v1.1 | 3/3 | Complete | 2026-02-18 |
| 16. Reference fixes + traceability | 4/4 | Complete    | 2026-02-19 | 2026-02-19 |
| 17. Registry & protocol consolidation | 4/4 | Complete    | 2026-02-19 | - |
| 18. Archive + Changelog | 5/5 | Complete    | 2026-02-23 | 2026-02-23 |
| 19. Orchestrator DRY refactoring | 3/3 | Complete    | 2026-02-23 | 2026-02-23 |
| 20. File lifecycle manager | 3/3 | Complete   | 2026-02-23 | 2026-02-23 |
| 21. Add --resume flag to apply command | 5/5 | Complete    | 2026-02-24 | - |
| 22. Pipeline correction commands | 5/5 | Complete    | 2026-02-24 |

### Phase 12: Migrate disallowedTools to allowed-tools with filtered permissions
**Goal**: All commands and agents use the new `allowed-tools` frontmatter format with granular tool filtering instead of the deprecated `disallowedTools` blocklist; docwriter skill teaches the new format
**Depends on**: Phase 10 (agents modified in Phase 10 have model: frontmatter that must be preserved)
**Requirements**: PERM-01, PERM-02, PERM-03, CLEAN-01, CLEAN-02, CLEAN-03
**Success Criteria** (what must be TRUE):
  1. All 6 JUDOSPEC commands (`apply`, `proposal`, `research`, `archive`, `resume`, `help`) use `allowed-tools:` with filtered tool expressions (e.g., `Bash(python *)`, `Task(agent-name)`) instead of `disallowedTools`
  2. All 8 JUDOSPEC agents use granular `tools:` declarations and remove `disallowedTools` -- agents that need restricted tool access use filtered expressions (e.g., `Task(worker, researcher)`)
  3. Docwriter skill templates (`command-template.md`, `agent-template.md`) teach the new `allowed-tools` / filtered `tools:` format and no longer reference `disallowedTools`
  4. OpenSpec specs (`frontmatter-conventions/spec.md` and agent specs) are updated to reflect the new permission model
  5. Dead `judo-deployment` agent removed -- template, fullstack-project.yaml registration, and docs skill deleted (from CLEAN-01)
  6. Settings consumption audit -- hooks that should read settings.json actually do (from CLEAN-02)
  7. Lifecycle hooks (`phase-complete.py`, `archive-change.py`) use git-manager delegation pattern consistently (from CLEAN-03)
**Plans**: 4 plans

Plans:
- [x] 12-01-PLAN.md -- Migrate commands to allowed-tools + update docwriter templates
- [x] 12-02-PLAN.md -- Migrate all 14 agents (frontmatter + body text)
- [x] 12-03-PLAN.md -- Guard hook cleanup + deployment removal + matcher updates
- [x] 12-04-PLAN.md -- Settings consumption audit (CLEAN-02) + lifecycle hook verification (CLEAN-03)

### Phase 13: Consumer testing fixes — inline script extraction, model query guard, visual changelog, context injection

**Goal:** Fix 4 issues found during consumer project testing in ~/webshop: (1) extract all inline Python from commands to scripts/, (2) add guard hook blocking judo-cli queries against non-queryable model files (-psm, -esm, -rdbms, -liquibase), (3) fix visual changelog generation (agents dumping to /dev/null, whole_model.py not called), (4) auto-inject verifier results into backpropagator context
**Depends on:** Phase 12
**Test findings source:** ~/webshop consumer project, dashboard at port 3847, judospec/changes/add-base-entities-to-the-framework/

**Issues:**
1. **MAJOR — Inline Python in commands:** Commands contain inline Python scripts that should be pre-extracted to `.claude/scripts/`. Also: settings.json print script in orchestrator is unnecessary.
2. **MAJOR — PSM model query guard:** judo-cli queries must NEVER target `<model-name>-psm.model`, `<model-name>-esm.model`, `<model-name>-rdbms.model`, `<model-name>-liquibase.model` etc. Only the base `<model-name>.model` is queryable. Need a guard hook on Bash to block these.
3. **MAJOR — Visual changelog broken:** Agents sometimes dump output to /dev/null. `whole_model.py` not called by stop hook to generate model state snapshot. Check VISUAL_CHANGELOG.md in judospec/changes/.
4. **MINOR — Backpropagator context injection:** `inject-change-context.py` should auto-inject verifier results into judo-change-backpropagator context so it has verification data when creating fix tasks.

**Plans:** 6/6 plans complete

Plans:
- [x] 13-01-PLAN.md -- Create new scripts (scan_active_change, update_task_status, manage_registry, update_settings with --read mode) + guard hooks (guard_model_read, guard_model_query) + YAML registration
- [x] 13-02-PLAN.md -- Visual changelog fixes (whole-model.py -q bug + strip.py filtering/sanitization/cap)
- [x] 13-03-PLAN.md -- Apply command inline Python extraction + backpropagator context injection
- [x] 13-04-PLAN.md -- Remaining command inline Python extraction (proposal, resume, config, research)
- [x] 13-05-PLAN.md -- Guard refactoring (model-designer/researcher) + universal guard_model_read.py wiring into all 13 agents
- [x] 13-06-PLAN.md -- Query guard wiring (guard_model_query.py into 8 model-cli agents) + ui.model removal from frontend developer

### Phase 14: Serial model-designer enforcement with verifier-owned build and validation workflow

**Goal:** Restructure the apply pipeline's model editing workflow so that (1) judo-model-designer runs serially (never two designers in parallel), enforced via a Task tool call hook, (2) designer's sole responsibility is editing the model — no build, no validation, (3) judo-verifier owns the full validation cycle: build, transform --load to refresh derived models, trace generated artifacts, and report errors, (4) on build failure verifier delegates back to designer for fixes, (5) agents with judo-model-cli-readonly skill can still run in parallel since they only read, (6) agents with judo-model-cli (write access) have build disabled and defer to verifier
**Depends on:** Phase 13

**Changes:**
1. **MAJOR — Serial designer enforcement:** Add a PreToolUse hook on Task that blocks parallel judo-model-designer dispatches. Only one designer instance may run at a time.
2. **MAJOR — Designer scope reduction:** Strip build/validation from judo-model-designer. Designer edits the model and returns. Validation is not its concern.
3. **MAJOR — Verifier validation ownership:** judo-verifier runs build, executes `transform --load` to refresh derived models in memory, traces that generated artifacts exist, and reports pass/fail with structured errors.
4. **MAJOR — Build-failure delegation loop:** When verifier detects build failure, it delegates back to designer with error context for a fix cycle (verifier -> designer -> verifier).
5. **MINOR — Readonly parallelism preserved:** Agents preloading judo-model-cli-readonly skill (read-only model queries) can still run in parallel. Only judo-model-cli (write) agents are serialized.
6. **Orchestrator scope enforcement:** apply command (orchestrator) never reads model files — it delegates based on returned structured XML values. Agents execute within their own scopes only.

**Plans:** 5/5 plans complete

Plans:
- [x] 14-01-PLAN.md -- Foundation: retry settings, parse_tasks.py flag rename, context injection, verify-retry-limit.py hook
- [x] 14-02-PLAN.md -- Model query guard wiring (guard_model_query.py into 8 model-cli agents)
- [x] 14-03-PLAN.md -- Agent template updates (proposal-writer chaining, verifier mid-pipeline, designer scope, backpropagator naming)
- [x] 14-04-PLAN.md -- Apply command restructure (serial enforcement, T-FINALIZE elimination, fix loop, step renumbering)
- [x] 14-05-PLAN.md -- Gap closure: T-FINALIZE elimination in validator, designer output schema cleanup, acceptance retry counter fix

### Phase 15: Apply inline Python extraction + retry counter fix
**Goal**: Restore zero inline Python convention in apply.md.hbs by making retry counter management fully hook-driven via registry.db, introduce XML deny protocol in xml-rule.md, and fix the broken retry limit recovery flow
**Depends on**: Phase 14 (introduced the inline Python regression)
**Gap Closure**: Closes audit gaps — Integration #1 (inline Python regression), Integration #2 (--reset-retries not implemented), Flow #1 (retry limit recovery)
**Success Criteria** (what must be TRUE):
  1. `judospec_registry.py` has `model_verify_retries` and `acceptance_verify_retries` INTEGER DEFAULT 0 columns in schema migration, plus `get_retry_counters()`, `increment_retry_counter()`, and `reset_retry_counters()` functions
  2. All 4 inline `python3 -c` blocks in apply.md.hbs deleted (not replaced) — hooks handle all retry counter management transparently
  3. New PreToolUse:Skill hook (`reset-retry-counters.py`) resets retry counters to 0 in registry when `/judospec:apply` is invoked, and NEVER denies the Skill call
  4. `verify-retry-limit.py` rewritten to use registry (no state.md/meta.json), atomically increments counter + checks limit on verifier dispatch, and emits XML `<denial>` with `<delegate_to>user</delegate_to>` when limit exceeded
  5. `verify-retry-limit.py` error message updated: "Re-run /judospec:apply to start fresh (counters auto-reset on each run)" with context-appropriate guidance (model vs acceptance)
  6. `xml-rule.md` has new "Hook Denial Protocol" section documenting `<denial>` XML format with `<status>`, `<reason>`, `<delegate_to>` elements
  7. `apply.md.hbs` has generic orchestrator denial handler for `<delegate_to>user</delegate_to>` signals and PreToolUse:Skill hook registered in frontmatter
  8. `reset-retry-counters.py` registered in fullstack-project.yaml with `conditionExpression: "#shouldGenerateAgentCli()"`
**Plans**: 3 plans

Plans:
- [x] 15-01-PLAN.md -- Registry schema migration (retry counter columns + functions) + XML deny protocol in xml-rule.md
- [x] 15-02-PLAN.md -- Hook implementation (reset-retry-counters.py + verify-retry-limit.py rewrite + YAML registration)
- [x] 15-03-PLAN.md -- Apply command cleanup (delete 4 inline Python blocks + add Skill hook + denial handler)

### Phase 16: Cross-cutting reference fixes + traceability update
**Goal**: Fix 3 wiring bugs (script name mismatch, E2E guard, @-reference suffix), migrate all guard hooks to XML `<denial>` format, consolidate scan_active_change.py into manage_registry.py, and add formal requirement IDs with traceability for Phase 16 and Phase 17
**Depends on**: Phase 13 (scripts/guards created there), Phase 15 (XML deny protocol introduced)
**Requirements**: FIX-01, FIX-02, FIX-03, DENY-01, CONSOL-01, CONSOL-02
**Success Criteria** (what must be TRUE):
  1. `research.md.hbs` calls `add_spec.py` (underscore) not `add-spec.py` (hyphen)
  2. `judo-e2e-testing.md.hbs` has `guard_model_query.py` as Bash PreToolUse hook after `guard_model_read.py`
  3. `resume.md.hbs` @-reference uses `@.claude/rules/xml-rule.md` (no `.hbs` suffix)
  4. All guard hooks produce XML `<denial>` format denials via centralized `block_response()` in guard_common.py
  5. `scan_active_change.py` merged into `manage_registry.py --scan-active` / `--scan-active-fallback`; old script and YAML registration removed
  6. REQUIREMENTS.md has FIX-01/02/03, DENY-01, CONSOL-01/02 with traceability; Phase 17 reserved IDs (REG-01/02, SUP-01) added
  7. ROADMAP.md updated with expanded Phase 16 scope and Phase 17 stub
  8. CONSOL-02 (update_state.py elimination) formally deferred to Phase 17 -- state.md read by 10+ components
**Plans**: 4 plans

Plans:
- [x] 16-01-PLAN.md -- Fix 3 wiring bugs (script name, E2E guard hook, @-reference suffix)
- [x] 16-02-PLAN.md -- XML deny migration (centralized block_response() + verify-retry-limit.py raw text)
- [x] 16-03-PLAN.md -- Script consolidation (scan_active_change.py into manage_registry.py)
- [x] 16-04-PLAN.md -- REQUIREMENTS.md + ROADMAP.md traceability update

### Phase 17: Registry & protocol consolidation
**Goal**: Eliminate meta.json and state.md as data sources by migrating all consumers to registry.db, eliminate update_state.py (completing CONSOL-02), and unify supervision_level with the XML deny protocol
**Depends on**: Phase 16 (XML deny format established, script consolidation patterns proven)
**Requirements**: REG-01, REG-02, SUP-01, CONSOL-02
**Success Criteria** (what must be TRUE):
  1. All meta.json data (change_id, phase, status) stored in registry.db; meta.json file no longer created or read
  2. All state.md parsing eliminated; `update_state.py` removed; 6 commands and 4 hooks migrated to registry queries
  3. supervision_level handling produces `<delegate_to>user</delegate_to>` signals through XML deny protocol instead of inline if/else blocks in apply.md.hbs
**Plans**: 4 plans

Plans:
- [x] 17-01-PLAN.md -- Eliminate meta.json + consolidate manage_registry.py into judospec_registry.py
- [ ] 17-02-PLAN.md -- Eliminate state.md + delete update_state.py + migrate 6 commands and 4 hooks to registry
- [ ] 17-03-PLAN.md -- Remove supervision_level + retry settings + gap comparison loop detection
- [x] 17-04-PLAN.md -- Guard audit + comprehensive Phase 17 elimination sweep (completed 2026-02-19)

### Phase 18: Enhance judospec archive with archiver subagent and changelog

**Goal:** Redesign `/judospec:archive` as a richer orchestrator with a new `judo-archiver` subagent that generates changelog entries and merges research, add `judo-summarizer` to apply command for summary generation, and create supporting Python scripts for summary extraction and changelog management
**Depends on:** Phase 17
**Requirements:** ARCH-01, ARCH-02, ARCH-03, ARCH-04, ARCH-05
**Success Criteria** (what must be TRUE):
  1. Apply command generates `judospec/summaries/<change-id>.md` via `judo-summarizer` after successful completion (non-blocking)
  2. Archive command validates summary exists, spawns `judo-archiver` for research merge and changelog, spawns `judo-git-manager` for commit, and uses inline registry state transitions
  3. `judospec/CHANGELOG.md` is maintained in keep-a-changelog format with Model/Frontend/Backend categories
  4. Both new agents have guard hooks, SubagentStop validators, and are registered in fullstack-project.yaml
  5. AGENTS.md.hbs subagent table includes both new agents
**Plans:** 5/5 plans complete

Plans:
- [x] 18-01-PLAN.md -- Create Python scripts (generate_summary, manage_changelog) and guard hooks (summarizer_guard, archiver_guard)
- [x] 18-02-PLAN.md -- Create agent templates (judo-summarizer, judo-archiver) and register all 6 new files in fullstack-project.yaml
- [x] 18-03-PLAN.md -- Integrate judo-summarizer into apply.md.hbs as Step 10
- [x] 18-04-PLAN.md -- Rewrite archive.md.hbs as Task-dispatching orchestrator
- [x] 18-05-PLAN.md -- Update AGENTS.md.hbs, help.md.hbs, REQUIREMENTS.md, ROADMAP.md

### Phase 19: Extract common judospec orchestrator patterns into shared scripts and rule files

**Goal:** Extract 4 duplicated patterns from 7 judospec orchestrator commands into 3 shared rule files and 1 xml-rule section, reducing duplication by ~14% and establishing a convention for future commands via docwriter template
**Depends on:** Phase 18
**Requirements:** DRY-01, DRY-02, DRY-03, DRY-04
**Success Criteria** (what must be TRUE):
  1. Task management protocol extracted to `task-protocol.md` and referenced by 5 commands (apply, research, proposal, resume, help)
  2. Argument parsing + change ID resolution extracted to `arg-resolution.md` and referenced by 4 commands (apply, research, proposal, archive)
  3. Agent dispatch protocol documented in xml-rule.md Agent Dispatch Protocol section, referenced by 4 commands via existing `@.claude/rules/xml-rule.md`
  4. File validation pattern extracted to `file-validation.md` and referenced by 3 commands (apply, proposal, archive)
  5. Docwriter command-template.md teaches new command authors to use shared rules
  6. Before/after line count table shows meaningful reduction across all affected commands
**Plans:** 3/3 plans complete

Plans:
- [x] 19-01-PLAN.md -- Create shared rule files + xml-rule dispatch section + YAML registration
- [x] 19-02-PLAN.md -- Refactor apply, research, proposal commands with rule references
- [x] 19-03-PLAN.md -- Refactor archive, resume, help + docwriter template + requirements + roadmap

### Phase 20: Centralized file lifecycle script (validate/scaffold) with template-driven file creation for all commands and agents

**Goal:** Consolidate all file validation, scaffolding, and creation operations into a single `template_manager.py` with external `.md.hbs` templates, replace 3 separate scripts, and establish a `templating-rule.md` marker protocol for LLM interaction with template-generated files
**Depends on:** Phase 19
**Requirements:** LIFE-01, LIFE-02, LIFE-03, LIFE-04, LIFE-05
**Success Criteria** (what must be TRUE):
  1. `template_manager.py` replaces `add_spec.py`, `scaffold_mini_apply.py`, and `validate_prerequisites.py` with a single subcommand-style CLI using an internal manifest
  2. External templates at `.claude/templates/` use `<!-- FILL: section-name -->` markers and are registered in `fullstack-project.yaml`
  3. `templating-rule.md` documents the marker protocol and is referenced by relevant commands
  4. All 7 callers migrated from old scripts to `template_manager.py` calls
  5. Old scripts removed with YAML registrations deleted, zero references remaining
**Plans:** 3/3 plans complete

Plans:
- [x] 20-01-PLAN.md -- Create template_manager.py, external templates, templating-rule.md, and YAML registrations
- [x] 20-02-PLAN.md -- Migrate all 7 callers (4 commands + AGENTS.md + archiver + docwriter) to template_manager.py
- [x] 20-03-PLAN.md -- Remove old scripts, update REQUIREMENTS.md and ROADMAP.md

### Phase 21: Add --resume flag to apply command

**Goal:** Apply command supports --resume flag that reads durable task state from tasks.md and only executes pending tasks; resume command simplified to status viewer; all ephemeral session storage dependencies eliminated
**Depends on:** Phase 20
**Plans:** 5/5 plans complete

Plans:
- [x] 21-01-PLAN.md -- Extend parse_tasks.py with --pending-only flag
- [ ] 21-02-PLAN.md -- Add --resume flag to apply.md.hbs with branched Step 4
- [ ] 21-03-PLAN.md -- Simplify resume.md.hbs to status viewer
- [ ] 21-04-PLAN.md -- Delete get_tasks.py entirely
- [ ] 21-05-PLAN.md -- Registry cleanup (session UUID removal)

### Phase 22: Add judospec pipeline correction commands (debug, proposal editing, backpropagation interrupts)

**Goal:** Enable pipeline error recovery and mid-flight correction: a new `/judospec:discuss` command for interactive design Q&A (pre-proposal and post-proposal modes), enhanced apply with backpropagation-on-resume for interrupted executions, and template scaffolding for all proposal output files
**Depends on:** Phase 21
**Requirements:** CORR-01, CORR-02, CORR-03, CORR-04, CORR-05, CORR-06
**Success Criteria** (what must be TRUE):
  1. All proposal output files (proposal.md, design.md, tasks.md) scaffolded via template_manager.py with FILL markers
  2. Proposal writer enforces "never assume" with inline GAP markers for unresolved decisions
  3. `/judospec:discuss` command operates in pre-proposal (design Q&A) and post-proposal (gap filling + tasks regeneration) modes
  4. Apply command offers "Describe an issue" option when partial state detected, dispatching backpropagator for correction
  5. Backpropagator supports insert + rewrite of pending tasks while preserving completed task entries
**Plans:** 5/5 plans complete

Plans:
- [x] 22-01-PLAN.md -- Template scaffolding (proposal/design/tasks scaffolds, MANIFEST entries, GAP marker docs)
- [x] 22-02-PLAN.md -- Agent updates (proposal writer GAP protocol, guard/context wiring, backpropagator Mode 2)
- [x] 22-03-PLAN.md -- Discuss command (two-mode orchestrator with pre/post-proposal flows)
- [x] 22-04-PLAN.md -- Apply backpropagation-on-resume (third option in Step 4b, new Step 4e)
- [x] 22-05-PLAN.md -- Wiring + docs (AGENTS.md routing, registry, proposal scaffolding, REQUIREMENTS.md, ROADMAP.md)
