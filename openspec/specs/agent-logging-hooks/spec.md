## REMOVED Requirements

### Requirement: Custom agent logger hook
**Reason**: The custom `agent-logger.py` hook duplicates functionality already provided by Claude Code's native logging infrastructure at `~/.claude/projects/`. Maintaining parallel logging systems creates consistency issues and unnecessary complexity.

**Migration**:
- Session logs are available in Claude Code's native storage at `~/.claude/projects/<project-path>/`
- The new registry system (`registry.db`) stores `native_log_dir` pointers to these logs
- Access historical logs via the `get_tasks.py` script or directly from native storage
- No action required for existing logs; they remain accessible in their original location

### Requirement: State database direct storage
**Reason**: The custom `state.db` approach of storing task data directly is replaced by the Registry Indexing Pattern, which stores pointers to native storage instead of duplicating data.

**Migration**:
- Task data is now sourced from Claude Code's native `~/.claude/tasks/<session_uuid>/`
- `registry.db` serves as an index mapping Change IDs to Session UUIDs
- Existing `state.db` files can be deleted after v3 migration
- Use `get_tasks.py` to fetch task data from native storage

### Requirement: CLAUDE_ENV_FILE injection
**Reason**: Shell-based environment variable injection for session state is fragile, requires wrapper scripts, and doesn't support cross-session portability.

**Migration**:
- Session context is now stored in `registry.db` columns: `session_uuid`, `active_phase`, `last_command`
- Use `/judospec:resume` to restore session state via Clone & Hydrate pattern
- Remove any shell wrapper scripts that set `CLAUDE_ENV_FILE`
- No environment variables required for JUDOSPEC v3 operation
