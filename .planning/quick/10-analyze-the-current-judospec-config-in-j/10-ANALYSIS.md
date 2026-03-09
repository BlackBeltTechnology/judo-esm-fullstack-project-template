# JUDOSPEC Config System Analysis

Full analysis of how `/judospec:config` interacts with `.claude/settings.json` and the broader JUDOSPEC agent system.

---

## 1. settings.json Schema

The settings file is generated from `settings.json.hbs` and lives at `.claude/settings.json` in the consumer project. It contains four top-level keys:

### 1.1 `permissions` (static, platform-level)

```json
{
  "permissions": {
    "allow": [
      "Read",
      "Write",
      "Edit",
      "Bash(source ./judo.sh)",
      "Bash(*java -jar */judo-cli.jar *)",
      "Bash(./judo.sh *)"
    ],
    "deny": []
  }
}
```

- **Purpose:** Claude Code platform permissions. Controls which tools the AI assistant can use project-wide.
- **Mutability:** Static -- generated from template, never modified at runtime by any JUDOSPEC script.
- **allow list:** Grants Read/Write/Edit for file access, plus Bash restricted to `judo.sh` and `judo-cli.jar` commands.
- **deny list:** Empty (no explicit denials).

### 1.2 `hooks` (static, platform-level)

```json
{
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Write|Edit",
        "hooks": [
          {
            "type": "command",
            "command": "python3 \"$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/registry/track_files.py\""
          }
        ]
      }
    ]
  }
}
```

- **Purpose:** Global hook registration for the Claude Code platform.
- **Mutability:** Static -- generated from template, never modified at runtime.
- **Behavior:** After every Write or Edit tool use, runs `track_files.py` to track file modifications in the JUDOSPEC registry.

### 1.3 `workflow` (dynamic, JUDOSPEC-specific)

```json
{
  "workflow": {
    "max_concurrent": 3,
    "auto_commit": true
  }
}
```

| Setting | Type | Default | Valid Range | Description |
|---------|------|---------|-------------|-------------|
| `max_concurrent` | int | 3 | 1-10 | Maximum parallel agents dispatched per wave in the apply command |
| `auto_commit` | bool | true | true/false | Whether apply/archive commands auto-commit via judo-git-manager |

- **Purpose:** Runtime-configurable orchestration parameters.
- **Mutability:** Dynamic -- read and written by `update_settings.py`, modified via `/judospec:config`.

### 1.4 `model_tiers` (dynamic, JUDOSPEC-specific)

```json
{
  "model_tiers": {
    "reasoning": "opus",
    "implementation": "sonnet",
    "utility": "sonnet"
  }
}
```

| Tier | Default | Role | Assigned Agents |
|------|---------|------|-----------------|
| reasoning | opus | Complex analysis, verification, research | judo-verifier, judo-proposal-writer, judo-model-researcher, judo-backend-researcher, judo-frontend-researcher |
| implementation | sonnet | Code generation, design | judo-backend-developer, judo-frontend-developer, judo-model-designer, judo-change-backpropagator |
| utility | sonnet | Lightweight tasks, testing, git | judo-git-manager, judo-integration-testing, judo-e2e-testing, judo-research-summarizer, judo-archiver, judo-summarizer |

- **Purpose:** Maps abstract tiers to concrete Claude model names (opus, sonnet, haiku).
- **Mutability:** Dynamic -- modified by `update_settings.py --tier`, consumed by `resolve_tier.py sync` to rewrite agent frontmatter.

---

## 2. /judospec:config Command Flow

Source: `.claude/commands/judospec/config.md.hbs`

The config command is a 6-step interactive flow orchestrated by Claude Code. It uses the `AskUserQuestion` tool for multi-select and value input.

### Step 1: Load Current Settings

Two script calls to get the full state:

```bash
python3 .claude/scripts/resolve_tier.py show     # Shows tier -> model mapping + agents per tier
python3 .claude/scripts/update_settings.py --read  # Outputs {"max_concurrent": N, "auto_commit": bool}
```

