# Phase 8: Pipeline Agent Schemas - Research

**Researched:** 2026-02-13
**Domain:** XML schema extensions for 9 remaining pipeline agents
**Confidence:** HIGH

## Summary

Phase 8 extends 9 agents with role-specific XML fields beyond the Phase 6 core (agent, status, artifacts, reason). Every modification follows the exact pattern established in Phase 7: update the agent's `## Output Schema` section with role-specific fields, update the `--output-fields` argument in the SubagentStop frontmatter, and add three XML examples (primary, alternate, error). No Python hook changes are needed -- `format-agent-decision.py` is already a generic validator that accepts any field list via `--output-fields`.

The work is purely within the Handlebars template layer: modifying 9 `.hbs` agent files. CONTEXT.md decisions override many openspec design file recommendations -- notably, the designs proposed extensive fields (build status, services, stack traces, model coverage, etc.) that are explicitly deferred to v2 requirements (EXT-01 through EXT-04 in REQUIREMENTS.md). The user chose deliberately minimal schemas focused on what the LLM orchestrator actually needs.

The ROADMAP success criteria and REQUIREMENTS.md (XML-03) need updating to align with CONTEXT.md decisions: backend-developer gets just `task_id` + `files_modified` (no `<build>`), frontend-developer adds `<components_affected>`, test agents add `<services_tested>` / `<components_tested>`, backpropagator adds `<verdict>`, `<task_count>`, `<new_tasks>` with structured task elements including `<severity>`, `<agent>`, and `<source>`.

**Primary recommendation:** Group the 9 agents into 3-4 plans by functional cluster. Each plan updates agent `.hbs` files (Output Schema + --output-fields), following the Phase 7 single-task-per-agent pattern.

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

**Phase 7 conventions inherited:**
- Status values: fixed enum `complete`, `error`, `blocked` across ALL agents
- File paths in XML: relative to project root
- Naming: collections plural (`<files_modified>`), multi-word snake_case (`task_id`), single values singular (`<status>`)
- `<task_id>` is numeric, matching tasks.md numbering
- `<files_modified>` uses `<file>` sub-elements with plain paths

**Developer agent output (backend-developer, frontend-developer):**
- Both get `<task_id>` + `<files_modified>` -- minimal, matches model-designer core pattern
- Backend-developer: just task_id + files_modified, no extra extension fields
- Frontend-developer: adds `<components_affected>` listing UI components touched, with change type per component: `<component change="modified|created">CustomerTable</component>`
- `<files_modified>` lists actual source files the agent edited in the generated project (not template .hbs files)

**Test agent output (integration-testing, e2e-testing):**
- Both output `<test_results>` as summary counts: `<passed>N</passed><failed>N</failed><skipped>N</skipped>`
- `<failures>` is just a count: `<failures>2</failures>` -- no individual test details in XML
- Detailed test errors written to artifact log files: `integration-test-results.log` and `e2e-test-results.log` (agent-specific names)
- Log file paths go in `<artifacts>` -- orchestrator reads path from XML and passes it as `@path` in backpropagator's Task prompt
- E2E testing adds `<components_tested>` listing which components were exercised -- closes the loop with frontend-developer's `<components_affected>` for coverage cross-referencing
- Integration testing adds `<services_tested>` listing backend services/endpoints exercised -- mirrors E2E's component tracking for backend coverage

**Git-manager output:**
- `<commit>` is structured: `<hash>abc123</hash><branch>feature/foo</branch><message>feat: ...</message>` -- full context since the orchestrator cannot look up git details itself

**Backpropagator output (change-backpropagator):**
- `<verdict>pass|fail</verdict>` -- explicit signal for the LLM orchestrator (pass = no fixes needed)
- `<task_count>N</task_count>` -- explicit count since the LLM orchestrator can't reliably count XML list elements
- `<new_tasks>` contains structured fix tasks, each with:
  - `<description>` -- what needs to be fixed
  - `<severity>critical|minor</severity>` -- from verifier gap severity, used for priority ordering
  - `<agent>judo-backend-developer|judo-frontend-developer|judo-model-designer</agent>` -- backpropagator routes to the right agent type (it knows codebase context)
  - `<source>` -- which gap or test failure triggered this task (traceability)
- Fix task IDs continue original tasks.md numbering (if 5 original tasks, fixes start at 6) -- single sequence

**Researcher output (backend-researcher, frontend-researcher, model-researcher):**
- `<domain>` is name only: `<domain>backend</domain>` -- orchestrator just tracks completion
- Research findings go to artifact files (research/backend.md, etc.) already auto-injected by context hook
- Artifact file paths reported in `<artifacts>` core field

**Proposal-writer output:**
- `<proposal>` is an artifact path reference: `<proposal>judospec/changes/<id>/proposal.md</proposal>` -- useful for orchestrator status display even though hook handles injection

