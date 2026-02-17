# Design: XML Schema for judo-frontend-developer Agent

## Executive Summary

The **judo-frontend-developer** agent creates and customizes React frontend code within JUDO applications. It produces TypeScript components, custom hooks, theme customizations, i18n translations, and Pandino service registrations. The orchestrator needs to track what frontend artifacts were created/modified to enable dual-write to `tasks.md` and git commit aggregation.

**Recommendation:** Use **task_id + files_modified** from the core schema, with **optional i18n_keys_added** extension for translation tracking.

---

## Agent Overview

### Agent Definition
File: `/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs`

### Core Responsibilities

1. **Hook System**: Create custom React hooks (Data, UI, Table, Action, Navigation, Validation)
2. **Hook Registration**: Register hooks in `application-customizer.tsx` via Pandino DI
3. **UI Customization**: Material-UI theming, custom components, component replacement
4. **i18n**: Add/modify translation keys in `public/i18n/*.json` files
5. **Build Execution**: Run `mvn clean install` or `pnpm run build`

### File Locations
```
application/frontend-react/{{ modelName }}__{{ actorFqn }}/
├── src/custom/
│   ├── application-customizer.tsx       # Pandino hook registration
│   ├── hooks/                           # Custom hooks
│   ├── components/                      # Custom React components
│   └── config/                          # Configuration (app-config.ts, etc.)
├── src/theme/                           # Theme customizations
├── public/i18n/                         # Translation files
└── target/                              # Build output (JAR)
```

### Task Types

| Task Type | Example | Creates | Modifies |
|-----------|---------|---------|----------|
| `create-hook` | Create custom validation hook | `useEmailValidation.ts` | `application-customizer.tsx` |
| `debug` | Fix build error, verify hook registration | Varies | Varies |
| `extract-ui` | Generate UI documentation | `ui-structure.md` | N/A |
| `customize-theme` | Adjust MUI theme colors/spacing | N/A | `src/theme/theme.ts` |
| `add-translations` | Localize UI strings | N/A | `public/i18n/application_*.json` |

---

## Framework Knowledge Base Assessment

### What Frontend Architecture Produces

From `/home/botond/Desktop/judospec/judo-framework/frontend/` documentation:

1. **Hook System** (6 types):
   - Data hooks: Fetch/filter/transform data
   - UI hooks: Render customization
   - Table hooks: Row highlighting, filtering
   - Action hooks: Button/form behavior
   - Navigation hooks: Page navigation control
   - Validation hooks: Field validation

2. **Component Registration**:
   - All hooks must register in `application-customizer.tsx`
   - Registration uses `context.registerService<T>(INTERFACE_KEY, hook, { component: 'TargetComponent' })`
   - Service properties enable targeting specific components

3. **Translation Management** (i18n):
   - Flat key structure: `entities.Entity.Component.field`
   - Separate files per language: `application_en-US.json`, `application_hu-HU.json`
   - System translations: `system_*.json` (JUDO platform UI)

4. **Build Process**:
   - Full build: `mvn clean install` (generates code + compiles + creates JAR)
   - Quick build: `pnpm run build` (Vite compilation only)
   - Auto-deploys to Karaf when running

5. **Theming**:
   - Material-UI theme customization in `src/theme/`
   - Global overrides via `createTheme()`
   - Sub-theme hooks for component-scoped styling

### Advanced Patterns Discovered

From `advanced-patterns.md`:

- **Error Interceptor Pattern**: Custom `ERROR_HANDLER_HOOK_INTERFACE_KEY` for error handling
- **Table Row Highlighting**: Conditional row styling via `TABLE_ROW_HIGHLIGHTING_HOOK_INTERFACE_KEY`
- **Component Replacement**: Replace entire components via `CUSTOM_COMPONENT_HOOK_INTERFACE_KEY`
- **Cascade Loading**: Dependent field loading via `BLUR_ACTION_HOOK_INTERFACE_KEY`
- **PostRefresh Hooks**: Refresh validation/calculations via `POST_REFRESH_ACTION_HOOK_INTERFACE_KEY`
- **Custom Configuration**: App-level settings in `src/custom/config/app-config.ts`

---

## Current XML Output (Observed)

From agent definition:
```xml
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>complete</status>
  <reason>Custom validation hook created and registered</reason>
  <artifacts>
    <artifact>application/frontend-react/myapp__admin/src/custom/hooks/useEmailValidation.ts</artifact>
    <artifact>application/frontend-react/myapp__admin/src/custom/application-customizer.tsx</artifact>
  </artifacts>
</agent_result>
```

**Observed fields:** `agent`, `status`, `reason`, `artifacts`

**Missing fields:** `task_id`, `files_modified` with action attributes

---

## Orchestrator Consumption Points

From `apply.md.hbs` wave loop (Step 5):

1. **Task Dispatch** (line 304-320):
   - Agent receives `task_id` context in prompt
   - Expected to return `<agent_result>` with status and artifacts

2. **Dual-Write to tasks.md** (line 325-340):
   - Parse `<agent_result>` artifacts
   - Update tasks.md with `status: completed` for task ID
   - Aggregates files across all wave tasks

