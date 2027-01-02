# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/standalone`

Templates for the generated standalone Maven module. It packs the application jars and the JUDO platform standalone distribution into one `tar.gz`.

| File | Purpose |
| --- | --- |
| `pom.xml.extra-dependencies.fragment.hbs` | Empty extension point for extra `<dependencies>` of the standalone POM. Only comments. Included at the end of the dependency list. |
| `pom.xml.extra-plugins.fragment.hbs` | Empty extension point for extra `<plugins>` of the standalone POM. Only comments. Included at the end of the plugin list. |
| `pom.xml.hbs` | Generated standalone POM (pom packaging). Depends on the application modules with generator dependencies excluded. Unpacks `judo-platform-standalone`, copies runtime jars, runs `ApplicationAssembly` with `standalone.accepted-conflicts`, and packs a `tar.gz`. Frontend and web-root dependencies exclude all transitive dependencies. |
| `pom.xml.properties-definition.fragment.hbs` | Defines property `standalone.accepted-conflicts`, empty by default. The comment says it takes comma-separated artifact ids whose same-named classes are accepted. Included in the standalone `<properties>`. |
