## Tasks for judo-esm-fullstack-project-template

Part of feature: **karaf45-jakarta-runtime**

# judo-esm-fullstack-project-template (rank 10)

Change `karaf45-jakarta-runtime`. Build and test on JDK 21.

You may read (read-only) everything below the superproject checkout, with the shell; the user approved this. Nothing outside it, no writes outside the module. If you need a decision, write it down here and leave the task unticked instead of waiting for an answer.

- [x] Run `python openspec/changes/karaf45-jakarta-runtime/convert-jakarta.py <module>` from the superproject, in a commit of its own (design D2, D3)
  - The script changed 8 files (`pom.xml.hbs`, `rest/pom.xml.hbs` and their 6 baselines). Not committed: the orchestrator commits. To get the script-only commit, run the script on a clean checkout; its result is contained in this change.
- [x] Fix what is not mechanical: `Import-Package` ranges, SCR descriptors, library versions, changed APIs
  - `swagger-jaxrs2-jakarta`, `swagger-maven-plugin-jakarta`; Spring 5.3 features from `judo-platform-karaf-features` (`features-spring-legacy`) instead of `spring-legacy` of Karaf; `javax.xml.bind` removed from `etc/jre.properties` of the offline distribution. No SCR descriptors or `Import-Package` ranges of the converted packages here.
- [x] Convert `*.hbs` templates and expected test output
  - Baselines too, with the major versions of the upstream modules. New `JakartaRuntimeTest`. `feature-versions.properties` gives the generated test project the published versions of this feature branch, because the `develop` versions are still `javax`; **delete it when the upstream modules are merged**.
- [x] The target without Karaf (JNG-6055, new on `develop`): `standalone/pom.xml.hbs`, `docker/pom.xml.standalone.hbs` and the changes of `app`, `interceptors`, `rest` and `internal` fit `judo-platform-standalone` 3.0.0 (Jakarta, CXF 4, Jetty 12). Its archive has the Jakarta JAXB, so an application with docx4j needs `com.sun.xml.bind:jaxb-impl` 2.3.9 at runtime; see `judo-platform-itest/standalone/pom.xml` in `runtime/judo-platform`. Decide from the template whether generated projects need it, and write down why
  - Fits without a change of these templates; only `rest` needed the Jakarta artifacts. Decision: generated projects do **not** get `jaxb-impl`. No template uses docx4j or another library with `javax.xml.bind`; adding it would put a second JAXB implementation on the flat class path of every application and need an accepted conflict. The generated README tells how an application with docx4j adds it. Checked by hand: Northwind with `targetPlatform=guice` (without its frontends) builds and is assembled with `judo-platform-standalone` 3.0.0 without a class conflict. Its start was only followed to the synchronisation with Keycloak (no server available), without missing classes.
- [x] Set `<revision>` in `pom.xml` from 1.0.0 to 2.0.0, keep a `-SNAPSHOT` suffix if there is one (design D5)
  - 2.0.0-SNAPSHOT, also in `README.md`.
- [x] The module build passes, with the command from the agent prompt
  - 130 tests, and the generated Northwind builds with Karaf 4.5.1. `project.py` got its Python packages from a temporary venv, and a placeholder in `JUDO_GITHUB_TOKEN`, which `-bs` does not use.

