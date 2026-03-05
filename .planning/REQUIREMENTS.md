# Requirements: JUDOSPEC Workflow v1.2

**Defined:** 2026-03-02
**Core Value:** Structured, safe agent orchestration — sandboxed commands coordinate domain-specific agents with guard hooks, output validators, and context injection.

## v1.2 Requirements

Requirements for v1.2 Minor-Fixes release. Each maps to roadmap phases.

### Build Delegation

- [x] **BUILD-01**: Apply orchestrator explicitly instructs developer agents that they cannot build — only judo-verifier runs `./judo.sh build`
- [x] **BUILD-02**: Developer agent documentation (backend, frontend, integration-testing) removes or clarifies any language that implies agents can or should build
- [x] **BUILD-03**: Verifier guard (`verifier_guard.py`) is confirmed to exempt judo-verifier from `./judo.sh` blocking, and this exemption is documented in the apply command

### Discuss Auto-Research

- [x] **DISC-01**: After initial category decomposition, discuss presents high-priority questions first (architecture, entity design, data flow) with "You decide" delegation option, then batches remaining low-priority questions for bulk delegation via multiSelect
- [x] **DISC-02**: Proposal-writer self-answers all delegated questions (both individual "You decide" and bulk-delegated low-priority) using existing research artifacts -- discuss does NOT spawn researcher agents
- [x] **DISC-03**: Unselected categories and bulk-delegated low-priority questions are ALL auto-filled by proposal-writer in a single finalization dispatch, with `**Source:** Claude's discretion` marking
- [x] **DISC-04**: Question batching reduces interaction count: multi-question AskUserQuestion (up to 4 per call), flat priority sort without category selection step, and single finalization dispatch (2 total dispatches vs current N+1)

### Research Incrementality

- [x] **RSCH-01**: When user selects append mode (existing flow), research command queries `files_touched` from registry.db and compares against source files in previous research output to build a delta list (new + changed files only)
- [x] **RSCH-02**: When not in global mode, research command presents available domains via AskUserQuestion (multiSelect: true) so user picks which domains to research
- [x] **RSCH-03**: In append mode, researchers receive the delta file list and only analyze new/changed source files — if no delta exists (all files already researched and unchanged), research command informs user and asks for guidance on what to research next
- [x] **RSCH-04**: Global mode auto-detects domains as today; targeted mode uses user-selected domains only
- [x] **RSCH-05**: Researchers include a `## Files Analyzed` section in their output listing source file paths they examined, enabling future delta comparison

### CLI Autodetect

- [x] **CLI-01**: judo-model-designer detects missing `judo_cli.jar` at `application/model/target/judo-cli.jar` before attempting CLI commands
- [x] **CLI-02**: When jar is missing, model-designer presents clear instructions to user: run `./judo.sh` to generate it, then resume

### Web Researcher

- [x] **WEB-01**: New `judo-web-researcher` agent exists with WebFetch and WebSearch as primary tools, `## Output Schema` with `--output-fields`, and `<agent_result>` XML response format matching existing researcher pattern
- [x] **WEB-02**: Research command dispatches web researcher only for non-JUDO domains (external libraries, patterns, API docs) and parses its XML response inline
- [x] **WEB-03**: Web researcher has appropriate guard hooks (no file writes except to research output path) and PostToolUse validator hook

### Config Streamlining

- [x] **CONF-01**: Config command uses maximum 2 AskUserQuestion calls per session: first to select which settings to change (multiSelect), second to set all selected values in one go
- [x] **CONF-02**: Config settings are presented as concrete options in AskUserQuestion rather than free-text input

### External Developer

- [x] **EXTDEV-01**: New `judo-external-developer` agent exists with Read, Write, Edit, Grep, Glob, Bash, AskUserQuestion tools, sonnet model, dontAsk permissionMode, and `<agent_result>` XML output matching existing developer pattern
- [x] **EXTDEV-02**: External developer guard blocks all JUDO infrastructure (./judo.sh, mvn, java -jar, judo-cli.jar) and .model file access, while allowing a Bash whitelist (ls, cat, grep, find, head, tail, wc, python3, node, npm, npx, echo, stat, file, diff)
- [x] **EXTDEV-03**: context_files.py maps judo-external-developer to description.md, proposal.md, tasks.md, design.md, research.md, and research/web/ (directory suffix glob convention for *.md files)
- [ ] **EXTDEV-04**: Proposal-writer knows judo-external-developer as a valid agent assignment and only creates external developer tasks when research/web/ files exist for the change
- [ ] **EXTDEV-05**: Backpropagator routes external/non-JUDO gaps to judo-external-developer, fullstack-project.yaml registers agent and guard templates, and research command web domain options show SDD alternative subtext

## Future Requirements

Deferred to future release. Tracked but not in current roadmap.

### Research Enhancements

- **RSCH-06**: Research agents can cross-reference findings with external documentation via web researcher
- **RSCH-07**: Research history dashboard showing what was researched when

### Discuss Enhancements

- **DISC-05**: Discuss tracks previously-asked questions across sessions to avoid repetition
- **DISC-06**: Discuss can spawn web researcher for external knowledge gaps

## Out of Scope

| Feature | Reason |
|---------|--------|
| New orchestrator commands | v1.2 is fixes/improvements to existing commands only |
| Agent-to-agent direct communication | Breaks orchestrator sandbox; commands must mediate |
| Research caching across changes | Complex, low-priority; append mode is sufficient |
| Config UI/dashboard | CLI output is sufficient for settings |

## Traceability

Which phases cover which requirements. Updated during roadmap creation.

| Requirement | Phase | Status |
|-------------|-------|--------|
| BUILD-01 | Phase 23 | Complete |
| BUILD-02 | Phase 23 | Complete |
| BUILD-03 | Phase 23 | Complete |
| CLI-01 | Phase 24 | Complete |
| CLI-02 | Phase 24 | Complete |
| CONF-01 | Phase 24 | Complete |
| CONF-02 | Phase 24 | Complete |
| WEB-01 | Phase 25 | Complete |
| WEB-02 | Phase 25 | Complete |
| WEB-03 | Phase 25 | Complete |
| RSCH-01 | Phase 26 | Complete |
| RSCH-02 | Phase 26 | Complete |
| RSCH-03 | Phase 26 | Complete |
| RSCH-04 | Phase 26 | Complete |
| RSCH-05 | Phase 26 | Complete |
| DISC-01 | Phase 27 | Complete |
| DISC-02 | Phase 27 | Complete |
| DISC-03 | Phase 27 | Complete |
| DISC-04 | Phase 27 | Complete |
| EXTDEV-01 | Phase 28 | Planned |
| EXTDEV-02 | Phase 28 | Planned |
| EXTDEV-03 | Phase 28 | Planned |
| EXTDEV-04 | Phase 28 | Planned |
| EXTDEV-05 | Phase 28 | Planned |

**Coverage:**
- v1.2 requirements: 24 total
- Mapped to phases: 24
- Unmapped: 0

---
*Requirements defined: 2026-03-02*
*Last updated: 2026-03-05 -- EXTDEV-01 through EXTDEV-05 added for Phase 28 (external developer agent, guard, context injection, pipeline integration)*
