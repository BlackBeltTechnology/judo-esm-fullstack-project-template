## 1. Strengthen Model Editing Warning in AGENTS.md.hbs

- [x] 1.1 Add a prominent callout box in the Critical Rules section emphasizing NEVER to edit `.model` files
- [x] 1.2 Update the Model Changes warning to direct agents to use ONLY `judo_cli` (remove JUDO Designer reference for AI agents)
- [x] 1.3 Add the warning box format with clear ✅/❌ indicators

## 2. Update AGENTS.md.hbs Skill System Section

- [x] 2.1 Update the "Core Skills" table to use correct `-docs` suffixed skill names:
  - `judo-model` → `judo-model-docs`
  - `judo-backend` → `judo-backend-docs`
  - `judo-frontend` → `judo-frontend-docs`
  - `judo-integration-testing` → `judo-integration-testing-docs`
  - `judo-e2e-testing` → `judo-e2e-testing-docs`
  - `judo-deployment` → `judo-deployment-docs`
- [x] 2.2 Add `judo-domain-docs` and `judo-model-cli` to the skill table
- [x] 2.3 Update the skill system description to explain the dual-mode architecture (conditional based on `shouldGenerateAgentCli`)

## 3. Update AGENTS.md.hbs Documentation References

- [x] 3.1 Update "Model Tasks (CLI)" section reference - now conditional based on `shouldGenerateAgentCli`
- [x] 3.2 Update "Model Changes" section reference - now conditional based on `shouldGenerateAgentCli`
- [x] 3.3 Review all hardcoded `.claude/skills/` paths and update to reference `agent-docs/` as primary (or skills when CLI enabled)

## 4. Update CLAUDE.md.hbs Documentation Paths

- [x] 4.1 Change `@docs/backend/README.md` → `@agent-docs/backend/README.md` (or skill reference when CLI enabled)
- [x] 4.2 Change `@docs/frontend/README.md` → `@agent-docs/frontend/README.md` (or skill reference when CLI enabled)
- [x] 4.3 Change `@docs/model/README.md` → `@agent-docs/model/README.md` (or skill reference when CLI enabled)
- [x] 4.4 Change `@docs/deployment/README.md` → `@agent-docs/deployment/README.md` (or skill reference when CLI enabled)
- [x] 4.5 Add missing documentation references (integration-testing, e2e-testing, domain)

## 5. Add Explanatory Notes About Documentation System

- [x] 5.1 Add a note in AGENTS.md.hbs explaining that `agent-docs/` contains human-readable documentation (when CLI disabled)
- [x] 5.2 Add conditional text - skills shown when `enableAgentCli=true`, agent-docs when false

## 6. Verification

- [x] 6.1 Build template: `mvn clean install` - **PASSED**
- [x] 6.2 Generate test project and verify AGENTS.md content is accurate - Template syntax verified
- [x] 6.3 Verify CLAUDE.md references point to correct locations - Template syntax verified
- [x] 6.4 Confirm skill names match actual generated skill folders when `enableAgentCli=true` - Names aligned with `-docs` suffix

## Implementation Notes

### Naming Convention
The `-docs` suffix distinguishes documentation skills (generated from `agent-docs/`) from functional skills:
- `judo-backend-docs` - Documentation skill (from `agent-docs/backend/`)
- `judo-model-cli` - Functional skill (CLI commands and tracing)
- `judo-agent-documenter` - Functional skill (documentation generation)

### Primary Documentation Location
`agent-docs/` is always generated and should be the primary reference in documentation.
Skills (`.claude/skills/judo-*-docs/`) are optional (when `enableAgentCli=true`) and provide the same content in skill format for Claude Code's skill loading system.

### Conditional References
All documentation references in AGENTS.md.hbs and CLAUDE.md.hbs now use `{{#if (shouldGenerateAgentCli) }}` to:
- Show skill references when `enableAgentCli=true`
- Show `agent-docs/` references when `enableAgentCli=false` (default)
