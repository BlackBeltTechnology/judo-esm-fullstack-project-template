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

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TP-34 (master D10): on the feature branch the {@code feature-versions} profile merges
 * {@code src/test/resources/feature-versions.properties} over the root {@code judo-version.properties} after
 * {@code update-judo-versions}; the keys reach generation. Skipped when the file is absent (after closeout 8.5).
 */
class FeatureVersionsTest {

    static Properties load(Path file) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        }
        return properties;
    }

    @Test
    void featureVersionsReachGeneration() throws IOException {
        Path featureVersions = GeneratedTrees.basedir().resolve("src/test/resources/feature-versions.properties");
        assumeTrue(Files.exists(featureVersions), "no feature-versions.properties: channel versions only");

        Properties feature = load(featureVersions);
        assertFalse(feature.isEmpty());
        Properties merged = load(GeneratedTrees.root().resolve("judo-version.properties"));
        Document applicationPom = Poms.parse(GeneratedTrees.application().resolve("pom.xml"));
        for (String key : feature.stringPropertyNames()) {
            String expected = feature.getProperty(key);
            assertEquals(expected, merged.getProperty(key), "judo-version.properties " + key);
            assertEquals(expected, Poms.text(applicationPom, "/project/properties/" + key), "application/pom.xml " + key);
        }
    }
}
