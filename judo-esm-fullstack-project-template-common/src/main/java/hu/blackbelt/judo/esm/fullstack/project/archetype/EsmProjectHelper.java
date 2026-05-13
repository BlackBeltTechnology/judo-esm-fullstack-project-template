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

import com.github.jknack.handlebars.internal.lang3.StringUtils;
import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import lombok.extern.java.Log;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;

@Log
@TemplateHelper
public class EsmProjectHelper extends StaticMethodValueResolver {

    /**
     * Legacy alias of {@link #snakeName(String)}. Preserved for backward
     * compatibility with any external callers; new template code SHOULD prefer
     * {@code snakeName} for clarity.
     */
    public static String plainName(String input) {
        return snakeName(input);
    }

    // -------------------------------------------------------------------------
    // Identifier-shape helpers (JNG-6395 helper-based dash support)
    //
    // These three helpers are the single source of truth for converting
    // {@code model.name} (raw user input from -DmodelName, which may include
    // dashes, underscores, mixed casing, or PascalCase) into the identifier
    // shapes consumed by .hbs templates.
    //
    //   - kebabName  -> lowercase, dash-joined tokens     (Maven artifactIds,
    //                                                       Karaf feature ids,
    //                                                       Docker image names)
    //   - snakeName  -> lowercase, underscore-joined      (Java packages,
    //                                                       OSGi Bundle-SymbolicName)
    //   - pascalName -> capitalized tokens, no separator  (Java class names)
    //
    // All three are pure, idempotent, and equivalent across legal input
    // casings of the same concept (TestFoo == testFoo == test-foo == test_foo).
    // Contract pinned by EsmProjectHelperTest.
    // -------------------------------------------------------------------------

    public static String kebabName(String input) {
        return String.join("-", tokenize(input));
    }

    public static String snakeName(String input) {
        return String.join("_", tokenize(input));
    }

