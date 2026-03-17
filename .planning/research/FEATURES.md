# Feature Landscape: v2.0 Domain Intelligence -- Blueprint Catalog Integration

**Domain:** Knowledge catalog enrichment for AI agent planning pipeline (JUDOSPEC proposal-writer + developer agents)
**Researched:** 2026-03-05
**Confidence:** HIGH (existing catalog scripts, agent templates, and pipeline contracts are all in-repo and verified)

## Context: What Exists vs What Is Needed

**Already built:**
- `query-catalog.py` in judo-blueprint: `list` (compact: id + title + score/usage_count), `get <id>` (full markdown content)
- 78 model blueprints with detection queries + creation mutations + usage examples
- 222 best practices: model (71), backend (74), frontend (77) with scores + code examples
- Proposal-writer produces `proposal.md` (approach + acceptance criteria) and `tasks.md` (YAML task definitions)
- Context injection via `context_files.py` provides `@path` references to agents
- Apply command dispatches agents with task subject + description from tasks.md
- Research pipeline uses list-then-get pattern for incremental research

**Not yet built:**
- No catalog access from proposal-writer or any pipeline agent
- No relevance matching between change descriptions and catalog entries
- No blueprint/practice content in proposals or task descriptions
- No visibility into which catalog entries were used
- No `query-catalog.py` shipped as a template in the project template

The v2.0 milestone wires the existing catalog data into the existing planning workflow. The catalog content already exists. The pipeline already exists. The work is the bridge.

---

## Table Stakes

Features the proposal-writer MUST have for catalog integration to deliver value. Missing any of these makes the integration incomplete or harmful.

| # | Feature | Why Expected | Complexity | Notes |
|---|---------|--------------|------------|-------|
| TS-1 | **Catalog access infrastructure** | Agents cannot query the catalog without the script being available in the consumer project. The `query-catalog.py` must be shipped as a template and the judo-blueprint repo must be cloned/available at a known path. | MEDIUM | Ship `query-catalog.py` as `.hbs` template; clone judo-blueprint to `.claude/judo-blueprint/` during setup. The script already works standalone with `--base-dir`. |
| TS-2 | **List-then-get querying from proposal-writer** | The catalog has 300 entries. Dumping all content into a prompt would exceed context limits. The proposal-writer must first `list` to see what exists (compact), then `get` only relevant items. This is the same pattern used in the research pipeline. | MEDIUM | Proposal-writer gets Bash tool (currently only has Read/Write/Grep/Glob/AskUserQuestion). Guard must allow `query-catalog.py` specifically. Alternatively: orchestrator pre-fetches and injects as context. |
| TS-3 | **Relevance matching between change description and catalog entries** | Without filtering, the proposal-writer sees 300 items and must decide which are relevant. The change description + research artifacts provide domain signals (entity names, operation types, frontend patterns) that should drive selection. Relevance matching turns 300 items into 5-15 actionable items. | MEDIUM | Keyword extraction from description.md + research artifacts, then catalog `list --domain X --category Y` filtering. Score/usage_count provides natural ranking. |
| TS-4 | **Model blueprint embedding in model-designer tasks** | Model blueprints contain creation mutations that the model-designer needs. Without embedding, the designer must discover patterns from scratch or rely on agent-docs alone. Embedding the relevant blueprint's creation mutations directly into the task description gives the designer a starting template. | MEDIUM | Proposal-writer reads blueprint content via `get`, extracts creation mutations + description, embeds as a `## Blueprint Reference` section in each model task's description field in tasks.md. |
| TS-5 | **Best-practice embedding in developer task descriptions** | Backend/frontend best practices contain code examples and structural patterns. Without embedding, developers rely solely on agent-docs (which describe framework APIs) but miss project-proven conventions. Embedding relevant practices into task descriptions gives developers concrete patterns to follow. | MEDIUM | Proposal-writer reads practice content via `get`, extracts structure/examples, embeds as a `## Conventions` section in each developer task's description field in tasks.md. |
| TS-6 | **Graceful handling when no relevant catalog items found** | Not every change needs blueprints. A pure UI tweak or a backend bug fix may match zero catalog entries. The system must handle this cleanly -- no errors, no empty sections, no wasted tokens. | LOW | Proposal-writer skips catalog embedding when no relevant items are found. No `## Blueprint Reference` or `## Conventions` section in tasks.md for that task. Log a single line in proposal.md noting "No matching blueprints/practices found." |
| TS-7 | **User visibility into which catalog items were selected** | Users need to verify that the proposal-writer selected appropriate blueprints and practices. This is a trust-building feature -- if the wrong blueprint is embedded, the model-designer will create the wrong entities. A `## Catalog References` section in proposal.md provides auditability. | LOW | Proposal-writer writes a `## Catalog References` section in proposal.md listing selected items with their IDs, titles, scores, and why they were selected. |

