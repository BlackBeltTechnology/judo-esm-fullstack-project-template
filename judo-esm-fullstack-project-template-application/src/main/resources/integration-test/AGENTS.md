# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/integration-test`

POM template of the generated DAO integration test module: HSQLDB-based tests over the app, sdk and internal modules.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Integration test POM, packaging `jar`. Pins guava 33.4.8-jre and logback 1.5.12. Surefire sets `dialect` hsqldb and `container` none. Declares `poi` and `poi-ooxml` twice. Its `slf4j-log4j12` comment says "Excluded from test scope", but the dependency only has scope `provided`. |
