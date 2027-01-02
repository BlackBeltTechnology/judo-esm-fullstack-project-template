# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/e2e`

Templates of the generated `e2e` module: Playwright end-to-end test projects, one per frontend actor, plus the e2e model module.

| File | Purpose |
| --- | --- |
| `gitignore` | Ignore rules for the e2e module: IDE files, `node_modules`, `dist`, `.nodejs`. |
| `pom.xml.extra-dependencies.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for e2e `dependencies`. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `pluginManagement`. |
| `pom.xml.extra-plugins.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `build/plugins`. |
| `pom.xml.hbs` | Aggregator POM, packaging `pom`. Installs node and pnpm with frontend-maven-plugin (profile `prepare-nodejs`). Profile `build-e2e` lists one module per frontend actor through `frontendActorTypes`. |
| `pom.xml.project-definition.fragment.hbs` | Parent `{{ lowerCase model.name }}{{ projectPostfix }}`, artifactId the same plus `-e2e`, name `{{ model.name }} e2e tests`. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `properties`. |
