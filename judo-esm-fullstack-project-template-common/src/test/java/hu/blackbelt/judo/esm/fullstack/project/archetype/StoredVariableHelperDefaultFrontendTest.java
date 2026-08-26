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
 * Covers the derivation and validation of the project's official frontend.
 */
class StoredVariableHelperDefaultFrontendTest {

    private static void bind(String frontendType, String defaultFrontend) {
        Map<String, String> context = new HashMap<>();
        if (frontendType != null) {
            context.put(StoredVariableHelper.FRONTEND_TYPE, frontendType);
        }
        if (defaultFrontend != null) {
            context.put(StoredVariableHelper.DEFAULT_FRONTEND, defaultFrontend);
        }
        StoredVariableHelper.bindContext(context);
    }

    @Test
    void explicitValue() {
        bind("react,runtime", "runtime");
        assertEquals("runtime", StoredVariableHelper.getDefaultFrontend());
        assertTrue(StoredVariableHelper.isDefaultFrontend("runtime"));
        assertFalse(StoredVariableHelper.isDefaultFrontend("react"));
    }

    @Test
    void derivedFromFirstDeclaredEntry() {
        bind("runtime,react", null);
        assertEquals("runtime", StoredVariableHelper.getDefaultFrontend());

        bind("react,runtime", null);
        assertEquals("react", StoredVariableHelper.getDefaultFrontend());
    }

    @Test
    void derivedForSingleFrontendAndForAbsentDeclaration() {
        bind("react", null);
        assertEquals("react", StoredVariableHelper.getDefaultFrontend());

        bind(null, null);
        assertEquals("react", StoredVariableHelper.getDefaultFrontend());

        bind("react", "  ");
        assertEquals("react", StoredVariableHelper.getDefaultFrontend());
    }

    @Test
    void valueNotPresentInDeclarationIsRejected() {
        bind("react", "runtime");
        IllegalArgumentException thrown =
                assertThrows(IllegalArgumentException.class, StoredVariableHelper::getDefaultFrontend);
        assertTrue(thrown.getMessage().contains("defaultFrontend"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("frontendType"), thrown.getMessage());
    }

    @Test
    void unknownValueIsRejectedListingSupportedValues() {
        bind("react", "vue");
        IllegalArgumentException thrown =
                assertThrows(IllegalArgumentException.class, StoredVariableHelper::getDefaultFrontend);
        assertTrue(thrown.getMessage().contains("vue"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("runtime"), thrown.getMessage());
    }

    @Test
    void singleFrontendProjectIsNotReportedAsMultiple() {
        bind("react", null);
        assertFalse(StoredVariableHelper.hasMultipleFrontends());

        bind("runtime", null);
        assertFalse(StoredVariableHelper.hasMultipleFrontends());

        bind(null, null);
        assertFalse(StoredVariableHelper.hasMultipleFrontends());
    }

    @Test
    void declaringBothFrontendsIsReportedAsMultiple() {
        bind("react,runtime", null);
        assertTrue(StoredVariableHelper.hasMultipleFrontends());

        bind(" runtime , react ", null);
        assertTrue(StoredVariableHelper.hasMultipleFrontends());
    }
}
