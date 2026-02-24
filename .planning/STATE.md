# Project State

## Project Reference

See: .planning/PROJECT.md (updated 2026-02-12)

**Core value:** Structured, safe agent orchestration -- sandboxed commands coordinate domain-specific agents with guard hooks, output validators, and context injection.
**Current focus:** Phase 22 -- Add judospec pipeline correction commands

## Current Position

Phase: 22 of 22 (Add judospec pipeline correction commands)
Plan: 5 of 5 in current phase (5/5 complete)
Status: Complete
Last activity: 2026-02-24 - Completed 22-05: wiring + docs (AGENTS.md routing, registry, REQUIREMENTS, ROADMAP)

Progress: [############################################################] 75/75 plans (5/5 phase 22)

## Performance Metrics

**v1.0 Velocity (reference):**
- Total plans completed: 14
- Average duration: 2.7min
- Total execution time: 0.63 hours
- Commits: 28
- Files modified: 39

**v1.1:**
- Total plans completed: 24
- Total execution time: 0.93 hours

| Phase | Plan | Duration | Tasks | Files |
|-------|------|----------|-------|-------|
| 06 | 01 | 1.1min | 1 | 1 |
| 06 | 02 | 2.1min | 1 | 7 |
| 06 | 03 | 3.4min | 2 | 8 |
| 07 | 01 | 1.5min | 1 | 1 |
| 07 | 02 | 2.5min | 2 | 3 |
| 08 | 01 | 1.5min | 1 | 2 |
| 08 | 02 | 1.5min | 1 | 2 |
| 08 | 03 | 2.5min | 2 | 5 |
| 08 | 04 | 3.1min | 2 | 3 |
| 09 | 02 | 1.6min | 1 | 1 |
| 09 | 01 | 5.2min | 2 | 1 |
| 09 | 03 | 1.4min | 2 | 3 |
| 10 | 01 | 2.5min | 2 | 15 |
| 10 | 02 | 2.2min | 1 | 1 |
| 10 | 03 | 1.9min | 2 | 5 |
| 11 | 01 | 2.2min | 2 | 2 |
| 11 | 02 | 3.3min | 3 | 4 |
| 11 | 03 | 1.9min | 2 | 2 |
| 12 | 01 | 2min | 2 | 8 |
| 12 | 02 | 3.0min | 2 | 13 |
| 12 | 03 | 4.6min | 2 | 24 |
| 12 | 04 | 1.6min | 1 | 1 |
| 13 | 01 | 4min | 3 | 8 |
| 13 | 02 | 3.5min | 2 | 2 |
| 13 | 03 | 3.9min | 2 | 1 |
| 13 | 04 | 2.1min | 2 | 3 |
| 13 | 05 | 3.4min | 2 | 15 |
| 13 | 06 | 2min | 2 | 8 |
| 14 | 01 | 2.1min | 2 | 5 |
| 14 | 02 | 0min | 0 | 0 |
| 14 | 03 | 3.1min | 2 | 4 |
| 14 | 04 | 5.4min | 1 | 1 |
| 14 | 05 | 2.1min | 3 | 3 |
| 15 | 01 | 1.5min | 2 | 2 |
| 15 | 02 | 2.5min | 2 | 3 |
| 15 | 03 | 2.9min | 2 | 1 |
| 16 | 01 | 1.2min | 2 | 3 |
| 16 | 02 | 1.3min | 2 | 2 |
| 16 | 03 | 2.3min | 2 | 5 |
| 16 | 04 | 3.2min | 2 | 2 |
| 17 | 01 | - | 2 | 9 |
| 17 | 02 | 2min | 0 | 0 |
| 17 | 03 | 10.8min | 3 | 22 |
| 17 | 04 | 1min | 2 | 0 |
| 18 | 01 | 3min | 2 | 4 |
| 18 | 02 | 2min | 2 | 3 |
| 18 | 03 | 2min | 1 | 1 |
| 18 | 04 | 1min | 1 | 1 |
| 18 | 05 | 3min | 2 | 4 |
| 19 | 01 | 2min | 2 | 5 |
| 19 | 02 | 3min | 2 | 3 |
| 19 | 03 | 4min | 2 | 6 |
| 20 | 01 | 3min | 2 | 12 |
| 20 | 02 | 2min | 2 | 7 |
| 20 | 03 | 2min | 2 | 4 |
| 21 | 01 | 3min | 2 | 1 |
| 21 | 02 | 2min | 2 | 1 |
| 21 | 03 | 2min | 1 | 1 |
| 21 | 04 | 1min | 1 | 2 |
| 21 | 05 | 2min | 2 | 2 |
| Phase 22 P01 | 2min | 2 tasks | 6 files |
| Phase 22 P02 | 2min | 2 tasks | 4 files |
| Phase 22 P04 | 1min | 1 tasks | 1 files |
| Phase 22 P03 | 2min | 2 tasks | 2 files |
| Phase 22 P05 | 2min | 2 tasks | 5 files |

## Accumulated Context

### Decisions

All v1.0 decisions archived in PROJECT.md Key Decisions table with outcomes.
v1.1 pending decisions: AGENTS.md as main entry point, relative model tiers, mini-apply for small changes.

**Phase 6 decisions:**
- format-agent-decision.py becomes pure validator -- zero XML generation, zero agent-specific logic
- --output-fields CLI argument is sole source of truth for expected fields
- Transcript JSONL scanning with defensive multi-path content extraction
- Warnings output as `<validation_warnings>` XML to stdout
- All 7 agents get identical core fields: agent,status,artifacts,reason (extensions deferred to Phases 7-8)
- ## Output Schema replaces ## Completion -- self-contained XML output contracts per agent
- @xml-rule.md removed from agent bodies -- agents no longer load full protocol doc
- git-manager ## Completion replaced with ## Output Schema (XML output replaces plain-text format)
- xml-rule.md scoped to commands-only via header comment and title update
- Three-layer documentation complete: agent Output Schema / xml-rule.md for commands / per-command extensions

**Phase 7 decisions:**
- Three XML examples per agent: primary success, alternate success, error -- covers all outcome states
- Gap absence = pass convention: omit `<gaps>` element when all criteria pass, validator warns but does not block
- Verification result categories: must_haves, artifacts_check, build -- maps to plan must_haves structure
- File paths project-root-relative in XML (e.g., `judospec/changes/CHANGE_ID/verification.md`)
- No `<build>` field for model-designer -- verifier owns build verification
- Query-only tasks omit files_modified and affected_models; validator warnings are expected
- T-FINALIZE used as task_id for finalize sequence tasks

**Phase 8 decisions:**
- Backend-developer gets task_id + files_modified only (no build field) per CONTEXT.md
- Frontend-developer component tracking uses attribute syntax: `<component change="modified|created">Name</component>`
- Artifact paths updated from change-relative to project-root-relative per Phase 7 convention
- Test agent failures is plain integer count; detailed errors go to artifact log files (integration-test-results.log / e2e-test-results.log)
- test_results, failures, and coverage fields omitted on infrastructure error (validator warns, acceptable)
- Researcher domain field always present even on error -- orchestrator uses it for completion tracking
- Proposal path is convenience duplicate of artifacts entry for orchestrator status display
- domains_synthesized uses domain sub-elements matching researcher domain values (model, backend, frontend)
- Backpropagator new_tasks uses child elements (id, description, severity, agent, source) not attributes
- Git-manager commit includes files_committed count (Claude's Discretion, useful for orchestrator summary)
- Fix task IDs continue original tasks.md numbering as single sequence
- Verdict vs status distinction: status=complete/error/blocked (agent execution), verdict=pass/fail (domain assessment)
- REQUIREMENTS.md XML-03 through XML-11 corrected to match CONTEXT.md decisions

**Phase 9 decisions:**
- Dispatch prompts simplified: no output format instructions, agents know their contract via Output Schema
- xml-rule.md extensibility section added per Claude's Discretion from CONTEXT.md
- ORCH-02 reworded: agents know XML contract via Output Schema sections, dispatch prompts focus on the task
- Research domain tracking uses three lists (dispatched/completed/failed) for set-based completion check
- Partial failures pass only completed domain references to summarizer
- Step 9 summary uses <reason> from researcher agent_result for domain detail descriptions
- Apply Steps 5-10 use inline per-agent-type XML field parsing (no output format instructions in dispatch prompts)
- Gaps presence/absence determines verifier pass/fail in apply Step 7 (not status text)
- Backpropagator parsing uses verdict/task_count/new_tasks structured XML with task child elements
- Git-manager parsing uses commit sub-elements (hash, branch, files_committed, message)
- E2E auto-detected from frontend agent type or application/frontend-react/ file paths
- Backend pre-flight (build+start) gates E2E dispatch; skips build if T-FINALIZE passed
- E2E failures route to backpropagation loop (not a hard gate)
- Task Management Protocol renumbered: E2E item 7, finalize 8, verification 9, backpropagation 10, commit+summary 11
- Cumulative wave progress tracking displays wave count, task progress, and file counts after each wave

**Phase 10 decisions:**
- Three-tier model system: reasoning=opus, implementation=sonnet, utility=haiku
- resolve_tier.py for display/logging only -- agent model: frontmatter is source of truth
- Default fallback to sonnet (implementation tier) for unknown agents
- AGENTS.md.hbs rewritten as active routing meta-agent with 4-step decision tree (not passive delegation guide)
- Routing: keyword overrides -> scope signals -> route -> magnitude guard
- Mini-apply uses 7-step inline execution with judospec/quick/ directory structure
- Full pipeline always recommends commands, never auto-executes
- Subagent table expanded with tier annotations (reasoning/implementation/utility)
- 7 commands in reference table (research, proposal, apply, resume, archive, config, help)
- Config command uses inline Python to read/write settings.json (consistent with other commands)
- Config note clarifies model: frontmatter is source of truth, settings.json is for display/logging

**Phase 11 decisions:**
- Status dashboard imports get_tasks.py internally (not subprocess) for task progress
- COMMAND_PHASE_MAP excludes archive (own hook) and resume (read-only)
- NEXT_STEP_MAP uses {cid} placeholder replaced at render time
- Default fallback for unknown phases: "Unknown phase: {phase}"
- Dashboard-first resume: show ANSI dashboard FIRST, then Yes/No prompt to resume or exit
- "Just checking" path has zero registry side effects (read-only exit)
- All 3 pipeline commands (research, proposal, apply) now wire phase-complete.py as Stop hook
- STATUS queries route directly to judospec_registry.py status script, bypassing command invocation
- Mini-apply uses deterministic session UUID pattern mini-apply-<slug> (task progress shows N/A)
- CLEAN-01/02/03 deferred to Phase 12 in both requirements list and traceability table

**Phase 12 decisions:**
- Per-command Task filters list exactly the agents each command dispatches (not a shared superset)
- Config command gets explicit allowed-tools: Bash (previously bare frontmatter)
- Docwriter templates use generic examples per locked CONTEXT.md decision
- Agent template teaches permissionMode: dontAsk as standard for restricted agents
- Dead settings removed entirely (not annotated) since JSON does not support comments
- CLEAN-03 closed by verification audit: lifecycle hooks already compliant with git-manager delegation
- Positive-framing for constraints: body text references tools: list instead of saying disallowed
- Researchers reordered tools to canonical Read, Write, Grep, Glob, Bash order
- Guard matchers aligned to match only tools in agent's tools: allowlist (no dead-code matchers)
- CLEAN-01 closed: judo-deployment agent removed (8 templates, 15 YAML entries, 1 AGENTS.md row)

**Phase 13 decisions:**
- Error logging to judospec/.logs/mermaid-hooks.log with [timestamp] [hook-name] prefix
- Sanitize mermaid content before validation (removes [INFO]/[ERROR]/[WARN]/JSON lines)
- Entry cap is 100 with oldest-first eviction via post-write rotation
- Hooks wrap main in try/except and always exit 0 (TRACKING convention preserved)
- Extracted scripts import judospec_registry.py directly (not subprocess) for registry access
- guard_model_read.py is a thin wrapper around guard_common.py -- no new logic
- guard_model_query.py uses regex to extract -m argument and validates against base model allowlist
- update_task_status.py handles both existing and missing status fields in tasks.md YAML
- guard_model_read.py wired as first PreToolUse hook in all 13 agents with matcher Read|Grep|Write|Edit|Bash
- Agent-specific guards (model-designer, model-researcher) stripped of .model protection, retaining only domain-specific validation
- Step 9 registry query replaced with git status (git-manager handles file collection natively)
- Zero inline Python convention: all command templates delegate to .claude/scripts/ for Python logic
- Backpropagator dispatch includes @verification.md reference and gap count for informed fix task creation
- guard_model_query.py positioned after guard_model_read.py and before agent-specific guards (three-layer ordering)
- Removed ui.model extract-ui example from frontend developer per locked decision
- Serial enforcement is template-embedded rule (not settings-driven): wave loop checks for in-progress judo-model-designer before dispatch
- T-VERIFY-MODEL failure handling integrated into wave loop step 5g (mid-pipeline fix loop, not separate step)
- End-pipeline build skipped when has_verify_model true and no backend/frontend tasks ran (prevents double-build)

**Phase 15 decisions:**
- Denial handler placed as top-level subsection in Orchestrator Instructions (before Step 1) for pipeline-wide applicability
- Wave progress display updated to remove meta.json reference -- fix cycle tracking uses T-VERIFY-MODEL reset detection instead
- Zero inline Python convention fully enforced in apply.md.hbs: all 4 blocks deleted, all retry management delegated to hooks

**Phase 16 decisions:**
- XML wrapping centralized in block_response() rather than modifying each guard file individually
- verify-retry-limit.py converted from pre-constructed XML to raw text to prevent double-wrapping
- scan_active_change.py functionality merged into manage_registry.py as --scan-active and --scan-active-fallback subcommands, output contract preserved
- Phase 17 reserved with 4 requirements (REG-01/02, SUP-01, CONSOL-02) for meta.json/state.md elimination
- CONSOL-02 formally deferred to Phase 17 due to 10+ components reading state.md

**Phase 14 decisions:**
- verify-retry-limit.py detects verification type from prompt keywords (T-VERIFY-MODEL for model, acceptance keywords for end-pipeline)
- Missing settings.json or meta.json handled gracefully with defaults (allow through, not block)
- verification.md placed after tasks.md in CONTEXT_FILES ordering (produced after tasks are created)
- Proposal writer chains ALL model tasks sequentially regardless of entity relationships (simplicity over optimization)
- Verifier uses same agent_result XML schema for both mid-pipeline and end-pipeline verification
- Model designer error example updated from build-failure-during-finalize to CLI-mutation-failure
- Backpropagator distinguishes fix types via orchestrator dispatch prompt context (not self-detection)

**Phase 21 decisions:**
- Status field defaults to pending when missing (backward compat with pre-resume tasks.md)
- in_progress status treated as pending (session died mid-task, needs re-execution)
- Completed task IDs removed from blockedBy arrays; failed IDs retained with _blocked_by_failure cascade flag
- [Phase 21]: Step 4 branches into Normal mode and Resume mode subsections with #### headings
- [Phase 21]: Deleted get_tasks.py entirely per CONTEXT.md decision (no deprecation notice)
- [Phase 21]: Kept get_change_by_session() despite plan -- active callers in whole_model.py.hbs and strip.py.hbs
- [Phase 21]: Kept update_files_touched() with session_uuid signature -- active caller in track_files.py.hbs
- [Phase 22]: discuss MANIFEST entry outputs only design.md (not proposal.md or tasks.md) to prevent overwriting existing proposal files in post-proposal mode
- [Phase 22]: GAP markers use question text (not labels) to describe what needs clarification, enabling meaningful Q&A resolution via discuss command
- [Phase 22]: GAP markers use HTML comment format for invisible rendering in markdown, discoverable by /judospec:discuss
- [Phase 22]: Backpropagator Mode 2 preserves completed tasks verbatim while enabling read-then-rewrite for pending tasks in issue correction
- [Phase 22]: After backpropagation-on-resume, route to fresh apply (4c) not continue (4d) -- backpropagator may rewrite pending tasks
- [Phase 22]: discuss command uses template_manager.py --command proposal to detect post-proposal mode (proposal.md existence)
- [Phase 22]: discuss command positioned after proposal in fullstack-project.yaml (logically extends proposal workflow)
- [Phase 22]: CORR-06 wiring covers AGENTS.md routing, registry NEXT_STEP_MAP, and proposal scaffolding as final integration plan

### Roadmap Evolution

- v1.0 phases 1-5 shipped and archived to `.planning/milestones/v1.0-ROADMAP.md`
- v1.1 phases 6-11 created: Schema Foundation -> Critical Blockers -> Pipeline Agents -> Orchestrator+E2E -> Meta-Agent+Tiers -> Resume+Cleanup
- Phases 7 and 8 are independent after Phase 6 (can be parallelized or reordered)
- Phase 12 added: Migrate disallowedTools to allowed-tools with filtered permissions (independent of Phase 11)
- Phase 13 added: Consumer testing fixes — inline script extraction, model query guard, visual changelog, context injection (from ~/webshop testing)
- Phase 14 added: Serial model-designer enforcement with verifier-owned build/validation workflow — no parallel designers, designer only edits, verifier owns build+transform+trace, build-failure delegation loop
- Phase 16 expanded: from 3 wiring fixes to 6 requirements (FIX-01/02/03, DENY-01, CONSOL-01/02) covering XML deny migration and script consolidation
- Phase 17 reserved: Registry & protocol consolidation (REG-01/02, SUP-01, CONSOL-02) for meta.json/state.md elimination
- Phase 18 added: Enhance judospec archive with archiver subagent and changelog
- Phase 19 added: Extract common judospec orchestrator patterns into shared scripts and rule files
- Phase 20 added: Centralized file lifecycle script (validate/scaffold) with template-driven file creation for all commands and agents
- Phase 21 added: Add --resume flag to apply command
- Phase 22 added: Add judospec pipeline correction commands (debug, proposal editing, backpropagation interrupts)

### Quick Tasks Completed

| # | Description | Date | Commit | Directory |
|---|-------------|------|--------|-----------|
| 1 | Fix apply.md.hbs Step 7 to read verification results from verification.md instead of expecting gaps XML element | 2026-02-11 | 6313bd5 | [1-fix-apply-md-hbs-step-7-to-read-verifica](./quick/1-fix-apply-md-hbs-step-7-to-read-verifica/) |
| 2 | Create docwriter-workflow.md for judospec:help skill | 2026-02-11 | 26d0dea | [2-analyze-judospec-state-and-create-workfl](./quick/2-analyze-judospec-state-and-create-workfl/) |
| 3 | Extract inline Python YAML parser from apply.md Step 4 into standalone parse_tasks.py with activeForm derivation | 2026-02-13 | 4623b95 | [3-add-python-script-to-parse-tasks-md-for-](./quick/3-add-python-script-to-parse-tasks-md-for-/) |
| 5 | Replace all inline $CLAUDE_PROJECT_DIR with relative paths in 7 template files (15 references) | 2026-02-16 | 2c12ff6 | [5-replace-all-inline-bash-claude-project-d](./quick/5-replace-all-inline-bash-claude-project-d/) |
| 6 | Fix mini-apply auto-archive: add status='archived' to Step 7 completion UPDATE in AGENTS.md.hbs | 2026-02-16 | 87c4761 | [6-fix-mini-apply-auto-archive-in-agents-md](./quick/6-fix-mini-apply-auto-archive-in-agents-md/) |
| 7 | Remove all file-based logging infrastructure from JUDOSPEC templates (log_error, Python logging, judospec/.logs/) | 2026-02-20 | bf00666 | [7-remove-logging-infrastructure-from-judos](./quick/7-remove-logging-infrastructure-from-judos/) |
| 8 | Extract mini-apply inline Python into scaffold_mini_apply.py and update_quick_state.py scripts | 2026-02-20 | bb7f9c4 | [8-mini-apply-new-script-inside-claude-scri](./quick/8-mini-apply-new-script-inside-claude-scri/) |
| 9 | Block build commands (mvn, judo.sh) in researcher guard hooks with explicit error messages | 2026-02-20 | 0ea5f36 | [9-block-build-commands-judo-sh-build-mvn-c](./quick/9-block-build-commands-judo-sh-build-mvn-c/) |

### Pending Todos

1. **Enhance judospec archive with archiver subagent and changelog** (area: judospec) -- redesign archive command with judo-archiver subagent, summary generation, changelog append, inline registry script, git-manager commit
2. **Enforce custom operation file placement in backend developer agent docs** (area: tooling) -- add explicit prohibition in agent-docs/backend against writing to .generated-files paths; mirror skill enforcement language
3. **Make judospec commands check pending todos after resume** (area: judospec) -- enhance resume.md.hbs to surface pending todos and route to next action after context restoration

### Blockers/Concerns

None.

**Phase 17 decisions:**
- meta.json fully eliminated: write_meta_json() deleted, no template reads or scans meta.json
- manage_registry.py absorbed into judospec_registry.py as 5 new subcommands (get-active, get-active-json, list-active, delete, update-phase)
- inject-change-context.py Strategy 2 changed from meta.json scan to registry query via get_active_changes()
- All commands use 3-step resolution: argument → registry get-active → prompt user (no file fallbacks)
- Plan 17-01 already completed all state.md/update_state.py migrations; 17-02 verified with 8-point validation (zero code changes needed)
- Gap comparison replaces counter-based MAX_RETRIES=3 for backpropagation loop detection (normalized gap text comparison)
- Workflow settings flattened: max_concurrent and auto_commit in single workflow object (removed agents/integration nesting)
- Old SQLite columns (model_verify_retries, acceptance_verify_retries) left inert; new verify_retries column is unified counter
- supervision_level completely removed from all templates (settings, guards, commands, scripts, AGENTS.md)
- All 8 guards confirmed compliant with block_response() -- audit-only, no code changes needed
- Phase 17 acceptance gate passed: comprehensive elimination sweep confirms zero references to removed patterns

**Phase 18 decisions:**
- Both guards use 'judospec/' path prefix + .md suffix check for Read, consistent with research recommendation
- Archiver guard allows three write paths: CHANGELOG.md, research/*.md, summaries/*.md
- YAML parsing reuses the line-based pattern from parse_tasks.py (not external YAML library)
- Category detection maps agent names to Model/Frontend/Backend categories with fixed ordering
- Step 10 placed after completion summary (Step 9) as final non-blocking step per CONTEXT.md decision
- Task Management Protocol renumbered: summary generation is task 10, commit+display is task 11 (was 10)
- State transition (Step 5) runs BEFORE archiver dispatch -- change is archived regardless of archiver outcome
- Git-manager failure uses defer_to_user with two options: keep archived + manual commit, or revert to applied status

**Phase 19 decisions:**
- Rule files are pure markdown with zero Handlebars variables (protocol docs not dependent on model context)
- Registry phase transitions included in task-protocol.md for single-source-of-truth despite CONTEXT.md noting they could stay inline
- Agent Dispatch Protocol kept as a section in existing xml-rule.md rather than a separate file per CONTEXT.md
- Command-specific TaskCreate lists kept inline with section heading linking to shared protocol via @ reference
- Research flag-based routing kept inline since it extends the standard 3-step resolution; shared arg-resolution.md referenced for the common path
- archive.md.hbs gets arg-resolution + file-validation only (no task-protocol since no TaskCreate/TaskUpdate/TaskList)
- resume.md.hbs gets task-protocol only (unique dashboard-first arg resolution, no file validation)
- help.md.hbs gets task-protocol only (reads pipeline state differently, no arg resolution or file validation)
- Docwriter command-template.md teaches which rules to include based on command type

**Phase 20 decisions:**
- HTML comment markers (`<!-- FILL: section-name -->`) for LLM fill-in sections -- invisible in rendered markdown, no HBS collision
- Separate append template files (e.g., research-model-append.md) rather than subsection extraction from main templates
- MANIFEST dict as single source of truth for file lifecycle -- maps commands to prerequisites and outputs
- All callers updated in-place with identical JSON output contract -- no downstream parsing changes needed
- No code changes needed beyond deletions for Plan 03 -- all callers were already migrated in Plan 02

## Session Continuity

Last session: 2026-02-24
Stopped at: Completed 22-05-PLAN.md (wiring + docs -- Phase 22 complete)
Resume file: .planning/phases/22-add-judospec-pipeline-correction-commands-debug-proposal-editing-backpropagation-interrupts/22-05-SUMMARY.md
