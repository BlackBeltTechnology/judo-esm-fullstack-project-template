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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Generated toolchain files of the project root (change project-local-toolchain, master D1/D2/D4/D14; test-plan
 * TP-1, TP-2, TP-6, TP-11, TP-13, TP-14, TP-29): the Maven wrapper, committed toolchain files, line endings, the
 * {@code .gitattributes} fragment hook, the template repository's own line-ending rules and {@code .sdkmanrc}.
 */
class WrapperFilesTest {

    static final String CENTRAL = "https://repo.maven.apache.org/maven2";
    static final List<String> TOOLCHAIN_FILES = List.of("mvnw", "mvnw.cmd", ".mvn/wrapper/maven-wrapper.properties",
            "pnpmw", "pnpmw.cmd", ".sdkmanrc", ".gitattributes");

    static String distributionUrl(String repo, String version) {
        return repo + "/org/apache/maven/apache-maven/" + version + "/apache-maven-" + version + "-bin.zip";
    }

    static Path variant(String name) {
        return GeneratedTrees.tree("variants/" + name);
    }

    static String property(Path file, String key) {
        return GeneratedTrees.read(file).lines()
                .filter(l -> l.startsWith(key + "="))
                .map(l -> l.substring(key.length() + 1).trim())
                .findFirst().orElse(null);
    }

