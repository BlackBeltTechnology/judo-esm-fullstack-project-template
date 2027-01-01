# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/docker/compose-postgresql-https`

Docker Compose template for an HTTPS setup with PostgreSQL, Traefik and Keycloak.

| File | Purpose |
| --- | --- |
| `docker-compose.yml.hbs` | Services `proxy`, `auth`, `app`, `postgres` and `reverse-proxy-https-helper`. Keycloak DB and postgres use the model name as user and password. `KEYCLOAK_ADMIN_PASSWORD=judo` (admin user `admin`) and the signer secret are literals. The `app-tls` router uses domain `auth.traefik.me`. The helper runs `wget` to fetch `cert.pem` and `privkey.pem` from `traefik.me`. |
| `tls.yml` | Traefik TLS config: default certificate and one certificate, `/etc/ssl/traefik/cert.pem` and `privkey.pem`. |
| `traefik.yml` | Traefik static config. Port 80 redirects to `https`; port 443 trusts forwarded headers. File provider reads `/etc/traefik/tls.yml`. Docker provider uses a default rule on `*.traefik.me`. |
