# Phase 20: File Lifecycle Manager - Context

**Gathered:** 2026-02-23
**Status:** Ready for planning

<domain>
## Phase Boundary

Consolidate all file validation, scaffolding, and creation across judospec commands and agents into a single `template_manager.py` script with external `.hbs` templates. Every file creation in the pipeline — research docs, proposals, specs, build logs, pipe files — goes through this script. Remove the wrongly-added `validate_prerequisites.py.hbs` and the deleted `file-validation.md.hbs` rule file. Create a new `templating-rule.md` shared rule that documents the marker protocol for LLM interaction with templates.

</domain>

<decisions>
## Implementation Decisions

### Script consolidation
- Single unified script: `template_manager.py` (replaces `add_spec.py`, `scaffold_mini_apply.py`, and the wrongly-added `validate_prerequisites.py`)
- `judospec_registry.py` stays separate — template_manager imports from it when scaffolding needs registration
- ALL file creation across the entire pipeline must go through template_manager — commands, agents, pipe files, build logs, everything

### CLI interface
- Subcommand-style invocation: `template_manager --command research --domains model,backend --create`
- `--create` flag: if set, creates missing files from templates; if not set, validates and returns JSON status
- `--timestamp` flag: explicitly requested by caller for files that need timestamps (build logs, pipe outputs)
- `--domains` flag: selective file creation (e.g., only scaffold model.md if model research is needed)
- JSON output (like current validate_prerequisites): structured status with missing files, producer commands, exit codes
- Gate behavior preserved: validation without `--create` returns structured JSON so commands can route user to prerequisites

### Template storage
- External templates at `.claude/templates/*.md.hbs` — registered in `fullstack-project.yaml` for HBS generation
- Script copies exactly the generated templates — modifying an HBS template regenerates without interfering with the running pipeline (detached)
- Templates contain inline custom markers telling LLMs what to fill in each segment (format: Claude's discretion during planning)
- Templates are grepable: other commands/agents can grep into specific sections without reading entire files

### Shared rule: templating-rule.md
- New shared rule at `rules/templating-rule.md` (like xml-rule.md)
- Documents the marker protocol: how LLMs read markers, what to write, what style to follow
- Does NOT list individual templates — all templates use the same protocol
- All commands that write into template-generated files reference this rule via `@.claude/rules/templating-rule.md`

### Command integration
- Commands inline the exact `template_manager` call with optional parts marked (like the research example: `template_manager --command research --domains model,backend --create`)
- Commands can't read/write files — they only pass `@` args, run scripts, delegate subagents, or ask user questions
- Each command knows its own invocation; no template discovery needed

### Cleanup (prerequisite)
- Remove `validate_prerequisites.py.hbs` (wrongly added, untracked)
- Remove `file-validation.md.hbs` (already deleted in git status, confirm removal)
- Remove corresponding `fullstack-project.yaml` registration for validate_prerequisites.py
- Remove references in commands that call validate_prerequisites.py (proposal, apply, archive, research)

### Claude's Discretion
- Custom marker syntax design (format for fill-in markers in templates)
- Internal subcommand structure of template_manager.py
- Template manifest format (how script discovers which templates belong to which command)
- How to handle append/replace modes (currently in add_spec.py — needs equivalent in template_manager)

</decisions>

<specifics>
## Specific Ideas

- Research command is the prime example: `template_manager --command research --domains model,backend --create` — creates model.md and backend.md research scaffolds in the right directory
- Build logs and pipe files should also go through this script with `--timestamp` for automatic timestamping
- The templating rule should work like xml-rule.md — a convention that all commands reference, not a command-specific instruction
- "The script name should be something the LLM can interpret as 'I MUST USE THIS to validate and create files'" — hence template_manager (or similar clear name)

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 20-file-lifecycle-manager*
*Context gathered: 2026-02-23*
