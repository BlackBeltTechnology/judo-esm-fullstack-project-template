# archetype tests

| File | Purpose |
|---|---|
| `StoredVariableHelperTest.java` | JUnit 5 parameterized: `shouldUsePipeline` 3x2 flag table (TP-1), `dialects` boundaries (TP-2), `pipelineOverrideDirectory` cases. Rebinds an empty context after each test. See change: adopt-yaml-pipeline. `systemActorFrontends` TP-1..TP-7: parsing, decision table, order, model-level `hasFrontendActors`, unknown/HUMAN entry exception + ERROR log (logback `ListAppender`), validation vs ResourceSet; EMF actors built in memory. See change: system-actor-no-frontend. |
| `StoredVariableHelperTest.java` (toolchain) | TP-59: `customFrontendDir` x {single actor, webroot module off, webroot content on} thrown 3x per accessor, same message + ERROR log; TP-60: invalid dir/dist values name the parameter, valid ones pass. See change: project-local-toolchain. |
| `ToolchainHelperTest.java` | `toolchain*` defaults and parameters (blank = unset, repo URL without trailing slash); custom-frontend accessors (dir/dist normalisation, off with empty dir, default webroot content off). See change: project-local-toolchain. |
