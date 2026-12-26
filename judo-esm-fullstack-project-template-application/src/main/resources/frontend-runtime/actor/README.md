# Runtime frontend

This module is the model-driven runtime frontend of one actor, built on the `@judo/*` packages of
[judo-frontend-runtime](https://github.com/BlackBeltTechnology/judo-frontend-runtime). It is generated when the
project sets `frontendType=runtime`.

The app renders the actor's UI model at run time. `pnpm install` copies the model to `public/models/` and
generates the typed customization factory into `src/generated/`.

## Commands

```sh
pnpm install     # copy the model, generate src/generated
pnpm dev         # development server
pnpm build       # type check and production build
```

The Maven build of the module runs the same steps.

## Customization

Add overrides in `src/customizations/index.ts`. The generated `createCustomizations()` factory takes page, action
and element names from the model and checks them at compile time.
