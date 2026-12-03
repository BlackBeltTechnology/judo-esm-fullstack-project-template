## Context

The design is in the master change at the judo-ng superproject: `openspec/changes/adopt-yaml-pipeline/design.md`
(decisions D1–D8). This file records only the module-local mapping of those decisions onto template files.

## Goals / Non-Goals

See the master design. Module-local non-goal: the stray space in
`<judo-tatami-version>{{ judoTatamiVersion }} </judo-tatami-version>` is not fixed here. That would break the
byte-identical `usePipeline=false` guarantee (master D2); it goes to a separate ticket.

## Decisions

| Master decision | Template files |
|---|---|
| D1 flag | `StoredVariableHelper` (`USE_PIPELINE`, `shouldUsePipeline()`) |
| D2 branching | every touched `.hbs`: `{{# if shouldUsePipeline }} … {{ else }}<today's text>{{/ if }}` |
| D3 pipeline.yaml | `model/pipeline.yaml.hbs`, `model/pipeline.yaml.generator-template-parameters.fragment.hbs`, `model/pipeline.yaml.extra-generators.fragment.hbs`, helper `dialects()` |
| D4 model properties | `model/pom.xml.hbs` (pipeline branch: aliases, node/pnpm, UI template versions, enforcer) |
| D5 placeholders | `frontend-react/generator-overrides/{ui-react,ui-typescript}/gitkeep`, `frontend-react/actor/generator-parameter.properties` |
| D6 versions | `pom.xml.judo-properties-definition.fragment.hbs`, root `pom.xml` pin, `judo-esm-fullstack-project-template-test/pom.xml` |
| D7 verification | `judo-esm-fullstack-project-template-test/pom.xml` (invoker fix, second generation with `usePipeline=false`) |
| D8 judo.sh | `judo.sh.hbs` (pipeline branch), `model/pom.xml.hbs` (`pipeline.generate.*` aliases and skip profiles) |

## Risks / Trade-offs

See the master design. Module-local: the fragment files follow the existing naming convention
(`<file>.<name>.fragment.hbs`) and must be resolvable through the `generator-overrides` URI already listed in the
generated root and application generator executions.
