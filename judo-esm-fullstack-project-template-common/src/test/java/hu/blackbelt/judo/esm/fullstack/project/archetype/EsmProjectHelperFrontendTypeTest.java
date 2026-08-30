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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers frontend implementation recognition, the multiplicity rule, and validation.
 */
class EsmProjectHelperFrontendTypeTest {

    @Test
    void reactOnly() {
        assertEquals(List.of("react"), List.copyOf(EsmProjectHelper.resolveFrontendType("react")));
        assertTrue(EsmProjectHelper.isReact("react"));
        assertFalse(EsmProjectHelper.isRuntime("react"));
        assertFalse(EsmProjectHelper.isMultipleFrontend("react"));
    }

    @Test
    void runtimeOnly() {
        assertEquals(List.of("runtime"), List.copyOf(EsmProjectHelper.resolveFrontendType("runtime")));
        assertFalse(EsmProjectHelper.isReact("runtime"));
        assertTrue(EsmProjectHelper.isRuntime("runtime"));
        assertFalse(EsmProjectHelper.isMultipleFrontend("runtime"));
    }

    @Test
    void runtimeCannotBeCombinedWithAnotherImplementation() {
        for (String declaration : new String[] {"react,runtime", "runtime,react", " runtime , react "}) {
            IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> EsmProjectHelper.resolveFrontendType(declaration), declaration);
            assertTrue(thrown.getMessage().contains("cannot be combined"), thrown.getMessage());
            assertTrue(thrown.getMessage().contains("runtime"), thrown.getMessage());
        }
    }

    @Test
    void surroundingWhitespaceIsInsignificant() {
        assertEquals(List.of("runtime"), List.copyOf(EsmProjectHelper.resolveFrontendType(" runtime ")));
        assertTrue(EsmProjectHelper.isRuntime(" runtime "));
    }

    @Test
    void absentOrBlankDeclarationMeansReact() {
        assertEquals(List.of("react"), List.copyOf(EsmProjectHelper.resolveFrontendType(null)));
        assertEquals(List.of("react"), List.copyOf(EsmProjectHelper.resolveFrontendType("")));
        assertEquals(List.of("react"), List.copyOf(EsmProjectHelper.resolveFrontendType("  ")));
        assertFalse(EsmProjectHelper.isRuntime(null));
    }

    @Test
    void unknownValueIsRejectedNamingTheValueAndTheSupportedOnes() {
        IllegalArgumentException thrown =
                assertThrows(IllegalArgumentException.class, () -> EsmProjectHelper.resolveFrontendType("raect"));
        assertTrue(thrown.getMessage().contains("raect"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("react"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("runtime"), thrown.getMessage());
    }

    @Test
    void oneValidAndOneInvalidValueStillFails() {
        assertThrows(IllegalArgumentException.class, () -> EsmProjectHelper.resolveFrontendType("react,flutter"));
        assertThrows(IllegalArgumentException.class, () -> EsmProjectHelper.isReact("react,flutter"));
    }

    /**
     * D2: multiplicity counts every declared entry, exactly as it did before frontend selection existed.
     */
    @Test
    void multiplicityCountsEveryDeclaredEntry() {
        assertFalse(EsmProjectHelper.isMultipleFrontend("react"));
        assertFalse(EsmProjectHelper.isMultipleFrontend("runtime"));
        assertFalse(EsmProjectHelper.isMultipleFrontend(null));
        assertEquals("", EsmProjectHelper.frontendTypePostfix("react", "_react"));
    }
}
