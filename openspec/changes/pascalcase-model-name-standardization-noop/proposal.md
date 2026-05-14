## Why

This change is a **no-op cross-repo dependency note**. The actual implementation of "standardize new-project model names to PascalCase" lives in the sister repo `judo-version-updater-maven-plugin`, under the matching change folder `openspec/changes/pascalcase-model-name-standardization/`. The reason that repo owns the work is that the user-facing entry points (`create-judo-project` and `create-jsl-judo-karaf-project` Mojos) are the only places where `modelName` enters the JUDO toolchain — and that is the single right place to canonicalize it.

This template repo on `develop` has **zero `.hbs` references** to the slot-trio helpers (`kebabName` / `snakeName` / `pascalName`) and no `model.name` usage that depends on the raw input casing for correctness. Templates render `{{ model.name }}` from the parsed ESM file, and the sister repo guarantees that the on-disk ESM file is written with the canonical PascalCase form. Therefore this repo needs **no code changes** to participate in the JNG-6395 PascalCase canonicalization.

This change exists so that the openspec audit trail accurately records the cross-repo dependency and so that future agents reading the spec can see why no template work was required.

## What Changes

- **No code changes** in this repo. Confirmed by `git grep -n 'kebabName\|pascalName\|snakeName' -- '*.hbs'` on `feature/JNG-6395_Standard_pascal_case_model_name` (branched fresh off `develop` @ `709fed0`) returning zero hits.
- **DOCUMENTATION** — Add a short note to the project-root `AGENTS.md` under the "Template Variables" section explaining that `model.name` (as seen by every `.hbs`) is guaranteed PascalCase by `judo-version-updater-maven-plugin` and may be used directly without further normalization.
- **OPENSPEC HOUSEKEEPING** — Delete the local branch `feature/JNG-6395_Model_name_including_dash_character` (and any IT scaffolding it added under `judo-esm-fullstack-project-template-test/`) once the sister repo's change merges, since it represents the abandoned downstream approach.

## Capabilities

### Modified Capabilities

- `template-helpers`: documentation-only. The spec is amended to state that `model.name` arrives at templates pre-canonicalized to PascalCase, so the existing helpers (`plainName`, `pathName`, `filePathName`, `packageName`, etc.) operate on a canonical input.

## Impact

- **Cross-repo dependency.** This change is functionally a comment. The actual behavior change is delivered by `judo-version-updater-maven-plugin` (`feature/JNG-6395_Standard_pascal_case_model_name`). Release ordering: the plugin change MUST ship first (or simultaneously); this repo can ship at its own cadence afterwards.
- **No templates touched.** Estimated zero `.hbs` files affected, confirmed by grep.
- **Old branch supersession.** `feature/JNG-6395_Model_name_including_dash_character` on this repo is fully superseded. Its archived openspec change `openspec/changes/archive/helper-based-dash-support/` describes a downstream-helper approach that the team has now decided against in favour of entry-point canonicalization. We will leave the archive entry in place for historical context but mark it `SUPERSEDED` in a follow-up commit.
