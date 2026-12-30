package hu.blackbelt.judo.esm.fullstack.project.archetype;

/*-
 * #%L
 * JUDO ESM Fullstack Project Template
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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import hu.blackbelt.judo.meta.esm.accesspoint.AccesspointFactory;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorKind;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * usePipeline flag (TP-1, master D1), dialects helper (TP-2, master D3) and the pipeline override directory
 * (master D3: plain relative {@code overrideDirectory} only). See change: adopt-yaml-pipeline.
 * <p>
 * {@code systemActorFrontends} selection helpers (TP-1..TP-7, design D1/D3). See change: system-actor-no-frontend.
 */
class StoredVariableHelperTest {

    private static final String UNSET = "<unset>";

    @AfterEach
    void unbind() {
        StoredVariableHelper.bindContext(new HashMap<>());
    }

    private static void bind(String usePipeline, String generateModelModule) {
        Map<String, Object> context = new HashMap<>();
        if (!UNSET.equals(usePipeline)) {
            context.put(StoredVariableHelper.USE_PIPELINE, usePipeline);
        }
        if (!UNSET.equals(generateModelModule)) {
            context.put(StoredVariableHelper.GENERATE_MODEL_MODULE, generateModelModule);
        }
        StoredVariableHelper.bindContext(context);
    }

    // TP-1: usePipeline {unset, false, true} x generateModelModule {unset, false}
    @ParameterizedTest(name = "usePipeline={0}, generateModelModule={1} -> {2}")
    @CsvSource({
            "<unset>, <unset>, true",
            "true,    <unset>, true",
            "false,   <unset>, false",
            "<unset>, false,   false",
            "true,    false,   false",
            "false,   false,   false"
    })
    void shouldUsePipeline(String usePipeline, String generateModelModule, boolean expected) {
        bind(usePipeline, generateModelModule);
        assertEquals(expected, StoredVariableHelper.shouldUsePipeline());
    }

    // generateGuiceModules {unset, false, true} x generateInternalModule {unset, false}.
    // See change: backport-rackinspect-generic-fixes.
    @ParameterizedTest(name = "generateGuiceModules={0}, generateInternalModule={1} -> {2}")
    @CsvSource({
            "<unset>, <unset>, true",
            "true,    <unset>, true",
            "false,   <unset>, false",
            "<unset>, false,   false",
            "true,    false,   false",
            "false,   false,   false"
    })
    void shouldGenerateGuiceModules(String generateGuiceModules, String generateInternalModule, boolean expected) {
        Map<String, Object> context = new HashMap<>();
        if (!UNSET.equals(generateGuiceModules)) {
            context.put(StoredVariableHelper.GENERATE_GUICE_MODULES, generateGuiceModules);
        }
        if (!UNSET.equals(generateInternalModule)) {
            context.put(StoredVariableHelper.GENERATE_INTERNAL_MODULE, generateInternalModule);
        }
        StoredVariableHelper.bindContext(context);
        assertEquals(expected, StoredVariableHelper.shouldGenerateGuiceModules());
    }

    @ParameterizedTest(name = "targetPlatform={0}, generateKarafModule={1} -> standalone {2}, karaf {3}")
    @CsvSource({
            "<unset>, <unset>, false, true",
            "'',      <unset>, false, true",
            "karaf,   true,    false, true",
            "karaf,   false,   false, false",
            "guice,   <unset>, true,  false",
            "' guice ', true,  true,  false"
    })
    void targetPlatform(String targetPlatform, String generateKarafModule, boolean standalone, boolean karaf) {
        Map<String, Object> context = new HashMap<>();
        if (!UNSET.equals(targetPlatform)) {
            context.put(StoredVariableHelper.TARGET_PLATFORM, targetPlatform);
        }
        if (!UNSET.equals(generateKarafModule)) {
            context.put(StoredVariableHelper.GENERATE_KARAF_MODULE, generateKarafModule);
        }
        StoredVariableHelper.bindContext(context);
        assertEquals(standalone, StoredVariableHelper.isStandaloneTarget());
        assertEquals(karaf, StoredVariableHelper.shouldGenerateKarafModule());
    }

