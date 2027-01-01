# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/keycloak-theme/src/main/resources/themes/keycloak-theme/login`

Keycloak login theme: the FreeMarker layout, the login and registration pages, the footer macro, and the theme properties that map CSS classes.

| File | Purpose |
| --- | --- |
| `error.ftl.hbs` | Error page built on the `registrationLayout` macro of `template.ftl`. Shows `message.summary` and a back-to-application link when `client.baseUrl` has content and `skipLink` is not set. |
| `footer.ftl.hbs` | Empty `content` macro for the login-box footer. Its comment says themes override this file to add a footer element, but this theme's `template.ftl` does not import it. |
| `login.ftl.hbs` | Login page. Username or email and password form posting to `url.loginAction`, remember-me, reset link, social provider buttons when `realm.password` and `social.providers` are set, and a registration link when enabled. Imports `template.ftl`. |
| `register.ftl.hbs` | Registration page with first name, last name and email. Username appears only when the realm does not use email as username. Password fields need `passwordRequired`, reCAPTCHA needs `recaptchaRequired`. Imports `template.ftl`. |
| `template.ftl.hbs` | Layout macro `registrationLayout` used by all pages. Writes head links from `properties.stylesCommon`, `styles`, `scripts`. Renders header, locale dropdown and alert box. Nested sections: `header`, `show-username`, `form`, `info`, `socialProviders`. |
| `theme.properties.hbs` | Theme properties: `parent=base`, imports `common/keycloak`, stylesheet `css/login.css`, and the `kc…Class` map for Patternfly markup. `kcLogoIdP-microsoft` maps to the Font Awesome windows icon, not a Microsoft icon. |
