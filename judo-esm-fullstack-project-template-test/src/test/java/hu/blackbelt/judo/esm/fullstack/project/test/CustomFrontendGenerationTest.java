package hu.blackbelt.judo.esm.fullstack.project.test;

/*-
 * #%L
 * JUDO ESM Fullstack Project Template Test
 * %%
 * Copyright (C) 2018 - 2026 BlackBelt Technology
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

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The opt-in custom-frontend slot of the ESM {@code web-root} module (change project-local-toolchain, master D7;
 * test-plan TP-49, TP-50): unchanged without {@code customFrontendDir}; with it, the executions, install directory,
 * environment variable and packaged directory. Generation failures are asserted by the invoker validation projects
 * ({@code src/it/validation}) and {@code StoredVariableHelperTest}.
 */
class CustomFrontendGenerationTest {

    static final String FRONTEND_PLUGIN = "frontend-maven-plugin";
    static final List<String> DEFAULT_CONTENT = List.of("bootstrap.min.css", "bootstrap.min.js",
            "bootstrap-table.min.js", "bootstrap-table.min.css", "bootstrap-table-filter-control.min.js", "index.html",
            "jquery-3.2.1.slim.min.js", "popper.min.js");

    static Path webRoot(Path application) {
        return application.resolve("web-root");
    }

    static Path custom() {
        return GeneratedTrees.tree("variants/customfrontend/application");
    }

    // TP-49: unset -> the web-root module is what the template generated before (reviewed baseline)
    @Test
    void defaultWebRootEqualsBaseline() {
        Path generated = webRoot(GeneratedTrees.application());
        Path baseline = GeneratedTrees.basedir().resolve("src/test/resources/baseline-pipeline/root/application/web-root");
        assertEqualTrees(baseline, generated, "default");
    }

    // TP-49: empty customFrontendDir (customFrontendDist is then ignored and not validated)
    @Test
    void emptyCustomFrontendDirIsOff() {
        Path off = webRoot(GeneratedTrees.tree("variants/customfrontend-off"));
        assertEqualTrees(webRoot(GeneratedTrees.application()), off, "empty customFrontendDir");
    }

    static void assertEqualTrees(Path expectedTree, Path actualTree, String what) {
        Map<String, Path> expected = GeneratedTrees.files(expectedTree);
        Map<String, Path> actual = GeneratedTrees.files(actualTree);
        assertTrue(expected.size() > 5, "web-root files: " + expected.keySet());
        assertEquals(expected.keySet(), actual.keySet(), what + ": file list");
        List<String> differences = new ArrayList<>();
        expected.forEach((name, file) -> {
            if (!GeneratedTrees.normalised(file).equals(GeneratedTrees.normalised(actual.get(name)))) {
                differences.add(name);
            }
        });
        assertTrue(differences.isEmpty(), what + ": differs from the default web-root: " + differences);
    }

    /** Pnpm executions of the web-root pom: arguments -> phase, plus where they are declared (profile id or build). */
    static Map<String, String> pnpmExecutions(Document pom, List<Node> all) {
        Map<String, String> byArguments = new LinkedHashMap<>();
        for (Node execution : all) {
            if (Poms.texts(execution, "goals/goal").contains("pnpm")) {
                byArguments.put(Poms.text(execution, "configuration/arguments").trim(), Poms.text(execution, "phase"));
            }
        }
        return byArguments;
    }

