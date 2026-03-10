---
phase: 32-developer-agent-enhancement
plan: "01"
subsystem: agent-hooks
tags: [guard-hooks, python, blueprint-catalog, domain-isolation, developer-agents]

# Dependency graph
requires:
  - phase: 30-blueprint-searcher-agent
    provides: query-catalog.py script and catalog access pattern (blueprint_searcher_guard reference)
  - phase: 31-proposal-writer-enhancement
    provides: blueprint catalog integration pattern with guard-based Bash whitelist
provides:
  - "blueprint-rule.md.hbs: shared documentation rule for blueprint and best-practice workflows"
  - "validate_catalog_command function in model_designer_guard, backend_developer_guard, frontend_developer_guard"
  - "Domain isolation enforcement: each developer agent restricted to its own layer/domain"
  - "Best-practice discovery pattern: list --type best-practice --domain <own-domain>"
  - "Registration of blueprint-rule.md in fullstack-project.yaml"
affects: [33-verifier-backpropagator-summary, future developer agent phases]

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "validate_catalog_command: copied into each guard independently (deferred shared function per user decision)"
    - "--base-dir requirement enforced in all catalog queries"
    - "Cross-layer access blocked at guard level (agent_layer parameter)"
    - "Best-practice discovery: list before implementation, domain-scoped"

key-files:
  created:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs"
  modified:
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model_designer_guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_developer_guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_developer_guard.py.hbs"
    - "judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml"

key-decisions:
  - "validate_catalog_command copied to each guard independently (not shared in guard_common.py) -- per prior user decision to keep guard permissions co-located"
  - "get without --layer allowed freely for best-practice retrieval (agent self-limits based on list domain results)"
  - "blueprint-rule.md.hbs uses no Handlebars expressions -- pure markdown, static content only"

patterns-established:
  - "validate_catalog_command pattern: return on non-catalog commands, block on violations, allow on valid patterns"
  - "Guard Bash validation insertion: add before final allow_response(), after existing checks"
  - "Rule file registration: conditionExpression: '#shouldGenerateAgentCli()' with no permission field"

requirements-completed: [DEV-01, DEV-02, DEV-03, DEV-04]

# Metrics
duration: 2min
completed: 2026-03-10
---

# Phase 32 Plan 01: Developer Agent Enhancement Summary

**Domain-isolated blueprint and best-practice catalog access for model-designer, backend-developer, and frontend-developer agents via guard hook validate_catalog_command with layer enforcement**

## Performance

- **Duration:** 2 min
- **Started:** 2026-03-10T13:36:34Z
- **Completed:** 2026-03-10T13:38:53Z
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments
- Created blueprint-rule.md.hbs (55 lines) documenting both blueprint lookup and best-practice discovery workflows with usage examples
- Extended all three developer guards with validate_catalog_command: enforces --base-dir, domain-scoped list, layer-isolated get
- Registered blueprint-rule.md in fullstack-project.yaml alongside xml-rule.md, task-protocol.md, templating-rule.md
- Maven build passes with all changes (BUILD SUCCESS, 7.3s)

## Task Commits

Each task was committed atomically:

1. **Task 1: Create blueprint-rule.md.hbs and update all three developer guard hooks** - `28751e8` (feat)
2. **Task 2: Register blueprint-rule.md.hbs in fullstack-project.yaml and build** - `edb22ea` (feat)

**Plan metadata:** `(pending)` (docs: complete plan)

## Files Created/Modified
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs` - Shared rule documenting blueprint lookup and best-practice discovery workflows for developer agents
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/model_designer_guard.py.hbs` - Added validate_catalog_command (agent_layer="model", agent_domain="model")
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/backend_developer_guard.py.hbs` - Added validate_catalog_command (agent_layer="backend", agent_domain="backend")
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/hooks/judospec/guards/frontend_developer_guard.py.hbs` - Added validate_catalog_command (agent_layer="frontend", agent_domain="frontend")
- `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` - Registration entry for blueprint-rule.md with shouldGenerateAgentCli() condition

## Decisions Made
- validate_catalog_command function is copied identically into each guard rather than extracted to guard_common.py -- consistent with Phase 32 CONTEXT.md decision to keep permissions co-located
- get command without --layer allowed freely for best-practice retrieval (agent already domain-filtered by list)
- blueprint-rule.md.hbs has no Handlebars expressions (pure markdown, no dynamic content)

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None

## User Setup Required
None - no external service configuration required.

## Self-Check: PASSED

Verified artifacts:
- FOUND: judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs
- FOUND: validate_catalog_command in model_designer_guard.py.hbs (2 occurrences: def + call)
- FOUND: validate_catalog_command in backend_developer_guard.py.hbs (2 occurrences: def + call)
- FOUND: validate_catalog_command in frontend_developer_guard.py.hbs (2 occurrences: def + call)
- FOUND: blueprint-rule.md in fullstack-project.yaml
- FOUND: 28751e8 (Task 1 commit)
- FOUND: edb22ea (Task 2 commit)
- Maven BUILD SUCCESS verified

## Next Phase Readiness
- Developer guard hooks are ready to enforce catalog access in generated projects
- blueprint-rule.md will be generated alongside existing rule files in consumer projects
- Phase 33 (Verifier, Backpropagator & Summary) can proceed -- verifier guard will need similar pattern for detection queries

---
*Phase: 32-developer-agent-enhancement*
*Completed: 2026-03-10*
