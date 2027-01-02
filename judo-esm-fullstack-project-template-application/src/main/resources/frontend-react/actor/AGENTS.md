# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/frontend-react/actor`

Templates of one React frontend module per actor: generator parameters, ignore list and the actor POM with code generation and pnpm build profiles.

| File | Purpose |
| --- | --- |
| `generator-ignore` | Lists `.generator-ignore` and `.gitignore` as files the generator must not overwrite. |
| `generator-parameter.properties.hbs` | Generated file with `useTableRowHighlighting`, `useTableContextMenus`, `useInlineColumnFilters`, `customComponentAnnotationPrefix` and `debugPrint`, each written only when set. Its header says the file is rewritten on every generation. |
| `pom.xml.hbs` | Actor POM, packaging `bundle`. Profiles `generate-frontend-react` and `generate-services` run `judo-ui-generator-maven-plugin`; `shouldUsePipeline` drops only the generate execution. Profiles `build-frontend-full`, `-CI` and `-quick` select pnpm steps by `frontend-build-type`. `replace-base-href` runs unless the `local` property is set, and only when not `shouldGenerateSingleActorApplication`. |
| `pom.xml.project-definition.fragment.hbs` | Parent `...-frontend-react` and artifactId `...-frontend-react-{{ pathName actorType.fQName }}`, with name and description. |
| `pom.xml.properties-definition.fragment.hbs` | Sets `model-name`, `actor-name`, `override-dir`, `muiLicensePlan` (default `community`) and `appVersion` (default `1.0.0`). Emits `appScope` only when set. |
