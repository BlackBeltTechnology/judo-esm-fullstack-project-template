---
status: diagnosed
trigger: "hook-error-logging-audit: do ALL hooks log their errors somewhere, or is mermaid the only subsystem with error logging?"
created: 2026-02-20T00:00:00Z
updated: 2026-02-20T00:00:00Z
---

## Current Focus

hypothesis: CONFIRMED - Error logging is ad-hoc. Only mermaid hooks (2 of 24) use file-based logging. All others use stderr, silent swallow, or exit-code-only patterns.
test: Complete audit of all 24 hook templates
expecting: N/A - audit complete
next_action: Present findings

## Symptoms

expected: A consistent error logging policy across all JUDOSPEC hooks
actual: Only mermaid subsystem has file-based error logging; all other hooks rely on stderr (which Claude Code may or may not surface) or silently swallow errors
errors: Not a bug -- architecture audit question
reproduction: Read all hook templates to check their error handling patterns
started: Mermaid error logging was added in Phase 13

## Eliminated

(none -- this was a fact-finding audit, not hypothesis elimination)

## Evidence

- timestamp: 2026-02-20
  checked: All 24 .py.hbs hook files across guards/, validators/, mermaid/, context/, lifecycle/, registry/, decisions/
  found: Complete error handling inventory (see Resolution)
  implication: Logging policy is inconsistent -- only mermaid hooks use file logging

- timestamp: 2026-02-20
  checked: hook-conventions.md.hbs
  found: Defines 4 hook categories (guard/tracking/validator/utility) with exit code conventions but NO mention of file-based error logging
  implication: File logging is not part of the official convention -- it was added ad-hoc by the mermaid subsystem

- timestamp: 2026-02-20
  checked: judospec_registry.py.hbs DEFAULT_SETTINGS
  found: "logging.directory" defaults to "judospec/.logs" -- infrastructure exists for centralized logging
  implication: The settings already define a log directory, but only mermaid hooks use it

- timestamp: 2026-02-20
  checked: gitignore template and fullstack-project.yaml
  found: (1) gitignore has `judospec/.logs/*.log` pattern, (2) fullstack-project.yaml creates `judospec/.logs/.gitkeep`
  implication: The logs directory IS a recognized convention with proper gitignore/gitkeep -- it was designed to be used more broadly

- timestamp: 2026-02-20
  checked: lifecycle hooks (archive_change.py, phase_complete.py)
  found: Use Python logging module (logging.getLogger) with load_settings() for log level, but only to configure stdlib log level -- no file handler attached
  implication: These hooks set up logging infrastructure but it goes nowhere useful (defaults to stderr via basicConfig)

- timestamp: 2026-02-20
  checked: register_change.py
  found: Uses logging.getLogger() with load_settings() but same issue -- no file handler, all goes to stderr
  implication: Pattern of "loading log settings but not using file logging" is repeated

## Resolution

root_cause: |
  Error logging across JUDOSPEC hooks is INCONSISTENT. The infrastructure for centralized file logging exists
  (judospec/.logs/ directory with .gitkeep and .gitignore pattern, plus settings.json logging.directory config),
  but only the mermaid subsystem (2 of 24 hooks) actually uses file-based logging. The remaining 22 hooks fall
  into three patterns: (1) stderr-only, (2) silent swallow, or (3) Python logging module configured but with no
  file handler. The hook-conventions.md defines exit code behavior but says nothing about error logging destinations.

fix: N/A (exploration only)
verification: N/A
files_changed: []

---

# FULL AUDIT RESULTS

## Hook Inventory by Category

### 1. GUARD HOOKS (PreToolUse, fail-closed) -- 10 hooks

