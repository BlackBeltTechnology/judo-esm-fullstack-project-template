# Pitfalls Research

**Domain:** Claude Code agent orchestration -- execution pipeline for JUDOSPEC workflow system
**Researched:** 2026-02-12 (v1.1 update; original v1.0 research: 2026-02-10)
**Confidence:** HIGH (codebase evidence + official Claude Code hook documentation + community patterns)

> **Scope of v1.1 update:** This document now covers pitfalls for ADDING per-agent XML schemas, format-agent-decision.py --output-fields, AGENTS.md.hbs meta-agent, model tier propagation, orchestrator schema awareness, E2E testing integration, and pipeline cleanup to the existing v1.0 pipeline. The v1.0 pitfalls (wave deadlock, model finalize timing, verify-fix spirals, parallel file conflicts) remain valid and are preserved below.

---

## Critical Pitfalls

### Pitfall 1: Wave Execution Creates Zombie Tasks on Partial Failure

*[Retained from v1.0 -- still critical for apply command body]*

**What goes wrong:**
The apply orchestrator creates all tasks from `tasks.md` via `TaskCreate` upfront with `blockedBy` dependencies. If a mid-wave task fails (e.g., model-designer cannot create an entity), downstream tasks remain permanently `pending` because their `blockedBy` dependency is never satisfied. The orchestrator has no mechanism to detect this deadlock: it waits for unblocked tasks, but none will ever unblock.

**Why it happens:**
Claude Code's native task system auto-unblocks tasks when dependencies complete, but has no concept of "dependency failed" propagation. The `blockedBy` mechanism only checks if a blocker is `completed`, not if it is `error` or `stuck`. The WIP #4 spec describes creating all tasks upfront (state.md lines 521-531), which front-loads this risk. Additionally, the `max_iterations` limit (default: 20 from settings.json) may be exhausted polling tasks that will never unblock.

**How to avoid:**
1. Implement failure propagation: when a task fails, the orchestrator must cascade-fail all tasks that transitively depend on it via `blockedBy`. Mark them as `blocked` with a reason referencing the root failure.
2. Use wave-based task creation instead of upfront: create only the current wave's tasks, wait for completion, then create the next wave. This prevents phantom tasks that can never run.
3. Add a deadlock detector: if `TaskList` returns the same set of `pending` tasks across 3 consecutive wave-loop iterations, declare deadlock and escalate to user.
4. Track per-task retry count. If a task fails and is retried 2 times, mark it as `failed` and cascade.

**Warning signs:**
- Orchestrator logs show "No unblocked tasks" repeatedly
- `TaskList` returns tasks stuck in `pending` for multiple iterations
- `max_iterations` limit hit without all tasks completing
- User sees "apply command stopped" with tasks still pending

