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
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.SDK_CORE;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.generators;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.pipeline;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.stringMap;
import static hu.blackbelt.judo.esm.fullstack.project.test.PipelineLayoutTest.strings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Project generated with {@code targetPlatform=guice} (JNG-6055): {@code esm/variants/standalone}, root and application. */
class StandaloneTargetTest {

    private static final String INSTRUCTIONS = "/project/build/plugins/plugin[artifactId='maven-bundle-plugin']/configuration/instructions/";
    private static final Path ROOT = GeneratedTrees.tree("variants/standalone");
    private static final Path APPLICATION = ROOT.resolve("application");

    private static Document pom(final String module) {
        return Poms.parse(APPLICATION.resolve(module).resolve("pom.xml"));
    }

    private static Map<String, String> modules(final Document pom) {
        return Poms.nodes(pom, "/project/profiles/profile[modules]").stream()
                .collect(Collectors.toMap(profile -> Poms.text(profile, "id"), profile -> String.join(",", Poms.texts(profile, "modules/module"))));
    }

    @Test
    void standaloneModuleReplacesTheKarafModules() {
        assertTrue(Files.exists(APPLICATION.resolve("standalone/pom.xml")));
        assertFalse(Files.exists(APPLICATION.resolve("karaf-features")));
        assertFalse(Files.exists(APPLICATION.resolve("karaf-offline")));
        assertFalse(Files.exists(APPLICATION.resolve("docker/overrided")));

        final Map<String, String> modules = modules(Poms.parse(APPLICATION.resolve("pom.xml")));
        assertEquals("standalone", modules.get("build-standalone"));
        assertFalse(modules.containsKey("build-karaf"), modules.toString());

        final Map<String, String> onKaraf = modules(Poms.parse(GeneratedTrees.application().resolve("pom.xml")));
        assertFalse(onKaraf.containsKey("build-standalone"), onKaraf.toString());
        assertFalse(Files.exists(GeneratedTrees.application().resolve("standalone")));
    }

    @Test
    void codeIsGeneratedForGuiceToo() {
        final Map<String, Map<String, Object>> generators = generators(pipeline(APPLICATION));

        assertTrue(strings(generators.get("psm-internal").get("uris")).contains(String.format(SDK_CORE, "guice-operation")));
        assertTrue(strings(generators.get("psm-rest").get("uris")).stream().anyMatch(uri -> uri.contains(":judo-psm-generator-jaxrs-guice:")));
        assertEquals("${project.groupId}.northwind.guice.rest", stringMap(generators.get("psm-rest").get("templateParameters")).get("guicePrefix"));
        for (String module : List.of("app", "interceptors")) {
            assertEquals(List.of("provided"), Poms.texts(pom(module), "/project/dependencies/dependency[artifactId='judo-runtime-core-component']/scope"), module);
        }
    }

    @Test
    void manifestsNameTheGuiceModules() {
        final String guice = "${project.groupId}.northwind.guice.";
        assertEquals(List.of(guice + "NorthwindDaoModules," + guice + "NorthwindOperationModules"), Poms.texts(pom("internal"), INSTRUCTIONS + "Judo-Guice-Modules"));
        assertEquals(List.of(guice + "rest.NorthwindRestModules"), Poms.texts(pom("rest"), INSTRUCTIONS + "Judo-Guice-Modules"));
        // without components there is no such class, and bnd leaves the header out
        assertEquals(List.of("${classes;NAMED;" + guice + "app.NorthwindAppModule}"), Poms.texts(pom("app"), INSTRUCTIONS + "Judo-Guice-Modules"));
        assertEquals(List.of("-Ajudo.component.module=" + guice + "app.NorthwindAppModule"), Poms.texts(pom("app"),
                "/project/build/plugins/plugin[artifactId='maven-compiler-plugin']/configuration/compilerArgs/arg"));
        assertEquals(List.of("${classes;NAMED;" + guice + "interceptors.NorthwindInterceptorsModule}"), Poms.texts(pom("interceptors"), INSTRUCTIONS + "Judo-Guice-Modules"));
    }

