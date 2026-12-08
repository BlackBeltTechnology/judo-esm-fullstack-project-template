# SYSTEM actors and frontends (`systemActorFrontends`)

Change: `openspec/changes/system-actor-no-frontend` (JNG-6466; master change in the judo-ng superproject).

An ESM actor with `kind="SYSTEM"` is an API-only client (its Keycloak client is `BEARER_ONLY`; no browser login).
The template therefore generates **no frontend-side artifacts** for it, unless it is listed in the generator parameter
`systemActorFrontends`.

## Frontend actors

An actor is a *frontend actor* when its `kind` is `HUMAN`, or when it is a `SYSTEM` actor whose fully qualified name
(`actorType.fQName`, e.g. `rackinspect::services::ai_service::AiService`) is listed in `systemActorFrontends`
(comma-separated, whitespace ignored, empty by default):

```properties
systemActorFrontends=rackinspect::services::ai_service::AiService
```

Only frontend actors get, in both layouts (`usePipeline` true and false):

- `frontend-react/<actor>/` (`pom.xml`, `.generator-ignore`, `generator-parameter.properties`) and
  `e2e/<actor>/pom.xml`;
- the `Run And Open <model> <actor> Frontend.launch` launcher;
- the `<module>` entry in `frontend-react/pom.xml` and `e2e/pom.xml`, and the actor in `frontend-react/README.adoc`;
- the frontend dependency in `karaf-features/pom.xml` and the bundle in `feature.xml`;
- the `ui-react-`, `ui-typescript-rest-` and `ui-e2e-<actorPath>` generators in `application/model/pipeline.yaml`.

Backend modules (sdk, rest, internal, app, schema, docker, interceptors) are the same for every actor.

A model with at least one `SYSTEM` actor and no frontend actor is generated as if `generateFrontendModule=false` and
no e2e module were requested (no empty aggregator, no dangling `<module>`). The decision is made on all actors of the
model, not on the `actors` generator filter. The root `README.adoc` and `judo.sh` are not adapted to that case.

## Validation

When the frontend, e2e or launcher module is generated, every entry must be the fully qualified name of a `SYSTEM`
actor of the model; otherwise generation fails with a message naming the entry and listing the model's `SYSTEM`
actors (also logged at ERROR). With none of these modules generated the parameter has no effect and is not checked.

## Upgrading a project that has a SYSTEM actor (BREAKING generated output)

On the next generate the `SYSTEM` actor loses its frontend, e2e module, launcher, Karaf bundle and UI generators.
Either

- set `systemActorFrontends=<fqName>` **before** regenerating to keep the frontend, or
- regenerate, then delete the leftovers: the generator's stale-file cleanup removes the actor's per-actor poms,
  `generator-parameter.properties` and launcher, but `frontend-react/<actor>/.generator-ignore` protects itself and the
  earlier UI-generator output in `frontend-react/<actor>/` and `e2e/<actor>/` stays (inert: not in the reactor).
  Delete both folders, and drop `.generator-ignore` entries and `pipeline.yaml.generator-ui-*` fragment overrides that
  only existed as a workaround (files protected by `.generator-ignore` are not regenerated or removed).

Projects without `SYSTEM` actors generate byte-identical output.

## Implementation

`StoredVariableHelper` (`-common`): `parseSystemActorFrontends`, `systemActorFrontends()`, `isFrontendActor(actor)`,
`frontendActorTypes(actors)`, `hasFrontendActors(model)` (pure, never throw: the engine renders every Handlebars
template even when its condition is false) and `systemActorFrontendsValid(model)` (validating; only called from SpEL
`conditionExpression`s of `fullstack-project.yaml`, after the module flag). Handlebars loops use
`{{# each (frontendActorTypes actorTypes) as |actorType| }}`. The parameter is not written to generated root files
(`generator-parameter.properties`, `README.adoc`), to keep their output byte-identical.
