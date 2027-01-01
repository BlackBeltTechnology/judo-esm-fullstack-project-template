# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/karaf-features`

Handlebars templates for the generated `-karaf-features` Maven module, a Karaf feature POM. The `extra-*`, `project-definition` and `properties-definition` files are its extension points.

| File | Purpose |
| --- | --- |
| `pom.xml.extra-dependencies.fragment.hbs` | Empty extension point for `<dependencies>`. Only comments. `pom.xml.hbs` includes it at the end of the dependency list. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Empty extension point for `<pluginManagement>` plugins. Only comments. `pom.xml.hbs` includes it. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty extension point for extra `<plugins>`. Only comments. `pom.xml.hbs` includes it after the Karaf plugin. |
| `pom.xml.hbs` | Generated POM with feature packaging. Adds profile `verify-feature`, active unless `skipKarafFeature` is set, which verifies the prototype feature on Java 21. Dependencies on the model, sdk, internal, rest, app, web-root and frontend artifacts follow the `shouldGenerate` flags. No interceptors dependency. |
| `pom.xml.project-definition.fragment.hbs` | Parent reference, the `-karaf-features` artifact id, name and description. `pom.xml.hbs` includes it in the project header. |
| `pom.xml.properties-definition.fragment.hbs` | Empty extension point for `<properties>`. Only comments. `pom.xml.hbs` includes it. |
