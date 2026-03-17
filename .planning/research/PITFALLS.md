# Domain Pitfalls: v2.0 Blueprint Catalog Integration

**Domain:** Adding judo-blueprint catalog access (model blueprints + best practices) to an existing JUDOSPEC agent pipeline
**Researched:** 2026-03-05
**Confidence:** HIGH (codebase evidence from 20+ source files, existing guard/hook patterns, pipeline architecture analysis)

> **Scope:** This document covers pitfalls specific to ADDING blueprint catalog integration to the existing v1.2 pipeline. The v1.0/v1.1/v1.2 pitfalls (wave deadlock, model finalize timing, verify-fix spirals, guard gaps, XML schema drift) remain valid in the existing PITFALLS archive. This document focuses exclusively on new risks introduced by v2.0.

---

## Critical Pitfalls

Mistakes that cause pipeline failures, context window exhaustion, or broken guard enforcement.

### Pitfall 1: Context Window Overflow from Catalog Content Injection

**What goes wrong:**
The proposal-writer receives blueprint and best-practice content embedded in its Task prompt. With 78 model blueprints and 222 best practices (300 entries total), listing all entries is approximately 15KB. But when the proposal-writer fetches 10+ full entries (each 2-5KB with creation mutations, detection queries, naming conventions, code examples), the injected content alone reaches 30-50KB. Combined with the existing context the proposal-writer already receives (description.md, research.md, research/model.md, research/backend.md, research/frontend.md, design.md -- often 20-40KB total), the agent's effective context consumption approaches or exceeds the point where output quality degrades. The proposal-writer starts truncating task descriptions, dropping acceptance criteria scenarios, or losing track of its own Gap Marker Protocol.

**Why it happens:**
The proposal-writer is already the most context-heavy agent in the pipeline. It reads 6 context files via `context_files.py`, follows complex multi-mode dispatch logic (create/revise/gap-analysis/finalization), and produces structured YAML tasks with precise dependency wiring. Adding catalog content on top of this creates a "context budget collision" -- the catalog knowledge competes with existing research artifacts for the same finite attention window. Unlike RAG systems that retrieve-then-discard, the proposal-writer needs ALL its context simultaneously: research findings (to know what entities exist), catalog blueprints (to know how to create them), best practices (to know conventions), AND its own output format rules (to produce valid YAML tasks).

**Consequences:**
- Proposal-writer silently drops acceptance criteria or omits T-VERIFY-MODEL sentinel wiring
- Task descriptions become vague ("implement the entity" instead of concrete mutation sequences)
- Gap Marker Protocol violations: the agent assumes instead of inserting `<!-- GAP: -->` markers because it "forgot" the protocol under context pressure
- Backpropagation loops increase because vague tasks produce incomplete implementations

**Prevention:**
1. **Two-phase catalog query: list-then-get.** First call lists relevant blueprint/practice IDs + one-line summaries (compact, ~15KB max). Proposal-writer selects specific entries. Second call retrieves only selected entries (3-8 entries, ~10-20KB). Never load the full catalog into a single prompt.
2. **Token budget ceiling.** The query script should accept a `--max-entries N` flag (default: 8) that hard-caps how many full entries are returned. If more than N match, return the top N by relevance with a note about omitted matches.
3. **Catalog content goes AFTER research context, BEFORE output rules.** Position matters: if the agent truncates internally, better to lose a low-relevance blueprint than the YAML task schema or Gap Marker Protocol.
4. **Test with a worst-case change.** A change touching 5+ entities across model/backend/frontend, where each entity maps to a different blueprint, is the stress test. If the proposal-writer produces valid tasks.md with correct T-VERIFY-MODEL wiring in this scenario, the context budget is adequate.

**Detection:**
- Proposal-writer output missing `T-VERIFY-MODEL` sentinel when model tasks exist (most reliable indicator of context overflow)
- Tasks.md with `blockedBy: []` on code tasks that should depend on T-VERIFY-MODEL
- Acceptance criteria with zero `#### Scenario:` blocks (format degradation)
- Backpropagation count exceeding 2 iterations on changes where catalog content was injected

