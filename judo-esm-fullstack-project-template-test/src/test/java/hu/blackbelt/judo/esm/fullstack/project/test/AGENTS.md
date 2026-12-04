# template-test content tests (test phase, after generate-sources)

| File | Purpose |
|---|---|
| `FeatureVersionsTest.java` | TP-34: keys of `src/test/resources/feature-versions.properties` reach root `judo-version.properties` and `application/pom.xml`; `Assume`-skips when the file is absent (after closeout 8.5). |
| `GeneratedTrees.java` | Access to `target/test-classes/esm/<tree>`: `root()`, `application()`, `tree(name)`, `yaml(file)` (SnakeYAML), `files(tree)` (without `.generated-files*`), `raw(file)` (ISO-8859-1), `normalised(file|content)` (`VERSION_STAMP` -> `V`), `frontendActors(application)`. |
| `PipelineLayoutTest.java` | Pipeline-layout content (TP-3..TP-14, TP-16..TP-19): model pom plugin/profiles/properties/clean, `pipeline.yaml` stages/dialects/generators (compared with the same run's workflow-mode poms), module/actor poms without `generate`, UI-model copy, root pom m2e + `ignoredFiles`, variants `variants/{nomodel,norest,nofrontend,singleactor,overrides}`. |
| `Poms.java` | Namespace-unaware DOM/XPath helpers for generated poms: `parse`, `nodes`, `texts`, `text`, `properties`, `profile`, `plugins`. |
| `WorkflowByteIdentityTest.java` | TP-15: `root-workflow` (`usePipeline=false`) equals `src/test/resources/baseline-workflow` after excluding `.generated-files*` and normalising version stamps; names starting `.git` are stored with a leading `_`. Root `pom.xml`: `<revision>` holding exactly surefire `templateTestProjectVersion` (= `${project.version}`, CI `-Drevision`) -> `@project.version@` before stamp normalisation. No pipeline-only file in workflow mode. |
