# AGENTS.md — `judo-esm-fullstack-project-template-root/src/main/resources/mvn/wrapper`

Template of the Maven wrapper properties, rendered into `.mvn/wrapper/` of the generated project root. The Maven distribution URL and version come from toolchain parameters.

| File | Purpose |
| --- | --- |
| `maven-wrapper.properties.hbs` | Template of `.mvn/wrapper/maven-wrapper.properties`: `wrapperVersion=3.3.2`, `distributionType=only-script`, and a `distributionUrl` built from `toolchainMavenRepoUrl` and `toolchainMavenVersion`. Its Apache licence header is kept. |
