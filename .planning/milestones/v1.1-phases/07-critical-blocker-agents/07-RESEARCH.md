# Phase 7: Critical Blocker Agents - Research

**Researched:** 2026-02-13
**Domain:** XML schema extensions for judo-verifier and judo-model-designer agents
**Confidence:** HIGH

## Summary

Phase 7 extends two agents -- judo-verifier and judo-model-designer -- with role-specific XML fields beyond the Phase 6 core (agent, status, artifacts, reason). The verifier needs `<gaps>` and `<verification_results>` so the apply orchestrator can determine pass/fail programmatically. The model-designer needs `<task_id>`, `<files_modified>`, and `<affected_models>` so the wave loop can track task completion and detect finalize readiness. The `<build>` field is explicitly REMOVED from model-designer scope (verifier owns build verification).

The work is entirely within the Handlebars template layer: modifying two `.hbs` agent files and their `--output-fields` declarations. No Python hook changes are needed -- `format-agent-decision.py` is already a generic validator that accepts any field list. The ROADMAP and REQUIREMENTS documents need minor updates to align with user decisions (removing `<build>` from model-designer success criteria, adjusting XML-02).

**Primary recommendation:** Two plans -- one per agent. Each plan updates the agent's `## Output Schema` section with role-specific fields, updates the `--output-fields` argument in the SubagentStop frontmatter, and updates ROADMAP/REQUIREMENTS where they conflict with decisions.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Verifier XML shape:**
- `<verification_results>` grouped by category (must_haves, artifacts, key_links) -- mirrors the plan's must_haves structure, not a flat list
- `<gaps>` contains detailed per-gap elements: `<gap><description>...</description><severity>critical|minor</severity><fix_hint>...</fix_hint></gap>`
- No explicit `<verdict>` field -- orchestrator derives pass/fail from gap count (zero gaps = pass, any gaps = fail)
- Verifier continues producing verification.md as human-readable report; XML in `<agent_result>` is the machine-readable summary (both outputs, not either/or)
- Verifier owns build verification for ALL changes (model and non-model) -- build results are a check category under `<verification_results>`, not a separate top-level field

**Model-designer XML shape:**
- `<build>` field REMOVED from model-designer -- verifier handles build verification instead
- `<task_id>` is numeric, matching task numbering from tasks.md (e.g., `<task_id>3</task_id>`)
- `<files_modified>` lists full model paths the CLI operated on (e.g., `<file>model/Customer.model</file>`), even though the agent uses CLI not file editing
- `<affected_models>` includes change type per model: `<model><name>Customer</name><change>modified|created</change></model>`
- Finalize build errors go to a build.log artifact file, not inline in XML -- fixer agent reads the log file for details
- Model-designer success/failure for finalize is captured in `<status>` (complete/error), build.log is in `<artifacts>`

**Field value conventions:**
- Status values are a **fixed enum across ALL agents**: `complete`, `error`, `blocked` -- no agent-specific statuses
- File paths in XML fields are **relative to project root** (e.g., `model/Customer.model`, `judospec/changes/<id>/verification.md`)
- Gap severity is a fixed set: `critical` | `minor` -- the backpropagator uses severity to prioritize fix tasks
- **Strict naming conventions**: collections are plural (`<gaps>`, `<files_modified>`), multi-word names are snake_case (`<affected_models>`, `<task_id>`), single values are singular (`<status>`, `<severity>`)

**Architecture clarification:**
- The orchestrator is purely a coordinator -- it NEVER fixes or modifies anything itself, only delegates to subagents
- judo-model-designer uses CLI exclusively (never reads/edits .model files directly)
- judo-deployment is for manual build/deploy/troubleshoot operations, NOT used in the automated apply pipeline
- The apply pipeline's finalize sequence (Step 7) spawns judo-model-designer for: validate ESM -> transform -> validate derived -> save -> build

### Claude's Discretion

