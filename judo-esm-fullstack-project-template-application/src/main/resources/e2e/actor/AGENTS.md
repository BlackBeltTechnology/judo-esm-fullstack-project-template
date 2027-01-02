# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/e2e/actor`

Templates of the per-actor e2e module: Playwright test generation for one frontend actor and the `pnpm install` of its `playwright` directory.

| File | Purpose |
| --- | --- |
| `pom.xml.hbs` | Per-actor POM, packaging `pom`. Profile `generate-e2e` runs `judo-ui-generator-maven-plugin`: `playwright-e2e` generation unless `shouldUsePipeline`, gitignore sync and checksum reset in both cases. Profile `install-e2e` runs `pnpm install` in `${basedir}/playwright` at `compile`. Checksum runs at `package`. |
| `pom.xml.project-definition.fragment.hbs` | Parent `...-e2e` and artifactId `...-e2e-{{ pathName actorType.fQName }}` for one actor. |
| `pom.xml.properties-definition.fragment.hbs` | Defines `actor-name` from `actorType.name`. Its comment placeholder has no other content. |
