## 1. Java Helper Implementation

- [x] 1.1 Add `GENERATE_AGENT_CLI` constant to `StoredVariableHelper.java`
- [x] 1.2 Implement `shouldGenerateAgentCli()` method (default: `false`)
- [x] 1.3 Add `docLink()` helper method to `EsmProjectHelper.java`:
  - Get current output path from context
  - Determine if generating to agent-docs or skills
  - For agent-docs: return standard markdown link
  - For skills + local ref: return standard markdown link
  - For skills + cross-skill ref: return `"Title (see \`judo-X-docs\` skill)"`
- [x] 1.4 Build common module to verify compilation: `cd judo-esm-fullstack-project-template-common && mvn clean install`

## 2. Update Documentation Templates with docLink Helper

- [x] 2.1 Search all `agent-docs/**/*.md.hbs` files for cross-reference links (`](../`)
- [x] 2.2 Replace markdown links with `{{{docLink}}}` helper calls (triple braces for raw output):
  - `[Title](../path/file.md)` → `{{{docLink "../path/file.md" "Title" "currentSkill"}}}`
  - Note: Uses triple braces to prevent HTML escaping of backticks in skill references
- [x] 2.3 Update `agent-docs/backend/*.md.hbs` files
- [x] 2.4 Update `agent-docs/frontend/*.md.hbs` files
- [x] 2.5 Update `agent-docs/frontend/hooks/*.md.hbs` files
- [x] 2.6 Update `agent-docs/frontend/esm-to-ui-mappings/*.md.hbs` files
- [x] 2.7 Update `agent-docs/model/*.md.hbs` files
- [x] 2.8 Update `agent-docs/model/esm_metamodel/*.md.hbs` files
- [x] 2.9 Update `agent-docs/deployment/*.md.hbs` files
- [x] 2.10 Update `agent-docs/domain/*.md.hbs` files
- [x] 2.11 Update `agent-docs/integration-testing/*.md.hbs` files
- [ ] 2.12 Update `agent-docs/e2e-testing/*.md.hbs` files (no cross-directory links found)

## 3. Agent Template Duplication

- [x] 3.1 Copy existing `judo-backend-development.md.hbs` to `judo-backend-development-cli.md.hbs`
- [x] 3.2 Modify `judo-backend-development.md.hbs` to:
  - Remove `skills:` metadata from frontmatter
  - Reference `agent-docs/` directly in instructions
- [x] 3.3 Repeat for `judo-frontend-development.md.hbs`
- [x] 3.4 Repeat for `judo-model-development.md.hbs`
- [x] 3.5 Repeat for `judo-integration-testing.md.hbs`
- [x] 3.6 Repeat for `judo-e2e-testing.md.hbs`
- [x] 3.7 Repeat for `judo-deployment.md.hbs`
- [x] 3.8 Repeat for `judo-agent-documentation.md.hbs`
- [x] 3.9 Keep `judo-model-cli-operator.md.hbs` as CLI-only (no base version needed)

## 4. Command Template Duplication

- [x] 4.1 Audit all `.claude/commands/*.md.hbs` files for documentation references
  - Commands reference `agent-docs/` paths which work in both modes
  - Fixed incorrect skill paths (`.claude/skills/judo-domain/scripts/`) to use `agent-docs/domain/`
- [x] 4.2 Commands do not need CLI variants - they reference agent-docs directly
- [ ] 4.3 Update command templates to use `{{docLink}}` where appropriate (deferred - low priority)

## 5. Revert judo-agent-documenter Skill

- [x] 5.1 Get develop version of `SKILL.md.hbs`: `git show develop:judo-esm-fullstack-project-template-root/src/main/resources/.claude/skills/judo-agent-documenter/SKILL.md.hbs`
- [x] 5.2 Replace current `SKILL.md.hbs` with develop version
- [x] 5.3 Delete `scripts/sync-agent-docs-to-skills.py.hbs`
- [x] 5.4 Delete `header-template.md.hbs`
- [x] 5.5 Delete `templates.md.hbs`
- [x] 5.6 Delete `scripts/` directory if empty

## 6. Update fullstack-project.yaml (Root Module)

- [x] 6.1 Add `conditionExpression: "#shouldGenerateAgentCli()"` to ALL `.claude/skills/**` entries
- [x] 6.2 Add conditional agent template entries:
  - Base agents: `conditionExpression: "!#shouldGenerateAgentCli()"`
  - CLI agents: `conditionExpression: "#shouldGenerateAgentCli()"`
- [ ] 6.3 Add conditional command template entries (base vs CLI versions)
- [x] 6.4 Add `conditionExpression: "#shouldGenerateAgentCli()"` to `judo-model-cli-operator.md` entry
- [x] 6.5 Remove entries for deleted judo-agent-documenter files:
  - `sync-agent-docs-to-skills.py`
  - `header-template.md`
  - `templates.md`
