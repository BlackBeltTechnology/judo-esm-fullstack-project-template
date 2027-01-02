# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/integration-test/resources`

Test resources of the generated integration test module.

| File | Purpose |
| --- | --- |
| `logback-test.xml.hbs` | Logback test config: console appender, root level `INFO`, `hu.blackbelt.{{ lowerCase model.name }}` at DEBUG, and WARN or higher for `org.hibernate`, `org.hsqldb` and `liquibase` packages. |
