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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which actors get frontend-side artifacts (JNG-6466, capability {@code actor-frontend-selection}; test-plan
 * TP-8..TP-14, TP-17..TP-19). The trees are generation-only variants of the {@code -test} pom: Northwind has five HUMAN
 * actors; the build-time fixture {@code northwind-system.model} turns {@code ExternalUser} ({@link #E}) into a SYSTEM
 * actor, {@code northwind-systemonly.model} all five. Every variant enables the launcher and e2e modules.
 * See change: system-actor-no-frontend.
 */
class SystemActorFrontendTest {

    /** The actor path ({@code pathName(fQName)}) and launcher name of the SYSTEM actor. */
    static final String E = "northwind__external_user";
    static final String E_NAME = "ExternalUser";
    /** The four actors that stay HUMAN: actor path -> actor name. */
    static final Map<String, String> HUMANS = new TreeMap<>(Map.of(
            "northwind__admin", "Admin",
            "northwind__auth_external_user", "AuthExternalUser",
            "northwind__auth_internal_user", "AuthInternalUser",
            "northwind__internal_user", "InternalUser"));

    /** One ui-react / ui-typescript-rest / ui-e2e generator block of ExternalUser in pipeline.yaml, with its override comment. */
    static final Pattern EXTERNAL_USER_UI_GENERATOR = Pattern.compile(
            "(?m)^  # To redefine this generator[^\\n]*\\n  - name: (?:ui-react|ui-typescript-rest|ui-e2e)-" + E
                    + "\\n(?:(?!  # To redefine|  - name:).*\\n?)*");

    // ---------- helpers ----------

    static Path variant(String name) {
        return GeneratedTrees.tree("variants/" + name);
    }

    static String launcher(String actorName) {
        return "launcher/Run And Open northwind " + actorName + " Frontend.launch";
    }

    static List<String> modules(Path pom) {
        return Poms.texts(Poms.parse(pom), "//modules/module");
    }

    /** Relative file path -> differences of the two trees, for the files {@code include} selects. */
    static List<String> differences(Path a, Path b, Predicate<String> include) {
        Map<String, Path> filesA = GeneratedTrees.files(a);
        Map<String, Path> filesB = GeneratedTrees.files(b);
        TreeSet<String> names = new TreeSet<>(filesA.keySet());
        names.addAll(filesB.keySet());
        List<String> differences = new ArrayList<>();
        for (String name : names) {
            if (!include.test(name)) {
                continue;
            }
            Path pa = filesA.get(name);
            Path pb = filesB.get(name);
            if (pa == null) {
                differences.add("only in " + b.getFileName() + ": " + name);
            } else if (pb == null) {
                differences.add("only in " + a.getFileName() + ": " + name);
            } else if (!GeneratedTrees.normalised(pa).equals(GeneratedTrees.normalised(pb))) {
                differences.add("differs: " + name);
            }
        }
        return differences;
    }

    static boolean under(String name, String... prefixes) {
        for (String prefix : prefixes) {
            if (name.equals(prefix) || name.startsWith(prefix.endsWith("/") ? prefix : prefix + "/")) {
                return true;
            }
        }
        return false;
    }

    static void assertNoDifferences(String what, List<String> differences) {
        assertTrue(differences.isEmpty(), what + ":\n  " + String.join("\n  ", differences));
    }

    static List<Path> poms(Path tree) {
        try (Stream<Path> walk = Files.walk(tree)) {
            return walk.filter(p -> p.getFileName().toString().equals("pom.xml")).sorted().collect(Collectors.toList());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The SYSTEM actor has no frontend-side file; the four HUMAN actors have all of them (TP-8, TP-13). */
    static void assertPerActorArtifacts(Path tree, boolean pipelineLayout) {
        assertFalse(Files.exists(tree.resolve("frontend-react/" + E)), "frontend-react/" + E);
        assertFalse(Files.exists(tree.resolve("e2e/" + E)), "e2e/" + E);
        assertFalse(Files.exists(tree.resolve(launcher(E_NAME))), launcher(E_NAME));
        HUMANS.forEach((path, name) -> {
            assertTrue(Files.isRegularFile(tree.resolve("frontend-react/" + path + "/pom.xml")), path);
            assertTrue(Files.isRegularFile(tree.resolve("frontend-react/" + path + "/.generator-ignore")), path);
            assertEquals(pipelineLayout, Files.isRegularFile(
                    tree.resolve("frontend-react/" + path + "/generator-parameter.properties")), path);
            assertTrue(Files.isRegularFile(tree.resolve("e2e/" + path + "/pom.xml")), path);
            assertTrue(Files.isRegularFile(tree.resolve(launcher(name))), launcher(name));
        });
    }

    /** No aggregator, README or Karaf file references the SYSTEM actor; each references the four HUMAN actors (TP-9). */
    static void assertAggregators(Path tree) {
        TreeSet<String> expectedModules = new TreeSet<>(HUMANS.keySet());
        expectedModules.add("model");
        assertEquals(expectedModules, new TreeSet<>(modules(tree.resolve("frontend-react/pom.xml"))));
        assertEquals(expectedModules, new TreeSet<>(modules(tree.resolve("e2e/pom.xml"))));

        String readme = GeneratedTrees.read(tree.resolve("frontend-react/README.adoc"));
        assertFalse(readme.contains("`northwind__externaluser`"), "README lists " + E_NAME);
        assertFalse(readme.contains("\n" + E_NAME + " actor"), "README describes " + E_NAME);
        HUMANS.forEach((path, name) -> {
            assertTrue(readme.contains("`northwind__" + path.substring("northwind__".length()).replace("_", "") + "`"), "README misses " + name);
            assertTrue(readme.contains("\n" + name + " actor"), "README misses " + name);
        });

        for (String file : List.of("karaf-features/pom.xml", "karaf-features/src/main/feature/feature.xml")) {
            String content = GeneratedTrees.read(tree.resolve(file));
            assertFalse(content.contains("frontend-react-" + E), file + " references " + E);
            HUMANS.keySet().forEach(path ->
                    assertTrue(content.contains("frontend-react-" + path), file + " misses " + path));
        }
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> generators(Path tree) {
        return (List<Map<String, Object>>) GeneratedTrees.yaml(tree.resolve("model/pipeline.yaml")).get("generators");
    }

    static List<String> generatorNames(Path tree) {
        return generators(tree).stream().map(g -> (String) g.get("name")).collect(Collectors.toList());
    }

    // ---------- TP-8 .. TP-10: default ----------

    // TP-8
    @Test
    void systemActorGetsNoFrontendE2eOrLauncher() {
        assertPerActorArtifacts(variant("systemactor"), true);
    }

    // TP-9
    @Test
    void aggregatorsSkipTheSystemActor() {
        assertAggregators(variant("systemactor"));
    }

    // TP-10
    @Test
    void noUiGeneratorsForTheSystemActor() {
        Path tree = variant("systemactor");
        List<String> names = generatorNames(tree);
        for (String prefix : List.of("ui-react-", "ui-typescript-rest-", "ui-e2e-")) {
            assertFalse(names.contains(prefix + E), prefix + E + " in " + names);
            HUMANS.keySet().forEach(path -> assertTrue(names.contains(prefix + path), prefix + path + " missing in " + names));
        }
        generators(tree).forEach(g -> {
            Object applications = g.get("applications");
            assertFalse(applications instanceof List && ((List<?>) applications).contains(E_NAME),
                    g.get("name").toString());
        });
        assertFalse(GeneratedTrees.read(tree.resolve("model/pipeline.yaml")).contains(E), "pipeline.yaml mentions " + E);
        assertFalse(Files.exists(tree.resolve("frontend-react/" + E + "/generator-parameter.properties")));
    }

    // ---------- TP-11, TP-12: opt-in and backend unchanged ----------

    // TP-11
    @Test
    void optInEqualsNorthwind() {
        assertNoDifferences("systemactor-optin differs from northwind-launcher",
                differences(variant("systemactor-optin"), variant("northwind-launcher"),
                        n -> under(n, "frontend-react", "e2e", "launcher", "karaf-features", "model/pipeline.yaml")));
        assertTrue(Files.isRegularFile(variant("systemactor-optin").resolve("frontend-react/" + E + "/pom.xml")));
        assertTrue(Files.isRegularFile(variant("systemactor-optin").resolve("e2e/" + E + "/pom.xml")));
        assertTrue(Files.isRegularFile(variant("systemactor-optin").resolve(launcher(E_NAME))));
    }

    // TP-12 (a)
    @Test
    void backendEqualWithAndWithoutOptIn() {
        assertNoDifferences("systemactor differs from systemactor-optin outside the frontend files",
                differences(variant("systemactor"), variant("systemactor-optin"),
                        n -> !under(n, "frontend-react", "e2e", "launcher", "karaf-features", "model/pipeline.yaml")));
    }

    // TP-12 (b): same model apart from ExternalUser.kind
    @Test
    void backendEqualToNorthwind() {
        Path system = variant("systemactor");
        Path northwind = variant("northwind-launcher");
        assertNoDifferences("systemactor differs from northwind-launcher outside the frontend files",
                differences(system, northwind,
                        n -> !under(n, "frontend-react", "e2e", "launcher", "karaf-features", "model/pipeline.yaml")));

        // pipeline.yaml: Northwind's text without exactly ExternalUser's three UI generator blocks (comment + entry)
        String pipeline = GeneratedTrees.normalised(northwind.resolve("model/pipeline.yaml"));
        Matcher blocks = EXTERNAL_USER_UI_GENERATOR.matcher(pipeline);
        int count = 0;
        while (blocks.find()) {
            count++;
        }
        assertEquals(3, count, "Northwind pipeline.yaml: ExternalUser ui-* generator blocks");
        assertEquals(EXTERNAL_USER_UI_GENERATOR.matcher(pipeline).replaceAll(""),
                GeneratedTrees.normalised(system.resolve("model/pipeline.yaml")));

        // Karaf: Northwind's files without ExternalUser's frontend dependency / bundle
        String pom = GeneratedTrees.normalised(northwind.resolve("karaf-features/pom.xml"));
        String withoutDependency = pom.replaceAll(
                "[ \\t]*<dependency>\\s*<groupId>[^<]*</groupId>\\s*<artifactId>[^<]*-frontend-react-" + E
                        + "</artifactId>\\s*<version>[^<]*</version>\\s*</dependency>[ \\t]*\\R?", "");
        assertFalse(pom.equals(withoutDependency), "Northwind karaf pom has no " + E + " dependency");
        assertEquals(withoutDependency, GeneratedTrees.normalised(system.resolve("karaf-features/pom.xml")));

        String featurePath = "karaf-features/src/main/feature/feature.xml";
        String feature = GeneratedTrees.normalised(northwind.resolve(featurePath));
        String withoutBundle = feature.replaceAll("[ \\t]*<bundle>[^<]*-frontend-react-" + E + "/[^<]*</bundle>[ \\t]*\\R?", "");
        assertFalse(feature.equals(withoutBundle), "Northwind feature.xml has no " + E + " bundle");
        assertEquals(withoutBundle, GeneratedTrees.normalised(system.resolve(featurePath)));
    }

    // ---------- TP-13: workflow layout ----------

    // TP-13
    @Test
    void workflowLayoutOmitsTheSystemActor() {
        Path tree = variant("systemactor-workflow");
        assertPerActorArtifacts(tree, false);
        assertAggregators(tree);
        assertFalse(Files.exists(tree.resolve("model/pipeline.yaml")), "no pipeline-only file in workflow mode");
        Path reference = variant("northwind-launcher-workflow");
        assertNoDifferences("HUMAN actor files differ from northwind-launcher-workflow",
                differences(tree, reference, n -> HUMANS.keySet().stream().anyMatch(path ->
                        under(n, "frontend-react/" + path, "e2e/" + path))
                        || HUMANS.values().stream().anyMatch(name -> n.equals(launcher(name)))));
    }

    // ---------- TP-14: no frontend actor ----------

    // TP-14
    @Test
    void systemOnlyModelHasNoFrontendModules() {
        Path tree = variant("systemonly");
        assertNoFrontendSide(tree);
        assertTrue(generatorNames(tree).stream().noneMatch(n -> n.startsWith("ui-")), generatorNames(tree).toString());
    }

    // TP-14 (workflow layout, usePipeline=false)
    @Test
    void systemOnlyModelHasNoFrontendModulesInTheWorkflowLayout() {
        Path tree = variant("systemonly-workflow");
        assertNoFrontendSide(tree);
        assertFalse(Files.exists(tree.resolve("model/pipeline.yaml")), "no pipeline-only file in workflow mode");
    }

    /** No frontend/e2e directory, module, Karaf entry or launcher; every listed {@code <module>} exists (TP-14). */
    static void assertNoFrontendSide(Path tree) {
        assertFalse(Files.exists(tree.resolve("frontend-react")), "frontend-react/");
        assertFalse(Files.exists(tree.resolve("e2e")), "e2e/");
        for (Path pom : poms(tree)) {
            for (String module : modules(pom)) {
                String where = tree.relativize(pom) + " <module>" + module + "</module>";
                assertFalse(module.equals("frontend-react") || module.equals("e2e") || module.startsWith("frontend-react/")
                        || module.startsWith("e2e/"), where);
                assertTrue(Files.isDirectory(pom.getParent().resolve(module)), where + " does not exist");
            }
        }
        for (String file : List.of("karaf-features/pom.xml", "karaf-features/src/main/feature/feature.xml")) {
            assertFalse(GeneratedTrees.read(tree.resolve(file)).contains("frontend-"), file + " has a frontend entry");
        }
        assertTrue(GeneratedTrees.files(tree).keySet().stream().noneMatch(n -> n.startsWith("launcher/Run And Open")),
                "frontend launcher generated");
    }

    // ---------- TP-17: upgrade ----------

    // TP-17
    @Test
    void regenerationRemovesTheSystemActorScaffolding() {
        Path tree = variant("upgrade");
        assertFalse(Files.exists(tree.resolve("frontend-react/" + E + "/pom.xml")));
        assertFalse(Files.exists(tree.resolve("frontend-react/" + E + "/generator-parameter.properties")));
        assertFalse(Files.exists(tree.resolve("e2e/" + E + "/pom.xml")));
        assertFalse(Files.exists(tree.resolve(launcher(E_NAME))));
        assertTrue(Files.isRegularFile(tree.resolve("frontend-react/" + E + "/.generator-ignore")),
                "the .generator-ignore protects itself and stays");
        assertAggregators(tree);
        HUMANS.forEach((path, name) -> assertTrue(Files.isRegularFile(tree.resolve("e2e/" + path + "/pom.xml"))));

        // a further run limited to a HUMAN actor leaves the SYSTEM actor's remaining files as they are
        Path filtered = variant("upgrade-filtered");
        assertTrue(Files.isRegularFile(filtered.resolve("frontend-react/" + E + "/.generator-ignore")));
        assertFalse(Files.exists(filtered.resolve("frontend-react/" + E + "/pom.xml")));
        assertFalse(Files.exists(filtered.resolve("e2e/" + E + "/pom.xml")));
        assertFalse(Files.exists(filtered.resolve(launcher(E_NAME))));
        assertNoDifferences("the SYSTEM actor's files changed in the actors-filtered run",
                differences(tree, filtered, n -> n.contains(E)));
    }

    // ---------- TP-18: actor filter ----------

    // TP-18
    @Test
    void actorFilteredRunKeepsTheAggregators() {
        Path tree = variant("systemactor-filtered");
        for (String file : List.of("frontend-react/pom.xml", "e2e/pom.xml", "frontend-react/model/pom.xml", "e2e/model/pom.xml")) {
            assertTrue(Files.isRegularFile(tree.resolve(file)), file);
        }
        assertFalse(Files.exists(tree.resolve("frontend-react/" + E)));
        assertFalse(Files.exists(tree.resolve("e2e/" + E)));
        assertFalse(Files.exists(tree.resolve(launcher(E_NAME))));
    }

    // ---------- TP-19: inert parameter ----------

    // TP-19
    @Test
    void parameterIsInertWithoutFrontendSideModules() {
        Path tree = variant("inert"); // generation succeeded although systemActorFrontends=m::NoSuch
        assertTrue(Files.isRegularFile(tree.resolve("pom.xml")));
        assertTrue(Files.isRegularFile(tree.resolve("sdk/pom.xml")));
        for (String dir : Set.of("frontend-react", "e2e", "launcher")) {
            assertFalse(Files.exists(tree.resolve(dir)), dir);
        }
    }
}