### TS-1: Catalog Access Infrastructure -- Detailed Assessment

**What it does:** Makes `query-catalog.py` available in every consumer project and ensures the judo-blueprint data directory is accessible.

**Two sub-problems:**

1. **Script shipping:** The `query-catalog.py` from judo-blueprint must be shipped as a `.hbs` template and registered in `fullstack-project.yaml`. Target path: `.claude/scripts/query-catalog.py.hbs` (consistent with other scripts like `context_files.py.hbs`, `judospec_registry.py.hbs`).

2. **Data availability:** The catalog data (300 markdown files in `best-practices/` and `model-blueprints/`) must be accessible. Two approaches:
   - **Git clone approach:** Clone judo-blueprint into `.claude/judo-blueprint/` during a setup step. The `query-catalog.py --base-dir` flag already supports arbitrary base directories. This keeps data fresh but requires network access.
   - **Bundle approach:** Copy catalog markdown files into the template as static resources. Stale at template-generation time but works offline.

**Recommendation:** Git clone approach. The data is a living catalog (entries get added as new projects are analyzed). Bundling would freeze it at template version time. The setup step can be a one-time clone with periodic pull.

**Guard implications:** The proposal-writer currently has no Bash tool and its guard (`proposal_writer_guard.py`) restricts writes to proposal.md/tasks.md/design.md/spec.md. Two paths forward:
- **Path A (preferred):** Orchestrator (proposal command) pre-fetches catalog content via Bash, injects it into the Task prompt as context alongside the `@` file references. Proposal-writer stays read-only. Zero guard changes.
- **Path B:** Add Bash to proposal-writer's tools list and update the guard to whitelist `query-catalog.py`. More powerful but breaks the "planning-only" principle of the proposal-writer.

**Verdict:** Path A. The orchestrator already runs Bash and the pattern of injecting context into Task prompts is established (see `context_files.py` pattern). The orchestrator calls `query-catalog.py list`, then `query-catalog.py get <id1> <id2>`, then pastes the output into the proposal-writer's Task prompt.

### TS-2: List-Then-Get Querying -- Detailed Assessment

**What it does:** The proposal command orchestrator queries the catalog in two steps before dispatching the proposal-writer.

**Step 1: List.** The orchestrator runs:
```bash
python3 .claude/scripts/query-catalog.py --base-dir .claude/judo-blueprint list
```
This returns a compact table: type, score, uses, domain, category, ID, title. At ~160 chars per line * 300 entries = ~48K chars. This fits in a prompt but is large.

**Optimization:** Filter by domain based on which domains have research:
```bash
# If model research exists
python3 .claude/scripts/query-catalog.py --base-dir .claude/judo-blueprint list --domain model --type all
# If backend research exists
python3 .claude/scripts/query-catalog.py --base-dir .claude/judo-blueprint list --domain backend --type bp
# If frontend research exists
python3 .claude/scripts/query-catalog.py --base-dir .claude/judo-blueprint list --domain frontend --type bp
```
This reduces the list to only domains with active research. Blueprints (model-only) are included when model research exists.

**Step 2: Get.** After the proposal-writer receives the compact list and identifies relevant items (by reading research artifacts and matching entity names/patterns), the orchestrator fetches full content:
```bash
python3 .claude/scripts/query-catalog.py --base-dir .claude/judo-blueprint get <id1> <id2> <id3>
```
Each `get` returns full markdown content (description, structure, examples, creation mutations for blueprints; description, structure, examples, trade-offs for practices). Typical size: 2-5KB per item. 10 items = 20-50KB.

**Who does the relevance selection?** Two approaches:
- **Approach A (orchestrator selects):** Orchestrator runs `list`, uses keyword matching against research artifacts, selects IDs, runs `get`, injects content into proposal-writer prompt. Simpler but the orchestrator is not good at nuanced relevance matching.
- **Approach B (proposal-writer selects, two-phase dispatch):** Orchestrator injects the compact `list` output into the proposal-writer's prompt. Proposal-writer reads research, reads the list, and outputs selected IDs in its XML result. Orchestrator then runs `get` and re-dispatches (or the proposal-writer calls Bash).
- **Approach C (proposal-writer selects, single dispatch):** Orchestrator injects the compact `list` output AND the research artifacts into the proposal-writer's prompt. Proposal-writer selects IDs and includes them in a `<catalog_selection>` XML field. Orchestrator runs `get`, then re-dispatches proposal-writer with full catalog content for the actual proposal writing.

