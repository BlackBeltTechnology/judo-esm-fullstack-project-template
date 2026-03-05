# Roadmap: JUDOSPEC Workflow Completion

## Milestones

- ✅ **v1.0 JUDOSPEC Execution Pipeline** -- Phases 1-5 (shipped 2026-02-11)
- ✅ **v1.1 Structured Agent Intelligence** -- Phases 6-22 (shipped 2026-02-26)
- 🚧 **v1.2 Minor-Fixes** -- Phases 23-28 (in progress)

## Phases

<details>
<summary>✅ v1.0 JUDOSPEC Execution Pipeline (Phases 1-5) -- SHIPPED 2026-02-11</summary>

- [x] Phase 1: Guard Hardening (1/1 plan) -- completed 2026-02-10
- [x] Phase 2: Agent Creation (5/5 plans) -- completed 2026-02-10
- [x] Phase 3: Proposal Command (1/1 plan) -- completed 2026-02-10
- [x] Phase 4: Apply Execution Engine (5/5 plans) -- completed 2026-02-10
- [x] Phase 5: Output Format Validation (2/2 plans) -- completed 2026-02-10

See: `.planning/milestones/v1.0-ROADMAP.md` for full details.

</details>

<details>
<summary>✅ v1.1 Structured Agent Intelligence (Phases 6-22) -- SHIPPED 2026-02-26</summary>

- [x] Phase 6: Schema Foundation & Validation Hook (3/3 plans) -- completed 2026-02-13
- [x] Phase 7: Critical Blocker Agents (2/2 plans) -- completed 2026-02-13
- [x] Phase 8: Pipeline Agent Schemas (4/4 plans) -- completed 2026-02-13
- [x] Phase 9: Orchestrator Schema Awareness & E2E (3/3 plans) -- completed 2026-02-13
- [x] Phase 10: Meta-Agent & Model Tiers (3/3 plans) -- completed 2026-02-13
- [x] Phase 11: Resume Enhancement & Pipeline Cleanup (3/3 plans) -- completed 2026-02-16
- [x] Phase 12: Migrate disallowedTools to allowed-tools (4/4 plans) -- completed 2026-02-17
- [x] Phase 13: Consumer testing fixes (6/6 plans) -- completed 2026-02-17
- [x] Phase 14: Serial designer + verifier validation (5/5 plans) -- completed 2026-02-18
- [x] Phase 15: Apply inline Python + retry fix (3/3 plans) -- completed 2026-02-18
- [x] Phase 16: Reference fixes + traceability (4/4 plans) -- completed 2026-02-19
- [x] Phase 17: Registry & protocol consolidation (4/4 plans) -- completed 2026-02-19
- [x] Phase 18: Archive + Changelog (5/5 plans) -- completed 2026-02-23
- [x] Phase 19: Orchestrator DRY refactoring (3/3 plans) -- completed 2026-02-23
- [x] Phase 20: File lifecycle manager (3/3 plans) -- completed 2026-02-23
- [x] Phase 21: Add --resume flag to apply command (5/5 plans) -- completed 2026-02-24
- [x] Phase 22: Pipeline correction commands (5/5 plans) -- completed 2026-02-24

See: `.planning/milestones/v1.1-ROADMAP.md` for full details.

</details>

### 🚧 v1.2 Minor-Fixes (In Progress)

**Milestone Goal:** Harden the pipeline with build delegation, incremental research, discuss auto-research, CLI autodetection, web research capability, config UX improvements, and external developer agent.

- [x] **Phase 23: Build Delegation** - Only judo-verifier runs builds; developer agents are explicitly blocked
- [x] **Phase 24: CLI Autodetect & Config Streamlining** - Model-designer detects missing CLI jar; config command uses structured multi-select
- [x] **Phase 25: Web Researcher** - New agent for non-JUDO domain research with WebFetch/WebSearch tools
- [x] **Phase 26: Research Incrementality** - Append-only research mode with targeted domain selection and delta-only analysis
- [x] **Phase 27: Discuss Auto-Research** - Priority-based discuss flow with high/low question batching, single finalization dispatch, and override gate
- [x] **Phase 28: External Developer Agent** - New judo-external-developer agent for non-JUDO features, paired with web researcher (completed 2026-03-05)

## Phase Details

### Phase 23: Build Delegation
**Goal**: Build execution is exclusively owned by judo-verifier -- developer agents never run builds, and the apply orchestrator enforces this boundary
**Depends on**: Nothing (independent fix)
**Requirements**: BUILD-01, BUILD-02, BUILD-03
**Success Criteria** (what must be TRUE):
  1. Apply orchestrator instructions explicitly tell developer agents they cannot run `./judo.sh build` -- only judo-verifier does
  2. Developer agent documentation (backend, frontend, integration-testing) contains no language implying agents can or should build
  3. Verifier guard exempts judo-verifier from `./judo.sh` blocking, and the apply command documents this exemption
