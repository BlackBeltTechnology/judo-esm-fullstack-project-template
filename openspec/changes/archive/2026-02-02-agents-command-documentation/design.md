## Context

`AGENTS.md.hbs` currently contains command documentation with:
- Available Commands table (command → purpose → delegates to)
- Command Patterns grouped by category (lifecycle, model, development, testing, orchestrator)
- Deprecated Commands list
- Command Structure YAML example

This documentation exists but isn't enforced by specs. When new commands are added (e.g., `/judospec:research`), the AGENTS.md.hbs may not be updated, leading to incomplete documentation.

The OpenSpec workflow uses specs to define requirements. By adding a spec requirement that says "when commands change, update AGENTS.md.hbs", future changes will automatically include this task.

## Goals / Non-Goals

**Goals:**
- Define AGENTS.md.hbs as the canonical command reference in specs
- Ensure command-related changes include AGENTS.md.hbs update tasks
- Document the required sections and format for command documentation

**Non-Goals:**
- Changing the actual AGENTS.md.hbs format (it's already well-structured)
- Auto-generating command documentation from command files
- Adding validation tooling to check AGENTS.md.hbs accuracy

## Decisions

### Decision 1: Spec location

**Choice**: Create new spec `agents-md-command-reference` + modify existing `agent-documentation` spec.

**Rationale**: The new spec focuses on command documentation structure. The existing `agent-documentation` spec gains the "update when commands change" requirement, since it already covers AGENTS.md.hbs concerns.

### Decision 2: Required sections in AGENTS.md.hbs

**Choice**: Document these as requirements in the spec:
1. **Available Commands table** - All commands with purpose and delegation target
2. **Command Patterns** - Grouped by category with usage examples
3. **Deprecated Commands** - Archived commands with migration paths
4. **Command Structure** - YAML frontmatter format reference

**Rationale**: These sections already exist and provide a good structure. Formalizing them ensures they're maintained.

### Decision 3: Update trigger

**Choice**: The spec states: "When a change adds, modifies, or removes commands, AGENTS.md.hbs MUST be updated."

**Rationale**: This makes the requirement explicit. When someone creates a command-related change via `/opsx:new`, they'll see this requirement and include the appropriate tasks.

## Risks / Trade-offs

**[Risk] Spec not read during changes** → Mitigation: The spec requirement will surface when tasks are created, as the spec is referenced during `/opsx:apply`.

**[Risk] Over-specification** → Mitigation: Keep requirements minimal - focus on "what must exist" not "how it must look". Allow flexibility in documentation style.

**[Trade-off] Manual enforcement** → The spec defines the requirement, but humans still need to follow it. No automated validation. This is acceptable for documentation requirements.
