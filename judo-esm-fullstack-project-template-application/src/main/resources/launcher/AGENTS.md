# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/launcher`

Eclipse launch configurations (m2e and JUDO launchers) for the generated project. Each is a Handlebars template.

| File | Purpose |
| --- | --- |
| `BuildApplication.launch.hbs` | m2e launch: goals `clean install` in `application`, run by `JudoBuildApplicationLauncher` for the model project. |
| `BuildApplicationWithoutFrontend.launch.hbs` | Same as the build launch, with VM arguments `-DskipDocker=true -DskipFrontend=true`. |
| `CompileCustomApp.launch.hbs` | m2e launch: goals `clean install` in `application/app`. Sets no launcher type, only working directory and Maven settings. |
| `RunApplication.launch.hbs` | Launch of `JudoApplicationBackendLauncher`: goals `clean install` in `application/karaf-offline` with VM argument `-DrunKaraf=true`. |
| `RunFrontend.launch.hbs` | m2e launch: goals `clean install -pl model,…` with profile `react-build` and `-DskipDist=true -DrunServer=true`, in `application/frontend`. |
