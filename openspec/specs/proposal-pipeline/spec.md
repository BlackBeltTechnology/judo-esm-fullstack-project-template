# Proposal Pipeline

**Capability:** Transform research artifacts into structured execution plans (proposal.md + tasks.md) with interactive design gap resolution.

**Status:** Shipped (v1.0 Phase 3 + v1.1 Phases 8-9, 22)

**Implements:** PROP-01..06, ORCH-04, XML-06, CORR-01..06

## Two Commands, One Capability

### /judospec:proposal -- Create or Revise Proposals

```
/judospec:proposal [change-id]
    │
    ├── 1. Resolve change ID (arg > registry > prompt)
    ├── 2. Validate research.md exists (template_manager.py gate)
    │
    ├── [CREATE MODE] if no proposal.md:
    │   ├── 3c. Scaffold proposal.md, design.md, tasks.md
    │   └── 4.  Dispatch judo-proposal-writer → produces both files
    │
    ├── [REVISE MODE] if proposal.md exists:
    │   ├── 4r-1. Ask user what to change
    │   └── 4r-2. Dispatch proposal-writer with revision request
    │            → inserts <!-- GAP: ... --> markers (NOT resolving gaps)
    │
    └── 5. Display summary with next steps
```

### /judospec:discuss -- Interactive Design Q&A

```
/judospec:discuss [change-id]
    │
    ├── 1. Resolve change + validate research exists
    ├── 2. Detect mode:
    │      Pre-proposal  = no proposal.md → scaffold design.md
    │      Post-proposal = proposal.md exists → scan for GAP markers
    │
    ├── 3. Decompose categories (dispatch proposal-writer for gap analysis)
    │      └── Returns <gap_questions> XML with categorized questions
    │
    ├── 4. Present categories to user (multiSelect)
    │
    ├── 5. ITERATE per category:
    │      ├── Present questions via AskUserQuestion
    │      ├── Record answers
    │      ├── Gate: "Expand deeper" / "Next" / "Done"
    │      │   └── Expand: re-dispatch with accumulated answers
    │      │         for second-order decisions
    │      └── Loop until converged or user exits
    │
    ├── 6. [Post-proposal only] Finalization dispatch:
    │      └── Replace all GAP markers, update design.md, regenerate tasks.md
    │
    └── 7. Completion summary
```

## Proposal Output Artifacts

```
judospec/changes/<id>/
├── proposal.md       Scope, acceptance criteria (WHEN/THEN scenarios),
│                     model requirements, task overview
├── design.md         Design decisions captured during /discuss sessions
│                     (categorized, with depth tracking)
└── tasks.md          YAML task plan:
                      - id: T1..Tn, T-VERIFY-MODEL
                      - subject, description, agent, blockedBy
                      - Machine-readable for parse_tasks.py
```

## GAP Protocol

Unresolved decisions use inline markers:
```markdown
<!-- GAP: What pagination strategy for the list view? (infinite scroll / page numbers / load more) -->
```

- Proposal-writer inserts GAPs; never resolves them
- `/judospec:discuss` resolves GAPs via interactive Q&A
- Templating-rule.md documents the `<!-- FILL: -->` and `<!-- GAP: -->` protocols

## XML Communication

Proposal-writer outputs:
```xml
<agent_result>
  <agent>judo-proposal-writer</agent>
  <status>complete</status>
  <proposal>
    <approach>summary</approach>
    <task_count>5</task_count>
    <has_finalize>true</has_finalize>
    <domains>model,backend</domains>
  </proposal>
  ...
</agent_result>
```

In discuss mode, also outputs `<gap_questions>` with `<category>` and `<question>` elements.

## Source Files

| File | Role |
|------|------|
| `.claude/commands/judospec/proposal.md.hbs` | Proposal orchestrator (302 lines) |
| `.claude/commands/judospec/discuss.md.hbs` | Discuss orchestrator (411 lines) |
| `.claude/agents/judo-proposal-writer.md.hbs` | Proposal writing agent |
| `.claude/hooks/judospec/validators/proposal_writer_validator.py.hbs` | Output validation |
| `.claude/templates/proposal-scaffold.md.hbs` | Proposal template |
| `.claude/templates/design-scaffold.md.hbs` | Design template |
| `.claude/templates/tasks-scaffold.md.hbs` | Tasks template |

## Origin

- **Phase 2** (v1.0): Proposal-writer agent creation
- **Phase 3** (v1.0): Proposal command orchestrator
- **Phase 8** (v1.1): `<proposal>` XML schema
- **Phase 9** (v1.1): Orchestrator field parsing
- **Phase 20** (v1.1): template_manager.py scaffold integration
- **Phase 22** (v1.1): `/judospec:discuss` command, GAP protocol, revise mode, `<!-- FILL: -->` templates