**Plans:** 2/2 plans complete

Plans:
- [x] 23-01-PLAN.md -- E2E guard build block + agent template restructure
- [x] 23-02-PLAN.md -- Apply orchestrator Build Delegation section + Step 5b update

### Phase 24: CLI Autodetect & Config Streamlining
**Goal**: Model-designer gracefully handles missing CLI jar with user guidance, and config command completes setting changes in at most 2 interactions
**Depends on**: Nothing (independent fixes)
**Requirements**: CLI-01, CLI-02, CONF-01, CONF-02
**Success Criteria** (what must be TRUE):
  1. When `judo_cli.jar` is missing at `application/model/target/judo-cli.jar`, model-designer detects this before attempting CLI commands and presents clear instructions to the user
  2. Config command uses at most 2 AskUserQuestion calls per session: one multi-select for which settings to change, one for setting all selected values
  3. Config settings are presented as concrete selectable options (not free-text input) in AskUserQuestion prompts
**Plans:** 2/2 plans complete

Plans:
- [x] 24-01-PLAN.md -- CLI autodetect guard hook (guard_common + model_designer_guard)
- [x] 24-02-PLAN.md -- Config streamlining 2-call flow (config.md.hbs rewrite)

### Phase 25: Web Researcher
**Goal**: A new web researcher agent can fetch external documentation and search results for non-JUDO domains, integrated into the research pipeline
**Depends on**: Nothing (new agent, independent of existing pipeline changes)
**Requirements**: WEB-01, WEB-02, WEB-03
**Success Criteria** (what must be TRUE):
  1. `judo-web-researcher` agent exists with WebFetch and WebSearch as primary tools, `## Output Schema` with `--output-fields`, and `<agent_result>` XML response matching existing researcher pattern
  2. Research command dispatches web researcher for non-JUDO domains (external libraries, patterns, API docs) and parses its XML response inline
  3. Web researcher has guard hooks blocking file writes except to research output path, and a PostToolUse validator hook
**Plans:** 2/2 plans complete

Plans:
- [x] 25-01-PLAN.md -- Web researcher agent, guard hook, validator update, scaffold templates, YAML registration
- [x] 25-02-PLAN.md -- Research command integration, template_manager MANIFEST, and summarizer update

### Phase 26: Research Incrementality
**Goal**: Research append mode uses existing `files_touched` tracking from registry.db plus researcher output analysis to build delta lists -- researchers only analyze new/changed files, and inform the user when everything is already covered
**Depends on**: Phase 25 (research command modifications should account for web researcher in roster)
**Requirements**: RSCH-01, RSCH-02, RSCH-03, RSCH-04, RSCH-05
**Success Criteria** (what must be TRUE):
  1. When user selects append mode, research command queries `files_touched` from registry.db and compares against source files listed in previous research output to identify the delta (new + changed files)
  2. Non-global research presents available domains via AskUserQuestion (multiSelect: true) so the user picks which domains to investigate
  3. In append mode, researchers receive only the delta file list and analyze those -- if no delta exists, research command informs user all files are already covered and asks for guidance
  4. Global mode auto-detects domains as before; targeted mode restricts to user-selected domains only
  5. Researchers include a `## Files Analyzed` section in their output listing source file paths examined, enabling future delta comparison
**Plans:** 2/2 plans complete

Plans:
- [x] 26-01-PLAN.md -- Files Analyzed section in all researchers + delta script (research_delta.py)
- [x] 26-02-PLAN.md -- Research command domain selection, no-delta UX, and delta-aware dispatch

### Phase 27: Discuss Auto-Research
**Goal**: Discuss command uses priority-based question flow -- user answers high-priority architecture decisions, delegates low-priority UI/cosmetic details to proposal-writer self-answers from research, reducing total question count and dispatch count
**Depends on**: Phase 23 (build delegation clarifies agent roles), Phase 25 (web researcher available in roster)
**Requirements**: DISC-01, DISC-02, DISC-03, DISC-04
**Success Criteria** (what must be TRUE):
  1. After initial decomposition, discuss presents high-priority questions first with "You decide" delegation option, then batches low-priority for bulk delegation
  2. Proposal-writer self-answers delegated questions using existing research artifacts (no researcher spawning from discuss)
  3. Unselected categories and bulk-delegated low-priority questions auto-filled by proposal-writer in single finalization dispatch
  4. Question batching (multi-question AskUserQuestion, flat priority sort, no category selection step) reduces interaction count
**Plans:** 2/2 plans complete

Plans:
- [x] 27-01-PLAN.md -- Proposal-writer priority + self-answer mode, design scaffold Source field, DISC requirements rewrite
- [x] 27-02-PLAN.md -- Discuss command priority-based flow restructure (Steps 3-5 rewrite)

