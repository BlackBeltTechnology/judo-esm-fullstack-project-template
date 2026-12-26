## ADDED Requirements

### Requirement: Configuration exposes only what the application reads

The generated runtime frontend configuration module and its environment type declarations SHALL contain only values the generated application reads. They SHALL NOT offer a switch that disables authentication, and SHALL NOT declare an environment variable that nothing reads.

#### Scenario: No unused configuration

- **WHEN** the generated runtime application's `config.ts` and `vite-env.d.ts` are inspected
- **THEN** every export of `config.ts` is imported by the application
- **AND** every variable declared in `vite-env.d.ts` is read by the application or its Vite config

#### Scenario: Authentication cannot be bypassed in development

- **WHEN** the runtime application is started with the Vite development server
- **THEN** authentication is required exactly as in a production build

#### Scenario: OIDC client from the backend

- **WHEN** the runtime application authenticates
- **THEN** it uses the OIDC client the backend publishes, else the one derived from the model, with no build-time override