**Phase recommendation:** Address in the catalog query script design phase. The script's `--max-entries` ceiling and two-phase flow are the primary defense. The proposal-writer template changes should be minimal (just "query the catalog" instructions) -- the script does the heavy lifting.

---

### Pitfall 2: Proposal-Writer Guard Does Not Allow Bash -- Catalog Queries Blocked

**What goes wrong:**
The proposal-writer agent needs to run Bash commands to query the judo-blueprint catalog (e.g., `python3 .claude/scripts/query_blueprint.py --list --domain model`). But the proposal-writer's `allowed-tools` list is `Read, Write, Grep, Glob, AskUserQuestion` -- Bash is NOT included. Even if Bash were added to the tools list, the proposal-writer guard (`proposal_writer_guard.py`) has a fail-closed default that blocks all unknown tools. The guard only handles Read, Grep, Write, and Glob explicitly. Any Bash call would hit the final `block_response("Unknown tool '{tool_name}'...")` line.

**Why it happens:**
The proposal-writer was designed as a "planning-only" agent that reads research artifacts and writes proposals. It explicitly does NOT execute commands -- that is the orchestrator's job. The guard enforces this boundary. Adding catalog queries breaks this assumption because the catalog is a local data source that requires script execution to query.

**Consequences:**
- If Bash is added to proposal-writer tools without updating the guard: every Bash call is blocked with `Unknown tool 'Bash' not allowed for judo-proposal-writer`
- If Bash is added to the guard with a whitelist: the guard must validate the specific Python script being called, not just "allow all Bash"
- If the guard allows arbitrary Bash: the proposal-writer's sandbox is compromised -- it could read .model files via `cat`, write arbitrary files, or run builds

**Prevention:**
Two viable approaches, choose one:

**Option A (Preferred): Orchestrator queries catalog, injects results into Task prompt.**
The proposal command (`proposal.md.hbs`) runs the catalog query script via Bash (which the command-level guard already allows), then includes the results in the Task prompt sent to the proposal-writer. This preserves the proposal-writer's "no Bash" boundary entirely. The proposal-writer receives catalog content as text in its prompt, like it receives research artifacts today.

**Option B: Add Bash to proposal-writer with strict whitelist guard.**
Add `Bash` to the proposal-writer's tools list. Update `proposal_writer_guard.py` to handle Bash with a whitelist restricted to catalog query commands only (e.g., `python3 .claude/scripts/query_blueprint.py`). Reject all other Bash commands. This is more complex and creates a new attack surface.

**Detection:**
- Test the proposal command with a change that has relevant blueprints. If the proposal contains no blueprint references, the query is being silently blocked.
- Check for `<denial>` XML in proposal command output logs -- indicates a guard blocked a tool call.

**Phase recommendation:** Design decision required in Phase 1 (architecture). Option A is simpler and preserves existing security boundaries. Option B is only justified if the orchestrator cannot determine relevance (i.e., the proposal-writer must iterate on catalog queries based on its own analysis).

---

### Pitfall 3: Git Clone Fails Silently in CI/Local -- Pipeline Proceeds Without Catalog

**What goes wrong:**
The `git clone` of judo-blueprint to `.claude/judo-blueprint/` fails (network timeout, SSH key missing, repository access denied, disk full, git not installed in CI container), but the pipeline continues without catalog data. The proposal-writer produces proposals without blueprint knowledge, and nobody notices until the implementations lack domain-specific mutations, naming conventions, or best practices.

**Why it happens:**
The clone is a "nice to have" enhancement -- the pipeline worked without it for v1.0-v1.2. If the clone step fails and the error is caught but treated as non-fatal ("catalog unavailable, continuing without blueprints"), the proposal-writer simply does not get catalog context. Since the proposal-writer already produces valid proposals without catalog data, the output looks correct -- just suboptimal. There is no explicit signal that catalog enrichment was skipped.

**Consequences:**
- Proposals missing model creation mutations that blueprints would have provided
- Developer agents implementing entities from scratch instead of following established patterns
- Best practices (naming conventions, interceptor patterns, frontend component structures) not embedded in task descriptions
- Silent quality regression that is only visible in code review, not in pipeline status