3. **Git Commit File List** (Step 9):
   - Aggregate `<files_modified>` across all completed tasks
   - Build comprehensive file list for commit message
   - Supplement `track_files.py` registry data

4. **Verification Gaps** (Step 7):
   - Verifier may check: "Are frontend components registered?" → requires knowing what components exist
   - Verifier may check: "Are translations complete?" → requires knowing what i18n keys were added

5. **Cascade Failure** (line 342-351):
   - On failure, mark dependent tasks as failed
   - Uses agent result to determine failure reason

---

## Gap Analysis

### What Design.md Provides (Sufficient)

1. **task_id**: Maps agent work to orchestrator task tracking ✓
2. **files_modified[@action]**: Lists created/modified/deleted files ✓
3. **artifacts**: Lists all deliverables ✓
4. **status**: complete|blocked|error ✓
5. **reason**: Human-readable summary ✓

### Missing Fields (Frontend-Specific)

The orchestrator may need:

1. **i18n_keys_added** (OPTIONAL):
   - Used by verification step to validate translation coverage
   - Helps backpropagator identify incomplete localizations
   - Example: `{ "en-US": ["entities.User.email"], "hu-HU": [...] }`
   - **Status**: NICE-TO-HAVE, not critical for wave execution

2. **component_registrations** (OPTIONAL):
   - Document which hooks were registered in `application-customizer.tsx`
   - Used by verification to check "hook is registered"
   - Example: `{ "useEmailValidation": "VALIDATION_HOOK", "MyCustomButton": "COMPONENT_REPLACEMENT" }`
   - **Status**: NICE-TO-HAVE, helps verification but files_modified covers it

3. **build** (CONDITIONAL):
   - Only if agent ran `mvn clean install` or `pnpm run build`
   - Captures exit_code, log_path for failure diagnosis
   - Already defined in design.md for build-executing agents
   - **Status**: CONDITIONAL, use design.md schema

### What Falls Under Existing Schema

| Frontend Artifact | Handled By | Notes |
|-------------------|-----------|-------|
| `useMyHook.ts` | `files_modified` | Created file |
| `application-customizer.tsx` | `files_modified` | Modified file |
| `src/theme/theme.ts` | `files_modified` | Modified file |
| `public/i18n/app_en-US.json` | `files_modified` | Modified file (new keys added) |
| `mvn build.log` | `build` extension | If build ran |
| Build JAR | `artifacts` list | Output deliverable |

---

## Recommended XML Schema

### Minimal (Sufficient for Orchestrator)

```xml
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>complete|blocked|error</status>
  <reason>string (required)</reason>
  <task_id>T2</task_id>
  <artifacts>
    <artifact>application/frontend-react/myapp__admin/src/custom/hooks/useMyHook.ts</artifact>
    <artifact>application/frontend-react/myapp__admin/target/myapp__admin-1.0.jar</artifact>
  </artifacts>
  <files_modified>
    <file action="created">application/frontend-react/myapp__admin/src/custom/hooks/useMyHook.ts</file>
    <file action="created">application/frontend-react/myapp__admin/src/custom/components/CustomButton.tsx</file>
    <file action="modified">application/frontend-react/myapp__admin/src/custom/application-customizer.tsx</file>
    <file action="modified">application/frontend-react/myapp__admin/src/theme/theme.ts</file>
    <file action="modified">application/frontend-react/myapp__admin/public/i18n/application_en-US.json</file>
  </files_modified>
</agent_result>
```

### Optional: Enhanced (With Build Info)

If the agent ran a build:

```xml
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>complete</status>
  <reason>Custom hook created, registered, and built successfully</reason>
  <task_id>T2</task_id>
  <artifacts>
    <artifact>application/frontend-react/myapp__admin/target/myapp__admin-1.0.jar</artifact>
  </artifacts>
  <files_modified>
    <file action="created">application/frontend-react/myapp__admin/src/custom/hooks/useMyHook.ts</file>
    <file action="modified">application/frontend-react/myapp__admin/src/custom/application-customizer.tsx</file>
  </files_modified>
  <build>
    <phase>build</phase>
    <exit_code>0</exit_code>
    <log_path>judospec/changes/customer-feature/logs/frontend-build.log</log_path>
  </build>
</agent_result>
```

### On Failure (Build Error)

```xml
<agent_result>
  <agent>judo-frontend-developer</agent>
  <status>error</status>
  <reason>TypeScript compilation failed: missing type definition</reason>
  <task_id>T2</task_id>
  <error_context>Could not find a declaration file for module '@judo/web-react'</error_context>
  <build>
    <phase>build</phase>
    <exit_code>1</exit_code>
    <log_tail>
[ERROR] src/custom/hooks/useMyHook.ts:2:1 - error TS2688: Cannot find type definitions for package.
[ERROR] Ensure package is installed and @types package exists.
    </log_tail>
    <log_path>judospec/changes/customer-feature/logs/frontend-build.log</log_path>
  </build>
</agent_result>
```

---

## Per-Agent `--output-fields` Summary

```yaml
judo-frontend-developer: "agent,status,task_id,artifacts,files_modified,reason,build"
```

