# Spec Delta

## ADDED Requirements

### Requirement: The systemActorFrontends parameter SHALL be parsed into a list
`StoredVariableHelper` SHALL expose the constant `SYSTEM_ACTOR_FRONTENDS = "systemActorFrontends"`, the pure
`parseSystemActorFrontends(String)` and the no-argument `systemActorFrontends()` reading the generation parameter.
The list SHALL be split on `,`, trimmed, without empty entries and without duplicates, in first-seen order; unset
gives an empty list.

#### Scenario: Parse the list
- **WHEN** the value is unset, `""`, `" , "` or `" a::S , ,b::T,a::S "`
- **THEN** the list is `[]`, `[]`, `[]` and `[a::S, b::T]`

### Requirement: Frontend-actor selection helpers SHALL be pure
`isFrontendActor(ActorType)`, `frontendActorTypes(Collection)` and `hasFrontendActors(Model)` SHALL never throw,
whatever the `systemActorFrontends` value, because the generator engine renders every Handlebars template even
when its entry's condition is false. An actor is a frontend actor when its `kind` is not `SYSTEM` or its
`fQName` is listed. `frontendActorTypes` SHALL keep the input order. `hasFrontendActors` SHALL decide on all
`ActorType`s of the model's ResourceSet and return `false` only when the model has a `SYSTEM` actor and no frontend
actor (a model without any actor returns `true`). No result SHALL be cached.

#### Scenario: Decision table and order
- **WHEN** the actors `[H1, S, H2]` (HUMAN, SYSTEM unlisted, HUMAN) are filtered
- **THEN** `[H1, H2]` is returned; `S` listed in `systemActorFrontends` is kept

#### Scenario: Model level
- **WHEN** the model has only SYSTEM actors, none listed, and the template's `actorTypes` is `[S]`
- **THEN** `hasFrontendActors(model)` is `false`; with one actor listed, a HUMAN actor, or no actor at all it is `true`

### Requirement: systemActorFrontendsValid SHALL validate the list against the model
`systemActorFrontendsValid(Model)` SHALL return `true` when every entry is the `fQName` of a `SYSTEM` actor among
all actor types of the model's ResourceSet (not of the `actors`-filtered subset). Otherwise it SHALL log at ERROR and
throw `IllegalArgumentException` with a message naming each invalid entry and listing the model's SYSTEM actors'
`fQName`s. It SHALL be called only from SpEL `conditionExpression`s, after the module flag.

#### Scenario: Unknown or HUMAN entry
- **WHEN** the list is `m::NoSuch` (or the `fQName` of a HUMAN actor) and the model's SYSTEM actors are `m::S1`, `m::S2`
- **THEN** `IllegalArgumentException` naming `m::NoSuch`, `m::S1`, `m::S2`, logged once at ERROR; the pure helpers do not throw

#### Scenario: Entry filtered out of the run
- **WHEN** the list names SYSTEM actor `S` that exists in the ResourceSet but is not in the passed collection `[H]`
- **THEN** no exception; `frontendActorTypes([H])` is `[H]`
