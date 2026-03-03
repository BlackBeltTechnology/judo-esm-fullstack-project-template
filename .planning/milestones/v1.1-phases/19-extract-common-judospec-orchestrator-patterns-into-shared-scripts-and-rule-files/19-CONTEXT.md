# Phase 19: Extract common judospec orchestrator patterns into shared scripts and rule files - Context

**Gathered:** 2026-02-23
**Status:** Ready for planning

<domain>
## Phase Boundary

Extract 4 duplicated patterns from 7 judospec orchestrator commands into shared rule files in `.claude/rules/`. Update all affected commands to @-reference the new rules. Extend `xml-rule.md` with agent dispatch protocol. Update docwriter skill to teach new command authors to use shared rules. Measure before/after line counts per command.

</domain>

<decisions>
## Implementation Decisions

### Extraction scope
- **Extract these 4 patterns:**
  1. Task management protocol (6/7 commands, 40-60 lines each) — TaskCreate/TaskUpdate/TaskList workflow tracking boilerplate
  2. Argument parsing + change ID resolution (5/7 commands, 30-40 lines each) — parse args, query registry for active change, validate change directory
  3. Agent dispatch + XML result parsing (4/7 commands, 20-50 lines each) — goes into existing `xml-rule.md` as new section
  4. File validation checks (4/7 commands, 5-10 lines each) — prerequisite file existence checks (research.md, tasks.md, summary.md, etc.)
- **Keep inline (no extraction):**
  - Hook declarations in frontmatter — explicit per-command, stay as-is
  - Registry phase transitions — 3 short lines, readable inline
  - Registry query commands — self-documenting script calls
- **Skip entirely (no extraction):**
  - AskUserQuestion patterns
  - Wave-loop state management (apply-specific)
  - Bash script reference patterns

### Organization model
- All shared patterns live as **rule files in `.claude/rules/`** — commands @-reference them
- **3 separate rule files** (separation based on injection need):
  - `task-protocol.md` — task management protocol (needed by help without arg parsing)
  - `arg-resolution.md` — argument parsing + change ID resolution (needed by resume without file validation)
  - `file-validation.md` — prerequisite file checks (always used WITH arg-resolution but not vice versa)
- Agent dispatch pattern: **new section in existing `xml-rule.md`** — no file split, stays unified

### Hook frontmatter
- Keep inline in each command — explicit per-command visibility preferred over shared partial
- No Handlebars partial extraction for hook YAML blocks

### Command simplification
- **@ reference only** — commands include `@.claude/rules/<rule>.md`, no summary text
- **Rule file style: prescriptive** — step-by-step instructions with bash examples, same detail level as current inline blocks
- **Apply command: just swap shared rules** — replace duplicated blocks with @ references, leave wave-loop and unique complexity untouched
- **Delegation level:** Claude's discretion — Claude picks the right balance of step-heading prose vs full delegation per pattern
- **Docwriter update: in scope** — update docwriter templates so future commands reference shared rules automatically
- **No lint guard** — convention-based, no automated check for drift
- **Track line counts** — before/after per command to verify meaningful reduction

### Claude's Discretion
- How much step-level prose to keep in commands vs delegate fully to rule files (balance readability vs DRY)
- Internal organization within each rule file (sections, examples, etc.)
- Whether any additional patterns emerge during implementation that should be extracted

</decisions>

<specifics>
## Specific Ideas

- "Separate based on injection — if one part is not needed for an agent then separate, if both always go together then one file"
- Agent dispatch protocol goes into existing `xml-rule.md` as a new section — reuse the existing rule rather than creating a new file
- Prescriptive rule style — same detail level as current inline blocks, LLM follows the recipe

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope

</deferred>

---

*Phase: 19-extract-common-judospec-orchestrator-patterns-into-shared-scripts-and-rule-files*
*Context gathered: 2026-02-23*
