## Why

The template ships a whole Claude Code agent system (JUDOSPEC: 18 subagents, 10 commands, 32 hooks, skills, scripts, SQLite registry) into every generated project, plus the GSD planning history that built it (`.planning/`, 393 files). Agent tooling moves on a far faster cycle than the template, is tied to one agent harness, and fights the generator: every root file is checksum-tracked, so an agent that edits a generated `AGENTS.md` breaks the next `./judo.sh generate-root`. JUDO-specific agent behaviour now belongs in a separate pi plugin, and the knowledge (agent-docs, best practices, model blueprints) in the `judo-blueprint` repo. The template should generate the project, the `judo-cli.jar` that the plugin drives, and a minimal, harness-agnostic `AGENTS.md`. Nothing else.

## What Changes

- **BREAKING** Stop generating all `.claude/**` output (agents, commands, hooks, rules, scripts, skills, scaffold templates, `settings.json`) and `judospec/config.json`. This covers 174 `fullstack-project.yaml` entries, including 6 that today are generated even when `generateAgentCli=false` (4 agents + `judo-implement-feature` and `judo-model-documentation` commands). On the next `generate-root` the generator deletes these files from existing projects unless the user lists them in `.generator-ignore`.
- **BREAKING** Stop generating `CLAUDE.md`, `openspec/AGENTS.md` and `openspec/project.md`.
- Replace `AGENTS.md.hbs` (319 lines of JUDOSPEC routing) with a minimal, harness-agnostic guide modelled on the pi project-init `coding` profile: project overview, Code Instructions (think first, simplicity, surgical changes, goal-driven TDD, communication) and a Commands block filled with the project's `./judo.sh` / Maven commands, plus one JUDO rule: change the model through `judo-cli.jar`, never by hand-editing the `.model` XML.
- **BREAKING** Stop generating `agent-docs/**` (74 templates, including `agent-docs/domain/**`). The guides are maintained in `judo-blueprint`.
- Delete the documentation link helpers `EsmProjectHelper.docLink`/`localHubLink` and their skill-mode internals (`hubFilename`, `isCrossSkillReference`, `extractSkillFromPath`, `transformReadmeToSkill`). Their only callers were the agent-docs templates.
- Keep the root `pom.xml.hbs` `download-cli-for-generate-root` profile and `shouldGenerateAgentCli()`; generating `target/judo-cli.jar` is the one agent-related output the template still owns.
- Generated `gitignore`: drop the `judospec/.blueprint-cache/` entry.
- Repository hygiene: delete `.planning/`, `TODO.md`, empty `en/`, the repo-level `.claude/` (`doctester`, `docwriter`, stray `judospec_registry.py.hbs`), the GSD/Claude `.gitignore` entries, and the 10 JUDOSPEC capability specs (`agent-fleet`, `apply-engine`, `archive-system`, `entry-point`, `guard-system`, `pipeline-overview`, `proposal-pipeline`, `research-pipeline`, `state-management`, `verification-system`). Rewrite `openspec/config.yaml` context and the repo `AGENTS.md`/`README.md`/`CONTRIBUTING.md`/`llms.txt` to describe the template only. The full history stays in git.

## Capabilities

### New Capabilities

_(none)_

### Modified Capabilities

- `template-resources`: the registry no longer declares agent-harness output; a minimal harness-agnostic `AGENTS.md` is the only agent-facing file; agent-docs are no longer generated (they live in `judo-blueprint`); the CLI-jar requirements are unchanged.
- `template-helpers`: the documentation link helpers are removed; `shouldGenerateAgentCli` gates only the CLI download.

## Impact

- **Templates**: `judo-esm-fullstack-project-template-root/src/main/resources/` loses `.claude/` (104 files), `judospec/`, `CLAUDE.md.hbs` and `openspec/*.hbs`. `agent-docs/` (74 files, 74 yaml entries) is removed. `AGENTS.md.hbs`, `gitignore` and `fullstack-project.yaml` change.
- **Java**: `EsmProjectHelper` (link helpers removed). `StoredVariableHelper` is unchanged.
- **Generated projects**: after upgrading, `generate-root` deletes previously generated `.claude/**`, `judospec/config.json`, `CLAUDE.md`, `openspec/AGENTS.md` and `openspec/project.md` and `agent-docs/**`, and rewrites `AGENTS.md`. User data under `judospec/changes/` etc. is not generator-tracked and is left alone. Release notes must say so.
- **Downstream**: the new pi plugin (separate repo) takes over agent behaviour, KB wiring and `/judo-init`. `judo-blueprint` holds the agent-docs. Both are separate repos.
- **Assumptions recorded**:
  - The `generateAgentCli` name is kept, and renaming it is out of scope.
