## 1. Baseline (TDD: capture current generated output first)

- [x] 1.1 Run `mvn clean install` (Java 21) and record the file list of `judo-esm-fullstack-project-template-test/target/test-classes/esm/root/` to `/tmp/before.txt`. Verify: BUILD SUCCESS and the list contains `AGENTS.md`, `CLAUDE.md`, `openspec/AGENTS.md`, `openspec/project.md` and the 6 ungated `.claude/*` files.
- [x] 1.2 Removed: no automated absence test is added (by decision). Removals are verified once by the generated file-list diff in 8.1.

## 2. One-shot AGENTS.md mechanism (design D1)

- [x] 2.1 Prove the read-before-write ordering. In a scratch copy of the generated test project, add `AGENTS.md` to the template `generatorignore`, generate into an empty dir, then edit `AGENTS.md` and generate again with `validateChecksum=true`. Verify: pass 1 writes `AGENTS.md`; pass 2 neither overwrites it nor fails. If it fails, stop and update the design/spec (fallback in design Risks).
- [x] 2.2 Add `AGENTS.md` to `judo-esm-fullstack-project-template-root/src/main/resources/generatorignore`. Verify: `grep -x AGENTS.md` on the file matches.

## 3. Minimal AGENTS.md (design D2)

- [x] 3.1 Rewrite `judo-esm-fullstack-project-template-root/src/main/resources/AGENTS.md.hbs` from the pi project-init `coding` profile:
  - Project Overview from `{{ model.name }}`;
  - Code Instructions §1–5 including TDD, with no kb/skill hints;
  - Commands with real `./judo.sh build|generate-root|start|stop` and `mvn` lines;
  - a "Changing the model" rule (use `java -jar target/judo-cli.jar`, never hand-edit `model/*.model`; run `generate-root` first).

  No OpenSpec, Discipline Skills or DOX sections. Verify: the rendered `AGENTS.md` contains those sections and is under 120 lines.
- [x] 3.2 Cross-check every `./judo.sh` command named in the new `AGENTS.md.hbs` against the usage block of `judo.sh.hbs`. Verify: each command appears in `judo.sh.hbs` usage.

## 4. Remove harness templates (design D3)

- [x] 4.1 Delete `judo-esm-fullstack-project-template-root/src/main/resources/.claude/` (104 files). Verify: `git ls-files judo-esm-fullstack-project-template-root/src/main/resources/.claude | wc -l` is 0.
- [x] 4.2 Delete `judo-esm-fullstack-project-template-root/src/main/resources/judospec/config.json.hbs`, `CLAUDE.md.hbs` and `openspec/AGENTS.md.hbs` / `openspec/project.md.hbs`. Verify: none of those paths exist.
- [x] 4.3 Template registration: remove from `fullstack-project.yaml` every entry whose `pathExpression` is under `.claude/`, `judospec/` or `openspec/`, or is `CLAUDE.md`, together with the JUDOSPEC section comments. Verify:
  - `grep -cE "\.claude/|judospec/|'openspec/|CLAUDE\.md" fullstack-project.yaml` is 0;
  - a script confirms every remaining `templateName` exists on disk.
- [x] 4.4 In the generated `gitignore` template, remove the `judospec/.blueprint-cache/` block. Verify: `grep -c judospec gitignore` is 0.

## 5. Remove agent-docs and the link helpers (design D4, D5)

- [x] 5.1 Delete `judo-esm-fullstack-project-template-root/src/main/resources/agent-docs/**` (74 files, including `domain/`). Verify: `git ls-files judo-esm-fullstack-project-template-root/src/main/resources/agent-docs | wc -l` is 0.
- [x] 5.2 Remove the 74 `agent-docs/**` entries from `fullstack-project.yaml`. Verify: `grep -c agent-docs fullstack-project.yaml` is 0 and every remaining `templateName` exists on disk.
- [x] 5.3 Delete `EsmProjectHelper.docLink`/`localHubLink` and the skill-mode helpers (`hubFilename`, `isCrossSkillReference`, `extractSkillFromPath`, `transformReadmeToSkill`). Verify: `git grep -n "docLink\|localHubLink\|hubFilename"` returns nothing outside `openspec/`.
- [x] 5.4 Update `AGENTS.md`, `README.md`, `CONTRIBUTING.md`, `llms.txt` and `doc/use_tatami_pipeline.md`: drop agent-docs and helper references and point to `judo-blueprint`. Verify: `git grep -n agent-docs -- . ':!openspec/**'` returns only the `judo-blueprint` pointer in `AGENTS.md`.

## 7. Repository hygiene (design D6)

- [x] 7.1 Delete `.planning/`, `TODO.md`, `en/` and the repo-level `.claude/` (`doctester`, `docwriter`, `package.json`, `scripts/judospec_registry.py.hbs`). Verify: `git ls-files .planning TODO.md en .claude | wc -l` is 0.
- [x] 7.2 Remove the GSD/Claude lines (`.claude/agents/gsd-*` … `.claude/settings.json`) from the repo `.gitignore`, and add the JNG-6349 pi generated-state block (`.pi/dashboard/`, `.pi/memory/`, `.pi/**/*.log`) identical to the zeta estate. Verify: `grep -ci "gsd\|\.claude" .gitignore` is 0, and `git check-ignore -q .pi/dashboard/kb/index.db` succeeds while `.pi/skills/` stays committable.
- [x] 7.3 Delete the 10 JUDOSPEC specs under `openspec/specs/`: `agent-fleet`, `apply-engine`, `archive-system`, `entry-point`, `guard-system`, `pipeline-overview`, `proposal-pipeline`, `research-pipeline`, `state-management`, `verification-system`. Verify: `ls openspec/specs` lists only the `template-*` specs.
- [x] 7.4 Rewrite `openspec/config.yaml` `context`/`rules` to describe the template (Maven, Handlebars, helpers, test module; no JUDOSPEC). Verify: `grep -ci judospec openspec/config.yaml` is 0.
- [x] 7.5 Update repo docs (`AGENTS.md`, `README.md`, `CONTRIBUTING.md`, `llms.txt`):
  - drop JUDOSPEC/skill mentions and `generateAgentCli`'s "AI agent CLI documentation" wording (now "download judo-cli.jar");
  - fix the `.adoc` links to `.md`;
  - correct the template counts.

  Verify: `grep -rniE "judospec|\.adoc\)" AGENTS.md README.md CONTRIBUTING.md llms.txt` is empty.

## 8. Verify

- [x] 8.1 Run `mvn clean install` (Java 21). Verify:
  - BUILD SUCCESS, including the invoker build of the generated project;
  - a diff of the generated file list against `/tmp/before.txt` shows only the expected removals (harness files and `agent-docs/**`).
- [x] 8.2 Render with `generateAgentCli=true` and confirm the root `pom.xml` still contains the `download-cli-for-generate-root` profile with `<inherited>false</inherited>` and the overwrite flags. Verify by grepping the rendered `pom.xml`.
- [x] 8.3 Run `openspec validate extract-agent-tooling-from-template --strict`. Verify: no errors.
- [x] 8.4 Draft release notes in the PR description:
  - harness files are deleted on `generate-root`;
  - add `AGENTS.md` (and anything to keep) to `.generator-ignore`;
  - `target/judo-cli.jar` is unchanged;
  - agent behaviour moves to the pi plugin.

  Verify: the PR description contains these items.
