## Context

The JUDO template currently organizes the `judospec:research` command under `skills/judospec-research/`. This predates the convention-based command naming pattern where the file path determines the command identifier. The new pattern uses `commands/<namespace>/<command>/` structure, enabling automatic parsing of `namespace:command` from the path.

Current structure:
```
.claude/
  skills/
    judospec-research/
      SKILL.md.hbs
      script.py.hbs
```

Target structure:
```
.claude/
  commands/
    judospec/
      research.md.hbs
  scripts/
    add-spec.py.hbs
```

## Goals / Non-Goals

**Goals:**
- Align `judospec:research` with convention-based command naming
- Move script to centralized `scripts/` location for better organization
- Simplify frontmatter (name derived from path, not explicit configuration)
- Maintain identical command behavior and user experience

**Non-Goals:**
- Changing command functionality or behavior
- Adding new features to the research command
- Modifying other commands or skills
- Backward compatibility for intermediate states (clean cutover)

## Decisions

### 1. Use `commands/judospec/` directory for judospec commands

**Decision:** Place command at `.claude/commands/judospec/research.md.hbs`

**Rationale:** The `commands/judospec/` directory groups all judospec-related commands. The filename `research.md` combined with the parent directory `judospec/` naturally produces the `judospec:research` command name.

**Alternatives considered:**
- Keep in `skills/` with renamed path → Confuses skill vs command semantics
- Use nested `commands/judospec/research/COMMAND.md` → Unnecessarily deep nesting
- Use flat `commands/judospec-research.md` → Doesn't leverage directory-based namespacing

### 2. Use flat file naming (research.md, not COMMAND.md)

**Decision:** Use `research.md.hbs` as the command file name within `commands/judospec/`.

**Rationale:** The filename becomes the command name when combined with the namespace directory. Future judospec commands will follow the same pattern: `commands/judospec/<command>.md`.

### 3. Move script to central `scripts/` directory

**Decision:** Move `script.py.hbs` to `.claude/scripts/add-spec.py.hbs`

**Rationale:** Scripts are shared utilities, not command-specific. Centralizing them in `scripts/` improves discoverability and allows reuse across commands.

### 4. Update frontmatter to use path-derived naming

**Decision:** Change frontmatter to `name: research` only (namespace from parent directory).

**Rationale:** The path `commands/judospec/research.md` already encodes the full command name. The `judospec/` directory provides the namespace, and `research.md` provides the command name.

## Risks / Trade-offs

**[Risk] References to old paths in documentation or other templates**
→ Search codebase for references to `skills/judospec-research` and update all occurrences

**[Risk] Template registry paths out of sync**
→ Update `fullstack-project.yaml` atomically with file moves

**[Trade-off] Script naming (`add-spec.py`) less descriptive than original**
→ Acceptable - scripts directory provides context, and the name matches its primary function
