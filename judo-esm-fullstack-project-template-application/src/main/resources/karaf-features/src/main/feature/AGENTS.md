# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/karaf-features/src/main/feature`

Handlebars templates for the Karaf feature descriptor of the generated application. The main file is `feature.xml.hbs`; it includes three fragments: two empty extension points and the model bundle list.

| File | Purpose |
| --- | --- |
| `feature.xml.extra-bundles.fragment.hbs` | Empty extension point for extra `<bundle>` entries of the prototype feature. Only comments. `feature.xml.hbs` includes it after the standard bundles. |
| `feature.xml.extra-repositories.fragment.hbs` | Empty extension point for extra `<repository>` entries. Only comments. `feature.xml.hbs` includes it after the two JUDO platform repositories. |
| `feature.xml.hbs` | Karaf features descriptor with the `install="false"` prototype feature. Lists the JUDO platform repositories and the Tika 1.28.5, PDFBox 2.0.13, json and Sling bundles. Adds swagger-annotations only when `isGenerateOpenApiAnnotations` is set. Includes the three fragments. |
| `feature.xml.model-bundles.fragment.hbs` | Adds the model (with its `script2operation` jar), rest, sdk, internal, app, interceptors and web-root bundles, each behind its `shouldGenerateModelModule`-style flag. Frontend bundles are listed per frontend actor type and frontend type. |
