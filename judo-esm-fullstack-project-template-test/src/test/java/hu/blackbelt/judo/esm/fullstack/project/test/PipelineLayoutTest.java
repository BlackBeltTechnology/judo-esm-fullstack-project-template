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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Content of the default (pipeline-mode) Northwind generation and its variants (master change
 * adopt-yaml-pipeline, D3-D8; test-plan TP-3..TP-14, TP-16..TP-19). Expected generator settings are read from the
 * workflow-mode tree ({@code root-workflow}), i.e. today's {@code generate} executions.
 */
class PipelineLayoutTest {

    static final List<String> STAGES = List.of("esm2psm", "psm2asm", "psm2measure", "asm2expression", "asm2query",
            "asm2keycloak", "asm2script", "script2operation", "asm2rdbms", "rdbms2liquibase", "esm2ui");
    static final List<String> RDBMS_PROPERTIES = List.of("rdbmsCreateSimpleName", "rdbmsNameSize",
            "rdbmsShortNameSize", "rdbmsTablePrefix", "rdbmsColumnPrefix", "rdbmsForeignKeyPrefix",
            "rdbmsInverseForeignKeyPrefix", "rdbmsJunctionTablePrefix");
    /** = sqlDialects of the template-test generation (pom.xml) */
    static final List<String> SQL_DIALECTS = List.of("hsqldb");
    static final String PIPELINE_PLUGIN = "judo-pipeline-maven-plugin";
    static final String PIPELINE_COMMENT = "application/model/pipeline.yaml";
    static final Pattern PROPERTY_REF = Pattern.compile("\\$\\{([^}]+)}");

    // ---------- tree access ----------

    static Path app() {
        return GeneratedTrees.application();
    }

    static Path workflowApp() {
        return GeneratedTrees.tree("root-workflow").resolve("application");
    }

    static Path variant(String name) {
        return GeneratedTrees.tree("variants/" + name);
    }

    static Map<String, Object> pipeline(Path application) {
        return GeneratedTrees.yaml(application.resolve("model/pipeline.yaml"));
    }

    @SuppressWarnings("unchecked")
    static Map<String, Map<String, Object>> generators(Map<String, Object> pipeline) {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        List<Map<String, Object>> generators = (List<Map<String, Object>>) pipeline.get("generators");
        assertNotNull(generators, "generators");
        for (Map<String, Object> g : generators) {
            String name = String.valueOf(g.get("name"));
            assertNull(result.put(name, g), "duplicate generator name " + name);
        }
        return result;
    }

    static List<String> actors() {
        return GeneratedTrees.frontendActors(app());
    }

    /** actorPath -> actor name (frontend actor pom {@code <actor-name>}). */
    static Map<String, String> actorNames(Path application) {
        Map<String, String> result = new TreeMap<>();
        for (String actor : GeneratedTrees.frontendActors(application)) {
            Document pom = Poms.parse(application.resolve("frontend-react/" + actor + "/pom.xml"));
            result.put(actor, Poms.text(pom, "/project/properties/actor-name"));
        }
        return result;
    }

