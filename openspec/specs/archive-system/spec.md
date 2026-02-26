# Archive System

**Capability:** Knowledge preservation pipeline that merges change learnings into global research, appends changelog entries, and moves completed changes to archive.

**Status:** Shipped (v1.1 Phases 18-19)

**Implements:** ARCH-01..05, DRY-01..04

## Archive Flow

```
/judospec:archive <change-id>
    │
    ├── 1. Resolve change ID (arg > registry > prompt)
    ├── 2. Validate change directory exists (changes/ or archived-changes/)
    │
    ├── 2b. Check summary existence
    │       ├── Summary exists    → Full archive (all steps)
    │       └── Summary missing   → Quick archive (ask user)
    │          ├── "Yes, quick archive" → skip archiver, move only
    │          └── "No, run apply first" → stop
    │
    ├── 3. Read settings (auto_commit)
    ├── 4. Confirm with user (AskUserQuestion)
    │
    ├── 5. Update registry → phase: archived, status: archived
    │      (set BEFORE archiver runs -- change IS archived regardless)
    │
    ├── 6. Spawn judo-archiver (only if summary exists)
    │      ├── Merge change knowledge → global judospec/research/ files
    │      └── Append changelog entry → judospec/CHANGELOG.md
    │
    ├── 7. Move directory
    │      judospec/changes/<id>/ → judospec/archived-changes/<id>/
    │
    ├── 8. Git commit via judo-git-manager (if auto_commit)
    │
    └── 9. Display summary
```

## Two Archive Modes

### Full Archive
When `judospec/summaries/<id>.md` exists (change was applied):
1. Archiver merges knowledge into global research
2. Changelog entry appended
3. Directory moved
4. Git commit (if enabled)

### Quick Archive
When no summary exists (change never applied or was abandoned):
1. Directory moved only
2. Registry marked archived
3. No knowledge merge, no changelog
4. Git commit (if enabled)

## Archiver Agent

The `judo-archiver` is a utility-tier agent that:
1. **Reads** change summary from `judospec/summaries/<id>.md`
2. **Merges** relevant findings into global `judospec/research/*.md` files
3. **Appends** a structured entry to `judospec/CHANGELOG.md`

### CHANGELOG Format (Keep-a-Changelog)

```markdown
# Changelog

## [2026-02-24] customer-feature

### Model
- Added Customer entity with 5 attributes

### Backend
- Created CustomerService interceptor

### Frontend
- Added customer list page with search

Summary: [judospec/summaries/customer-feature.md](judospec/summaries/customer-feature.md)
```

## Summarizer Agent

The `judo-summarizer` runs at the end of `/judospec:apply` (Step 10) and produces `judospec/summaries/<id>.md`:
- Reads proposal.md, tasks.md, verification.md
- Generates structured summary (scope, domains, decisions, artifacts)
- Non-blocking: if summarizer fails, apply still succeeds

## Source Files

| File | Role |
|------|------|
| `.claude/commands/judospec/archive.md.hbs` | Archive orchestrator (252 lines) |
| `.claude/agents/judo-archiver.md.hbs` | Knowledge merge + changelog agent |
| `.claude/agents/judo-summarizer.md.hbs` | Change summary generation agent |
| `.claude/hooks/judospec/guards/archiver_guard.py.hbs` | Archiver write restrictions |
| `.claude/hooks/judospec/guards/summarizer_guard.py.hbs` | Summarizer write restrictions |
| `.claude/scripts/manage_changelog.py.hbs` | CHANGELOG.md manipulation |
| `.claude/scripts/generate_summary.py.hbs` | Summary generation helpers |

## Origin

- **Phase 18** (v1.1): Archive enhancement (judo-archiver, judo-summarizer, CHANGELOG format, archive rewrite as Task-dispatching orchestrator)
- **Phase 19** (v1.1): DRY refactoring (shared rule files, task-protocol.md extraction)
- **Phase 20** (v1.1): File lifecycle consolidation via template_manager.py