### Step 2: Display Dashboard

The orchestrator determines the **preset name** by matching the three tier model values:

| Preset | reasoning | implementation | utility |
|--------|-----------|----------------|---------|
| quality | opus | sonnet | sonnet |
| balanced | sonnet | sonnet | haiku |
| budget | sonnet | haiku | haiku |
| custom | (any other combination) | | |

Displays a formatted markdown dashboard with current tier models, preset name, and workflow settings.

### Step 3: AskUserQuestion -- Select Settings (multiSelect)

Uses `multiSelect: true` to let the user pick which settings to modify. Options:
1. **Model profile** -- change all three tiers at once via preset or custom input
2. **max_concurrent** -- change parallel agent limit
3. **auto_commit** -- toggle auto-commit behavior

If nothing is selected, the command stops immediately ("No changes selected.").

### Step 4: AskUserQuestion -- Set New Values

One question per selected setting, combined into a single `AskUserQuestion` call. Supports:

- **Model profile:** Offers quality/balanced/budget presets. Custom input parsed as:
  - `opus/haiku/haiku` (slash-separated for reasoning/implementation/utility)
  - `reasoning: opus, implementation: haiku, utility: haiku` (key-value pairs)
  - Single model name applied to all three tiers (fallback)
- **max_concurrent:** Options of 1 (serial), 3 (default), 5 (higher), 10 (maximum)
- **auto_commit:** true or false toggle

### Step 5: Apply Changes

For tier changes, three separate `update_settings.py --tier` calls, then a `resolve_tier.py sync`:

```bash
python3 .claude/scripts/update_settings.py --tier reasoning --model <model>
python3 .claude/scripts/update_settings.py --tier implementation --model <model>
python3 .claude/scripts/update_settings.py --tier utility --model <model>
python3 .claude/scripts/resolve_tier.py sync   # Rewrites model: frontmatter in all agent .md files
```

For workflow changes:

```bash
python3 .claude/scripts/update_settings.py --set max_concurrent <value>
python3 .claude/scripts/update_settings.py --set auto_commit <value>
```

### Step 6: Display Before/After Comparison

Reloads settings via both scripts and shows a before/after table with arrow notation (`sonnet -> opus`) for changed values.

### Guard Constraint

The command's `hooks` section in frontmatter registers `command_file_guard.py` on the `PreToolUse` matcher `Read|Write|Edit|Bash`. This guard:
- **Blocks:** Read, Write, Edit (orchestrators must not access files directly)
- **Blocks:** Bash calls containing `judo.sh` (builds must go through judo-verifier)
- **Allows:** Bash calls to Python scripts (the intended mechanism for config changes)
- **Allows:** All other tools (Task, Glob, Grep, AskUserQuestion)

This enforces the orchestrator pattern: the config command can only modify settings.json through the Python script layer, never through direct file manipulation.

---

## 3. Script Responsibilities

### 3.1 update_settings.py

Source: `.claude/scripts/update_settings.py.hbs`

**Role:** Read/write interface for `.claude/settings.json`. All settings mutations go through this script.

**Three modes:**

| Mode | CLI | Behavior |
|------|-----|----------|
| Read | `--read` | Outputs `{"max_concurrent": N, "auto_commit": bool}` to stdout |
| Tier write | `--tier <name> --model <name>` | Writes to `settings.model_tiers[tier]` |
| Workflow write | `--set <key> <value>` | Writes to `settings.workflow[key]` with validation |

**Validation (WORKFLOW_KEYS constant):**

```python
WORKFLOW_KEYS = {
    "max_concurrent": {"type": int, "min": 1, "max": 10},
    "auto_commit": {"type": bool},
}
```

- `max_concurrent`: Must be integer between 1-10 inclusive
- `auto_commit`: Accepts true/false/1/0/yes/no (case-insensitive), stored as boolean