    public static String pascalName(String input) {
        return tokenize(input).stream()
                .map(t -> Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .collect(Collectors.joining());
    }

    /**
     * Splits the input into lowercased word tokens. Tokenization rules
     * (applied in order):
     * <ol>
     *   <li>Split on any run of {@code [-_./:#\s]}. Empty fragments discarded.</li>
     *   <li>For each fragment, further split on camelCase / acronym / digit
     *       boundaries: {@code aA}, {@code AAa} (acronym ends one char before
     *       next lower-case run), {@code aN}, {@code Na}.</li>
     *   <li>Lowercase each resulting token.</li>
     *   <li>Discard empty tokens.</li>
     * </ol>
     */
    private static List<String> tokenize(String input) {
        if (input == null || input.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        // Step 1: split on explicit separators
        String[] fragments = input.split("[\\-_./:#\\s]+");
        java.util.List<String> tokens = new java.util.ArrayList<>();
        for (String fragment : fragments) {
            if (fragment.isEmpty()) continue;
            // Step 2: split on camelCase / acronym boundaries.
            // (?<=[a-z0-9])(?=[A-Z])  -> 'aB' or '2B' (also 'v2Model' -> 'v2|Model')
            // (?<=[A-Z])(?=[A-Z][a-z]) -> 'HTTPServer' -> 'HTTP|Server'
            // Digits stay glued to the adjacent letter run (so 'v2' is one token).
            String[] subTokens = fragment.split(
                    "(?<=[a-z0-9])(?=[A-Z])" +
                    "|(?<=[A-Z])(?=[A-Z][a-z])");
            for (String sub : subTokens) {
                if (!sub.isEmpty()) {
                    tokens.add(sub.toLowerCase());
                }
            }
        }
        return tokens;
    }

    public static String pathName(String fqName) {
        return fqName
                .replaceAll("\\.", "__")
                .replaceAll("::", "__")
                .replaceAll("#", "__")
                .replaceAll("/", "__")
                .replaceAll("([a-z])([A-Z]+)", "$1_$2")
                .toLowerCase();
    }

    public static String filePathName(String fqName) {
        return fqName
                .replaceAll("\\.", File.separator)
                .replaceAll("::", File.separator)
                .replaceAll("#", File.separator)
                .replaceAll("/", File.separator)
                .replaceAll("([a-z])([A-Z]+)", "$1" + File.separator + "$2")
                .toLowerCase();
    }

    public static String path(String fqName) {
        String fq = pathName(fqName);
        if (fq.lastIndexOf("__") > -1) {
            return fq.substring(fq.lastIndexOf("__") + 2);
        } else {
            return fq;
        }
    }

    public static String packageName(String packageName) {
        List<String> nameTokens = stream(packageName
                .split("::"))
                .collect(Collectors.toList());
        if (nameTokens.size() > 2) {
            nameTokens.remove(0);
            nameTokens.remove(nameTokens.size() - 1);
            return nameTokens.stream()
                    .map(s -> StringUtils.capitalize(
                            stream(s.replaceAll("#", "::")
                                    .replaceAll("\\.", "::")
                                    .replaceAll("/", "::")
                                    .replaceAll("_", "::")
                                    .split("::"))
                                    .map(t -> StringUtils.capitalize(t))
                                    .collect(Collectors.joining())
                    ))
                    .collect(Collectors.joining());
        }
        return null;
    }

    public static String modelName(String fqName) {
        String[] splitted = fqName.split("::");
        return fqClass(stream(splitted)
                .map(s -> StringUtils.capitalize(s))
                .findFirst().get());
    }

    @Deprecated
    public static String fqClass(String fqName) {
        return stream(fqName.replaceAll("#", "::")
                .replaceAll("\\.", "::")
                .replaceAll("/", "::")
                .replaceAll("_", "::")
                .split("::"))
                .map(s -> StringUtils.capitalize(s))
                .collect(Collectors.joining());
    }

    public static String fqClassWithoutModel(String fqName) {
        return stream(fqName.replaceAll("#", "::")
                .replaceAll("\\.", "::")
                .replaceAll("/", "::")
                .split("::"))
                .skip(1)
                .map(s -> StringUtils.capitalize(s))
                .collect(Collectors.joining());
    }


    public static String capitalizeEL(String str) {
        if (str == null) {
            return null;
        }
        String retStr = str;
        try { // We can face index out of bound exception if the string is null
            retStr = str.substring(0, 1).toUpperCase() + str.substring(1);
        }catch (Exception e){}
        return retStr;
    }

    public static Collection<String> resolveFrontendType(String frontend) {
        Collection<String> ret = Arrays.asList("react");
        if (frontend != null) {
            ret = stream(frontend.split(",")).map(s -> s.trim()).collect(Collectors.toList());
        }
        return ret;
    }

    public static Boolean isReact(String frontend) {
        return resolveFrontendType(frontend).contains("react");
    }

    public static Boolean isMultipleFrontend(String frontend) {
        return resolveFrontendType(frontend).size() > 1;
    }

    public static String frontendTypePostfix(String frontend, String whenMultiple) {
        if (isMultipleFrontend(frontend)) {
            return whenMultiple;
        } else {
            return "";
        }
    }

    public static String keycloakThemeFolder(Model model, String projectPostfix) {
        return model.getName().toLowerCase() + (projectPostfix != null ? projectPostfix : "") + "-theme";
    }

    /**
     * Generates a documentation link that transforms based on the output context.
     *
     * When enableAgentCli=false: always returns standard markdown link
     * When enableAgentCli=true AND currentSkill is provided:
     *   - Cross-skill references become skill text references
     *   - All README.md references are transformed to SKILL.md
     * When generating to agent-docs (currentSkill is null/empty/"agent-docs"): returns standard markdown link
     *
     * @param targetPath The relative path to the target document (e.g., "../frontend/README.md")
     * @param linkText The text to display for the link
     * @param currentSkill The current skill context (e.g., "backend") or null/empty for agent-docs output
     * @return Formatted link or skill reference
     */
    public static String docLink(String targetPath, String linkText, String currentSkill) {
        // If no skill context provided, output standard markdown link (agent-docs mode)
        // The skill context parameter determines the output mode:
        // - null/empty/"agent-docs" = agent-docs output (README.md links)
        // - any other value = skills output (SKILL.md links, cross-skill refs)
        if (currentSkill == null || currentSkill.isEmpty() || "agent-docs".equals(currentSkill)) {
            return "[" + linkText + "](" + targetPath + ")";
        }

        // Skills mode - check if this is a cross-skill reference
        if (isCrossSkillReference(targetPath)) {
            String targetSkill = extractSkillFromPath(targetPath);
            if (targetSkill != null && !targetSkill.equals(currentSkill)) {
                return linkText + " (see `judo-" + targetSkill + "-docs` skill)";
            }
        }

        // Skills mode - transform README.md to SKILL.md for local references
        String transformedPath = transformReadmeToSkill(targetPath);
        return "[" + linkText + "](" + transformedPath + ")";
    }

    /**
     * Transforms README.md references to SKILL.md in a path.
     * Works for: ./README.md, ../README.md, ../../README.md, etc.
     *
     * @param path The path to transform
     * @return Path with README.md replaced by SKILL.md
     */
    private static String transformReadmeToSkill(String path) {
        if (path == null) {
            return null;
        }
        return path.replace("README.md", "SKILL.md");
    }
    
    /**
     * Version for agent-docs output (no skill context).
     * Use this when generating agent-docs where all links should be standard markdown.
     */
    public static String docLinkSimple(String targetPath, String linkText) {
        return "[" + linkText + "](" + targetPath + ")";
    }

    /**
     * Generates a link to the local hub file (README.md or SKILL.md).
     *
     * When generating for skills (CLI mode with skill context), outputs SKILL.md.
     * When generating for agent-docs (no skill context), outputs README.md.
     *
     * @param linkText The text to display for the link
     * @param currentSkill The current skill context (e.g., "backend") or null/empty for agent-docs
     * @return Formatted markdown link to the hub file
     */
    public static String localHubLink(String linkText, String currentSkill) {
        // The skill context parameter determines the output mode:
        // - null/empty/"agent-docs" = agent-docs output (README.md)
        // - any other value = skills output (SKILL.md)
        if (currentSkill == null || currentSkill.isEmpty() || "agent-docs".equals(currentSkill)) {
            return "[" + linkText + "](./README.md)";
        }

        // Skills mode - output SKILL.md
        return "[" + linkText + "](./SKILL.md)";
    }

    /**
     * Returns the hub filename based on context (README.md or SKILL.md).
     * Useful when you need just the filename without building a full link.
     *
     * @param currentSkill The current skill context or null for agent-docs
     * @return "SKILL.md" for skill context, "README.md" otherwise
     */
    public static String hubFilename(String currentSkill) {
        // The skill context parameter determines the output mode
        if (currentSkill == null || currentSkill.isEmpty() || "agent-docs".equals(currentSkill)) {
            return "README.md";
        }
        return "SKILL.md";
    }
    
    /**
     * Checks if a path is a cross-skill reference (exits the current directory).
     */
    private static boolean isCrossSkillReference(String path) {
        if (path == null) {
            return false;
        }
        // Cross-skill refs start with ../ and go to a different top-level directory
        return path.startsWith("../") && countParentTraversals(path) >= 1;
    }
    
    /**
     * Counts the number of parent directory traversals (../) at the start of a path.
     */
    private static int countParentTraversals(String path) {
        int count = 0;
        String[] parts = path.split("/");
        for (String part : parts) {
            if ("..".equals(part)) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }
    
    /**
     * Extracts the target skill name from a relative path.
     * For example: "../frontend/README.md" returns "frontend"
     *              "../integration-testing/README.md" returns "integration-testing"
     */
    private static String extractSkillFromPath(String path) {
        if (path == null || !path.startsWith("../")) {
            return null;
        }
        
        String[] parts = path.split("/");
        int parentCount = countParentTraversals(path);
        
        // The skill directory is right after the parent traversals
        if (parts.length > parentCount) {
            return parts[parentCount];
        }
        
        return null;
    }

}
