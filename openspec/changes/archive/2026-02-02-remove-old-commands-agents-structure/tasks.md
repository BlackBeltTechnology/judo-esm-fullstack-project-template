## 1. Delete Command Template Files

- [x] 1.1 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-backend-operation.md.hbs`
- [x] 1.2 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-debug-backend.md.hbs`
- [x] 1.3 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-debug-frontend.md.hbs`
- [x] 1.4 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-deploy.md.hbs`
- [x] 1.5 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-e2e-test.md.hbs`
- [x] 1.6 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-extract-ui.md.hbs`
- [x] 1.7 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-frontend-hook.md.hbs`
- [x] 1.8 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-integration-test.md.hbs`
- [x] 1.9 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-model-entity.md.hbs`
- [x] 1.10 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-parallel-implement.md.hbs`
- [x] 1.11 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-query-model.md.hbs`
- [x] 1.12 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/commands/judo-validate-implementation.md.hbs`

## 2. Update Template Registry

- [x] 2.1 Remove `judo-backend-operation.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.2 Remove `judo-debug-backend.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.3 Remove `judo-debug-frontend.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.4 Remove `judo-deploy.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.5 Remove `judo-e2e-test.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.6 Remove `judo-extract-ui.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.7 Remove `judo-frontend-hook.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.8 Remove `judo-integration-test.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.9 Remove `judo-model-entity.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.10 Remove `judo-parallel-implement.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.11 Remove `judo-query-model.md.hbs` entry from `fullstack-project.yaml`
- [x] 2.12 Remove `judo-validate-implementation.md.hbs` entry from `fullstack-project.yaml`

## 3. Update Help Command

- [x] 3.1 Read `judo-help.md.hbs` to identify references to removed commands
- [x] 3.2 Remove references to deleted commands from `judo-help.md.hbs`
- [x] 3.3 Verify help command sections are still coherent after removal

## 4. Verification

- [x] 4.1 Run `mvn clean install` to ensure template builds successfully
- [x] 4.2 Generate a test project to verify removed commands are not present
- [x] 4.3 Verify remaining commands still work correctly