**Error handling:**
- Missing file: returns `{}` on read, creates with defaults on write
- Unknown key in `--set`: rejects with error listing valid keys
- Out-of-range integer: rejects with error showing min/max
- Invalid boolean: rejects with error

**File location:** Resolved via `CLAUDE_PROJECT_DIR` env var (falls back to `os.getcwd()`), always at `.claude/settings.json`.

### 3.2 resolve_tier.py

Source: `.claude/scripts/resolve_tier.py.hbs`

**Role:** Maps tier names to model names, and synchronizes agent frontmatter files.

**Two commands:**

| Command | CLI | Behavior |
|---------|-----|----------|
| show | `python3 resolve_tier.py show` | Displays tier-to-model mapping grouped by tier, listing agents under each |
| sync | `python3 resolve_tier.py sync` | Rewrites `model:` frontmatter line in every `.claude/agents/*.md` file |

**AGENT_TIERS constant (hardcoded mapping):**

```python
AGENT_TIERS = {
    # Reasoning tier (5 agents)
    "judo-verifier": "reasoning",
    "judo-proposal-writer": "reasoning",
    "judo-model-researcher": "reasoning",
    "judo-backend-researcher": "reasoning",
    "judo-frontend-researcher": "reasoning",

    # Implementation tier (4 agents)
    "judo-backend-developer": "implementation",
    "judo-frontend-developer": "implementation",
    "judo-model-designer": "implementation",
    "judo-change-backpropagator": "implementation",

    # Utility tier (6 agents)
    "judo-git-manager": "utility",
    "judo-integration-testing": "utility",
    "judo-e2e-testing": "utility",
    "judo-research-summarizer": "utility",
    "judo-archiver": "utility",
    "judo-summarizer": "utility",
}
```

**15 agents total** mapped to 3 tiers.

**Sync mechanism:**
1. Reads `model_tiers` from `settings.json`
2. Iterates all `.claude/agents/*.md` files
3. Extracts `name:` field from YAML frontmatter
4. Looks up agent name in `AGENT_TIERS` to get tier
5. Resolves tier to model via `settings.model_tiers[tier]` (default: "sonnet")
6. If `model:` frontmatter line differs, rewrites it in place using regex `^(model:\s*)(\S+)\s*$`
7. Reports which agents were updated and which were already in sync

**Default model:** `DEFAULT_MODEL = "sonnet"` -- if an agent is not in `AGENT_TIERS` or its tier is not in `model_tiers`, it gets "sonnet".

---

## 4. Consumer Map

Every file that reads from `.claude/settings.json` and what it reads:

### 4.1 apply.md.hbs (primary consumer)

**Reads:** `max_concurrent`, `auto_commit`

- **Step 3:** Calls `python3 .claude/scripts/update_settings.py --read` to load both values.
- **max_concurrent usage:** Controls how many agents are dispatched per wave in the execution loop (Step 5, point 6: "For each unblocked task, up to max_concurrent").
- **auto_commit usage:** Controls whether Step 8 dispatches `judo-git-manager` for auto-commit after the pipeline completes.

### 4.2 archive.md.hbs (secondary consumer)

**Reads:** `auto_commit`

- **Step 3:** Calls `python3 .claude/scripts/update_settings.py --read` to load workflow settings.
- **auto_commit usage:** Controls whether Step 8 dispatches `judo-git-manager` for auto-commit after archiving.

### 4.3 task-protocol.md.hbs (orchestrator rule)

**Reads:** `max_concurrent`

- **Settings-Driven Limits section:** Documents the convention that orchestrators should read `max_concurrent` from settings via `python3 .claude/scripts/update_settings.py --read`.
- This is a rule file loaded by all JUDOSPEC commands, establishing the standard pattern for settings consumption.

### 4.4 resolve_tier.py (model tier consumer)

**Reads:** `model_tiers`

- `load_settings()`: Reads full settings.json to get `model_tiers` section.
- `resolve_model()`: Looks up agent name -> tier -> model through `AGENT_TIERS` and `settings.model_tiers`.
- `sync_agent_files()`: Uses the resolved models to rewrite frontmatter.
- `show_mapping()`: Displays tier-to-model mapping from settings.

