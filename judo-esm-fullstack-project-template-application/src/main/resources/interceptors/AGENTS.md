# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/interceptors`

Handlebars templates for the generated interceptors Maven module. `pom.xml.hbs` is the module POM; the `extra-*` and `project-definition` / `properties-definition` files are its extension points.

| File | Purpose |
| --- | --- |
| `pom.xml.extra-dependencies.fragment.hbs` | Empty extension point. Holds only comments that say how to define a replacement. `pom.xml.hbs` includes it at the end of `<dependencies>`. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Empty extension point for `<pluginManagement>` plugins. Only comments. `pom.xml.hbs` includes it inside `<pluginManagement>`. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty extension point for extra `<plugins>`. Only comments. `pom.xml.hbs` includes it after the bundle and compiler plugins. |
| `pom.xml.hbs` | Generated module POM for the interceptors. Bundle packaging. In standalone mode it sets `Judo-Guice-Modules` and a clean plugin on `generated-sources/annotations`. Depends on `judo-runtime-core-dispatcher` and `lombok` 1.18.48; Mockito 5.25.0 for tests. |
| `pom.xml.project-definition.fragment.hbs` | Parent reference and the `-interceptors` artifact name, plus the description "Operations interceptors for" the model. `pom.xml.hbs` includes it in the project header. |
| `pom.xml.properties-definition.fragment.hbs` | Empty extension point for `<properties>`. Only comments. `pom.xml.hbs` includes it inside `<properties>`. |
