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

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Generated projects target Karaf 4.5 and the Jakarta packages (change karaf45-jakarta-runtime), in both layouts and without Karaf. */
class JakartaRuntimeTest {

    static final String SPRING_LEGACY =
            "mvn:hu.blackbelt.judo.platform/judo-platform-karaf-features/${judo-platform-version}/xml/features-spring-legacy";
    static final Path STANDALONE = GeneratedTrees.tree("variants/standalone/application");
    static final List<Path> ON_KARAF = List.of(GeneratedTrees.application(), GeneratedTrees.tree("root-workflow/application"));
    static final List<Path> ALL = List.of(ON_KARAF.get(0), ON_KARAF.get(1), STANDALONE);

    static Document pom(Path application, String module) {
        return Poms.parse(application.resolve(module).resolve("pom.xml"));
    }

    @Test
    void karafVersion() {
        for (Path application : ON_KARAF) {
            assertEquals("4.5.1", Poms.text(pom(application, ""), "/project/properties/karaf-version"));
        }
    }

    @Test
    void noOldPackagesOrCoordinates() {
        Pattern old = Pattern.compile("javax\\.(ws\\.rs|servlet|xml\\.bind)(?![\\w-])");
        for (Path application : ALL) {
            GeneratedTrees.files(application).forEach((name, file) -> {
                if (name.endsWith("pom.xml") || name.endsWith("feature.xml") || name.endsWith(".java")) {
                    assertFalse(old.matcher(GeneratedTrees.read(file)).find(), "javax package in " + file);
                }
            });
        }
    }

    @Test
    void restModuleUsesJakarta() {
        for (Path application : ALL) {
            Document rest = pom(application, "rest");
            assertEquals("4.0.0", Poms.text(rest, "//dependency[groupId='jakarta.ws.rs'][artifactId='jakarta.ws.rs-api']/version"));
            assertTrue(Poms.text(rest, "//Provide-Capability").contains("objectClass=jakarta.ws.rs.ext.ExceptionMapper"));
            List<String> swagger = Poms.texts(rest, "//*[groupId='io.swagger.core.v3']/artifactId");
            assertTrue(swagger.contains("swagger-jaxrs2-jakarta"), swagger.toString());
            swagger.forEach(artifact -> assertTrue(artifact.endsWith("-jakarta"), artifact));
        }
    }

    /** Karaf 4.5 has no spring-legacy features, the platform publishes them. */
    @Test
    void springFeaturesComeFromThePlatform() {
        for (Path application : ON_KARAF) {
            Document offline = pom(application, "karaf-offline");
            assertEquals(List.of(), Poms.nodes(offline, "//dependency[artifactId='spring-legacy']"));
            assertEquals(List.of(SPRING_LEGACY), Poms.texts(offline, "//bootRepositories/repository"));
            assertTrue(Poms.texts(pom(application, "karaf-features"), "//descriptors/descriptor").contains(SPRING_LEGACY));
        }
    }

    /** jre.properties of Karaf 4.5 lists javax.xml.bind, but the system bundle does not contain it. */
    @Test
    void offlineDistributionDoesNotOfferOldJaxb() {
        String replacer = "//plugin[artifactId='replacer']//configuration";
        for (Path application : ON_KARAF) {
            Document offline = pom(application, "karaf-offline");
            assertEquals("${project.build.directory}/assembly/etc/jre.properties", Poms.text(offline, replacer + "//include"));
            String token = Poms.text(offline, replacer + "//token");
            assertEquals("jre-21 = \\\n java.lang, \\\n javax.xml.crypto\n",
                    ("jre-21 = \\\n java.lang, \\\n javax.xml.bind, \\\n javax.xml.bind.annotation;version=\"2.3\", \\\n"
                            + " javax.xml.crypto\n").replaceAll(token, ""));
        }
    }

    /** No generated module uses docx4j, so the old JAXB implementation is left to the applications that do. */
    @Test
    void standaloneApplicationHasNoOldJaxb() {
        Document standalone = pom(STANDALONE, "standalone");
        assertEquals(List.of(), Poms.nodes(standalone, "//dependency[artifactId='jaxb-impl']"));
        assertEquals("", Poms.text(standalone, "/project/properties/standalone.accepted-conflicts"));
        assertTrue(GeneratedTrees.read(STANDALONE.resolve("README.adoc")).contains("com.sun.xml.bind:jaxb-impl:2.3.9"));
    }
}
