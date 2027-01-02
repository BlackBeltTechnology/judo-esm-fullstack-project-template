# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/app`

POM templates of the generated `app` module, the project that holds custom operations and their implementations.

| File | Purpose |
| --- | --- |
| `pom.xml.extra-dependencies.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `dependencies` of the app module. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `pluginManagement`. |
| `pom.xml.extra-plugins.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `build/plugins`. |
| `pom.xml.hbs` | App POM, packaging `bundle`. With `shouldUsePipeline` off, runs `psm-sdk-core` generation. Always runs `synchronizeGitignore`, `resetChecksum` and `checksum`. With `isStandaloneTarget`, sets the Guice module, compiler argument and a clean of generated annotations. Declares SDK, judo and psm dependencies. |
| `pom.xml.project-definition.fragment.hbs` | Parent artifactId `{{ lowerCase model.name }}{{ projectPostfix }}`. Own artifactId `{{ lowerCase model.name }}{{ projectPostfix }}-app`, name `{{ model.name }} custom operations`, and a description. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `properties`. |
