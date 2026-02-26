# Phase 10: Meta-Agent & Model Tiers - Research

**Researched:** 2026-02-13
**Domain:** Claude Code agent orchestration, model tier management, intelligent routing
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

#### Routing Logic
- Quick heuristic from request text -- parse user message for scope signals (no research agent for assessment)
- When heuristic is uncertain: ask the user ("This looks like it could be small or large. Quick fix or full pipeline?")
- Natural language keyword overrides: "quick fix" / "just fix" forces mini-apply, "full change" / "do the full thing" forces pipeline recommendation
- Full command router: AGENTS.md routes to all existing commands (research, proposal, apply, resume, archive)
- For large changes: recommend the command workflow (e.g., "I'd suggest `/judospec:research` then `/judospec:proposal`") -- do NOT auto-execute the full pipeline
- Status queries route to research agents; big research recommends `/judospec:research`

#### Mini-apply Behavior
- Quick changes tracked in `judospec/quick/` directory (alongside `judospec/changes/` for full changes) with a proposal
- Separate `quick-state.md` for quick change tracking (don't clutter full change state)
- Pipeline steps kept: wave loop (task dispatch) + verification
- No model finalize, no E2E, no git commit delegation -- keep it lightweight
- One backpropagation retry on verification failure, then stop and report
- No full retry loop -- if one retry doesn't fix it, user decides next step

#### Entry Point UX
- Always-on via AGENTS.md -- no explicit command invocation needed, any user message is assessed
- Show routing decision and confirm before acting: "I'd route this to mini-apply (quick fix, ~1-2 tasks). Proceed?"
- Brief inline text for confirmation -- conversational, not structured cards
- Universal front door: handles code changes, status queries, research requests, explanations

#### Model Tier System
- 3 tiers: reasoning (opus), implementation (sonnet), utility (haiku)
- Tier assignment:
  - Reasoning: judo-verifier, judo-proposal-writer, judo-model-researcher, judo-backend-researcher, judo-frontend-researcher
  - Implementation: judo-backend-developer, judo-frontend-developer, judo-model-designer, judo-change-backpropagator
  - Utility: judo-git-manager, judo-integration-testing, judo-e2e-testing, judo-research-summarizer
- Dynamic model resolution at dispatch time via Python lookup script (no frontmatter rewriting)
- Script takes agent name as argument, returns model from settings.json tier mapping
- `setting-rule.md` rule file preloaded for each command (like xml-rule.md) instructs orchestrators to call the script before every subagent dispatch
- `judospec:config` command lets users modify the 3 tier models in settings.json, then propagation script updates accordingly
- Sensible defaults ship out of box: reasoning=opus, implementation=sonnet, utility=haiku (no config required to start)

### Claude's Discretion
- Exact heuristic keywords/patterns for scope classification
- Quick change proposal format and structure within `judospec/quick/`
- How the lookup script handles missing/unknown agent names (likely fallback to implementation tier)
- Whether `setting-rule.md` is scoped to commands-only or also loaded by agents

### Deferred Ideas (OUT OF SCOPE)
None -- discussion stayed within phase scope

</user_constraints>

## Summary

Phase 10 introduces two major capabilities to the JUDOSPEC pipeline: (1) a meta-agent that serves as a universal front door via AGENTS.md.hbs, routing user requests by scope to either mini-apply (quick changes) or the full research/proposal/apply pipeline; and (2) a model tier system that assigns cost-appropriate models to agents and resolves them dynamically at dispatch time.

The codebase is well-positioned for this phase. AGENTS.md.hbs currently serves as a passive delegation guide -- it lists subagents and delegation patterns but has no active routing logic. All 14 agents have `model:` frontmatter fields already set (a mix of `inherit`, `sonnet`, and `haiku`). The `settings.json.hbs` template has a structured JSON layout ready for tier configuration. The existing commands (research, proposal, apply, resume, archive) provide clear routing targets that the meta-agent needs to know about.

A critical finding: the Task tool's `model` parameter for runtime model override is documented as broken in Claude Code (short aliases like "haiku" fail API validation; full model IDs fail CLI validation). This means TIER-03 (runtime override via Task tool) cannot be implemented as originally specified. The alternative -- and the approach chosen in CONTEXT.md -- is to set each agent's `model:` frontmatter field to the correct tier value at build time, and use a Python lookup script + `setting-rule.md` rule file to instruct orchestrators. Since agents already have `model:` in frontmatter, this approach works because the frontmatter value IS the runtime model. The lookup script enables orchestrators to display/log the model tier info, and `judospec:config` can regenerate agent files or update settings.json for future reference -- but the primary mechanism is static frontmatter set via Handlebars template variables.

**Primary recommendation:** Implement the meta-agent as a complete rewrite of AGENTS.md.hbs with routing logic, mini-apply as a simplified inline execution path (not a separate command), and model tiers as Handlebars-templated `model:` frontmatter values resolved from settings.json tier definitions. Use a lookup script for display/logging purposes rather than runtime override.

## Standard Stack

### Core

| Component | Location | Purpose | Why Standard |
|-----------|----------|---------|--------------|
| AGENTS.md.hbs | `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` | Meta-agent entry point | Already registered in fullstack-project.yaml, always generated |
| settings.json.hbs | `.claude/settings.json.hbs` | Tier configuration store | Already generated with conditionExpression, has structured JSON |
| xml-rule.md.hbs | `.claude/rules/xml-rule.md.hbs` | Command rule file pattern | Establishes the `@.claude/rules/` preload convention |
| fullstack-project.yaml | Template registry | New file registration | All templates must be registered here |

### Supporting

| Component | Purpose | When to Use |
|-----------|---------|-------------|
| `setting-rule.md.hbs` (NEW) | Instructs orchestrators to call tier lookup script before agent dispatch | Loaded by commands via `@.claude/rules/setting-rule.md` |
| `resolve_tier.py.hbs` (NEW) | Python script: agent name -> model tier from settings.json | Called by orchestrators before each Task dispatch |
| `quick-state.md.hbs` (NEW) | Tracks quick change status separately from full pipeline state | Used by mini-apply to avoid cluttering state.md |
| `judospec:config` command (NEW) | User-facing command to modify tier models in settings.json | When users want to change model assignments |

### Existing Files Modified

| File | Change Type | Purpose |
|------|-------------|---------|
| `AGENTS.md.hbs` | Major rewrite | Becomes meta-agent with routing logic |
| `settings.json.hbs` | Add tier section | Adds `model_tiers` configuration block |
| 14 agent `.md.hbs` files | Update `model:` frontmatter | Set tier-appropriate model values |
| `fullstack-project.yaml` | Add entries | Register new templates |
| `apply.md.hbs` | Add `@setting-rule.md` preload | Load tier rule for agent dispatch |
| `research.md.hbs` | Add `@setting-rule.md` preload | Load tier rule for agent dispatch |
| `proposal.md.hbs` | Add `@setting-rule.md` preload | Load tier rule for agent dispatch |

## Architecture Patterns

### Pattern 1: Meta-Agent Routing in AGENTS.md.hbs

**What:** AGENTS.md.hbs becomes an active routing agent that assesses user requests and routes them to the appropriate command or execution path.

**Current state:** AGENTS.md.hbs is a passive document with subagent delegation table, model query mandate, and command listing. It has NO frontmatter, NO routing logic, NO tool restrictions.

**Target state:** AGENTS.md.hbs becomes a Claude Code system prompt with embedded routing instructions. Since this file is loaded as part of the main conversation context (via CLAUDE.md or as the project AGENTS.md), it cannot have command-style frontmatter. Instead, it uses inline routing instructions that the main Claude conversation follows.

**Key insight:** AGENTS.md is NOT a command or agent file -- it is a system prompt instruction file that Claude Code reads automatically. The routing logic must be written as natural language instructions that Claude follows during normal conversation, not as a command/skill definition.

**Routing heuristic (Claude's Discretion area -- recommendation):**

```
Scope signals for SMALL changes (-> mini-apply):
  Keywords: "quick fix", "just fix", "simple change", "small tweak", "typo",
            "rename", "update this", "change the", "add a field"
  Signals: Single file mentioned, single entity/concept, fix/patch language,
           no cross-domain implications

Scope signals for LARGE changes (-> full pipeline recommendation):
  Keywords: "full change", "do the full thing", "new feature", "implement",
            "redesign", "refactor", "add workflow", "create system"
  Signals: Multiple domains mentioned, cross-cutting concerns, requires research,
           architectural implications

Scope signals for STATUS/RESEARCH queries (-> research agents or /judospec:research):
  Keywords: "what's the status", "how does", "explain", "show me", "list",
            "research", "investigate", "understand"
  Signals: Questions, information requests, no code change intent

UNCERTAIN: Ask user "This looks like it could be small or large. Quick fix or full pipeline?"
```

**Example routing flow:**

```
User: "Add a displayName field to Customer entity"
Meta-agent: "I'd route this to mini-apply (quick fix, ~1-2 tasks). Proceed?"
User: "yes"
-> Execute mini-apply inline

User: "Implement a complete order management system"
Meta-agent: "This looks like a larger change. I'd suggest:
  1. /judospec:research order management
  2. /judospec:proposal
  3. /judospec:apply
Ready to start with research?"
User: "yes"
-> User runs /judospec:research (NOT auto-executed)

User: "What entities exist in the model?"
Meta-agent: Routes to judo-model-researcher or suggests /judospec:research --global
```

### Pattern 2: Mini-Apply Inline Execution

**What:** A simplified execution path for small changes (1-2 tasks) that runs inline in the AGENTS.md conversation context, not as a separate command.

**Design recommendation (Claude's Discretion -- quick change proposal format):**

Mini-apply creates a lightweight proposal in `judospec/quick/<slug>/`:

```
judospec/quick/<slug>/
  proposal.md     -- Simplified: scope, tasks, acceptance criteria
  quick-state.md  -- Minimal state tracking (status, task list, result)
```

**Proposal format:**

```markdown
# Quick Change: <title>

**Scope:** <1-2 sentence description>
**Date:** <ISO-8601>

## Tasks

| # | Task | Agent | Status |
|---|------|-------|--------|
| 1 | <description> | <agent-name> | pending |
| 2 | <description> | <agent-name> | pending |

## Acceptance Criteria

- [ ] <criterion 1>
- [ ] <criterion 2>
```

**Execution flow:**

1. Meta-agent creates proposal in `judospec/quick/<slug>/`
2. Dispatches agents (1-2 tasks, sequentially for simplicity)
3. Runs judo-verifier to check acceptance criteria
4. If verification fails: one backpropagation attempt, then stop and report
5. No model finalize, no E2E, no git commit delegation
6. Updates `judospec/quick-state.md` with result

**What is NOT included (per decisions):**
- No model finalize sequence
- No E2E testing
- No git commit delegation (user commits manually if desired)
- No full retry loop (one retry max)

### Pattern 3: Model Tier Configuration in settings.json

**What:** settings.json gets a `model_tiers` section that maps tier names to model aliases.

**Current settings.json.hbs structure:**

```json
{
  "permissions": { ... },
  "hooks": { ... },
  "workflow": {
    "supervision_level": 0,
    "max_iterations": 20,
    "stop_on_critical_error": true
  },
  "agents": {
    "default_timeout": 300,
    "max_concurrent": 3
  },
  "logging": { ... },
  "integration": { ... }
}
```

**New section to add:**

```json
{
  "model_tiers": {
    "reasoning": "opus",
    "implementation": "sonnet",
    "utility": "haiku"
  },
  "agent_tiers": {
    "judo-verifier": "reasoning",
    "judo-proposal-writer": "reasoning",
    "judo-model-researcher": "reasoning",
    "judo-backend-researcher": "reasoning",
    "judo-frontend-researcher": "reasoning",
    "judo-backend-developer": "implementation",
    "judo-frontend-developer": "implementation",
    "judo-model-designer": "implementation",
    "judo-change-backpropagator": "implementation",
    "judo-git-manager": "utility",
    "judo-integration-testing": "utility",
    "judo-e2e-testing": "utility",
    "judo-research-summarizer": "utility"
  }
}
```

### Pattern 4: Static Model Assignment via Handlebars

**What:** Each agent's `model:` frontmatter is set at build time to the tier-appropriate value. The template can use Handlebars expressions to resolve the model from a property or hardcode it.

**Current state of agent model: fields:**

| Agent | Current model: | Tier (decision) | Target model: |
|-------|---------------|-----------------|---------------|
| judo-verifier | sonnet | reasoning | opus |
| judo-proposal-writer | sonnet | reasoning | opus |
| judo-model-researcher | sonnet | reasoning | opus |
| judo-backend-researcher | sonnet | reasoning | opus |
| judo-frontend-researcher | sonnet | reasoning | opus |
| judo-backend-developer | inherit | implementation | sonnet |
| judo-frontend-developer | inherit | implementation | sonnet |
| judo-model-designer | inherit | implementation | sonnet |
| judo-change-backpropagator | sonnet | implementation | sonnet |
| judo-git-manager | haiku | utility | haiku |
| judo-integration-testing | inherit | utility | haiku |
| judo-e2e-testing | inherit | utility | haiku |
| judo-research-summarizer | sonnet | utility | haiku |
| judo-deployment | sonnet | (dead agent) | N/A |

**Changes needed:**
- 5 agents need model changed to `opus` (reasoning tier): verifier, proposal-writer, 3 researchers
- 3 agents need model changed to `sonnet` (were `inherit`): backend-developer, frontend-developer, model-designer
- 3 agents need model changed to `haiku` (were `inherit` or `sonnet`): integration-testing, e2e-testing, research-summarizer
- 2 agents already correct: backpropagator (sonnet=implementation), git-manager (haiku=utility)
- 1 agent dead (judo-deployment) -- can ignore or leave as-is (Phase 11 removes it)

### Pattern 5: Tier Lookup Script for Display/Logging

**What:** A Python script that takes an agent name and returns the resolved model from settings.json. Used by orchestrators for display/logging, not for runtime model override (since that's handled by frontmatter).

**Script: `resolve_tier.py`**

```python
#!/usr/bin/env python3
"""
Resolve model tier for an agent from settings.json.

Usage: python3 resolve_tier.py <agent-name>
Output: The model alias (e.g., opus, sonnet, haiku)
"""
import json, os, sys
from pathlib import Path

def main():
    if len(sys.argv) < 2:
        print("sonnet", end="")  # fallback to implementation tier
        sys.exit(0)

    agent_name = sys.argv[1]
    project_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))
    settings_path = project_dir / ".claude" / "settings.json"

    if not settings_path.exists():
        print("sonnet", end="")  # fallback
        sys.exit(0)

    settings = json.loads(settings_path.read_text())
    tiers = settings.get("model_tiers", {})
    agent_tiers = settings.get("agent_tiers", {})

    tier_name = agent_tiers.get(agent_name, "implementation")  # default to implementation
    model = tiers.get(tier_name, "sonnet")  # default to sonnet
    print(model, end="")

if __name__ == "__main__":
    main()
```

**Fallback behavior (Claude's Discretion -- recommendation):** Unknown agent names fall back to `implementation` tier (sonnet). This is the safest default -- not too expensive (opus) and not too limited (haiku).

### Pattern 6: setting-rule.md for Command Preload

**What:** A rule file loaded by commands via `@.claude/rules/setting-rule.md` that instructs orchestrators to call the tier lookup script before agent dispatch and to display the resolved model.

**Scoping recommendation (Claude's Discretion):** Scope to commands-only (like xml-rule.md). Agents do not need to know about tiers -- they just run on whatever model their frontmatter specifies. Commands are the orchestrators that dispatch agents, so they need the tier awareness.

**Content:**

```markdown
<!-- This document is for orchestrator commands (apply, research, proposal) only.
     Agents run on their frontmatter-defined model and do not need tier awareness. -->

# Model Tier Protocol (Command Reference)

## Before Agent Dispatch

Before spawning an agent via Task tool, resolve and display its model tier:

\```bash
MODEL=$(python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/resolve_tier.py" "<agent-name>")
echo "Dispatching <agent-name> on model tier: $MODEL"
\```

This is for display/logging only. The agent's actual model is controlled by its
`model:` frontmatter field (set at build time to match tier configuration).

## Tier Definitions

| Tier | Default Model | Purpose | Agents |
|------|---------------|---------|--------|
| reasoning | opus | Complex analysis, verification, research | verifier, proposal-writer, researchers |
| implementation | sonnet | Code generation, design, backpropagation | developers, model-designer, backpropagator |
| utility | haiku | Simple operations, git, testing, summarization | git-manager, testing, summarizer |

## User Configuration

Users can modify tier models via `/judospec:config`. The script reads the updated
`model_tiers` from `.claude/settings.json`.
```

### Anti-Patterns to Avoid

- **Do NOT auto-execute the full pipeline** from the meta-agent. Per locked decisions, the meta-agent recommends commands for large changes but does NOT chain research -> proposal -> apply automatically. The user stays in control.
- **Do NOT use the Task tool's `model` parameter** for runtime model override. It is broken (as of Claude Code 2.1.12+). Use static frontmatter instead.
- **Do NOT make AGENTS.md.hbs a command file** with frontmatter. It is a system prompt document that Claude reads as part of project context. It cannot have `---` frontmatter blocks like commands do.
- **Do NOT clutter state.md with quick changes.** Per decisions, quick changes use a separate `quick-state.md` file.
- **Do NOT rewrite agent frontmatter at runtime.** Per decisions, model resolution is static (build-time frontmatter) with a lookup script for display/logging.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Model alias resolution | Custom model name parser | settings.json `model_tiers` lookup | Centralized, single source of truth |
| Quick change state | Ad-hoc file tracking | `judospec/quick/` directory structure | Consistent with full change pattern |
| Tier display in orchestrators | Inline hardcoded tier names | `resolve_tier.py` script | Respects user configuration changes |
| Command routing | Complex intent classification | Keyword-based heuristic with user fallback | Simple, predictable, user stays in control |

**Key insight:** The meta-agent routing should be simple and predictable. Keyword matching + user confirmation is better than sophisticated intent classification that might misroute silently.

## Common Pitfalls

### Pitfall 1: AGENTS.md.hbs Frontmatter Confusion
**What goes wrong:** Trying to add YAML frontmatter to AGENTS.md.hbs like a command file.
**Why it happens:** All other orchestrator files (apply.md.hbs, research.md.hbs) have frontmatter.
**How to avoid:** AGENTS.md is loaded as project-level instructions, not as a command. The routing logic goes in the Markdown body as instructions that Claude follows during normal conversation.
**Warning signs:** If you see `---` blocks at the top of AGENTS.md.hbs, that's wrong.

### Pitfall 2: Task Tool Model Parameter
**What goes wrong:** Attempting to pass `model` parameter in Task tool calls for runtime override.
**Why it happens:** The Claude Code docs mention it, and TIER-03 requirement references it.
**How to avoid:** Use static `model:` frontmatter instead. The Task tool's model parameter has been broken since October 2025 (short names 404, full IDs fail CLI validation).
**Warning signs:** 404 errors or "Invalid option" errors when dispatching agents.

### Pitfall 3: Mini-Apply Scope Creep
**What goes wrong:** Mini-apply grows to replicate the full apply pipeline.
**Why it happens:** "Just one more feature" thinking -- adding finalize, E2E, git delegation.
**How to avoid:** Strict scope: wave loop + verification + one retry. Nothing else.
**Warning signs:** Mini-apply taking more than 3-4 steps to describe.

### Pitfall 4: Quick Change Directory Conflicts
**What goes wrong:** Quick change slugs collide or pollute the changes/ directory.
**Why it happens:** Not separating quick changes from full pipeline changes.
**How to avoid:** `judospec/quick/` is a separate directory from `judospec/changes/`. Quick changes never use the full pipeline state.md.
**Warning signs:** Quick change IDs appearing in state.md or meta.json scans.

### Pitfall 5: Model Tier Config Drift
**What goes wrong:** settings.json tier config says one model but agent frontmatter says another.
**Why it happens:** User changes tiers via config command but agent files are not regenerated.
**How to avoid:** The lookup script reads from settings.json (dynamic), while frontmatter is static (build-time). Document this: `judospec:config` changes the settings.json record of what tiers should be, but agent frontmatter is set at template generation time. For actual model change, user needs to regenerate the project or manually edit agent files.
**Warning signs:** `resolve_tier.py` returns different model than what agent frontmatter specifies.

### Pitfall 6: Routing Heuristic False Positives
**What goes wrong:** "Rename the Customer entity's 15 attributes and update all API endpoints" routes to mini-apply.
**Why it happens:** "rename" is a small-change keyword but the scope is actually large.
**How to avoid:** The heuristic should check for magnitude signals (multiple items, "all", cross-domain terms) alongside keywords. And always confirm with the user before acting.
**Warning signs:** Mini-apply getting tasks that require model finalize or cross-domain work.

## Code Examples

### Example 1: AGENTS.md.hbs Routing Section

```markdown
## Request Routing

When you receive a user message, assess the request scope before taking action.

### Scope Assessment

**Quick fix signals** (route to mini-apply):
- Keywords: "quick fix", "just fix", "simple change", "typo", "rename", "add a field"
- Single entity/file scope, no cross-domain implications
- Action: "I'd route this to mini-apply (quick fix, ~1-2 tasks). Proceed?"

**Full pipeline signals** (recommend commands):
- Keywords: "new feature", "implement", "redesign", "refactor"
- Multiple domains, architectural implications, requires research
- Action: "This looks like a larger change. I'd suggest starting with `/judospec:research`."

**Status/research signals** (route to research or status):
- Keywords: "what's the status", "how does", "explain", "show me"
- Action: Route to appropriate research agent or suggest `/judospec:research`

**Uncertain**: Ask the user "This looks like it could be small or large. Quick fix or full pipeline?"

**Keyword overrides** (always take precedence):
- "quick fix" / "just fix" -> always mini-apply
- "full change" / "do the full thing" -> always full pipeline recommendation

### Mini-Apply Execution

When routing to mini-apply:
1. Create `judospec/quick/<slug>/proposal.md` with scope, tasks, and acceptance criteria
2. Dispatch 1-2 agents via Task tool for the task(s)
3. Dispatch judo-verifier to check acceptance criteria
4. If verification fails: one backpropagation attempt, then stop and report
5. Update `judospec/quick-state.md` with result
6. Display completion summary

**Constraints:** No model finalize. No E2E. No git commit delegation. Max 1 retry.

### Full Pipeline Routing

When routing to the full pipeline, recommend the appropriate starting command:
- No research yet: "I'd suggest `/judospec:research <topic>` to start."
- Research exists, no proposal: "Research is complete. Run `/judospec:proposal` next."
- Proposal exists: "Proposal ready. Run `/judospec:apply <change-id>` to execute."

Do NOT auto-execute the full pipeline. Recommend the next command and let the user invoke it.
```

### Example 2: settings.json.hbs Model Tiers Section

```json
{
  "model_tiers": {
    "reasoning": "opus",
    "implementation": "sonnet",
    "utility": "haiku"
  },
  "agent_tiers": {
    "judo-verifier": "reasoning",
    "judo-proposal-writer": "reasoning",
    "judo-model-researcher": "reasoning",
    "judo-backend-researcher": "reasoning",
    "judo-frontend-researcher": "reasoning",
    "judo-backend-developer": "implementation",
    "judo-frontend-developer": "implementation",
    "judo-model-designer": "implementation",
    "judo-change-backpropagator": "implementation",
    "judo-git-manager": "utility",
    "judo-integration-testing": "utility",
    "judo-e2e-testing": "utility",
    "judo-research-summarizer": "utility"
  }
}
```

### Example 3: Agent Frontmatter Model Change

**Before (judo-verifier):**
```yaml
---
name: judo-verifier
model: sonnet
---
```

**After:**
```yaml
---
name: judo-verifier
model: opus
---
```

### Example 4: judospec:config Command

```markdown
---
description: Configure JUDOSPEC model tiers and settings
argument-hint: "[tier reasoning|implementation|utility] [model opus|sonnet|haiku]"
user-invocable: true
---

# JUDOSPEC Config

Modify model tier assignments in `.claude/settings.json`.

## Usage

\```
/judospec:config tier reasoning opus
/judospec:config tier utility haiku
/judospec:config show
\```

## Orchestrator Instructions

### Step 1: Parse Arguments

Extract subcommand:
- `show` -> display current tier configuration
- `tier <tier-name> <model>` -> update a tier's model

### Step 2: Read Current Config

Read `.claude/settings.json` model_tiers section.

### Step 3: Update or Display

If `show`: display current tier mapping table with agent assignments.
If `tier`: update the specified tier's model in settings.json.

**Note:** Changing tiers in settings.json updates the configuration record.
Agent frontmatter model: values are set at project generation time.
To change actual agent models, regenerate the project or edit agent files.
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| No routing -- user must know commands | Meta-agent assesses and routes | Phase 10 | Users never need to memorize command names |
| All agents inherit parent model | Tier-based model assignment | Phase 10 | Cost optimization: utility tasks use haiku |
| Task tool `model` param for override | Static frontmatter + lookup script | Phase 10 (workaround) | Works around broken Task tool model param |
| Full pipeline for all changes | Mini-apply for quick fixes | Phase 10 | Fast path for small changes |

**Deprecated/outdated:**
- Task tool `model` parameter: Broken since Claude Code 2.1.12+ (October 2025). Short aliases 404, full IDs fail CLI validation. Use frontmatter instead.
- TIER-03 requirement as written: "Orchestrator passes `model` parameter via Task tool" cannot be implemented. Alternative: static frontmatter is the runtime model; lookup script is for display/logging.

## Open Questions

1. **TIER-03 Requirement Resolution**
   - What we know: The Task tool's `model` parameter is broken. Frontmatter `model:` works correctly.
   - What's unclear: Whether TIER-03 should be reworded to reflect the frontmatter approach, or if a workaround (e.g., separate agent files per tier) should be attempted.
   - Recommendation: Reword TIER-03 to "Each agent's model: frontmatter field set to tier-appropriate model at build time; settings.json records tier assignments for display and future config changes." This aligns with CONTEXT.md's decision for "dynamic resolution at dispatch time via Python lookup script" -- the lookup script provides the display/logging function, while frontmatter provides the actual runtime model.

2. **AGENTS.md.hbs as System Prompt vs. Document**
   - What we know: AGENTS.md is loaded automatically by Claude Code as project instructions. It is NOT a command file with frontmatter.
   - What's unclear: How much routing logic can Claude reliably follow from inline instructions vs. needing a structured command. The help.md.hbs command demonstrates that structured decision trees work well for Claude.
   - Recommendation: Write the routing logic as clear, structured instructions in AGENTS.md.hbs. Include the routing heuristic as a numbered decision tree (not just prose). Test with sample prompts to verify routing accuracy.

3. **Mini-Apply and Context Injection**
   - What we know: The `inject-change-context.py` hook currently discovers change context from `judospec/changes/*/meta.json` and `judospec/state.md`. Mini-apply uses `judospec/quick/` instead.
   - What's unclear: Whether the inject hook needs modification to also discover quick change context, or whether mini-apply dispatches agents differently.
   - Recommendation: Mini-apply runs inline from AGENTS.md context. The meta-agent itself reads the quick change proposal and passes task context directly in the Task prompt. No hook modification needed -- the meta-agent is the orchestrator and can construct Task prompts explicitly.

4. **quick-state.md Template**
   - What we know: Per decisions, quick changes use a separate `quick-state.md` to avoid cluttering state.md.
   - What's unclear: Whether `quick-state.md` is a template file (.hbs) generated at project creation, or created dynamically at runtime.
   - Recommendation: Create `judospec/quick-state.md.hbs` as a minimal template (like state.md.hbs) generated at project creation. The meta-agent updates it at runtime.

5. **judospec:config Scope**
   - What we know: Per decisions, `judospec:config` lets users modify tier models in settings.json.
   - What's unclear: Whether changing tiers in settings.json should also propagate to agent frontmatter (which would require file editing), or if it only updates the settings.json record.
   - Recommendation: `judospec:config` only updates settings.json. Agent frontmatter is static (set at build time). Document this clearly: "To change actual agent models after generation, edit the agent files manually or regenerate the project."

## Sources

### Primary (HIGH confidence)
- Codebase investigation: All 14 agent `.md.hbs` files examined for `model:` frontmatter values
- Codebase investigation: `settings.json.hbs`, `fullstack-project.yaml`, all command `.md.hbs` files
- [Claude Code Official Docs - Subagents](https://code.claude.com/docs/en/sub-agents) -- model frontmatter options: `sonnet`, `opus`, `haiku`, `inherit`

### Secondary (MEDIUM confidence)
- [Task tool model parameter bug #18873](https://github.com/anthropics/claude-code/issues/18873) -- Confirmed broken since Oct 2025, still open as of Feb 2026
- [Claude Code Release Notes Feb 2026](https://releasebot.io/updates/anthropic/claude-code) -- No confirmed fix for Task tool model param

### Tertiary (LOW confidence)
- Task tool model parameter fix status: Web search suggests improvements were made in Feb 2026 releases but no definitive confirmation the specific 404 bug is resolved. **Recommend implementing the frontmatter approach regardless** -- it is more reliable and matches CONTEXT.md's "dynamic resolution via lookup script" intent.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- All files examined directly in codebase, patterns well-established from Phases 6-9
- Architecture: HIGH -- Meta-agent routing pattern is straightforward instructions-in-AGENTS.md; model tiers are simple frontmatter changes
- Pitfalls: HIGH -- Task tool model bug verified from multiple sources; other pitfalls derived from codebase analysis
- Mini-apply design: MEDIUM -- Claude's Discretion area, recommendation based on existing apply.md.hbs patterns
- TIER-03 workaround: MEDIUM -- Frontmatter approach works but differs from original requirement wording

**Research date:** 2026-02-13
**Valid until:** 2026-03-13 (30 days -- stable domain, no fast-moving dependencies)
