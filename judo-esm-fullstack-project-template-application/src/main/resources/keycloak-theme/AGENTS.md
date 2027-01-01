# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/keycloak-theme`

Templates for the generated Keycloak theme module: its POM, a local test setup with Docker Compose, a test realm, and a readme.

| File | Purpose |
| --- | --- |
| `README.adoc.hbs` | AsciiDoc readme of the theme module. Explains building the assets with `../../mvnw clean install` and logging in to realm `TEST_USERS` at localhost port 8080. |
| `docker-compose.yml.hbs` | Compose service for Keycloak 21.1.0 in dev mode, importing the test realm, with theme and template caches off. Sets the admin password `judo` in plain text. Mounts `./keycloak-themes` and `test-users-realm.json`. |
| `gitignore` | Ignore entry for `keycloak-themes`, the directory the test script unpacks the theme into. |
| `pom.xml.hbs` | Keycloak theme POM with `pom` packaging. `maven-assembly-plugin` 3.4.2 builds the assets from `src/assembly/assembly.xml` at package. |
| `test-theme-with-compose.sh.hbs` | Bash script. Finds the project `mvnw` above the module, reads the project version, removes `keycloak-themes`, unzips the assets ZIP into it, and runs `docker compose up`. Exits when the ZIP is missing. |
| `test-users-realm.json.hbs` | Keycloak realm import `TEST_USERS`: registration with email as username, locale `hu`, login theme for this model, no users or clients. Registration and password reset are allowed. |
