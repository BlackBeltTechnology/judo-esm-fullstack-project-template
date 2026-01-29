## Why

Currently, the agent-docs to skills synchronization requires either a manual Python script execution or relies on complex runtime processing. This creates friction and inconsistency between generated projects.

The goal is to make CLI-related features (skills, CLI JAR, CLI operator agent) **opt-in** via a single configuration flag, while ensuring the base agent documentation (`agent-docs/`) is always available.

## What Changes

### Single Configuration Flag: `enableAgentCli`

A new generator parameter `enableAgentCli` (default: `false`) controls ALL CLI-related features:

| Feature | `enableAgentCli=false` (DEFAULT) | `enableAgentCli=true` |
|---------|----------------------------------|----------------------|
| `agent-docs/` | ✅ Generated | ✅ Generated |
| `.claude/skills/` (ALL) | ❌ NOT generated | ✅ Generated |
| `judo-cli.jar` download | ❌ NOT downloaded | ✅ Downloaded |
| `judo-model-cli-operator.md` agent | ❌ NOT generated | ✅ Generated |
| Agent references | Direct `agent-docs/` paths | Skills (`judo-*-docs`) |
| Command references | Direct `agent-docs/` paths | Skills |

### Handlebars-Based Dual Output (No Sync Script)

Instead of a runtime sync script, the **same Handlebars templates** generate output to **two locations** when `enableAgentCli=true`:

```
Template: agent-docs/backend/README.md.hbs
    │
    ├──► agent-docs/backend/README.md        (ALWAYS generated)
    │
    └──► .claude/skills/judo-backend-docs/SKILL.md   (ONLY when enableAgentCli=true)
```

This is achieved via `conditionExpression` in `fullstack-project.yaml`:

```yaml
# Always generated
- name: agent-docs/backend/README.md
  pathExpression: "'agent-docs/backend/README.md'"
  templateName: agent-docs/backend/README.md.hbs
  actorTypeBased: false

# Only when CLI enabled - SAME template, different output
- name: .claude/skills/judo-backend-docs/SKILL.md
  pathExpression: "'.claude/skills/judo-backend-docs/SKILL.md'"
  templateName: agent-docs/backend/README.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

### Skills Directory Structure

When `enableAgentCli=true`, skills mirror the agent-docs structure:

- Top-level `README.md` → becomes `SKILL.md`
- Subdirectory `README.md` → stays as `README.md`
- All other `.md` files → same filename
- All files have cross-references transformed when pointing outside the skill

```
.claude/skills/
├── judo-backend-docs/
│   ├── SKILL.md                     # From backend/README.md.hbs
│   ├── custom-operations.md         # From backend/custom-operations.md.hbs
│   └── interceptors.md              # From backend/interceptors.md.hbs
├── judo-frontend-docs/
│   ├── SKILL.md                     # From frontend/README.md.hbs
│   ├── hooks/
│   │   ├── README.md                # Subdirectory keeps README.md name
│   │   ├── action-hooks.md
│   │   └── data-hooks.md
│   └── theming.md
└── judo-model-docs/
    ├── SKILL.md
    └── esm_metamodel/
        ├── index.md
        ├── structure.md
        └── type.md