- Internal structure of `<verification_results>` category groupings (exact sub-element names)
- How fix_hint in gaps is worded (just needs to be actionable for the backpropagator)
- Whether model-designer includes CLI command log in reason or as separate field

### Deferred Ideas (OUT OF SCOPE)

None -- discussion stayed within phase scope
</user_constraints>

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Handlebars templates (.hbs) | N/A | Agent definition files that generate Claude Code agent configs | Project's template layer; all agent definitions are .hbs files |
| Python 3 | 3.x | Hook scripts (format-agent-decision.py) | Existing hook language; no changes needed to hooks in this phase |
| YAML frontmatter | N/A | Agent metadata (tools, hooks, model, permissions) | Claude Code agent format standard |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| xml.etree.ElementTree | stdlib | XML validation in format-agent-decision.py | Already used; no changes needed |
| fullstack-project.yaml | N/A | Template registration | No new templates in this phase |

### Alternatives Considered

None -- this phase modifies existing files within the established stack. No new libraries or tools needed.

## Architecture Patterns

### Established Pattern: Agent XML Self-Description (Phase 6)

Each agent has three coordinated components:

1. **`--output-fields` in SubagentStop frontmatter** -- declares which XML elements the validator should check
2. **`## Output Schema` section in agent body** -- documents the XML contract with examples and field table
3. **`format-agent-decision.py`** -- generic validator that checks element presence (fail-open)

**Current state for both agents:**
```yaml
SubagentStop:
  - hooks:
      - type: command
        command: python3 "..." --output-fields "agent,status,artifacts,reason"
```

**Target state after Phase 7:**
```yaml
# judo-verifier
SubagentStop:
  - hooks:
      - type: command
        command: python3 "..." --output-fields "agent,status,artifacts,reason,gaps,verification_results"

# judo-model-designer
SubagentStop:
  - hooks:
      - type: command
        command: python3 "..." --output-fields "agent,status,artifacts,reason,task_id,files_modified,affected_models"
```

### Pattern: XML Element Structure (Decided)

The user locked specific XML shapes. These use **child elements** (not attributes), following the snake_case and singular/plural conventions:

**Verifier XML:**
```xml
<agent_result>
  <agent>judo-verifier</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/feature-id/verification.md</artifact>
  </artifacts>
  <reason>Verification complete: 3/5 criteria passed, 2 gaps found</reason>
  <verification_results>
    <must_haves>
      <check><criterion>Entity X exists</criterion><result>pass</result></check>
      <check><criterion>Relation Y exists</criterion><result>fail</result></check>
    </must_haves>
    <artifacts_check>
      <check><criterion>verification.md written</criterion><result>pass</result></check>
    </artifacts_check>
    <build>
      <check><criterion>mvn test passes</criterion><result>pass</result></check>
    </build>
  </verification_results>
  <gaps>
    <gap>
      <description>Entity X not found in ESM model</description>
      <severity>critical</severity>
      <fix_hint>Create Customer entity in ESM with required attributes</fix_hint>
    </gap>
  </gaps>
</agent_result>
```

**Model-designer XML:**
```xml
<agent_result>
  <agent>judo-model-designer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/feature-id/logs/build.log</artifact>
  </artifacts>
  <reason>Created Customer entity with 5 attributes, transformed and built successfully</reason>
  <task_id>3</task_id>
  <files_modified>
    <file>model/Customer.model</file>
    <file>model/Order.model</file>
  </files_modified>
  <affected_models>
    <model><name>Customer</name><change>created</change></model>
    <model><name>Order</name><change>modified</change></model>
  </affected_models>
</agent_result>
```

### Pattern: Validator Behavior

`format-agent-decision.py` validates field presence only as **direct children of `<agent_result>`**. It does NOT validate:
- Internal structure of child elements (e.g., `<gap>` children within `<gaps>`)
- Enum values (e.g., severity = critical|minor)
- Required vs optional based on status

