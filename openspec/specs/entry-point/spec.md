# Entry Point & Request Routing

**Capability:** Intelligent request triage via AGENTS.md.hbs that routes every user message to the appropriate pipeline path.

**Status:** Shipped (v1.1, Phase 10)

**Implements:** META-01, META-02, META-03, META-04

## How It Works

`AGENTS.md.hbs` is the universal entry point. Every user message is assessed for scope before any action.

### Decision Tree

```
User Request
    │
    ├── Keyword Overrides (always take precedence)
    │   ├── "quick fix", "just fix" ────→ Force mini-apply
    │   └── "full change", "do the full" → Force full pipeline
    │
    ├── Scope Assessment (if no keyword override)
    │   ├── SMALL signals ──→ Mini-Apply (confirm first)
    │   ├── LARGE signals ──→ Full Pipeline (recommend, don't auto-execute)
    │   ├── STATUS signals ─→ Registry Dashboard (direct)
    │   ├── DISCUSS signals → /judospec:discuss
    │   ├── RESEARCH signals → /judospec:research
    │   └── UNCERTAIN ──────→ Ask user
    │
    └── Magnitude Guard (escalation check)
        Quantifiers ("all", "every", numbers > 3)
        Cross-domain terms → Escalate to UNCERTAIN
```

### Mini-Apply Path (SMALL scope)

Inline execution, no separate command invocation:

1. `template_manager.py --command mini-apply` → scaffold `judospec/quick/<slug>/`
2. Fill in proposal.md (max 2 tasks, each mapped to 1 agent)
3. Dispatch agents sequentially via Task tool
4. Verify acceptance criteria via judo-verifier
5. Max 1 backpropagation retry on failure
6. `update_quick_state.py` → archive

**Constraints (non-negotiable):**
- No model finalize (no 6-step T-FINALIZE sequence)
- No E2E testing
- No git commit delegation (user commits manually)
- Max 1 backpropagation retry
- Max 2 tasks

### Full Pipeline Path (LARGE scope)

State-aware recommendation engine:

| Current State | Recommendation |
|---------------|----------------|
| No research | `/judospec:research <topic>` |
| Research, no proposal | `/judospec:proposal` or `/judospec:discuss` |
| Proposal with GAP markers | `/judospec:discuss <id>` |
| Proposal ready | `/judospec:apply <id>` |
| Applied, verified | `/judospec:archive <id>` |

The full pipeline is **never auto-executed** -- always recommended and user-initiated.

### Subagent Delegation Table

15 agents documented in AGENTS.md with purpose, tier, and usage context. The critical rule is the **Model Query Mandate**: never read `.model` XML files directly; always delegate to judo-model-designer.

### Model Tier Configuration

| Tier | Default Model | Agents |
|------|---------------|--------|
| reasoning | opus | verifier, proposal-writer, 3x researchers |
| implementation | sonnet | model-designer, backend-dev, frontend-dev, backpropagator |
| utility | haiku | git-manager, integration-testing, e2e-testing, summarizer, archiver, research-summarizer |

Configurable via `/judospec:config` and `.claude/settings.json`.

## Source Files

| File | Role |
|------|------|
| `AGENTS.md.hbs` | Universal entry point (320 lines) |
| `.claude/settings.json.hbs` | Model tiers + workflow config |
| `.claude/scripts/resolve_tier.py.hbs` | Tier resolution for display |

## Origin

- **Phase 10** (v1.1): Initial creation with routing logic and mini-apply
- **Phase 22** (v1.1): DISCUSS routing added
- **Quick-6**: Mini-apply auto-archive fix
- **Quick-8**: Mini-apply script extraction (zero inline Python)
- **Quick-10**: inject_change_context hook removal