**Breakdown:**
- `agent` (core): Always "judo-frontend-developer"
- `status` (core): complete|blocked|error
- `task_id` (wave execution): Maps to orchestrator task entry
- `artifacts` (core): Deliverable files (JARs, output docs)
- `files_modified` (code-producing): Track created/modified files for git commit
- `reason` (core): Human-readable completion/failure message
- `build` (conditional): Only if agent executed a build command

---

## Implementation Checklist

### For judo-frontend-developer.md.hbs Agent

1. **Add task_id to prompt context:**
   - Receive `Task ID: <id>` in the task context
   - Include it in the `<agent_result>` output

2. **Enhance <agent_result> XML:**
   - Add `<task_id>` element
   - Add `<files_modified>` element with action attributes
   - Optionally add `<build>` element if build runs

3. **Track file operations:**
   - When creating hooks: record as `action="created"`
   - When modifying `application-customizer.tsx`: record as `action="modified"`
   - When modifying i18n files: record as `action="modified"`
   - When modifying theme: record as `action="modified"`

4. **Build execution (if applicable):**
   - Capture exit_code from `mvn clean install` or `pnpm run build`
   - If exit_code != 0: include `<build>` with log_path and error summary
   - Store full log to `judospec/changes/<change-id>/logs/frontend-build.log`

### For apply.md.hbs Orchestrator

1. **Wave loop parsing** (Step 5.d-e):
   - Parse `<files_modified>` from agent result
   - Extract `<task_id>` for verification
   - Handle `<build>` exit_code to cascade-fail on non-zero

2. **Dual-write aggregation** (Step 5.d & Step 9):
   - Collect all `files_modified` across completed tasks
   - Build comprehensive list for git commit file list

3. **Verification integration** (Step 7):
   - Verifier can use `files_modified` to check: "was hook file created?"
   - Verifier can check git diff to verify i18n completeness

### For verifier (judo-verifier) Extension

1. **File presence checks:**
   - Verify hook files exist: check if `src/custom/hooks/*.ts` files are in git
   - Verify registration: check `application-customizer.tsx` contains service registrations

2. **i18n completeness (OPTIONAL):**
   - Compare `i18n_keys_added` (if provided) against actual translation file changes
   - Flag incomplete localizations

3. **Build artifact checks:**
   - Verify JAR was created in `target/`
   - Verify deployment to Karaf if running

---

## Schema Field Matrix

| Field | Frontend | Required | Source | Use Case |
|-------|----------|----------|--------|----------|
| `agent` | ✓ | Yes | Constant | Identify agent |
| `status` | ✓ | Yes | Agent execution | Wave loop exit decision |
| `reason` | ✓ | Yes | Agent summary | User-facing message |
| `task_id` | ✓ | Wave tasks | Task context | Map to orchestrator task, TaskUpdate |
| `artifacts` | ✓ | Always | File operations | List deliverables |
| `files_modified` | ✓ | Code produced | File write/edit ops | Git commit aggregation |
| `build` | ~ | Conditional | Build execution | Failure diagnosis, exit code cascade |
| `i18n_keys_added` | ~ | Optional | i18n file mods | Verification completeness (future) |
| `component_registrations` | ~ | Optional | Code analysis | Verification hook registration (future) |

**Legend:** ✓ = Recommended | ~ = Optional/Future

---

## Architecture Principles

1. **File Tracking Accuracy:**
   - Every file created/modified by agent must appear in `files_modified`
   - Helps orchestrator verify dual-write to tasks.md and git commit

2. **Build Transparency:**
   - If agent executes build (`mvn clean install`), always return `<build>` block
   - Exit code determines cascade-fail behavior
   - Log path enables offline diagnostics

3. **Translation Tracking (Future):**
   - Currently files_modified covers i18n changes
   - Optional `i18n_keys_added` for future verification step enhancement

4. **Verification Alignment:**
   - Verifier can cross-check `files_modified` against actual filesystem
   - Verifier can validate hook registrations by searching application-customizer.tsx
   - Verifier can validate i18n by comparing language file keys

---

## Related Documentation

- **Agent definition:** `/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-frontend-developer.md.hbs`
- **Orchestrator:** `/judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judospec/apply.md.hbs` (Step 5 wave loop)
- **Core schema:** `/openspec/changes/xml-schema-additions/design.md`
- **Verification:** `/judo-esm-fullstack-project-template-root/src/main/resources/.claude/agents/judo-verifier.md.hbs`
- **Frontend framework:** `/home/botond/Desktop/judospec/judo-framework/frontend/`

---

## Decision Summary

**ADOPT:** Use `task_id + files_modified` from `design.md` **core schema**, with **optional `build` extension** for build execution tracking.

**RATIONALE:**
1. Both fields already defined in design.md, no new schema needed
2. `files_modified[@action]` fully captures frontend file operations
3. `build` extension handles conditional build output
4. Optional `i18n_keys_added` deferred for future verification enhancements
5. Minimal disruption to existing orchestrator wave loop

**Implementation Impact:** Agent adds 3 XML blocks (`<task_id>`, `<files_modified>`, optional `<build>`), orchestrator unchanged.
