# Tasks — pascalcase-model-name-standardization-noop (JNG-6395)

This change is the cross-repo dependency note for the matching implementation in `judo-version-updater-maven-plugin`. There is no code work here.

Commits are taken at logical milestones, not per task. All commit messages MUST be prefixed `JNG-6395`.

## Phase 1 — Documentation

### Task 1.1 — Verify zero `.hbs` impact
- Run `git grep -n 'kebabName\|pascalName\|snakeName' -- '*.hbs'` and confirm zero hits.
- Run `git grep -n '{{ *model\.name *}}' -- '*.hbs' | wc -l` and record the count for context (no edits needed — these are all safe because the sister repo guarantees PascalCase upstream).
- Note results inline in this file.

#### Verification 2026-05-14

```
$ git grep -n 'kebabName\|pascalName\|snakeName' -- '*.hbs' | wc -l
0

$ git grep -E '\{\{ *model\.name *\}\}' -- '*.hbs' | wc -l
229
```

Zero references to the slot-trio helpers (they don't exist on `develop` anyway). 229 raw `{{ model.name }}` references across `.hbs` templates remain untouched and continue to operate correctly because the upstream Mojos guarantee `model.name` is PascalCase.

### Task 1.2 — Update `AGENTS.md`
- Edit the "Template Variables" section of the project-root `AGENTS.md` to add a brief note: `model.name` is guaranteed PascalCase by the `create-judo-project` / `create-jsl-judo-karaf-project` Mojos in `judo-version-updater-maven-plugin`. Templates SHOULD use `{{ model.name }}` directly; further normalization is unnecessary.
- Cross-reference the sister repo's openspec change: `judo-version-updater-maven-plugin/openspec/changes/pascalcase-model-name-standardization/`.

## Phase 2 — Spec deltas

### Task 2.1 — Amend `template-helpers/spec.md`
- Add a short note to `openspec/specs/template-helpers/spec.md` (under "Purpose" or a new "Input contract" subsection) stating that all helpers in this module operate on a `model.name` that has been canonicalized to PascalCase upstream by `judo-version-updater-maven-plugin`.

## Phase 3 — Cleanup of superseded branch

### Task 3.1 — Mark archived openspec change as superseded (N/A)
- Originally planned to amend `openspec/changes/archive/helper-based-dash-support/`. That archive never landed on `develop` (it lived only on the abandoned `feature/JNG-6395_Model_name_including_dash_character` branch). Nothing to do here. Task skipped.

### Task 3.2 — Delete stale feature branch (after sister-repo merge)
- After the sister repo's `feature/JNG-6395_Standard_pascal_case_model_name` is merged to `develop` and released, delete the local and remote `feature/JNG-6395_Model_name_including_dash_character` branches on this repo.
- Verify via `git branch -a | grep dash` returns nothing.

## Phase 4 — Archive

### Task 4.1 — Archive change folder
- Move `openspec/changes/pascalcase-model-name-standardization-noop/` to `openspec/changes/archive/YYYY-MM-DD-pascalcase-model-name-standardization-noop/`.

## Commit checkpoints

Suggested grouping:

1. **`JNG-6395 Document upstream PascalCase guarantee for model.name`** — after Phase 1 + Phase 2 (AGENTS.md + spec note together).
2. **`JNG-6395 Mark helper-based-dash-support archive as superseded`** — after Phase 3.1.
3. **`JNG-6395 Archive pascalcase-model-name-standardization-noop change`** — after Phase 4.
