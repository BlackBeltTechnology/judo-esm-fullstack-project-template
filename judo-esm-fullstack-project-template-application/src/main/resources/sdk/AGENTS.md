# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/sdk`

Handlebars template of the generated `-sdk` Maven module, which holds the PSM-generated SDK.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Generated `-sdk` POM (bundle packaging). Runs the psm-sdk generator execution `execute-psm-sdk-generation` only outside pipeline mode. Always has `synchronizeGitignore`, `resetChecksum` and `checksum` executions and adds `target/generated-sources` as a source root. Depends on the model, `judo-sdk-common` and three `judo-psm-generator-sdk-core` artifacts. |
