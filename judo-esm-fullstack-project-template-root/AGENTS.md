# judo-esm-fullstack-project-template-root — template records

| File | Purpose |
|---|---|
| `src/main/resources/gitignore` | Copy: generated root `.gitignore`; ignores `*_dump_*.tar.gz` (`./judo.sh dump`/`restore` archives, written in the current directory). See change: backport-rackinspect-generic-fixes. |
| `src/main/resources/generator-parameter.properties.hbs` | Generated root generation parameters (generated once, `.generator-ignore`d after). Lists module switches incl. `generateGuiceModules=true`. See change: backport-rackinspect-generic-fixes. |
| `src/main/resources/pom.xml.hbs` | Generated root pom. Pipeline branch: m2e mapping for `judo-pipeline-maven-plugin:execute` instead of the two workflow plugins; `synchronize-application-gitignore` `ignoredFiles` + `model/pipeline.yaml,**/generator-parameter.properties`. See change: adopt-yaml-pipeline. |
| `src/main/resources/judo.sh.hbs` | Pipeline branch: frontend-only build installs `application/model -DskipGeneratePsm` first; `-M` prints that generation is skipped. `SCHEMA_DIR` = `${schema_dir:-$APP_DIR}` (schema-upgrade needs `application/schema` + `application/model`). `docker_instance_running`/`docker_instance_exists`/`docker_volume_exists`/`docker_network_exists`: exact name via `-q --filter "name=^<n>\$"` (no `{{`: `\{{` escapes add blank lines after later standalone tags with handlebars >= 4.3); return 1 present / 0 absent. See change: backport-rackinspect-generic-fixes. |