**Research-summarizer output:**
- `<domains_synthesized>` lists which domains were combined: `<domain>backend</domain><domain>frontend</domain><domain>model</domain>` -- list only, no count field needed (short enough for LLM to parse)

**Orchestrator architecture (critical constraint):**
- The orchestrator is an LLM (Claude) running as a command/skill -- it can ONLY spawn agents via Task tool
- It CANNOT read files, write files, use git, or parse anything programmatically
- Every piece of info it needs must be EXPLICITLY stated in agent XML output -- not derivable
- Orchestrator commands must NOT have `@path` references to change-specific files -- that would inject them into the orchestrator's context window, which is terrible for context management
- Orchestrator commands only have `@` for common rules (like `@xml-rules.md`)
- When the orchestrator needs to pass files to a subagent, it reads the path from agent XML `<artifacts>` and includes it as `@path` in the Task prompt it constructs -- the `@` is resolved when the subagent reads the prompt, not by the orchestrator

**Artifact path flow pattern:**
- Agent completes -> returns `<artifacts>judospec/changes/foo/test-results.log</artifacts>`
- Orchestrator reads path as text from XML output
- Orchestrator constructs next agent prompt with `@judospec/changes/foo/test-results.log`
- Claude Code resolves the `@` reference, injecting file content into the subagent's context
- Auto-injection hook change (removing/refining it) deferred to Phase 9 when orchestrators are updated

### Claude's Discretion

- Exact XML element structure within `<test_results>` (as long as passed/failed/skipped counts are present)
- How `<services_tested>` and `<components_tested>` format individual entries
- Whether git-manager's `<commit>` needs additional sub-fields beyond hash/branch/message

### Deferred Ideas (OUT OF SCOPE)

- Auto-injection hook modification (removing or refining CONTEXT_FILES list) -- Phase 9 when orchestrators are updated to use agent XML `<artifacts>` for file routing
- Orchestrator command updates to consume structured XML fields -- Phase 9
- Inline `@` references in orchestrator commands for always-needed files -- Phase 9 (only for common rules, never change-specific files)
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

### Recommended Structure

All work is in the same directory:
```
judo-esm-fullstack-project-template-root/src/main/resources/
└── .claude/
    └── agents/
        ├── judo-backend-developer.md.hbs      # XML-03: +task_id, +files_modified
        ├── judo-frontend-developer.md.hbs      # XML-04: +task_id, +files_modified, +components_affected
        ├── judo-change-backpropagator.md.hbs   # XML-05: +verdict, +task_count, +new_tasks
        ├── judo-proposal-writer.md.hbs         # XML-06: +proposal
        ├── judo-model-researcher.md.hbs        # XML-07: +domain
        ├── judo-backend-researcher.md.hbs      # XML-07: +domain
        ├── judo-frontend-researcher.md.hbs     # XML-07: +domain
        ├── judo-research-summarizer.md.hbs     # XML-08: +domains_synthesized
        ├── judo-git-manager.md.hbs             # XML-09: +commit
        ├── judo-integration-testing.md.hbs     # XML-10: +test_results, +failures, +services_tested
        └── judo-e2e-testing.md.hbs             # XML-11: +test_results, +failures, +components_tested
```

### Pattern 1: Phase 7 Agent Extension Pattern (the reference)

**What:** Two coordinated edits per agent -- frontmatter `--output-fields` and `## Output Schema` section.

**When to use:** Every agent in this phase.

**Example (from Phase 7 judo-model-designer):**

Step 1 -- Update SubagentStop `--output-fields` in frontmatter:
```yaml
  SubagentStop:
    - hooks:
        - type: command
          command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py" --output-fields "agent,status,artifacts,reason,task_id,files_modified,affected_models"
```

Step 2 -- Replace `## Output Schema` section with:
- Three XML examples (primary success, alternate scenario, error)
- Fields table documenting all output fields
- Sub-tables for complex nested structures
- All field values following conventions (snake_case, plural collections, relative paths)

**Source:** Phase 7 plans 07-01-PLAN.md and 07-02-PLAN.md (verified against completed agent files).

### Pattern 2: Conditional Field Omission (absence = not applicable)

**What:** Fields that are conditionally present. The validator warns about missing fields but does not block.

**When to use:** Fields that are only meaningful in certain scenarios. For example:
- `<files_modified>` omitted for query-only model-designer tasks
- `<gaps>` omitted when all verification criteria pass
- `<new_tasks>` would be structurally different when verdict is "pass"

**Example (from judo-model-designer query-only task):**
```xml
<agent_result>
  <agent>judo-model-designer</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Queried entity structure, found 3 entities matching criteria</reason>
  <task_id>2</task_id>
</agent_result>
```