    // TP-50: the generated web-root pom of the custom-frontend variant
    @Test
    void customFrontendBindings() {
        Path webRoot = webRoot(custom());
        Document pom = Poms.parse(webRoot.resolve("pom.xml"));

        // the custom frontend and its output, relative to the module
        assertEquals("${project.basedir}/../frontend-custom", Poms.text(pom, "/project/properties/custom-frontend-dir"));
        assertEquals("${project.basedir}/../frontend-custom/dist", Poms.text(pom, "/project/properties/custom-frontend-dist"));

        // install directory isolated from frontend-react (.nodejs) and e2e
        assertEquals("${maven.multiModuleProjectDirectory}/.nodejs/web-root",
                Poms.text(pom, "/project/properties/node-install-dir"));
        assertEquals(ToolchainVersionsTest.NODE_DEFAULT, Poms.text(pom, "/project/properties/node-version"));
        assertEquals(ToolchainVersionsTest.PNPM_DEFAULT, Poms.text(pom, "/project/properties/pnpm-version"));
        assertEquals(ToolchainVersionsTest.PLUGIN_DEFAULT,
                Poms.text(pom, "/project/properties/frontend-maven-plugin-version"));

        // executions in the main build
        List<Node> build = Poms.nodes(pom, "/project/build/plugins/plugin[artifactId='" + FRONTEND_PLUGIN
                + "']/executions/execution");
        assertFalse(build.isEmpty(), "frontend-maven-plugin executions in the build");
        Map<String, String> main = pnpmExecutions(pom, build);
        assertEquals("generate-resources", main.get("install --frozen-lockfile"), main.toString());
        assertEquals("process-resources", main.get("run build"), main.toString());
        assertEquals("test", main.get("run test"), main.toString());
        assertEquals("verify", main.get("run lint"), main.toString());
        assertFalse(main.containsKey("run test:e2e"), "test:e2e only in the profile: " + main);
        List<Node> install = build.stream().filter(e -> Poms.texts(e, "goals/goal").contains("install-node-and-pnpm"))
                .toList();
        assertEquals(1, install.size(), "install-node-and-pnpm execution");
        assertEquals("generate-resources", Poms.text(install.get(0), "phase"));
        assertEquals("${node-install-dir}", Poms.text(install.get(0), "configuration/installDirectory"));

        // e2e only with the profile
        Node profile = Poms.profile(pom, "custom-frontend-e2e");
        assertNotNull(profile, "profile custom-frontend-e2e");
        assertTrue(Poms.nodes(profile, "activation").isEmpty() || Poms.nodes(profile, "activation/activeByDefault").isEmpty(),
                "not active by default");
        List<Node> e2e = Poms.nodes(profile, "build/plugins/plugin[artifactId='" + FRONTEND_PLUGIN
                + "']/executions/execution");
        assertEquals(Map.of("run test:e2e", "verify"), pnpmExecutions(pom, e2e));

        // every pnpm execution: no packageManager self-switch, working directory = the custom frontend
        List<Node> pnpm = new ArrayList<>(build);
        pnpm.addAll(e2e);
        int checked = 0;
        for (Node execution : pnpm) {
            if (Poms.texts(execution, "goals/goal").contains("pnpm")) {
                checked++;
                assertEquals("false", Poms.text(execution,
                        "configuration/environmentVariables/npm_config_manage_package_manager_versions"),
                        Poms.text(execution, "id"));
                assertEquals("${custom-frontend-dir}", Poms.text(execution, "configuration/workingDirectory"),
                        Poms.text(execution, "id"));
            }
        }
        assertEquals(5, checked, "install, build, test, lint, test:e2e");

        // skip mapping
        String text = GeneratedTrees.read(webRoot.resolve("pom.xml"));
        for (String skip : List.of("skipCustomFrontend", "skipPrepareNodeJS", "skipTests", "maven.test.skip")) {
            assertTrue(text.contains(skip), skip + " in web-root pom");
        }

        // packaged directory
        String include = Poms.text(pom, "/project/build/plugins/plugin[artifactId='maven-bundle-plugin']"
                + "/configuration/instructions/Include-Resource");
        assertTrue(include.contains("frontend-custom/dist"), "Include-Resource: " + include);

        // no default web-root content, placeholder instead
        for (String name : DEFAULT_CONTENT) {
            assertFalse(Files.exists(webRoot.resolve("src/main/resources/" + name)), "default content " + name);
        }
        assertTrue(Files.isRegularFile(webRoot.resolve("src/main/placeholder/index.html")), "placeholder page");
        assertEquals(new TreeSet<>(List.of("pom.xml", "src/main/placeholder/index.html")),
                new TreeSet<>(GeneratedTrees.files(webRoot).keySet()), "web-root files");
    }
}
