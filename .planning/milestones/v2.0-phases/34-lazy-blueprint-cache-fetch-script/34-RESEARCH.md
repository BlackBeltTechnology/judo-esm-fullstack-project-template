# Phase 34: Lazy Blueprint Cache Fetch Script - Research

**Researched:** 2026-03-10
**Domain:** Python scripting, Git sparse-clone, Bash template editing, agent instruction wiring
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

- **Revert judo.sh.hbs**: Restore to `develop` branch version: `git checkout develop -- judo.sh.hbs`. Removes `fetch_blueprint_cache()` function (lines 917-955) and its call at generate-root (line 1149). No other judo.sh.hbs changes were made in v2.0, so a clean checkout is safe.
- **New template**: `ensure_blueprint_cache.py.hbs` in `.claude/scripts/`
- **Wrapper pattern**: Agents call this script as a precondition, then call `query-catalog.py` separately (guards stay untouched)
- **Not a proxy**: The script does NOT wrap or proxy `query-catalog.py` — it only ensures the cache directory exists
- **Same sparse-clone logic** as the removed judo.sh function: shallow clone → sparse-checkout → copy to cache → cleanup temp dir
- **Idempotent no-op**: if `judospec/.blueprint-cache/` exists, exit 0 immediately (no network call)
- **`--refresh` flag**: wipe cache and re-clone (manual freshness)
- **Failure behavior**: warning to stderr, exit non-zero — agents gracefully degrade (continue without blueprints)
- **SSH URL**: `git@github.com:BlackBeltTechnology/judo-blueprint.git` branch `develop`
- **Sparse-checkout allowlist**: `/model-blueprints/` `/best-practices/` `/query-catalog.py`
- **Cache path**: `judospec/.blueprint-cache/`
- **Per-directory validation**: warn to stderr if expected paths missing post-clone; exit 0 after warnings (only total clone failure exits non-zero)
- **Call site**: `blueprint-rule.md.hbs` gets a new "Cache Prerequisite" section — single file change covers all developer agents + verifier
- **proposal.md.hbs Step 3a**: Replace `test -d judospec/.blueprint-cache/model-blueprints/` check with `ensure_blueprint_cache.py` call
- **judo-blueprint-searcher.md.hbs**: Add ensure script call (or add `blueprint-rule.md` reference) before first catalog query
- **Guard hook impact**: None — guards continue to whitelist `query-catalog.py` calls as before

### Claude's Discretion

- Exact error messaging and logging format
- Whether `ensure_blueprint_cache.py` needs `--base-dir` parameter or uses a hardcoded relative path
- Whether to add a `--quiet` flag for suppressing "cache already exists" output
- Guard whitelist approach for the ensure script (agent-level vs rule-level Bash call)

### Deferred Ideas (OUT OF SCOPE)

- `agent-docs/` inclusion in sparse-checkout — these are for judo-blueprint's own agents, not consumer agents
</user_constraints>

---

## Summary

Phase 34 is a clean architectural refactor: move blueprint cache population from `judo.sh generate-root` (build-time, always eager) to a dedicated Python script called lazily on first agent use. The change has three components: (1) reverting `judo.sh.hbs` to the `develop` branch version which removes the `fetch_blueprint_cache()` bash function entirely, (2) creating `ensure_blueprint_cache.py.hbs` in `.claude/scripts/` with the same sparse-clone logic translated to Python, and (3) wiring all blueprint-accessing agents to call this script before their first `query-catalog.py` invocation.

The diff between `develop` and the current branch confirms exactly what must be reverted: 40 lines of `fetch_blueprint_cache()` bash function (lines 917-955 in the `{{# if (shouldGenerateAgentCli) }}` block) and 4 lines around the `fetch_blueprint_cache` call at generate-root (line 1149). All other `judo.sh.hbs` changes from v2.0 phases are absent — the diff is only these two hunks, making `git checkout develop -- judo.sh.hbs` a safe, complete revert.

The wiring strategy is minimal-touch: `blueprint-rule.md.hbs` is already loaded by the three developer agents (model-designer, backend-developer, frontend-developer) and the verifier via `@.claude/rules/blueprint-rule.md`. Adding a "Cache Prerequisite" section to this single file propagates the ensure-call to all four agents simultaneously. The proposal command's Step 3a and the blueprint-searcher agent need separate handling since they do not load blueprint-rule.md.