Note: `files_modified` and `affected_models` are omitted. The validator will warn -- this is expected.

### Pattern 3: Artifact-Path-as-Data Pattern

**What:** Instead of putting detailed data inline in XML, write it to a file and put the file path in `<artifacts>`. The orchestrator reads the path as text and passes it as `@path` to the next agent.

**When to use:** For test agent error details, build logs, and any content too verbose for XML.

**Example flow (from CONTEXT.md test agent decision):**
1. Integration-testing agent writes detailed test errors to `judospec/changes/<id>/integration-test-results.log`
2. Agent's XML: `<artifacts><artifact>judospec/changes/<id>/integration-test-results.log</artifact></artifacts>`
3. Orchestrator reads path text, constructs: `@judospec/changes/<id>/integration-test-results.log` in backpropagator prompt
4. Backpropagator receives file content via `@` resolution

This mirrors Phase 7's model-designer `build.log` pattern.

### Pattern 4: Verdict vs Status Distinction (backpropagator-specific)

**What:** `<status>` reports whether the agent itself succeeded, while `<verdict>` reports a domain-specific assessment.

**When to use:** Only for the backpropagator. Status=`complete` means the agent ran successfully. Verdict=`pass` means no fix tasks are needed. Verdict=`fail` means fix tasks were created.

**Example:**
```xml
<agent_result>
  <agent>judo-change-backpropagator</agent>
  <status>complete</status>  <!-- agent itself succeeded -->
  <verdict>fail</verdict>    <!-- codebase needs fixes -->
  <task_count>3</task_count>
  ...
</agent_result>
```

### Anti-Patterns to Avoid

- **Over-engineering XML fields**: The openspec design files propose extensive schemas (services, stack traces, model coverage, test configurations, browser metadata, etc.) that are explicitly deferred to v2 (REQUIREMENTS.md EXT-01 through EXT-04). Stick to CONTEXT.md decisions.
- **Using XML attributes**: Phase 7 convention uses child elements, not attributes. Exception: `<component change="modified">` for frontend-developer uses an attribute per CONTEXT.md decision.
- **Inline error details in XML**: Test errors go to log files, not inline XML. Only counts go in XML.
- **Mixing status and domain signals**: Status is about agent execution. Domain-specific results use separate fields (verdict, test_results, gaps, etc.).

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Schema validation | Custom validator per agent | `format-agent-decision.py --output-fields` | Generic validator already handles any field list |
| XML generation | Hook-generated XML | Agent-authored XML in `## Output Schema` | Agents are sole XML source (Phase 6 decision) |
| Field naming conventions | Freestyle naming | Phase 7 conventions: snake_case, plural collections, singular values | Consistency across all 14 agents |

**Key insight:** The validation infrastructure is already complete from Phases 6-7. Phase 8 only needs to add content (Output Schema sections) to 9 agent files and extend their --output-fields lists.

## Common Pitfalls

### Pitfall 1: REQUIREMENTS.md and ROADMAP Misalignment with CONTEXT.md

**What goes wrong:** REQUIREMENTS.md XML-03 says backend-developer outputs `<build>`. CONTEXT.md says "no extra extension fields" for backend-developer. ROADMAP success criteria don't mention `<components_affected>` for frontend-developer, `<services_tested>` for integration-testing, etc.

**Why it happens:** CONTEXT.md decisions were made after REQUIREMENTS.md was written. The user explicitly decided simpler schemas than originally planned.

**How to avoid:** Update REQUIREMENTS.md and ROADMAP.md success criteria to match CONTEXT.md decisions as part of plan execution. This was done in Phase 7 (07-02-PLAN.md Task 2 updated ROADMAP and REQUIREMENTS for model-designer).

**Warning signs:** grep for `<build>` in XML-03 requirement text -- if it's still there, it conflicts with CONTEXT.md.

### Pitfall 2: Forgetting the Three-Example Convention

**What goes wrong:** Agent Output Schema has only one or two XML examples.

**Why it happens:** Phase 6 used minimal examples. Phase 7 established the three-example convention: primary success, alternate scenario, error.

**How to avoid:** Every agent in this phase must have exactly three XML examples, following Phase 7's judo-verifier and judo-model-designer patterns.

**Warning signs:** `grep -c "agent_result" agent-file.md.hbs` returning less than 6 (3 examples x 2 tags each).

### Pitfall 3: Confusing XML-Level Failures Count with Detailed Failure Info

**What goes wrong:** Putting individual test failure details (stack traces, assertion messages) into XML elements.

**Why it happens:** The openspec design files propose very detailed `<failures>` structures with child elements. CONTEXT.md explicitly decided `<failures>` is just a count.

**How to avoid:** `<failures>2</failures>` -- a plain integer. Details go in log files. The artifact path flow pattern handles the rest.