    @Test
    void allModulesOfTheApplicationAreAssembled() {
        final Document pom = pom("standalone");
        final List<String> artifacts = Poms.texts(pom, "/project/dependencies/dependency/artifactId");
        for (String module : List.of("model", "rest", "sdk", "internal", "app", "interceptors", "web-root")) {
            assertTrue(artifacts.contains("northwind-application-" + module), module + ": " + artifacts);
        }
        final List<String> actors = GeneratedTrees.frontendActors(APPLICATION);
        assertEquals(5, actors.size(), actors.toString());
        assertEquals(GeneratedTrees.frontendActors(GeneratedTrees.application()), actors);
        for (String actor : actors) {
            assertTrue(artifacts.contains("northwind-application-frontend-react-" + actor), actor + ": " + artifacts);
            assertEquals(List.of("*"), Poms.texts(pom, "/project/dependencies/dependency[artifactId='northwind-application-frontend-react-" + actor + "']/exclusions/exclusion/groupId"));
        }
        assertEquals(List.of("${judo-platform-version}"), Poms.texts(pom, "//artifactItem[artifactId='judo-platform-standalone']/version"));
        assertEquals(List.of("northwind-application-standalone"), Poms.texts(pom("docker"), "//artifactItem[type='tar.gz']/artifactId"));
    }

    @Test
    void projectIsForTheSameTargetWhenItIsGeneratedAgain() {
        assertTrue(GeneratedTrees.read(ROOT.resolve("generator-parameter.properties")).lines().anyMatch("targetPlatform=guice"::equals));
        assertTrue(GeneratedTrees.read(GeneratedTrees.root().resolve("generator-parameter.properties")).lines().anyMatch("targetPlatform=karaf"::equals));
        assertTrue(GeneratedTrees.read(ROOT.resolve("judo.properties")).lines().anyMatch("runtime=standalone"::equals));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void scriptStartsTheStandaloneApplication() throws Exception {
        final String script = GeneratedTrees.read(ROOT.resolve("judo.sh"));
        assertTrue(script.contains("nohup \"$KARAF_DIR/bin/judo\" >"), "start");
        assertFalse(script.contains("bin/karaf"), "start of Karaf");
        assertFalse(script.contains("karaf-offline"), "archive of Karaf");
        assertFalse(GeneratedTrees.read(GeneratedTrees.root().resolve("judo.sh")).contains("bin/judo"), "project for Karaf");

        final Process process = new ProcessBuilder("bash", "-n", ROOT.resolve("judo.sh").toString()).redirectErrorStream(true).start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
    }

    /** The Eclipse compiler refuses a class that is both a source and a result of the annotation processor. */
    @Test
    void generatedComponentsAreDeletedBeforeTheCompilation() {
        for (String module : List.of("app", "interceptors")) {
            assertEquals(List.of("${project.build.directory}/generated-sources/annotations"), Poms.texts(Poms.parse(APPLICATION.resolve(module).resolve("pom.xml")),
                    "/project/build/plugins/plugin[artifactId='maven-clean-plugin']/executions/execution[phase='generate-sources']/configuration/filesets/fileset/directory"), module);
        }
    }

    /** The commands are cut out of the script: the rest of it needs Maven and Docker. */
    @Test
    @DisabledOnOs(OS.WINDOWS)
    void onlyTheOwnProcessIsStopped(@TempDir final Path temporary) throws Exception {
        final Path directory = Files.createDirectories(temporary.resolve("my application"));
        final String script = GeneratedTrees.read(ROOT.resolve("judo.sh"));
        final String functions = script.substring(script.indexOf("karaf_running () {"), script.indexOf("# Args:\n# 1 - dbtype\n"));
        final String test = functions + """
                trap 'kill $other $another $own 2>/dev/null' EXIT
                running () { karaf_running 1 "$DIR"; echo "$1 $?"; }
                DIR='%s'
                mkfifo "$DIR/endless"
                start () { exec -a "java hu.blackbelt.judo.platform.standalone.Main $1" cat <> "$DIR/endless"; }
                running none
                sleep 600 & other=$!
                echo $other > "$DIR/judo.pid"
                running other
                stop_karaf 1 "$DIR"
                kill -0 $other && echo "other lives"
                start /another & another=$!
                echo $another > "$DIR/judo.pid"
                sleep 1
                running another
                start "$(cd "$DIR" && pwd -P)" & own=$!
                echo $own > "$DIR/judo.pid"
                sleep 1
                running own
                stop_karaf 1 "$DIR"
                running stopped
                kill -0 $own 2>/dev/null || echo "own ended"
                """.formatted(directory);
        final Process process = new ProcessBuilder("bash", "-c", test).start();
        final List<String> output;
        try (Stream<String> lines = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).lines()) {
            output = lines.toList();
        }
        process.waitFor();
        assertEquals(List.of("none 0", "other 0", "Application is not running", "other lives", "another 0", "own 1", "Stopping application", "stopped 0", "own ended"), output);
    }
}
