# JUDOSPEC Pipeline Overview

**Capability:** The complete AI-orchestrated spec-driven development pipeline that ships as part of the JUDO ESM Fullstack Project Template.

**Status:** Shipped (v1.0 + v1.1)

## What It Is

JUDOSPEC is an embedded SDLC pipeline that lives inside `.claude/` of every generated JUDO consumer project. When a developer generates a project from the judo-esm-fullstack-project-template, they receive a complete Claude Code agent system that transforms natural language change requests into verified, committed code -- through structured research, proposals, wave-based execution, verification, and archival.

## System Boundaries

```
┌─────────────────────────────────────────────────────────────────────┐
│  JUDOSPEC Pipeline (.claude/ in consumer project)                   │
│                                                                     │
│  ENTRY                                                              │
│  ├── AGENTS.md       Universal entry point & request router         │
│  │                                                                  │
│  COMMANDS (orchestrators)                                           │
│  ├── /judospec:research    Multi-domain parallel research           │
│  ├── /judospec:proposal    Structured execution plan creation       │
│  ├── /judospec:discuss     Iterative design Q&A with gap analysis   │
│  ├── /judospec:apply       Wave-based task execution engine         │
│  ├── /judospec:archive     Knowledge merge + changelog + cleanup    │
│  ├── /judospec:status      Read-only registry dashboard             │
│  ├── /judospec:config      Model tier + workflow settings           │
│  └── /judospec:help        Usage guide                              │
│                                                                     │
│  AGENTS (15 subagents across 3 tiers)                               │
│  ├── reasoning:       verifier, proposal-writer, 3x researchers     │
│  ├── implementation:  model-designer, backend-dev, frontend-dev,    │
│  │                    backpropagator                                 │
│  └── utility:         git-manager, integration-testing, e2e-testing,│
│                       research-summarizer, summarizer, archiver     │
│                                                                     │
│  HOOKS (27 Python hooks)                                            │
│  ├── 18 PreToolUse guards (fail-closed)                             │
│  ├── 5 PostToolUse validators (fail-open)                           │
│  ├── 1 SubagentStop decision validator                              │
│  ├── 3 Mermaid visualization hooks                                  │
│  └── 2 Registry tracking hooks                                      │
│                                                                     │
│  SCRIPTS (10 Python scripts)                                        │
│  ├── judospec_registry.py  SQLite state management                  │
│  ├── template_manager.py   File lifecycle (validate/scaffold)       │
│  ├── parse_tasks.py        YAML task plan parsing                   │
│  └── 7 more utility scripts                                        │
│                                                                     │
│  RULES (3 shared Markdown rules)                                    │
│  ├── xml-rule.md           XML delegation protocol                  │
│  ├── task-protocol.md      Orchestrator task management             │
│  └── templating-rule.md    Template fill/gap marker protocol        │
│                                                                     │
│  TEMPLATES (12 scaffold templates)                                  │
│  └── research, proposal, design, tasks, mini-apply scaffolds        │
│                                                                     │
│  SKILLS (3 skill bundles)                                           │
│  ├── judo-model-cli         Full model CLI (queries + mutations)    │
│  ├── judo-model-cli-readonly Read-only model CLI                    │
│  └── judo-agent-documenter   Agent documentation generation         │
│                                                                     │
│  STATE                                                              │
│  ├── judospec/registry.db   SQLite change lifecycle registry        │
│  ├── .claude/settings.json  Model tiers + workflow config           │
│  └── judospec/changes/      Per-change artifact directories         │
└─────────────────────────────────────────────────────────────────────┘
```

## Template Delivery

All 91 `.hbs` files are registered in `fullstack-project.yaml` with:
```yaml
conditionExpression: "#shouldGenerateAgentCli()"
```

This means the JUDOSPEC pipeline is only generated when the consumer enables the agent CLI feature flag.

## File Counts

| Category | Files | LOC |
|----------|-------|-----|
| Agents | 15 | ~4,200 |
| Commands | 10 | ~5,800 |
| Guards | 18 | ~2,400 |
| Validators | 5 | ~800 |
| Decision hooks | 1 | ~160 |
| Mermaid hooks | 3 | ~400 |
| Registry hooks | 2 | ~200 |
| Scripts | 10 | ~2,700 |
| Rules | 3 | ~500 |
| Skills | 10 | ~1,500 |
| Templates | 12 | ~400 |
| Settings | 1 | ~35 |
| **Total** | **91** | **~19,266** |

## Development History

### v1.0 JUDOSPEC Execution Pipeline (Shipped 2026-02-11)
- **Phases:** 1-5, 14 plans, 28 commits
- **Timeline:** 2 days (2026-02-10 to 2026-02-11)
- **Delivered:** Core pipeline end-to-end: guard hardening, agent creation (4 new agents), proposal command, apply execution engine (wave execution, model finalize, verification, backpropagation, git delegation), output format validation
- **Requirements:** 48 total, 48 satisfied

### v1.1 Structured Agent Intelligence (Shipped 2026-02-26)
- **Phases:** 6-22, 65 plans, 156 commits + 18 quick task commits
- **Timeline:** 12 days (2026-02-13 to 2026-02-24)
- **Files:** 465 modified, +86,867 / -23,605 lines
- **Delivered:** Per-agent XML schemas, schema-aware orchestrators, intelligent meta-agent entry point with mini-apply, 3-tier model propagation, consolidated SQLite registry, archive with keep-a-changelog, pipeline error recovery with `/judospec:discuss` and `--resume`
- **Requirements:** 68 total, 67 complete, 1 modified (TIER-03)

### Quick Tasks (9 ad-hoc fixes, post-milestone)
1. Fix apply.md.hbs verification step reading
2. Docwriter workflow analysis
3. Parse tasks.py script for activeForm fields
4. (skipped)
5. Replace inline bash CLAUDE_PROJECT_DIR with script calls
6. Fix mini-apply auto-archive in AGENTS.md
7. Remove logging infrastructure from JUDOSPEC hooks
8. Refactor mini-apply scripts (zero inline Python)
9. Block build commands in researcher guards
10. Remove inject_change_context hook

## Known Tech Debt

| Item | Severity | Origin |
|------|----------|--------|
| TIER-03: Task tool `model` parameter workaround (build-time frontmatter instead of runtime override) | Low | Phase 10 |
| DRY-02/DRY-04: arg-resolution.md and file-validation.md deleted post-milestone (content inlined back) | Info | Phase 19 |
| template_manager.py `scaffold()` function not tested end-to-end at runtime | Medium | Phase 20 |
| REQUIREMENTS.md bookkeeping gaps (some checkboxes stale) | Low | Audit |

## Cross-References

- Entry point: [entry-point/spec.md](../entry-point/spec.md)
- Research: [research-pipeline/spec.md](../research-pipeline/spec.md)
- Proposal: [proposal-pipeline/spec.md](../proposal-pipeline/spec.md)
- Apply: [apply-engine/spec.md](../apply-engine/spec.md)
- Verification: [verification-system/spec.md](../verification-system/spec.md)
- Agents: [agent-fleet/spec.md](../agent-fleet/spec.md)
- Guards: [guard-system/spec.md](../guard-system/spec.md)
- State: [state-management/spec.md](../state-management/spec.md)
- Archive: [archive-system/spec.md](../archive-system/spec.md)
