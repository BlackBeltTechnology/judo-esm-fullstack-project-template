# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/internal`

Handlebars template of the generated `-internal` Maven module, which holds the PSM-generated SDK internal wrappers.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Generated `-internal` POM (bundle packaging). Runs the `judo-psm-generator-maven-plugin` generate execution only outside pipeline mode, plus `synchronizeGitignore`, `resetChecksum` and `checksum`. Adds `target/generated-sources` as a source root. Guice generator uri, `guicePrefix` and Guice dependencies need `shouldGenerateGuiceModules`; the guice-operation uri needs `isStandaloneTarget`. |
