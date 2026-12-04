# judo-esm-fullstack-project-template-root — template records

| File | Purpose |
|---|---|
| `src/main/resources/pom.xml.hbs` | Generated root pom. Pipeline branch: m2e mapping for `judo-pipeline-maven-plugin:execute` instead of the two workflow plugins; `synchronize-application-gitignore` `ignoredFiles` + `model/pipeline.yaml,**/generator-parameter.properties`. See change: adopt-yaml-pipeline. |
| `src/main/resources/judo.sh.hbs` | Pipeline branch: frontend-only build installs `application/model -DskipGeneratePsm` first; `-M` prints that generation is skipped. |