**Recommendation:** Approach C. It preserves the orchestrator sandbox pattern (proposal-writer never runs Bash), leverages the proposal-writer's domain expertise for relevance matching, and adds only one extra dispatch round-trip. The two dispatches are: (1) "select from catalog" mode, (2) "write proposal with catalog content" mode.

**Alternative simplification:** The orchestrator does coarse filtering (domain-only), and injects the top-N items by score directly. This avoids the two-dispatch pattern but may include irrelevant items. Given that domain-filtered lists are typically 30-80 items, and scores provide good ranking, injecting the top 10-15 per domain by score might be sufficient. The proposal-writer then picks from a smaller pre-filtered set.

**Verdict:** Start with orchestrator coarse-filtering (domain + top-N by score) for MVP. Add proposal-writer selection dispatch (Approach C) as a refinement if coarse filtering proves insufficient.

### TS-3: Relevance Matching -- Detailed Assessment

**What it does:** Maps the change's domain signals to catalog entries. Signals come from:
- `description.md` -- the change description (e.g., "Add customer management with addresses")
- `research/model.md` -- entity names, attribute types, relation patterns discovered
- `research/backend.md` -- interceptor patterns, service patterns, integration needs
- `research/frontend.md` -- UI patterns, page structures, component needs

**Matching strategies (ascending sophistication):**

1. **Domain-only filtering:** Use `--domain model/backend/frontend` to narrow to relevant domain. Always do this.

2. **Category filtering:** Use `--category entity/relation/hook/interceptor/etc.` to narrow further. Requires parsing research to identify which categories are relevant.

3. **Keyword matching against titles/IDs:** Extract entity names from research (e.g., "Customer", "Address", "AuditLog") and match against blueprint IDs/titles. Simple string matching catches exact matches (e.g., "audit-log-entity" matches "AuditLog").

4. **Score-based ranking:** Sort by score (best practices) or usage_count (blueprints) and take top-N. Higher-scored items are more universal and more likely to be relevant.

5. **Semantic matching:** The proposal-writer reads the compact list and research artifacts simultaneously, using its language understanding to match patterns. E.g., research says "soft delete" and the list includes "soft-delete-active-flag" best practice.

**Recommendation:** Combine strategies 1 + 4 + 5. Domain filtering at the orchestrator level (strategy 1), score-based ranking to limit volume (strategy 4, top 15 per domain), and semantic matching by the proposal-writer (strategy 5) which reads the filtered list alongside research and selects the specific items it needs. This avoids complex keyword extraction scripts while leveraging the LLM's pattern matching.

### TS-4: Model Blueprint Embedding -- Detailed Assessment

**What it does:** For each model-designer task in tasks.md, the proposal-writer embeds the relevant blueprint's creation mutations and description.

**Concrete output format in tasks.md:**

```yaml
tasks:
  - id: T1
    subject: "Create Customer entity with address relation"
    agent: judo-model-designer
    blockedBy: []
    description: |
      Create the Customer entity in namespace {{model.name}}::entities with
      attributes: name (String, required), email (String, required),
      active (Boolean, default true).

      ## Blueprint Reference: contact-info-composition-cluster
      Based on the Contact Info Composition Cluster pattern (usage: 10 projects).

      ### Creation Mutations (adapt namespace and field names):
      ```graphql
      mutation { create(input: { entityType: {
        container: "{{NAMESPACE}}", name: "Customer"
      } }) { success fqn } }
      ```
      ```graphql
      mutation { create(input: { dataMember: {
        container: "{{NAMESPACE}}::Customer", name: "name",
        required: true
      } }) { success fqn } }
      ```
      [... more mutations from the blueprint ...]

      ## Blueprint Reference: active-inactive-status-enum
      The active boolean flag follows the Active/Inactive Two-State Status Enum
      pattern (usage: 4 projects). See soft-delete-active-flag best practice.
```

**Key design decisions:**
- Mutations use `{{NAMESPACE}}` placeholders from the blueprint, which the model-designer resolves using the actual project namespace
- Multiple blueprints can be referenced in one task (e.g., entity blueprint + status pattern)
- The `description` field in tasks.md is already a free-text field parsed by `parse_tasks.py` -- adding structured markdown sections is backward-compatible
- The model-designer's agent-docs already teach CLI mutation syntax -- blueprints provide domain-specific starter templates

