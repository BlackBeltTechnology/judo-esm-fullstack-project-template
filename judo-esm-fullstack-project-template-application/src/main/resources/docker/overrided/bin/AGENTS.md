# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/docker/overrided/bin`

Karaf script overrides copied into the Docker image.

| File | Purpose |
| --- | --- |
| `setenv` | Karaf `setenv` script, Apache-licensed header. Exports `JAVA_OPTS` with `-Dfile.encoding=UTF-8`, `-Dsun.jnu.encoding=UTF-8`, `-DdisableJudoAnsiColors=true`, `-DapplicationBannerEnabled=false` and `-DdisableAnsi=true`. Other exports are commented out. |
