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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * usePipeline flag (TP-1, master D1), dialects helper (TP-2, master D3) and the pipeline override directory
 * (master D3: plain relative {@code overrideDirectory} only). See change: adopt-yaml-pipeline.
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
}