This means the `--output-fields` list should include top-level elements only: `gaps`, `verification_results`, `task_id`, `files_modified`, `affected_models`. The validator will warn if any of these are missing but will NOT block the agent.

**Important nuance:** Some fields are conditionally present. For example:
- `<gaps>` is absent when verification passes (zero gaps = pass)
- `<task_id>` is always present for model-designer (it's only invoked via Task)

The validator will produce a warning when `<gaps>` is absent on a passing verification. This is acceptable behavior -- the warning is informational, and the orchestrator determines meaning from absence vs. presence.

### Anti-Patterns to Avoid

- **Using XML attributes instead of child elements:** The user explicitly chose `<gap><description>...</description><severity>...</severity></gap>` over `<gap criterion="..." severity="...">text</gap>` (contradicting the design.md proposal). Use child elements throughout.
- **Adding `<verdict>` or `<pass_fail>` field:** The user explicitly decided against an explicit verdict. Orchestrator derives pass/fail from gap count.
- **Adding `<build>` to model-designer:** User decision -- verifier owns all build verification. Model-designer captures build failures via `<status>error</status>` + build.log in `<artifacts>`.
- **Using agent-specific status values:** Status is a fixed enum across ALL agents: `complete`, `error`, `blocked`. No `pass`, `fail`, `success`, `failure`.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| XML validation | Custom per-agent validators | `format-agent-decision.py` with extended `--output-fields` | Already generic; just update the field list |
| XML generation | Hook-based XML generation | Agent self-generates XML per `## Output Schema` | Phase 6 established agents-as-source pattern |
| Schema documentation | External schema files | `## Output Schema` section in agent body | Self-describing agents are the Phase 6 pattern |

## Common Pitfalls

### Pitfall 1: Design.md XML Shape vs User Decisions Mismatch

**What goes wrong:** The design.md documents in `openspec/changes/xml-schema-additions/` use XML attributes (e.g., `<gap criterion="..." severity="...">`), but the user decided on child elements (e.g., `<gap><description>...</description><severity>...</severity></gap>`).
**Why it happens:** Design.md was written before the discussion phase refined the XML shape.
**How to avoid:** Follow CONTEXT.md decisions verbatim, not design.md. Design.md is reference material for context, not the source of truth for this phase.
**Warning signs:** Code examples using `@attribute` notation instead of `<child_element>` notation.

### Pitfall 2: ROADMAP/REQUIREMENTS Stale References to `<build>`

**What goes wrong:** ROADMAP success criteria #2 and REQUIREMENTS XML-02 both mention `<build>` for model-designer. The user decided to REMOVE `<build>` from model-designer (verifier owns build verification).
**Why it happens:** These documents were written before the discussion phase.
**How to avoid:** Update ROADMAP Phase 7 success criteria and REQUIREMENTS XML-02 to remove `<build>` references for model-designer.
**Warning signs:** Plan references `<build>` in model-designer scope.

### Pitfall 3: Conditional Fields Producing False Validator Warnings

**What goes wrong:** `format-agent-decision.py` warns about missing `<gaps>` even when verification passes (gaps correctly absent).
**Why it happens:** Validator checks for all listed fields regardless of context.
**How to avoid:** Accept this as expected behavior. Document it in the `## Output Schema` section: "When all criteria pass, omit `<gaps>` element entirely (absence = pass)." The warning is informational and non-blocking.
**Warning signs:** Trying to make the validator conditional (adds complexity to the generic hook).

### Pitfall 4: Forgetting to Update Both Components (Frontmatter + Body)

**What goes wrong:** Updating the `## Output Schema` section but forgetting to update `--output-fields` in frontmatter, or vice versa.
**Why it happens:** Two locations in the same file need coordinated changes.
**How to avoid:** Each task should explicitly list both changes. Verification should grep for both the frontmatter fields and the body section.
**Warning signs:** `--output-fields` lists fields not documented in `## Output Schema`, or vice versa.

### Pitfall 5: Status Value Confusion Between Orchestrator and Agent

**What goes wrong:** The apply.md.hbs Step 7 currently says `status: pass/fail`, but agents use `complete/error/blocked`. The orchestrator will try to match the wrong values.
**Why it happens:** apply.md.hbs was written before XML schema standardization.
**How to avoid:** Phase 7 updates the agent schemas. Phase 9 (ORCH-01) updates apply.md.hbs to consume them correctly. For now, just ensure the agent schema uses the standard enum. The orchestrator update is Phase 9's responsibility, but document the discrepancy.
**Warning signs:** Trying to update apply.md.hbs in Phase 7 (out of scope -- that's Phase 9).

### Pitfall 6: Verification Results Category Naming

**What goes wrong:** Using inconsistent or unclear names for `<verification_results>` categories.
**Why it happens:** The user decided on grouped-by-category structure mirroring the plan's must_haves but left exact sub-element names to Claude's discretion.
**How to avoid:** Use clear, consistent category names that map to verification domains: `<must_haves>`, `<artifacts>`, `<build>`. Each contains `<check>` elements with `<criterion>` and `<result>` children.
**Warning signs:** Flat list structure, or category names that don't map to verification domains.

## Code Examples

### Verifier: Complete `## Output Schema` Section

```markdown
## Output Schema

When you complete your task, output an `<agent_result>` XML block:

\```xml
<agent_result>
  <agent>judo-verifier</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/verification.md</artifact>
  </artifacts>
  <reason>Verification complete: X/Y criteria passed, Z gaps found</reason>
  <verification_results>
    <must_haves>
      <check><criterion>Entity X exists with attrs</criterion><result>pass</result></check>
      <check><criterion>Relation Y configured</criterion><result>fail</result></check>
    </must_haves>
    <artifacts_check>
      <check><criterion>verification.md written</criterion><result>pass</result></check>
    </artifacts_check>
    <build>
      <check><criterion>mvn test passes</criterion><result>pass</result></check>
    </build>
  </verification_results>
  <gaps>
    <gap>
      <description>Relation Y not configured correctly</description>
      <severity>critical</severity>
      <fix_hint>Add bidirectional relation between Entity X and Entity Y</fix_hint>
    </gap>
  </gaps>
</agent_result>
\```

When all criteria pass (no gaps):

\```xml
<agent_result>
  <agent>judo-verifier</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/verification.md</artifact>
  </artifacts>
  <reason>Verification complete: 5/5 criteria passed, 0 gaps</reason>
  <verification_results>
    <must_haves>
      <check><criterion>Entity X exists</criterion><result>pass</result></check>
    </must_haves>
  </verification_results>
</agent_result>
\```

If you encounter an error:

\```xml
<agent_result>
  <agent>judo-verifier</agent>
  <status>error</status>
  <artifacts/>
  <reason>What went wrong</reason>
</agent_result>
\```

### Fields

| Field | Description |
|-------|-------------|
| `agent` | Your agent name: `judo-verifier` |
| `status` | `complete` (verification ran), `blocked` (guard prevented work), `error` (failure) |
| `artifacts` | Files you produced (paths relative to project root) |
| `reason` | Human-readable summary including pass/fail counts |
| `verification_results` | Grouped check results by category: `must_haves`, `artifacts_check`, `build` |
| `gaps` | Detailed gap elements when criteria fail. **Omit entirely when all criteria pass** (absence = pass) |

### Gap Fields

| Field | Description |
|-------|-------------|
| `description` | What failed and evidence (expected vs actual) |
| `severity` | `critical` (blocks acceptance) or `minor` (non-blocking issue) |
| `fix_hint` | Actionable suggestion for the backpropagator to create fix tasks |

### Verification Result Categories

| Category | What It Checks |
|----------|----------------|
| `must_haves` | Acceptance criteria from proposal.md |
| `artifacts_check` | Required output files exist and are well-formed |
| `build` | Build and test execution results |
```

### Model-Designer: Complete `## Output Schema` Section

```markdown
## Output Schema

When you complete your task, output an `<agent_result>` XML block:

\```xml
<agent_result>
  <agent>judo-model-designer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/logs/build.log</artifact>
  </artifacts>
  <reason>Created Customer entity with 5 attributes, saved and built successfully</reason>
  <task_id>3</task_id>
  <files_modified>
    <file>model/Customer.model</file>
  </files_modified>
  <affected_models>
    <model><name>Customer</name><change>created</change></model>
  </affected_models>
</agent_result>
\```

For tasks with no model file changes (query-only):

\```xml
<agent_result>
  <agent>judo-model-designer</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Queried entity structure, found 3 entities matching criteria</reason>
  <task_id>2</task_id>
</agent_result>
\```

If you encounter an error (e.g., build failure during finalize):

\```xml
<agent_result>
  <agent>judo-model-designer</agent>
  <status>error</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/logs/build.log</artifact>
  </artifacts>
  <reason>Build failed after model transformation. See build.log for details.</reason>
  <task_id>T-FINALIZE</task_id>
  <files_modified>
    <file>model/Customer.model</file>
  </files_modified>
  <affected_models>
    <model><name>Customer</name><change>modified</change></model>
  </affected_models>
</agent_result>
\```

### Fields

| Field | Description |
|-------|-------------|
| `agent` | Your agent name: `judo-model-designer` |
| `status` | `complete` (success), `blocked` (guard prevented work), `error` (failure) |
| `artifacts` | Files you produced (paths relative to project root), including build.log if applicable |
| `reason` | Human-readable explanation of outcome |
| `task_id` | Numeric task ID from your task prompt (e.g., `3`) or `T-FINALIZE` for finalize tasks |
| `files_modified` | Model file paths modified by CLI operations (relative to project root). Omit for query-only tasks. |
| `affected_models` | Models touched with change type. Omit for query-only tasks. |

### Affected Model Fields

| Field | Description |
|-------|-------------|
| `name` | Model name (e.g., `Customer`, `Order`) |
| `change` | `created` (new model) or `modified` (existing model changed) |
```

### SubagentStop Frontmatter Updates

**judo-verifier:**
```yaml
SubagentStop:
  - hooks:
      - type: command
        command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason,gaps,verification_results"
```

**judo-model-designer:**
```yaml
SubagentStop:
  - hooks:
      - type: command
        command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason,task_id,files_modified,affected_models"
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| Centralized XML generator in hook | Agent self-generates XML, hook validates | Phase 6 (2026-02-13) | Agents own their output; hook is generic |
| Agent-type lookup in hook | `--output-fields` CLI argument | Phase 6 (2026-02-13) | Decentralized schema per agent |
| Core fields only (agent, status, artifacts, reason) | Role-specific extension fields | Phase 7 (this phase) | Orchestrator can parse structured data |
| `status: pass/fail` in orchestrator | `status: complete` + gap presence/absence | Phase 7 (this phase) | Standard enum, semantic derived from data |

**Note:** apply.md.hbs currently references `status: pass/fail` for the verifier (Step 7, lines 501-504, 512-517). This will be updated in Phase 9 (ORCH-01) when the orchestrator becomes schema-aware. Phase 7 only ensures the agents produce the correct XML.

## Scope Boundary Analysis

### What Phase 7 DOES

1. Updates `judo-verifier.md.hbs`: new `## Output Schema` section with `<gaps>` and `<verification_results>`, updated `--output-fields`
2. Updates `judo-model-designer.md.hbs`: new `## Output Schema` section with `<task_id>`, `<files_modified>`, `<affected_models>`, updated `--output-fields`
3. Updates ROADMAP Phase 7 success criteria to remove `<build>` from model-designer
4. Updates REQUIREMENTS XML-02 to remove `<build>` from model-designer

### What Phase 7 Does NOT Do

- **Does NOT update apply.md.hbs** -- orchestrator awareness is Phase 9 (ORCH-01, ORCH-02)
- **Does NOT update format-agent-decision.py** -- the hook is already generic and works with any field list
- **Does NOT modify other agents** -- that is Phase 8
- **Does NOT add new templates to fullstack-project.yaml** -- no new files created
- **Does NOT update xml-rule.md** -- already scoped to commands-only in Phase 6

## Files to Modify

| File | Change | Purpose |
|------|--------|---------|
| `.claude/agents/judo-verifier.md.hbs` | Extend `## Output Schema` + update `--output-fields` | XML-01: gaps + verification_results |
| `.claude/agents/judo-model-designer.md.hbs` | Extend `## Output Schema` + update `--output-fields` | XML-02: task_id + files_modified + affected_models |
| `.planning/ROADMAP.md` | Update Phase 7 success criteria #2 | Remove `<build>` from model-designer |
| `.planning/REQUIREMENTS.md` | Update XML-02 text | Remove `<build>` from model-designer |

Full paths (all under `judo-esm-fullstack-project-template-root/src/main/resources/` for agent files):
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs`
- `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-model-designer.md.hbs`
- `.planning/ROADMAP.md`
- `.planning/REQUIREMENTS.md`

## Open Questions

1. **Verification results category naming**
   - What we know: Categories should mirror the plan's must_haves structure (must_haves, artifacts, key_links from plan format)
   - What's unclear: The exact mapping between plan must_haves sub-sections and verification categories. Plans use `truths`, `artifacts`, and `key_links` as sub-sections.
   - Recommendation: Use `must_haves` (maps to plan truths), `artifacts_check` (maps to plan artifacts), and `build` (a verification-specific category not in plans, covers build/test results). This is Claude's discretion per CONTEXT.md.

2. **Model-designer CLI command log**
   - What we know: The user left it to Claude's discretion whether CLI command log goes in reason or a separate field.
   - What's unclear: Whether a separate field would be useful.
   - Recommendation: Include CLI summary in `<reason>` field (e.g., "Created Customer entity via judo_cli create, saved model"). No separate field -- keeps the schema simple and consistent with core fields.

3. **Validator warnings on conditionally-absent fields**
   - What we know: `format-agent-decision.py` will warn when `<gaps>` is absent (passing verification) or `<files_modified>` is absent (query-only model task).
   - What's unclear: Whether this noise is acceptable.
   - Recommendation: Accept the warnings. They are informational (exit 0), and making the validator conditional would violate the generic pattern. Document expected absence in `## Output Schema`.

## Sources

### Primary (HIGH confidence)
- `judo-verifier.md.hbs` -- current agent definition with Phase 6 core fields
- `judo-model-designer.md.hbs` -- current agent definition with Phase 6 core fields
- `format-agent-decision.py.hbs` -- generic validator, confirms field-presence-only validation
- `apply.md.hbs` -- orchestrator consumption points (Steps 5-10)
- `xml-rule.md.hbs` -- XML protocol reference (commands-only scope)
- `07-CONTEXT.md` -- user decisions from discussion phase

### Secondary (MEDIUM confidence)
- `openspec/changes/xml-schema-additions/judo-verifier-design.md` -- design analysis (pre-decision, some elements superseded)
- `openspec/changes/xml-schema-additions/judo-model-designer-design.md` -- design analysis (pre-decision, `<build>` field removed)
- `openspec/changes/xml-schema-additions/design.md` -- overall schema catalog (pre-decision, attribute-based XML superseded by element-based)
- Phase 6 plans and summaries -- established patterns for `--output-fields` and `## Output Schema`

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- established Handlebars template pattern, no new tools
- Architecture: HIGH -- extending Phase 6 pattern with locked user decisions
- Pitfalls: HIGH -- identified from direct code inspection and user decision analysis
- Code examples: HIGH -- derived from locked decisions in CONTEXT.md + current agent code

**Research date:** 2026-02-13
**Valid until:** 2026-03-13 (stable internal project, no external dependency drift)
