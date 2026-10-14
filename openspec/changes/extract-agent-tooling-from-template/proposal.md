## Why

The template ships a whole Claude Code agent system (JUDOSPEC: 18 subagents, 10 commands, 32 hooks, skills, scripts, SQLite registry) into every generated project. Agent tooling moves on a far faster cycle than the template, is tied to one agent harness, and fights the generator: every root file is checksum-tracked, so an agent that edits a generated `AGENTS.md` breaks the next `./judo.sh generate-root`. JUDO-specific agent behaviour now belongs in a separate pi plugin, and the knowledge (agent-docs, best practices, model blueprints) in the `judo-blueprint` repo. The template should generate the project, the `judo-cli.jar` that the plugin drives, and a minimal, harness-agnostic `AGENTS.md`. Nothing else.

## What Changes

- **BREAKING** Stop generating all `.claude/**` output (agents, commands, hooks, rules, scripts, skills, scaffold templates, `settings.json`) and `judospec/config.json`. This covers 174 `fullstack-project.yaml` entries, including 6 that today are generated even when `generateAgentCli=false` (4 agents + `judo-implement-feature` and `judo-model-documentation` commands). On the next `generate-root` the generator deletes these files from existing projects unless the user lists them in `.generator-ignore`.
- **BREAKING** Stop generating `CLAUDE.md`, `openspec/AGENTS.md` and `openspec/project.md`.
- Replace `AGENTS.md.hbs` (319 lines of JUDOSPEC routing) with a minimal, harness-agnostic guide modelled on the pi project-init `coding` profile: project overview, Code Instructions (think first, simplicity, surgical changes, goal-driven TDD, communication) and a Commands block filled with the project's `./judo.sh` / Maven commands, plus one JUDO rule: change the model through `judo-cli.jar`, never by hand-editing the `.model` XML.
- Move `agent-docs/` to `judo-blueprint`. The template stops generating its copy **only after** the blueprint copy (synced to the template's newer content and free of JUDOSPEC/skill references) is merged there. Until then a gate task blocks removal, so no doc content is lost.
- Remove the dead "skill mode" from `EsmProjectHelper.docLink`/`localHubLink`/`hubFilename` (output to `SKILL.md` / cross-skill text). Only plain markdown links remain.
- Keep the root `pom.xml.hbs` `download-cli-for-generate-root` profile and `shouldGenerateAgentCli()`; generating `target/judo-cli.jar` is the one agent-related output the template still owns.
- Generated `gitignore`: drop the `judospec/.blueprint-cache/` entry.
- Repository hygiene: keep `.planning/` (the GSD planning history, 393 files) as raw material to distill into blueprint/plugin knowledge later; delete `TODO.md`, empty `en/`, the repo-level `.claude/` (`doctester`, `docwriter`, stray `judospec_registry.py.hbs`), the GSD/Claude `.gitignore` entries, and the 10 JUDOSPEC capability specs (`agent-fleet`, `apply-engine`, `archive-system`, `entry-point`, `guard-system`, `pipeline-overview`, `proposal-pipeline`, `research-pipeline`, `state-management`, `verification-system`). Rewrite `openspec/config.yaml` context and the repo `AGENTS.md`/`README.md`/`CONTRIBUTING.md`/`llms.txt` to describe the template only. The full history stays in git.

## Capabilities

### New Capabilities

_(none)_

### Modified Capabilities

- `template-resources`: the registry no longer declares agent-harness output; a minimal harness-agnostic `AGENTS.md` is the only agent-facing file; agent-docs coverage moves to `judo-blueprint` behind a migration gate; the CLI-jar requirements are unchanged.
- `template-helpers`: documentation link helpers no longer have a skills output mode; `shouldGenerateAgentCli` gates only the CLI download.

## Impact

- **Templates**: `judo-esm-fullstack-project-template-root/src/main/resources/` loses `.claude/` (104 files), `judospec/`, `CLAUDE.md.hbs` and `openspec/*.hbs`. `AGENTS.md.hbs`, `gitignore` and `fullstack-project.yaml` change. Later (gated), `agent-docs/` (74 files, about 85 yaml entries) is removed.
- **Java**: `EsmProjectHelper` (link helpers simplified). `StoredVariableHelper` is unchanged.
- **Generated projects**: after upgrading, `generate-root` deletes previously generated `.claude/**`, `judospec/config.json`, `CLAUDE.md`, `openspec/AGENTS.md` and `openspec/project.md`, and rewrites `AGENTS.md`. User data under `judospec/changes/` etc. is not generator-tracked and is left alone. Release notes must say so.
- **Downstream**: the new pi plugin (separate repo) takes over agent behaviour, KB wiring and `/judo-init`. `judo-blueprint` (branch `feature/JNG-6380_cli_guidance`) receives the agent-docs. Both are separate changes in their own repos.
- **Assumptions recorded**:
  - `agent-docs/domain/` is generated from the user's `.model`, so it cannot live in the blueprint. It stays generated until the gate task resolves where it goes.
  - The `generateAgentCli` name is kept, and renaming it is out of scope.
