# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/docker/compose-develop`

Docker Compose template for local development: Traefik proxy, Keycloak, the application.

| File | Purpose |
| --- | --- |
| `docker-compose.yml.hbs` | Services `proxy` (Traefik, `docker.sock`), `auth` (Keycloak, `start-dev`) and `app`. Hosts use `*.traefik.me`. Hard-codes `KEYCLOAK_ADMIN_PASSWORD=judo` and a literal `JUDO_PLATFORM_IDENTIFIER_SIGNER_SECRET`. Image tags use `dockerTraefikTag`, `dockerKeycloakTag` and `dockerApplicationTag`, defaulting to `v2.9.7`, `latest` and `latest`. |
