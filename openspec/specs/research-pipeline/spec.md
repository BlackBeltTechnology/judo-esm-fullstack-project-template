# Research Pipeline

**Capability:** Multi-domain parallel research that gathers structured context from the JUDO codebase before changes.

**Status:** Shipped (v1.0 Phase 3 + v1.1 Phases 8-9)

**Implements:** PROP-06, ORCH-03, XML-07, XML-08

## Pipeline Flow

```
/judospec:research [flags] <topic>
    │
    ├── 1. Parse arguments (--global | --new-change | --change <id>)
    ├── 2. Determine output destination (registry or prompt)
    ├── 3. Check existing research (probe via template_manager.py)
    │      └── If exists: ask Append / Merge / Replace
    ├── 4. Run setup script (scaffold templates per mode)
    ├── 5. Detect project content (Glob for model/backend/frontend)
    │
    ├── 6. Spawn domain researchers (PARALLEL)
    │      ├── judo-model-researcher    ──→ research/model.md
    │      ├── judo-backend-researcher  ──→ research/backend.md
    │      └── judo-frontend-researcher ──→ research/frontend.md
    │
    ├── 7. Spawn research summarizer
    │      └── judo-research-summarizer ──→ research.md
    │
    └── 8. Display completion summary with next steps
```

## Research Modes

| Mode | Behavior |
|------|----------|
| **Replace** | Overwrite all files with fresh scaffolds |
| **Append** | Add timestamped section to each file (file grows, history preserved) |
| **Merge** | Researchers read existing files, integrate findings in-place (no scaffold) |

## Output Destinations

| Flag | Destination | Registry |
|------|-------------|----------|
| `--global` | `judospec/research/` | Skip |
| `--new-change` | `judospec/changes/<slug>/` | Register new |
| `--change <id>` | `judospec/changes/<id>/` | Update phase |
| (none) | Query registry or prompt | Depends |

## XML Communication

Researchers output:
```xml
<agent_result>
  <agent>judo-model-researcher</agent>
  <status>complete</status>
  <domain>model</domain>
  <artifacts><artifact>research/model.md</artifact></artifacts>
  <reason>Model research complete. Documented 5 entities...</reason>
</agent_result>
```

Summarizer outputs `<domains_synthesized>` for cross-domain tracking.

## Empty Project Handling

If no model, backend, or frontend content exists:
1. Prompt for functional specification path
2. Skip domain researchers entirely
3. Spawn summarizer with spec reference (or placeholder)

## Source Files

| File | Role |
|------|------|
| `.claude/commands/judospec/research.md.hbs` | Orchestrator (439 lines) |
| `.claude/agents/judo-model-researcher.md.hbs` | Model domain researcher |
| `.claude/agents/judo-backend-researcher.md.hbs` | Backend domain researcher |
| `.claude/agents/judo-frontend-researcher.md.hbs` | Frontend domain researcher |
| `.claude/agents/judo-research-summarizer.md.hbs` | Multi-domain synthesis |
| `.claude/hooks/judospec/validators/researcher_validator.py.hbs` | Output format validation |
| `.claude/templates/research-*.md.hbs` | 8 scaffold templates (create + append variants) |

## Origin

- **Phase 3** (v1.0): Initial research command with parallel researchers
- **Phase 8** (v1.1): Researcher XML schemas (`<domain>` field)
- **Phase 9** (v1.1): Orchestrator domain completion tracking
- **Phase 20** (v1.1): Migrated to template_manager.py for scaffolding
- **Quick-9**: Build command blocking in researcher guards