**Warning signs:** Any `<failure>` child elements in test agent XML.

### Pitfall 4: Frontend-Developer Component Attribute Convention

**What goes wrong:** Using child elements for `change` type on components instead of attribute.

**Why it happens:** General convention is child elements, but CONTEXT.md explicitly specifies attribute syntax for this one case.

**How to avoid:** Use: `<component change="modified|created">CustomerTable</component>` -- this is the decided syntax.

**Warning signs:** `<component><name>...</name><change>...</change></component>` (child element pattern would be wrong here).

### Pitfall 5: Backpropagator New Tasks Structure

**What goes wrong:** Using the old openspec design format with attributes on `<task>` elements (`<task id="T6" agent="judo-model-designer" blockedBy="">`).

**Why it happens:** The openspec design uses XML attributes. CONTEXT.md decisions specify child elements: `<description>`, `<severity>`, `<agent>`, `<source>`.

**How to avoid:** New tasks use child elements per CONTEXT.md, not the attribute-based format from the openspec design.

**Warning signs:** Task elements with id/agent/blockedBy as XML attributes.

## Code Examples

### Example 1: Developer Agent (backend-developer)

Minimal extension -- just task_id and files_modified, no extra fields:

```xml
<!-- Primary: Task completion with file changes -->
<agent_result>
  <agent>judo-backend-developer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/logs/build.log</artifact>
  </artifacts>
  <reason>Implemented CreateCustomerOperation with validation interceptor</reason>
  <task_id>3</task_id>
  <files_modified>
    <file>application/app/src/main/java/com/example/custom/CreateCustomerImpl.java</file>
    <file>application/interceptors/src/main/java/com/example/CustomerValidation.java</file>
  </files_modified>
</agent_result>

<!-- Alternate: Debug task (no files modified) -->
<agent_result>
  <agent>judo-backend-developer</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Diagnosed bundle activation failure -- missing @Reference annotation on CustomerDao</reason>
  <task_id>5</task_id>
</agent_result>

<!-- Error: Compilation failure -->
<agent_result>
  <agent>judo-backend-developer</agent>
  <status>error</status>
  <artifacts/>
  <reason>Compilation failed: missing import for CustomerDao in CreateCustomerImpl.java</reason>
  <task_id>3</task_id>
  <files_modified>
    <file>application/app/src/main/java/com/example/custom/CreateCustomerImpl.java</file>
  </files_modified>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,task_id,files_modified"`

### Example 2: Frontend Developer (with components_affected)

```xml
<!-- Primary: Hook creation with component tracking -->
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>application/frontend-react/myapp__admin/src/custom/hooks/useEmailValidation.ts</artifact>
  </artifacts>
  <reason>Created email validation hook and registered in application-customizer.tsx</reason>
  <task_id>4</task_id>
  <files_modified>
    <file>application/frontend-react/myapp__admin/src/custom/hooks/useEmailValidation.ts</file>
    <file>application/frontend-react/myapp__admin/src/custom/application-customizer.tsx</file>
  </files_modified>
  <components_affected>
    <component change="modified">CustomerForm</component>
    <component change="created">useEmailValidation</component>
  </components_affected>
</agent_result>

<!-- Alternate: Theme-only change (no new components) -->
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Updated Material-UI theme with custom primary colors</reason>
  <task_id>6</task_id>
  <files_modified>
    <file>application/frontend-react/myapp__admin/src/theme/theme.ts</file>
  </files_modified>
</agent_result>

<!-- Error case -->
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>error</status>
  <artifacts/>
  <reason>TypeScript compilation failed: cannot find module '@judo/web-react'</reason>
  <task_id>4</task_id>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,task_id,files_modified,components_affected"`

### Example 3: Backpropagator (with verdict, task_count, new_tasks)

```xml
<!-- Primary: Gaps found, fix tasks created -->
<agent_result>
  <agent>judo-change-backpropagator</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/proposal.md</artifact>
    <artifact>judospec/changes/CHANGE_ID/tasks.md</artifact>
  </artifacts>
  <reason>Created 2 fix tasks for 2 verification gaps</reason>
  <verdict>fail</verdict>
  <task_count>2</task_count>
  <new_tasks>
    <task>
      <description>Fix: Add missing bidirectional relation between Customer and Address entities</description>
      <severity>critical</severity>
      <agent>judo-model-designer</agent>
      <source>Gap: Relation Y not configured correctly</source>
    </task>
    <task>
      <description>Fix: Add displayName attribute to Customer entity</description>
      <severity>minor</severity>
      <agent>judo-model-designer</agent>
      <source>Gap: Entity X missing optional attribute displayName</source>
    </task>
  </new_tasks>
</agent_result>

<!-- Alternate: No gaps, verification passed -->
<agent_result>
  <agent>judo-change-backpropagator</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Verification passed -- no gaps found, no fix tasks needed</reason>
  <verdict>pass</verdict>
  <task_count>0</task_count>
</agent_result>

<!-- Error: Could not read verification.md -->
<agent_result>
  <agent>judo-change-backpropagator</agent>
  <status>error</status>
  <artifacts/>
  <reason>Failed to read verification.md -- file not found at expected path</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,verdict,task_count,new_tasks"`

