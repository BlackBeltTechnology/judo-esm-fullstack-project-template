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

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the {@code frontendType} → context-path matrix of design decision D2, the generation conditions,
 * and single-actor root-path ownership.
 */
class FrontendContextPathMatrixTest {

    /** Mirrors the React actor bundle's {@code Web-ContextPath} expression. */
    private static String reactContextPath(String frontendType) {
        if (StoredVariableHelper.shouldGenerateSingleActorApplication()) {
            return "/";
        }
        return "/{model}" + EsmProjectHelper.frontendTypePostfix(frontendType, "_react") + "/{actor}";
    }

    /** Mirrors the runtime actor bundle's {@code Web-ContextPath} expression. */
    private static String runtimeContextPath() {
        if (StoredVariableHelper.shouldGenerateSingleActorApplication()) {
            return "/";
        }
        return "/{model}/{actor}";
    }

    /**
     * Mirrors the runtime application's {@code modelSource} expression in {@code App.tsx.hbs}.
     * The UI model is served by the actor's own bundle at the context-path root, so its location
     * must follow the served path rather than be fixed at generation time.
     */
    private static String runtimeModelSource() {
        String servedPath = runtimeContextPath();
        String basePath = servedPath.replaceAll("/$", "");
        return basePath + "/models/{model}-ui.model";
    }

    private static void bind(String frontendType, boolean singleActor) {
        Map<String, String> context = new HashMap<>();
        if (frontendType != null) {
            context.put(StoredVariableHelper.FRONTEND_TYPE, frontendType);
        }
        context.put(StoredVariableHelper.GENERATE_SINGLE_ACTOR_APPLICATION, Boolean.toString(singleActor));
        StoredVariableHelper.bindContext(context);
    }

    @Test
    void reactOnlyKeepsTodaysPath() {
        bind("react", false);
        assertEquals("/{model}/{actor}", reactContextPath("react"));
        assertTrue(StoredVariableHelper.shouldGenerateReactFrontend());
        assertFalse(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void runtimeOnlyIsServedAtTheModelAndActorPath() {
        bind("runtime", false);
        assertEquals("/{model}/{actor}", runtimeContextPath());
        assertFalse(StoredVariableHelper.shouldGenerateReactFrontend());
        assertTrue(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void combinedDeclarationFailsGeneration() {
        for (String declaration : new String[] {"react,runtime", "runtime,react"}) {
            bind(declaration, false);
            assertThrows(IllegalArgumentException.class, StoredVariableHelper::shouldGenerateReactFrontend, declaration);
            assertThrows(IllegalArgumentException.class, StoredVariableHelper::shouldGenerateRuntimeFrontend, declaration);
        }
    }

    @Test
    void frontendGenerationDisabledGeneratesNeitherImplementation() {
        Map<String, String> context = new HashMap<>();
        context.put(StoredVariableHelper.FRONTEND_TYPE, "runtime");
        context.put(StoredVariableHelper.GENERATE_FRONTEND_MODULE, "false");
        StoredVariableHelper.bindContext(context);

        assertFalse(StoredVariableHelper.shouldGenerateReactFrontend());
        assertFalse(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    /** The single declared frontend takes the root path unconditionally: there is nothing to arbitrate. */
    @Test
    void singleActorRootPathIsOwnedByTheDeclaredFrontend() {
        bind("react", true);
        assertEquals("/", reactContextPath("react"));

        bind("runtime", true);
        assertEquals("/", runtimeContextPath());
    }

    /** The application must locate its UI model under whatever path it is actually served on. */
    @Test
    void singleActorRuntimeResolvesItsModelUnderTheRootPath() {
        bind("runtime", true);
        assertEquals("/", runtimeContextPath());
        assertEquals("/models/{model}-ui.model", runtimeModelSource());
    }

    @Test
    void multiActorRuntimeResolvesItsModelUnderTheModelAndActorPath() {
        bind("runtime", false);
        assertEquals("/{model}/{actor}/models/{model}-ui.model", runtimeModelSource());
    }

    @Test
    void multiActorModeHasNoRootPathOwner() {
        bind("runtime", false);
        assertEquals("/{model}/{actor}", runtimeContextPath());
        bind("react", false);
        assertEquals("/{model}/{actor}", reactContextPath("react"));
    }
}
