package hu.blackbelt.judo.esm.fullstack.project.archetype;

/*-
 * #%L
 * JUDO ESM Fullstack Project Template
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Template;
import com.github.jknack.handlebars.io.FileTemplateLoader;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Renders the runtime actor templates themselves — not a mirror of their expressions — so the
 * served context path, the injected {@code base href} and the application's own resource
 * addressing are asserted against the files a generated project actually receives.
 *
 * <p>Multi-actor and single-actor modes are both covered: the single-actor case is the one where a
 * generation-fixed resource path would name a path the actor's bundle does not serve.
 */
class RuntimeActorServedPathTemplateTest {

    private static final String TEMPLATE_ROOT = "src/main/resources";

    private static String renderActorPom(boolean singleActor, String singleApplicationPath) throws IOException {
        Handlebars handlebars = new Handlebars(new FileTemplateLoader(new File(TEMPLATE_ROOT), ""));
        handlebars.registerHelper("lowerCase", (context, options) -> String.valueOf(context).toLowerCase());
        // Naming helpers live in the common module and contribute nothing to the served path; they
        // are resolved to empty so the rendering exercises this module's own templates.
        handlebars.registerHelperMissing((context, options) -> "");

        Map<String, Object> model = new HashMap<>();
        model.put("name", "Northwind");

        Map<String, Object> actorType = new HashMap<>();
        actorType.put("name", "Admin");
        actorType.put("fQName", "Northwind::Admin");

        Map<String, Object> scope = new HashMap<>();
        scope.put("model", model);
        scope.put("actorType", actorType);
        scope.put("groupId", "com.example");
        scope.put("projectPostfix", "");
        scope.put("shouldGenerateSingleActorApplication", singleActor);
        scope.put("singleApplicationPath", singleApplicationPath);

        Template template = handlebars.compile("frontend-runtime/actor/pom.xml.hbs");
        return template.apply(scope);
    }

    private static String renderApp() throws IOException {
        Handlebars handlebars = new Handlebars(new FileTemplateLoader(new File(TEMPLATE_ROOT), ""));

        Map<String, Object> model = new HashMap<>();
        model.put("name", "Northwind");
        Map<String, Object> actorType = new HashMap<>();
        actorType.put("name", "Admin");

        Map<String, Object> scope = new HashMap<>();
        scope.put("model", model);
        scope.put("actorType", actorType);

        return handlebars.compile("frontend-runtime/actor/src/App.tsx.hbs").apply(scope);
    }

    @Test
    void multiActorRuntimeIsServedAtTheModelAndActorPath() throws IOException {
        String pom = renderActorPom(false, null);

        assertTrue(pom.contains("<Web-ContextPath>/${model-name}/${actor-name}</Web-ContextPath>"), pom);
        assertTrue(pom.contains("<base href=\"/${model-name}/${actor-name}/\">"), pom);
        assertFalse(pom.contains("_runtime"), "the served path must not name the frontend implementation");
    }

    @Test
    void singleActorRuntimeOwnsTheConfiguredRootPath() throws IOException {
        String rootPom = renderActorPom(true, null);
        assertTrue(rootPom.contains("<Web-ContextPath>/</Web-ContextPath>"), rootPom);
        assertFalse(rootPom.contains("<base href="), "at the root path index.html's own base href is already correct");

        String scopedPom = renderActorPom(true, "/northwind");
        assertTrue(scopedPom.contains("<Web-ContextPath>/northwind</Web-ContextPath>"), scopedPom);
        assertTrue(scopedPom.contains("<base href=\"/northwind/\">"), scopedPom);
        assertFalse(scopedPom.contains("${actor-name}"), "single-actor mode does not qualify the path by actor");
    }

    @Test
    void applicationLocatesItsModelRelativeToTheServedPath() throws IOException {
        String app = renderApp();

        assertTrue(app.contains("const basePath = new URL(document.baseURI).pathname.replace(/\\/$/, \"\");"), app);
        assertTrue(app.contains("modelSource={`${basePath}/models/Northwind-ui.model`}"), app);
        assertTrue(app.contains("basePath: basePath,"), app);
        assertFalse(app.contains("_runtime"), "the application must not assert its own served path");
    }
}
