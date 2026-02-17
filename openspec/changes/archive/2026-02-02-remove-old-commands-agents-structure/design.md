## Context

The JUDO ESM Fullstack Project Template has accumulated 12 command templates that overlap with existing functionality or serve niche use cases. The template evolved organically, and some commands were added experimentally without clear success criteria. The current set of commands creates noise in `/judo:help` output and cognitive burden for users trying to understand which commands to use.

**Current state:**
- 15+ command templates in `.claude/commands/`
- Each command is registered in `fullstack-project.yaml`
- The help command (`judo-help.md.hbs`) references all available commands

**Constraints:**
- Cannot automatically clean up orphaned files in consumer projects
- Must maintain backward compatibility for core commands that remain

## Goals / Non-Goals

**Goals:**
- Remove 12 low-value command templates from the template source
- Clean up the template registry (`fullstack-project.yaml`)
- Simplify the help output to show only valuable, well-maintained commands
- Reduce maintenance burden for rarely-used commands

**Non-Goals:**
- Providing migration scripts for consumer projects
- Removing agents, skills, hooks, or other non-command structures
- Adding replacement functionality for removed commands
- Deprecation warnings (clean removal preferred)

## Decisions

### Decision 1: Direct deletion vs deprecation period

**Choice:** Direct deletion without deprecation

**Rationale:** These commands are not widely used and any users relying on them can copy the command files from git history if needed. A deprecation period adds complexity without significant benefit for low-usage features.

**Alternatives considered:**
- Deprecation warnings for 1-2 releases → Adds maintenance overhead for minimal benefit
- Move to `commands/deprecated/` subdirectory → Still generates files, doesn't solve the problem

### Decision 2: Keep judo-help.md.hbs vs auto-generate help

**Choice:** Keep manual help template, update it to remove deleted commands

**Rationale:** The help command contains curated descriptions and groupings that add value beyond auto-listing. Manual curation ensures quality.

**Alternatives considered:**
- Auto-generate help from command frontmatters → Loses curated descriptions and logical grouping

### Decision 3: Registry cleanup approach

**Choice:** Remove entries from `fullstack-project.yaml` in the same commit as file deletion

**Rationale:** Atomic change prevents orphaned registry entries or missing files. Single commit makes rollback easier.

## Risks / Trade-offs

**[Risk] Consumer projects have orphaned files after regeneration**
→ *Mitigation:* Document in release notes that users should manually delete old command files, or provide a list of files to remove.

**[Risk] Users may have built workflows around removed commands**
→ *Mitigation:* Low risk given usage metrics. Commands being removed have minimal unique functionality - they're mostly shortcuts that can be replicated manually or via remaining commands.

**[Trade-off] Removing judo-query-model when judo-model-cli exists**
→ *Accepted:* The model-cli skill provides richer, more interactive model querying. The standalone command was a simpler wrapper.