### Example 4: Test Agent (integration-testing with services_tested)

```xml
<!-- Primary: Tests ran with some failures -->
<agent_result>
  <agent>judo-integration-testing</agent>
  <status>complete</status>
  <artifacts>
    <artifact>application/app/src/test/java/com/example/CustomerCRUDTest.java</artifact>
    <artifact>judospec/changes/CHANGE_ID/integration-test-results.log</artifact>
  </artifacts>
  <reason>Integration tests complete: 8 passed, 2 failed, 0 skipped</reason>
  <test_results>
    <passed>8</passed>
    <failed>2</failed>
    <skipped>0</skipped>
  </test_results>
  <failures>2</failures>
  <services_tested>
    <service>CreateCustomerOperation</service>
    <service>CustomerValidationInterceptor</service>
  </services_tested>
</agent_result>

<!-- Alternate: All tests pass -->
<agent_result>
  <agent>judo-integration-testing</agent>
  <status>complete</status>
  <artifacts>
    <artifact>application/app/src/test/java/com/example/CustomerCRUDTest.java</artifact>
  </artifacts>
  <reason>Integration tests complete: 10 passed, 0 failed, 0 skipped</reason>
  <test_results>
    <passed>10</passed>
    <failed>0</failed>
    <skipped>0</skipped>
  </test_results>
  <failures>0</failures>
  <services_tested>
    <service>CreateCustomerOperation</service>
    <service>UpdateCustomerOperation</service>
  </services_tested>
</agent_result>

<!-- Error: Test infrastructure failed -->
<agent_result>
  <agent>judo-integration-testing</agent>
  <status>error</status>
  <artifacts/>
  <reason>Test infrastructure failed: Karaf not running, cannot inject DAOs</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,test_results,failures,services_tested"`

### Example 5: E2E Testing (with components_tested)

```xml
<!-- Primary: E2E tests with failures -->
<agent_result>
  <agent>judo-e2e-testing</agent>
  <status>complete</status>
  <artifacts>
    <artifact>application/e2e/myapp__admin/playwright/tests/CustomerCRUD.spec.ts</artifact>
    <artifact>judospec/changes/CHANGE_ID/e2e-test-results.log</artifact>
  </artifacts>
  <reason>E2E tests complete: 5 passed, 1 failed, 0 skipped</reason>
  <test_results>
    <passed>5</passed>
    <failed>1</failed>
    <skipped>0</skipped>
  </test_results>
  <failures>1</failures>
  <components_tested>
    <component>CustomerTable</component>
    <component>CustomerForm</component>
    <component>AddressRelation</component>
  </components_tested>
</agent_result>

<!-- Alternate: All E2E tests pass -->
<agent_result>
  <agent>judo-e2e-testing</agent>
  <status>complete</status>
  <artifacts>
    <artifact>application/e2e/myapp__admin/playwright/tests/CustomerCRUD.spec.ts</artifact>
  </artifacts>
  <reason>E2E tests complete: 6 passed, 0 failed, 0 skipped</reason>
  <test_results>
    <passed>6</passed>
    <failed>0</failed>
    <skipped>0</skipped>
  </test_results>
  <failures>0</failures>
  <components_tested>
    <component>CustomerTable</component>
    <component>CustomerForm</component>
  </components_tested>
</agent_result>

<!-- Error: Backend not running -->
<agent_result>
  <agent>judo-e2e-testing</agent>
  <status>error</status>
  <artifacts/>
  <reason>Backend must be running for E2E tests: ./judo.sh start failed</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,test_results,failures,components_tested"`

### Example 6: Git Manager (with commit)

```xml
<!-- Primary: Successful commit -->
<agent_result>
  <agent>judo-git-manager</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Committed 12 files to feature/JNG-1234_customer-entity</reason>
  <commit>
    <hash>abc12345</hash>
    <branch>feature/JNG-1234_customer-entity</branch>
    <message>JNG-1234 Added Customer entity with address relation</message>
  </commit>
</agent_result>

<!-- Alternate: Commit after user provided branch -->
<agent_result>
  <agent>judo-git-manager</agent>
  <status>complete</status>
  <artifacts/>
  <reason>Committed 8 files to feature/JNG-5678_order-fix after user switched branches</reason>
  <commit>
    <hash>def67890</hash>
    <branch>feature/JNG-5678_order-fix</branch>
    <message>JNG-5678 Fixed order processing validation</message>
  </commit>
</agent_result>

<!-- Error: Protected branch -->
<agent_result>
  <agent>judo-git-manager</agent>
  <status>blocked</status>
  <artifacts/>
  <reason>Cannot commit to protected branch 'develop'. User declined to switch branches.</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,commit"`

