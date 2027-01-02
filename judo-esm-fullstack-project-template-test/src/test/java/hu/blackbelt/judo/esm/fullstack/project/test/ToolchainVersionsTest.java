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

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * One source for the node/pnpm/frontend-maven-plugin versions (change project-local-toolchain, master D6; test-plan
 * TP-35, TP-37): every pin of a generated project comes from the {@code nodeVersion}/{@code pnpmVersion} parameters,
 * with one default, and the model pom keeps the pipeline properties.
 */
class ToolchainVersionsTest {

    static final String NODE_DEFAULT = "24.13.1";
    static final String PNPM_DEFAULT = "10.15.0";
    static final String PLUGIN_DEFAULT = "1.12.1";
    /** The parameter values of the {@code toolchain} variant (not the defaults, so a literal cannot pass). */
    static final String NODE_VARIANT = "22.14.0";
    static final String PNPM_VARIANT = "9.15.9";

    static String pomProperty(Path pom, String name) {
        return Poms.text(Poms.parse(pom), "/project/properties/" + name);
    }

    /** {@code PNPMW_<name>=<value>} of pnpmw / pnpmw.cmd. */
    static String pnpmwValue(Path script, String name) {
        Matcher m = Pattern.compile("PNPMW_" + name + "=[\"']?([^\"'\\s]+)").matcher(GeneratedTrees.read(script));
        assertTrue(m.find(), "PNPMW_" + name + " in " + script);
        return m.group(1);
    }

    /** All pins of a generated project (root = the root of the tree). */
    static Map<String, String> pins(Path root, String key, boolean pipeline) {
        Path app = root.resolve("application");
        Map<String, String> result = new LinkedHashMap<>();
        String property = key.equals("NODE") ? "node-version" : key.equals("PNPM") ? "pnpm-version"
                : "frontend-maven-plugin-version";
        result.put("frontend-react/pom.xml", pomProperty(app.resolve("frontend-react/pom.xml"), property));
        result.put("e2e/pom.xml", pomProperty(app.resolve("e2e/pom.xml"), property));
        if (!key.equals("PLUGIN") && pipeline) { // the workflow-layout model pom has no node/pnpm properties
            result.put("model/pom.xml", pomProperty(app.resolve("model/pom.xml"), property));
        }
        String pnpmwKey = key.equals("PLUGIN") ? "FRONTEND_PLUGIN_VERSION" : key + "_VERSION";
        result.put("pnpmw", pnpmwValue(root.resolve("pnpmw"), pnpmwKey));
        result.put("pnpmw.cmd", pnpmwValue(root.resolve("pnpmw.cmd"), pnpmwKey));
        return result;
    }

    static void assertAll(String what, String expected, Map<String, String> pins) {
        pins.forEach((file, value) -> assertEquals(expected, value, what + " in " + file));
    }

    // TP-35: parameter values reach every pin
    @Test
    void parametersReachEveryPin() {
        Path root = GeneratedTrees.tree("variants/toolchain");
        boolean pipeline = true;
        assertAll("node", NODE_VARIANT, pins(root, "NODE", pipeline));
        assertAll("pnpm", PNPM_VARIANT, pins(root, "PNPM", pipeline));
        assertAll("frontend-maven-plugin", PLUGIN_DEFAULT, pins(root, "PLUGIN", pipeline));
        assertE2eGeneratorParameters(root.resolve("application"), true);
    }

    // TP-35: defaults are identical across all generated files (one default per template)
    @Test
    void defaultsAreIdenticalEverywhere() {
        for (String tree : List.of("root", "root-workflow")) {
            Path root = GeneratedTrees.tree(tree);
            boolean pipeline = tree.equals("root");
            assertAll("node", NODE_DEFAULT, pins(root, "NODE", pipeline));
            assertAll("pnpm", PNPM_DEFAULT, pins(root, "PNPM", pipeline));
            assertAll("frontend-maven-plugin", PLUGIN_DEFAULT, pins(root, "PLUGIN", pipeline));
            assertE2eGeneratorParameters(root.resolve("application"), pipeline);
        }
    }