### Phase 28: External Developer Agent
**Goal**: A new judo-external-developer agent implements non-JUDO features (external library integrations, web components, utility scripts, configuration) within the JUDOSPEC pipeline, with its own guard, context injection, and file tracking -- paired with the existing judo-web-researcher
**Depends on**: Phase 25 (web researcher exists), Phase 27 (proposal-writer has priority flow)
**Requirements**: EXTDEV-01, EXTDEV-02, EXTDEV-03, EXTDEV-04, EXTDEV-05
**Success Criteria** (what must be TRUE):
  1. `judo-external-developer` agent exists with standard developer tools, sonnet model, dontAsk permission, and `<agent_result>` XML output matching existing developer pattern
  2. External developer guard blocks all JUDO infrastructure (./judo.sh, mvn, java -jar, judo-cli.jar) and .model file access, while allowing a Bash whitelist for general development
  3. context_files.py maps judo-external-developer to change artifacts including research/web/ with directory suffix glob convention
  4. Proposal-writer knows judo-external-developer as valid agent and only assigns it when research/web/ files exist
  5. Backpropagator routes external/non-JUDO gaps to judo-external-developer, and fullstack-project.yaml registers both templates
**Plans:** 2/2 plans complete

Plans:
- [ ] 28-01-PLAN.md -- External developer agent template, guard hook, and context_files.py extension
- [ ] 28-02-PLAN.md -- Pipeline integration (proposal-writer, backpropagator, YAML registry, research SDD subtext)

## Progress

**Execution Order:**
Phases execute in numeric order: 23 -> 24 -> 25 -> 26 -> 27 -> 28
(Phases 23 and 24 are independent and could execute in either order. Phase 28 plans are both Wave 1 and can execute in parallel.)

| Phase | Milestone | Plans Complete | Status | Completed |
|-------|-----------|----------------|--------|-----------|
| 1. Guard Hardening | v1.0 | 1/1 | Complete | 2026-02-10 |
| 2. Agent Creation | v1.0 | 5/5 | Complete | 2026-02-10 |
| 3. Proposal Command | v1.0 | 1/1 | Complete | 2026-02-10 |
| 4. Apply Execution Engine | v1.0 | 5/5 | Complete | 2026-02-10 |
| 5. Output Format Validation | v1.0 | 2/2 | Complete | 2026-02-10 |
| 6. Schema Foundation | v1.1 | 3/3 | Complete | 2026-02-13 |
| 7. Critical Blocker Agents | v1.1 | 2/2 | Complete | 2026-02-13 |
| 8. Pipeline Agent Schemas | v1.1 | 4/4 | Complete | 2026-02-13 |
| 9. Orchestrator & E2E | v1.1 | 3/3 | Complete | 2026-02-13 |
| 10. Meta-Agent & Tiers | v1.1 | 3/3 | Complete | 2026-02-13 |
| 11. Resume & Cleanup | v1.1 | 3/3 | Complete | 2026-02-16 |
| 12. Permission Migration | v1.1 | 4/4 | Complete | 2026-02-17 |
| 13. Consumer Testing Fixes | v1.1 | 6/6 | Complete | 2026-02-17 |
| 14. Serial Designer | v1.1 | 5/5 | Complete | 2026-02-18 |
| 15. Python Extraction + Retry | v1.1 | 3/3 | Complete | 2026-02-18 |
| 16. Reference + Traceability | v1.1 | 4/4 | Complete | 2026-02-19 |
| 17. Registry Consolidation | v1.1 | 4/4 | Complete | 2026-02-19 |
| 18. Archive + Changelog | v1.1 | 5/5 | Complete | 2026-02-23 |
| 19. DRY Refactoring | v1.1 | 3/3 | Complete | 2026-02-23 |
| 20. File Lifecycle | v1.1 | 3/3 | Complete | 2026-02-23 |
| 21. Apply --resume | v1.1 | 5/5 | Complete | 2026-02-24 |
| 22. Pipeline Correction | v1.1 | 5/5 | Complete | 2026-02-24 |
| 23. Build Delegation | v1.2 | Complete    | 2026-03-03 | 2026-03-03 |
| 24. CLI Autodetect & Config | v1.2 | Complete    | 2026-03-03 | 2026-03-03 |
| 25. Web Researcher | v1.2 | Complete    | 2026-03-03 | 2026-03-03 |
| 26. Research Incrementality | v1.2 | 2/2 | Complete | 2026-03-03 |
| 27. Discuss Auto-Research | v1.2 | Complete    | 2026-03-03 | 2026-03-03 |
| 28. External Developer | 2/2 | Complete   | 2026-03-05 | -- |
