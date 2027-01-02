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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TP-67 (change project-local-toolchain; master capability {@code model-build-pipeline}, workflow-layout requirement):
 * a re-capture of {@code baseline-pipeline} / {@code baseline-workflow} may change only the files on the
 * {@code project-toolchain} allow-list. The diff is taken against the merge base with {@code origin/develop}
 * (empty, hence trivially green, on develop itself; skipped without that ref, e.g. in a shallow clone).
 */
class BaselineAllowListTest {

    /** Paths relative to a baseline tree (the root tree, or the application tree of {@code northwind-launcher}). */
    static final List<Pattern> ALLOWED = List.of(
            // generated root, new and changed
            Pattern.compile("(mvnw|mvnw\\.cmd|pnpmw|pnpmw\\.cmd|\\.sdkmanrc|\\.gitattributes|\\.gitignore|judo\\.sh|pom\\.xml|AGENTS\\.md)"),
            Pattern.compile("\\.mvn/wrapper/maven-wrapper\\.properties"),
            // docs and helper script (bare mvn/pnpm -> wrappers)
            Pattern.compile("(application/)?(.*/)?README\\.adoc"),
            Pattern.compile("(application/)?keycloak-theme/test-theme-with-compose\\.sh"),
            // fragment placeholders of generator-overrides
            Pattern.compile("(application/)?(.*/)?generator-overrides/.*"),
            // module poms whose node/pnpm literals come from the shared default, and the e2e generator parameters
            Pattern.compile("(application/)?(frontend-react|e2e|model|web-root)/pom\\.xml"),
            Pattern.compile("(application/)?e2e/[^/]+/pom\\.xml"),
            Pattern.compile("(application/)?model/pipeline\\.yaml"),
            // JNG-6491: osgi-filestore-version / osgi-i18n-version properties and their use; JNG-6555: Guava version
            Pattern.compile("(application/)?pom\\.xml"),
            Pattern.compile("(application/)?integration-test/pom\\.xml"),
            // JNG-6500: Lombok and Mockito versions
            Pattern.compile("(application/)?(app|interceptors)/pom\\.xml"),
            // JNG-6055: targetPlatform parameter of new projects, .standalone directory
            Pattern.compile("generator-parameter\\.properties"),
            Pattern.compile("application/\\.gitignore"),
            // JNG-6588: HTTPS compose environment removed
            Pattern.compile("(application/)?docker/compose-postgresql-https/.*|compose-full\\.properties"),
            // JNG-6595: no fixed identifier signer secret
            Pattern.compile("judo-karaf\\.env|(application/)?docker/compose-develop/docker-compose\\.yml"),
            // karaf45-jakarta-runtime: Karaf 4.5, Jakarta REST
            Pattern.compile("(application/)?(rest|karaf-features|karaf-offline)/pom\\.xml"));

    static String relativeToTree(String path) {
        String tree = path.replaceFirst("^(.*/)?src/test/resources/", "");
        String relative = tree.replaceFirst("^baseline-pipeline/(root|northwind-launcher)/", "")
                .replaceFirst("^baseline-workflow/", "");
        int slash = relative.lastIndexOf('/');
        String name = relative.substring(slash + 1);
        // baseline file names starting with ".git" are stored with a leading "_"
        return name.startsWith("_.git") ? relative.substring(0, slash + 1) + name.substring(1) : relative;
    }

    static boolean allowed(String baselinePath) {
        String relative = relativeToTree(baselinePath);
        return ALLOWED.stream().anyMatch(p -> p.matcher(relative).matches());
    }

    @Test
    void allowListIsNotVacuous() {
        for (String ok : List.of(
                "src/test/resources/baseline-pipeline/root/mvnw",
                "src/test/resources/baseline-pipeline/root/_.gitignore",
                "src/test/resources/baseline-pipeline/root/_.gitattributes",
                "src/test/resources/baseline-pipeline/root/.mvn/wrapper/maven-wrapper.properties",
                "src/test/resources/baseline-pipeline/root/application/frontend-react/README.adoc",
                "src/test/resources/baseline-pipeline/root/application/keycloak-theme/test-theme-with-compose.sh",
                "src/test/resources/baseline-pipeline/northwind-launcher/e2e/pom.xml",
                "src/test/resources/baseline-workflow/application/e2e/northwind__admin/pom.xml",
                "src/test/resources/baseline-workflow/judo.sh")) {
            assertTrue(allowed(ok), ok);
        }
        for (String notOk : List.of(
                "src/test/resources/baseline-pipeline/root/application/schema/pom.xml",
                "src/test/resources/baseline-pipeline/root/application/sdk/pom.xml",
                "src/test/resources/baseline-pipeline/root/application/web-root/src/main/resources/index.html",
                "src/test/resources/baseline-pipeline/root/application/model/northwind.model",
                "src/test/resources/baseline-pipeline/root/judo.properties",
                "src/test/resources/baseline-workflow/application/karaf-features/src/main/feature/feature.xml",
                "src/test/resources/baseline-pipeline/root/application/frontend-react/northwind__admin/generator-parameter.properties")) {
            assertFalse(allowed(notOk), notOk);
        }
    }

    static List<String> git(Path repo, String... args) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).directory(repo.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (process.waitFor() != 0) {
            throw new IOException(String.join(" ", command) + ": " + output);
        }
        return output.lines().filter(l -> !l.isBlank()).toList();
    }

    @Test
    void recapturedBaselinesChangeOnlyAllowedFiles() throws Exception {
        Path repo = GeneratedTrees.basedir().getParent();
        String base;
        try {
            base = git(repo, "merge-base", "HEAD", "origin/develop").get(0);
        } catch (IOException | IndexOutOfBoundsException e) {
            assumeTrue(false, "no merge base with origin/develop: " + e.getMessage());
            return;
        }
        String dir = repo.relativize(GeneratedTrees.basedir()).toString() + "/src/test/resources/";
        TreeSet<String> changed = new TreeSet<>(git(repo, "diff", "--name-only", "--no-renames", base, "--",
                dir + "baseline-pipeline", dir + "baseline-workflow"));
        changed.addAll(git(repo, "ls-files", "--others", "--exclude-standard", "--",
                dir + "baseline-pipeline", dir + "baseline-workflow"));
        List<String> notAllowed = changed.stream().filter(p -> !allowed(p)).toList();
        assertEquals(List.of(), notAllowed, "baseline paths outside the project-toolchain allow-list");
    }
}
