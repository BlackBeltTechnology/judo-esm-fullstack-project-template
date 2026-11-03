# Release notes: agent tooling moved out of the template

Paste into the PR description / release.

**BREAKING for generated projects.** On the next `./judo.sh generate-root` the generator deletes the agent-harness files that earlier template versions generated:

- `.claude/**` (agents, commands, hooks, rules, scripts, skills, `settings.json`), including the 4 agents and 2 commands that were generated even with `generateAgentCli=false`
- `judospec/config.json`
- `CLAUDE.md`, `openspec/AGENTS.md`, `openspec/project.md`
- `agent-docs/**`, including `agent-docs/domain/**`. The guides now live in [judo-blueprint](https://github.com/BlackBeltTechnology/judo-blueprint).

Files the generator never tracked (for example `judospec/changes/**`) are left alone.

**Before upgrading:**

- Add anything you want to keep to `.generator-ignore`.
- Add `AGENTS.md` to `.generator-ignore`. New projects get it there automatically. Existing projects don't, because `.generator-ignore` is user-owned. Without the entry, `generate-root` replaces your `AGENTS.md` with the new minimal one, and later edits trip the checksum check.

**What stays the same:** `generateAgentCli=true` still downloads `target/judo-cli.jar` on `generate-root`, unchanged.

**What's new:** `AGENTS.md` is a minimal, harness-agnostic guide: project overview, coding rules including TDD, `./judo.sh` commands, and the rule to change the model only through `judo-cli.jar`. After first generation it is yours.

**Where agent behaviour went:** JUDO agent behaviour (model-CLI tool, knowledge base over `judo-blueprint`, `/judo-init`) moves to a separate pi plugin.