**Prevention:**
1. **Clone must happen BEFORE the pipeline entry point, not during it.** The research command or a dedicated `/judospec:config` step should ensure the catalog is present. Do not clone during `/judospec:proposal` execution -- too late, too many failure modes.
2. **Explicit catalog-available flag.** After successful clone, write a marker file (e.g., `.claude/judo-blueprint/.catalog-ready`). The query script checks for this marker before querying. If missing, it returns a structured error (not empty results).
3. **Clone error categories and recovery:**
   - Network failure: retry once with 30s timeout, then warn user
   - SSH key missing: detect `Permission denied (publickey)` and suggest HTTPS alternative
   - Repository not found: detect `Repository not found` and suggest checking the URL in settings
   - Disk space: detect `No space left on device` and report
   - Git not installed: detect `command not found` and report
4. **Proposal command should report catalog status in its completion summary.** Add a line: `Catalog: enriched (12 blueprints matched)` or `Catalog: unavailable (clone failed -- see /judospec:config)`. This makes the absence visible.

**Detection:**
- Proposal.md missing `## Blueprint References` section (if that section is part of the v2.0 proposal format)
- Task descriptions without creation mutation details (e.g., "Create Customer entity" without specifying the judo-cli command sequence)
- `/judospec:config` showing catalog status as "not cloned" or "stale"

**Phase recommendation:** Clone automation should be in Phase 1 (foundation). The query script and proposal-writer integration should assume the catalog is present and error clearly when it is not.

---

### Pitfall 4: Stale Catalog Data -- Blueprint Repository Updates Not Reflected

**What goes wrong:**
The judo-blueprint repository is cloned once to `.claude/judo-blueprint/` and persists across sessions, changes, and potentially weeks. The upstream repository adds new blueprints, updates best practices, or fixes incorrect mutation sequences. The local clone has stale data. Proposals reference blueprints that no longer exist, use deprecated naming conventions, or miss new entity patterns added since the clone.

**Why it happens:**
Git clone creates a point-in-time snapshot. Unlike `context_files.py` which reads live files on every dispatch, the cloned catalog is static. There is no mechanism to detect that the upstream has changed. The `.claude/judo-blueprint/` directory is not in the project's `.gitignore` (or is it?), so it might even get committed accidentally, creating a stale frozen snapshot in the repository itself.

**Consequences:**
- Model creation mutations that fail because the CLI API changed in a newer judo-blueprint version
- Naming conventions that contradict updated best practices
- Missing blueprints for newly supported entity types
- False confidence -- the proposal says "following blueprint pattern X" but the actual implementation uses an outdated version of pattern X

**Prevention:**
1. **`git pull` before every query session, not just clone-if-missing.** The query script or a wrapper should run `git -C .claude/judo-blueprint/ pull --ff-only` before returning results. If the pull fails (network), use the existing clone but log a warning.
2. **Freshness marker.** After successful pull, write a timestamp to `.claude/judo-blueprint/.last-updated`. The query script checks this: if older than 24 hours, attempt a pull. If older than 7 days, emit a warning in the query response.
3. **Add `.claude/judo-blueprint/` to `.gitignore`** (or `.generator-ignore` in JUDO context). This directory must NEVER be committed. It is a local cache, not project source.
4. **Version pinning option in settings.json.** Allow `blueprint_version: "v1.2.0"` to pin to a specific tag. When set, the clone checks out that tag instead of main/HEAD. This gives deterministic results at the cost of freshness.

**Detection:**
- `.claude/judo-blueprint/.last-updated` timestamp older than 7 days
- Proposals referencing blueprint names that do not exist in the current judo-blueprint repository
- Build failures caused by CLI mutations that worked in an older catalog version

**Phase recommendation:** Freshness strategy should be designed in Phase 1 alongside the clone automation. The pull-before-query approach is simplest. Version pinning is a future enhancement.

---

## Moderate Pitfalls

Mistakes that cause rework or degraded quality but do not break the pipeline.

### Pitfall 5: Proposal-Writer Complexity Explosion -- Too Many Modes

