# AGENTS.md — `judo-esm-fullstack-project-template-application/src/main/resources/web-root/src/main/resources`

Static web page of the application list and the vendored front-end libraries it loads. Minified libraries were checked by their header only.

| File | Purpose |
| --- | --- |
| `bootstrap-table-filter-control.min.js` | Minified vendored JS, MIT. Header is the bootstrap-table banner with `@version v1.19.1`. Only the header was read. |
| `bootstrap-table.min.css` | Minified vendored CSS of bootstrap-table, MIT. Header `@version v1.19.1`. Only the header was read. |
| `bootstrap-table.min.js` | Minified vendored JS of bootstrap-table, MIT. Header `@version v1.19.1`. Only the header was read. |
| `bootstrap.min.css` | Minified vendored CSS of Bootstrap v4.0.0, MIT. Defines `:root` custom properties. Only the header was read. |
| `bootstrap.min.js` | Minified vendored JS of Bootstrap v4.0.0, MIT. Its UMD wrapper requires `jquery` and `popper.js`. Only the header was read. |
| `index.html` | Page that fills `#table` from `apps/application_list.json` and adds `overallResult` per row from `/system/health?tags=...&format=json`. Bugs: class `table-stripped` is misspelled; `<title>` is still `Hello, world!`; a failed health fetch leaves the whole list without `overallResult`. |
| `jquery-3.2.1.slim.min.js` | Minified slim jQuery v3.2.1, MIT. Header lists the removed modules, for example `-ajax` and `-effects`. Only the header was read. |
| `popper.min.js` | Minified Popper.js UMD build by Federico Zivolo, MIT. Sets `Popper` on the global object when no module system is present. Only the header was read. |
