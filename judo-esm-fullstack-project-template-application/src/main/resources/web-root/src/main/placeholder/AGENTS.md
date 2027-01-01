# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/web-root/src/main/placeholder`

Static page packaged in place of a custom frontend that was skipped at build time.

| File | Purpose |
| --- | --- |
| `index.html` | Page titled `Custom frontend not built`. Carries the `judo-custom-frontend-placeholder` marker that the antrun check in pom.xml.hbs looks for with resourcecontains. Copied by the `skip-custom-frontend` profile only when no frontend output exists. |
