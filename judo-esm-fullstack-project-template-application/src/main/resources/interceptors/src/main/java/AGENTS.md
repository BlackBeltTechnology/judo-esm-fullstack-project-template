# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/interceptors/src/main/java`

Default Java sources of the interceptors module, as Handlebars templates (`.default.hbs`). They are rendered into the generated project under `{{ groupId }}.interceptors`.

| File | Purpose |
| --- | --- |
| `LogAuthenticationInterceptor.java.default.hbs` | Default `AuthenticationInterceptor` component for the model. `authenticate` and `success` log the operation, claim, realm, client and every attribute value in full. `isSuitableForOperation` always returns true. The logger uses `AuthenticationInterceptor.class`, not the enclosing type. |
| `LogOperationCallInterceptor.java.default.hbs` | Default `OperationCallInterceptor` component. `preCall` logs each operation FQ name. The `getOperations` override is commented out. Imports `AsmModel`, `Collection`, `Optional` and `Stream` are used only in that commented code. |
| `gitkeep` | Placeholder file with a single newline byte. The directory also holds two templates, and the generator descriptor has no entry for this file. |
