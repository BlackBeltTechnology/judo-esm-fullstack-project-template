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

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.SDK_CORE;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.app;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.generateExecution;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.generators;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.pipeline;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.stringMap;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.strings;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.variant;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.workflowApp;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Generic fixes back-ported from RackInspect (JNG-6467): Guice DAO modules in the internal SDK (design D5).
 * See change: backport-rackinspect-generic-fixes.
 */
class GenericFixesTest {

    static final String GUICE_URI = String.format(SDK_CORE, "guice");
    static final Pattern EMPTY_VERSION = Pattern.compile("<((?:[\\w.-]+-)?version)>\\s*</\\1>");
    static final String GUICE_PREFIX = "${project.groupId}.northwind.guice";

    // ---------- D5: Guice modules ----------

    @Test
    void pipelinePsmInternalGeneratesGuiceModulesByDefault() {
        Map<String, Object> g = generators(pipeline(app())).get("psm-internal");
        assertTrue(strings(g.get("uris")).contains(GUICE_URI), "guice uri");
        assertEquals(GUICE_PREFIX, stringMap(g.get("templateParameters")).get("guicePrefix"));
    }

    @Test
    void workflowPsmInternalGeneratesGuiceModulesByDefault() {
        Node execution = generateExecution(workflowApp().resolve("internal/pom.xml"), "execute-psm-internal-generation");
        assertTrue(Poms.texts(execution, "configuration/uris/uri").contains(GUICE_URI), "guice uri");
        assertEquals(GUICE_PREFIX, Poms.text(execution, "configuration/templateParameters/guicePrefix"));
    }

    @Test
    void internalPomHasTheGuiceDependencies() {
        for (Path application : List.of(app(), workflowApp())) {
            Document pom = Poms.parse(application.resolve("internal/pom.xml"));
            assertEquals(List.of("${judo-psm-generator-sdk-core-version}"), Poms.texts(pom,
                    "/project/dependencies/dependency[artifactId='judo-psm-generator-sdk-core-guice']/version"), application.toString());
            assertEquals(List.of("5.1.0"), Poms.texts(pom,
                    "/project/dependencies/dependency[groupId='com.google.inject' and artifactId='guice']/version"), application.toString());
            assertEquals(List.of("provided"), Poms.texts(pom,
                    "/project/dependencies/dependency[groupId='com.google.inject' and artifactId='guice']/scope"), application.toString());
        }
    }

    @Test
    void internalBundleKeepsGuiceOutOfTheOsgiMetadata() {
        for (Path application : List.of(app(), workflowApp())) {
            Document pom = Poms.parse(application.resolve("internal/pom.xml"));
            String instructions = "/project/build/plugins/plugin[artifactId='maven-bundle-plugin']/configuration/instructions/";
            assertEquals(List.of("!${project.groupId}.northwind.guice, !*.internal*, !*.impl*, *"),
                    Poms.texts(pom, instructions + "_exportcontents"), application.toString());
            assertEquals(List.of("!com.google.inject, ${osgi-default-import}, *"),
                    Poms.texts(pom, instructions + "Import-Package"), application.toString());
            assertEquals(List.of(), Poms.texts(pom, instructions + "Export-Package"), application.toString());
        }
    }

    @Test
    void guiceGenerationCanBeTurnedOff() {
        Path application = variant("noguice");
        String pipeline = GeneratedTrees.read(application.resolve("model/pipeline.yaml"));
        String internalPom = GeneratedTrees.read(application.resolve("internal/pom.xml"));
        for (String text : List.of(pipeline, internalPom)) {
            assertFalse(text.contains("judo-psm-generator-sdk-core-guice"), text);
            assertFalse(text.contains("guicePrefix"), text);
            assertFalse(text.contains("com.google.inject"), text);
        }
        assertFalse(internalPom.contains("_exportcontents"), internalPom);
    }

    // ---------- JNG-6491: versions of the integration-test module ----------

    @Test
    void integrationTestVersionsComeFromJudoVersionProperties() throws IOException {
        Properties versions = new Properties();
        try (Reader reader = Files.newBufferedReader(app().getParent().resolve("judo-version.properties"))) {
            versions.load(reader);
        }
        for (Path application : List.of(app(), workflowApp())) {
            Document parent = Poms.parse(application.resolve("pom.xml"));
            Document pom = Poms.parse(application.resolve("integration-test/pom.xml"));
            Map.of("filestore-api", "osgi-filestore-version", "i18n-api", "osgi-i18n-version").forEach((artifact, key) -> {
                assertEquals(List.of("${" + key + "}"), Poms.texts(pom,
                        "/project/dependencies/dependency[artifactId='" + artifact + "']/version"), application.toString());
                assertEquals(List.of(versions.getProperty(key)), Poms.texts(parent, "/project/properties/" + key), application.toString());
            });
        }
    }

