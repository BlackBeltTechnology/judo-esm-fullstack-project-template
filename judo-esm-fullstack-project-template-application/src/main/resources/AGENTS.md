# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources`

Handlebars templates and the template manifest for the root application POM, README, ignore rules and logging of the generated project.

| File | Purpose |
| --- | --- |
| `README.adoc.hbs` | README of the generated project: `./judo.sh` toolchain, profiles, module layout, run and stop steps. The "Start the application" block shows `./judo.sh build`, not `start`. Says four OSGi bundles are attached, then lists two. |
| `fullstack-project.yaml` | Template manifest, 610 lines. `templates` list of `name`, `pathExpression`, `templateName`, `actorTypeBased`, optional `copy` and `conditionExpression`. Sections cover SDK, REST, Internal, app, interceptor, web-root, docker, karaf, standalone, keycloak-theme, model, schema, integration test, e2e, frontend-react, pipeline and launcher. |
| `gitignore` | Ignore rules for generated projects: build output (`**/target`, `/build/`), IDE files, `.karaf`, `.standalone`, `.flattened-pom.xml`, `app.*.symbols`. |
| `logback-test.xml.hbs` | Logback test config: console appender with `PatternLayoutEncoder`, root level `info`, `LevelChangePropagator` with `resetJUL` true. |
| `pom.xml.distribution-management.fragment.hbs` | Placeholder fragment, two comment lines. Tells the user to create the file to define `distributionManagement`. |
| `pom.xml.extra-dependency-management.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `dependencyManagement` entries. |
| `pom.xml.extra-modules.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `modules` of the `build-sdk` profile. |
| `pom.xml.extra-plugin-management.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `pluginManagement`. |
| `pom.xml.extra-plugins.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `build/plugins`. |
| `pom.xml.extra-profiles.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `profiles`. |
| `pom.xml.hbs` | Root POM template. Includes the project, model, judo and properties fragments. Pins plugin versions, with an ecj branch on `javaCompiler`. Its surefire `configuration` has two `<argLine>` elements. Module profiles depend on `shouldGenerate*` flags, `build-standalone` on `isStandaloneTarget`; `sign-artifacts` is unconditional. |
| `pom.xml.judo-properties-definition.fragment.hbs` | Judo artifact version properties from `judoRuntimeCoreVersion`, `judoTatamiVersion` and similar. `judoTatamiPipelineVersion` is emitted only when `shouldUsePipeline`. Defines `osgi-default-import`. |
| `pom.xml.model-properties-definition.fragment.hbs` | Model properties with fallbacks: `dialectList` hsqldb, `ignoreOpenapi` true, `useCache` true, `rdbmsTablePrefix` `T_`, `rdbmsNameSize` -1. `validateChecksum` and `karafOfflineZip` are fixed to true. |
| `pom.xml.project-definition.fragment.hbs` | Root project parent (`groupId`, artifactId `{{ lowerCase model.name }}`, version `${revision}`). Own artifactId `{{ lowerCase model.name }}{{ projectPostfix }}`, name `{{ model.name }} application`. |
| `pom.xml.properties-definition.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `properties`. |
| `pom.xml.release-profiles.fragment.hbs` | Profile `release-dummy` with file-based snapshot and release repositories under `/tmp`. |
| `pom.xml.repository-definition.fragment.hbs` | Placeholder fragment, two comment lines. Extension point for `repositories`. |
