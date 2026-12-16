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

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TP-68 (change project-local-toolchain, master D1/D4/D14): the toolchain outputs follow one contract in both
 * layouts: the pipeline layout ({@code root}) and the workflow layout ({@code root-workflow}, usePipeline=false)
 * hold byte-identical wrapper, pnpm wrapper, {@code .sdkmanrc} and {@code .gitattributes}.
 */
class ToolchainByteIdentityTest {

    @Test
    void toolchainFilesAreIdenticalInBothLayouts() {
        for (String file : WrapperFilesTest.TOOLCHAIN_FILES) {
            byte[] pipeline = GeneratedTrees.bytes(GeneratedTrees.tree("root").resolve(file));
            byte[] workflow = GeneratedTrees.bytes(GeneratedTrees.tree("root-workflow").resolve(file));
            assertTrue(pipeline.length > 0, file);
            assertEquals(pipeline.length, workflow.length, file + " length");
            assertTrue(Arrays.equals(pipeline, workflow), file + " differs between the pipeline and the workflow layout");
        }
    }
}
