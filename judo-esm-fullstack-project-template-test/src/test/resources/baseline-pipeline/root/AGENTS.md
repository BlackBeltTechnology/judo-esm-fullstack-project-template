# northwind

## Project Overview

northwind is a JUDO fullstack application generated from the ESM model
`model/northwind.model`. The backend, REST API, database schema
and React frontend are generated from that model; hand-written code lives in the
customization points the generator leaves for it.

> This file is generated once and then owned by you (it is listed in
> `.generator-ignore`). Keep it lean: it loads into every agent turn.

## Code Instructions

Behavioral guidelines to reduce common coding mistakes. Bias toward caution over
speed. For trivial tasks, use judgment.

### 1. Think Before Coding

- State assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them; don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- Never speculate about code you have not opened. Read the specific file first.
- Before any major change, confirm the plan.

### 2. Simplicity First

- Minimum code that solves the problem. Nothing speculative.
- No features beyond what was asked; no abstractions for single-use code.
- No error handling for impossible scenarios.
- DRY: extract a shared helper when a pattern repeats; don't pre-extract for one call site.

### 3. Surgical Changes

- Touch only what you must. Match existing style.
- Don't refactor things that aren't broken.
- Remove imports/variables your changes made unused; leave pre-existing dead code (mention it).
- Every changed line traces directly to the request.
- Never edit generated files; change the model or the customization point instead.

### 4. Goal-Driven Execution (TDD)

- Turn tasks into verifiable goals with explicit success criteria.
- Write or update tests first, verify they fail, then write the minimal implementation to pass.
- For multi-step tasks, state a brief plan with a verify step each.

### 5. Communication

- Give a high-level explanation of what changed; don't dump diffs without summary.

## Changing the Model

- Read and change the ESM model only through the model CLI:
  `java -jar target/judo-cli.jar --help`.
- Never hand-edit or parse the `model/*.model` XML.
- `target/judo-cli.jar` is downloaded by `./judo.sh generate-root`; run it first if the jar is missing.
- After a model change, regenerate (`./judo.sh generate`) and build.

## Commands

```bash
./judo.sh generate-root   # regenerate the project root (and download target/judo-cli.jar)
./judo.sh generate        # regenerate the application from the model
./judo.sh build           # build the project, running the tests
./judo.sh start           # run the application with postgresql and keycloak
./judo.sh stop            # stop the application and its containers
./judo.sh status          # show container status
```

All commands and options are listed in the `print-help` usage block at the top of `judo.sh`.
