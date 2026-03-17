---
phase: 10-analyze-judospec-config
plan: 01
type: execute
wave: 1
depends_on: []
files_modified: []
autonomous: true
requirements: [ANALYSIS-01]

must_haves:
  truths:
    - "Complete inventory of settings.json structure and all consumers is documented"
    - "Data flow from /judospec:config command through scripts to agent frontmatter is traced end-to-end"
    - "All interaction points between settings.json and the broader JUDOSPEC system are identified"
  artifacts:
    - path: ".planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md"
      provides: "Full analysis document"
      min_lines: 80
  key_links:
    - from: "/judospec:config command"
      to: "update_settings.py + resolve_tier.py"
      via: "Bash calls from orchestrator"
      pattern: "python3.*update_settings|python3.*resolve_tier"
    - from: "update_settings.py"
      to: ".claude/settings.json"
      via: "JSON read/write"
      pattern: "settings\\.json"
    - from: "resolve_tier.py sync"
      to: ".claude/agents/*.md"
      via: "model: frontmatter rewrite"
      pattern: "model:.*\\S+"
    - from: "task-protocol.md rule"
      to: "update_settings.py --read"
      via: "orchestrator reads max_concurrent at dispatch time"
      pattern: "max_concurrent"
---

<objective>
Produce a comprehensive analysis of how `/judospec:config` interacts with `.claude/settings.json` and the broader JUDOSPEC agent system.

Purpose: Understand the full data flow, all consumers, and the interaction surface before making any changes to the config system in v2.0.
Output: A single analysis document at `.planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md`
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@.planning/STATE.md

Key source files to analyze (all under judo-esm-fullstack-project-template-root/src/main/resources/):
- .claude/settings.json.hbs — The settings.json template (source of truth for structure)
- .claude/commands/judospec/config.md.hbs — The /judospec:config command definition
- .claude/scripts/update_settings.py.hbs — Settings read/write script
- .claude/scripts/resolve_tier.py.hbs — Tier-to-model resolution and agent sync script
- .claude/rules/task-protocol.md.hbs — Orchestrator rule that reads max_concurrent
- .claude/hooks/judospec/guards/command_file_guard.py.hbs — Guard that constrains config command to Bash-only
- .claude/commands/judospec/apply.md.hbs — Primary consumer of settings (wave dispatch)
- .claude/commands/judospec/archive.md.hbs — Secondary consumer of auto_commit setting
- fullstack-project.yaml — Template registry entries for config-related files
</context>

<tasks>

<task type="auto">
  <name>Task 1: Trace the full settings.json interaction surface and produce analysis document</name>
  <files>.planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md</files>
  <action>
Read all the source files listed in the context section above. Trace and document the following in a structured analysis document:

**1. settings.json Schema**
Document the complete JSON structure from settings.json.hbs:
- `permissions` block (allow/deny lists)
- `hooks` block (PostToolUse Write|Edit tracker)
- `workflow` block (max_concurrent, auto_commit) with types, defaults, valid ranges
- `model_tiers` block (reasoning, implementation, utility) with valid values

**2. /judospec:config Command Flow**
Trace the 6-step interactive flow from config.md.hbs:
- Step 1: How it loads current state (two script calls: resolve_tier.py show + update_settings.py --read)
- Step 2: Dashboard display (preset detection logic: quality/balanced/budget/custom)
- Steps 3-4: AskUserQuestion multiSelect flow for setting selection and value input
- Step 5: How changes are applied (update_settings.py --tier/--model per tier, then resolve_tier.py sync)
- Step 6: Before/after comparison display
- Note the command_file_guard.py constraint: config command can only use Bash (no Read/Write/Edit)

**3. Script Responsibilities**
- update_settings.py: --read (outputs workflow JSON), --tier/--model (writes model_tiers), --set key value (writes workflow settings). Note WORKFLOW_KEYS validation (max_concurrent: int 1-10, auto_commit: bool).
- resolve_tier.py: show (displays tier-to-model mapping), sync (rewrites model: frontmatter in all .claude/agents/*.md). Document the AGENT_TIERS constant (which agents belong to which tier).

**4. Consumer Map**
Identify every file that reads from settings.json and what it reads:
- apply.md.hbs: reads max_concurrent for wave dispatch concurrency, auto_commit for git-manager dispatch
- archive.md.hbs: reads auto_commit for git-manager dispatch
- task-protocol.md.hbs: documents the max_concurrent reading convention for all orchestrators
- resolve_tier.py: reads model_tiers to resolve agent models
- update_settings.py: reads/writes all sections

**5. Template Registry (fullstack-project.yaml)**
List the registered entries for the config system:
- settings.json (line ~86): conditionExpression shouldGenerateAgentCli()
- resolve_tier.py (line ~1093): rwxrwx--- permission, conditionExpression shouldGenerateAgentCli()
- update_settings.py (line ~1451): rwxrwx--- permission, conditionExpression shouldGenerateAgentCli()
- config.md (line ~1493): conditionExpression shouldGenerateAgentCli()

**6. Data Flow Diagram**
Include an ASCII diagram showing:
```
User -> /judospec:config -> [update_settings.py, resolve_tier.py] -> settings.json -> [apply.md, archive.md, task-protocol.md, resolve_tier.py sync -> agents/*.md]
```

**7. Observations and Gaps**
Note any architectural observations:
- settings.json mixes Claude platform concerns (permissions, hooks) with JUDOSPEC-specific concerns (workflow, model_tiers)
- The permissions/hooks blocks are static (generated from template, never modified at runtime) while workflow/model_tiers are dynamic (modified by /judospec:config)
- resolve_tier.py has a hardcoded AGENT_TIERS dict -- adding new agents requires template change, not runtime config
- The command_file_guard forces config to use Bash scripts rather than direct file manipulation, enforcing the orchestrator pattern
  </action>
  <verify>
    <automated>test -f ".planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md" && wc -l ".planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md" | awk '{if ($1 >= 80) print "PASS: "$1" lines"; else print "FAIL: only "$1" lines"}'</automated>
  </verify>
  <done>Analysis document exists with at least 80 lines covering all 7 sections: schema, command flow, script responsibilities, consumer map, template registry, data flow diagram, and observations/gaps</done>
</task>

</tasks>

<verification>
- Analysis document covers the complete settings.json structure (all 4 top-level keys)
- All consumers of settings.json are identified with what they read
- The /judospec:config command flow is traced step by step
- The AGENT_TIERS mapping is fully documented
- Data flow diagram accurately represents the interaction
</verification>

<success_criteria>
A single analysis document that would allow any developer or AI agent to understand the full judospec:config system without reading the source files -- including the settings schema, command flow, script roles, all consumers, and architectural observations.
</success_criteria>

<output>
After completion, the analysis will be at:
`.planning/quick/10-analyze-the-current-judospec-config-in-j/10-ANALYSIS.md`
</output>