    @Test
    void invalidTargetPlatformIsRefused() {
        StoredVariableHelper.bindContext(Map.of(StoredVariableHelper.TARGET_PLATFORM, "Guice"));
        assertEquals("Invalid targetPlatform: 'Guice' (supported: karaf, guice)",
                assertThrows(IllegalArgumentException.class, StoredVariableHelper::isStandaloneTarget).getMessage());

        for (String value : List.of("false", "")) {
            StoredVariableHelper.bindContext(Map.of(StoredVariableHelper.TARGET_PLATFORM, "guice", StoredVariableHelper.GENERATE_GUICE_MODULES, value));
            assertEquals("targetPlatform=guice needs the Guice modules, but generateGuiceModules=" + value,
                    assertThrows(IllegalArgumentException.class, StoredVariableHelper::isStandaloneTarget).getMessage());
        }
    }

    @Test
    void standaloneDirectoryIsReservedOnlyWithoutKaraf() {
        StoredVariableHelper.bindContext(Map.of(StoredVariableHelper.CUSTOM_FRONTEND_DIR, "standalone/ui"));
        assertEquals("standalone/ui", StoredVariableHelper.customFrontendDirectory());

        StoredVariableHelper.bindContext(Map.of(StoredVariableHelper.CUSTOM_FRONTEND_DIR, "standalone/ui", StoredVariableHelper.TARGET_PLATFORM, "guice"));
        assertThrows(IllegalArgumentException.class, StoredVariableHelper::customFrontendDirectory);
    }

    static Stream<Arguments> dialectValues() {
        return Stream.of(
                Arguments.of("postgresql, hsqldb", List.of("postgresql", "hsqldb")),
                Arguments.of("hsqldb", List.of("hsqldb")),
                Arguments.of(null, List.of("hsqldb")),
                Arguments.of("", List.of("hsqldb")),
                Arguments.of(" , ", List.of("hsqldb")),
                Arguments.of("postgresql,,hsqldb ", List.of("postgresql", "hsqldb")));
    }

    // TP-2: split on ',', trim, drop empties, keep order, empty -> [hsqldb]
    @ParameterizedTest(name = "dialects({0}) = {1}")
    @MethodSource("dialectValues")
    void dialects(String sqlDialects, List<String> expected) {
        assertEquals(expected, StoredVariableHelper.dialects(sqlDialects));
    }

    static Stream<Arguments> overrideDirectories() {
        return Stream.of(
                Arguments.of(null, "../frontend-react/generator-overrides"),
                Arguments.of("", "../frontend-react/generator-overrides"),
                Arguments.of("  ", "../frontend-react/generator-overrides"),
                Arguments.of("my-overrides", "../frontend-react/my-overrides"),
                Arguments.of("custom/overrides/", "../frontend-react/custom/overrides"),
                Arguments.of("${project.parent.basedir}/generator-overrides", "../frontend-react/generator-overrides"),
                Arguments.of("/abs/overrides", "../frontend-react/generator-overrides"),
                Arguments.of("C:\\overrides", "../frontend-react/generator-overrides"));
    }

    // master D3: the frontend overrideDirectory parameter, seen from application/model
    @ParameterizedTest(name = "pipelineOverrideDirectory({0}) = {1}")
    @MethodSource("overrideDirectories")
    void pipelineOverrideDirectory(String overrideDirectory, String expected) {
        assertEquals(expected, StoredVariableHelper.pipelineOverrideDirectory(overrideDirectory));
    }

    // ---- systemActorFrontends (JNG-6466): helpers over EMF actors built in memory ----

    private static void bindFrontends(String systemActorFrontends) {
        Map<String, Object> context = new HashMap<>();
        if (systemActorFrontends != null) {
            context.put(StoredVariableHelper.SYSTEM_ACTOR_FRONTENDS, systemActorFrontends);
        }
        StoredVariableHelper.bindContext(context);
    }

    /** A model {@code m} in a ResourceSet, holding the given actors (name, kind) in order. */
    private static Model model(Object... nameKindPairs) {
        Model model = NamespaceFactory.eINSTANCE.createModel();
        model.setName("m");
        for (int i = 0; i < nameKindPairs.length; i += 2) {
            model.getElements().add(actor((String) nameKindPairs[i], (ActorKind) nameKindPairs[i + 1]));
        }
        Resource resource = new ResourceImpl(URI.createURI("urn:test:m.model"));
        ResourceSet resourceSet = new ResourceSetImpl();
        resourceSet.getResources().add(resource);
        resource.getContents().add(model);
        return model;
    }

