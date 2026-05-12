## Context

The template repository currently emits two independent Maven plugin executions that download `hu.blackbelt.judo.runtime:judo-model-cli:standalone:jar` into a generated project's `target/`:

1. **Root execution** — `judo-esm-fullstack-project-template-root/src/main/resources/pom.xml.hbs` (lines ~513–545), inside the `download-cli-for-generate-root` profile, activated by `-DgenerateRoot`. Phase: `validate`. Destination: `${project.basedir}/target/judo-cli.jar`.
2. **Submodule execution** — `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs` (lines ~91–132), inside the `download-model-cli` profile, activated by `<file><missing>${project.basedir}/target/judo-cli.jar</missing></file>`. Phase: `validate`. Destination: `${project.basedir}/target/judo-cli.jar` (the model submodule's own `target`).

Behavior empirically verified in `/tmp/maven-profile-test`:

```
mvn install                       → submodule execution fires every time
                                    (file is "missing" per module ${basedir})
                                  → application/model/target/judo-cli.jar created

mvn install -DgenerateRoot        → root execution fires AT EVERY MODULE
                                    (plugin executions inherit through
                                     build inheritance by default)
                                  → judo-cli.jar in root/target,
                                                child-a/target,
                                                child-a/sub/target
```

Authoritative references:
- Apache Maven docs, *Build Profiles*: profile definitions in parent POMs are resolved early in the Model Builder; only the **effects** of active profiles (e.g., plugin executions) propagate via standard build inheritance.
- Apache JIRA MNG-4120: `<file><missing>` activation is evaluated per-module against each module's own `${basedir}`.
- Apache Maven Dependency Plugin docs, *Overwrite Rules*: `dependency:copy` only overwrites by mtime comparison (`overWriteIfNewer`, default true) unless `overWriteReleases`/`overWriteSnapshots` or per-item `overWrite` is set to `true`.

The agent skills (`judo-model-cli/SKILL.md.hbs`, `judo-model-cli-readonly/SKILL.md.hbs`) and the Claude permission whitelist (`.claude/settings.json.hbs:8`) all reference `target/judo-cli.jar` from the **project root**, never from the model submodule. The submodule copy is unused.

Version flow (today):
```
generator-parameter.properties.hbs → judoModelCliVersion handlebars value
                                   → baked into root pom.xml as
                                     <judo-model-cli-version>X.Y.Z</…>
generated project's judo-version.properties (rewritten by
   judo-version-updater-maven-plugin under -DupdateJudoVersions)
                                   → read by properties-maven-plugin
                                     (phase: initialize) in generate-root
                                     profile, overrides the static value
```

Phase ordering inside `generate-root`: `validate` (dependency:copy) → `initialize` (properties-maven-plugin) → `generate-sources` (esm-generator). The download therefore uses the **static** pom value, not the value read from `judo-version.properties` in the same build. That's a separate problem; this change does not solve it. Instead, this change relies on the fact that `./judo.sh update` already runs with `-DupdateJudoVersions=true -DgenerateRoot` and that `judo-version-updater-maven-plugin` rewrites the pom property in-place; subsequent runs then use the updated property.

## Goals / Non-Goals

**Goals:**
- Make the root pom the **sole** owner of the `judo-model-cli` download.
- Guarantee that `${projectRoot}/target/judo-cli.jar` matches the effective `${judo-model-cli-version}` after any `-DgenerateRoot` run, regardless of local `.m2` cache state.
- Stop writing `judo-cli.jar` into any submodule's `target/` directory.
- Keep the change template-only (no helper code, no `fullstack-project.yaml` edits, no skill edits).

**Non-Goals:**
- Re-binding phases so the download sees the freshly-read `judo-version.properties` within a single build (separate concern, would need to move `properties-maven-plugin:read-project-properties` to an earlier phase or split into two passes).
- Teaching `judo-version-updater-maven-plugin` to manage `judo-model-cli-version` if it doesn't already (orthogonal investigation).
- Removing the now-unused `shouldGenerateAgentCli` helper from `EsmProjectHelper` (only the submodule reference is removed; the root reference still uses it).
- Migrating the download to `judo.sh` (we intentionally keep it inside Maven so reactor-aware properties resolve correctly).

## Decisions

### Decision 1 — Block plugin-execution inheritance with `<inherited>false</inherited>`

We add `<inherited>false</inherited>` directly on the `download-judo-cli-for-generate-root` `<execution>` element.

**Alternatives considered:**
- *Move the plugin out of `<build><plugins>` and into `<pluginManagement>` only.* Rejected: that prevents execution entirely, not just inheritance.
- *Filter by `${project.basedir} = ${maven.multiModuleProjectDirectory}` inside the configuration.* Rejected: Maven still runs the execution in every module to evaluate that, wasting log noise and reactor time.
- *Set `<inherited>false</inherited>` on the `<plugin>` itself.* Rejected: this also blocks the plugin's `pluginManagement` defaults from propagating; per-execution scoping is tighter and well-documented.

**Rationale**: `<inherited>false</inherited>` on the execution is the canonical Maven idiom for "this execution runs only in the POM where it is declared". Verified empirically in `/tmp/maven-profile-test` — with the flag set, only `root` ran the download under `-DgenerateRoot`; without it, every module ran it.

### Decision 2 — Force overwrite with `overWriteReleases` + `overWriteSnapshots`

We set both `<overWriteReleases>true</overWriteReleases>` and `<overWriteSnapshots>true</overWriteSnapshots>` in the execution's `<configuration>`.

**Alternatives considered:**
- *Per-item `<overWrite>true</overWrite>`.* Equivalent effect; we prefer the goal-level flags because they're discoverable (`mdep.overWriteReleases` user-property), set both kinds in one place, and survive future additions of more `<artifactItem>` entries.
- *Default `overWriteIfNewer=true` behaviour.* Rejected: the destination file's mtime is set when `dependency:copy` writes it, but the local-repo source `.jar` mtime can be older (cached from a prior run of another project). A version bump in `${judo-model-cli-version}` then leaves the **old** `judo-cli.jar` on disk because the *new* jar in `.m2` happens to be older than the destination. The user requirement ("root target should have the newest cli version after generate-root") demands an unconditional replace.
- *Run a Maven `delete` ahead of the copy.* More moving parts; same outcome as overwrite flags.

**Rationale**: One copy of a ~30MB jar per `generate-root` run is negligible compared to the rest of the lifecycle. The flags make the on-disk state a function of the resolved property, never of incidental filesystem timestamps.

### Decision 3 — Remove the submodule profile entirely (do not just disable)

We delete the entire `download-model-cli` profile in `judo-esm-fullstack-project-template-application/src/main/resources/model/pom.xml.hbs`, including its `{{#if (shouldGenerateAgentCli)}} ... {{/if}}` wrapper.

**Alternatives considered:**
- *Tighten activation (e.g., add an explicit property guard).* Rejected: the submodule download is fully redundant. Skills and agents only read the root copy.
- *Keep the profile but mark it inactive by default.* Rejected: same redundancy; future maintainers would have to re-explain why it exists.

**Rationale**: Dead code in templates is worse than dead code in regular source because every template touch is amplified across all generated projects. Removing is the simplest reversible change (git history retains the old config if we ever need to bring it back).

### Decision 4 — Bound to `validate` phase (unchanged)

We leave the binding at `<phase>validate</phase>`. The phase choice is irrelevant to the inheritance fix and the overwrite fix; changing it would expand the surface of the change without benefit.

### Decision 5 — No edits to `fullstack-project.yaml`

The `pom.xml` template paths are stable; we only modify the contents of the existing `.hbs` files. The yaml registry already covers both paths.

## Risks / Trade-offs

- **[Risk] Plain `mvn install` no longer materializes `judo-cli.jar` for users who never run `generate-root`** → Mitigation: this is intentional. The agent skills only operate on generated projects, and project generation always runs `generate-root` first. Generated `README.md`/`AGENTS.md` already direct users through `./judo.sh generate-root` before any CLI interaction.

- **[Risk] Extra 30MB copy on every `generate-root` because of unconditional overwrite** → Mitigation: copy is local (no network re-fetch — Maven still respects the resolver cache), wall-time impact is well under 1 s; trivial against the rest of the `generate-root` lifecycle.

- **[Risk] Phase-order edge case — within a single `generate-root` run, the download uses `${judo-model-cli-version}` baked into the pom, not whatever `judo-version.properties` carries** → Out of scope of this change; documented in *Context* and *Open Questions*. The existing `./judo.sh update` flow tolerates this because `judo-version-updater-maven-plugin` rewrites the pom property in-place; the next reactor pass (or the next invocation) picks it up.

- **[Trade-off] We do not migrate downloads to `judo.sh`** → Keeps Maven property resolution and reactor awareness intact; `judo.sh` would need to re-implement property reading and Maven coordinates. Net negative.

- **[Risk] If a generated project pins `<inherited>false</inherited>` correctly in the root but a downstream override re-adds the legacy profile to a submodule pom (via `generator-overrides`), the leak returns** → Mitigation: out of scope for this change; downstream overrides are explicit user opt-ins, and the proposal documents the removal so reviewers can spot reintroductions.

## Migration Plan

Template-only change; no migration scripts required.

1. Apply the two template edits (see `tasks.md`).
2. Rebuild the template archetype: `mvn clean install` from the repository root.
3. In a consumer/test project, regenerate via `./judo.sh generate-root` (or full `./judo.sh update`).
4. Verify post-conditions:
   - `<projectRoot>/target/judo-cli.jar` exists and matches the resolved `${judo-model-cli-version}`.
   - `application/model/target/judo-cli.jar` is absent.
   - No other submodule's `target/` contains `judo-cli.jar`.

**Rollback**: revert the two template edits and reissue `mvn install`. The submodule profile is preserved in git history if it ever needs to come back.

## Open Questions

- Should `properties-maven-plugin:read-project-properties` be moved from `initialize` to `validate` (or earlier) so that the same-build `generate-root` invocation downloads the **just-read** CLI version instead of the pom-baked one? This is a separate, follow-up change.
- Does `judo-version-updater-maven-plugin` currently track `judo-model-cli-version` in its allow-list? If not, a follow-up should either extend the plugin's config or migrate to `versions:update-property` for this single property.
