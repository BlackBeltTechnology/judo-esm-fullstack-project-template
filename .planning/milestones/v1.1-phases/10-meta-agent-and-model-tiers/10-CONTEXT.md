# Phase 10: Meta-Agent & Model Tiers - Context

**Gathered:** 2026-02-13
**Status:** Ready for planning

<domain>
## Phase Boundary

Users interact with a single intelligent entry point (AGENTS.md.hbs) that routes work by scope -- small changes go to mini-apply, large changes get a command recommendation, status queries route to research agents. Agents run on cost-appropriate models based on their tier, resolved dynamically at dispatch time via a centralized lookup script.

</domain>

<decisions>
## Implementation Decisions

### Routing Logic
- Quick heuristic from request text -- parse user message for scope signals (no research agent for assessment)
- When heuristic is uncertain: ask the user ("This looks like it could be small or large. Quick fix or full pipeline?")
- Natural language keyword overrides: "quick fix" / "just fix" forces mini-apply, "full change" / "do the full thing" forces pipeline recommendation
- Full command router: AGENTS.md routes to all existing commands (research, proposal, apply, resume, archive)
- For large changes: recommend the command workflow (e.g., "I'd suggest `/judospec:research` then `/judospec:proposal`") -- do NOT auto-execute the full pipeline
- Status queries route to research agents; big research recommends `/judospec:research`

### Mini-apply Behavior
- Quick changes tracked in `judospec/quick/` directory (alongside `judospec/changes/` for full changes) with a proposal
- Separate `quick-state.md` for quick change tracking (don't clutter full change state)
- Pipeline steps kept: wave loop (task dispatch) + verification
- No model finalize, no E2E, no git commit delegation -- keep it lightweight
- One backpropagation retry on verification failure, then stop and report
- No full retry loop -- if one retry doesn't fix it, user decides next step

### Entry Point UX
- Always-on via AGENTS.md -- no explicit command invocation needed, any user message is assessed
- Show routing decision and confirm before acting: "I'd route this to mini-apply (quick fix, ~1-2 tasks). Proceed?"
- Brief inline text for confirmation -- conversational, not structured cards
- Universal front door: handles code changes, status queries, research requests, explanations

### Model Tier System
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

</decisions>

<specifics>
## Specific Ideas

- "AGENTS.md is the universal front door" -- user never needs to know which command to run, the meta-agent figures it out
- For big changes, meta-agent recommends the command workflow but does NOT auto-execute -- user stays in control
- Status queries go to research agents, not just status display
- The tier lookup script is a single centralized point of truth -- no tier logic spread across agent files
- `judospec:config` is the user-facing command for model customization, Python script handles the actual propagation

</specifics>

<deferred>
## Deferred Ideas

None -- discussion stayed within phase scope

</deferred>

---

*Phase: 10-meta-agent-and-model-tiers*
*Context gathered: 2026-02-13*
