## ADDED Requirements

### Requirement: The runtime frontend pom uses the shared toolchain pins

The `frontend-runtime` pom SHALL render `node-version`, `pnpm-version` and `frontend-maven-plugin-version` from the same generator parameters and `-common` defaults as the `frontend-react`, `e2e` and `model` poms.

#### Scenario: Runtime project defaults

- **WHEN** a project is generated with `frontendType=runtime` and no toolchain parameters
- **THEN** `frontend-runtime/pom.xml` pins Node `24.13.1`, pnpm `10.15.0` and plugin `1.12.1`, the same as `e2e/pom.xml` and `./pnpmw`

#### Scenario: Runtime project parameters

- **WHEN** a project is generated with `frontendType=runtime`, `nodeVersion=22.14.0` and `pnpmVersion=9.15.9`
- **THEN** `frontend-runtime/pom.xml` carries exactly these versions