### Example 7: Researcher Agent (domain field)

```xml
<!-- Primary: Research complete -->
<agent_result>
  <agent>judo-model-researcher</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/research/model.md</artifact>
  </artifacts>
  <reason>Model research complete: documented 5 entities, 3 relations, 2 enums</reason>
  <domain>model</domain>
</agent_result>

<!-- Alternate: Minimal findings -->
<agent_result>
  <agent>judo-backend-researcher</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/research/backend.md</artifact>
  </artifacts>
  <reason>Backend research complete: no existing customizations found, documented baseline structure</reason>
  <domain>backend</domain>
</agent_result>

<!-- Error: CLI unavailable -->
<agent_result>
  <agent>judo-model-researcher</agent>
  <status>error</status>
  <artifacts/>
  <reason>judo_cli server not running -- cannot query model structure</reason>
  <domain>model</domain>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,domain"`

### Example 8: Proposal Writer (proposal path)

```xml
<!-- Primary: Proposal created -->
<agent_result>
  <agent>judo-proposal-writer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/proposal.md</artifact>
    <artifact>judospec/changes/CHANGE_ID/tasks.md</artifact>
  </artifacts>
  <reason>Proposal complete: 5 tasks across model, backend, and frontend domains</reason>
  <proposal>judospec/changes/CHANGE_ID/proposal.md</proposal>
</agent_result>

<!-- Alternate: Proposal with no model changes -->
<agent_result>
  <agent>judo-proposal-writer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/proposal.md</artifact>
    <artifact>judospec/changes/CHANGE_ID/tasks.md</artifact>
  </artifacts>
  <reason>Proposal complete: 2 backend-only tasks, no model changes needed</reason>
  <proposal>judospec/changes/CHANGE_ID/proposal.md</proposal>
</agent_result>

<!-- Error: No research found -->
<agent_result>
  <agent>judo-proposal-writer</agent>
  <status>error</status>
  <artifacts/>
  <reason>No research artifacts found -- cannot create proposal without research context</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,proposal"`

### Example 9: Research Summarizer (domains_synthesized)

```xml
<!-- Primary: All three domains synthesized -->
<agent_result>
  <agent>judo-research-summarizer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/research.md</artifact>
  </artifacts>
  <reason>Synthesized research from 3 domains into unified research.md</reason>
  <domains_synthesized>
    <domain>model</domain>
    <domain>backend</domain>
    <domain>frontend</domain>
  </domains_synthesized>
</agent_result>

<!-- Alternate: Only two domains (frontend skipped) -->
<agent_result>
  <agent>judo-research-summarizer</agent>
  <status>complete</status>
  <artifacts>
    <artifact>judospec/changes/CHANGE_ID/research.md</artifact>
  </artifacts>
  <reason>Synthesized research from 2 domains (frontend was skipped -- no customizations)</reason>
  <domains_synthesized>
    <domain>model</domain>
    <domain>backend</domain>
  </domains_synthesized>
</agent_result>

<!-- Error: No domain files provided -->
<agent_result>
  <agent>judo-research-summarizer</agent>
  <status>error</status>
  <artifacts/>
  <reason>No domain research files provided -- nothing to synthesize</reason>
</agent_result>
```

--output-fields: `"agent,status,artifacts,reason,domains_synthesized"`

## Orchestrator-Agent Interaction Analysis

This section documents how each orchestrator command currently dispatches agents and what it extracts from their output -- critical context for understanding where structured XML fields will eventually be consumed (Phase 9).

### apply.md.hbs -- Wave Loop Agent Dispatch (Step 5)

**Current dispatch pattern (lines 304-316):**
```
"Execute task: <subject>

 Agent: <agent-name>
 Task ID: <original T-id from tasks.md>

 <task description/instructions from tasks.md>

 When complete, output an <agent_result> XML element with:
 - status: success or failure
 - artifacts: list of files created/modified
 - summary: brief description of what was done"
```

**What the orchestrator currently parses:**
- `<status>` from `<agent_result>` to determine success/failure (Step 5.e-f)
- No structured parsing of `<task_id>`, `<files_modified>`, or any extension fields
- The orchestrator marks tasks complete/failed via TaskUpdate based on the status
- On failure, it cascades to dependent tasks

**Where Phase 8 fields will be consumed (Phase 9 work):**
- `<task_id>` -- orchestrator can validate it matches the dispatched task
- `<files_modified>` -- orchestrator can include in dual-write and git commit aggregation
- Developer-specific fields -- orchestrator can display in completion summary