**Size concern:** A blueprint's creation mutations section can be 1-3KB. Including 2-3 blueprints per model task adds 3-9KB per task. With 3-5 model tasks, that's 10-45KB of blueprint content in tasks.md. This is acceptable -- tasks.md is read once per task dispatch, and only the relevant task's content is in the agent's context.

### TS-5: Best-Practice Embedding -- Detailed Assessment

**What it does:** For each backend/frontend developer task, the proposal-writer embeds relevant best practices.

**Concrete output format in tasks.md:**

```yaml
  - id: T3
    subject: "Implement customer service interceptors"
    agent: judo-backend-developer
    blockedBy: [T-VERIFY-MODEL]
    description: |
      Implement interceptors for Customer entity CRUD operations
      in application/app/src/main/java/.../custom/.

      ## Conventions
      ### builder-pattern-entity-creation (score: 160.0)
      Use the Builder Pattern for entity creation. ForCreate types provide
      type-safe construction:
      ```java
      Customer customer = customerDao.create(CustomerForCreate.builder()
          .withName(input.getName())
          .withEmail(input.getEmail())
          .build());
      ```

      ### interceptor-global-logging (score: 150.8)
      Register interceptors as OSGi components. Log operation entry/exit:
      ```java
      @Component(immediate = true, service = CustomerOperations.class)
      public class CustomerOperationsImpl implements CustomerOperations {
          // ...
      }
      ```
```

**Key design decisions:**
- Best practices embed code structure snippets, not full implementations
- Score indicates how universally applicable the practice is
- The `## Conventions` section is distinct from `## Blueprint Reference` to avoid confusion
- Frontend practices include React component patterns, hook patterns, and i18n patterns
- Only 2-4 most relevant practices per task (avoid information overload)

### TS-6: Empty Catalog Handling -- Detailed Assessment

**What it does:** When no relevant catalog items are found for a change, the system degrades gracefully.

**Scenarios:**
1. **No judo-blueprint repo available:** The `query-catalog.py` script errors or the `--base-dir` path doesn't exist. The orchestrator catches this and skips catalog enrichment entirely. Proposal-writer receives no catalog context and writes a standard (non-enriched) proposal.
2. **Catalog exists but no relevant items:** All items scored below relevance threshold or no domain match. The proposal-writer writes a standard proposal without `## Blueprint Reference` or `## Conventions` sections. Proposal.md notes: "No matching catalog entries found for this change."
3. **Some domains match, others don't:** Model blueprints found but no relevant backend practices. Only model tasks get `## Blueprint Reference`; backend tasks have no `## Conventions` section.

**Backward compatibility:** This feature is critical for ensuring v2.0 doesn't break existing workflows. Projects without judo-blueprint must continue working exactly as before. The enrichment is additive-only.

### TS-7: Catalog Reference Transparency -- Detailed Assessment

**What it does:** Adds a `## Catalog References` section to proposal.md listing all catalog items that were used.

**Concrete format in proposal.md:**

```markdown
## Catalog References

The following catalog items informed this proposal:

| Type | ID | Title | Domain | Score | Why Selected |
|------|-----|-------|--------|-------|-------------|
| blueprint | contact-info-composition-cluster | Contact Info Composition Cluster | model | 10 uses | Research identified address entity with phone/email composition |
| best-practice | builder-pattern-entity-creation | Builder Pattern for Entity Creation | backend | 160.0 | Backend tasks use entity creation via ForCreate types |
| best-practice | custom-operation-osgi-component | Custom Operation OSGi Component Registration | backend | 210.8 | Custom operations identified in research |
| blueprint | active-inactive-status-enum | Active/Inactive Two-State Status Enum | model | 4 uses | Research identified soft-delete with active flag |
```

**Why this matters:** Users reviewing a proposal can see exactly which domain knowledge influenced the plan. If a blueprint is wrong (e.g., the proposal-writer chose "audit-log-entity" but the change needs a different logging pattern), the user can spot it before apply runs. This also educates users about what's in the catalog.

---

## Differentiators

Features that elevate catalog integration beyond basic lookup-and-paste. Not required for initial release but significantly improve the experience.

