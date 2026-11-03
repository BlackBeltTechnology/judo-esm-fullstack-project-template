## Context

See proposal.md (Why). The facts that constrain the approach:

- **The generator owns what it writes.** `judo-generator-commons` `ModelGenerator.writeDirectory` keeps a `.generated-files` checksum list. On each `generate-root` it:
  1. deletes tracked files the template no longer produces;
  2. fails with "manual changes in the generated files" when a tracked file was edited (`validateChecksum`);
  3. adds generated root files to the `# JUDO GENERATOR BLOCK` of `.gitignore` (except `pom.xml`, `judo.sh` and `.mvn/jvm.config`).

  Paths matching `.generator-ignore` globs are skipped by all three: not written, not deleted, not checksum-checked, not gitignored.
- **When `.generator-ignore` is read.** It is read from the target directory at the start of `writeDirectory`. The template's own `generatorignore` (copied, and listing itself) does not exist yet on a project's first generation.
- **Old entries are not all gated.** 168 of the 174 `.claude`/`judospec` yaml entries are gated by `#shouldGenerateAgentCli()`. 6 are ungated (4 agents, 2 commands).
- **agent-docs are in `judo-blueprint`.** The 74 `agent-docs/**` templates (backend, frontend, model, deployment, testing, domain) are maintained in the `judo-blueprint` repository. `docLink`/`localHubLink` have no callers outside them.

## Goals / Non-Goals

**Goals:**
- Generated projects contain project code, `target/judo-cli.jar` (when enabled) and one minimal user-owned `AGENTS.md`. Nothing harness-specific.
- Existing projects upgrade cleanly with one documented manual step at most.

**Non-Goals:**
- Building the pi plugin, `/judo-init`, KB config or CLI wrapping tool (separate repo and change).
- Editing `judo-blueprint`.
- Renaming `generateAgentCli` / `shouldGenerateAgentCli`, or changing the CLI download (JNG-6400 behaviour stays exactly as specified).
- Fixing the CLI-version phase-ordering open question from `root-only-cli-download`.

## Decisions

### D1: One-shot AGENTS.md via the generated `.generator-ignore`
Add `AGENTS.md` to the template's `generatorignore` (the file copied to the project's `.generator-ignore`).
- On a project's **first** generation, `.generator-ignore` is absent when the ignore list is read, so `AGENTS.md` is written.
- From then on it is ignored: never rewritten, never deleted, never checksum-validated, never added to `.gitignore`, so it is committed and owned by the user.

*Alternatives:*
- Keep it fully generated: rejected, because user and agent edits would break `generate-root`.
- Stop generating it and leave it to the plugin's `/judo-init`: rejected, because the user wants a harness-agnostic baseline in every project.
- Use `.generator-checksum-ignore`: rejected, because that file would still be overwritten on every run.

*Test before relying on it:* this depends on the read-before-write ordering in `writeDirectory`. Task 2.1 proves it with a two-pass generation before any template change lands.

### D2: AGENTS.md content = pi project-init `coding` profile, made JUDO-concrete and harness-agnostic
Take `profiles/coding/AGENTS.md.tmpl` from pi-agent-dashboard's project-init skill.

| Part of the profile | What happens to it |
|---|---|
| Project Overview | Filled from `{{ model.name }}` / artifactId |
| Code Instructions §1–5 (including §4 Goal-Driven Execution (TDD)) | Kept, with `kb agents`/`kb_search` hints removed |
| Commands | Filled with the generated project's real commands: `./judo.sh build` / `generate-root` / `start` / `stop`, plus `mvn` test/build |
| OpenSpec section | Dropped (harness/workflow-specific) |
| Discipline Skills table | Dropped (skill-specific) |
| DOX marker block | Not added; the plugin's `/judo-init` appends it in the user-owned file |

Add one JUDO section:
- change the model with `java -jar target/judo-cli.jar …`, never by hand-editing `model/*.model`;
- run `./judo.sh generate-root` before using the CLI (that is when the jar appears).

Keep the root lean, per the project-init guidance.

### D3: Remove harness output by deleting yaml entries and sources together, ungated ones included
Delete every yaml entry whose output path is under `.claude/` or `judospec/`, or is `CLAUDE.md`, `openspec/AGENTS.md` or `openspec/project.md`. Delete each entry's `.hbs` source in the same commit.

The generator's own delete pass then cleans existing projects. No migration script is needed.

*Alternative:* flip the 6 ungated entries to gated and keep the files. Rejected: it leaves dead templates behind and does not meet the spec.

### D4: Stop generating agent-docs
Delete all 74 `agent-docs/**` yaml entries and their `.hbs` sources, including `agent-docs/domain/**`. The guides live in `judo-blueprint`. Nothing in the template (`judo.sh`, poms) calls the domain-doc scripts, so nothing else changes. The generator's delete pass removes the tracked copies from existing projects.

*Alternative:* keep generating them until a parity check against the blueprint passes. Rejected: the blueprint already holds the docs.

### D5: Delete the link helpers
`docLink` and `localHubLink` existed only for agent-docs (133 calls, including a skill output mode). With agent-docs gone they have no callers. Delete them with their private helpers (`isCrossSkillReference`, `extractSkillFromPath`, `transformReadmeToSkill`) and `hubFilename`. No unit test is kept for removed code.

### D6: Repository hygiene
- Delete `.planning/`, `TODO.md`, `en/`, the repo `.claude/` and the GSD/Claude `.gitignore` lines.
- Delete the 10 JUDOSPEC specs as a plain directory removal in this change. They have no requirement blocks (they fail `openspec validate`), so they cannot be expressed as REMOVED deltas. They are also not template capabilities.
- Rewrite `openspec/config.yaml` context to describe the template.
- Fix `README.md`, `CONTRIBUTING.md`, `AGENTS.md` and `llms.txt`: remove JUDOSPEC mentions and correct the `.adoc` links to `.md`.

## Risks / Trade-offs

- **[Risk] Existing projects keep regenerating `AGENTS.md`.** Their `.generator-ignore` is user-owned (it lists itself), so it never gains the new `AGENTS.md` line. Their old `AGENTS.md` is overwritten with the minimal one, and any later edit trips the checksum guard. → Mitigation: release note step "add `AGENTS.md` to `.generator-ignore` before or after upgrading". Until then, `./judo.sh generate-root` reports the file clearly.
- **[Risk] Upgrade deletes `.claude/**`** files that users customised but did not list in `.generator-ignore`. → Mitigation: those were generator-tracked, so customising them already broke checksums. The release note tells users to add anything they want to keep to `.generator-ignore` first.
- **[Risk] D1 ordering assumption is wrong**, i.e. `.generator-ignore` is written before the ignore list is read. → Mitigation: task 2.1 tests it first. Fallback: ship `AGENTS.md` only via `/judo-init` and drop the template output (needs a spec update).
- **[Risk] Upgrade deletes generated `agent-docs/**`.** → Mitigation: the release note points to `judo-blueprint` and tells users to list any customised doc in `.generator-ignore` first.
- **[Trade-off]** Projects with `generateAgentCli=false` keep their JUDOSPEC-free state but also lose the 6 ungated agent files. They were half a system without the rest.

## Migration Plan

1. Land D1–D6. Release the template.
2. Consumer upgrade:
   - optionally add `AGENTS.md` to `.generator-ignore`;
   - run `./judo.sh generate-root`. Harness files and `agent-docs/**` disappear, `AGENTS.md` becomes the minimal guide, and `target/judo-cli.jar` is unchanged.
3. Rollback: revert the template commits and re-release. The generator re-creates the removed files on the next `generate-root`.

## Open Questions

_(none)_