### apply.md.hbs -- Verification (Step 7)

**Current dispatch pattern (lines 496-504):**
```
"Verify implementation for change: <change-id>
 Output destination: judospec/changes/<change-id>/verification.md
 Read acceptance criteria from proposal.md and verify each criterion."
```

**What the orchestrator currently parses:**
- `status: pass/fail` text from `<agent_result>` (note: the prompt says pass/fail but Phase 7 made status=complete/error)
- The orchestrator checks for "pass" or "fail" in the text to decide whether to proceed to backpropagation

**Phase 7 already provided:** `<gaps>` and `<verification_results>` -- these will be consumed in Phase 9.

### apply.md.hbs -- Backpropagation (Step 8)

**Current dispatch pattern (lines 556-568):**
```
"Fix verification gaps for change: <change-id>
 Analyze verification.md for gaps and:
 1. Append a '## Gap Fixes (Retry N)' section to proposal.md
 2. Add fix tasks to tasks.md with appropriate agent assignments

 Output an <agent_result> XML element with:
 - status: success/failure
 - new_tasks: array of { id, subject, agent, blockedBy } for created fix tasks"
```

**What the orchestrator currently parses:**
- `status` to determine success/failure
- `new_tasks` as text from agent output -- currently parsed as prose, not structured XML
- The orchestrator creates TaskCreate entries for each task and wires blockedBy

**Where Phase 8 fields matter:**
- `<verdict>` gives the orchestrator a clean pass/fail signal
- `<task_count>` tells the orchestrator exactly how many tasks to expect
- Structured `<new_tasks>` with `<description>`, `<severity>`, `<agent>`, `<source>` gives the orchestrator typed data for TaskCreate
- Fix task IDs continuing from original numbering integrates with existing ID mapping

### apply.md.hbs -- Git Delegation (Step 9)

**Current dispatch pattern (lines 678-689):**
```
"Commit changes for JUDOSPEC apply phase.
 Change ID: <change-id>
 Description: judospec: apply complete -- <change-id>
 Files to commit: <file list from registry query>"
```

**What the orchestrator currently parses:**
- `status` to determine success/failure
- Commit hash noted "in the summary" but no structured extraction

**Where Phase 8 `<commit>` helps:**
- `<hash>`, `<branch>`, `<message>` give the orchestrator explicit data for the Step 10 completion summary
- Currently the orchestrator can only say "committed" or "failed" -- with `<commit>`, it can display the actual hash and branch

### research.md.hbs -- Researcher Dispatch (Step 7)

**Current dispatch pattern (lines 211-247):**
```
"Research topic: <topic>
 Output destination: <destination>/research/model.md
 Investigate the model layer related to: <topic>
 Write your findings to the output file using the standard research format.
 When complete, output an <agent_result> XML element with status and artifacts."
```

**What the orchestrator currently parses:**
- `<agent_result>` with status for each researcher
- Tracks completions and failures across parallel researchers
- Builds `@` references for summarizer from artifact paths

**Where Phase 8 `<domain>` helps:**
- Currently the orchestrator knows domain by agent name (judo-model-researcher = model)
- `<domain>` makes this explicit in the output -- useful for Phase 9 when research.md.hbs can track "which domains reported" from XML

### research.md.hbs -- Summarizer Dispatch (Step 8)

**Current dispatch pattern (lines 263-275):**
```
"Topic: <topic>
 Destination: <destination>/research.md
 Research files to synthesize:
 @<destination>/research/model.md
 @<destination>/research/backend.md
 @<destination>/research/frontend.md"
```

**What the orchestrator currently parses:**
- `<agent_result>` with status
- Artifact path for the unified research.md

**Where Phase 8 `<domains_synthesized>` helps:**
- Orchestrator can verify which domains were included in synthesis
- Useful for completion summary: "Domains Researched: model, backend (frontend skipped)"

### proposal.md.hbs -- Proposal Writer Dispatch (Step 4)

**Current dispatch pattern (lines 163-178):**
```
"Output destination: judospec/changes/<change-id>/
 Create a structured execution plan (proposal.md and tasks.md) for this change.
 Research context has been auto-injected via @ references above."
```

**What the orchestrator currently parses:**
- `<agent_result>` with status
- Approach summary and task count from agent text (not structured)
- Artifact paths for display

**Where Phase 8 `<proposal>` helps:**
- Provides explicit path for orchestrator status display
- Phase 9 can use it instead of hardcoding the path

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `format-agent-decision.py` generates XML | Agents produce XML, validator only checks presence | Phase 6 | Agents are sole XML source |
| Core fields only (agent, status, artifacts, reason) | Role-specific extension fields per agent | Phase 7 | Orchestrator gets structured data |
| Openspec designs with extensive field lists | CONTEXT.md-minimized schemas | Phase 8 discuss | Simpler, LLM-friendly output |
| Inline error details in XML | Errors to log files + path in artifacts | Phase 7 (build.log) | Smaller XML, detailed logs available via @path |