    private static ActorType actor(String name, ActorKind kind) {
        ActorType actor = AccesspointFactory.eINSTANCE.createActorType();
        actor.setName(name);
        actor.setKind(kind);
        return actor;
    }

    private static ActorType actorOf(Model model, String name) {
        return model.getElements().stream()
                .filter(ActorType.class::isInstance).map(ActorType.class::cast)
                .filter(a -> name.equals(a.getName())).findFirst().orElseThrow();
    }

    static Stream<Arguments> systemActorFrontendLists() {
        return Stream.of(
                Arguments.of(null, List.of()),
                Arguments.of("", List.of()),
                Arguments.of(" , ", List.of()),
                Arguments.of(" a::S , ,b::T,a::S ", List.of("a::S", "b::T")));
    }

    // TP-1: parsing: trimmed, empties dropped, duplicates collapsed, first-seen order kept
    @ParameterizedTest(name = "systemActorFrontends({0}) = {1}")
    @MethodSource("systemActorFrontendLists")
    void systemActorFrontendsParsing(String raw, List<String> expected) {
        assertEquals(expected, StoredVariableHelper.parseSystemActorFrontends(raw));
        bindFrontends(raw);
        assertEquals(expected, StoredVariableHelper.systemActorFrontends());
    }

    // TP-2: decision table (the HUMAN-listed row is TP-6: listing a HUMAN actor is a validation error, not a selection)
    @Test
    void isFrontendActorDecisionTable() {
        Model model = model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM, "L", ActorKind.SYSTEM);
        bindFrontends("m::L");
        assertTrue(StoredVariableHelper.isFrontendActor(actorOf(model, "H")), "HUMAN unlisted");
        assertFalse(StoredVariableHelper.isFrontendActor(actorOf(model, "S")), "SYSTEM unlisted");
        assertTrue(StoredVariableHelper.isFrontendActor(actorOf(model, "L")), "SYSTEM listed");
        assertTrue(StoredVariableHelper.isFrontendActor(actorOf(model, "H")), "HUMAN listed or not stays a frontend actor");
    }

    // TP-3: filtering keeps input order; empty -> empty
    @Test
    void frontendActorTypesKeepsOrder() {
        Model model = model("H1", ActorKind.HUMAN, "S", ActorKind.SYSTEM, "H2", ActorKind.HUMAN);
        bindFrontends(null);
        List<ActorType> all = List.of(actorOf(model, "H1"), actorOf(model, "S"), actorOf(model, "H2"));
        assertEquals(List.of(actorOf(model, "H1"), actorOf(model, "H2")), StoredVariableHelper.frontendActorTypes(all));
        assertEquals(List.of(), StoredVariableHelper.frontendActorTypes(List.of()));
        bindFrontends("m::S");
        assertEquals(all, StoredVariableHelper.frontendActorTypes(all));
    }

    // TP-4: model level: false only with a SYSTEM actor and no frontend actor; independent of the passed subset
    @Test
    void hasFrontendActorsIsModelLevel() {
        bindFrontends(null);
        assertTrue(StoredVariableHelper.hasFrontendActors(model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM)));
        assertTrue(StoredVariableHelper.hasFrontendActors(model("H", ActorKind.HUMAN)));
        assertFalse(StoredVariableHelper.hasFrontendActors(model("S1", ActorKind.SYSTEM, "S2", ActorKind.SYSTEM)));
        assertTrue(StoredVariableHelper.hasFrontendActors(model()), "model without any actor keeps today's output");

        bindFrontends("m::S2");
        assertTrue(StoredVariableHelper.hasFrontendActors(model("S1", ActorKind.SYSTEM, "S2", ActorKind.SYSTEM)),
                "one SYSTEM actor listed");

        // the template's actorTypes subset ([S] only) does not matter: the helper only takes the model
        bindFrontends(null);
        Model mixed = model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM);
        assertEquals(List.of(), StoredVariableHelper.frontendActorTypes(List.of(actorOf(mixed, "S"))));
        assertTrue(StoredVariableHelper.hasFrontendActors(mixed));
    }

    private static List<ILoggingEvent> captureErrors(Runnable action) {
        ch.qos.logback.classic.Logger logger =
                (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(StoredVariableHelper.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            action.run();
        } finally {
            logger.detachAppender(appender);
        }
        return new ArrayList<>(appender.list);
    }

    // TP-5: unknown entry rejected by the validating gate only; pure helpers never throw
    @Test
    void unknownEntryIsRejected() {
        Model model = model("S1", ActorKind.SYSTEM, "S2", ActorKind.SYSTEM, "H", ActorKind.HUMAN);
        bindFrontends("m::NoSuch");

        List<IllegalArgumentException> thrown = new ArrayList<>();
        List<ILoggingEvent> errors = captureErrors(() ->
                thrown.add(assertThrows(IllegalArgumentException.class,
                        () -> StoredVariableHelper.systemActorFrontendsValid(model))));
        String message = thrown.get(0).getMessage();
        assertTrue(message.contains("m::NoSuch"), message);
        assertTrue(message.contains("m::S1") && message.contains("m::S2"), message);
        assertFalse(message.contains("m::H"), "HUMAN actors are not listed: " + message);
        assertEquals(1, errors.size());
        assertEquals(Level.ERROR, errors.get(0).getLevel());
        assertEquals(message, errors.get(0).getFormattedMessage());

        List<ActorType> all = List.of(actorOf(model, "S1"), actorOf(model, "S2"), actorOf(model, "H"));
        assertDoesNotThrow(() -> StoredVariableHelper.isFrontendActor(actorOf(model, "S1")));
        assertDoesNotThrow(() -> StoredVariableHelper.frontendActorTypes(all));
        assertDoesNotThrow(() -> StoredVariableHelper.hasFrontendActors(model));
    }

    // TP-6: a HUMAN actor in the list is rejected with the same exception
    @Test
    void humanEntryIsRejected() {
        Model model = model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM);
        bindFrontends("m::H");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> StoredVariableHelper.systemActorFrontendsValid(model));
        assertTrue(e.getMessage().contains("m::H"), e.getMessage());
        assertTrue(e.getMessage().contains("m::S"), e.getMessage());
    }

    @Test
    void validEntriesAndEmptyListPass() {
        Model model = model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM);
        bindFrontends(null);
        assertTrue(StoredVariableHelper.systemActorFrontendsValid(model));
        bindFrontends(" m::S , ");
        assertTrue(StoredVariableHelper.systemActorFrontendsValid(model));
    }

    // TP-7: validation looks at the ResourceSet, not at the (actors-filtered) collection the template passes
    @Test
    void validationIgnoresTheActorFilter() {
        Model model = model("H", ActorKind.HUMAN, "S", ActorKind.SYSTEM);
        bindFrontends("m::S");
        List<ActorType> subset = List.of(actorOf(model, "H"));
        assertTrue(StoredVariableHelper.systemActorFrontendsValid(model));
        assertEquals(subset, StoredVariableHelper.frontendActorTypes(subset));
    }

    // ---------- project-local-toolchain (JNG-6469): custom-frontend validation ----------

    private static final String CUSTOM_FRONTEND_DIR = "customFrontendDir";
    private static final String CUSTOM_FRONTEND_DIST = "customFrontendDist";

    private static void bindCustomFrontend(String... keyValues) {
        Map<String, Object> context = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            context.put(keyValues[i], keyValues[i + 1]);
        }
        StoredVariableHelper.bindContext(context);
    }

    /** Every web-root / single-actor accessor: each runs the custom-frontend validation first. */
    private static Map<String, java.util.function.Supplier<Boolean>> webrootAccessors() {
        Map<String, java.util.function.Supplier<Boolean>> accessors = new java.util.LinkedHashMap<>();
        accessors.put("shouldGenerateSingleActorApplication", StoredVariableHelper::shouldGenerateSingleActorApplication);
        accessors.put("shouldGenerateWebrootModule", StoredVariableHelper::shouldGenerateWebrootModule);
        accessors.put("shouldGenerateDefaultWebrootContent", StoredVariableHelper::shouldGenerateDefaultWebrootContent);
        return accessors;
    }

    static Stream<Arguments> customFrontendConflicts() {
        return Stream.of(
                Arguments.of("generateSingleActorApplication", "true"),
                Arguments.of("generateWebrootModule", "false"),
                Arguments.of("generateWebrootContent", "true"));
    }

    // TP-59: customFrontendDir x {generateSingleActorApplication=true, generateWebrootModule=false,
    // generateWebrootContent=true}: every accessor, three times each, throws one and the same message naming both parameters
    @ParameterizedTest(name = "customFrontendDir + {0}={1}")
    @MethodSource("customFrontendConflicts")
    void customFrontendConflictsFailDeterministically(String parameter, String value) {
        bindCustomFrontend(CUSTOM_FRONTEND_DIR, "frontend-custom", parameter, value);
        List<String> messages = new ArrayList<>();
        List<ILoggingEvent> errors = captureErrors(() ->
                webrootAccessors().forEach((name, accessor) -> {
                    for (int i = 0; i < 3; i++) {
                        messages.add(assertThrows(IllegalArgumentException.class, accessor::get, name).getMessage());
                    }
                }));
        assertEquals(9, messages.size());
        String message = messages.get(0);
        assertTrue(message.contains(CUSTOM_FRONTEND_DIR) && message.contains(parameter), message);
        messages.forEach(m -> assertEquals(message, m));
        assertEquals(9, errors.size(), "every failure is logged at ERROR");
        errors.forEach(e -> assertEquals(Level.ERROR, e.getLevel()));
        errors.forEach(e -> assertEquals(message, e.getFormattedMessage()));
    }

    // The same settings are fine while customFrontendDir is unset or empty
    @ParameterizedTest(name = "no customFrontendDir ({0}) + {1}={2}")
    @CsvSource({
            "<unset>, generateSingleActorApplication, true",
            "'',      generateSingleActorApplication, true",
            "<unset>, generateWebrootModule,          false",
            "'',      generateWebrootModule,          false"
    })
    void conflictingSettingsAreFineWithoutCustomFrontend(String dir, String parameter, String value) {
        if (UNSET.equals(dir)) {
            bindCustomFrontend(parameter, value);
        } else {
            bindCustomFrontend(CUSTOM_FRONTEND_DIR, dir, parameter, value);
        }
        webrootAccessors().values().forEach(accessor -> assertDoesNotThrow(accessor::get));
    }

    static Stream<Arguments> invalidCustomFrontendDirs() {
        return Stream.of(
                Arguments.of("../ui"),
                Arguments.of("frontend-react"),
                Arguments.of("web-root/src"),
                Arguments.of("."),
                Arguments.of("  "),
                Arguments.of("C:\\ui"),
                Arguments.of("a\\b"),
                Arguments.of("/abs"));
    }

    // TP-60: invalid customFrontendDir values fail naming the parameter, in every accessor
    @ParameterizedTest(name = "customFrontendDir=''{0}'' is rejected")
    @MethodSource("invalidCustomFrontendDirs")
    void invalidCustomFrontendDirFailsNamingTheParameter(String dir) {
        bindCustomFrontend(CUSTOM_FRONTEND_DIR, dir);
        webrootAccessors().forEach((name, accessor) -> {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, accessor::get, name);
            assertTrue(e.getMessage().contains(CUSTOM_FRONTEND_DIR), e.getMessage());
        });
    }

    // TP-60: customFrontendDist is validated with a valid directory
    @ParameterizedTest(name = "customFrontendDist=''{0}'' is rejected")
    @org.junit.jupiter.params.provider.ValueSource(strings = {"../out", "/abs", "C:\\out", "a\\b", ".", "  "})
    void invalidCustomFrontendDistFailsNamingTheParameter(String dist) {
        bindCustomFrontend(CUSTOM_FRONTEND_DIR, "frontend-custom", CUSTOM_FRONTEND_DIST, dist);
        webrootAccessors().forEach((name, accessor) -> {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, accessor::get, name);
            assertTrue(e.getMessage().contains(CUSTOM_FRONTEND_DIST), e.getMessage());
        });
    }

    // TP-60: valid values succeed
    @ParameterizedTest(name = "customFrontendDir=''{0}'' is accepted")
    @org.junit.jupiter.params.provider.ValueSource(strings = {"frontend-custom", "ui/app"})
    void validCustomFrontendDirsSucceed(String dir) {
        bindCustomFrontend(CUSTOM_FRONTEND_DIR, dir, CUSTOM_FRONTEND_DIST, "build/out");
        webrootAccessors().values().forEach(accessor -> assertDoesNotThrow(accessor::get));
    }
}
