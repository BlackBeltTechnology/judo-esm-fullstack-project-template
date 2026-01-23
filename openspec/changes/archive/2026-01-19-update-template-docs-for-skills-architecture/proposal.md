## Why

The `2026-01-16-add-enable-agent-cli-flag` change introduced a new skills architecture where documentation from `agent-docs/` is conditionally generated as skills with the naming convention `judo-<folder>-docs` (e.g., `agent-docs/backend/` → `judo-backend-docs` skill).

However, the generated project's `AGENTS.md.hbs` and `CLAUDE.md.hbs` templates still reference the **old skill names** (e.g., `judo-model`, `judo-backend`) instead of the new `-docs` suffixed names, and don't accurately reflect the dual-mode architecture (`enableAgentCli` flag).

This creates confusion because:
1. The skill names in documentation don't match the actual generated skill folder names
2. The documentation describes a skills system that only exists when `enableAgentCli=true`
3. References to `agent-docs/` aren't included for the default (non-CLI) mode

## What Changes

### 1. Strengthen Model Editing Warning

**Add prominent warning in AGENTS.md.hbs Critical Rules section:**

The existing warning about never editing `.model` files directly MUST be made MORE PROMINENT. This is the single most important rule for AI assistants.

```markdown
┌─────────────────────────────────────────────────────────────────────────────┐
│ ⛔ CRITICAL: NEVER EDIT .model FILES DIRECTLY                               │
│                                                                             │
│ The `/model/*.model` XML files are managed exclusively by the JUDO Model   │
│ CLI. Direct edits WILL BE OVERWRITTEN and may corrupt the model.           │
│                                                                             │
│ ✅ ALWAYS use: JUDO Model CLI (`judo_cli`) for ALL model changes           │
│ ❌ NEVER: Edit XML directly, even for "simple" changes                     │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 2. Update AGENTS.md.hbs Skill System Section

**Current (incorrect):**
```markdown
| Skill | Purpose |
|-------|---------|
| `judo-model` | ESM model development, CLI queries, and mutations |
| `judo-backend` | Java backend patterns, custom operations, and DAOs |
```

**Updated (correct):**
```markdown
| Skill | Purpose |
|-------|---------|
| `judo-model-docs` | ESM model development and CLI operations |
| `judo-backend-docs` | Java backend patterns, custom operations, and DAOs |
| `judo-frontend-docs` | React development, hooks, and UI patterns |
| `judo-integration-testing-docs` | Integration test infrastructure and patterns |
| `judo-e2e-testing-docs` | Playwright E2E testing and helpers |
| `judo-deployment-docs` | Build system, Karaf, and operations |
| `judo-domain-docs` | Domain context and business capabilities |
| `judo-model-cli` | CLI-specific commands and tracing |
```

### 3. Add Conditional Documentation Mode

The templates should explain that documentation location depends on the `enableAgentCli` configuration:

- **When `enableAgentCli=false` (default)**: Documentation is in `agent-docs/` and agents reference it directly
- **When `enableAgentCli=true`**: Documentation is also available as skills (`.claude/skills/judo-*-docs/`)

### 4. Update CLAUDE.md.hbs References

**Current:**
```markdown
After reading `AGENTS.md`, load the appropriate detailed guide based on your task:
- Backend Java work → `@docs/backend/README.md`
- Frontend React work → `@docs/frontend/README.md`
```

**Updated:**
```markdown
After reading `AGENTS.md`, load the appropriate detailed guide based on your task:
- Backend Java work → `@agent-docs/backend/README.md`
- Frontend React work → `@agent-docs/frontend/README.md`
- Model changes → `@agent-docs/model/README.md`
- Build/deploy tasks → `@agent-docs/deployment/README.md`
- Integration tests → `@agent-docs/integration-testing/README.md`
- E2E tests → `@agent-docs/e2e-testing/README.md`
```

### 5. Update Model Task References

**Current:**
```markdown
For detailed patterns, see `.claude/skills/judo-model/`.
```

**Updated:**
```markdown
For detailed patterns, see `agent-docs/model/` or load the `judo-model-docs` skill.
```

### 6. Update Tracing Reference

**Current:**
```markdown
For tracing, see `.claude/skills/judo-model/tracing/`
```

**Updated:**
```markdown
For tracing, see `agent-docs/model/` or the `judo-model-docs` skill.
```

## Impact

### Modified Files:
- `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs`
- `judo-esm-fullstack-project-template-root/src/main/resources/CLAUDE.md.hbs`

### No New Files

### Backward Compatibility:
- Generated projects will have accurate documentation reflecting the actual skills architecture
- No code changes required - only documentation template updates