| # | Feature | Value Proposition | Complexity | Notes |
|---|---------|-------------------|------------|-------|
| DF-1 | **Proposal-writer catalog selection mode (two-phase dispatch)** | The proposal-writer reads the compact catalog list alongside research artifacts and selects the most relevant items by ID. This leverages the LLM's semantic understanding for matching instead of keyword heuristics. The orchestrator then fetches full content and re-dispatches. More accurate than coarse domain filtering. | MEDIUM | Adds a new "catalog selection" dispatch mode to the proposal command. Requires a new `<catalog_selection>` XML output field in the proposal-writer's schema. Adds one extra Task dispatch round-trip. |
| DF-2 | **Detection query pre-check for blueprints** | Before embedding a blueprint, the orchestrator runs its detection query against the model to check if the pattern already exists. If the entity already has the blueprint's structure, skip the blueprint (or mark it "already present"). Prevents duplicate entity creation. | HIGH | Requires Bash access to CLI in the orchestrator or a pre-check step. Detection queries are GraphQL, and the model-researcher's `judo-model-cli-readonly` skill already supports this. Could dispatch model-researcher for a quick pre-check. |
| DF-3 | **Catalog usage feedback loop** | After a successful apply, the archiver records which catalog items were used and whether the implementation matched the blueprint. Over time, this builds a project-specific "what works here" profile that improves future relevance matching. | HIGH | Requires extending the archiver agent, registry schema changes, and a feedback ingestion mechanism. Future milestone material. |
| DF-4 | **Category-aware task grouping** | When multiple related best practices exist for the same category (e.g., 5 "interceptor" practices), group them into a single conventions block rather than listing each separately. Reduces task description size and cognitive load. | LOW | Post-processing step in the proposal-writer: group practices by category, select the most relevant 1-2 per category. |
| DF-5 | **Discuss integration for catalog selection override** | During `/judospec:discuss`, present the selected catalog items as a review step. Users can add/remove items before the proposal is finalized. This integrates with the existing priority-based question flow. | MEDIUM | Adds a "Catalog Review" category to the discuss command's gap analysis. Requires the proposal-writer's gap analysis mode to include catalog selection gaps. |

### DF-1: Two-Phase Dispatch -- Detailed Assessment

**Flow:**

Phase 1 (catalog selection):
```
Orchestrator runs: query-catalog.py list --domain model --type all
Orchestrator runs: query-catalog.py list --domain backend --type bp
Orchestrator runs: query-catalog.py list --domain frontend --type bp
Orchestrator dispatches proposal-writer with:
  - Research artifacts (@references)
  - Compact catalog list (pasted text)
  - MODE: "Catalog selection"
Proposal-writer reads research + catalog list
Proposal-writer returns <catalog_selection> XML:
  <catalog_selection>
    <item id="contact-info-composition-cluster" reason="Address composition needed"/>
    <item id="builder-pattern-entity-creation" reason="Entity creation in interceptors"/>
    <item id="active-inactive-status-enum" reason="Soft delete pattern"/>
  </catalog_selection>
```

Phase 2 (proposal writing):
```
Orchestrator runs: query-catalog.py get contact-info-composition-cluster builder-pattern-entity-creation active-inactive-status-enum
Orchestrator dispatches proposal-writer with:
  - Research artifacts (@references)
  - Full catalog content (pasted text)
  - MODE: "Write proposal with catalog"
Proposal-writer creates proposal.md + tasks.md with embedded catalog content
```

**Trade-off vs. coarse filtering:** Two dispatches cost ~2x proposal-writer token usage. But the selection is dramatically more accurate. A keyword filter might miss "soft-delete-active-flag" for a change described as "mark customers as inactive." The LLM reads both research ("inactive status flag") and the catalog title and makes the connection.

**Recommendation:** Implement coarse filtering first (TS-2/TS-3). Add two-phase dispatch (DF-1) in a follow-up plan if coarse filtering proves insufficient during consumer testing.

---

## Anti-Features

Features that seem valuable but should NOT be built for this milestone.