**What goes wrong:**
The proposal-writer already has 4 distinct modes: create, revise, category-gap-analysis, and finalization-with-self-answers. Adding catalog query logic introduces a 5th dimension of complexity: "should I query the catalog for this task?" The agent's template (already 509 lines of markdown) grows to 600+ lines. The agent starts confusing its modes -- querying the catalog during gap analysis (wasting tokens), embedding blueprints during finalization (context collision with self-answer logic), or ignoring blueprints during create mode because it ran out of attention.

**Why it happens:**
The proposal-writer is the most complex agent in the pipeline. Its template includes: Gap Marker Protocol (21 rules), Custom Implementation Boundary (table + rules), Proposal Format (structured sections), Tasks Format (YAML schema), Task Chaining Rules (sequential chains, T-VERIFY-MODEL wiring), External Developer Tasks (gate rule), Category Gap Analysis Mode (with deep-dive, convergence, self-answer), and Output Schema (6 different XML examples). Adding catalog integration means adding: when to query, how to interpret results, how to embed in proposals, how to embed in tasks. Each "how" interacts with every existing mode.

**Prevention:**
1. **Catalog integration should be invisible to the proposal-writer's mode logic.** The proposal-writer should receive catalog content as pre-resolved context in its prompt (injected by the orchestrator), not as a tool it calls. This way, create/revise/gap-analysis/finalization modes all just "see" enriched research context -- they do not need new conditional logic.
2. **If the proposal-writer must call a catalog tool:** isolate the catalog instructions in a single, clearly delimited section ("## Blueprint Catalog" with its own subsection). Do NOT interleave catalog logic into existing mode sections.
3. **Cap the template growth.** If the proposal-writer template exceeds 600 lines after catalog integration, extract shared rules to a separate `.claude/rules/catalog-rule.md` and include via `@` reference. This keeps the template scannable and reduces context competition with the agent's core instructions.
4. **No new modes.** Catalog integration should NOT create a new mode. It should be an enrichment step within the existing create mode only. Gap analysis and finalization do not need catalog access.

**Detection:**
- Proposal-writer template exceeding 600 lines
- New `**MODE: Catalog**` or similar mode marker appearing in the template
- Catalog queries happening during gap-analysis or finalization dispatches (visible in TaskList output)

---

### Pitfall 6: Query Script Returns Zero Matches -- Proposal Writer Gets Useless Empty Block

**What goes wrong:**
The catalog query script is called with a change description, but the matching logic is too strict (exact keyword match, case-sensitive, no fuzzy matching). It returns zero blueprints and zero best practices. The proposal-writer receives an empty catalog block: `## Blueprint Context\n\nNo relevant blueprints found.` This is worse than no catalog block at all -- it consumes prompt space and signals "nothing relevant" when the real problem is poor matching.

**Why it happens:**
The catalog has specific entry names ("CustomerTransferObject", "OrderLineItem", "MasterDetailLayout") while the change description uses natural language ("customer management with orders"). Simple substring or keyword matching fails because the vocabulary does not overlap. The query script needs semantic matching (entity name extraction, domain keyword expansion) or it will miss obvious matches.

**Prevention:**
1. **Match on multiple fields.** Each catalog entry should have: name, tags/keywords, description, domain. The query script should match against ALL of these, not just the entry name.
2. **Case-insensitive, stemmed matching.** "customer" should match "Customer", "customers", "CustomerEntity".
3. **Domain-based pre-filtering.** If the change has research/model.md mentioning "Customer" and "Order" entities, use those entity names as query terms (not just the change description text).
4. **Fallback to domain-level matches.** If exact entity matching returns 0 results, fall back to domain-level matches ("model blueprints for entity creation", "backend best practices for interceptors"). Some generic guidance is better than nothing.
5. **Return match confidence.** Each returned entry should have a relevance score. The proposal-writer can then weight high-confidence matches heavily and treat low-confidence matches as "consider if relevant."

**Detection:**
- Catalog query returning 0 results for changes that obviously involve model entities
- Proposal-writer consistently ignoring the catalog section (treating "no results" as normal)

---

### Pitfall 7: Template Registration Gap -- New .hbs Files Not in fullstack-project.yaml