    static String md5(Path file) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("MD5").digest(GeneratedTrees.bytes(file))) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    // TP-1: wrapper files and the default URL
    @Test
    void wrapperFilesAndDefaultUrl() throws IOException {
        Path root = GeneratedTrees.root();
        Path mvnw = root.resolve("mvnw");
        assertTrue(Files.isRegularFile(mvnw), "mvnw");
        assertTrue(Files.getPosixFilePermissions(mvnw).contains(PosixFilePermission.OWNER_EXECUTE), "mvnw is executable");
        assertTrue(Files.isRegularFile(root.resolve("mvnw.cmd")), "mvnw.cmd");
        Path properties = root.resolve(".mvn/wrapper/maven-wrapper.properties");
        assertTrue(Files.isRegularFile(properties), "maven-wrapper.properties");
        assertEquals(distributionUrl(CENTRAL, "3.9.10"), property(properties, "distributionUrl"));
        assertEquals("only-script", property(properties, "distributionType"));
        assertFalse(Files.exists(root.resolve(".mvn/wrapper/maven-wrapper.jar")), "no wrapper jar");
        assertEquals(null, property(properties, "wrapperUrl"), "script-only: no wrapperUrl");

        Map<String, String> tracked = GeneratedTrees.trackedFiles(root);
        for (String file : List.of("mvnw", "mvnw.cmd", ".mvn/wrapper/maven-wrapper.properties")) {
            assertTrue(tracked.containsKey(file), file + " is tracked in .generated-files: " + tracked.keySet());
        }
    }

    // TP-2: mavenVersion / mavenRepoUrl parameters
    @Test
    void mavenVersionAndMirrorParameters() {
        Path properties = variant("toolchain").resolve(".mvn/wrapper/maven-wrapper.properties");
        assertEquals("https://nexus.example/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.zip",
                property(properties, "distributionUrl"));
    }

    static String ignoredFiles(Path root) {
        return Poms.text(Poms.parse(root.resolve("pom.xml")),
                "//execution[id='synchronize-root-gitignore']/configuration/ignoredFiles");
    }

    // TP-6: the seven toolchain files are committed, .nodejs stays ignored
    @Test
    void toolchainFilesAreCommitted() {
        Path root = GeneratedTrees.root();
        Set<String> ignored = Stream.of(ignoredFiles(root).split(",")).map(String::trim).collect(Collectors.toSet());
        for (String file : TOOLCHAIN_FILES) {
            assertTrue(ignored.contains(file), file + " in ignoredFiles " + ignored);
        }
        assertTrue(ignored.containsAll(Set.of("pom.xml", "**/pom.xml", "judo.sh", ".mvn/jvm.config")),
                "existing entries stay: " + ignored);

        // the generator block (written by synchronizeGitignore) lists none of the files; .nodejs is ignored
        String content = GeneratedTrees.read(root.resolve(".gitignore"));
        List<String> gitignore = content.lines().map(String::trim).collect(Collectors.toList());
        assertTrue(gitignore.contains(".nodejs"), ".nodejs ignored");
        List<String> block = GeneratedTrees.generatorBlock(content);
        for (String file : TOOLCHAIN_FILES) {
            assertFalse(gitignore.contains(file) || gitignore.contains("/" + file), file + " in .gitignore");
            assertFalse(block.contains(file), file + " in the generator block " + block);
        }
    }

    static List<String> lines(byte[] bytes) {
        return List.of(new String(bytes, StandardCharsets.ISO_8859_1).split("\n", -1));
    }

    // TP-11: line endings and the four attribute rules
    @Test
    void generatedLineEndings() {
        Path root = GeneratedTrees.root();
        for (String cmd : List.of("mvnw.cmd", "pnpmw.cmd")) {
            byte[] bytes = GeneratedTrees.bytes(root.resolve(cmd));
            List<String> lines = lines(bytes);
            assertTrue(lines.size() > 5, cmd);
            for (int i = 0; i < lines.size() - 1; i++) {
                assertTrue(lines.get(i).endsWith("\r"), cmd + " line " + (i + 1) + " is not CRLF: " + lines.get(i));
            }
            assertEquals("", lines.get(lines.size() - 1), cmd + " ends with a line break");
        }
        for (String script : List.of("mvnw", "pnpmw", "judo.sh")) {
            assertFalse(GeneratedTrees.raw(root.resolve(script)).contains("\r"), script + " contains \\r");
        }
        List<String> rules = GeneratedTrees.read(root.resolve(".gitattributes")).lines().map(String::trim)
                .collect(Collectors.toList());
        for (String rule : List.of("*.cmd text eol=crlf", "mvnw text eol=lf", "pnpmw text eol=lf", "*.sh text eol=lf")) {
            assertTrue(rules.contains(rule), rule + " in " + rules);
        }
    }

    static final Pattern LABEL = Pattern.compile("^:([A-Za-z_][A-Za-z0-9_]*)\\s*$");
    static final Pattern CALL_TARGET = Pattern.compile("(?i)\\bcall\\s+:([A-Za-z_][A-Za-z0-9_]*)");
    static final Pattern GOTO_TARGET = Pattern.compile("(?i)\\bgoto\\s+:?([A-Za-z_][A-Za-z0-9_]*)");

    /** The batch lines of a generated .cmd (CR stripped); mvnw.cmd carries a PowerShell part after its batch part. */
    static List<String> batchLines(Path cmd) {
        List<String> batch = new ArrayList<>();
        for (String line : GeneratedTrees.read(cmd).replace("\r", "").split("\n")) {
            if (line.startsWith(": end batch")) {
                break;
            }
            batch.add(line);
        }
        return batch;
    }

    /** Every label a batch file calls or jumps to, minus those it does not define. EOF is built in. */
    static Set<String> undefinedLabels(List<String> batch) {
        Set<String> defined = new HashSet<>();
        Set<String> used = new HashSet<>();
        for (String line : batch) {
            String trimmed = line.trim();
            Matcher label = LABEL.matcher(trimmed);
            if (label.matches()) {
                defined.add(label.group(1).toLowerCase());
            }
            if (trimmed.regionMatches(true, 0, "rem ", 0, 4) || trimmed.regionMatches(true, 0, "@rem ", 0, 5)
                    || trimmed.startsWith("::")) {
                continue;
            }
            Matcher call = CALL_TARGET.matcher(trimmed);
            while (call.find()) {
                used.add(call.group(1).toLowerCase());
            }
            Matcher jump = GOTO_TARGET.matcher(trimmed);
            while (jump.find()) {
                used.add(jump.group(1).toLowerCase());
            }
        }
        used.remove("eof");
        used.removeAll(defined);
        return used;
    }

    // review finding B1: a truncated pnpmw.cmd called :check/:install/:run that did not exist
    @Test
    void cmdWrappersDefineEveryLabelTheyUse() {
        Path root = GeneratedTrees.root();
        for (String cmd : List.of("mvnw.cmd", "pnpmw.cmd")) {
            List<String> batch = batchLines(root.resolve(cmd));
            assertTrue(batch.size() > 10, cmd + " batch part: " + batch.size() + " lines");
            assertEquals(Set.of(), undefinedLabels(batch), cmd + " calls or jumps to labels it does not define");
        }
    }

    static final Pattern FOR_F_COMMAND = Pattern.compile("(?i)\\bfor\\s+/f\\s+\"[^\"]*usebackq[^\"]*\"\\s+%%\\w\\s+in\\s+\\(`([^`]*)`\\)");

    // review finding B2: for /f runs its command through cmd /c, which strips the outer quotes of a line that starts
    // with a quote and holds more than two; a project path with a space then breaks. "call" keeps the quotes.
    @Test
    void cmdForFCommandsStartingWithAQuoteAreCalled() {
        Path root = GeneratedTrees.root();
        for (String cmd : List.of("mvnw.cmd", "pnpmw.cmd")) {
            int found = 0;
            for (String line : batchLines(root.resolve(cmd))) {
                if (line.trim().regionMatches(true, 0, "rem ", 0, 4)) {
                    continue;
                }
                Matcher m = FOR_F_COMMAND.matcher(line);
                while (m.find()) {
                    found++;
                    String command = m.group(1);
                    if (command.startsWith("\"")) {
                        fail(cmd + ": for /f command starts with a quote, it must start with call: " + line);
                    }
                }
            }
            if (cmd.equals("pnpmw.cmd")) {
                assertTrue(found >= 2, "pnpmw.cmd for /f commands recognised: " + found);
            }
        }
    }

    /** The last non-blank, non-comment line before the line index. */
    static String previousCodeLine(List<String> batch, int index) {
        for (int i = index - 1; i >= 0; i--) {
            String t = batch.get(i).trim();
            if (t.isEmpty() || t.regionMatches(true, 0, "rem ", 0, 4) || t.equalsIgnoreCase("rem")
                    || t.regionMatches(true, 0, "@rem", 0, 4) || t.startsWith("::")) {
                continue;
            }
            return t;
        }
        return "";
    }

    static boolean isCodeLine(String line) {
        String t = line.trim();
        return !(t.isEmpty() || t.regionMatches(true, 0, "rem ", 0, 4) || t.equalsIgnoreCase("rem")
                || t.regionMatches(true, 0, "@rem", 0, 4) || t.startsWith("::"));
    }

    // review finding N5: a subroutine label reached by falling through from the code above runs it by accident
    @Test
    void cmdSubroutineLabelsAreNotReachedByFallThrough() {
        Path root = GeneratedTrees.root();
        for (String cmd : List.of("mvnw.cmd", "pnpmw.cmd")) {
            List<String> batch = batchLines(root.resolve(cmd));
            Set<String> callTargets = new HashSet<>();
            for (String line : batch) {
                if (isCodeLine(line)) {
                    Matcher call = CALL_TARGET.matcher(line.trim());
                    while (call.find()) {
                        callTargets.add(call.group(1).toLowerCase());
                    }
                }
            }
            if (cmd.equals("pnpmw.cmd")) {
                callTargets.addAll(Set.of("install", "run"));
                assertTrue(callTargets.contains("check"), "pnpmw.cmd calls :check: " + callTargets);
            }
            for (int i = 0; i < batch.size(); i++) {
                Matcher label = LABEL.matcher(batch.get(i).trim());
                if (!label.matches() || !callTargets.contains(label.group(1).toLowerCase())) {
                    continue;
                }
                String previous = previousCodeLine(batch, i);
                assertTrue(previous.matches("(?i)(exit\\s+/b\\b.*|goto\\s+.*)"),
                        cmd + ": the code before :" + label.group(1) + " can fall through into it: '" + previous + "'");
            }
        }
        List<String> pnpmw = batchLines(root.resolve("pnpmw.cmd"));
        String lastLabel = null;
        for (String line : pnpmw) {
            Matcher label = LABEL.matcher(line.trim());
            if (label.matches()) {
                lastLabel = label.group(1);
            }
        }
        assertEquals("run", lastLabel, "pnpmw.cmd: :run is the last label");
    }

    @Test
    void pnpmwCmdRunsPnpmWithArgumentsAndExitCode() {
        List<String> batch = batchLines(GeneratedTrees.root().resolve("pnpmw.cmd")).stream()
                .map(String::trim).filter(l -> !l.isEmpty()).collect(Collectors.toList());
        String joined = String.join("\n", batch);
        for (String label : List.of(":check", ":install", ":run")) {
            assertTrue(batch.contains(label), label + " is defined");
        }
        assertTrue(batch.contains("set \"PNPMW_PNPM_CLI=%PNPMW_PNPM_PACKAGE%\\bin\\pnpm.cjs\""), "pnpm.cjs is the CLI");
        assertTrue(batch.contains("set \"npm_config_manage_package_manager_versions=false\""), joined);
        assertTrue(batch.contains("set \"PATH=%NODEJS_DIR%\\node;%PATH%\""), "pinned node first on the PATH");
        String invocation = "\"%PNPMW_NODE%\" \"%PNPMW_PNPM_CLI%\" --config.manage-package-manager-versions=false %*";
        assertTrue(batch.contains(invocation), "pnpm.cjs is invoked with %*: " + joined);
        assertEquals("exit /b %ERRORLEVEL%", batch.get(batch.size() - 1), "the last line exits with pnpm's code");
        assertEquals(invocation, batch.get(batch.size() - 2), "nothing runs between pnpm and the exit");
        assertTrue(batch.indexOf(":run") < batch.indexOf(invocation), ":run precedes the invocation");
        // the version check compares both pins and the install goes through mvnw.cmd
        assertTrue(joined.contains("v%PNPMW_NODE_VERSION%") && joined.contains("%PNPMW_PNPM_VERSION%"), joined);
        assertTrue(joined.contains("set \"PNPMW_TOOLCHAIN_OK=1\""), ":check reports success");
        assertTrue(joined.contains("mvnw.cmd\"") && joined.contains(":install-node-and-pnpm"), ":install uses mvnw.cmd");
    }

    // TP-13: project rules through the .gitattributes extra fragment; generated twice without a checksum error
    @Test
    void gitattributesFragmentHook() throws Exception {
        Path root = variant("gitattributes");
        String content = GeneratedTrees.read(root.resolve(".gitattributes"));
        List<String> rules = content.lines().map(String::trim).collect(Collectors.toList());
        for (String rule : List.of("*.cmd text eol=crlf", "mvnw text eol=lf", "pnpmw text eol=lf", "*.sh text eol=lf",
                "*.psd filter=lfs diff=lfs merge=lfs -text")) {
            assertTrue(rules.contains(rule), rule + " in " + rules);
        }
        // the second generation (same directory, checksum validation on) succeeded: the recorded checksum is the file's
        assertEquals(md5(root.resolve(".gitattributes")), GeneratedTrees.trackedFiles(root).get(".gitattributes"));
        // the default tree has no project rule
        assertFalse(GeneratedTrees.read(GeneratedTrees.root().resolve(".gitattributes")).contains("lfs"));
    }

    // TP-14: the template repository keeps the template bytes (CRLF .cmd.hbs, LF scripts)
    @Test
    void templateRepositoryLineEndings() throws Exception {
        Path repo = GeneratedTrees.basedir().getParent();
        assumeTrue(Files.isDirectory(repo.resolve(".git")) || Files.isRegularFile(repo.resolve(".git")),
                "not a git work tree: " + repo);
        Process process = new ProcessBuilder("git", "ls-files", "--eol").directory(repo.toFile())
                .redirectErrorStream(true).start();
        String listing = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), listing);

        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String line : listing.split("\\R")) {
            int tab = line.indexOf('\t');
            if (tab < 0) {
                continue;
            }
            String path = line.substring(tab + 1);
            String name = path.substring(path.lastIndexOf('/') + 1);
            String index = line.substring(0, tab).trim().split("\\s+")[0];
            boolean cmdTemplate = name.endsWith(".cmd.hbs");
            boolean scriptTemplate = name.equals("judo.sh.hbs") || name.equals("pnpmw.hbs") || name.equals("mvnw.hbs")
                    || name.endsWith(".sh.hbs");
            if (cmdTemplate) {
                seen.add(name);
                if (!index.equals("i/crlf")) {
                    problems.add(path + " is " + index + ", expected i/crlf");
                }
            } else if (scriptTemplate) {
                seen.add(name);
                if (!index.equals("i/lf")) {
                    problems.add(path + " is " + index + ", expected i/lf");
                }
            }
        }
        assertTrue(seen.containsAll(Set.of("mvnw.cmd.hbs", "pnpmw.cmd.hbs", "mvnw.hbs", "pnpmw.hbs", "judo.sh.hbs")),
                "template sources tracked in git: " + seen);
        assertTrue(problems.isEmpty(), String.join("\n", problems));

        List<String> rules = Files.readAllLines(repo.resolve(".gitattributes")).stream().map(String::trim)
                .collect(Collectors.toList());
        for (String rule : List.of("*.cmd text eol=crlf", "*.cmd.hbs -text", "mvnw.hbs text eol=lf",
                "pnpmw.hbs text eol=lf", "judo.sh.hbs text eol=lf", "*.sh.hbs text eol=lf", "*.sh text eol=lf")) {
            assertTrue(rules.contains(rule), rule + " in repo .gitattributes " + rules);
        }
    }

    static List<Path> sdkmanrcFiles(Path tree) {
        return GeneratedTrees.files(tree).entrySet().stream()
                .filter(e -> e.getKey().endsWith("sdkmanrc"))
                .map(Map.Entry::getValue).collect(Collectors.toList());
    }

    // TP-29: .sdkmanrc content: java + mvnd from parameters, never maven
    @Test
    void sdkmanrcContent() {
        for (String tree : List.of("root", "root-workflow")) {
            List<Path> files = sdkmanrcFiles(GeneratedTrees.tree(tree));
            assertEquals(1, files.size(), tree + ": exactly the root .sdkmanrc, found " + files);
            assertEquals(GeneratedTrees.tree(tree).resolve(".sdkmanrc"), files.get(0));
            String content = GeneratedTrees.read(files.get(0));
            assertEquals("21.0.7-zulu", property(files.get(0), "java"), tree);
            assertEquals("1.0.2", property(files.get(0), "mvnd"), tree);
            assertFalse(content.lines().anyMatch(l -> l.startsWith("maven")), tree + " pins no maven:\n" + content);
        }
        Path variantRc = variant("toolchain").resolve(".sdkmanrc");
        assertEquals("25.0.1-tem", property(variantRc, "java"));
        assertEquals("1.0.3", property(variantRc, "mvnd"));
        assertFalse(GeneratedTrees.read(variantRc).lines().anyMatch(l -> l.startsWith("maven")));
        assertEquals(1, sdkmanrcFiles(variant("toolchain")).size(), "no application sdkmanrc");
    }
}
