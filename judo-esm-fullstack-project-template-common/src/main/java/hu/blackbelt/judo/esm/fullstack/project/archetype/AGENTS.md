# archetype — template helpers

| File | Purpose |
|---|---|
| `EsmProjectHelper.java` | `@TemplateHelper` string/path helpers: `plainName`, `pathName`, `filePathName`, `packageName`, `resolveFrontendType`, `keycloakThemeFolder`. |
| `StoredVariableHelper.java` | `@ContextAccessor` + `@TemplateHelper`; reads generation flags from `ThreadLocalContextHolder` (`shouldGenerate*Module`, …). `USE_PIPELINE`/`shouldUsePipeline()`: default `true`, parsed value when set, always `false` when `shouldGenerateModelModule()` is `false` (master D1). `dialects(sqlDialects)`: split `,`, trim, drop empties, keep order, empty -> `[hsqldb]`. `pipelineOverrideDirectory(overrideDirectory)`: plain path relative to `frontend-react` -> `../frontend-react/<dir>`, blank/absolute/`${…}` -> `../frontend-react/generator-overrides`. See change: adopt-yaml-pipeline. |