| # | Anti-Feature | Why It Seems Good | Why Problematic | What to Do Instead |
|---|-------------|-------------------|-----------------|-------------------|
| AF-1 | **Full catalog dump into proposal-writer context** | "Just give the agent everything" -- no selection logic needed | 300 items * ~3KB avg = ~900KB. Exceeds context limits. Even with 200K context, this wastes budget on irrelevant items and degrades response quality. | Use list-then-get with domain filtering. The compact list is ~48KB; full content of 10-15 selected items is ~30-50KB. Total: ~80-100KB, well within limits. |
| AF-2 | **Embedding catalog content directly in agent templates** | "Bake the knowledge into the agent" -- no runtime queries needed | Agent templates are generated once from `.hbs` files. Catalog data changes frequently (new entries, updated scores). Baking catalog content into templates means stale data until template regeneration. Also, 300 items in agent context wastes tokens on every dispatch, not just proposal writing. | Query at proposal time. Fresh data, only relevant items, no template bloat. |
| AF-3 | **Developer agents querying the catalog at apply time (JIT)** | "Let developers look up patterns when they need them" -- most flexible | Breaks the "enriched plan" principle. If the model-designer queries the catalog, it might select different patterns than what the proposal assumed. This creates inconsistency between proposal.md (the contract) and the actual implementation. Also adds latency to every developer dispatch. | All catalog content goes into proposal.md + tasks.md at proposal time. Developers follow the plan, not discover patterns on the fly. |
| AF-4 | **Custom vector embedding / semantic search for relevance** | "Build a proper RAG pipeline" -- industry standard | Massive over-engineering for 300 entries with good metadata. The catalog already has domain, category, score, and title fields that support filtering. A keyword/domain match + LLM selection is sufficient. Vector embeddings require a vector database, embedding model, and index maintenance -- none of which exist in this stack. | Use catalog metadata (domain, category, score) for filtering + LLM semantic matching on the compact list. |
| AF-5 | **Automatic catalog updates from apply results** | "Learn from usage automatically" -- self-improving system | Complex feedback loop with potential for error amplification. If a blueprint is used incorrectly and still "succeeds" (build passes), the automatic update reinforces bad usage. Requires careful validation logic. | Manual catalog curation in judo-blueprint repo. Usage tracking is fine (DF-3) but automatic content updates are not. |
| AF-6 | **Proposal-writer running Bash commands directly** | "Let the agent query the catalog itself" -- simpler orchestration | Breaks the planning-only principle. The proposal-writer is a Read/Write/Grep/Glob agent with no Bash. Adding Bash opens the door to unintended side effects. The existing guard is designed around the no-Bash assumption. Changing it creates a wider attack surface. | Orchestrator pre-fetches catalog content and injects it into the Task prompt. The existing `context_files.py` pattern already demonstrates this approach. |

---

## Feature Dependencies

```
TS-1 (Catalog access infrastructure)
    |
    +---> TS-2 (List-then-get querying)
    |       |
    |       +---> TS-3 (Relevance matching)
    |               |
    |               +---> TS-4 (Blueprint embedding in model tasks)
    |               |
    |               +---> TS-5 (Best-practice embedding in developer tasks)
    |               |
    |               +---> TS-7 (Catalog reference transparency)
    |
    +---> TS-6 (Empty catalog handling) [independent, parallel with TS-2]

TS-4 + TS-5 (embedding features)
    |
    +---> DF-1 (Two-phase dispatch) [enhances TS-3 relevance matching]
    |
    +---> DF-4 (Category-aware grouping) [enhances TS-5]

TS-7 (Catalog reference transparency)
    |
    +---> DF-5 (Discuss integration for catalog override)

DF-2 (Detection query pre-check)
    |
    +---> requires TS-4 (blueprints must be embedded before pre-check makes sense)
    +---> requires model CLI access (already available via model-researcher skill)
```

### Dependency Notes

- **TS-1 is the foundation:** Nothing works without the script and data being available. This must be Phase 1.
- **TS-2 depends on TS-1:** Cannot query without access infrastructure.
- **TS-3 depends on TS-2:** Cannot match without the ability to query.
- **TS-4 and TS-5 depend on TS-3:** Cannot embed without knowing what's relevant.
- **TS-6 is independent but must be designed alongside TS-1:** The fallback path (no catalog available) must be defined from the start.
- **TS-7 depends on TS-3:** The reference section documents what was selected.
- **DF-1 enhances TS-3:** Better selection accuracy, but coarse filtering works as a first pass.
- **DF-2 requires both TS-4 and CLI access:** Blueprint pre-check only makes sense after blueprints are embedded.
- **DF-5 requires TS-7:** The discuss command can only review selections that are visible.

---

## MVP Definition

### Launch With (v2.0 Core)

Minimum viable catalog integration -- what's needed to validate that enriched proposals produce better implementations.