```

### Cross-Reference Transformation with `docLink` Helper

A new Handlebars helper `docLink` transforms documentation links based on the output path:

**Usage in templates:**
```handlebars
{{docLink "../backend/README.md" "Backend Guide"}}
{{docLink "./custom-operations.md" "Custom Operations"}}
```

**Transformation logic:**

The helper determines the output type from the current generation path:
- If generating to `agent-docs/` → always output standard markdown link
- If generating to `.claude/skills/` → check if cross-skill reference:
  - Local reference (same skill) → standard markdown link
  - Cross-skill reference → text with skill reference

**Example transformations when generating `.claude/skills/judo-backend-docs/SKILL.md`:**

| Template Code | Output |
|---------------|--------|
| `{{docLink "./custom-operations.md" "Custom Ops"}}` | `[Custom Ops](./custom-operations.md)` |
| `{{docLink "../frontend/README.md" "Frontend"}}` | `Frontend (see \`judo-frontend-docs\` skill)` |
| `{{docLink "../integration-testing/README.md" "Testing"}}` | `Testing (see \`judo-integration-testing-docs\` skill)` |

**Same template generating `agent-docs/backend/README.md`:**

| Template Code | Output |
|---------------|--------|
| `{{docLink "./custom-operations.md" "Custom Ops"}}` | `[Custom Ops](./custom-operations.md)` |
| `{{docLink "../frontend/README.md" "Frontend"}}` | `[Frontend](../frontend/README.md)` |
| `{{docLink "../integration-testing/README.md" "Testing"}}` | `[Testing](../integration-testing/README.md)` |

### Two Agent Template Versions

Each agent has TWO template files to handle the different reference styles:

```
.claude/agents/
├── judo-backend-development.md.hbs           # References agent-docs/ directly
├── judo-backend-development-cli.md.hbs       # References skills (judo-*-docs)
├── judo-frontend-development.md.hbs
├── judo-frontend-development-cli.md.hbs
└── judo-model-cli-operator.md.hbs            # ONLY generated when CLI enabled
```

The `fullstack-project.yaml` uses `conditionExpression` to select:
- When `enableAgentCli=false`: Generate from `*-development.md.hbs`
- When `enableAgentCli=true`: Generate from `*-development-cli.md.hbs`

### Two Command Template Versions

Commands that reference documentation also have dual versions:

```
.claude/commands/
├── judo-backend-operation.md.hbs             # References agent-docs/
├── judo-backend-operation-cli.md.hbs         # References skills
└── ...
```

### Skills Completely Omitted When Disabled

When `enableAgentCli=false`, NO skills are generated:
- ❌ `judo-*-docs/` skills (synced from agent-docs)
- ❌ `judo-model-cli/` skill
- ❌ `agent-delegation/` skill
- ❌ `cross-cutting-tasks/` skill
- ❌ `judo-agent-documenter/` skill

### Revert judo-agent-documenter to develop

The `judo-agent-documenter` skill will be reverted to its `develop` branch state (commit `840093c`), removing:
- `scripts/sync-agent-docs-to-skills.py`
- `header-template.md`
- `templates.md`

Keeping only:
- `SKILL.md.hbs` (simplified version from develop)

### Implementation Components

1. **StoredVariableHelper.java** - Add new helper method:
   ```java
   public static final String GENERATE_AGENT_CLI = "generateAgentCli";
   
   public static synchronized Boolean shouldGenerateAgentCli() {
       if (ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI) == null) {
           return false;  // Default: disabled
       }
       return Boolean.parseBoolean(
           (String) ThreadLocalContextHolder.getVariable(GENERATE_AGENT_CLI)
       );
   }
   ```

2. **EsmProjectHelper.java** - Add `docLink` helper:
   ```java
   public static String docLink(String targetPath, String linkText, Options options) {
       // Get current output path from context
       // Determine if generating to agent-docs or skills
       // Transform cross-skill references when in skills output
   }
   ```

3. **fullstack-project.yaml** - Add `conditionExpression: "#shouldGenerateAgentCli()"` to:
   - All `.claude/skills/**` entries
   - CLI-enabled agent variants
   - CLI-enabled command variants
   - `judo-model-cli-operator.md`
   - CLI JAR download profile entries

4. **Agent Templates** - Create two versions:
   - Base version: References `agent-docs/` directly, no `skills:` metadata
   - CLI version: References skills via `skills:` metadata header

5. **Command Templates** - Create two versions for commands that reference documentation

6. **Documentation Templates** - Replace all markdown links with `{{docLink}}` helper calls

## Project Structure Comparison

### When `enableAgentCli=false` (DEFAULT):
```
project/
├── agent-docs/                              # ✅ Human-readable docs
│   ├── backend/
│   │   ├── README.md
│   │   ├── custom-operations.md
│   │   └── interceptors.md
│   ├── frontend/
│   │   ├── README.md
│   │   └── hooks/
│   │       ├── README.md
│   │       └── action-hooks.md
│   └── model/README.md
├── .claude/
│   ├── agents/
│   │   ├── judo-backend-development.md     # References: agent-docs/backend/
│   │   ├── judo-frontend-development.md    # References: agent-docs/frontend/
│   │   └── (NO judo-model-cli-operator.md)
│   ├── commands/                           # Reference: agent-docs/
│   └── (NO skills/ directory)
└── (NO judo-cli.jar)
```

### When `enableAgentCli=true`:
```
project/
├── agent-docs/                              # ✅ Human-readable docs
│   ├── backend/
│   │   ├── README.md
│   │   ├── custom-operations.md
│   │   └── interceptors.md
│   ├── frontend/
│   │   ├── README.md
│   │   └── hooks/
│   │       ├── README.md
│   │       └── action-hooks.md
│   └── model/README.md
├── .claude/
│   ├── agents/
│   │   ├── judo-backend-development.md     # skills: judo-backend-docs
│   │   ├── judo-frontend-development.md    # skills: judo-frontend-docs
│   │   └── judo-model-cli-operator.md      # ✅ CLI operator agent
│   ├── commands/                           # Reference skills
│   └── skills/
│       ├── judo-backend-docs/
│       │   ├── SKILL.md                    # ✅ From agent-docs
│       │   ├── custom-operations.md
│       │   └── interceptors.md
│       ├── judo-frontend-docs/
│       │   ├── SKILL.md
│       │   └── hooks/
│       │       ├── README.md               # Subdirs keep README.md
│       │       └── action-hooks.md
│       ├── judo-model-docs/SKILL.md
│       ├── judo-model-cli/SKILL.md         # ✅ CLI-specific
│       ├── agent-delegation/SKILL.md       # ✅ Claude orchestration
│       ├── cross-cutting-tasks/SKILL.md    # ✅ Task chains
│       └── judo-agent-documenter/SKILL.md       # ✅ Reverted to develop
├── model/target/judo-cli.jar               # ✅ Downloaded
└── judo.sh                                 # CLI commands available
```

## Impact

### Modified Files:
- `StoredVariableHelper.java` - Add `shouldGenerateAgentCli()` helper
- `EsmProjectHelper.java` - Add `docLink()` helper for reference transformation
- `fullstack-project.yaml` (root) - Add conditional expressions for skills
- `fullstack-project.yaml` (application) - Add conditional for CLI JAR download
- `agent-docs/**/*.md.hbs` - Replace markdown links with `{{docLink}}` helper calls
- `.claude/agents/*.md.hbs` - Create base versions (reference agent-docs)
- `.claude/agents/*-cli.md.hbs` - Rename existing to CLI versions
- `.claude/commands/*.md.hbs` - Create base/CLI variants as needed
- `.claude/skills/judo-agent-documenter/` - Revert to develop state

### Removed Files:
- `.claude/skills/judo-agent-documenter/scripts/sync-agent-docs-to-skills.py.hbs`
- `.claude/skills/judo-agent-documenter/header-template.md.hbs`
- `.claude/skills/judo-agent-documenter/templates.md.hbs`
- `agent-docs/sync-agent-docs-to-skills.py` (generated output)
- `agent-docs/header-template.md` (generated output)

### New Files:
- `.claude/agents/judo-backend-development.md.hbs` (base, no skills)
- `.claude/agents/judo-frontend-development.md.hbs` (base, no skills)
- `.claude/commands/judo-backend-operation.md.hbs` (base, reference agent-docs)
- (etc. for each agent and command that needs dual versions)

### Backward Compatibility:
- Default behavior (`enableAgentCli=false`) provides simpler output
- Existing projects using CLI features can set `enableAgentCli=true`
- No runtime dependencies (Python not required)
- All generation happens at template processing time