    /** JNG-6555: Guice 6 of the test runtime fails with the Guava 30 of judo-dao-api. */
    @Test
    void integrationTestSetsTheGuavaVersion() {
        for (Path application : List.of(app(), workflowApp())) {
            assertEquals(List.of("33.4.8-jre"), Poms.texts(Poms.parse(application.resolve("integration-test/pom.xml")),
                    "/project/dependencyManagement/dependencies/dependency[artifactId='guava']/version"), application.toString());
        }
    }

    /** An unknown template variable renders as an empty string, and Maven then rejects the module. */
    @Test
    void noGeneratedPomHasAnEmptyVersion() throws IOException {
        for (Path application : List.of(app(), workflowApp())) {
            try (Stream<Path> files = Files.walk(application)) {
                List<Path> empty = files.filter(p -> p.getFileName().toString().equals("pom.xml"))
                        .filter(p -> EMPTY_VERSION.matcher(GeneratedTrees.read(p)).find()).toList();
                assertEquals(List.of(), empty);
            }
        }
    }

    // ---------- D2 / D3: judo.sh ----------

    static String judoSh() {
        return GeneratedTrees.read(GeneratedTrees.root().resolve("judo.sh"));
    }

    /** The body of a shell function of the generated judo.sh ({@code name () {} up to the closing {@code }}). */
    static String function(String script, String name) {
        int start = script.indexOf("\n" + name + " () {");
        assertTrue(start >= 0, "function " + name);
        int end = script.indexOf("\n}", start + 1);
        return script.substring(start + 1, end + 2);
    }

    @Test
    void schemaDirDefaultsToTheApplicationDirectory() {
        List<String> assignments = judoSh().lines().filter(l -> l.startsWith("SCHEMA_DIR=")).collect(Collectors.toList());
        assertEquals(List.of("SCHEMA_DIR=$(cd \"$(dirname \"${schema_dir:-$APP_DIR}\")\"; pwd)/$(basename \"${schema_dir:-$APP_DIR}\")"),
                assignments);
    }

    @Test
    void dockerChecksMatchTheExactName() {
        String script = judoSh();
        Map<String, String> expected = Map.of(
                "docker_instance_running", "docker ps -q --filter \"name=^${INSTANCE_NAME}\\$\"",
                "docker_instance_exists", "docker ps -aq --filter \"name=^${INSTANCE_NAME}\\$\"",
                "docker_volume_exists", "docker volume ls -q --filter \"name=^${VOLUME_NAME}\\$\"",
                "docker_network_exists", "docker network ls -q --filter \"name=^${NETWORK_NAME}\\$\"");
        expected.forEach((name, command) -> {
            String body = function(script, name);
            assertTrue(body.contains("$(" + command + ")"), name + ":\n" + body);
            assertFalse(body.contains("| grep"), name + ":\n" + body);
        });
    }

    // ---------- D4: root .gitignore ----------

    @Test
    void rootGitignoreIgnoresDatabaseDumps() {
        String gitignore = GeneratedTrees.read(GeneratedTrees.root().resolve(".gitignore"));
        assertTrue(gitignore.lines().anyMatch("*_dump_*.tar.gz"::equals), gitignore);
    }

    // ---------- D1: actor UI parameter file ----------

    static List<String> keyValueLines(Path application, String actor) {
        return GeneratedTrees.read(application.resolve("frontend-react/" + actor + "/generator-parameter.properties"))
                .lines().filter(l -> !l.isBlank() && !l.startsWith("#")).collect(Collectors.toList());
    }

    @Test
    void actorParameterFileCarriesTheRootUiKeys() {
        Path application = variant("uikeys");
        List<String> actors = GeneratedTrees.frontendActors(application);
        assertFalse(actors.isEmpty());
        for (String actor : actors) {
            // set keys only, raw values (no HTML escaping), tablePageLimit is not a UI generator key
            assertEquals(List.of("useTableRowHighlighting=true", "customComponentAnnotationPrefix=a&b"),
                    keyValueLines(application, actor), actor);
        }
    }

    @Test
    void actorParameterFileWithoutUiKeysHasNoValues() {
        for (String actor : GeneratedTrees.frontendActors(app())) {
            assertEquals(List.of(), keyValueLines(app(), actor), actor);
            String file = GeneratedTrees.read(app().resolve("frontend-react/" + actor + "/generator-parameter.properties"));
            assertTrue(file.contains("Generated file"), file);
        }
    }

    @Test
    void rootParametersListTheGuiceSwitch() {
        String parameters = GeneratedTrees.read(GeneratedTrees.root().resolve("generator-parameter.properties"));
        assertTrue(parameters.lines().anyMatch("generateGuiceModules=true"::equals), parameters);
    }
}
