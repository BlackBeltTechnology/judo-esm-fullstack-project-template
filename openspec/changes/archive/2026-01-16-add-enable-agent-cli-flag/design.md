## Context

The JUDO ESM Fullstack Project Template generates complete JUDO applications including AI assistant integration (agents, skills, commands). Currently, the relationship between `agent-docs/` (human-readable documentation) and `.claude/skills/` (Claude subagent knowledge) requires a manual Python sync script.

This change introduces an opt-in configuration flag (`enableAgentCli`) that controls whether CLI-related features are generated, using Handlebars template generation rather than runtime scripts.

**Stakeholders:**
- Template developers (BlackBelt Technology)
- Generated project users (JUDO application developers)
- AI agents (Claude subagents consuming skills)

**Constraints:**
- Must use existing `conditionExpression` mechanism in `fullstack-project.yaml`
- Must follow established `StoredVariableHelper` pattern for configuration flags
- Must maintain backward compatibility (default behavior = simpler output)
- Cannot require runtime dependencies (Python, bash scripts) for core functionality

## Goals / Non-Goals

**Goals:**
- Single opt-in flag (`enableAgentCli`) controls ALL CLI-related features
- Eliminate need for runtime sync scripts
- Provide clean default output (agent-docs only, no skills) for simpler projects
- Enable full CLI integration for projects that need it
- Use existing Handlebars template infrastructure for dual output
- Transform cross-references intelligently based on output context

**Non-Goals:**
- Runtime synchronization between agent-docs and skills
- Modifying the sync script logic (script will be removed)
- Changing agent-docs content or structure
- Supporting partial CLI features (all-or-nothing flag)

## Decisions

### Decision 1: Single Opt-In Flag

**Choice:** Use single `enableAgentCli` flag that controls ALL related features.

**Rationale:**
- Simpler user experience (one flag to understand)
- Related features are tightly coupled (skills without CLI JAR is incomplete)
- Follows existing pattern (`generateE2eModule`, `generateDockerModule`, etc.)
- Reduces configuration complexity

**Alternatives considered:**
1. **Multiple flags** (enableSkills, enableCliJar, enableCliAgent) - Too complex, features are interdependent
2. **Always generate everything** - Bloats simple projects that don't need CLI features
3. **Opt-out flag** (disableAgentCli) - Inconsistent with existing opt-in patterns for optional features

### Decision 2: Handlebars Dual Output vs Runtime Sync

**Choice:** Generate to both `agent-docs/` and `.claude/skills/` from SAME templates at generation time.

**Rationale:**
- No runtime dependencies (Python not required)
- Deterministic output (same template = same content)
- Uses existing `conditionExpression` infrastructure
- Simpler for users (no manual steps)
- Follows existing template generation patterns

**Alternatives considered:**
1. **Python sync script in Maven** - Adds Python dependency, runtime complexity
2. **Bash sync script** - Platform compatibility issues, shell escaping complexity
3. **Java sync in generator plugin** - Requires plugin modifications, out of scope
4. **Post-generation hook** - Adds build complexity, harder to debug

**Implementation:**
```yaml
# Always generated
- name: agent-docs/backend/README.md
  pathExpression: "'agent-docs/backend/README.md'"
  templateName: agent-docs/backend/README.md.hbs
  actorTypeBased: false

# Conditionally generated - SAME template
- name: .claude/skills/judo-backend-docs/SKILL.md
  pathExpression: "'.claude/skills/judo-backend-docs/SKILL.md'"
  templateName: agent-docs/backend/README.md.hbs
  actorTypeBased: false
  conditionExpression: "#shouldGenerateAgentCli()"
```

### Decision 3: `docLink` Handlebars Helper for Cross-References

**Choice:** Create a `docLink` helper that transforms markdown links based on output context.

**Rationale:**
- Single source of truth for link transformation logic
- Helper can determine output context from generation path
- Clean template syntax: `{{docLink "../backend/README.md" "Backend Guide"}}`
- No manual context passing required - helper derives context from output path

**Helper signature:**
```java
public static String docLink(String targetPath, String linkText, Options options)
```

**Transformation logic:**

1. **Get current output path** from Handlebars context/ThreadLocalContextHolder
2. **Determine output type:**
   - Path starts with `agent-docs/` → agent-docs output
   - Path starts with `.claude/skills/` → skills output
3. **For agent-docs output:** Always return standard markdown link
4. **For skills output:**
   - Parse current skill from path (e.g., `.claude/skills/judo-backend-docs/` → `backend`)
   - Check if target path exits current skill directory (contains `../` that goes beyond skill root)
   - Local reference → standard markdown link
   - Cross-skill reference → `"Link Text (see \`judo-X-docs\` skill)"`

**Example transformations:**

When generating `.claude/skills/judo-backend-docs/SKILL.md`:
| Input | Output |
|-------|--------|
| `{{docLink "./custom-operations.md" "Custom Ops"}}` | `[Custom Ops](./custom-operations.md)` |
| `{{docLink "../frontend/README.md" "Frontend"}}` | `Frontend (see \`judo-frontend-docs\` skill)` |

When generating `agent-docs/backend/README.md`:
| Input | Output |
|-------|--------|
| `{{docLink "./custom-operations.md" "Custom Ops"}}` | `[Custom Ops](./custom-operations.md)` |
| `{{docLink "../frontend/README.md" "Frontend"}}` | `[Frontend](../frontend/README.md)` |