### 4.5 update_settings.py (read/write all sections)

**Reads/writes:** `workflow`, `model_tiers`

- `read_settings()`: Reads `workflow` section, outputs `max_concurrent` and `auto_commit`.
- `write_setting()`: Writes to `model_tiers` section.
- `write_workflow_setting()`: Writes to `workflow` section.
- `load_settings()` / `save_settings()`: Full JSON read/write (preserves `permissions` and `hooks` sections).

### 4.6 config.md.hbs (orchestrator)

**Reads (indirectly):** All dynamic sections via the two scripts.

- Invokes `resolve_tier.py show` and `update_settings.py --read` to load current state.
- Does not read settings.json directly (guard blocks Read tool).

### Consumer Summary Table

| Consumer | Reads | Via | Purpose |
|----------|-------|-----|---------|
| apply.md | max_concurrent, auto_commit | update_settings.py --read | Wave dispatch concurrency, git commit decision |
| archive.md | auto_commit | update_settings.py --read | Git commit decision |
| task-protocol.md | max_concurrent | update_settings.py --read (convention) | Orchestrator concurrency rule |
| resolve_tier.py | model_tiers | Direct JSON read | Agent model resolution + frontmatter sync |
| update_settings.py | workflow, model_tiers | Direct JSON read/write | All settings CRUD |
| config.md | all dynamic | Via scripts | Dashboard display + interactive modification |

---

## 5. Template Registry (fullstack-project.yaml)

All config-related entries in the template registry:

### 5.1 settings.json (line 86)

```yaml
- name: .claude/settings.json
  pathExpression: "'.claude/settings.json'"
  templateName: .claude/settings.json.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

- **Condition:** Only generated when `enableAgentCli=true`.
- **No special permission:** Uses default file permissions.

### 5.2 resolve_tier.py (line 1093)

```yaml
- name: .claude/scripts/resolve_tier.py
  pathExpression: "'.claude/scripts/resolve_tier.py'"
  templateName: .claude/scripts/resolve_tier.py.hbs
  permission: rwxrwx---
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

- **Condition:** Only generated when `enableAgentCli=true`.
- **Permission:** `rwxrwx---` (executable by owner and group, no world access).

### 5.3 update_settings.py (line 1451)

```yaml
- name: .claude/scripts/update_settings.py
  pathExpression: "'.claude/scripts/update_settings.py'"
  templateName: .claude/scripts/update_settings.py.hbs
  permission: rwxrwx---
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

- **Condition:** Only generated when `enableAgentCli=true`.
- **Permission:** `rwxrwx---` (executable by owner and group, no world access).

### 5.4 config.md (line 1493)

```yaml
- name: .claude/commands/judospec/config.md
  pathExpression: "'.claude/commands/judospec/config.md'"
  templateName: .claude/commands/judospec/config.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

- **Condition:** Only generated when `enableAgentCli=true`.
- **No special permission:** Uses default file permissions.

All four entries share the same condition expression, ensuring the config subsystem is generated as a cohesive unit.

---

## 6. Data Flow Diagram

```
                                USER
                                  |
                                  v
                        /judospec:config
                    (config.md orchestrator)
                              |
             +----------------+----------------+
             |                                 |
             v                                 v
    resolve_tier.py show            update_settings.py --read
    (display tier mapping)          (output workflow JSON)
             |                                 |
             +---------> DASHBOARD <-----------+
                           |
                     AskUserQuestion
                     (select + values)
                           |
         +-----------------+------------------+
         |                 |                  |
         v                 v                  v
  update_settings.py   update_settings.py   update_settings.py
  --tier X --model Y   --set max_concurrent  --set auto_commit
         |                 |                  |
         +--------+--------+------------------+
                  |
                  v
         .claude/settings.json
         {                                     STATIC (template-generated):
           permissions: {...},  <------------- Never modified at runtime
           hooks: {...},        <------------- Never modified at runtime
           workflow: {          <------------- DYNAMIC (config-modified)
             max_concurrent: N,
             auto_commit: bool
           },
           model_tiers: {      <------------- DYNAMIC (config-modified)
             reasoning: "...",
             implementation: "...",
             utility: "..."
           }
         }
                  |
         +--------+--------+-----------+
         |        |        |           |
         v        v        v           v
    apply.md  archive.md  task-       resolve_tier.py sync
    (reads     (reads     protocol.md  (reads model_tiers)
    max_con-   auto_      (documents          |
    current,   commit)    max_concurrent      v
    auto_                  convention)  .claude/agents/*.md
    commit)                            (rewrites model:
                                       frontmatter line
                                       for all 15 agents)
```