- [x] **TS-1: Catalog access infrastructure** -- Ship query-catalog.py as template, define judo-blueprint clone path, document setup
- [x] **TS-2: List-then-get querying** -- Orchestrator queries catalog before dispatching proposal-writer
- [x] **TS-3: Relevance matching** -- Domain filtering + score ranking + LLM semantic selection
- [x] **TS-4: Model blueprint embedding** -- Creation mutations and descriptions in model-designer task descriptions
- [x] **TS-5: Best-practice embedding** -- Code patterns and conventions in developer task descriptions
- [x] **TS-6: Empty catalog handling** -- Graceful degradation when catalog is unavailable or no matches found
- [x] **TS-7: Catalog reference transparency** -- `## Catalog References` section in proposal.md

### Add After Validation (v2.x)

Features to add once enriched proposals are proven to improve implementation quality.

- [ ] **DF-1: Two-phase dispatch** -- Add if coarse filtering produces too many irrelevant items
- [ ] **DF-4: Category-aware grouping** -- Add if task descriptions become too long with multiple practices
- [ ] **DF-5: Discuss integration** -- Add if users frequently override catalog selections manually

### Future Consideration (v3+)

Features to defer until the catalog integration pattern is mature.

- [ ] **DF-2: Detection query pre-check** -- Requires reliable CLI access from orchestrator; complex error handling
- [ ] **DF-3: Usage feedback loop** -- Requires archiver extension and registry schema changes

---

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority | Phase Placement |
|---------|------------|---------------------|----------|----------------|
| TS-1: Catalog access | HIGH | MEDIUM | P1 | Phase 1 (foundation) |
| TS-6: Empty handling | HIGH | LOW | P1 | Phase 1 (alongside TS-1) |
| TS-2: List-then-get | HIGH | MEDIUM | P1 | Phase 2 (orchestrator extension) |
| TS-3: Relevance matching | HIGH | MEDIUM | P1 | Phase 2 (within orchestrator) |
| TS-4: Blueprint embedding | HIGH | MEDIUM | P1 | Phase 3 (proposal-writer extension) |
| TS-5: Practice embedding | HIGH | MEDIUM | P1 | Phase 3 (proposal-writer extension) |
| TS-7: Catalog references | MEDIUM | LOW | P1 | Phase 3 (proposal-writer extension) |
| DF-1: Two-phase dispatch | MEDIUM | MEDIUM | P2 | Deferred to v2.x |
| DF-4: Category grouping | LOW | LOW | P2 | Deferred to v2.x |
| DF-5: Discuss integration | MEDIUM | MEDIUM | P2 | Deferred to v2.x |
| DF-2: Detection pre-check | MEDIUM | HIGH | P3 | Deferred to v3+ |
| DF-3: Feedback loop | LOW | HIGH | P3 | Deferred to v3+ |

---

## Enriched Output Format Specification

This section specifies the exact enrichment format that the proposal-writer produces. This is the concrete output contract for the v2.0 milestone.

### Enriched proposal.md

Standard proposal format with two additions:

1. **`## Catalog References` section** (after Acceptance Criteria):
```markdown
## Catalog References

| Type | ID | Title | Domain | Score/Uses | Reason |
|------|-----|-------|--------|------------|--------|
| blueprint | audit-log-entity | Audit Log Entity | model | 1 use | Change requires audit logging entity |
| best-practice | builder-pattern-entity-creation | Builder Pattern for Entity Creation | backend | 160.0 | Interceptor uses entity creation |
| best-practice | naming-conventions | JUDO Model Naming Conventions | model | 359.6 | All model tasks follow naming rules |
```

2. **Blueprint-informed Model Requirements** (existing section, now richer):
```markdown
## Model Requirements

Based on **audit-log-entity** blueprint (adapted for this project):

```yaml
entities:
  - name: AuditLog
    attributes:
      - name: timestamp
        type: Timestamp
        required: true
      - name: actionType
        type: AuditActionType (enum)
        required: true
    relations:
      - target: User
        type: association
        cardinality: 0..1
```
```

### Enriched tasks.md

Standard YAML task format with optional `description` field containing catalog content:

