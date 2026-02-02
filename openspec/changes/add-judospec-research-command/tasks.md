## 1. Domain Skills

- [ ] 1.1 Create `judo-model-cli-readonly.yaml.hbs` skill template with CLI query patterns for model exploration
- [ ] 1.2 Create `judo-model-docs.yaml.hbs` skill template with JUDO model documentation
- [ ] 1.3 Create `judo-backend-docs.yaml.hbs` skill template with backend documentation (interceptors, services, DI)
- [ ] 1.4 Create `judo-frontend-docs.yaml.hbs` skill template with frontend documentation (React, hooks, theming, i18n)
- [ ] 1.5 Verify skills are valid YAML with proper skill frontmatter structure

## 2. Researcher Agents

- [ ] 2.1 Create `judo-model-researcher.md.hbs` agent with sonnet model, `judo-model-docs` and `judo-model-cli-readonly` skills, `disallowedTools: [Edit]`
- [ ] 2.2 Create `judo-backend-researcher.md.hbs` agent with sonnet model, `judo-backend-docs` and `judo-model-cli-readonly` skills, `disallowedTools: [Edit]`
- [ ] 2.3 Create `judo-frontend-researcher.md.hbs` agent with sonnet model, `judo-frontend-docs` and `judo-model-cli-readonly` skills, `disallowedTools: [Edit]`
- [ ] 2.4 Create `judo-domain-researcher.md.hbs` coordinating agent with sonnet model, `judo-model-cli-readonly` skill, `disallowedTools: [Edit]`
- [ ] 2.5 Verify each agent outputs to correct file path (`research/model.md`, `research/backend.md`, `research/frontend.md`, `research.md`)

## 3. Hook Templates

- [ ] 3.1 Create `researcher-guard.py.hbs` PreToolUse hook that blocks Edit and outputs XML delegation hint to stderr
- [ ] 3.2 Create `agent-logger.py.hbs` PostToolUse hook that logs to `.claude/logs/session-<id>.jsonl`
- [ ] 3.3 Create `format-agent-decision.py.hbs` SubagentStop hook that outputs XML `<agent_result>` format to stderr
- [ ] 3.4 Verify hook templates use proper Python shebang and exit codes

## 4. Command Template

- [ ] 4.1 Create `research.md.hbs` command template with orchestrator logic
- [ ] 4.2 Implement parallel spawning of domain researchers (model, backend, frontend) using Task tool
- [ ] 4.3 Implement wait-for-all logic before spawning coordinator
- [ ] 4.4 Implement coordinator spawn after domain researchers complete
- [ ] 4.5 Add topic argument handling (prompt if missing)
- [ ] 4.6 Add state tracking integration with `judospec/state.md`

## 5. State Template

- [ ] 5.1 Create `judospec/state.md.hbs` initial state template with phase tracking structure
- [ ] 5.2 Define state fields for research phase progress

## 6. Template Registry

- [ ] 6.1 Register all skill templates in `fullstack-project.yaml`
- [ ] 6.2 Register all agent templates in `fullstack-project.yaml`
- [ ] 6.3 Register all hook templates in `fullstack-project.yaml`
- [ ] 6.4 Register command template in `fullstack-project.yaml`
- [ ] 6.5 Register state template in `fullstack-project.yaml`

## 7. Build and Verification

- [ ] 7.1 Run `mvn clean install` to build the template
- [ ] 7.2 Verify generated files exist in consumer project after regeneration
- [ ] 7.3 Test `/judospec:research` command execution in consumer project