---

## 7. Observations and Gaps

### 7.1 Mixed Concerns in settings.json

`settings.json` serves two distinct purposes:
- **Claude Code platform configuration** (`permissions`, `hooks`) -- static, generated from template, controls platform behavior
- **JUDOSPEC runtime configuration** (`workflow`, `model_tiers`) -- dynamic, modified by `/judospec:config`, controls orchestration behavior

The `update_settings.py` script's `save_settings()` function preserves all sections via full JSON round-trip (load, modify section, write all). This is safe but couples the runtime config to the platform config file. A malformed write could theoretically corrupt the permissions or hooks sections.

### 7.2 Static vs Dynamic Partition

| Section | Mutability | Modified By | Read By |
|---------|-----------|-------------|---------|
| permissions | Static | Template only | Claude Code platform |
| hooks | Static | Template only | Claude Code platform |
| workflow | Dynamic | update_settings.py | apply.md, archive.md, task-protocol.md |
| model_tiers | Dynamic | update_settings.py | resolve_tier.py |

The static sections are never read by any JUDOSPEC script; they exist purely for the Claude Code platform. The dynamic sections are never read by the Claude Code platform; they exist purely for JUDOSPEC orchestration.

### 7.3 Hardcoded Agent-to-Tier Mapping

`resolve_tier.py` contains a hardcoded `AGENT_TIERS` dict with 15 agents. Adding a new agent to the JUDOSPEC system requires:
1. Creating the agent `.md` file in the template
2. Adding an entry to `AGENT_TIERS` in `resolve_tier.py.hbs`
3. Rebuilding the template (`mvn clean install`)

There is no runtime mechanism to add new agent-to-tier mappings. The `/judospec:config` command can only change what model a tier resolves to, not which agents belong to which tier.

### 7.4 Guard-Enforced Script Layer

The `command_file_guard.py` blocks Read/Write/Edit for all JUDOSPEC commands, forcing config changes to go through Python scripts. This creates a clean abstraction:
- Orchestrators (commands) never touch files directly
- All file I/O goes through validated Python scripts
- Scripts handle validation, defaults, and error cases

This pattern is consistent across config, apply, and archive commands.

### 7.5 Read Mode is Workflow-Only

`update_settings.py --read` only outputs the `workflow` section (`max_concurrent`, `auto_commit`). It does not output `model_tiers`. The tier information is accessible only through `resolve_tier.py show`, which outputs formatted text (not JSON).

This means consumers that need both workflow settings and tier information must call both scripts, as the config command does in Step 1.

### 7.6 No Tier Validation

`update_settings.py --tier` accepts any tier name and any model name without validation. You could write `--tier foo --model bar` and it would succeed. The validation of valid tier names (reasoning/implementation/utility) happens only in `resolve_tier.py`'s `AGENT_TIERS` lookup, where unknown tiers default to "sonnet". The validation of valid model names happens nowhere -- any string is accepted.

### 7.7 Config is Consumer-Agnostic

The config command does not know about its consumers. It modifies settings.json, and consumers read settings.json independently at their own invocation time. There is no notification mechanism -- if you change `max_concurrent` while an apply is running, the change won't take effect until the next apply invocation.
