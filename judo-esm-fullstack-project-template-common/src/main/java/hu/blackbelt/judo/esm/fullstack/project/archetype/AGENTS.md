# archetype — template helpers

| File | Purpose |
|---|---|
| `EsmProjectHelper.java` | `@TemplateHelper` string/path helpers: `plainName`, `pathName`, `filePathName`, `packageName`, `resolveFrontendType`, `keycloakThemeFolder`. |
| `StoredVariableHelper.java` | `@ContextAccessor` + `@TemplateHelper`: generation flags (`shouldGenerate*`, `shouldUsePipeline`, Guice, `targetPlatform`/standalone, `systemActorFrontends` selection/validation, `dialects`, `pipelineOverrideDirectory`), toolchain defaults (`toolchain*`) and the custom-frontend accessors with the shared validation. → see `StoredVariableHelper.AGENTS.md` |