    /** One plugin version literal across all generated poms of the tree (no module keeps its own). */
    @Test
    void oneFrontendPluginVersion() {
        Path app = GeneratedTrees.application();
        TreeSet<String> versions = new TreeSet<>();
        GeneratedTrees.files(app).forEach((name, file) -> {
            if (name.endsWith("pom.xml") && !name.startsWith("web-root/src")) {
                Matcher m = Pattern.compile("<frontend-maven-plugin-version>([^<\\s]+)<").matcher(GeneratedTrees.read(file));
                while (m.find()) {
                    versions.add(m.group(1));
                }
            }
        });
        assertEquals(new TreeSet<>(List.of(PLUGIN_DEFAULT)), versions);
    }

    /** The ui-e2e generator gets nodeVersion / pnpmVersion (pipeline fragment and workflow configuration). */
    @SuppressWarnings("unchecked")
    static void assertE2eGeneratorParameters(Path application, boolean pipeline) {
        if (pipeline) {
            Map<String, Object> yaml = GeneratedTrees.yaml(application.resolve("model/pipeline.yaml"));
            int checked = 0;
            for (Map<String, Object> generator : (List<Map<String, Object>>) yaml.get("generators")) {
                if (String.valueOf(generator.get("name")).startsWith("ui-e2e-")) {
                    Map<String, Object> parameters = (Map<String, Object>) generator.get("templateParameters");
                    assertTrue(parameters != null, generator.get("name") + " has templateParameters");
                    assertEquals("${node-version}", String.valueOf(parameters.get("nodeVersion")), "" + generator.get("name"));
                    assertEquals("${pnpm-version}", String.valueOf(parameters.get("pnpmVersion")), "" + generator.get("name"));
                    checked++;
                }
            }
            assertTrue(checked > 0, "ui-e2e generators in pipeline.yaml");
        } else {
            List<String> actors = GeneratedTrees.frontendActors(application);
            assertFalse(actors.isEmpty());
            for (String actor : actors) {
                Document pom = Poms.parse(application.resolve("e2e/" + actor + "/pom.xml"));
                Node execution = Poms.nodes(pom, "//execution[id='execute-ui-e2e-template-generation']").get(0);
                assertEquals("${node-version}", Poms.text(execution, "configuration/templateParameters/nodeVersion"), actor);
                assertEquals("${pnpm-version}", Poms.text(execution, "configuration/templateParameters/pnpmVersion"), actor);
            }
        }
    }

    // JNG-6592: the base images of all Docker images have the Java version of .sdkmanrc
    @Test
    void dockerImagesFollowSdkmanJava() {
        assertJavaImages("root", "21-latest");
        assertJavaImages("root-workflow", "21-latest");
        assertJavaImages("variants/toolchain", "25-latest");
        assertJavaImages("variants/standalone", "25-jre-latest");
    }

    private static void assertJavaImages(String tree, String dockerTag) {
        Path root = GeneratedTrees.tree(tree);
        String major = dockerTag.substring(0, dockerTag.indexOf('-'));
        assertTrue(GeneratedTrees.read(root.resolve(".sdkmanrc")).contains("java=" + major + "."), tree + ": .sdkmanrc");
        Path application = root.resolve("application");
        List<String> images = Poms.texts(Poms.parse(application.resolve("docker/pom.xml")), "//from/image");
        assertFalse(images.isEmpty(), tree + ": images of docker");
        images.forEach(image -> assertEquals("azul/zulu-openjdk-debian:" + dockerTag, image, tree + ": docker"));
        Path schema = application.resolve("schema/pom.xml");
        assertEquals("azul/zulu-openjdk-debian:" + major + "-latest", pomProperty(schema, "java-base-image"), tree + ": schema");
        assertEquals(List.of("${java-base-image}"),
                Poms.texts(Poms.parse(schema), "//from/image").stream().distinct().toList(), tree + ": schema");
    }

    // TP-37: the model pom keeps the pipeline properties
    @Test
    void modelPomKeepsPipelineProperties() {
        Path pom = GeneratedTrees.application().resolve("model/pom.xml");
        assertEquals(NODE_DEFAULT, pomProperty(pom, "node-version"));
        assertEquals(PNPM_DEFAULT, pomProperty(pom, "pnpm-version"));
        assertEquals("${maven.multiModuleProjectDirectory}/.nodejs", pomProperty(pom, "node-install-dir"));
    }
}
