# judo-esm-fullstack-project-template-test

| File | Purpose |
|---|---|
| `pom.xml` | Generates Northwind into `target/test-classes/esm/`: `root` (+ `application`, default = pipeline layout, `judoTatamiPipelineVersion`), `root-workflow` (`usePipeline=false` via `workflow-params`, also lists `src/test/resources/overrides`), `variants/{nomodel,norest,nofrontend,singleactor,overrides}`. Profile `feature-versions` (file activation) merges `feature-versions.properties` over the root `judo-version.properties` in `initialize`. Profile `generatorTest`: invoker builds `root` (`clean install`, skips `skipDocker`, `skipSchemaDocker`, `karafOfflineZip=false`, `skipInstallE2E`) and runs `verify.groovy` (`scriptVariables`: `[userSettingsFile]`, `[globalSettingsFile]`, `[outerOffline]`, bracketed to stay strings). JUnit 5 + SnakeYAML test deps; surefire `templateTestProjectVersion=${project.version}`. See change: adopt-yaml-pipeline. |
