# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/schema`

Templates for the generated `-schema` Maven module: RDBMS migration POM, its extension points, and the migration guide.

| File | Purpose |
| --- | --- |
| `README.adoc.hbs` | Migration guide for the RDBMS schema. Steps: create migration scripts between model versions, test on a database dump, run the migration with the `judo-rdbms-schema` goals. Example commands use database name and password equal to the model name in lower case. |
| `pom.xml.extra-profiles.fragment.hbs` | Empty extension point for extra profiles of the schema POM. Only comments. Included at the end of the profiles list. |
| `pom.xml.extra-properties-definition.fragment.hbs` | Empty extension point for `<properties>` of the schema POM. Only comments. Included after the default properties. |
| `pom.xml.hbs` | Generated `-schema` POM: `judo-rdbms-schema-maven-plugin`, bundle packaging with `SchemaCli` as main class, and three jib profiles (x86_64, amd64, arm64). The jib profiles build Docker tar images from `migration` and `../model/target/generated-resources`. Base image in property `java-base-image`, tag from `toolchainJavaMajorVersion` (JNG-6592). |
