## Context

The design lives in the master change: `judo-ng/openspec/changes/project-local-toolchain/design.md` (D1–D14, Risks, Migration Plan, Doubt Review with four cycles). This file records only the module-local notes the implementer needs.

## Module notes

- **Decisions that apply here:** D1 (wrapper, `mavenVersion` 3.9.10, `mavenRepoUrl`), D2 (`ignoredFiles`, second sync + checksum, double `generate-root` on upgrade), D3 (`judo.sh` selection, `judo.sh version`, stderr), D4 (templated `.sdkmanrc`, sdkman function, `JUDO_SDKMAN`), D5 (`pnpmw`), D6 (one default; pins stay in `frontend-react`/`e2e`/`model`; ui-e2e parameters), D7 (`web-root` slot, validation inside the shared accessors), D11 (docs/scripts, `AGENTS.md`), D13 (smoke run, fixtures), D14 (line endings, repo `.gitattributes`).
- **Validation placement:** templates render concurrently. The custom-frontend validation therefore runs first in every web-root/single-actor accessor of `StoredVariableHelper`, so the message is deterministic. It does not run only in registry condition expressions (master D7).
- **Model pom:** keeps `node-version`, `pnpm-version`, `node-install-dir` (`model-build-pipeline`). `PipelineLayoutTest.modelPomDefinesEveryPropertyThePipelineReads` must stay green.
- **Baselines:** both `baseline-pipeline` and `baseline-workflow` are re-captured once. The diff must stay within the allow-list in the master `model-build-pipeline` delta (test-plan TP-67).
- **Upgrade fixture:** pass 1 uses the last template version without the toolchain files, as a fixed version (the latest release generates them itself). Syncs run through the generated pom's own executions, not inline test-pom configuration (TP-8, TP-9).

## Superseded draft decisions

The first draft of this module change put a single node/pnpm pin in the root pom, made `pnpmw` parse the root pom, defaulted `mavenVersion` to 3.9.4 and assumed a single `generate-root` on upgrade. The master doubt review rejected all four (`model-build-pipeline`, JNG-6459, sdkman's effective Maven 3.9.10, the update/`<uris>` interpolation order).