```yaml
tasks:
  - id: T1
    subject: "Create AuditLog entity with action type enum"
    agent: judo-model-designer
    blockedBy: []
    description: |
      Create the AuditLog entity and AuditActionType enumeration.

      ## Blueprint Reference: audit-log-entity
      Pattern: Audit Log Entity (1 project used this pattern).
      Non-CRUD entity (createable=false, updateable=false, deleteable=false).
      Created only through backend operations.

      ### Adapted Creation Mutations:
      ```graphql
      mutation { create(input: { entityType: {
        container: "{{model.name}}::entities", name: "AuditLog",
        createable: false, updateable: false, deleteable: false
      } }) { success fqn } }
      ```
      ```graphql
      mutation { create(input: { enumerationType: {
        container: "{{model.name}}::types", name: "AuditActionType"
      } }) { success fqn } }
      ```

      ## Convention: naming-conventions
      Entity: PascalCase singular (AuditLog). Attributes: camelCase (timestamp,
      actionType). Enum members: UPPER_SNAKE_CASE (USER_LOGIN, RECORD_CREATED).

  - id: T-VERIFY-MODEL
    subject: "Verify model changes and build"
    agent: judo-verifier
    blockedBy: [T1]

  - id: T2
    subject: "Implement audit trail interceptors"
    agent: judo-backend-developer
    blockedBy: [T-VERIFY-MODEL]
    description: |
      Create interceptors for audit trail logging on Customer CRUD operations.

      ## Conventions
      ### custom-operation-osgi-component (score: 210.8)
      Register as OSGi component with @Component annotation:
      ```java
      @Component(immediate = true, service = CreateCustomerInterceptor.class)
      public class CreateCustomerInterceptor implements CreateCustomer {
          @Reference private AuditLogDao auditLogDao;
          // ...
      }
      ```

      ### builder-pattern-entity-creation (score: 160.0)
      Create AuditLog entries using ForCreate builder:
      ```java
      auditLogDao.create(AuditLogForCreate.builder()
          .withTimestamp(OffsetDateTime.now())
          .withActionType(AuditActionType.RECORD_CREATED)
          .withEntityType("Customer")
          .build());
      ```
```

### Key format rules:

1. **`description` field is optional.** Tasks without relevant catalog items have no `description` field. Existing task parsing (`parse_tasks.py`) must handle both with and without `description`.
2. **`## Blueprint Reference:` prefix** identifies blueprint content. Can appear multiple times per task.
3. **`## Conventions` / `## Convention:` prefix** identifies best-practice content. Can appear multiple times per task.
4. **Mutations use project namespace placeholders** (`{{model.name}}::entities`), not the blueprint's `{{NAMESPACE}}` placeholder. The proposal-writer adapts the namespace.
5. **Code examples are trimmed** to the most relevant snippet (not the full best-practice file). Typically 5-15 lines.
6. **Maximum 3 blueprints and 4 practices per task** to avoid information overload.

---

## Impact on Existing Pipeline Components

### parse_tasks.py
Must handle the new optional `description` field in task YAML. Currently parses `id`, `subject`, `agent`, `blockedBy`, and `generator_ignore`. Adding `description` is a new optional field to extract and pass through.

### apply.md.hbs (apply command)
Must include the task `description` field in the Task prompt when dispatching agents. Currently includes `subject` only:
```
Execute task: <subject>
Agent: <agent-name>
Task ID: <T-id>
<task description/instructions from tasks.md>
```
The `<task description/instructions>` part must now include the `description` field content if present.

### context_files.py
No changes needed. Context injection remains the same. Catalog content is embedded in tasks.md, which is already in the context file list for all developer agents.

### proposal.md.hbs (proposal scaffold)
Add `## Catalog References` section to the scaffold template:
```markdown
## Catalog References

<!-- FILL: catalog-references -->
```

### proposal_writer_guard.py
No changes needed if the orchestrator pre-fetches catalog content. The guard still restricts writes to proposal.md/tasks.md/design.md/spec.md.

### proposal-writer-validator.py
May need to validate the `## Catalog References` section format, or at minimum not reject it as unexpected content.

---

## Sources

- `query-catalog.py` source: `/home/botond/judo-blueprint/.claude/scripts/query-catalog.py` (verified, runs correctly)
- Sample blueprint: `/home/botond/judo-blueprint/model-blueprints/audit-log-entity.md` (verified structure)
- Sample best practice: `/home/botond/judo-blueprint/best-practices/backend/action-delegation-workflow.md` (verified structure)
- Proposal-writer agent: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-proposal-writer.md.hbs` (verified)
- Proposal command: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` (verified)
- Apply command dispatch: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` lines 425-474 (verified)
- Context injection: `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/context_files.py.hbs` (verified)
- Catalog counts: 78 blueprints, 71 model practices, 74 backend practices, 77 frontend practices (verified via `wc -l` on directories)

---
*Feature research for: v2.0 Domain Intelligence -- Blueprint Catalog Integration*
*Researched: 2026-03-05*
