package hu.blackbelt.judo.esm.fullstack.project.archetype;

/*-
 * #%L
 * JUDO ESM Fullstack Project Template
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Behavioural contract for the dash/casing-normalization helpers added in
 * jng-6395-helper-based-dash-support.
 *
 * Three public static helpers must exist on {@link EsmProjectHelper}:
 *
 *   - kebabName(String)  -> lowercase, dash-joined tokens          (Maven artifactIds)
 *   - snakeName(String)  -> lowercase, underscore-joined tokens    (Java packages, OSGi names)
 *   - pascalName(String) -> capitalized tokens, no separators      (Java class names)
 *
 * The single most important invariant is that all four "legal" input casings of
 * the same concept (kebab, snake, camel, Pascal) produce byte-identical output
 * tuples. The casing-equivalence parametrized test below pins this.
 */
class EsmProjectHelperTest {

    // ------------------------------------------------------------------
    // Canonical casing-equivalence set (the proposal's success criterion)
    // ------------------------------------------------------------------

    /**
     * Inputs that should all map to the same (kebab, snake, pascal) tuple.
     * Each row is: input | expectedKebab | expectedSnake | expectedPascal
     */
    static Stream<org.junit.jupiter.params.provider.Arguments> casingEquivalence() {
        return Stream.of(
                // Single-token, no separator -> all forms collapse to the lowercased single token
                org.junit.jupiter.params.provider.Arguments.of("Test",            "test",            "test",            "Test"),
                org.junit.jupiter.params.provider.Arguments.of("test",            "test",            "test",            "Test"),
                org.junit.jupiter.params.provider.Arguments.of("TEST",            "test",            "test",            "Test"),

                // Two-token "TestFoo" concept across all casings
                org.junit.jupiter.params.provider.Arguments.of("TestFoo",         "test-foo",        "test_foo",        "TestFoo"),
                org.junit.jupiter.params.provider.Arguments.of("testFoo",         "test-foo",        "test_foo",        "TestFoo"),
                org.junit.jupiter.params.provider.Arguments.of("test-foo",        "test-foo",        "test_foo",        "TestFoo"),
                org.junit.jupiter.params.provider.Arguments.of("test_foo",        "test-foo",        "test_foo",        "TestFoo"),
                org.junit.jupiter.params.provider.Arguments.of("Test-Foo",        "test-foo",        "test_foo",        "TestFoo"),
                org.junit.jupiter.params.provider.Arguments.of("TEST_FOO",        "test-foo",        "test_foo",        "TestFoo"),

                // Multi-token / user-quoted inputs
                org.junit.jupiter.params.provider.Arguments.of("test-name-with-dash",      "test-name-with-dash",      "test_name_with_dash",      "TestNameWithDash"),
                org.junit.jupiter.params.provider.Arguments.of("test_name_with_underscore","test-name-with-underscore","test_name_with_underscore","TestNameWithUnderscore"),
                org.junit.jupiter.params.provider.Arguments.of("My-Multi-Dash-Model",      "my-multi-dash-model",      "my_multi_dash_model",      "MyMultiDashModel"),

                // Acronym handling: HTTPServer -> http|server (acronym is one token until next lower-case starts a new word)
                org.junit.jupiter.params.provider.Arguments.of("HTTPServer",      "http-server",     "http_server",     "HttpServer"),

                // Digit/letter boundary: v2Model -> v2 | Model
                org.junit.jupiter.params.provider.Arguments.of("v2Model",         "v2-model",        "v2_model",        "V2Model")
        );
    }

    @ParameterizedTest(name = "[{index}] input={0}")
    @MethodSource("casingEquivalence")
    @DisplayName("kebabName/snakeName/pascalName parity over canonical input set")
    void casingEquivalence(String input, String expectedKebab, String expectedSnake, String expectedPascal) {
        assertEquals(expectedKebab, EsmProjectHelper.kebabName(input), "kebabName(\"" + input + "\")");
        assertEquals(expectedSnake, EsmProjectHelper.snakeName(input), "snakeName(\"" + input + "\")");
        assertEquals(expectedPascal, EsmProjectHelper.pascalName(input), "pascalName(\"" + input + "\")");
    }

    // ------------------------------------------------------------------
    // Edge cases: leading/trailing/consecutive separators
    // ------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({
            "'--A--B--', 'a-b', 'a_b', 'AB'",
            "'__a__b__', 'a-b', 'a_b', 'AB'",
            "'  a  b  ', 'a-b', 'a_b', 'AB'",
            "'a/b.c:d#e', 'a-b-c-d-e', 'a_b_c_d_e', 'ABCDE'"
    })
    @DisplayName("Empty/exotic separator tokens are discarded; helpers stay total")
    void edgeSeparators(String input, String expectedKebab, String expectedSnake, String expectedPascal) {
        assertEquals(expectedKebab,  EsmProjectHelper.kebabName(input));
        assertEquals(expectedSnake,  EsmProjectHelper.snakeName(input));
        assertEquals(expectedPascal, EsmProjectHelper.pascalName(input));
    }

    // ------------------------------------------------------------------
    // Idempotency: f(f(x)) == f(x)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Each helper is idempotent over its own output")
    void idempotency() {
        for (String input : List.of("Test-Foo", "TestFoo", "HTTPServer", "v2Model", "My-Multi-Dash-Model")) {
            String kebab = EsmProjectHelper.kebabName(input);
            String snake = EsmProjectHelper.snakeName(input);
            String pascal = EsmProjectHelper.pascalName(input);
            assertEquals(kebab, EsmProjectHelper.kebabName(kebab), "kebabName not idempotent for input=" + input);
            assertEquals(snake, EsmProjectHelper.snakeName(snake), "snakeName not idempotent for input=" + input);
            assertEquals(pascal, EsmProjectHelper.pascalName(pascal), "pascalName not idempotent for input=" + input);
        }
    }

    // ------------------------------------------------------------------
    // plainName legacy alias: must equal snakeName for canonical inputs
    // ------------------------------------------------------------------

    @ParameterizedTest(name = "[{index}] input={0}")
    @MethodSource("casingEquivalence")
    @DisplayName("plainName remains a snakeName alias for the canonical input set")
    void plainNameIsSnakeAlias(String input, String expectedKebab, String expectedSnake, String expectedPascal) {
        assertEquals(expectedSnake, EsmProjectHelper.plainName(input),
                "plainName(\"" + input + "\") must equal snakeName for backward compat");
    }
}
