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

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The four Docker existence checks of the generated {@code judo.sh} against a real Docker engine (design D6, L3): a
 * resource whose name only contains the checked name must not count. Skipped without Docker or the {@code busybox}
 * image. The checks return {@code 1} when present and {@code 0} when absent (judo.sh convention).
 * See change: backport-rackinspect-generic-fixes.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class JudoShDockerChecksTest {

    static final String IMAGE = "busybox";
    static final String PRESENT = "1";
    static final String ABSENT = "0";
    static final List<String> FUNCTIONS = List.of(
            "docker_instance_running", "docker_instance_exists", "docker_volume_exists", "docker_network_exists");

    static final String P = "jt6467-" + Integer.toHexString(new Random().nextInt(0x1000000));
    static final List<String[]> CREATED = new ArrayList<>();
    static String functions;
    /** Why the tests are skipped, or {@code null} when Docker and the image are available. */
    static String unavailable;

    @BeforeAll
    static void setUp() {
        if (run("docker", "info").exitCode != 0) {
            unavailable = "no Docker engine";
            return;
        }
        if (run("docker", "image", "inspect", IMAGE).exitCode != 0 && run("docker", "pull", IMAGE).exitCode != 0) {
            unavailable = "image " + IMAGE + " not available";
            return;
        }
        String script = GeneratedTrees.read(GeneratedTrees.root().resolve("judo.sh"));
        StringBuilder sb = new StringBuilder();
        FUNCTIONS.forEach(f -> sb.append(GenericFixesTest.function(script, f)).append('\n'));
        functions = sb.toString();
        // decoys only: names that contain P
        create("network", "create", P + "-e2e");
        create("volume", "create", P + "-e2e");
        container("run", "-d", "--name", P + "-e2e", IMAGE, "sleep", "600");
    }

    @BeforeEach
    void requireDocker() {
        assumeTrue(unavailable == null, unavailable);
    }

    @AfterAll
    static void tearDown() {
        for (String[] resource : CREATED) {
            if (resource[0].equals("container")) {
                run("docker", "rm", "-f", resource[1]);
            } else {
                run("docker", resource[0], "rm", resource[1]);
            }
        }
    }

    @Test
    @Order(1)
    void longerNamedResourcesDoNotCount() {
        assertEquals(List.of(ABSENT, ABSENT, ABSENT, ABSENT), checks(P, P, P, P));
    }

    @Test
    @Order(2)
    void exactNamesCount() {
        create("network", "create", P);
        create("volume", "create", P);
        container("run", "-d", "--name", P, IMAGE, "sleep", "600");
        assertEquals(List.of(PRESENT, PRESENT, PRESENT, PRESENT), checks(P, P, P, P));
    }

    @Test
    @Order(3)
    void stoppedContainerExistsButDoesNotRun() {
        String stopped = P + "-stopped";
        container("create", "--name", stopped, IMAGE, "true");
        List<String> result = checks(stopped, stopped, P + "-none", P + "-none");
        assertEquals(List.of(ABSENT, PRESENT), result.subList(0, 2));
    }

    /** Return codes of the four checks, in {@link #FUNCTIONS} order, for the given names. */
    static List<String> checks(String running, String exists, String volume, String network) {
        String[] names = {running, exists, volume, network};
        StringBuilder sb = new StringBuilder(functions);
        for (int i = 0; i < FUNCTIONS.size(); i++) {
            sb.append(FUNCTIONS.get(i)).append(" '").append(names[i]).append("'; echo $?\n");
        }
        Result result = run("bash", "-c", sb.toString());
        assertEquals(0, result.exitCode, result.output);
        return result.output.lines().collect(java.util.stream.Collectors.toList());
    }

    static void create(String kind, String verb, String name) {
        Result result = run("docker", kind, verb, name);
        assertEquals(0, result.exitCode, result.output);
        CREATED.add(new String[] {kind, name});
    }

    static void container(String... args) {
        List<String> command = new ArrayList<>(List.of("docker"));
        command.addAll(List.of(args));
        String name = command.get(command.indexOf("--name") + 1);
        Result result = run(command.toArray(new String[0]));
        assertEquals(0, result.exitCode, result.output);
        CREATED.add(new String[] {"container", name});
    }

    record Result(int exitCode, String output) {
    }

    static Result run(String... command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(120, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return new Result(-1, "timeout: " + String.join(" ", command));
            }
            return new Result(process.exitValue(), new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new Result(-1, e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UncheckedIOException(new IOException(e));
        }
    }
}