**Phase to address:**
Apply command implementation (WIP #4) -- must be part of the wave execution loop design, not bolted on afterward.

---

### Pitfall 2: Model Finalize Sequence Runs Too Early or Skips Entirely

*[Retained from v1.0 -- still critical for apply command body]*

**What goes wrong:**
The model finalize sequence (validate -> transform -> validate derived -> save -> build) must run exactly once after ALL model-phase tasks complete but BEFORE code-phase tasks begin. Two failure modes: (a) it runs after each individual model task, wasting 5-10 minutes per redundant build cycle, or (b) the orchestrator misidentifies when "all model tasks" are done and starts code tasks before the build, causing code-gen agents to work against stale generated code.

**Why it happens:**
The `tasks.md` format uses `agent: judo-model-designer` to identify model tasks, but the orchestrator must aggregate across waves to know when the last model task completes. If model tasks span multiple waves (e.g., T1: create enum, T2: create entity that depends on enum), the orchestrator sees model tasks completing in wave 1 and might trigger finalize prematurely -- before T2 even starts. The WIP #20 spec (state.md lines 813-838) describes the sequence but not the trigger condition.

**How to avoid:**
1. Explicitly partition `tasks.md` into model-phase and code-phase groups. The orchestrator processes ALL model-phase tasks to completion before running finalize, then ALL code-phase tasks.
2. Add a sentinel task: `TaskCreate subject: "Model finalize gate" blockedBy: [all model task IDs]`. When this task unblocks, run finalize. Code tasks have `blockedBy` on the finalize gate.
3. Never trigger finalize from a PostToolUse or individual task completion hook -- only from the orchestrator's wave loop when it confirms zero pending model tasks.

**Warning signs:**
- Build failures in code-phase tasks referencing "class not found" or "symbol not found" (stale generated code)
- Multiple validate/transform/build cycles in logs when only one was needed
- Frontend developer agent fails because SDK types don't match model state

**Phase to address:**
Apply command implementation (WIP #4) and model finalize spec (WIP #20) -- these must be designed together.

---

### Pitfall 3: Verification Loop Becomes Infinite Retry Spiral

*[Retained from v1.0 -- now compounded by v1.1 backpropagator retry context gaps]*

**What goes wrong:**
The verifier finds gaps, backpropagator creates fix tasks, apply re-executes, verifier finds the SAME gaps (because the fix was wrong or the verification criteria are impossible to satisfy with the current model state), backpropagator creates more fix tasks. The 3-retry limit (WIP #19 spec) prevents literal infinite loops, but 3 full cycles of (fix tasks -> model finalize -> verify) could consume 30+ minutes and enormous context window -- and still fail.

**Why it happens:**
The backpropagator (WIP #19) creates fix tasks based on verification gap descriptions, but it has no memory of what was already tried. If the gap description says "Customer entity missing field X" and the fix attempt creates field X with wrong type, the next verification will report the same gap with the same description. The backpropagator will generate an identical fix task. Additionally, the `stop_hook_active` field in Stop hooks (documented at code.claude.com/docs/en/hooks) warns about exactly this pattern -- hooks continuing execution without checking if they're in a retry loop.

**v1.1 amplification:** The new `<new_tasks>` XML extension for the backpropagator lacks retry metadata (see design.md judo-change-backpropagator-design.md: 2 HIGH-priority gaps). Without `<retry_context attempt="2" previous_tasks="T6,T7"/>`, the orchestrator cannot detect that the same fix is being attempted repeatedly. The backpropagator has no programmatic signal to alter its strategy across retries.

**How to avoid:**
1. Track fix attempt history: each backpropagation attempt must record what was tried (the exact task description + agent + result) and the backpropagator must receive ALL previous attempts as context to avoid repeating the same fix.
2. Implement progressive escalation: attempt 1 is autonomous fix, attempt 2 forces `supervision_level: 2` (user approval before fix), attempt 3 presents the full gap + attempt history and asks the user what to do.
3. Check `stop_hook_active` in the apply command's Stop hook -- if the hook fires while already in a retry from a previous hook, abort the retry cycle.
4. Require that backpropagator fix tasks are structurally different from the original failed tasks (at minimum, different description or different approach).
5. **v1.1 addition:** Add `<retry_context>` to backpropagator XML schema and pass previous attempt task IDs + gap criteria in the backpropagator prompt. Implement a circuit breaker: if the same `gap@criterion` appears in consecutive retries, escalate immediately.

**Warning signs:**
- Same gap appearing in consecutive `verification.md` files
- Context window compaction happening during apply command (sign of exhaustion)
- Fix tasks with identical descriptions to previously failed tasks
- User waiting 20+ minutes with no visible progress

**Phase to address:**
Verifier agent (WIP #3) and backpropagator agent (WIP #19) -- both need attempt-history tracking from initial design. The v1.1 XML schema additions should include retry metadata from Phase 1.

---

### Pitfall 4: Parallel Agents Create File Conflicts During Apply

*[Retained from v1.0 -- still critical]*

**What goes wrong:**
Wave 3 in the apply execution might spawn `judo-backend-developer` and `judo-frontend-developer` in parallel. Both agents can Write/Edit files. If both try to modify the same file (e.g., a shared configuration, a routing file, or a model file that both need to reference), one agent's Write will overwrite the other's. The `track_files.py` hook records both writes, but the second write silently destroys the first write's content.

**Why it happens:**
Claude Code spawns parallel Task agents in separate execution threads that share the filesystem but have no file-level locking. The `track_files.py` hook is a PostToolUse hook -- it fires AFTER the write, so it cannot prevent conflicts. There is no pre-write conflict detection in the current architecture. The existing `disallowedTools` and guard hooks control WHICH tools agents can use, not WHICH files they can touch (except for researchers, which are path-restricted).

**How to avoid:**
1. Partition file ownership by agent type in `tasks.md`: backend-developer owns `application/app/`, frontend-developer owns `frontend/`, model-designer owns `model/`. Enforce via guard hooks on Write/Edit paths.
2. Add a file-lock table to the registry: when an agent starts a task, register its expected file paths. If another agent's task overlaps, force sequential execution (remove from parallel wave).
3. At minimum, add a conflict detection check AFTER each wave: `git diff --name-only` before and after the wave, flag files modified by multiple agents.
4. For shared files (like pom.xml or configuration), designate a single "owner" agent per wave and pass the shared file as a sequential dependency.

**Warning signs:**
- Git diff shows unexpected file content (lines that should exist are missing)
- Build failures from missing imports or incomplete configurations
- `track_files.py` records multiple writes to the same file in the same wave
- Agent results show "wrote file X" but the file doesn't contain that agent's changes

**Phase to address:**
Apply command implementation (WIP #4) -- file ownership rules must be established when parsing `tasks.md` into waves. Guard hooks for developer agents should enforce path constraints.

---

### NEW Pitfall 5: Schema-Agent XML Mismatch (Validation vs Generation Asymmetry)

**What goes wrong:** The design.md defines XML fields (e.g., `<gaps>`, `<task_id>`, `<files_modified>`, `<build>`, `<affected_models>`) that orchestrator commands parse, but agents produce XML that does not match these schemas. The orchestrator silently misroutes because it checks for XML elements that the agent never emits.

**Why it happens:** Three separate layers generate or consume XML independently:
1. Agent templates (`.md.hbs`) contain inline XML examples that agents follow when producing output
2. `format-agent-decision.py` SubagentStop hook provides fallback XML generation from its `AGENT_ARTIFACTS` mapping
3. Orchestrator commands (`apply.md.hbs`, `research.md.hbs`) parse XML expecting specific elements

These three layers are written at different times. When design.md adds `<gaps>` to the verifier schema, the agent template still shows the old XML block (lines 122-132 of `judo-verifier.md.hbs` -- no `<gaps>` element), and `format-agent-decision.py` does not know about `<gaps>` either.

**Concrete evidence from codebase:**
- `judo-verifier.md.hbs` lines 122-132: outputs `<agent_result>` with NO `<gaps>` element
- `apply.md.hbs` Step 7 (line 517): expects `<gaps>` presence to determine pass/fail
- `judo-model-designer.md.hbs`: has ZERO XML output definition -- no `<agent_result>` block at all
- `apply.md.hbs` Step 5: expects `<task_id>` from model-designer for wave loop task tracking
- `format-agent-decision.py` lines 35-44: `AGENT_ARTIFACTS` has entries for 7 pipeline agents, but maps ONLY to artifact file paths -- no field-level schema awareness

**Consequences:**
- `apply.md.hbs` Step 7 finds no `<gaps>` element, interprets every verification as PASSED
- `apply.md.hbs` Step 5 cannot map model-designer results back to TaskUpdate calls (missing `<task_id>`)
- The orchestrator makes wrong routing decisions silently (no error, just wrong behavior)
- `<build>` element from T-FINALIZE is never produced, so build failures are silently swallowed

**Prevention:**
1. Create an XML field registry (Python dict in `format-agent-decision.py` or a separate YAML file) that is the single source of truth for per-agent output fields. The design.md already provides this as `FIELD_SCHEMA` (lines 403-440) and per-agent `--output-fields` mapping (lines 381-398).
2. Update `format-agent-decision.py` to use `CLAUDE_AGENT_NAME` environment variable (available in SubagentStop input as `agent_type`) to look up expected fields, rather than just the `AGENT_ARTIFACTS` dict.
3. When adding a new XML field: update all three layers in the same commit (agent template XML example, format-agent-decision.py field mapping, orchestrator parsing logic).
4. Add a PostToolUse validator hook or extend the existing validators to check XML structure against the schema registry.

**Detection:**
- Orchestrator always reports "verification passed" even when gaps exist
- Wave loop stalls because TaskUpdate never fires (missing `<task_id>` match)
- Build failures silently swallowed (missing `<build>` element in agent output)
- `format-agent-decision.py` silently ignores agents not in `AGENT_ARTIFACTS`

**Phase to address:** Phase 1 (schema registry and format-agent-decision.py enhancement) -- must be done BEFORE any agent XML extension work. This is the foundational pitfall that gates all other v1.1 work.

---

### NEW Pitfall 6: Dual XML Writer Problem (Agent + SubagentStop Hook Both Produce XML)

**What goes wrong:** The `format-agent-decision.py` SubagentStop hook produces XML, and the agent itself also produces XML in its conversational output. The orchestrator receives BOTH XML blocks and may parse the wrong one.

**Why it happens:** Per the official Claude Code documentation (code.claude.com/docs/en/hooks, SubagentStop section): SubagentStop hooks fire after the subagent finishes responding. The hook can inject content via stdout, but the agent's conversational output has already been captured. The hook's output is APPENDED to the agent's response, not a replacement.

**Concrete evidence:**
- `xml-rule.md.hbs` lines 98-107: "Agents MUST output `<agent_result>` XML themselves upon completion. The SubagentStop hook provides a backup signal, but agents should not depend on it."
- All v1.0 agent templates include inline XML examples instructing the agent to produce `<agent_result>` directly
- `format-agent-decision.py` also produces `<agent_result>` XML via stdout on line 169
- Result: orchestrator receives two `<agent_result>` blocks in the response

**Consequences:**
- Orchestrator's simple regex/string parsing grabs the FIRST `<agent_result>` (from the agent), which lacks v1.1 fields like `<supervision>` that only the hook produces
- Or orchestrator grabs the LAST one (from the hook), which uses hardcoded `AGENT_ARTIFACTS` and lacks agent-specific fields like `<gaps>` or `<build>`
- The v1.1 design adds MORE fields per agent, making the divergence between agent XML and hook XML larger

**Prevention:**
1. **Choose ONE XML generation strategy. Option A (recommended):** Agent templates are the sole XML source. Convert `format-agent-decision.py` from a generator to a pure validator that exits 2 with stderr feedback when XML is malformed or missing required fields. This aligns with xml-rule.md's stated intent.
2. If Option A: update `format-agent-decision.py` to parse the agent's output (from the SubagentStop input's transcript), validate it against the schema registry, and exit 0 silently if valid or exit 2 with feedback if invalid. Remove all XML generation code from the hook.
3. Update xml-rule.md to be unambiguous: "The agent MUST produce the complete `<agent_result>` XML. The SubagentStop hook VALIDATES it but NEVER generates it."
4. If the hook must still generate XML (e.g., for agents that crash without producing any output), use a DIFFERENT root element (e.g., `<hook_fallback_result>`) to avoid collision.

**Detection:**
- Search orchestrator responses for duplicate `<agent_result>` blocks
- Inconsistent field sets between the two XML blocks in the same response
- Agent's XML lacks `<supervision>` element that the hook adds; orchestrator behavior differs based on which XML block it parses first

**Phase to address:** Phase 1 -- decide the XML generation strategy before implementing any agent XML extensions. This is a prerequisite for Pitfall 5 prevention.

---

### NEW Pitfall 7: Handlebars Double-Escaping in Python Hook Templates

**What goes wrong:** Python hooks are generated from `.hbs` templates. When the template contains Python string literals with curly braces (JSON, f-strings, dict literals), Handlebars interprets `{` and `}` as template expressions. The generated Python code has mangled string content or silent template errors.

**Why it happens:** Handlebars `.hbs` templates use `{{ }}` for variable interpolation. Python uses `{}` for f-strings, dict literals, `.format()` calls, and JSON construction. In the existing codebase, hooks carefully avoid this -- existing hooks use `%s` formatting or explicit concatenation. But v1.1 hooks (especially `format-agent-decision.py` with schema-driven XML generation) will need more complex string construction involving XML element names derived from configuration dicts.

**Concrete evidence of current mitigation:**
- `format-agent-decision.py.hbs`: Uses `f"` f-strings but ONLY with simple variables like `{agent}`, `{status}` -- never with dict access or nested expressions. This works because Handlebars sees `{agent}` as a single-level expression that resolves to empty (the Python variable, not a Handlebars variable).
- `inject-change-context.py.hbs`: Avoids f-strings entirely; uses string concatenation and `Path()` operations.
- `register_change.py.hbs`: Uses `json.dumps()` for all JSON construction, avoiding literal braces.

**Why v1.1 is higher risk:**
- Adding `FIELD_SCHEMA` dict to `format-agent-decision.py` requires dict literals with nested dicts: `{"type": "list", "child": "gap", "attrs": ["criterion", "severity"]}` -- Handlebars will try to resolve `"criterion", "severity"` as expressions.
- Adding dynamic XML generation from schema requires f-strings with dict access: `f"<{field_name}>{value}</{field_name}>"` -- the `<` and `>` may interact with Handlebars helpers.

**Prevention:**
1. **Convention:** All Python hooks MUST use `json.dumps()` for dict/JSON construction, NEVER string templates with literal `{}`. All XML construction MUST use string concatenation or `%s` formatting, never f-strings.
2. For the `FIELD_SCHEMA` dict: define it as a JSON file loaded at runtime (`schema.json`), not as a Python literal in the `.hbs` template.
3. If a Python dict literal is unavoidable in `.hbs`: use Handlebars raw blocks `\{{` and `\}}` to escape, or use `{{{{raw}}}}...{{{{/raw}}}}` block.
4. Add a build-time validation: after `mvn clean install`, run `python3 -m py_compile` on all generated `.py` files in `target/classes/`.
5. Assign `judo-agent-documenter` skill to the agent that maintains hook templates (WIP #17).

**Detection:**
- `mvn clean install` succeeds but consumer project's Python hooks have `SyntaxError`
- Generated hook produces empty strings where field names should be
- Handlebars build warnings about "unknown helper" for Python variable names

**Phase to address:** Every phase that modifies `.hbs` files containing Python. Enforce as a development convention from Phase 1.

---

### Pitfall 8 (was v1.0 #5): Git Manager Agent Operates Without Branch Context

*[Retained from v1.0 -- renamed for consistency]*

**What goes wrong:**
The `judo-git-manager` agent (WIP #14) receives a file list and constructs a commit. But it must also validate branch policy before committing. The planned guard hook blocks commits to `develop`/`main`, but there are edge cases: (a) user is on a detached HEAD (no branch name), (b) branch was switched between task execution and git commit, (c) multiple apply sessions running simultaneously on different branches.

**How to avoid:**
1. Capture the branch name at apply-command start and pass it as context to git-manager.
2. Replace `git add -A` with explicit `git add <specific-files>` using the `files_touched` list.
3. Add pre-commit sanity check: staged files must only contain `files_touched` entries.
4. Handle detached HEAD: refuse to commit and ask user to checkout a branch.

**Phase to address:**
Git manager agent (WIP #14) implementation.

---

### Pitfall 9 (was v1.0 #6): Guard Hook Bypass via JSON Parse Failure

*[Retained from v1.0 -- still critical. Now applies to 7 guard hooks instead of 3.]*

**What goes wrong:**
All guard hooks contain fail-open JSON parsing: `except json.JSONDecodeError: allow_response()`. If the hook receives malformed JSON, it silently ALLOWS the tool call instead of blocking it. v1.1 adds 4 new guard hooks (model-designer-guard, git-manager-guard, proposal-writer-guard, backpropagator-guard, verifier-guard) that are already in the codebase -- all must be verified for fail-closed behavior.

**Concrete evidence:**
- `model-researcher-guard.py.hbs`: fail-open pattern exists
- `verifier-guard.py.hbs`, `proposal-writer-guard.py.hbs`, `backpropagator-guard.py.hbs`: already generated in the template -- must verify their error handling
- `hook-conventions.md.hbs` lines 9-26: explicitly states guards MUST fail closed -- "Guard hooks MUST fail closed. Any error during input parsing or validation MUST result in blocking the tool call."

**How to avoid:**
1. Guards must fail closed: `except JSONDecodeError: block_response("Guard received malformed input")`.
2. Audit ALL existing and new guard hooks against the convention in `hook-conventions.md.hbs`.
3. Use the `hook-conventions.md.hbs` document as the authoritative reference for all new hook development.

**Phase to address:**
Guard hook hardening -- should be addressed BEFORE deploying new guards. Every phase that adds a new guard.

---

## Moderate Pitfalls

### NEW Pitfall 10: Context Window Exhaustion from @-Path Injection Scaling

**What goes wrong:** The `inject-change-context.py` hook auto-injects `@path` references for ALL existing change context files into every Task prompt. As v1.1 adds more artifacts (verification.md, updated tasks.md with fix entries, build logs), the injected context grows beyond what subagents can process effectively.

**Why it happens:** The context injection hook (`inject-change-context.py` lines 25-34) has a hardcoded `CONTEXT_FILES` list that injects ALL existing files without filtering by agent role. The list currently has 8 entries. v1.1 must add `verification.md` (needed by backpropagator). Each `@path` reference causes Claude Code to read the entire file into the subagent's context.

**Concrete scale calculation:**
- 8 context files averaging 200 lines each = 1,600 lines of injected context per Task spawn
- Apply command with 10 tasks = 16,000 lines of context injection overhead
- With 3 retry cycles (each spawning verifier + backpropagator + fix tasks) = 30,000+ lines
- Subagent context window is shared with its own prompt, skill docs, and file reads

**Prevention:**
1. Add agent-type filtering to `inject-change-context.py` using `CLAUDE_AGENT_NAME` or parsing the Task prompt for agent name:
   ```python
   AGENT_CONTEXT = {
       "judo-model-researcher": ["description.md"],
       "judo-verifier": ["proposal.md", "tasks.md"],
       "judo-change-backpropagator": ["verification.md", "proposal.md", "tasks.md"],
       "judo-model-designer": ["proposal.md"],
       "judo-backend-developer": ["proposal.md"],
       "judo-frontend-developer": ["proposal.md"],
   }
   ```
2. Add a file size check: skip injection of files larger than 20KB with a warning to stderr.
3. Do NOT add `verification.md` to the global list -- add it only to the backpropagator's filtered context.
4. Never inject build logs via `@path` -- they are too large. Agents that need them use Read directly.

**Detection:**
- Agents produce lower-quality output (reasoning degraded by irrelevant context)
- Auto-compaction triggers during apply orchestrator execution
- Cost spikes from larger context windows per agent spawn

**Phase to address:** Phase 2 (when implementing apply orchestrator body). Must be addressed before the wave loop spawns many agents.

---

### NEW Pitfall 11: Orchestrator Prompt Bloat from XML Schema Documentation

**What goes wrong:** The apply command (`apply.md.hbs`) is already 735 lines. Adding per-agent XML parsing instructions for 10+ extensions (`<gaps>`, `<build>`, `<affected_models>`, `<new_tasks>`, `<test_results>`, `<commit>`, `<task_id>`, `<files_modified>`, `<proposal>`, `<domain>`) pushes it well over 1000 lines, degrading instruction-following accuracy.

**Why it happens:** The orchestrator sandbox pattern requires ALL routing logic as natural language instructions in the command prompt. Each XML extension adds schema documentation, parsing instructions, routing logic, and error handling. With 14 agents and 10+ XML extensions, the combinatorial documentation is massive.

**Prevention:**
1. **Extract schema documentation into a rule file** (`xml-schema-rule.md.hbs`) and reference it via `@.claude/rules/xml-schema-rule.md`. The rule is injected once, not duplicated across commands.
2. **Normalize agent output via the hook** so the orchestrator only needs to understand ONE format. Instead of each agent producing unique XML, the hook normalizes into a standard envelope. The orchestrator parses the envelope, not agent-specific formats.
3. **Keep apply.md.hbs under 500 lines** of actual instructions. Move step-specific details into referenced rules or skills.
4. **Reduce XML parsing burden:** Have agents produce a simple status line (`STATUS: complete TASK_ID: T3 GAPS: 0`) alongside verbose XML. Orchestrator routes on the status line; detailed XML is for downstream consumers (verifier, backpropagator).

**Detection:**
- Orchestrator misroutes agent results (treats failure as success)
- Orchestrator follows early-prompt instructions correctly but degrades for later steps
- Apply command hits max turns due to excessive prompt processing overhead

**Phase to address:** Phase 2 (when building apply command body). Structure from the start to be concise.

---

### NEW Pitfall 12: Hook Argument Passing for Per-Agent --output-fields

**What goes wrong:** The plan to add `--output-fields` to `format-agent-decision.py` requires passing a per-agent field list. But Claude Code hook commands are simple shell strings defined in agent frontmatter -- the same command runs for all agents that register it.

**Why it happens:** Agent frontmatter defines hooks as fixed command strings:
```yaml
SubagentStop:
  - hooks:
      - type: command
        command: python3 "$CLAUDE_PROJECT_DIR/.claude/hooks/judospec/decisions/format-agent-decision.py"
```
To pass `--output-fields "agent,status,gaps"` per agent, the command would need to differ per agent. Currently ALL agents use the SAME hook command.

**Prevention (recommended approach):**
Use the `agent_type` field from SubagentStop hook input JSON (confirmed in official docs: SubagentStop receives `agent_id` and `agent_type`) to look up per-agent fields inside the hook:
```python
agent_name = input_data.get("agent_type", "unknown")
output_fields = AGENT_OUTPUT_FIELDS.get(agent_name, DEFAULT_FIELDS)
```
This avoids needing to pass arguments via the command string. The field registry lives inside the hook script or in a loaded JSON/YAML file.

**Alternative:** Generate per-agent hook commands using Handlebars conditionals. This is fragile and creates N separate command strings instead of one.

**Detection:**
- All agents produce identical XML fields regardless of role
- Hook ignores `--output-fields` because it was never passed
- `agent_type` in SubagentStop input does not match `AGENT_OUTPUT_FIELDS` keys

**Phase to address:** Phase 1 (when enhancing format-agent-decision.py).

---

### NEW Pitfall 13: Stale @-Path References After Artifact Structure Changes

**What goes wrong:** The context injection hook constructs `@path` references from a hardcoded `CONTEXT_FILES` list. When v1.1 adds new artifacts (verification.md) or changes paths, the hook injects references to files that do not exist, or misses files the agent needs.

**Why it happens:** `inject-change-context.py` lines 25-34 has a static list:
```python
CONTEXT_FILES = [
    "description.md", "research.md", "research/model.md",
    "research/backend.md", "research/frontend.md",
    "proposal.md", "tasks.md", "spec.md",
]
```
There is no `verification.md` (needed by backpropagator). Adding it requires updating this list AND implementing the agent-type filtering from Pitfall 10.

**Prevention:**
1. Add `verification.md` to `CONTEXT_FILES` but only inject it for agents that need it (Pitfall 10 filtering).
2. When changing artifact paths, update BOTH the producing agent's guard hook and the context injection hook in the same commit.
3. Never add build logs (`logs/build.log`) to context injection -- too large.
4. The hook already checks `full_path.exists() and full_path.stat().st_size > 0` (line 109) before injecting, so missing files are silently skipped. But this means the backpropagator silently receives no verification context if verification.md is not listed.

**Phase to address:** Phase 2 (when verification.md becomes a real artifact).

---

### NEW Pitfall 14: Model Tier Propagation is a Build-Time Decision, Not Runtime

**What goes wrong:** The plan to propagate model tiers from `settings.json` into agent frontmatter (e.g., `model: opus` for critical agents) cannot work at runtime. Agent frontmatter `model:` field is set at template generation time (Maven build), while settings.json is a runtime file in the consumer project.

**Why it happens:** Agent `.md.hbs` templates generate agent definition files. The `model:` field in YAML frontmatter is static:
```yaml
model: sonnet   # hardcoded in judo-verifier.md.hbs
model: inherit  # hardcoded in judo-model-designer.md.hbs
model: haiku    # hardcoded in judo-git-manager.md.hbs
```
Settings.json model tier preferences exist only at runtime. No hook mechanism can change the `model:` field after agent spawning -- SubagentStart hooks can add `additionalContext` but cannot modify the model parameter.

**Prevention:**
1. **Accept model tiers as build-time decisions.** Document that changing agent models requires modifying templates and rebuilding.
2. **Alternative:** Use Handlebars conditionals with build-time variables:
   ```handlebars
   model: {{#if modelTierCritical}}{{modelTierCritical}}{{else}}sonnet{{/if}}
   ```
   This requires Maven build configuration to pass model tier variables.
3. Do NOT build runtime model tier switching infrastructure -- the ROI is poor and the mechanism does not exist in Claude Code's agent system.

**Detection:**
- `settings.json` has model tier overrides but `claude --debug` shows agents running with hardcoded models
- No error or warning -- purely silent mismatch

**Phase to address:** Phase 4 or later. Document the limitation clearly. This is not a blocker.

---

### NEW Pitfall 15: Breaking Changes to Downstream Consumers via Template Regeneration

**What goes wrong:** This is a template repository. Changes to `.hbs` files affect ALL consumer projects on regeneration. v1.1 changes to settings.json schema, format-agent-decision.py, agent templates, and guard hooks can break consumers who have not updated.

**Why it happens:** Template regeneration overwrites generated files:
- `settings.json.hbs` changes (new fields) cause hooks expecting old schema to fail
- `format-agent-decision.py.hbs` changes (new behavior) alter XML output for existing workflows
- Agent `.md.hbs` changes (new XML fields) cause orchestrators to parse unexpected elements
- New template registrations in `fullstack-project.yaml` generate files that did not exist before

**Prevention:**
1. **Schema evolution rule:** settings.json changes MUST be backward-compatible. New fields MUST have defaults. Access via `.get("field", default)`, never `["field"]`.
2. **Additive-only XML changes:** New XML fields MUST be optional. Orchestrator parsing MUST handle their absence gracefully (check element existence before accessing).
3. **Version header:** Add `schema_version` to settings.json so hooks can detect mismatches.
4. **Test with consumer project:** After modifying templates, regenerate a real consumer and verify it works without manual intervention.
5. Load settings with defaults merged in `load_settings()` (in `judospec_registry.py`), not raw JSON.

**Detection:**
- Consumer CI breaks after template version update
- `json.JSONDecodeError` or `KeyError` in hooks after regeneration
- New agent files appear in consumer project that are not registered in their workflow

**Phase to address:** Every phase. Cross-cutting concern.

---

### Pitfall 16: Parallel File Conflict Between Backpropagator and Tasks.md

**What goes wrong:** The backpropagator writes to `tasks.md` (adding fix tasks) while the orchestrator also updates `tasks.md` via inline Python (adding `status: completed` lines). If these happen in rapid succession, one write stomps the other.

**Why it happens:** The apply orchestrator's dual-write pattern (Step 5e) and the backpropagator (Step 8) both read-modify-write the entire `tasks.md` file. No locking mechanism exists.

**Prevention:**
1. **Temporal separation:** The backpropagator runs AFTER the wave loop completes and BEFORE the next wave starts. Ensure the orchestrator does NOT update tasks.md during backpropagation.
2. **Better approach:** Move task status tracking to the SQLite registry. Tasks.md becomes read-only after proposal phase. Status lives in registry only.
3. The backpropagator should APPEND to tasks.md (not read-modify-write), using `open(file, 'a')`.

**Phase to address:** Phase 3 (when implementing verify + fix loop).

---

### NEW Pitfall 17: Guard Hook Write Path Drift with New Agents

**What goes wrong:** Each agent has a guard hook restricting Write to specific paths. When v1.1 adds new writable artifacts or renames paths, guards block the write and agents fail.

**Why it happens:** Guard hooks enforce path suffixes. Example from `verifier-guard.py`: `if not file_path.endswith("verification.md"): block_response(...)`. If a v1.1 change introduces a new file (e.g., `fix-log.md` for retry tracking), the guard blocks it.

**Prevention:**
1. Guard hook + agent template MUST be updated together in the same commit.
2. Use pattern-based matching where possible: `endswith("proposal.md") or endswith("tasks.md") or "/specs/" in file_path`.
3. Document allowed write paths in the agent template itself (already done for most agents -- verify for new agents).

**Phase to address:** Every phase that adds new agents or changes agent artifacts.

---

## Minor Pitfalls

### NEW Pitfall 18: AGENTS.md.hbs Meta-Agent Scope Creep

**What goes wrong:** Making AGENTS.md.hbs a "meta-agent entry point" risks it becoming a catch-all prompt for routing, documentation, constraints, and workflow guidance.

**Prevention:**
1. Keep AGENTS.md focused on delegation routing: "When you need X, use agent Y."
2. Move workflow guidance to `judospec:help` command.
3. Move constraint enforcement to guard hooks.
4. Add v1.1 agents to the delegation table but do NOT embed XML schema docs.

**Phase to address:** Phase 4 (when updating AGENTS.md.hbs).

---

### NEW Pitfall 19: Hook Execution Order When Multiple PostToolUse Hooks Fire

**What goes wrong:** Per official Claude Code docs, "All matching hooks run in parallel." When an agent writes a file, multiple PostToolUse hooks fire simultaneously: `track_files.py`, domain-specific validator, and potentially a new XML validator. Exit 2 from a validator does NOT prevent tracking from recording the intermediate write.

**Prevention:**
1. Accept that tracking hooks record intermediate writes. The registry's `files_touched` handles duplicates.
2. Validators should not depend on tracking hooks having run first.
3. If a validator rejects output (exit 2), the agent rewrites, triggering PostToolUse again with correct content.

**Phase to address:** Not a blocker. Document for future hook developers.

---

### NEW Pitfall 20: E2E Testing Timing Issues in CI

**What goes wrong:** The `judo-e2e-testing` agent spawns Playwright tests against a running application. In CI, the application may not be started, causing flaky failures.

**Prevention:**
1. Add health check wait loop before test execution.
2. Include `<environment>` metadata in e2e test result XML.
3. Keep e2e testing as a Phase 5+ feature.

**Phase to address:** Phase 5.

---

## Technical Debt Patterns

| Shortcut | Immediate Benefit | Long-term Cost | When Acceptable |
|----------|-------------------|----------------|-----------------|
| Creating all tasks upfront via TaskCreate | Simpler orchestrator loop | Zombie tasks on failure, context exhaustion | Only for <5 tasks with no dependency chains |
| Using `git add -A` in auto-commit | No file tracking needed | Commits unrelated files, secrets, IDE configs | Never |
| Same context injection for all agents | One hook serves all | Context bloat, irrelevant data in agent window | Only during research phase |
| Failing open on JSON parse in guards | Agents never blocked by infra | Security bypass on corrupted input | Only for non-security hooks |
| Both agent AND hook generating XML | Redundancy as safety net | Dual-writer conflict, unpredictable parsing | Never -- choose one strategy |
| Embedding FIELD_SCHEMA as Python dict in .hbs | No external file dependency | Handlebars escaping hell for nested dicts | Never -- load from JSON at runtime |
| Adding all v1.1 XML fields to every agent at once | "Complete" schema from day 1 | 14 agents x 3 layers = 42 coordinated changes | Never -- add fields agent-by-agent, starting with blockers (verifier, model-designer) |

## Integration Gotchas

| Integration | Common Mistake | Correct Approach |
|-------------|----------------|------------------|
| Task tool + context injection hook | Assuming injection always finds active change | Orchestrator must verify injection via `INJECTION_MARKER`; if missing, manually construct `@` refs |
| Subagent + guard hook | Guard matcher `"Write"` misses `Edit` tool | Matcher must be `"Write\|Edit"` for write-restriction guards |
| TaskCreate + blockedBy | Using tasks.md IDs directly as blockedBy | Maintain ID remapping table: tasks.md IDs -> TaskCreate-returned IDs |
| SubagentStop + format-agent-decision | Adding new agent but not to `AGENT_ARTIFACTS` | Every new agent must be registered in the hook's registry |
| Stop hook + retry prevention | Using `decision: "block"` without checking `stop_hook_active` | Always check `stop_hook_active` to prevent infinite loops |
| Agent XML + hook XML | Both producing `<agent_result>` independently | Choose one XML generation strategy (agent OR hook, not both) |
| Per-agent --output-fields + hook command | Trying to pass fields via command-line args | Use `agent_type` from SubagentStop input to look up fields internally |
| v1.1 XML extensions + orchestrator parsing | Adding XML field to design.md but not to agent template | All three layers (agent template, hook registry, orchestrator parsing) must be updated together |
| settings.json new fields + consumer hooks | Adding required field without default | Always use `.get("field", default_value)` for backward compatibility |
| Handlebars .hbs + Python curly braces | Using f-strings or dict literals in .hbs | Use json.dumps(), %s formatting, or string concatenation; never literal {} |

## Performance Traps

| Trap | Symptoms | Prevention | When It Breaks |
|------|----------|------------|----------------|
| SQLite registry with parallel writes | "database is locked" warnings | Limit concurrent writers; use WAL mode | >5 simultaneous write-tracking hooks |
| Auto-injecting all context files | Context compaction during apply | Selective injection by agent type | >5 files totaling >2000 lines; or >8 Task spawns |
| Running model finalize per task | 5-10 min per cycle, 30+ min total | Single finalize after ALL model tasks | Always -- even 2 cycles is 10 min wasted |
| Accumulating XML in orchestrator | Context fills, loses earlier state | Agent results <10 lines; discard verbose output | >8 agent results in single apply session |
| track_files.py opening DB per write | 50ms overhead per connection | Connection pooling or batch mode | >20 writes in rapid succession |
| Adding 10+ XML fields to every agent | Schema bloat, agent token overhead | Start with 2 blocking agents (verifier, model-designer), defer rest | Always -- incremental addition is safer |

## Security Mistakes

| Mistake | Risk | Prevention |
|---------|------|------------|
| Guard hooks fail open on JSON parse | Agent bypasses restrictions | Fail closed per hook-conventions.md |
| `change_id` accepted without validation | Shell injection, SQL injection | Validate against `^[a-zA-Z0-9][a-zA-Z0-9_-]{0,49}$` |
| `git add -A` stages secrets | `.env`, credentials committed | Explicit `git add <files>` from `files_touched` |
| Subagent inherits filesystem access | Agents write outside their domain | Guard hooks enforce path restrictions |
| PreToolUse cannot block @-injection | Malicious content in subagent prompts | Validate injected paths within `judospec/` |

## "Looks Done But Isn't" Checklist

- [ ] **XML schema registry exists:** AGENT_ARTIFACTS dict is updated but there is no single source of truth for per-agent OUTPUT FIELDS. Verify: each agent's template XML matches the orchestrator's parsing expectations AND the hook's field registry.
- [ ] **format-agent-decision.py validates, not generates:** The hook still generates XML on its own. Verify: comment out the hook and confirm agents still produce correct XML independently.
- [ ] **Context injection is agent-aware:** inject-change-context.py injects ALL files for ALL agents. Verify: model-designer does NOT receive frontend research files.
- [ ] **Verifier produces `<gaps>` XML:** Agent template still shows the old XML block without `<gaps>`. Verify: verification failure produces parseable `<gaps>` elements in orchestrator output.
- [ ] **Model-designer produces `<task_id>` XML:** Agent template has zero XML output defined. Verify: wave loop receives `<task_id>` and maps it to TaskUpdate correctly.
- [ ] **Guard hooks fail closed:** All guards tested with malformed JSON input. Verify: send truncated JSON and confirm blocking.
- [ ] **Settings.json is backward-compatible:** New fields have defaults. Verify: run v1.1 hooks against v1.0 settings.json without errors.
- [ ] **Python hooks compile after generation:** Generated `.py` files pass `python3 -m py_compile`. Verify: build includes compilation check.

## Recovery Strategies

| Pitfall | Recovery Cost | Recovery Steps |
|---------|---------------|----------------|
| Zombie tasks (wave deadlock) | LOW | TaskList + TaskUpdate to unblock; or /judospec:resume |
| Model finalize ran too early | MEDIUM | judo_cli discard --force; re-execute model tasks |
| Verification infinite retry | LOW | Set supervision_level: 3; fix manually |
| File conflicts from parallel agents | HIGH | git diff + manual merge |
| Schema-agent XML mismatch | MEDIUM | Update agent template XML to match orchestrator expectations; rebuild template; regenerate consumer |
| Dual XML writer confusion | LOW | Decide strategy (agent-only or hook-only); update the loser to match |
| Handlebars escaping error | LOW | Fix .hbs source; mvn clean install; regenerate |
| Context exhaustion | MEDIUM | /compact; reduce artifacts; /judospec:resume |
| Consumer project broken after regen | MEDIUM | Check settings.json defaults; verify hook error handling; rollback to previous template version |

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| #5 Schema-agent XML mismatch | Phase 1 (schema registry) | Each agent template XML matches orchestrator parsing |
| #6 Dual XML writer | Phase 1 (strategy decision) | Only one XML source per agent response |
| #7 Handlebars escaping | Every phase (convention) | Generated Python compiles without errors |
| #12 Hook arg passing | Phase 1 (use agent_type env var) | Per-agent fields resolve correctly in hook |
| #1 Zombie tasks | Phase 2 (apply wave loop) | Failing task cascades to dependents |
| #2 Model finalize timing | Phase 2 (apply + finalize) | Finalize runs exactly once after all model tasks |
| #10 Context exhaustion | Phase 2 (selective injection) | Agent receives only role-relevant context files |
| #11 Prompt bloat | Phase 2 (apply structure) | apply.md under 500 lines |
| #3 Infinite retry | Phase 3 (verify + fix loop) | Max 3 retries with different approaches each time |
| #16 Tasks.md conflict | Phase 3 (backpropagation) | Temporal separation enforced |
| #4 File conflicts | Phase 3 (parallel agents) | File ownership by agent type |
| #14 Model tier propagation | Phase 4 (documentation) | Document as build-time decision |
| #18 AGENTS.md scope | Phase 4 (meta-agent) | AGENTS.md is routing-only |
| #15 Consumer breaks | Every phase | Test with consumer project after each change |
| #9 Guard bypass | Every phase | All guards fail closed on parse error |

---

## Sources

- [Claude Code Hooks Reference](https://code.claude.com/docs/en/hooks) -- official documentation for hook events, SubagentStop behavior, PreToolUse updatedInput, exit code semantics, hook execution order (HIGH confidence)
- [Claude Code Hook Production Patterns](https://www.marc0.dev/en/blog/claude-code-hooks-production-patterns-async-setup-guide-1770480024093) -- SubagentStop limitations and async hook constraints (MEDIUM confidence)
- [Claude Code Sub-Agents: Parallel vs Sequential Patterns](https://claudefa.st/blog/guide/agents/sub-agent-best-practices) -- context management patterns for multi-agent orchestration (MEDIUM confidence)
- [Multi-agent orchestration for Claude Code](https://shipyard.build/blog/claude-code-multi-agent/) -- orchestrator pattern pitfalls and schema management (MEDIUM confidence)
- [Claude Code Swarm Orchestration](https://gist.github.com/kieranklaassen/4f2aba89594a4aea4ad64d753984b2ea) -- Task system limitations and dependency management (MEDIUM confidence)
- [Claude Code Agentic Loop Detection](https://github.com/anthropics/claude-code/issues/4277) -- infinite loop detection patterns (HIGH confidence)
- Codebase evidence: `openspec/state.md`, `openspec/changes/xml-schema-additions/design.md` + 14 per-agent design documents, `format-agent-decision.py.hbs`, `inject-change-context.py.hbs`, all agent `.md.hbs` templates, all guard/validator hook `.py.hbs` templates, `hook-conventions.md.hbs`, `xml-rule.md.hbs`, `settings.json.hbs`, `apply.md.hbs`, `research.md.hbs` -- direct analysis of existing implementation (HIGH confidence)

---
*Pitfalls research for: JUDOSPEC v1.1 schema-driven intelligence additions to existing pipeline*
*Original v1.0 research: 2026-02-10*
*v1.1 update: 2026-02-12*
