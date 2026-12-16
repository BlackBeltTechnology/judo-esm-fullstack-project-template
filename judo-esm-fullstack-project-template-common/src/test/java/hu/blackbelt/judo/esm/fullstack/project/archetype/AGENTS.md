# archetype tests

| File | Purpose |
|---|---|
| `StoredVariableHelperTest.java` | JUnit 5 parameterized: `shouldUsePipeline` 3x2 flag table (TP-1), `dialects` boundaries (TP-2), `pipelineOverrideDirectory` cases. Rebinds an empty context after each test. See change: adopt-yaml-pipeline. `systemActorFrontends` TP-1..TP-7: parsing, decision table, order, model-level `hasFrontendActors`, unknown/HUMAN entry exception + ERROR log (logback `ListAppender`), validation vs ResourceSet; EMF actors built in memory. See change: system-actor-no-frontend. |
