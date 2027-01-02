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
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shared toolchain defaults and custom-frontend accessors of {@link StoredVariableHelper}
 * (change project-local-toolchain, master D1/D4/D6/D7). The validation cases (TP-59/TP-60) live in
 * {@link StoredVariableHelperTest}.
 */
class ToolchainHelperTest {

    @AfterEach
    void unbind() {
        StoredVariableHelper.bindContext(new HashMap<>());
    }

    private static void bind(String... keyValues) {
        Map<String, Object> context = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            context.put(keyValues[i], keyValues[i + 1]);
        }
        StoredVariableHelper.bindContext(context);
    }

    // customFrontendDir set: the default web-root content is off, the web-root module stays on
    @Test
    void customFrontendSwitchesDefaultWebrootContentOff() {
        bind("customFrontendDir", "frontend-custom");
        assertTrue(StoredVariableHelper.shouldGenerateWebrootModule());
        assertFalse(StoredVariableHelper.shouldGenerateDefaultWebrootContent());
        assertFalse(StoredVariableHelper.shouldGenerateSingleActorApplication());
        assertTrue(StoredVariableHelper.shouldUseCustomFrontend());
        assertEquals("frontend-custom", StoredVariableHelper.customFrontendDirectory());
        assertEquals("dist", StoredVariableHelper.customFrontendDistDirectory());

        bind("customFrontendDir", "ui/app/", "customFrontendDist", "build");
        assertEquals("ui/app", StoredVariableHelper.customFrontendDirectory());
        assertEquals("build", StoredVariableHelper.customFrontendDistDirectory());

        // off: web-root as before; customFrontendDist is ignored
        bind();
        assertFalse(StoredVariableHelper.shouldUseCustomFrontend());
        assertTrue(StoredVariableHelper.shouldGenerateDefaultWebrootContent());
        bind("customFrontendDir", "", "customFrontendDist", "../out");
        assertFalse(StoredVariableHelper.shouldUseCustomFrontend());
        assertTrue(StoredVariableHelper.shouldGenerateDefaultWebrootContent());
    }

    // D1/D4/D6: one default per parameter, a parameter wins
    @Test
    void toolchainDefaultsAndParameters() {
        bind();
        assertEquals("3.9.10", StoredVariableHelper.toolchainMavenVersion());
        assertEquals("https://repo.maven.apache.org/maven2", StoredVariableHelper.toolchainMavenRepoUrl());
        assertEquals("24.13.1", StoredVariableHelper.toolchainNodeVersion());
        assertEquals("10.15.0", StoredVariableHelper.toolchainPnpmVersion());
        assertEquals("1.12.1", StoredVariableHelper.toolchainFrontendPluginVersion());
        assertEquals("21.0.7-zulu", StoredVariableHelper.toolchainSdkmanJava());
        assertEquals("1.0.2", StoredVariableHelper.toolchainSdkmanMvnd());

        bind("mavenVersion", "3.9.11", "mavenRepoUrl", "https://nexus.example/maven2/",
                "nodeVersion", "22.14.0", "pnpmVersion", "9.15.9",
                "sdkmanJava", "21.0.8-tem", "sdkmanMvnd", "1.0.3");
        assertEquals("3.9.11", StoredVariableHelper.toolchainMavenVersion());
        assertEquals("https://nexus.example/maven2", StoredVariableHelper.toolchainMavenRepoUrl(),
                "trailing slash dropped");
        assertEquals("22.14.0", StoredVariableHelper.toolchainNodeVersion());
        assertEquals("9.15.9", StoredVariableHelper.toolchainPnpmVersion());
        assertEquals("21.0.8-tem", StoredVariableHelper.toolchainSdkmanJava());
        assertEquals("1.0.3", StoredVariableHelper.toolchainSdkmanMvnd());

        bind("nodeVersion", "  ", "mavenRepoUrl", "");
        assertEquals("24.13.1", StoredVariableHelper.toolchainNodeVersion(), "blank = unset");
        assertEquals("https://repo.maven.apache.org/maven2", StoredVariableHelper.toolchainMavenRepoUrl());
    }

    // JNG-6592: the Docker images follow the major version of sdkmanJava, 21 or 25
    @Test
    void javaMajorVersionFollowsSdkmanJava() {
        bind();
        assertEquals("21", StoredVariableHelper.toolchainJavaMajorVersion());
        for (String version : List.of("25.0.1-zulu", "25.0.1-tem", "25-open", " 25.0.1-zulu ")) {
            bind("sdkmanJava", version);
            assertEquals("25", StoredVariableHelper.toolchainJavaMajorVersion(), version);
            assertEquals(version.trim(), StoredVariableHelper.toolchainSdkmanJava());
        }
    }

    @Test
    void unsupportedJavaIsRejected() {
        for (String version : List.of("17.0.12-zulu", "24.0.2-tem", "26-open", "210.0.1-zulu", "zulu-21")) {
            bind("sdkmanJava", version);
            String message = "Invalid sdkmanJava: '" + version + "' (supported Java versions: 21, 25)";
            assertEquals(message, assertThrows(IllegalArgumentException.class, StoredVariableHelper::toolchainSdkmanJava).getMessage());
            assertEquals(message, assertThrows(IllegalArgumentException.class, StoredVariableHelper::toolchainJavaMajorVersion).getMessage());
        }
    }
}
