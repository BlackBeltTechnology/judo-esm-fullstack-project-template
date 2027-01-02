# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/e2e/model`

Templates of the e2e model module, which produces the UI model used by the e2e actors.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Model POM, packaging `pom`. With `shouldUsePipeline`, copies `${model-name}-ui.model` and `-ui.json` from the application model target. Otherwise runs `judo-tatami-client-workflow-maven-plugin` `default-workflow` at `compile`, with `esmModel` or the default model path. |
| `pom.xml.project-definition.fragment.hbs` | Parent `...-e2e` and artifactId `...-e2e-model`, name and description `{{ model.name }} - E2E Model`. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Its comment points to the `frontend-react/model` override file, not to `e2e/model`. |