**Deprecated/outdated:**
- openspec design files for backend-developer, frontend-developer, integration-testing, e2e-testing, git-manager, backpropagator: These propose far more fields than CONTEXT.md decided. The designs remain as v2 reference but Phase 8 implements only the CONTEXT.md-decided subset.
- REQUIREMENTS.md XML-03 (`<build>` for backend-developer): Conflicts with CONTEXT.md "no extra extension fields." Must be updated.

## Open Questions

1. **Test results: `<total>` field?**
   - What we know: CONTEXT.md specifies `<passed>`, `<failed>`, `<skipped>` but does not mention `<total>`
   - What's unclear: Should there be a `<total>` element for convenience, or is it derivable from passed+failed+skipped?
   - Recommendation: Include `<total>` for LLM friendliness -- the orchestrator is an LLM that cannot reliably add numbers. This is within Claude's Discretion scope ("exact XML element structure within `<test_results>`").

2. **Backpropagator new_tasks: task ID in XML?**
   - What we know: CONTEXT.md says fix task IDs continue original tasks.md numbering. The `<new_tasks>` structure has `<description>`, `<severity>`, `<agent>`, `<source>`.
   - What's unclear: Should each `<task>` element also include the assigned ID (like `<id>T6</id>`)?
   - Recommendation: Yes, include `<id>` -- the orchestrator needs to map task IDs in its TaskCreate calls and cannot derive them. The backpropagator assigns IDs when writing to tasks.md, so it knows them.

3. **Git-manager commit: files_committed count?**
   - What we know: CONTEXT.md specifies hash, branch, message for `<commit>`. REQUIREMENTS.md XML-09 also lists `files_committed`.
   - What's unclear: Whether `files_committed` count should be included per REQUIREMENTS.md or omitted per CONTEXT.md minimalism.
   - Recommendation: Include `<files_committed>` as an integer count -- it's in the REQUIREMENTS.md spec and useful for the completion summary. Within Claude's Discretion scope.

## Recommended Plan Structure

Based on the 9 agents and their relationships, recommend splitting into 3-4 plans:

**Plan 08-01: Implementation Agents (backend-developer + frontend-developer)**
- 2 agents, similar pattern (task_id + files_modified base)
- frontend-developer adds components_affected
- Straightforward Phase 7 pattern replication

**Plan 08-02: Test Agents (integration-testing + e2e-testing)**
- 2 agents, shared pattern (test_results + failures count)
- Each has one unique field (services_tested / components_tested)
- Both need the artifact-path-as-data pattern for test logs

**Plan 08-03: Planning Agents (proposal-writer + 3 researchers + research-summarizer)**
- 5 agents, minimal extensions (domain, proposal, domains_synthesized)
- All are simple single-field additions
- Can batch efficiently

**Plan 08-04: Operational Agents (backpropagator + git-manager) + ROADMAP/REQUIREMENTS updates**
- 2 agents with more complex schemas
- Backpropagator has the most complex XML (verdict, task_count, new_tasks with children)
- Git-manager has structured commit
- Include doc updates (ROADMAP success criteria, REQUIREMENTS XML-03)

## Sources

### Primary (HIGH confidence)

- Phase 7 completed agent files (judo-verifier.md.hbs, judo-model-designer.md.hbs) -- verified in codebase
- Phase 7 plans (07-01-PLAN.md, 07-02-PLAN.md) -- verified pattern reference
- CONTEXT.md decisions -- authoritative user decisions
- format-agent-decision.py -- verified validator implementation
- All 9 target agent .hbs files -- verified current state
- All 3 orchestrator command .hbs files -- verified dispatch patterns
- inject-change-context.py -- verified @path injection mechanism

### Secondary (MEDIUM confidence)

- openspec/changes/xml-schema-additions/*-design.md files -- used as background context but SUPERSEDED by CONTEXT.md decisions for field selection
- REQUIREMENTS.md -- baseline requirements but known to conflict with CONTEXT.md on XML-03

### Tertiary (LOW confidence)

- None -- all findings are from direct codebase verification

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH -- identical to Phase 7, no new tools
- Architecture: HIGH -- Phase 7 pattern verified and replicable
- Pitfalls: HIGH -- derived from actual CONTEXT.md vs REQUIREMENTS.md discrepancies found in codebase
- Orchestrator consumption: HIGH -- all dispatch patterns verified from command .hbs files

**Research date:** 2026-02-13
**Valid until:** Indefinite -- this is internal project documentation, not external dependency
