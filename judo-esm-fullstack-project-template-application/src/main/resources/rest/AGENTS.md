# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/rest`

Handlebars template of the generated `-rest` Maven module, which holds the Jakarta REST services.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Generated `-rest` POM (bundle packaging). Depends on the model, `judo-sdk-common`, `judo-dispatcher-api`, Jakarta REST API 4.0.0 and `cxf-jaxrs-application-manager`. Legacy branch runs the jaxrs psm generator; pipeline mode keeps only the `synchronizeGitignore`, `resetChecksum` and `checksum` executions. `swagger-jaxrs2-jakarta` is a dependency even when OpenAPI is off. |
