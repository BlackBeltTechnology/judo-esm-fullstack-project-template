## 1. Create judo-backend Skill
<!-- PARALLEL: false -->

- [x] 1.1 Create `.claude/skills/judo-backend/SKILL.md.hbs` with metadata only:
  - name: judo-backend
  - description: Backend development patterns, custom operations, data access, authentication, and testing
- [x] 1.2 Move `agent-docs/backend/*.md.hbs` files to `.claude/skills/judo-backend/`
- [x] 1.3 Register `judo-backend` skill in `fullstack-project.yaml`

## 2. Create judo-frontend Skill
<!-- PARALLEL: false -->

- [x] 2.1 Create `.claude/skills/judo-frontend/SKILL.md.hbs` with metadata only:
  - name: judo-frontend
  - description: Frontend development, theming, hooks, i18n, and UI patterns
- [x] 2.2 Move `agent-docs/frontend/*.md.hbs` files to `.claude/skills/judo-frontend/`
- [x] 2.3 Preserve `hooks/` subfolder structure
- [x] 2.4 Register `judo-frontend` skill in `fullstack-project.yaml`

## 3. Create judo-model Skill with CLI Subfolders
<!-- PARALLEL: false -->

- [x] 3.1 Create `.claude/skills/judo-model/SKILL.md.hbs` with metadata only:
  - name: judo-model
  - description: ESM model development, CLI queries, mutations, and transformation tracing
- [x] 3.2 Move `agent-docs/model/*.md.hbs` files to `.claude/skills/judo-model/`
- [x] 3.3 Preserve `esm_metamodel/` subfolder structure
- [x] 3.4 Create `.claude/skills/judo-model/querying/` subfolder:
  - Move query-related content from patterns/queries.md
  - Add ESM queries (64+ element types)
  - Add cross-model queries (PSM, ASM, RDBMS, UI)
  - Add filtering documentation (where, first, offset)
- [x] 3.5 Create `.claude/skills/judo-model/mutations/` subfolder:
  - Move content from patterns/entity-structure.md
  - Move content from patterns/relationships.md
  - Move content from patterns/transfer-objects.md
  - Move content from patterns/enumerations.md
  - Move content from patterns/operations.md
  - Add save/discard workflow docs
- [x] 3.6 Create `.claude/skills/judo-model/tracing/` subfolder:
  - Move content from patterns/transformations.md
  - Add backward tracing (chain) docs
  - Add forward tracing (fromEsm, forward) docs
- [x] 3.7 Register `judo-model` skill in `fullstack-project.yaml`

## 4. Create judo-integration-testing Skill
<!-- PARALLEL: false -->

- [x] 4.1 Create `.claude/skills/judo-integration-testing/SKILL.md.hbs` with metadata only:
  - name: judo-integration-testing
  - description: Integration test patterns, best practices, and advanced testing techniques
- [x] 4.2 Move `agent-docs/integration-testing/*.md.hbs` files to `.claude/skills/judo-integration-testing/`
- [x] 4.3 Register `judo-integration-testing` skill in `fullstack-project.yaml`

## 5. Create judo-e2e-testing Skill
<!-- PARALLEL: false -->

- [x] 5.1 Create `.claude/skills/judo-e2e-testing/SKILL.md.hbs` with metadata only:
  - name: judo-e2e-testing
  - description: E2E test patterns, helpers, language-independent testing, and troubleshooting
- [x] 5.2 Move `agent-docs/e2e-test/*.md.hbs` files to `.claude/skills/judo-e2e-testing/`
- [x] 5.3 Register `judo-e2e-testing` skill in `fullstack-project.yaml`

## 6. Create judo-deployment Skill
<!-- PARALLEL: false -->

- [x] 6.1 Create `.claude/skills/judo-deployment/SKILL.md.hbs` with metadata only:
  - name: judo-deployment
  - description: Build process, local development setup, and production deployment
- [x] 6.2 Move `agent-docs/deployment/*.md.hbs` files to `.claude/skills/judo-deployment/`
- [x] 6.3 Register `judo-deployment` skill in `fullstack-project.yaml`

## 7. Create judo-database Skill
<!-- PARALLEL: false -->

- [x] 7.1 Create `.claude/skills/judo-database/SKILL.md.hbs` with metadata only:
  - name: judo-database
  - description: Database schema evolution and database patterns
- [x] 7.2 Move `agent-docs/database/*.md.hbs` files to `.claude/skills/judo-database/`
- [x] 7.3 Register `judo-database` skill in `fullstack-project.yaml`

## 8. Create judo-configuration Skill
<!-- PARALLEL: false -->

- [x] 8.1 Create `.claude/skills/judo-configuration/SKILL.md.hbs` with metadata only:
  - name: judo-configuration
  - description: Application configuration and environment setup
- [x] 8.2 Move `agent-docs/configuration/*.md.hbs` files to `.claude/skills/judo-configuration/`
- [x] 8.3 Register `judo-configuration` skill in `fullstack-project.yaml`

## 9. Create judo-domain Skill
<!-- PARALLEL: false -->

- [x] 9.1 Create `.claude/skills/judo-domain/SKILL.md.hbs` with metadata only:
  - name: judo-domain
  - description: Domain documentation generation and diagram tools
- [x] 9.2 Move `agent-docs/domain/*.md.hbs` files to `.claude/skills/judo-domain/`
- [x] 9.3 Register `judo-domain` skill in `fullstack-project.yaml`

## 10. Delete Old Folders
<!-- PARALLEL: true -->

- [x] 10.1 Delete `agent-docs/` folder entirely
- [x] 10.2 Delete `.claude/skills/judo-model-cli-operator/patterns/` folder
- [x] 10.3 Update `judo-model-cli-operator/SKILL.md.hbs` to reference `judo-model` skill

## 11. Update Template Registry
<!-- PARALLEL: false -->

- [x] 11.1 Remove all `agent-docs/` entries from `fullstack-project.yaml`
- [x] 11.2 Remove old `patterns/` entries from `fullstack-project.yaml`
- [x] 11.3 Verify all new skill entries are registered
- [x] 11.4 Update any file paths that reference agent-docs

## 12. Handle Root-Level agent-docs Files
<!-- PARALLEL: false -->

- [x] 12.1 Move `agent-docs/tooling-guide.md.hbs` to appropriate skill or AGENTS.md
- [x] 12.2 Move `agent-docs/architectural-patterns.md.hbs` to appropriate skill
- [x] 12.3 Move `agent-docs/generalization-guide.md.hbs` to `judo-model/`
- [x] 12.4 Move `agent-docs/document-structure.md.hbs` to appropriate location
- [x] 12.5 Move `agent-docs/openspec-install-instruction.md.hbs` to appropriate location

## 13. Verification
<!-- PARALLEL: false -->
<!-- GATE: mvn clean install -->

- [x] 13.1 Run `mvn clean install`
- [x] 13.2 Verify generated project has all skills:
  - judo-backend/
  - judo-frontend/
  - judo-model/ (with querying/, mutations/, tracing/ subfolders)
  - judo-integration-testing/
  - judo-e2e-testing/
  - judo-deployment/
  - judo-database/
  - judo-configuration/
  - judo-domain/
- [x] 13.3 Verify no `agent-docs/` folder exists in generated project
- [x] 13.4 Verify no `patterns/` folder exists in generated project
- [x] 13.5 Verify each SKILL.md has metadata only (name, description)
- [x] 13.6 Verify documentation files preserved with folder hierarchy
- [x] 13.7 Verify all file references updated correctly