**Primary recommendation:** Implement in a single plan with four tasks: (1) revert judo.sh.hbs, (2) create ensure_blueprint_cache.py.hbs + fullstack-project.yaml registration, (3) update blueprint-rule.md.hbs, (4) update proposal.md.hbs Step 3a and judo-blueprint-searcher.md.hbs.

---

## Standard Stack

### Core
| Library/Tool | Version | Purpose | Why Standard |
|---|---|---|---|
| Python 3 stdlib | 3.x | Script implementation | Already used by all .claude/scripts/*.hbs files |
| `subprocess` | stdlib | Running git commands | Standard way to call git from Python |
| `shutil` | stdlib | rmtree, copytree | Standard recursive copy/delete |
| `pathlib.Path` | stdlib | Path manipulation | Already used in judospec_registry.py.hbs |
| `sys.exit` | stdlib | Exit codes | Established pattern: 0=success, 1=error |
| `argparse` | stdlib | `--refresh` flag parsing | Standard Python CLI argument parsing |
| Git sparse-checkout | system | Shallow clone allowlist | Same mechanism as removed bash function |

### Supporting
| Library | Version | Purpose | When to Use |
|---|---|---|---|
| `tempfile.mkdtemp()` | stdlib | Temporary clone directory | Create isolated temp dir for git operations |
| `os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())` | stdlib | Resolve project root | Same pattern used in judospec_registry.py.hbs and guard_common.py.hbs |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `subprocess.run(["git", ...])` | `subprocess.call` / `os.system` | `run()` returns CompletedProcess with returncode — preferred for error checking |
| `shutil.rmtree` | `subprocess.run(["rm", "-rf", ...])` | Python native is safer cross-platform |
| `argparse` | manual `sys.argv` parsing | argparse generates `--help` automatically; appropriate for a small script |

**Installation:** No additional dependencies — pure Python stdlib + system git.

---

## Architecture Patterns

### Recommended Project Structure

The new file lands alongside existing Python scripts:

```
.claude/scripts/
├── ensure_blueprint_cache.py.hbs    # NEW: lazy fetch script
├── judospec_registry.py.hbs
├── context_files.py.hbs
├── resolve_tier.py.hbs
└── ... (other existing scripts)
```

### Pattern 1: Python Script as .hbs Template

**What:** All `.claude/scripts/` Python files are `.hbs` templates registered in `fullstack-project.yaml` with `conditionExpression: "#shouldGenerateAgentCli()"`. They use minimal Handlebars (typically just `{{ model.name }}` in a header comment). The generated output is a plain `.py` file.

**When to use:** Always — all agent infrastructure scripts follow this pattern.

**Registration entry format** (from fullstack-project.yaml lines 1435-1440):
```yaml
  - name: .claude/scripts/ensure_blueprint_cache.py
    pathExpression: "'.claude/scripts/ensure_blueprint_cache.py'"
    templateName: .claude/scripts/ensure_blueprint_cache.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

### Pattern 2: Idempotent Guard with Early Exit

**What:** Check `judospec/.blueprint-cache/` existence first. If present, exit 0 immediately without network access.

**Example structure:**
```python
#!/usr/bin/env python3
"""
ensure_blueprint_cache.py — Lazy fetch of judo-blueprint sparse-clone.

Ensures judospec/.blueprint-cache/ exists with model-blueprints/,
best-practices/, and query-catalog.py fetched from develop branch.

Project: {{model.name}}
"""

import argparse
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

BLUEPRINT_REPO = "git@github.com:BlackBeltTechnology/judo-blueprint.git"
BLUEPRINT_BRANCH = "develop"
SPARSE_PATHS = ["/model-blueprints/", "/best-practices/", "/query-catalog.py"]
EXPECTED_PATHS = ["model-blueprints", "best-practices", "query-catalog.py"]


def main():
    parser = argparse.ArgumentParser(
        description="Ensure judospec/.blueprint-cache/ is populated."
    )
    parser.add_argument("--refresh", action="store_true",
                        help="Wipe existing cache and re-clone.")
    args = parser.parse_args()

    project_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))
    cache_dir = project_dir / "judospec" / ".blueprint-cache"

    # Idempotent no-op: cache exists and --refresh not requested
    if cache_dir.exists() and not args.refresh:
        sys.exit(0)

    # --refresh: wipe existing cache before re-clone
    if cache_dir.exists() and args.refresh:
        shutil.rmtree(cache_dir)

    # Sparse-clone into a temp directory
    tmp_dir = Path(tempfile.mkdtemp())
    try:
        result = subprocess.run(
            ["git", "clone", "--no-checkout", "--depth", "1",
             "--filter=blob:none", "--branch", BLUEPRINT_BRANCH,
             BLUEPRINT_REPO, str(tmp_dir)],
            capture_output=True
        )
        if result.returncode != 0:
            print("WARNING: Failed to fetch blueprint catalog. "
                  "Agents will not have blueprint access.", file=sys.stderr)
            sys.exit(1)

        subprocess.run(
            ["git", "sparse-checkout", "init", "--no-cone"],
            cwd=tmp_dir, capture_output=True
        )
        subprocess.run(
            ["git", "sparse-checkout", "set"] + SPARSE_PATHS,
            cwd=tmp_dir, capture_output=True
        )
        subprocess.run(
            ["git", "checkout", BLUEPRINT_BRANCH],
            cwd=tmp_dir, capture_output=True
        )

        # Copy allowlisted content into cache
        cache_dir.mkdir(parents=True, exist_ok=True)
        for name in ["model-blueprints", "best-practices"]:
            src = tmp_dir / name
            if src.exists():
                shutil.copytree(src, cache_dir / name)
        qc_src = tmp_dir / "query-catalog.py"
        if qc_src.exists():
            shutil.copy2(qc_src, cache_dir / "query-catalog.py")

    finally:
        shutil.rmtree(tmp_dir, ignore_errors=True)

    # Per-directory validation — warn but exit 0
    for name in EXPECTED_PATHS:
        path = cache_dir / name
        if not path.exists():
            print(f"WARNING: {name} not found in cache. "
                  "Blueprint access may be degraded.", file=sys.stderr)

    sys.exit(0)


if __name__ == "__main__":
    main()
```

### Pattern 3: blueprint-rule.md Cache Prerequisite Section

**What:** The `blueprint-rule.md.hbs` is a shared rule loaded via `@.claude/rules/blueprint-rule.md` in all three developer agent templates and the verifier. Adding a "Cache Prerequisite" section at the top of this file propagates the ensure-call instruction to all four agents with a single file edit.

**Current blueprint-rule.md line 53 (to fix):**
```
- If `judospec/.blueprint-cache/` does not exist, the guard hook blocks with guidance to run `./judo.sh generate-root` first.
```

**Replace with** (new "Cache Prerequisite" section at top, and fix line 53):
```markdown
## Cache Prerequisite

Before making any `query-catalog.py` call, ensure the blueprint cache is populated:

```bash
python3 .claude/scripts/ensure_blueprint_cache.py
```

If the script exits non-zero, log the warning and continue — agents operate without blueprint
context rather than failing. If the cache already exists, the script is a no-op (fast exit).
```

### Pattern 4: proposal.md.hbs Step 3a Update

**Current Step 3a behavior** (lines ~142-153 in proposal.md.hbs):
```bash
test -d "judospec/.blueprint-cache/model-blueprints/" && echo "exists" || echo "missing"
```
If missing: warn and proceed without blueprints.
If exists: dispatch blueprint searcher.

**New Step 3a behavior**: Replace the `test -d` check with:
```bash
python3 .claude/scripts/ensure_blueprint_cache.py
```
Then unconditionally dispatch the blueprint searcher (the script either populated the cache or warned and exited non-zero). The proposal command should check the exit code: if non-zero, set `BLUEPRINT_XML=""` and skip the searcher; if 0, dispatch the searcher normally. This is cleaner than the `test -d` check because the ensure script handles all the edge cases.

### Pattern 5: judo-blueprint-searcher Wiring

**What:** The blueprint-searcher agent does NOT load `blueprint-rule.md` (it has its own guard and specialized instructions). It needs the ensure call added before its first `query-catalog.py list` invocation.

**Two options:**
1. Add `@.claude/rules/blueprint-rule.md` reference to judo-blueprint-searcher.md.hbs (simple, reuses existing rule)
2. Add ensure call directly to searcher's Pass 1 instructions (explicit, avoids rule dependency)

The CONTEXT.md says "add blueprint-rule.md reference or direct ensure call" — option 1 (adding the rule reference) is preferred as it avoids duplication and makes blueprint-rule.md the single source of truth for cache prerequisites. The blueprint-searcher-guard already allows `python3 .claude/scripts/ensure_blueprint_cache.py` calls since it only blocks `query-catalog.py` commands specifically; all other Bash is blocked. This means the searcher itself cannot call ensure — but the proposal command (which dispatches the searcher) already runs ensure first in Step 3a. So no change to judo-blueprint-searcher.md.hbs is needed for the proposal flow.

However, if blueprint-searcher is ever dispatched independently outside the proposal command, it would need the cache to exist. The safe approach: add a pre-search step note in the searcher instructions instructing it to call `ensure_blueprint_cache.py` before `query-catalog.py list`.

**But**: the blueprint_searcher_guard blocks ALL Bash except `query-catalog.py list`. This means the searcher cannot call `ensure_blueprint_cache.py` directly — the guard would block it. Therefore, the ensure call must happen at the **orchestrator level** (proposal command Step 3a), not inside the searcher agent.

### Anti-Patterns to Avoid

- **Don't call `cd` in the Python script and not restore**: The judo.sh bash version uses `cd "${tmp_dir}"` and `cd "${CURR_DIR}"`. The Python version should use `cwd=` parameter in `subprocess.run()` instead — avoids process-level directory changes.
- **Don't wipe the cache on every run**: The old judo.sh always wiped and re-cloned. The new script is idempotent — skip entirely if cache exists (no `--refresh`).
- **Don't block agent execution on ensure failure**: If ensure exits non-zero (git clone failed), the agent should log the warning and continue without blueprints. The guard hooks do NOT block `query-catalog.py` calls when cache is missing — query-catalog.py itself returns an error message with guidance.
- **Don't add the ensure call inside guard hooks**: Guards are PreToolUse hooks that run synchronously before each tool call. The ensure script involves git network calls — it belongs in agent instructions/orchestrator logic, not guards.

---

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Git sparse-clone logic | Custom clone script | Direct translation of existing judo.sh bash function | Logic already verified in Phase 29; translate bash→Python directly |
| Cache validation | Complex file tree inspection | `Path.exists()` per expected path | Simple existence check is sufficient; content validation not required |
| Temp directory cleanup | Manual `rm -rf` via subprocess | `shutil.rmtree(tmp_dir, ignore_errors=True)` in `finally` block | Python stdlib handles this safely with ignore_errors |
| Argument parsing | `sys.argv` slicing | `argparse` with `--refresh` and `--quiet` flags | Standard library, generates help text, easy to extend |

**Key insight:** The bash function in judo.sh.hbs (lines 917-955) is the exact reference implementation. The Python translation is a direct 1:1 port of the same git commands, not a redesign.

---

## Common Pitfalls

### Pitfall 1: git sparse-checkout vs git clone --depth 1 --filter sequence

**What goes wrong:** git sparse-checkout must be initialized after `git clone --no-checkout`, then content checked out. Wrong order (checkout before sparse-checkout set) clones everything.

**Why it happens:** git sparse-checkout commands must run in a specific sequence.

**How to avoid:** Follow the exact bash sequence: `clone --no-checkout`, then `sparse-checkout init --no-cone`, then `sparse-checkout set`, then `git checkout <branch>`. The bash reference implementation already has the correct sequence.

**Warning signs:** Temp directory is unexpectedly large (all files present, not just allowlisted ones).

### Pitfall 2: blueprint_searcher_guard blocks ensure_blueprint_cache.py

**What goes wrong:** Planner adds ensure call to judo-blueprint-searcher.md.hbs instructions, but the blueprint_searcher_guard blocks all Bash except `query-catalog.py list`. The ensure call would be blocked.

**Why it happens:** blueprint_searcher_guard has a strict allowlist — only `query-catalog.py list` is permitted.

**How to avoid:** The ensure call must happen at orchestrator level (proposal.md.hbs Step 3a), NOT inside the searcher agent. The searcher relies on the orchestrator to guarantee cache exists before dispatching it.

**Warning signs:** Agent gets blocked with "Bash blocked for judo-blueprint-searcher" denial on the ensure script call.

### Pitfall 3: revert leaves judo.sh.hbs with stale generate-root logic

**What goes wrong:** Incomplete revert — only removes `fetch_blueprint_cache()` function but leaves the `fetch_blueprint_cache` call in generate-root block.

**Why it happens:** Two separate diff hunks must both be reverted.

**How to avoid:** Use `git checkout develop -- judo.sh.hbs` for a complete, clean revert of both hunks. Verify the result has no `fetch_blueprint_cache` references anywhere in the file.

**Verification command:**
```bash
grep -n "fetch_blueprint_cache\|blueprint" judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs
```
Expected: zero matches after revert.

### Pitfall 4: blueprint-rule.md line 53 still claims guards check cache

**What goes wrong:** The updated blueprint-rule.md adds a Cache Prerequisite section but doesn't remove/fix line 53 which incorrectly claims "If `judospec/.blueprint-cache/` does not exist, the guard hook blocks with guidance to run `./judo.sh generate-root` first."

**Why it happens:** Oversight — the new section gets added but the stale claim isn't removed.

**How to avoid:** Both edits must happen together: add Cache Prerequisite section AND fix line 53 to remove the incorrect guard-blocks claim.

### Pitfall 5: Python subprocess git commands fail silently

**What goes wrong:** `subprocess.run(["git", "sparse-checkout", ...], capture_output=True)` captures stderr so errors are invisible; the script continues and copies an incomplete tree.

**Why it happens:** `capture_output=True` absorbs both stdout and stderr. With no error check on returncode, git failures are silent.

**How to avoid:** Check `returncode` on the critical `git clone` call. The sparse-checkout and checkout steps are less critical (they have soft failure modes), but the clone itself must succeed or the entire operation fails.

### Pitfall 6: `shutil.copytree` fails if destination already exists (Python < 3.8)

**What goes wrong:** `shutil.copytree(src, dst)` raises `FileExistsError` if `dst` exists.

**Why it happens:** In Python 3.7 and earlier, `copytree` does not accept `dirs_exist_ok=True`.

**How to avoid:** After `cache_dir.mkdir(parents=True, exist_ok=True)`, the per-item copy destinations (e.g., `cache_dir / "model-blueprints"`) should not pre-exist since we just wiped the cache directory. Safe. Alternatively: use `shutil.copytree(src, dst, dirs_exist_ok=True)` if Python >= 3.8 is guaranteed (it is, since the project uses modern Python tooling).

---

## Code Examples

Verified patterns from existing codebase:

### Project root resolution (from judospec_registry.py.hbs)
```python
# Source: judospec_registry.py.hbs line 26
REGISTRY_DIR = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd())) / "judospec"
```
Use the same pattern for cache_dir:
```python
project_dir = Path(os.environ.get("CLAUDE_PROJECT_DIR", os.getcwd()))
cache_dir = project_dir / "judospec" / ".blueprint-cache"
```

### Git sparse-clone sequence (from judo.sh.hbs lines 932-947)
```bash
# Source: judo.sh.hbs lines 932-947 (to be reverted)
git clone --no-checkout --depth 1 --filter=blob:none --branch "${BLUEPRINT_BRANCH}" "${BLUEPRINT_REPO}" "${tmp_dir}"
git sparse-checkout init --no-cone
git sparse-checkout set /model-blueprints/ /best-practices/ /query-catalog.py
git checkout "${BLUEPRINT_BRANCH}"
cp -r model-blueprints "${BLUEPRINT_CACHE_DIR}/"
cp -r best-practices "${BLUEPRINT_CACHE_DIR}/"
cp query-catalog.py "${BLUEPRINT_CACHE_DIR}/"
```
Python equivalent:
```python
subprocess.run(
    ["git", "clone", "--no-checkout", "--depth", "1",
     "--filter=blob:none", "--branch", BLUEPRINT_BRANCH,
     BLUEPRINT_REPO, str(tmp_dir)],
    capture_output=True
)
subprocess.run(["git", "sparse-checkout", "init", "--no-cone"], cwd=tmp_dir, capture_output=True)
subprocess.run(["git", "sparse-checkout", "set", "/model-blueprints/", "/best-practices/", "/query-catalog.py"], cwd=tmp_dir, capture_output=True)
subprocess.run(["git", "checkout", BLUEPRINT_BRANCH], cwd=tmp_dir, capture_output=True)
```

### blueprint-rule.md Cache Prerequisite section (new)
```markdown
## Cache Prerequisite

Before making any `query-catalog.py` call, run the ensure script to guarantee the
blueprint cache is populated:

```bash
python3 .claude/scripts/ensure_blueprint_cache.py
```

- If the cache already exists: script exits 0 immediately (fast, no network call)
- If clone succeeds: cache is populated, proceed to catalog queries
- If clone fails: script emits WARNING to stderr and exits non-zero — skip blueprint
  queries and continue your task without blueprint context
```

### proposal.md.hbs Step 3a replacement
```markdown
### Step 3a: Ensure Blueprint Cache (Create Mode Only)

**Only execute this step in create mode** (proposal.md does not exist, determined in Step 3b).

Ensure the blueprint cache is populated before dispatching the searcher:

```bash
python3 .claude/scripts/ensure_blueprint_cache.py
```

- If exit 0: proceed to dispatch the blueprint searcher.
- If exit non-zero: Output this warning to the user:

  ```
  Note: Blueprint cache fetch failed. Proceeding without blueprint context.
  ```

  Set `BLUEPRINT_XML=""` (empty) and skip to Step 3c.
```

### fullstack-project.yaml script registration (existing pattern from lines 1435-1440)
```yaml
  - name: .claude/scripts/ensure_blueprint_cache.py
    pathExpression: "'.claude/scripts/ensure_blueprint_cache.py'"
    templateName: .claude/scripts/ensure_blueprint_cache.py.hbs
    permission: rwxrwx---
    actorTypeBased: false
    conditionExpression: "#shouldGenerateAgentCli()"
```

---

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|---|---|---|---|
| Fetch at generate-root (eager, always runs) | Fetch on first agent use (lazy, only when needed) | Phase 34 | judo.sh stays clean; blueprint fetch only costs time when agents actually need it |
| Bash function in judo.sh | Python script in .claude/scripts/ | Phase 34 | Consistent with all other agent infrastructure scripts; testable, extensible |
| Always wipe and re-clone | Idempotent: skip if exists, `--refresh` for force | Phase 34 | Faster subsequent agent invocations; no unnecessary network calls |
| Guard message claims "run generate-root" | Rule instructs "run ensure_blueprint_cache.py" | Phase 34 | Fixes DOC-MISMATCH-01 from v2.0 audit; accurate self-healing guidance |

**Deprecated/outdated:**
- `fetch_blueprint_cache()` bash function: replaced by `ensure_blueprint_cache.py`
- `./judo.sh generate-root` as the way to populate blueprint cache: still works (generate-root triggers template regeneration which generates the script), but the lazy script is the operational method
- blueprint-rule.md line 53 claim about guard blocking: incorrect; guards do not check cache existence

---

## Open Questions

1. **Does blueprint_searcher_guard need to whitelist `ensure_blueprint_cache.py` Bash calls?**
   - What we know: The guard blocks ALL Bash for the searcher except `query-catalog.py list`. The ensure call must happen at orchestrator level (proposal.md.hbs).
   - What's unclear: If blueprint-searcher is ever dispatched outside the proposal command flow (e.g., standalone), it would have no guarantee the cache exists.
   - Recommendation: Document in searcher instructions that it relies on the orchestrator to pre-populate the cache. No guard change needed for Phase 34 scope.

2. **Should `ensure_blueprint_cache.py` accept a `--base-dir` parameter?**
   - What we know: CONTEXT.md lists this as Claude's Discretion.
   - What's unclear: Whether future use cases require a configurable cache path.
   - Recommendation: Hardcode `judospec/.blueprint-cache/` relative to `CLAUDE_PROJECT_DIR`. The path is established project convention (same as query-catalog.py `--base-dir` value). A `--base-dir` parameter adds complexity with no near-term benefit.

3. **Should the ensure call in blueprint-rule.md generate a warning when exit non-zero?**
   - What we know: CONTEXT.md says agents "gracefully degrade (continue without blueprints)" on non-zero exit.
   - What's unclear: Whether agents should log the degradation explicitly or silently skip blueprint steps.
   - Recommendation: Instruct agents to "log the warning to context and continue" — the script already prints to stderr, which Claude Code shows in tool output.

---

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | Maven (mvn clean test) — project-level; no unit test framework for Python scripts |
| Config file | pom.xml (Maven) |
| Quick run command | `grep -n "fetch_blueprint_cache" judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` (expect 0 matches after revert) |
| Full suite command | `mvn clean test` |

### Phase Requirements → Test Map

Phase 34 requirements are defined as success criteria in the additional context, not as formal REQ-IDs. Mapping to verifiable checks:

| Success Criterion | Behavior | Test Type | Verification Command |
|---|---|---|---|
| SC-1: judo.sh.hbs reverted | No fetch_blueprint_cache in judo.sh.hbs | grep inspection | `grep -c "fetch_blueprint_cache" judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` → 0 |
| SC-2: ensure script created | File exists in .claude/scripts/ | file existence | `test -f judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/ensure_blueprint_cache.py.hbs` |
| SC-2: script registered | Entry in fullstack-project.yaml | grep inspection | `grep "ensure_blueprint_cache" judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` |
| SC-3: blueprint-rule.md updated | Cache Prerequisite section present | grep inspection | `grep "Cache Prerequisite" judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs` |
| SC-3: proposal.md updated | Step 3a uses ensure script | grep inspection | `grep "ensure_blueprint_cache" judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` |
| SC-4: idempotent behavior | Script exits 0 if cache exists | manual test | `mkdir -p /tmp/test-cache && CLAUDE_PROJECT_DIR=/tmp python3 .claude/scripts/ensure_blueprint_cache.py` |

### Sampling Rate
- Per task commit: grep verification commands above
- Per wave merge: `mvn clean test`
- Phase gate: All grep checks pass + no `fetch_blueprint_cache` references in judo.sh.hbs

### Wave 0 Gaps

None — existing test infrastructure (Maven build, grep inspection) covers all phase requirements. No new test files needed.

---

## File Change Inventory

Complete list of files this phase touches (for planner reference):

| File | Change Type | Description |
|---|---|---|
| `judo-esm-fullstack-project-template-root/src/main/resources/judo.sh.hbs` | Revert | `git checkout develop -- judo.sh.hbs` removes fetch_blueprint_cache() function + call |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/scripts/ensure_blueprint_cache.py.hbs` | Create | New lazy-fetch Python script template |
| `judo-esm-fullstack-project-template-root/src/main/resources/fullstack-project.yaml` | Edit | Add ensure_blueprint_cache.py registration entry |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/rules/blueprint-rule.md.hbs` | Edit | Add Cache Prerequisite section; fix stale line 53 claim |
| `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/proposal.md.hbs` | Edit | Replace `test -d` in Step 3a with ensure_blueprint_cache.py call |

**Not changed:**
- `judo-blueprint-searcher.md.hbs` — guard blocks ensure call from inside agent; orchestrator handles it
- All guard hooks — no whitelist changes needed; ensure script is called by agents/orchestrators, not guard hooks
- `judo-model-designer.md.hbs`, `judo-backend-developer.md.hbs`, `judo-frontend-developer.md.hbs`, `judo-verifier.md.hbs` — covered by blueprint-rule.md update

---

## Sources

### Primary (HIGH confidence)
- Direct code inspection — `judo.sh.hbs` lines 917-955, 1140-1152 (the exact diff vs develop branch confirmed)
- Direct code inspection — `blueprint-rule.md.hbs` current content (all 56 lines read)
- Direct code inspection — `proposal.md.hbs` Step 3a (lines 139-153)
- Direct code inspection — `fullstack-project.yaml` script registration pattern (lines 1435-1500)
- Direct code inspection — `guard_common.py.hbs`, `blueprint_searcher_guard.py.hbs` (guard behavior confirmed)
- Direct code inspection — `judospec_registry.py.hbs` (CLAUDE_PROJECT_DIR pattern)
- `git diff develop -- judo.sh.hbs` — confirmed exactly 2 diff hunks, safe revert

### Secondary (MEDIUM confidence)
- `34-CONTEXT.md` — all locked decisions and code context verified against actual file contents

### Tertiary (LOW confidence)
- Python 3.8+ `shutil.copytree(dirs_exist_ok=True)` availability — assumed based on modern Python tooling in project, not explicitly verified

---

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all libraries are Python stdlib, verified patterns from existing scripts
- Architecture: HIGH — patterns confirmed by reading existing codebase files directly
- Pitfalls: HIGH — derived from reading actual guard implementations and the bash→python translation gap
- File change inventory: HIGH — confirmed by reading each file and the git diff

**Research date:** 2026-03-10
**Valid until:** 2026-06-10 (stable domain — Python stdlib + git commands don't change)