| Hook | Error Handling | Error Destination | Exit on Error | Has File Logging |
|------|----------------|-------------------|---------------|-----------------|
| `guard_common.py` (shared lib) | `except (json.JSONDecodeError, Exception)` -> `block_response()` | stderr (via `print(..., file=sys.stderr)` in `block_response()`) | exit 2 (block) | NO |
| `guard_model_read.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `guard_model_query.py` | Delegates to guard_common for parse; explicit checks for model path | stderr (via guard_common) | exit 2 (block) | NO |
| `model_designer_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `git_manager_guard.py` | Delegates to guard_common; `except Exception: return None` in `get_current_branch()` | stderr (via guard_common); branch detection failure: blocks with explanation | exit 2 (block); branch check exception: swallowed silently (returns None, then blocks) | NO |
| `proposal_writer_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `frontend_researcher_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `model_researcher_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `backend_researcher_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `verifier_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |
| `backpropagator_guard.py` | Delegates to guard_common | stderr (via guard_common) | exit 2 (block) | NO |

**Pattern:** All guards use `block_response()` from `guard_common.py` which prints XML denial to stderr and exits 2. This is CORRECT per hook-conventions.md. No file logging needed for guards because the blocking message reaches Claude directly via stderr.

### 2. VALIDATOR HOOKS (PostToolUse, feedback) -- 5 hooks

| Hook | Error Handling | Error Destination | Exit on Error | Has File Logging |
|------|----------------|-------------------|---------------|-----------------|
| `summarizer_validator.py` | `except (json.JSONDecodeError, AttributeError)` -> returns `("", "")` | stderr (for validation failures: `print(msg, file=sys.stderr)`) | exit 0 on parse error; exit 2 on validation failure | NO |
| `proposal_writer_validator.py` | `except (json.JSONDecodeError, AttributeError)` -> returns `("", "")` | stderr (for validation failures) | exit 0 on parse error; exit 2 on validation failure | NO |
| `researcher_validator.py` | `except (json.JSONDecodeError, AttributeError)` -> returns `("", "")` | stderr (for validation failures) | exit 0 on parse error; exit 2 on validation failure | NO |
| `verifier_validator.py` | `except (json.JSONDecodeError, AttributeError)` -> returns `("", "")` | stderr (for validation failures) | exit 0 on parse error; exit 2 on validation failure | NO |
| `backpropagator_validator.py` | `except (json.JSONDecodeError, AttributeError)` -> returns `("", "")` | stderr (for validation failures) | exit 0 on parse error; exit 2 on validation failure | NO |

**Pattern:** All validators have identical error handling. JSON parse errors are silently swallowed (exit 0). Validation failures print to stderr + exit 2 (feedback to agent). No file logging. This is CORRECT per convention, though parse errors are invisible.

### 3. MERMAID HOOKS (Utility, fail-open) -- 3 hooks

| Hook | Error Handling | Error Destination | Exit on Error | Has File Logging |
|------|----------------|-------------------|---------------|-----------------|
| `mermaid/inject.py` | `except json.JSONDecodeError` -> stderr + continue JSON | stderr only | exit 0 always | **NO** |
| `mermaid/strip.py` | Outer `try/except` wraps `_run()`; inner `except json.JSONDecodeError` | **FILE** (`judospec/.logs/mermaid-hooks.log`) + stderr | exit 0 always | **YES** (13 log_error() call sites) |
| `mermaid/whole_model.py` | Outer `try/except` wraps `_run()`; multiple specific catches | **FILE** (`judospec/.logs/mermaid-hooks.log`) + stderr | exit 0 always | **YES** (10 log_error() call sites) |

**Pattern:** INCONSISTENT even within the mermaid subsystem. `inject.py` (PreToolUse) only uses stderr. `strip.py` and `whole_model.py` both define a `log_error()` helper that writes to `judospec/.logs/mermaid-hooks.log`. The two file-logging hooks also print key errors to stderr (dual output).

### 4. TRACKING HOOKS (PostToolUse/Stop, fail-open) -- 4 hooks

| Hook | Error Handling | Error Destination | Exit on Error | Has File Logging |
|------|----------------|-------------------|---------------|-----------------|
| `registry/track_files.py` | `except json.JSONDecodeError` -> `return 0`; `except Exception: pass` on registry update | **SILENTLY SWALLOWED** (both parse errors and registry errors) | exit 0 always | NO |
| `registry/register_change.py` | `except json.JSONDecodeError` -> stderr; `except Exception` on upsert -> stderr | stderr (via `print(f"Warning: ...", file=sys.stderr)`) | exit 0 always | NO |
| `lifecycle/phase_complete.py` | `except json.JSONDecodeError` -> `input_data = {}`; `except Exception` -> stderr | stderr (via `print(f"Failed to update phase: ...", file=sys.stderr)`) | exit 0 always | NO |
| `lifecycle/archive_change.py` | `except json.JSONDecodeError` -> `input_data = {}`; `except Exception` -> stderr | stderr (via `print(f"Failed to archive: ...", file=sys.stderr)`) | exit 0 always | NO |

**Pattern:** Three of four tracking hooks use stderr for warnings. `track_files.py` SILENTLY SWALLOWS ALL ERRORS -- the most problematic pattern. Both lifecycle hooks use Python's `logging` module (call `load_settings()` and set log level) but never attach a file handler, so it all goes to stderr via `basicConfig`.

### 5. CONTEXT/DECISION HOOKS (Utility, fail-open) -- 2 hooks

| Hook | Error Handling | Error Destination | Exit on Error | Has File Logging |
|------|----------------|-------------------|---------------|-----------------|
| `context/inject_change_context.py` | `except json.JSONDecodeError` -> `pass_through()` (exit 0); `except (ImportError, Exception)` -> swallowed | **SILENTLY SWALLOWED** (both JSON parse errors and registry lookup failures) | exit 0 always | NO |
| `decisions/format_agent_decision.py` | `except json.JSONDecodeError` -> exit 0; `except (FileNotFoundError, PermissionError)` -> warning via logging | stderr (via Python `logging.warning`) | exit 0 always | NO |

**Pattern:** Mixed. Context injection silently swallows errors. Decision formatter uses Python logging to stderr.

---

## Summary Statistics

| Question | Answer |
|----------|--------|
| Total hooks audited | 24 (10 guards + 5 validators + 3 mermaid + 4 tracking + 2 utility) |
| Hooks with file-based error logging | **2** (`mermaid/strip.py`, `mermaid/whole_model.py`) |
| Hooks that silently swallow errors | **3** (`track_files.py`, `inject_change_context.py`, `mermaid/inject.py` for parse errors) |
| Hooks that print to stderr | **19** (all guards via block_response, all validators for failures, lifecycle hooks, register_change, format_agent_decision, mermaid strip/whole_model also stderr) |
| Hooks using Python logging module | **4** (`archive_change.py`, `phase_complete.py`, `register_change.py`, `format_agent_decision.py`) but none attach a file handler |
| Consistent pattern within category? | Guards: YES. Validators: YES. Mermaid: NO (inject differs). Tracking: NO (track_files is outlier). Utility: NO. |

## Infrastructure Analysis

### `judospec/.logs/` directory convention

| Aspect | Status |
|--------|--------|
| `.gitkeep` created by template? | YES (in `fullstack-project.yaml`) |
| `.gitignore` pattern for `*.log`? | YES (`judospec/.logs/*.log` in gitignore template) |
| `settings.json` reference? | YES (`DEFAULT_SETTINGS["logging"]["directory"] = "judospec/.logs"`) |
| Actually used by hooks? | Only by 2 of 24 hooks (both mermaid) |

**Key finding:** The log directory infrastructure was clearly designed to be used project-wide, but only the mermaid subsystem adopted it.

### Python `logging` module adoption

Four hooks (`archive_change`, `phase_complete`, `register_change`, `format_agent_decision`) import and configure the Python `logging` module, including reading the log level from settings. But none of them add a `FileHandler` pointing at `judospec/.logs/`. The configuration effort is wasted -- all logging goes to stderr via the default `basicConfig` handler.

---

## Recommendations (for reference, NOT to be implemented now)

### What SHOULD the logging policy be?

1. **Guards need NO file logging** -- their stderr output reaches Claude directly as the blocking reason. The current pattern is correct and sufficient.

2. **Validators need NO file logging** -- same rationale. Validation failures go to stderr -> Claude receives feedback. Parse errors that are silently swallowed are acceptable (fail-open by design).

3. **Tracking/utility hooks SHOULD have file logging** -- these hooks run silently in the background. When they fail, nobody knows. `track_files.py` silently dropping file tracking is invisible. Lifecycle hooks that fail to update the registry are invisible. These are the hooks that would benefit most from file-based logging.

4. **Mermaid hooks already do it right** -- `strip.py` and `whole_model.py` have the right pattern: log to file for debugging, print critical errors to stderr for immediate visibility, never block execution. `inject.py` should adopt the same pattern for consistency.

5. **Suggested standard pattern for tracking/utility hooks:**
   ```python
   def log_error(hook_name: str, message: str):
       """Log error to judospec/.logs/hooks.log (or category-specific log)."""
       try:
           log_dir = Path("judospec/.logs")
           log_dir.mkdir(parents=True, exist_ok=True)
           timestamp = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
           with open(log_dir / "hooks.log", "a") as f:
               f.write(f"[{timestamp}] [{hook_name}] {message}\n")
       except Exception:
           pass
   ```

6. **The 4 hooks using Python `logging` module should either:**
   - Add a `FileHandler` pointing at `judospec/.logs/` (to make the configuration useful), OR
   - Drop the `logging` module setup and use the simpler `log_error()` pattern for consistency with mermaid hooks.

### Priority for adding file logging (by impact of silent failures)

| Priority | Hook | Why |
|----------|------|-----|
| HIGH | `track_files.py` | Silently swallows ALL errors -- file tracking can break invisibly |
| HIGH | `inject_change_context.py` | Silently swallows registry lookup failures -- context injection can fail invisibly |
| MEDIUM | `register_change.py` | Uses stderr but errors may be lost in verbose output |
| MEDIUM | `phase_complete.py` | Uses stderr but phase transitions may fail silently |
| MEDIUM | `archive_change.py` | Uses stderr but archive failures may be missed |
| LOW | `mermaid/inject.py` | Minor -- only loses mermaid flag injection errors |
| NONE | All guards | stderr is sufficient (message reaches Claude) |
| NONE | All validators | stderr is sufficient (message reaches Claude or is correctly ignored) |
