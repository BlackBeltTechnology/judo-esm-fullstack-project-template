# Agent Fleet

**Capability:** 15 specialized subagents with per-agent XML output schemas, tool restrictions, guard hooks, and tiered model assignment.

**Status:** Shipped (v1.0 Phase 2 + v1.1 Phases 6-8, 10, 12)

**Implements:** SCHEMA-01..03, XML-01..11, VALID-01..03, TIER-01..03, PERM-01..03

## Agent Inventory

### Reasoning Tier (opus)

| Agent | Purpose | Key XML Fields | Skills |
|-------|---------|---------------|--------|
| `judo-verifier` | Build + acceptance verification | `gaps`, `verification_results` | judo-model-cli-readonly, judo-deployment-docs |
| `judo-proposal-writer` | Research → proposal/tasks.md | `proposal`, `gap_questions` | (none) |
| `judo-model-researcher` | ESM model analysis | `domain` | judo-model-cli-readonly |
| `judo-backend-researcher` | Java backend investigation | `domain` | (none) |
| `judo-frontend-researcher` | React/TS frontend analysis | `domain` | (none) |

### Implementation Tier (sonnet)

| Agent | Purpose | Key XML Fields | Skills |
|-------|---------|---------------|--------|
| `judo-model-designer` | CLI mutations + queries | `task_id`, `files_modified`, `affected_models` | judo-model-cli |
| `judo-backend-developer` | Java custom operations | `task_id`, `files_modified` | (none) |
| `judo-frontend-developer` | React hooks, forms, i18n | `task_id`, `files_modified`, `components_affected` | (none) |
| `judo-change-backpropagator` | Fix task creation | `verdict`, `task_count`, `new_tasks` | (none) |

### Utility Tier (haiku)

| Agent | Purpose | Key XML Fields | Skills |
|-------|---------|---------------|--------|
| `judo-git-manager` | Commit + branch management | `commit` (hash, branch, files_committed, message) | (none) |
| `judo-integration-testing` | @JudoTest patterns | `test_results`, `failures`, `services_tested` | (none) |
| `judo-e2e-testing` | Playwright browser automation | `test_results`, `failures`, `components_tested` | (none) |
| `judo-research-summarizer` | Multi-domain synthesis | `domains_synthesized` | (none) |
| `judo-summarizer` | Change summary generation | `artifacts` | (none) |
| `judo-archiver` | Knowledge merge + changelog | `artifacts` | (none) |

## Agent Architecture Pattern

Every agent follows the same structural pattern:

```
┌─────────────────────────────────────────────────┐
│  Agent Frontmatter (.md.hbs)                     │
│  ├── name, description, model (tier)             │
│  ├── tools: [allowed tool list]                  │
│  ├── permissionMode: dontAsk                     │
│  ├── skills: [preloaded skill bundles]           │
│  │                                               │
│  ├── hooks:                                      │
│  │   ├── PreToolUse:                             │
│  │   │   ├── guard_model_read.py (if reads code) │
│  │   │   ├── guard_model_query.py (if uses Bash) │
│  │   │   ├── <agent>_guard.py (agent-specific)   │
│  │   │   └── mermaid/inject.py (if model access) │
│  │   ├── PostToolUse:                            │
│  │   │   ├── track_files.py (if writes files)    │
│  │   │   ├── <agent>_validator.py (if pipeline)  │
│  │   │   └── mermaid/strip.py (if model access)  │
│  │   └── SubagentStop:                           │
│  │       ├── format_agent_decision.py            │
│  │       │   --output-fields "agent,status,..."  │
│  │       └── mermaid/whole_model.py (if model)   │
│  │                                               │
│  ├── Agent Instructions (body)                   │
│  │   ├── Domain description                      │
│  │   ├── Task Context Pattern                    │
│  │   ├── Key Principles / Constraints            │
│  │   └── CLI Quick Reference (if applicable)     │
│  │                                               │
│  └── ## Output Schema                            │
│      └── Per-agent XML contract with examples    │
└─────────────────────────────────────────────────┘
```

## XML Delegation Protocol

All agents output `<agent_result>` XML:

```xml
<agent_result>
  <agent>agent-name</agent>
  <status>complete|blocked|error</status>
  <artifacts><artifact>path</artifact></artifacts>
  <reason>explanation</reason>
  <!-- agent-specific fields below -->
</agent_result>
```

- **Agents produce XML** -- format_agent_decision.py only validates (fail-open)
- **`--output-fields`** in SubagentStop frontmatter defines the per-agent field contract
- **Commands parse XML** -- each command knows which fields to extract per agent type
- **No centralized schema registry** -- schemas are decentralized in agent files

## Permission Model

- All agents use `tools:` whitelist (positive permission) with `permissionMode: dontAsk`
- All commands use `allowed-tools:` with filtered expressions (e.g., `Task(judo-verifier, ...)`)
- Migrated from `disallowedTools` in Phase 12

## Source Files

15 agent files at `.claude/agents/judo-*.md.hbs`

## Origin

- **Phase 2** (v1.0): 4 new agents (proposal-writer, verifier, backpropagator, git-manager)
- **Phase 5** (v1.0): 5 PostToolUse validators
- **Phase 6** (v1.1): format_agent_decision.py as generic validator, `--output-fields`, `## Output Schema`
- **Phase 7** (v1.1): Verifier + model-designer XML schemas (critical blockers)
- **Phase 8** (v1.1): Remaining 9 agents XML schemas (4 plans)
- **Phase 10** (v1.1): Model tier assignment in frontmatter
- **Phase 12** (v1.1): Permission migration (disallowedTools → allowed-tools/tools)
- **Phase 18** (v1.1): judo-summarizer + judo-archiver agents added
