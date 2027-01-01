# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/frontend-react`

Templates of the generated `frontend-react` aggregator: README, ignore rules and the parent POM that lists the model and one module per frontend actor.

| File | Purpose |
| --- | --- |
| `README.adoc.hbs` | README of the React frontend: Maven and `../../pnpmw` usage, properties, profiles. Documents `-Dquick`, but the actor quick profile activates on `frontend-build-type=quick`. Documents `-Dlocal`. Lists `model-name` as a property, its default is the model name, and the `model-version` override. |
| `gitignore` | Ignore rules for the frontend aggregator: IDE files, `node_modules`, `dist`, `.nodejs`. |
| `pom.xml.hbs` | Aggregator POM, packaging `pom`. Installs node and pnpm (profile `prepare-nodejs`). Profile `build-react` lists one module per frontend actor through `frontendActorTypes`, unless `skipReact`. |
| `pom.xml.project-definition.fragment.hbs` | Parent `{{ lowerCase model.name }}{{ projectPostfix }}`, artifactId the same plus `-frontend-react`, name `{{ model.name }} frontend react reactor`. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `properties`. |