    static List<String> strings(Object list) {
        assertTrue(list instanceof List, "expected a list: " + list);
        return ((List<?>) list).stream().map(String::valueOf).collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    static Map<String, String> stringMap(Object map) {
        Map<String, String> result = new LinkedHashMap<>();
        if (map != null) {
            ((Map<String, Object>) map).forEach((k, v) -> result.put(k, String.valueOf(v)));
        }
        return result;
    }

    static List<String> csv(String value) {
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    /** The workflow-mode {@code generate} execution of a module pom. */
    static Node generateExecution(Path pom, String executionId) {
        List<Node> executions = Poms.nodes(Poms.parse(pom), "//execution[id='" + executionId + "']");
        assertEquals(1, executions.size(), executionId + " in " + pom);
        return executions.get(0);
    }

    // ---------- TP-3 / 1.3: model pom ----------

    @Test
    void modelPomRunsThePipelineInsideCreateModels() {
        Document pom = Poms.parse(app().resolve("model/pom.xml"));
        assertTrue(Poms.plugins(pom, "judo-tatami-workflow-maven-plugin").isEmpty(), "no workflow plugin");

        Node profile = Poms.profile(pom, "create-models");
        assertNotNull(profile, "create-models profile");
        assertEquals("!skipModels", Poms.text(profile, "activation/property/name"));
        List<Node> plugins = Poms.plugins(profile, PIPELINE_PLUGIN);
        assertEquals(1, plugins.size(), "pipeline plugin inside create-models");
        assertEquals(1, Poms.plugins(pom, PIPELINE_PLUGIN).size(), "pipeline plugin only there");
        Node plugin = plugins.get(0);
        assertEquals("hu.blackbelt.judo.tatami", Poms.text(plugin, "groupId"));
        assertEquals("${judo-tatami-pipeline-version}", Poms.text(plugin, "version"));
        assertEquals(List.of("execute"), Poms.texts(plugin, "executions/execution/goals/goal"));
        Node configuration = Poms.nodes(plugin, "executions/execution/configuration").get(0);
        assertEquals("${project.basedir}/pipeline.yaml", Poms.text(configuration, "config"));
        assertEquals("${maven.multiModuleProjectDirectory}/model/${model-name}.model", Poms.text(configuration, "esm"));
        assertEquals("${model-version}", Poms.text(configuration, "modelVersion"));
        assertEquals("${project.basedir}/target/generated-resources/model", Poms.text(configuration, "destination"));
    }

    @Test
    void modelBundleExcludesTheUiModel() {
        Document pom = Poms.parse(app().resolve("model/pom.xml"));
        String includeResource = Poms.text(pom, "/project/build/plugins/plugin[artifactId='maven-bundle-plugin']//Include-Resource");
        assertTrue(includeResource.contains("/model=${basedir}/target/generated-resources/model;filter:=!*-ui.*"),
                includeResource);
    }

    // ---------- TP-4: pipeline.yaml stages, validation, properties ----------

    @Test
    @SuppressWarnings("unchecked")
    void pipelineYamlStagesValidationProperties() {
        Map<String, Object> pipeline = pipeline(app());
        assertEquals("ZETA", pipeline.get("engine"));
        assertEquals(Boolean.TRUE, pipeline.get("parallel"));

        Map<String, Object> stages = (Map<String, Object>) pipeline.get("stages");
        assertEquals(STAGES, new ArrayList<>(stages.keySet()));
        stages.forEach((name, stage) -> assertEquals(Boolean.TRUE, ((Map<String, Object>) stage).get("enabled"), name));
        List<Map<String, Object>> dialects = (List<Map<String, Object>>) ((Map<String, Object>) stages.get("asm2rdbms")).get("dialects");
        assertEquals(SQL_DIALECTS, dialects.stream().map(d -> String.valueOf(d.get("name"))).collect(Collectors.toList()),
                "dialects must be maps with a name (parseDialects drops plain strings)");

        Map<String, Object> validation = (Map<String, Object>) pipeline.get("validation");
        assertEquals("${pipeline.validateModels}", validation.get("enabled"));
        assertEquals("zeta", validation.get("framework"));

        Map<String, String> properties = stringMap(pipeline.get("properties"));
        assertEquals(RDBMS_PROPERTIES, new ArrayList<>(properties.keySet()));
        properties.forEach((k, v) -> assertEquals("${" + k + "}", v, k));
    }

    // ---------- TP-5 / TP-17: per-actor UI generators ----------

    static void assertUiGenerators(Path application, boolean e2e) {
        Map<String, Map<String, Object>> generators = generators(pipeline(application));
        Map<String, String> actorNames = actorNames(application);
        assertFalse(actorNames.isEmpty(), "Northwind has actors");
        for (Map.Entry<String, String> actor : actorNames.entrySet()) {
            String path = actor.getKey();
            Map<String, Object> react = generators.get("ui-react-" + path);
            Map<String, Object> services = generators.get("ui-typescript-rest-" + path);
            assertNotNull(react, "ui-react-" + path);
            assertNotNull(services, "ui-typescript-rest-" + path);
            assertEquals(List.of(actor.getValue()), strings(react.get("applications")));
            assertEquals(List.of(actor.getValue()), strings(services.get("applications")));
            assertEquals("../frontend-react/" + path, react.get("targetDirectory"));
            assertEquals("../frontend-react/" + path + "/src/services", services.get("targetDirectory"));
            List<String> parameterFiles = List.of("../frontend-react/" + path + "/generator-parameter.properties");
            assertEquals(parameterFiles, strings(react.get("parameterFiles")));
            assertEquals(parameterFiles, strings(services.get("parameterFiles")));
            Map<String, Object> e2eGenerator = generators.get("ui-e2e-" + path);
            if (e2e) {
                assertNotNull(e2eGenerator, "ui-e2e-" + path);
                assertEquals(List.of(actor.getValue()), strings(e2eGenerator.get("applications")));
                assertEquals("../e2e/" + path, e2eGenerator.get("targetDirectory"));
                assertNull(e2eGenerator.get("parameterFiles"), "ui-e2e lists no parameter files");
            } else {
                assertNull(e2eGenerator);
            }
        }
    }

    @Test
    void oneUiGeneratorSetPerActor() {
        assertUiGenerators(app(), true);
    }

    @Test
    void uiGeneratorsMatchTodaysActorExecutions() {
        Map<String, Map<String, Object>> generators = generators(pipeline(app()));
        for (String actor : actors()) {
            Path reactPom = workflowApp().resolve("frontend-react/" + actor + "/pom.xml");
            Document pom = Poms.parse(reactPom);
            Map<String, String> actorProperties = Poms.properties(Poms.nodes(pom, "/project/properties").get(0));

            Node react = generateExecution(reactPom, "execute-ui-react-template-generation");
            Map<String, Object> reactGen = generators.get("ui-react-" + actor);
            assertEquals("ui", reactGen.get("engine"));
            assertEquals("${pipeline.generate.uiReact}", reactGen.get("enabled"));
            assertEquals(Poms.text(react, "configuration/type"), reactGen.get("type"));
            assertEquals(Poms.texts(react, "configuration/uris/uri").stream()
                    .map(u -> u.replace("${override-dir}", "../frontend-react/generator-overrides"))
                    .collect(Collectors.toList()), strings(reactGen.get("uris")));
            assertEquals(csv(Poms.text(react, "configuration/scanPackages")), strings(reactGen.get("scanPackages")));
            assertEquals(List.of("mvn:hu.blackbelt.judo.generator:judo-ui-typescript-rest-commons:${judo-ui-typescript-rest-template-version}"),
                    strings(reactGen.get("classpath")));
            Map<String, String> expectedParameters = new LinkedHashMap<>();
            for (Node parameter : Poms.nodes(react, "configuration/templateParameters/*")) {
                String value = parameter.getTextContent().trim();
                Matcher m = Pattern.compile("^\\$\\{(appScope|appVersion|muiLicensePlan)}$").matcher(value);
                if (m.matches()) {
                    value = actorProperties.get(m.group(1)); // actor-pom property; absent = not set (appScope)
                }
                if (value != null) {
                    expectedParameters.put(parameter.getNodeName(), value);
                }
            }
            expectedParameters.put("pnpmVersion", "${pnpm-version}");
            assertEquals(new TreeMap<>(expectedParameters), new TreeMap<>(stringMap(reactGen.get("templateParameters"))));

            Node services = generateExecution(reactPom, "execute-ui-services-generation");
            Map<String, Object> servicesGen = generators.get("ui-typescript-rest-" + actor);
            assertEquals("ui", servicesGen.get("engine"));
            assertEquals("${pipeline.generate.uiServices}", servicesGen.get("enabled"));
            assertEquals(Poms.text(services, "configuration/type"), servicesGen.get("type"));
            assertEquals(Poms.texts(services, "configuration/uris/uri").stream()
                    .map(u -> u.replace("${override-dir}", "../frontend-react/generator-overrides"))
                    .collect(Collectors.toList()), strings(servicesGen.get("uris")));
            assertEquals(csv(Poms.text(services, "configuration/scanPackages")), strings(servicesGen.get("scanPackages")));
            assertEquals(List.of("mvn:hu.blackbelt.judo.generator:judo-ui-typescript-rest-commons:${judo-ui-typescript-rest-template-version}"),
                    strings(servicesGen.get("classpath")));

            Path e2ePom = workflowApp().resolve("e2e/" + actor + "/pom.xml");
            Node e2e = generateExecution(e2ePom, "execute-ui-e2e-template-generation");
            Map<String, Object> e2eGen = generators.get("ui-e2e-" + actor);
            assertEquals("ui", e2eGen.get("engine"));
            assertEquals("${pipeline.generate.uiE2e}", e2eGen.get("enabled"));
            assertEquals(Poms.text(e2e, "configuration/type"), e2eGen.get("type"));
            assertEquals(Poms.texts(e2e, "configuration/uris/uri"), strings(e2eGen.get("uris")));
            assertEquals(csv(Poms.text(e2e, "configuration/scanPackages")), strings(e2eGen.get("scanPackages")));
            assertEquals(List.of("mvn:hu.blackbelt.judo.generator:judo-ui-react:${judo-ui-react-template-version}",
                            "mvn:hu.blackbelt.judo.generator:judo-ui-typescript-rest-commons:${judo-ui-typescript-rest-template-version}"),
                    strings(e2eGen.get("classpath")));
        }
    }

    @Test
    void singleActorApplicationKeepsUiTargets() {
        Map<String, Map<String, Object>> multi = generators(pipeline(app()));
        Map<String, Map<String, Object>> single = generators(pipeline(variant("singleactor")));
        assertEquals(multi.keySet(), single.keySet());
        multi.forEach((name, g) -> assertEquals(g.get("targetDirectory"), single.get(name).get("targetDirectory"), name));
    }

    // ---------- TP-6: PSM generators ----------

    static final Map<String, String[]> PSM = new LinkedHashMap<>();

    static {
        // generator -> module, execution id, targetDirectory
        PSM.put("psm-sdk", new String[] {"sdk", "execute-psm-sdk-generation", "../sdk/target/generated-sources"});
        PSM.put("psm-internal", new String[] {"internal", "execute-psm-internal-generation", "../internal/target/generated-sources"});
        PSM.put("psm-rest", new String[] {"rest", "execute-psm-rest-generation", "../rest/target/generated-sources"});
        PSM.put("psm-app", new String[] {"app", "execute-psm-app-generation", "../app/src/main/java"});
    }

    static final String SDK_CORE = "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-%s:${judo-psm-generator-sdk-core-version}";

    @Test
    void psmGeneratorsMatchTodaysModuleExecutions() {
        Map<String, Map<String, Object>> generators = generators(pipeline(app()));
        Map<String, List<String>> classpath = Map.of(
                "psm-sdk", List.of(),
                "psm-internal", List.of(String.format(SDK_CORE, "operation")),
                "psm-rest", List.of(),
                "psm-app", List.of(String.format(SDK_CORE, "operation"), String.format(SDK_CORE, "osgi")));
        PSM.forEach((name, spec) -> {
            Map<String, Object> g = generators.get(name);
            assertNotNull(g, name);
            Node execution = generateExecution(workflowApp().resolve(spec[0] + "/pom.xml"), spec[1]);
            assertEquals("psm", g.get("engine"), name);
            assertEquals("${pipeline.generate.psm}", g.get("enabled"), name);
            assertEquals(Poms.text(execution, "configuration/type"), g.get("type"), name);
            assertEquals(Poms.texts(execution, "configuration/uris/uri"), strings(g.get("uris")), name);
            Map<String, String> parameters = new LinkedHashMap<>();
            Poms.nodes(execution, "configuration/templateParameters/*")
                    .forEach(p -> parameters.put(p.getNodeName(), p.getTextContent().trim()));
            assertEquals(parameters, stringMap(g.get("templateParameters")), name);
            String contextAccessor = Poms.text(execution, "configuration/contextAccessor");
            assertEquals(contextAccessor, g.get("contextAccessor"), name);
            String scanPackages = Poms.text(execution, "configuration/scanPackages");
            if (scanPackages == null) {
                assertNull(g.get("scanPackages"), name);
            } else {
                assertEquals(csv(scanPackages), strings(g.get("scanPackages")), name);
            }
            List<String> expectedClasspath = classpath.get(name);
            if (expectedClasspath.isEmpty()) {
                assertNull(g.get("classpath"), name);
            } else {
                assertEquals(expectedClasspath, strings(g.get("classpath")), name);
            }
            assertEquals(spec[2], g.get("targetDirectory"), name);
        });
        assertTrue(Poms.text(generateExecution(workflowApp().resolve("rest/pom.xml"), "execute-psm-rest-generation"),
                "configuration/contextAccessor") != null, "psm-rest has a contextAccessor today");
    }

    @Test
    void everyGeneratorValidatesChecksumThroughTheAlias() {
        generators(pipeline(app())).forEach((name, g) ->
                assertEquals("${pipeline.validateChecksum}", g.get("validateChecksum"), name));
    }

    @Test
    void defaultGeneratorsAreExactlyTheTemplateOnes() {
        Set<String> expected = new LinkedHashSet<>(PSM.keySet());
        for (String actor : actors()) {
            expected.add("ui-react-" + actor);
            expected.add("ui-typescript-rest-" + actor);
            expected.add("ui-e2e-" + actor);
        }
        assertEquals(new TreeSet<>(expected), new TreeSet<>(generators(pipeline(app())).keySet()));
    }

    // ---------- TP-7: module flags ----------

    @Test
    void disabledRestModuleHasNoPsmRestGenerator() {
        Map<String, Map<String, Object>> generators = generators(pipeline(variant("norest")));
        assertFalse(generators.containsKey("psm-rest"));
        assertTrue(generators.containsKey("psm-sdk"));
    }

    @Test
    void disabledFrontendModuleHasNoFrontendGeneratorsOrPlaceholders() {
        Path application = variant("nofrontend");
        Map<String, Map<String, Object>> generators = generators(pipeline(application));
        assertTrue(generators.keySet().stream().noneMatch(n -> n.startsWith("ui-react-") || n.startsWith("ui-typescript-rest-")),
                generators.keySet().toString());
        assertTrue(generators.keySet().stream().anyMatch(n -> n.startsWith("ui-e2e-")), "e2e module still on");
        assertFalse(Files.exists(application.resolve("frontend-react/generator-overrides/ui-react/gitkeep")));
        assertFalse(Files.exists(application.resolve("frontend-react/generator-overrides/ui-typescript/gitkeep")));
        assertFalse(Files.exists(application.resolve("frontend-react")), "no frontend-react module");
    }

    // ---------- TP-8: module poms ----------

    static List<Path> modulePoms(Path application) {
        List<Path> poms = new ArrayList<>();
        for (String module : List.of("sdk", "internal", "rest", "app")) {
            poms.add(application.resolve(module + "/pom.xml"));
        }
        for (String actor : GeneratedTrees.frontendActors(application)) {
            poms.add(application.resolve("frontend-react/" + actor + "/pom.xml"));
            poms.add(application.resolve("e2e/" + actor + "/pom.xml"));
        }
        return poms;
    }

    @Test
    void modulePomsNoLongerGenerate() {
        for (Path pom : modulePoms(app())) {
            String content = GeneratedTrees.read(pom);
            assertFalse(content.contains("<goal>generate</goal>"), "generate goal left in " + pom);
            assertTrue(content.contains(PIPELINE_COMMENT), "comment pointing to pipeline.yaml in " + pom);
            assertTrue(content.contains("<goal>checksum</goal>"), "checksum in " + pom);
            assertTrue(content.contains("<goal>synchronizeGitignore</goal>"), "synchronizeGitignore in " + pom);
            boolean hadReset = GeneratedTrees.read(workflowApp().resolve(app().relativize(pom))).contains("<goal>resetChecksum</goal>");
            assertEquals(hadReset, content.contains("<goal>resetChecksum</goal>"), "resetChecksum kept as before in " + pom);
        }
    }

    @Test
    void actorPomsDropGeneratorOnlyPluginDependencies() {
        for (String actor : actors()) {
            for (Path pom : List.of(app().resolve("frontend-react/" + actor + "/pom.xml"), app().resolve("e2e/" + actor + "/pom.xml"))) {
                Document doc = Poms.parse(pom);
                for (Node plugin : Poms.plugins(doc, "judo-ui-generator-maven-plugin")) {
                    assertTrue(Poms.nodes(plugin, "dependencies/dependency").isEmpty(), "plugin dependencies in " + pom);
                }
            }
        }
    }

    // ---------- TP-9: UI model hand-off ----------

    @Test
    void uiModelConsumersCopyThePipelineOutput() {
        for (String module : List.of("frontend-react/model", "e2e/model")) {
            Document pom = Poms.parse(app().resolve(module + "/pom.xml"));
            assertTrue(Poms.plugins(pom, "judo-tatami-client-workflow-maven-plugin").isEmpty(), module);
            List<Node> executions = Poms.nodes(pom, "//plugin[artifactId='maven-resources-plugin']/executions/execution[id='copy-ui-model']");
            assertEquals(1, executions.size(), module + " copy-ui-model");
            Node execution = executions.get(0);
            assertEquals(List.of("copy-resources"), Poms.texts(execution, "goals/goal"));
            assertTrue(Poms.text(execution, "configuration/resources/resource/directory").endsWith("model/target/generated-resources/model"));
            assertEquals(List.of("${model-name}-ui.model", "${model-name}-ui.json"),
                    Poms.texts(execution, "configuration/resources/resource/includes/include"));
            List<Node> dependency = Poms.nodes(pom, "/project/dependencies/dependency[artifactId='northwind-application-model']");
            assertEquals(1, dependency.size(), module + " depends on the application model");
            assertEquals("provided", Poms.text(dependency.get(0), "scope"));
        }
    }

    // ---------- TP-10: model-module properties ----------

    @Test
    void modelPomDefinesEveryPropertyThePipelineReads() {
        Document modelPom = Poms.parse(app().resolve("model/pom.xml"));
        Map<String, String> properties = Poms.properties(Poms.nodes(modelPom, "/project/properties").get(0));
        assertEquals("${validateModels}", properties.get("pipeline.validateModels"));
        assertEquals("${validateChecksum}", properties.get("pipeline.validateChecksum"));
        for (String alias : List.of("psm", "uiReact", "uiServices", "uiE2e")) {
            assertEquals("true", properties.get("pipeline.generate." + alias), alias);
        }
        for (String key : List.of("node-version", "pnpm-version", "node-install-dir", "judo-ui-react-template-version",
                "judo-ui-typescript-rest-template-version", "judo-ui-e2e-template-version")) {
            assertTrue(properties.containsKey(key) && !properties.get(key).isEmpty(), key);
        }

        Set<String> defined = new HashSet<>(properties.keySet());
        defined.addAll(Poms.properties(Poms.nodes(Poms.parse(app().resolve("pom.xml")), "/project/properties").get(0)).keySet());
        defined.addAll(List.of("project.basedir", "project.build.directory", "project.version", "project.artifactId",
                "project.groupId"));
        // the loader expands ${...} in parsed values (comments are not read)
        List<String> values = new ArrayList<>();
        collectScalars(pipeline(app()), values);
        Set<String> undefined = new TreeSet<>();
        for (String value : values) {
            Matcher m = PROPERTY_REF.matcher(value);
            while (m.find()) {
                if (!defined.contains(m.group(1))) {
                    undefined.add(m.group(1));
                }
            }
        }
        assertTrue(undefined.isEmpty(), "pipeline.yaml references undefined properties: " + undefined);
    }

    static void collectScalars(Object node, List<String> values) {
        if (node instanceof Map) {
            ((Map<?, ?>) node).values().forEach(v -> collectScalars(v, values));
        } else if (node instanceof List) {
            ((List<?>) node).forEach(v -> collectScalars(v, values));
        } else if (node != null) {
            values.add(String.valueOf(node));
        }
    }

    // ---------- TP-11: skip profiles ----------

    @Test
    void skipSwitchesTurnTheAliasesOffThroughProfiles() {
        Document pom = Poms.parse(app().resolve("model/pom.xml"));
        Map<String, Set<String>> actual = new TreeMap<>();
        for (Node profile : Poms.nodes(pom, "/project/profiles/profile")) {
            Map<String, String> properties = Poms.properties(Poms.nodes(profile, "properties").stream().findFirst().orElse(null));
            Set<String> off = properties.entrySet().stream()
                    .filter(e -> e.getKey().startsWith("pipeline.generate.") && e.getValue().equals("false"))
                    .map(e -> e.getKey().substring("pipeline.generate.".length()))
                    .collect(Collectors.toCollection(TreeSet::new));
            if (!off.isEmpty()) {
                String activation = Poms.text(profile, "activation/property/name");
                assertNotNull(activation, "alias profile activated by a property");
                assertNull(actual.put(activation, off), "one profile per switch: " + activation);
            }
        }
        Map<String, Set<String>> expected = new TreeMap<>();
        expected.put("skipGeneratePsm", Set.of("psm"));
        expected.put("skipGenerateFrontendReact", Set.of("uiReact"));
        expected.put("skipGenerateServices", Set.of("uiServices"));
        expected.put("skipFrontendReact", Set.of("uiReact", "uiServices"));
        expected.put("skipReact", Set.of("uiReact", "uiServices"));
        expected.put("skipFrontendModel", Set.of("uiReact", "uiServices"));
        expected.put("skipGenerateE2E", Set.of("uiE2e"));
        expected.put("skipE2E", Set.of("uiE2e"));
        Map<String, Set<String>> normalised = new TreeMap<>();
        actual.forEach((k, v) -> normalised.put(k, new TreeSet<>(v)));
        Map<String, Set<String>> expectedNormalised = new TreeMap<>();
        expected.forEach((k, v) -> expectedNormalised.put(k, new TreeSet<>(v)));
        assertEquals(expectedNormalised, normalised);
    }

    // ---------- TP-12: clean handling ----------

    @Test
    void cleanKeepsTheModelGeneratedSources() {
        for (String module : List.of("sdk", "internal", "rest")) {
            Document pom = Poms.parse(app().resolve(module + "/pom.xml"));
            List<Node> clean = Poms.nodes(pom, "/project/build/plugins/plugin[artifactId='maven-clean-plugin']/executions/execution[id='default-clean']");
            assertEquals(1, clean.size(), module + " default-clean");
            assertTrue(Poms.texts(clean.get(0), ".//excludes/exclude").contains("generated-sources/**"), module);
        }
        Document modelPom = Poms.parse(app().resolve("model/pom.xml"));
        Node profile = Poms.profile(modelPom, "create-models");
        List<String> directories = Poms.texts(profile, ".//plugin[artifactId='maven-clean-plugin']//fileset/directory");
        for (String module : List.of("sdk", "internal", "rest")) {
            assertTrue(directories.stream().anyMatch(d -> d.endsWith("../" + module + "/target/generated-sources")),
                    module + " in " + directories);
        }
    }

    // ---------- TP-13: tracked files ----------

    @Test
    void pipelineFilesStayTrackedAndPlaceholdersExist() {
        Document rootPom = Poms.parse(GeneratedTrees.root().resolve("pom.xml"));
        String ignoredFiles = Poms.text(rootPom, "//execution[id='synchronize-application-gitignore']/configuration/ignoredFiles");
        List<String> entries = csv(ignoredFiles);
        assertTrue(entries.contains("model/pipeline.yaml"), ignoredFiles);
        assertTrue(entries.contains("**/generator-parameter.properties"), ignoredFiles);

        assertTrue(Files.isRegularFile(app().resolve("frontend-react/generator-overrides/ui-react/gitkeep")));
        assertTrue(Files.isRegularFile(app().resolve("frontend-react/generator-overrides/ui-typescript/gitkeep")));
        for (String actor : actors()) {
            assertTrue(Files.isRegularFile(app().resolve("frontend-react/" + actor + "/generator-parameter.properties")), actor);
        }
    }

    // ---------- TP-14: root pom and version ----------

    @Test
    void rootPomMapsThePipelinePluginForM2e() {
        Document rootPom = Poms.parse(GeneratedTrees.root().resolve("pom.xml"));
        List<String> filtered = Poms.texts(rootPom, "//lifecycleMappingMetadata//pluginExecutionFilter/artifactId");
        assertTrue(filtered.contains(PIPELINE_PLUGIN), filtered.toString());
        assertEquals(List.of("execute"), Poms.texts(rootPom,
                "//lifecycleMappingMetadata//pluginExecutionFilter[artifactId='" + PIPELINE_PLUGIN + "']/goals/goal"));
        assertFalse(filtered.contains("judo-tatami-workflow-maven-plugin"));
        assertFalse(filtered.contains("judo-tatami-client-workflow-maven-plugin"));
    }

    @Test
    void applicationPomCarriesThePipelineVersion() throws Exception {
        java.util.Properties versions = new java.util.Properties();
        try (var in = Files.newInputStream(GeneratedTrees.root().resolve("judo-version.properties"))) {
            versions.load(in);
        }
        String expected = versions.getProperty("judo-tatami-pipeline-version");
        assertNotNull(expected, "judo-version.properties has judo-tatami-pipeline-version");
        Document applicationPom = Poms.parse(app().resolve("pom.xml"));
        assertEquals(expected, Poms.text(applicationPom, "/project/properties/judo-tatami-pipeline-version"));
        Document modelPom = Poms.parse(app().resolve("model/pom.xml"));
        assertNull(Poms.text(modelPom, "/project/properties/judo-tatami-pipeline-version"), "model pom must not redefine it");
    }

    // ---------- TP-16 / 1.4: no model module ----------

    @Test
    void noModelModuleKeepsTheWorkflowGeneration() {
        Path application = variant("nomodel");
        assertFalse(Files.exists(application.resolve("model/pipeline.yaml")));
        for (Path pom : modulePoms(application)) {
            assertTrue(GeneratedTrees.read(pom).contains("<goal>generate</goal>"), "generate kept in " + pom);
        }
    }

    // ---------- TP-18 / TP-19: fragment overrides ----------

    @Test
    void overridingOneGeneratorFragmentChangesOnlyThatEntry() {
        Map<String, Map<String, Object>> plain = generators(pipeline(app()));
        Map<String, Map<String, Object>> overridden = generators(pipeline(variant("overrides")));
        assertEquals(plain.keySet(), overridden.keySet());
        plain.forEach((name, g) -> {
            if (!name.equals("psm-internal")) {
                assertEquals(g, overridden.get(name), name);
            }
        });
        Map<String, Object> before = new HashMap<>(plain.get("psm-internal"));
        Map<String, Object> after = new HashMap<>(overridden.get("psm-internal"));
        List<String> addedUris = new ArrayList<>(strings(after.remove("uris")));
        List<String> originalUris = strings(before.remove("uris"));
        assertEquals(before, after, "only uris differ");
        assertTrue(addedUris.containsAll(originalUris));
        addedUris.removeAll(originalUris);
        assertEquals(List.of(String.format(SDK_CORE, "spring")), addedUris);
    }

    @Test
    void modelPomFragmentAddsAProfileInPipelineModeOnly() {
        String overridden = GeneratedTrees.read(variant("overrides").resolve("model/pom.xml"));
        assertEquals(1, overridden.split("<id>tp19-extra-profile</id>", -1).length - 1);
        Poms.parse(variant("overrides").resolve("model/pom.xml")); // still well-formed
        assertFalse(GeneratedTrees.read(app().resolve("model/pom.xml")).contains("tp19-extra-profile"));
        assertFalse(GeneratedTrees.read(workflowApp().resolve("model/pom.xml")).contains("tp19-extra-profile"));
    }
}
