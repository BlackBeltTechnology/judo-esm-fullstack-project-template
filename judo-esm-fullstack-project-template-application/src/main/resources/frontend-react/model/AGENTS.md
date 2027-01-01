# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/frontend-react/model`

Templates of the UI model module of the React frontend: it produces or copies the UI model that the actors generate from.

| File | Purpose |
| --- | --- |
| `gitignore` | Ignore rule for the model module: `*.model` files are excluded from version control. |
| `pom.xml.hbs` | Model POM, packaging `pom`. With `shouldUsePipeline`, copies `${model-name}-ui.model` and `-ui.json` from the application model target. Otherwise runs `judo-tatami-client-workflow-maven-plugin` `default-workflow` at `compile`, with `validateModels` from the model properties. |
| `pom.xml.project-definition.fragment.hbs` | Parent `...-frontend-react` and artifactId `...-frontend-react-model`, with name and description. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Its comment names the `override.hbs` file for this directory. |
