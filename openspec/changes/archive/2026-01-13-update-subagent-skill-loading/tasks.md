## 1. Update Subagent Metadata Headers
<!-- PARALLEL: false -->

- [x] 1.1 Update `judo-model-development.md.hbs` metadata:
  - Add full metadata header: name, description, tools, model, skills
  - Add `skills: judo-model`
  - Remove inline CLI documentation
  - Keep only system prompt
- [x] 1.2 Update `judo-backend-development.md.hbs` metadata:
  - Add full metadata header: name, description, tools, model, skills
  - Add `skills: judo-backend, judo-model`
  - Remove any inline model documentation
- [x] 1.3 Update `judo-integration-testing.md.hbs` metadata:
  - Add full metadata header: name, description, tools, model, skills
  - Add `skills: judo-integration-testing, judo-model`
  - Remove any inline model documentation
- [x] 1.4 Update `judo-model-cli-operator.md.hbs` (if exists as subagent):
  - Add full metadata header with Bash restrictions reference
  - Add `skills: judo-model`
  - Add `tools: Read, Grep, Glob, Bash`
- [x] 1.5 Update `judo-frontend-development.md.hbs` metadata:
  - Add `skills: judo-frontend`
- [x] 1.6 Update `judo-e2e-testing.md.hbs` metadata:
  - Add `skills: judo-e2e-testing`
- [x] 1.7 Update `judo-deployment.md.hbs` metadata:
  - Add `skills: judo-deployment`

## 2. Remove Inline Documentation from Subagents
<!-- PARALLEL: true -->

- [x] 2.1 Strip inline CLI docs from `judo-model-development.md.hbs` (skills provide this)
- [x] 2.2 Strip inline model docs from `judo-backend-development.md.hbs`
- [x] 2.3 Ensure each subagent has only: metadata header + system prompt

## 3. Remove Conditional Blocks from Agents
<!-- PARALLEL: true -->

- [x] 3.1 Remove `{{#if enableModelCli}}` blocks from `judo-model-development.md.hbs`
- [x] 3.2 Remove any remaining conditionals from other agent templates

## 4. Remove Conditional Blocks from Commands
<!-- PARALLEL: true -->

- [x] 4.1 Remove conditionals from `judo-query-model.md.hbs`
- [x] 4.2 Remove conditionals from `judo-model-entity.md.hbs`
- [x] 4.3 Remove conditionals from `judo-get-element.md.hbs`
- [x] 4.4 Remove conditionals from `judo-list-entities.md.hbs`

## 5. Remove Conditional Blocks from Documentation
<!-- PARALLEL: true -->

- [x] 5.1 Remove conditionals from `agent-docs/model/README.md.hbs`
- [x] 5.2 Remove conditionals from `agent-docs/tooling-guide.md.hbs`
- [x] 5.3 Remove conditionals from `agent-docs/model/esm-query-cheatsheet.md.hbs`
- [x] 5.4 Remove conditionals from `AGENTS.md.hbs`

## 6. Remove enableModelCli Configuration
<!-- PARALLEL: false -->

- [x] 6.1 Remove `enableModelCli` from `generator-parameter.properties.hbs`
- [x] 6.2 Remove `shouldEnableModelCli()` method from `EsmProjectHelper.java`
- [x] 6.3 Search and remove any remaining `enableModelCli` variable references

## 7. Update Template Registry
<!-- PARALLEL: false -->

- [x] 7.1 Remove `conditionExpression: "#shouldEnableModelCli()"` from CLI skill entries
- [x] 7.2 Make all CLI-related templates unconditional

## 8. Configure CLI Agent Bash Restrictions
<!-- PARALLEL: false -->

- [x] 8.1 Create/update `.claude/settings.local.json.hbs` template with:
  - Bash permission rules for CLI-only commands
  - Allow patterns: `Bash(source ./judo.sh)`, `Bash(java -jar */judo-model-cli-*.jar *)`, `Bash(./judo.sh *)`
- [x] 8.2 Register settings template in `fullstack-project.yaml` if not present
- [x] 8.3 Document Bash permission patterns in generated project README or AGENTS.md

## 9. Verification
<!-- PARALLEL: false -->
<!-- GATE: mvn clean install -->

- [x] 9.1 Run `mvn clean install`
- [x] 9.2 Verify each subagent has full metadata header (name, description, tools, model, skills where applicable)
- [x] 9.3 Search for `enableModelCli` in all templates - must return 0 results
- [x] 9.4 Search for `shouldEnableModelCli` in Java files - must return 0 results
- [x] 9.5 Search for `{{#if enableModelCli}}` in templates - must return 0 results
- [x] 9.6 Verify subagents are lightweight (no inline documentation)
- [x] 9.7 Verify skills follow 3-level structure (metadata, instructions, resources)
- [x] 9.8 Verify generated `.claude/settings.local.json` has CLI Bash restrictions
- [x] 9.9 Generate test project and verify skills auto-load correctly