# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/web-root`

Handlebars source of the generated web-root module `pom.xml`, split into partials that a project can extend by creating the matching `pom.xml.*.fragment.hbs` file.

| File | Purpose |
| --- | --- |
| `pom.xml.extra-dependencies.fragment.hbs` | Empty partial: only a comment. Rendered inside `<dependencies>` of `pom.xml.hbs`. Defines no dependency. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Empty partial: only a comment. Rendered inside `<pluginManagement><plugins>` of `pom.xml.hbs`. Defines no plugin. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty partial: only a comment. Rendered in `<plugins>` after the custom frontend plugin. Defines no plugin. |
| `pom.xml.hbs` | Template of the whole `pom.xml`. Adds frontend-maven-plugin executions (install, pnpm install, build, test, lint) and profiles `skip-custom-frontend` (antrun placeholder), `skip-custom-frontend-prepare-nodejs`, `skip-custom-frontend-tests`, `skip-custom-frontend-tests-maven`, `custom-frontend-e2e`, only when `shouldUseCustomFrontend`. Without it, `Include-Resource` uses `src/main/resources`. |
| `pom.xml.project-definition.fragment.hbs` | Partial with `<parent>` (`groupId`, `${revision}`) and artifactId `{{ lowerCase model.name }}{{ projectPostfix }}-web-root`. Sets the project name to `{{ model.name }} custom operations`. |
| `pom.xml.properties-definition.fragment.hbs` | Empty partial: only a comment. Rendered inside `<properties>` of `pom.xml.hbs`, after the custom frontend properties. Defines no property. |