**What goes wrong:**
New template files are created (e.g., `query_blueprint.py.hbs`, `catalog-rule.md.hbs`) but not registered in `fullstack-project.yaml`. The `mvn clean install` build succeeds (Handlebars does not validate the registry), but the consumer project's generated output is missing the new files. The JUDOSPEC pipeline tries to call `python3 .claude/scripts/query_blueprint.py` but the script does not exist in the generated project. The command fails with `FileNotFoundError`, which the command-level guard does not catch (it only checks for judo.sh in Bash commands).

**Why it happens:**
The fullstack-project.yaml registration is a manual step that is easy to forget. Unlike agents and hooks (which are referenced by file path in the YAML and break visibly if missing), scripts and rules are referenced indirectly via Bash commands or `@` references in agent templates. A missing script only fails at runtime in the consumer project, not during template build.

**Consequences:**
- Consumer project builds successfully but JUDOSPEC commands fail at runtime
- Error message is a Python traceback (`FileNotFoundError`), not a helpful guard denial
- Difficult to debug because the template builds fine and all existing tests pass

**Prevention:**
1. **Checklist in implementation plans.** Every plan that creates a new `.hbs` file must explicitly include a task to register it in `fullstack-project.yaml`.
2. **Template validation script.** Extend `validate-claude-entries.py` (which was deleted but could be recreated) to cross-reference all `.hbs` files under `src/main/resources/.claude/` against `fullstack-project.yaml` entries. Any unregistered `.hbs` file is an error.
3. **Registration pattern.** All new templates for v2.0 must follow the established pattern:
   ```yaml
   - name: .claude/scripts/query_blueprint.py
     pathExpression: "'.claude/scripts/query_blueprint.py'"
     templateName: .claude/scripts/query_blueprint.py.hbs
     actorTypeBased: false
     conditionExpression: "#shouldGenerateAgentCli()"
     permission: rwxrwx---
   ```
   Note the `conditionExpression` and `permission` for executable scripts.

**Detection:**
- `mvn clean install` succeeds but consumer project's JUDOSPEC commands fail
- `find .claude/scripts/ -name "*.py" | wc -l` in template source vs generated output -- count mismatch

---

### Pitfall 8: Clone Target Conflicts with .gitignore and Generator-Ignore

**What goes wrong:**
The judo-blueprint clone target `.claude/judo-blueprint/` is inside the `.claude/` directory tree. The existing `.gitignore` or `.generator-ignore` patterns may or may not cover this path. If `.claude/` is not fully gitignored, the cloned repository (with its own `.git/` directory) creates a nested git repository situation. If `.generator-ignore` does not cover it, the JUDO generator might try to process files inside it. If `template_manager.py` discovers files there, it might treat them as change artifacts.

**Why it happens:**
The `.claude/` directory serves dual purposes: it contains generated JUDOSPEC infrastructure (agents, hooks, scripts, commands) AND runtime data (settings.json, potentially the blueprint cache). The generated files are tracked in `.generator-ignore` to prevent the JUDO generator from overwriting customizations. But the blueprint clone is neither generated nor customized -- it is a third category (cached external data) that does not fit the existing file lifecycle model.

**Prevention:**
1. **Explicit `.gitignore` entry.** Add `.claude/judo-blueprint/` to the project's `.gitignore.hbs` template. This must be in the template, not just the consumer project, so every generated project gets it.
2. **Explicit `.generator-ignore` entry.** Add `.claude/judo-blueprint/` to prevent the generator from touching it.
3. **Consider an alternative clone location.** `.cache/judo-blueprint/` or `target/judo-blueprint/` (in Maven target, auto-cleaned) might be safer. But `target/` is cleaned by `mvn clean`, which loses the cache. `.cache/` does not exist in the JUDO project convention.
4. **The `.claude/judo-blueprint/` path is fine** as long as both ignore files are updated. It is the natural "Claude Code infrastructure" location.

**Detection:**
- `git status` showing hundreds of untracked files under `.claude/judo-blueprint/`
- Generator errors referencing files inside the blueprint directory
- `template_manager.py` listing blueprint files as "unregistered"

---

### Pitfall 9: Proposal-Writer XML Schema Extension Breaks Existing Validators