### Decision 4: Two Agent/Command Template Files

**Choice:** Create separate template files for base vs CLI-enabled agents and commands.

**Rationale:**
- Clear separation of concerns
- Easier to maintain and understand
- Avoids complex Handlebars conditionals within templates
- Each template is self-contained and testable
- Follows "explicit is better than implicit" principle

**Alternatives considered:**
1. **Single template with conditionals** - Makes templates harder to read, test, and maintain
2. **Template includes/partials** - Adds complexity, harder to trace full output
3. **Post-processing** - Requires additional tooling, harder to debug

**File naming convention:**
```
.claude/agents/
├── judo-backend-development.md.hbs       # Base: references agent-docs/
├── judo-backend-development-cli.md.hbs   # CLI: references skills
└── judo-model-cli-operator.md.hbs        # CLI-only (no base version)

.claude/commands/
├── judo-backend-operation.md.hbs         # Base: references agent-docs/
├── judo-backend-operation-cli.md.hbs     # CLI: references skills
└── ...
```

### Decision 5: Default to Disabled

**Choice:** `enableAgentCli` defaults to `false`.

**Rationale:**
- Simpler default output for most projects
- Opt-in for advanced features follows security principle of least privilege
- Reduces generated file count for projects that don't need CLI
- Consistent with `generateE2eModule`, `generateKeycloakTheme` defaults

**Impact:**
- New projects get simpler, cleaner output by default
- Existing projects wanting CLI must explicitly enable flag
- Documentation must clearly explain how to enable CLI features

### Decision 6: Skills Directory Structure

**Choice:** Mirror agent-docs structure with specific naming rules.

**Rules:**
- Top-level `README.md` → becomes `SKILL.md` (Claude Code skill entry point)
- Subdirectory `README.md` → stays as `README.md`
- All other `.md` files → same filename
- Directory structure preserved exactly

**Rationale:**
- `SKILL.md` is Claude Code's convention for skill entry points
- Subdirectories don't need special treatment
- Preserves navigation and relative paths within skill

### Decision 7: Revert judo-agent-documenter to develop

**Choice:** Remove sync-related files from judo-agent-documenter skill, keep only core SKILL.md.

**Rationale:**
- Sync script no longer needed (Handlebars handles dual output)
- header-template.md and templates.md were only for sync workflow
- Simpler skill focuses on documentation management guidance
- Reduces generated file count

**Files to remove:**
- `scripts/sync-agent-docs-to-skills.py.hbs`
- `header-template.md.hbs`
- `templates.md.hbs`

**Files to keep (reverted to develop state):**
- `SKILL.md.hbs` (simplified version)

## Risks / Trade-offs

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Template duplication maintenance | Medium | Medium | Clear naming convention, automated tests |
| Inconsistent agent-docs vs skills content | Low | High | Same template source eliminates drift |
| Breaking existing CLI-enabled projects | Medium | Medium | Document migration path, version notes |
| Increased template file count | High | Low | Clear organization, worth the explicitness |
| docLink helper complexity | Medium | Medium | Thorough testing, clear documentation |
| Many markdown links to update | High | Medium | Systematic search/replace, validation |

**Trade-offs accepted:**
- **More template files** vs **Simpler conditional logic**: Explicit separation wins
- **Two output paths for same content** vs **Runtime sync**: Generation-time wins
- **Default disabled** vs **Default enabled**: Simpler default wins
- **All-or-nothing flag** vs **Granular control**: Simplicity wins
- **Update all markdown links** vs **Runtime transformation**: Generation-time wins

## Migration Plan

### For Template Repository

1. Add `shouldGenerateAgentCli()` to `StoredVariableHelper.java`
2. Add `docLink()` helper to `EsmProjectHelper.java`
3. Update all agent-docs templates to use `{{docLink}}` for cross-references
4. Create base agent templates (copy existing, modify references, remove skills metadata)
5. Rename existing agent templates to `-cli.md.hbs`
6. Create base command templates where needed
7. Update `fullstack-project.yaml` with conditional expressions
8. Revert `judo-agent-documenter` to develop state
9. Remove sync script template entries
10. Build and test: `mvn clean install`

### For Existing Projects Using CLI

Projects that currently use CLI features need to:
1. Regenerate with `enableAgentCli=true` parameter
2. Verify skills are generated in `.claude/skills/`
3. Verify CLI JAR is downloaded
4. Test agent functionality

### Rollback

If issues discovered:
1. Revert template changes
2. Restore sync script templates
3. Regenerate projects
4. Resume manual sync workflow

## Open Questions

1. **How to access current output path in helper?**
   - Need to verify mechanism in judo-generator-commons
   - Options: Handlebars Options context, ThreadLocalContextHolder, special variable
   - Will investigate during implementation

2. **Should commands also have dual versions?**
   - Yes, commands that reference documentation need base vs CLI versions
   - Audit needed to identify which commands reference docs

3. **Performance impact of dual generation?**
   - Each template processed twice when CLI enabled
   - Expected to be negligible (template processing is fast)
   - Can measure during testing

## References

- Existing `conditionExpression` usage in `fullstack-project.yaml`
- `StoredVariableHelper.java` pattern for configuration flags
- `EsmProjectHelper.java` for Handlebars helper patterns
- develop branch commit `840093c` for judo-agent-documenter original state
- Claude Code skills documentation: https://code.claude.com/docs/en/skills
