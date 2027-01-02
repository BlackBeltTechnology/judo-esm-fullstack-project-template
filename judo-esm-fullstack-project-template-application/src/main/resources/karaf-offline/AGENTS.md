# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/karaf-offline`

Handlebars template of the generated `-karaf-offline` Maven module, a `karaf-assembly` that builds an offline Karaf distribution.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Generated `karaf-assembly` POM. The replacer plugin removes the old JAXB lines from `etc/jre.properties` at prepare-package. The karaf plugin sets boot features `minimal`, `wrap`, `war`, `scr`, `webconsole` and the prototype feature. Profile `run-karaf` activates on property `runKaraf`. |