**What goes wrong:**
The proposal-writer's `<agent_result>` XML is extended with new fields (e.g., `<blueprints_used>`, `<catalog_version>`) to report which blueprints were embedded. The `format_agent_decision.py` validator, which runs as a SubagentStop hook with `--output-fields "agent,status,artifacts,reason,proposal,gap_questions"`, does not know about the new fields. Depending on the validator's behavior:
- If it requires exact field match: the new fields cause validation failure
- If it ignores unknown fields: the orchestrator does not parse the new fields (they are invisible)
- If the orchestrator expects the new fields but the validator strips them: silent data loss

**Why it happens:**
The `--output-fields` mechanism is the validator's contract. Adding fields to the agent's XML without updating the `--output-fields` list in the agent's frontmatter creates a schema mismatch. The validator was designed in v1.1 to be the single source of truth for each agent's output schema. Changing the schema requires coordinated updates in three places: the agent template (XML examples), the frontmatter (`--output-fields`), and the orchestrator command (XML parsing logic).

**Prevention:**
1. **Triple-update rule.** Any new XML field requires changes in exactly three places:
   - Agent template: `## Output Schema` section XML examples
   - Agent frontmatter: `--output-fields` list in the SubagentStop hook command
   - Orchestrator command: parsing logic for the new field
2. **Minimize new fields.** Catalog metadata (which blueprints were used) is informational, not functional. Consider embedding it in the existing `<reason>` field text rather than adding new XML elements. Example: `<reason>Proposal complete: 5 tasks, enriched with 3 model blueprints (Customer, Order, Address)</reason>`.
3. **If new fields are added:** make them optional. The orchestrator should parse them if present but not fail if absent. This allows backward compatibility during incremental rollout.

**Detection:**
- SubagentStop validator emitting warnings about unknown fields
- Orchestrator `<agent_result>` parsing code referencing field names that do not appear in `--output-fields`
- Proposal command completion summary missing catalog enrichment information

---

## Minor Pitfalls

Issues that cause minor friction or technical debt but do not affect correctness.

### Pitfall 10: Catalog Query Script Becomes a Second "Research" Phase

**What goes wrong:**
The catalog query script grows from "lookup matching entries" to "analyze the change, extract entity names, determine domains, run semantic matching, aggregate results, format for injection." It becomes a mini-research system that duplicates logic already in the research command and research_delta.py. The proposal command now has two research-like phases: "check that research exists" and "query the catalog" -- each with its own error handling, status reporting, and conditional logic.

**Prevention:**
1. **Keep the query script dumb.** It takes explicit inputs (entity names, domain keywords) and returns matching catalog entries. It does NOT analyze the change description, extract entity names, or determine relevance. The orchestrator (or proposal-writer) determines what to query; the script just executes the query.
2. **Inputs come from research artifacts.** The orchestrator reads entity names from research/model.md (via Bash + grep/python), domain from the change description, and passes these as explicit query parameters. The query script is a lookup tool, not an analysis tool.
3. **No caching logic in the query script.** Query results are ephemeral. They are injected into the Task prompt and not stored. The script has no state, no session tracking, no delta computation.

---

### Pitfall 11: Hardcoded Blueprint Repository URL in Template

**What goes wrong:**
The judo-blueprint repository URL is hardcoded in the clone script template (e.g., `git clone git@github.com:BlackBeltTechnology/judo-blueprint.git`). When a consumer project uses a fork, a different hosting provider, or an internal mirror, the hardcoded URL fails. SSH URLs fail in CI environments that only have HTTPS credentials.

**Prevention:**
1. **Store the blueprint repository URL in `.claude/settings.json`.** Add a `blueprint_repo` setting with a sensible default. The clone script reads from settings, not from a hardcoded value.
2. **Support both SSH and HTTPS.** Default to HTTPS (more CI-friendly): `https://github.com/BlackBeltTechnology/judo-blueprint.git`. Allow SSH override in settings for developers who prefer it.
3. **The `/judospec:config` command should manage this setting.** Users can change the repo URL without editing JSON files.

---

### Pitfall 12: Catalog Content Format Drift Between judo-blueprint and Query Script

