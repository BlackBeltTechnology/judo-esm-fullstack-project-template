---
phase: quick-5
plan: 01
type: execute
wave: 1
depends_on: []
files_modified:
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
  - judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
autonomous: true
must_haves:
  truths:
    - "All inline Bash code blocks in command/agent markdown bodies use relative paths instead of $CLAUDE_PROJECT_DIR"
    - "All frontmatter command: lines remain unchanged with $CLAUDE_PROJECT_DIR intact"
    - "Python sys.path.insert lines in inline code blocks use relative paths"
    - "Bash test -f commands in inline code blocks use relative paths"
  artifacts:
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs"
      provides: "Resume command with 6 inline path fixes"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs"
      provides: "Research command with 2 inline path fixes"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs"
      provides: "Proposal command with 1 inline path fix"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs"
      provides: "Archive command with 1 inline path fix"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs"
      provides: "Apply command with 2 inline path fixes"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs"
      provides: "Config command with 2 inline path fixes"
    - path: "judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs"
      provides: "AGENTS.md with 1 inline path fix"
  key_links: []
---

<objective>
Replace all inline $CLAUDE_PROJECT_DIR references in markdown body code blocks with relative paths across 7 template files (~15 inline references total).

Purpose: $CLAUDE_PROJECT_DIR is only set during hook execution (PreToolUse, PostToolUse, Stop) but is NOT available in the Bash tool environment. Inline code blocks in command/agent bodies execute via the Bash tool, so $CLAUDE_PROJECT_DIR resolves to empty string, causing paths to resolve to filesystem root (e.g., "/.claude/scripts/...").

Output: 7 modified .hbs template files with relative paths in body code blocks; frontmatter command: lines left untouched.
</objective>

<execution_context>
@./.claude/get-shit-done/workflows/execute-plan.md
@./.claude/get-shit-done/templates/summary.md
</execution_context>

<context>
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
@judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
</context>

<tasks>

<task type="auto">
  <name>Task 1: Replace inline $CLAUDE_PROJECT_DIR with relative paths in all 7 files</name>
  <files>
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/resume.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/research.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/archive.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/config.md.hbs
    judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
  </files>
  <action>
CRITICAL RULE: Do NOT change any line inside YAML frontmatter (between the opening --- and closing --- delimiters). Only change lines in the markdown body (after the closing ---).

Also do NOT change lines that use os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd()) pattern -- those Python expressions already have a correct fallback.

For each file, make ONLY these exact substitutions in the markdown body:

**File 1: resume.md.hbs** (6 changes)

- Line 122: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/judospec_registry.py" status` to `python3 .claude/scripts/judospec_registry.py status`

- Line 180: Change `sys.path.insert(0, '\$CLAUDE_PROJECT_DIR/.claude/scripts')` to `sys.path.insert(0, '.claude/scripts')`

- Line 223: Change `python3 "\$CLAUDE_PROJECT_DIR/.claude/scripts/get_tasks.py" --change "<change_id>"` to `python3 .claude/scripts/get_tasks.py --change "<change_id>"`

- Line 387: Change `test -f "$CLAUDE_PROJECT_DIR/<visual_changelog_path>"` to `test -f "<visual_changelog_path>"`

- Line 390: Change `test -f "$CLAUDE_PROJECT_DIR/<phase_summary_path>"` to `test -f "<phase_summary_path>"`

- Line 492: Change `sys.path.insert(0, '\$CLAUDE_PROJECT_DIR/.claude/scripts')` to `sys.path.insert(0, '.claude/scripts')`

**File 2: research.md.hbs** (2 changes, skip frontmatter lines 15/19/21)

- Line 162: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/update_state.py"` to `python3 .claude/scripts/update_state.py`

- Line 181: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/add-spec.py" \` to `python3 .claude/scripts/add-spec.py \`

**File 3: proposal.md.hbs** (1 change, skip frontmatter lines 15/19/21)

- Line 145: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/update_state.py"` to `python3 .claude/scripts/update_state.py`

**File 4: archive.md.hbs** (1 change, skip frontmatter lines 13/15)

- Line 39: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/update_state.py"` to `python3 .claude/scripts/update_state.py`

**File 5: apply.md.hbs** (2 changes, skip frontmatter lines 15/19/21; also skip lines 206/765 which use os.environ.get fallback)

- Line 193: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/update_state.py"` to `python3 .claude/scripts/update_state.py`

- Line 228: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/parse_tasks.py" --change <change-id>` to `python3 .claude/scripts/parse_tasks.py --change <change-id>`

**File 6: config.md.hbs** (2 changes; skip line 60 which uses os.environ.get fallback)

- Line 45: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/resolve_tier.py" show` to `python3 .claude/scripts/resolve_tier.py show`

- Line 78: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/resolve_tier.py" sync` to `python3 .claude/scripts/resolve_tier.py sync`

**File 7: AGENTS.md.hbs** (1 change; skip lines 90/186 which use os.environ.get fallback)

- Line 55: Change `python3 "$CLAUDE_PROJECT_DIR/.claude/scripts/judospec_registry.py" status` to `python3 .claude/scripts/judospec_registry.py status`
  </action>
  <verify>
After all edits, run the following verification:

1. Confirm NO frontmatter command: lines were changed:
   ```bash
   # All frontmatter command: lines should still contain $CLAUDE_PROJECT_DIR
   grep -n 'command:.*CLAUDE_PROJECT_DIR' judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/*.md.hbs
   ```
   Expected: All original frontmatter command: lines still present (lines 17 in resume, 15/19/21 in research, 15/19/21 in proposal, 13/15 in archive, 15/19/21 in apply).

2. Confirm NO inline body references to $CLAUDE_PROJECT_DIR remain (except os.environ.get patterns):
   ```bash
   # Search for remaining $CLAUDE_PROJECT_DIR in body text (non-frontmatter, non-os.environ.get)
   grep -n 'CLAUDE_PROJECT_DIR' judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/*.md.hbs judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs | grep -v 'command:' | grep -v 'os.environ.get'
   ```
   Expected: No output (all inline references replaced).

3. Confirm relative paths are present:
   ```bash
   grep -n 'python3 .claude/scripts/' judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/*.md.hbs judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs
   ```
   Expected: 11 matches across the 7 files (the bash-invoked python3 calls).
  </verify>
  <done>
All 15 inline $CLAUDE_PROJECT_DIR references in markdown body code blocks are replaced with relative paths. All frontmatter command: lines remain unchanged. All os.environ.get('CLAUDE_PROJECT_DIR', os.getcwd()) patterns remain unchanged (they already have correct fallback).
  </done>
</task>

</tasks>

<verification>
- grep for $CLAUDE_PROJECT_DIR in body text (excluding frontmatter command: lines and os.environ.get patterns) returns zero results across all 7 files
- grep for frontmatter command: lines confirms they all still reference $CLAUDE_PROJECT_DIR (unchanged)
- All 7 files are syntactically valid (no broken YAML frontmatter, no broken code blocks)
</verification>

<success_criteria>
- 15 inline $CLAUDE_PROJECT_DIR references replaced with relative paths
- 0 frontmatter command: lines modified
- 0 os.environ.get fallback patterns modified
- All files pass the verification grep checks
</success_criteria>

<output>
After completion, create `.planning/quick/5-replace-all-inline-bash-claude-project-d/5-SUMMARY.md`
</output>
