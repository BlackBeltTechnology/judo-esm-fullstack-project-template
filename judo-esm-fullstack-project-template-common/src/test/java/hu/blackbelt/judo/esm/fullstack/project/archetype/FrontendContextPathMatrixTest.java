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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the {@code frontendType} → context-path matrix of design decision D2, the generation conditions,
 * and single-actor root-path ownership.
 */
class FrontendContextPathMatrixTest {

    /** Mirrors the React actor bundle's {@code Web-ContextPath} expression. */
    private static String reactContextPath(String frontendType) {
        if (StoredVariableHelper.shouldReactFrontendOwnRootPath()) {
            return "/";
        }
        return "/{model}" + EsmProjectHelper.frontendTypePostfix(frontendType, "_react") + "/{actor}";
    }

    /** Mirrors the runtime actor bundle's {@code Web-ContextPath} expression. */
    private static String runtimeContextPath() {
        if (StoredVariableHelper.shouldRuntimeFrontendOwnRootPath()) {
            return "/";
        }
        return "/{model}_runtime/{actor}";
    }

    private static void bind(String frontendType, String defaultFrontend, boolean singleActor) {
        Map<String, String> context = new HashMap<>();
        if (frontendType != null) {
            context.put(StoredVariableHelper.FRONTEND_TYPE, frontendType);
        }
        if (defaultFrontend != null) {
            context.put(StoredVariableHelper.DEFAULT_FRONTEND, defaultFrontend);
        }
        context.put(StoredVariableHelper.GENERATE_SINGLE_ACTOR_APPLICATION, Boolean.toString(singleActor));
        StoredVariableHelper.bindContext(context);
    }

    @Test
    void reactOnlyKeepsTodaysPath() {
        bind("react", null, false);
        assertEquals("/{model}/{actor}", reactContextPath("react"));
        assertTrue(StoredVariableHelper.shouldGenerateReactFrontend());
        assertFalse(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void addingRuntimeLeavesTheReactPathUntouched() {
        bind("react,runtime", null, false);
        assertEquals("/{model}/{actor}", reactContextPath("react,runtime"));
        assertEquals("/{model}_runtime/{actor}", runtimeContextPath());
        assertTrue(StoredVariableHelper.shouldGenerateReactFrontend());
        assertTrue(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void runtimeOnlyKeepsTheFixedRuntimeNamespace() {
        bind("runtime", null, false);
        assertEquals("/{model}_runtime/{actor}", runtimeContextPath());
        assertFalse(StoredVariableHelper.shouldGenerateReactFrontend());
        assertTrue(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void frontendGenerationDisabledGeneratesNeitherImplementation() {
        Map<String, String> context = new HashMap<>();
        context.put(StoredVariableHelper.FRONTEND_TYPE, "react,runtime");
        context.put(StoredVariableHelper.GENERATE_FRONTEND_MODULE, "false");
        StoredVariableHelper.bindContext(context);

        assertFalse(StoredVariableHelper.shouldGenerateReactFrontend());
        assertFalse(StoredVariableHelper.shouldGenerateRuntimeFrontend());
    }

    @Test
    void singleActorRootPathIsOwnedByTheOfficialFrontendOnly() {
        bind("react,runtime", "runtime", true);
        assertEquals("/", runtimeContextPath());
        assertEquals("/{model}/{actor}", reactContextPath("react,runtime"));

        bind("react,runtime", "react", true);
        assertEquals("/", reactContextPath("react,runtime"));
        assertEquals("/{model}_runtime/{actor}", runtimeContextPath());
    }

    @Test
    void singleActorHasExactlyOneRootPathOwner() {
        for (String defaultFrontend : new String[] {null, "react", "runtime"}) {
            bind("react,runtime", defaultFrontend, true);
            long owners = (StoredVariableHelper.shouldReactFrontendOwnRootPath() ? 1 : 0)
                    + (StoredVariableHelper.shouldRuntimeFrontendOwnRootPath() ? 1 : 0);
            assertEquals(1, owners, "defaultFrontend=" + defaultFrontend);
        }
    }

    @Test
    void multiActorModeHasNoRootPathOwner() {
        bind("react,runtime", "runtime", false);
        assertFalse(StoredVariableHelper.shouldReactFrontendOwnRootPath());
        assertFalse(StoredVariableHelper.shouldRuntimeFrontendOwnRootPath());
    }
}