- [ ] 6.6 Add duplicate entries for agent-docs → skills generation:
  - `agent-docs/backend/README.md.hbs` → `.claude/skills/judo-backend-docs/SKILL.md` (with condition)
  - `agent-docs/backend/custom-operations.md.hbs` → `.claude/skills/judo-backend-docs/custom-operations.md` (with condition)
  - (etc. for ALL agent-docs files - README.md becomes SKILL.md at top level only)
- [ ] 6.7 Ensure subdirectory README.md files keep their name in skills output

## 7. Update fullstack-project.yaml (Application Module)

- [x] 7.1 CLI JAR download profile made conditional using Handlebars `{{#if (shouldGenerateAgentCli) }}`
- [x] 7.2 model/pom.xml.hbs download-model-cli profile now wrapped with condition

## 8. Remove Generated Sync Script References

- [x] 8.1 Remove `agent-docs/sync-agent-docs-to-skills.py` entry from fullstack-project.yaml
- [x] 8.2 Remove `agent-docs/header-template.md` entry from fullstack-project.yaml
- [x] 8.3 Verified `.gitignore.hbs` does not reference sync script outputs (no changes needed)

## 9. Testing

- [ ] 9.1 Build template repository: `mvn clean install`
- [ ] 9.2 Generate test project WITHOUT `enableAgentCli`:
  - Verify `agent-docs/` is generated with all files
  - Verify `.claude/skills/` is NOT generated
  - Verify agents reference `agent-docs/` directly (no `skills:` metadata)
  - Verify `judo-model-cli-operator.md` is NOT generated
  - Verify no `judo-cli.jar` download profile activates
  - Verify cross-references in agent-docs are standard markdown links
- [ ] 9.3 Generate test project WITH `enableAgentCli=true`:
  - Verify `agent-docs/` is generated with all files
  - Verify `.claude/skills/judo-*-docs/` are generated with full structure
  - Verify top-level README.md becomes SKILL.md in skills
  - Verify subdirectory README.md stays as README.md in skills
  - Verify agents reference skills via `skills:` metadata
  - Verify `judo-model-cli-operator.md` IS generated
  - Verify CLI JAR download profile activates
  - Verify cross-references in skills are transformed (cross-skill → text reference)
- [ ] 9.4 Verify `docLink` helper transformations:
  - Local refs produce markdown links in both outputs
  - Cross-skill refs produce markdown links in agent-docs
  - Cross-skill refs produce skill text references in skills output
- [ ] 9.5 Test agent functionality in Claude Code (if possible)

## 10. Documentation Updates

- [ ] 10.1 Update `AGENTS.md` to document `enableAgentCli` flag
- [ ] 10.2 Update `README.adoc` with generator parameter documentation
- [ ] 10.3 Add migration notes for existing CLI-enabled projects
- [ ] 10.4 Document `docLink` helper usage for template developers

## 11. Cleanup

- [x] 11.1 Remove any orphaned template files (sync script templates removed)
- [x] 11.2 Verify no broken references in fullstack-project.yaml (validated)
- [x] 11.3 Run full build to catch any issues: `mvn clean install -DskipTests` (passed)
- [x] 11.4 Review generated .gitignore for any stale entries (no sync references found)
- [ ] 11.5 Verify all agent-docs markdown links have been converted to `{{docLink}}` (deferred - Section 2)

## Implementation Notes

### Completed Work
- **Java helpers**: `shouldGenerateAgentCli()` and `docLink()` / `docLinkSimple()` implemented
- **docLink helper enhanced**: Now checks `shouldGenerateAgentCli()` flag - when false, always returns markdown links
- **Agent templates**: Base versions (no skills: metadata) and CLI versions (with skills:) created
- **fullstack-project.yaml (root)**: Conditional expressions added for all skills and agent variants
- **fullstack-project.yaml (application)**: CLI JAR download wrapped in `{{#if (shouldGenerateAgentCli) }}`
- **judo-agent-documenter**: Reverted to develop state, sync script templates removed
- **Section 2 Complete**: All cross-directory links in agent-docs templates converted to `{{{docLink}}}` helper
  - Uses triple braces to prevent HTML escaping of backticks in skill references
  - Helper returns markdown links when `enableAgentCli=false` (default)
  - Helper returns skill text references for cross-skill links when `enableAgentCli=true`
- **Build verification**: `mvn clean install -DskipTests` passes
- **Generation verification**: Tested with mlszksz-platform, links render correctly

### Deferred Work (Low Priority)
- **Section 6.6-6.7**: Adding duplicate YAML entries for agent-docs → skills generation
  - Requires significant YAML additions for all agent-docs files
  - Skills are conditional but don't auto-generate from agent-docs templates yet
  - Can be addressed when skill generation from agent-docs is prioritized

### Key Design Decisions
1. **docLink vs docLinkSimple**: Two helper methods to avoid Handlebars naming conflicts
   - `docLink(targetPath, linkText, currentSkill)` - for skills output with cross-skill transformation
   - `docLinkSimple(targetPath, linkText)` - for agent-docs output (always markdown link)
2. **Commands**: Reference `agent-docs/` directly, no CLI variants needed
3. **judo-model-cli-operator**: CLI-only agent (no base version)