**What goes wrong:**
The judo-blueprint repository changes its file structure (e.g., renames `blueprints/model/` to `blueprints/entities/`, changes YAML frontmatter keys, adds new required fields). The query script in the consumer project (generated from the template) expects the old structure. The script either crashes (KeyError on missing YAML field) or returns empty results (directory not found).

**Prevention:**
1. **Version-aware query script.** The script checks for a `catalog-version` file in the cloned repository and adapts its parsing logic accordingly. Or, simpler: the catalog repository itself ships a `query.py` that knows its own structure. The template's query script delegates to the catalog's built-in query tool.
2. **Graceful degradation.** If a catalog entry has unexpected structure, skip that entry with a warning (not crash with a traceback). Return partial results rather than failing completely.
3. **Integration test in the template build.** The `mvn clean install` or a dedicated test should clone the judo-blueprint repository and run the query script against it to verify compatibility. This catches format drift at build time, not consumer runtime.

---

## Phase-Specific Warnings

| Phase Topic | Likely Pitfall | Mitigation | Severity |
|-------------|---------------|------------|----------|
| Clone automation script | Pitfall 3 (silent failure), Pitfall 8 (gitignore conflict) | Clone-before-pipeline, explicit ignore entries, marker file | Critical |
| Catalog query script | Pitfall 1 (context overflow), Pitfall 6 (zero matches), Pitfall 10 (scope creep) | Two-phase list-then-get, max-entries cap, dumb lookup tool | Critical |
| Proposal-writer integration | Pitfall 2 (guard blocks Bash), Pitfall 5 (complexity growth) | Option A (orchestrator queries), no new modes | Critical |
| fullstack-project.yaml | Pitfall 7 (registration gap) | Checklist in every plan, validation script | Moderate |
| XML schema extension | Pitfall 9 (validator mismatch) | Triple-update rule, minimize new fields | Moderate |
| Catalog freshness | Pitfall 4 (stale data) | Pull-before-query, freshness marker, gitignore | Moderate |
| Blueprint repo configuration | Pitfall 11 (hardcoded URL) | settings.json, HTTPS default | Minor |
| Catalog format compatibility | Pitfall 12 (format drift) | Version-aware parsing, graceful degradation | Minor |

## Integration Risk Summary

The highest integration risk is the **proposal-writer context budget** (Pitfall 1). This is the one pitfall that cannot be fixed retroactively -- if the catalog injection design is wrong (too much content, wrong position, no cap), every proposal will be degraded and the backpropagation loop will be the first visible symptom. Design the two-phase query flow (list-then-get with max-entries cap) FIRST, before any other implementation.

The second highest risk is the **guard compatibility decision** (Pitfall 2). This is an architectural choice (Option A vs Option B) that shapes all downstream implementation. Option A (orchestrator queries catalog, injects into Task prompt) is strongly recommended because it preserves the proposal-writer's existing security boundary and avoids guard modification complexity.

The third highest risk is **silent clone failure** (Pitfall 3). This must be addressed in the foundation phase with explicit error categorization and a visible catalog-status indicator in the proposal completion summary.

## Sources

- Codebase analysis: `judo-proposal-writer.md.hbs` (509 lines, 4 modes, 6 context files)
- Codebase analysis: `proposal_writer_guard.py.hbs` (fail-closed, no Bash handling)
- Codebase analysis: `guard_common.py.hbs` (shared guard utilities, shell metachar protection)
- Codebase analysis: `command_file_guard.py.hbs` (command-level guard, allows Bash for scripts)
- Codebase analysis: `context_files.py.hbs` (agent context mapping, directory suffix glob)
- Codebase analysis: `proposal.md.hbs` (orchestrator command, 4 steps, Task delegation)
- Codebase analysis: `apply.md.hbs` (wave execution, 11 TaskCreate steps)
- Codebase analysis: `research.md.hbs` (domain+web researcher dispatch pattern)
- Codebase analysis: `external_developer_guard.py.hbs` (Bash whitelist pattern for comparison)
- Codebase analysis: `fullstack-project.yaml` (template registration with conditionExpression)
- Project context: `.planning/PROJECT.md` (v2.0 milestone definition, 78 blueprints + 222 practices)
- Confidence: HIGH -- all findings are grounded in codebase analysis of the actual v1.2 implementation
