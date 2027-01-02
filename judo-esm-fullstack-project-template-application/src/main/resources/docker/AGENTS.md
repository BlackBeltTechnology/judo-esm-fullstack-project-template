# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/docker`

POM templates of the generated `docker` module: Karaf-based image and standalone image builds.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Docker POM for the Karaf runtime. Profile `prepare-docker-image` unpacks `karaf-offline` and copies `overrided` files. Profiles `create-docker-image-x86_64`, `-amd64` and `-arm64` run Jib `buildTar` on `azul/zulu-openjdk-debian:<major>-latest` (`toolchainJavaMajorVersion`, JNG-6592). Entrypoint `karaf,run,clean`. |
| `pom.xml.standalone.hbs` | Docker POM for the standalone target. Unpacks the `standalone` tar.gz and builds one Jib image on a `<major>-jre-latest` base (`toolchainJavaMajorVersion`, JNG-6592). Sets `/judo/bin`, `/judo/lib`, `/judo/etc` and `/judo/app` layers, user `1000:1000`. Architecture comes from the `docker-image-*` profiles. Dependency on archive is `provided`, else Jib adds all its jars as `/app/libs` (JNG-6610). |
