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

import org.apache.commons.lang3.StringUtils;
import hu.blackbelt.judo.generator.commons.StaticMethodValueResolver;
import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import lombok.extern.java.Log;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;

@Log
@TemplateHelper
public class EsmProjectHelper extends StaticMethodValueResolver {

    /** The classic, model-generated React frontend implementation. */
    public static final String REACT_FRONTEND_TYPE = "react";

    /** The model-driven runtime frontend implementation. */
    public static final String RUNTIME_FRONTEND_TYPE = "runtime";

    public static String plainName(String input) {
        return input
//                .replaceAll("[^\\\\u(\\p{XDigit}{4})]", "_")
                .replaceAll("[^\\.A-Za-z0-9_]", "_").toLowerCase();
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

    /**
     * The frontend implementations a project may declare in {@code frontendType}.
     */
    public static final List<String> SUPPORTED_FRONTEND_TYPES = List.of(REACT_FRONTEND_TYPE, RUNTIME_FRONTEND_TYPE);

    /**
     * Resolves the declared frontend implementations. An absent or blank declaration means {@code react},
     * preserving the behaviour of projects that never declared the parameter.
     *
     * @param frontend the raw, possibly comma-separated {@code frontendType} value
     * @return the declared implementations, in declaration order
     * @throws IllegalArgumentException if any entry is not a supported frontend implementation, or if the
     *         model-driven runtime is declared together with another implementation
     */
    public static Collection<String> resolveFrontendType(String frontend) {
        List<String> ret = List.of(REACT_FRONTEND_TYPE);
        if (frontend != null) {
            List<String> declared = stream(frontend.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
            if (!declared.isEmpty()) {
                ret = declared;
            }
        }
        ret.forEach(EsmProjectHelper::validateFrontendType);
        if (ret.contains(RUNTIME_FRONTEND_TYPE) && ret.size() > 1) {
            throw new IllegalArgumentException("The '" + RUNTIME_FRONTEND_TYPE
                    + "' frontend cannot be combined with another frontend implementation; it is deployed on its"
                    + " own. Declare 'frontendType=" + RUNTIME_FRONTEND_TYPE + "' alone.");
        }
        return ret;
    }

    /**
     * Fails with an explanatory message when the given value is not a supported frontend implementation.
     *
     * @param frontendType a single frontend implementation name
     */
    public static void validateFrontendType(String frontendType) {
        if (!SUPPORTED_FRONTEND_TYPES.contains(frontendType)) {
            throw new IllegalArgumentException("Unsupported frontend type: '" + frontendType
                    + "'. Supported values are: " + String.join(", ", SUPPORTED_FRONTEND_TYPES) + ".");
        }
    }

    public static Boolean isReact(String frontend) {
        return resolveFrontendType(frontend).contains(REACT_FRONTEND_TYPE);
    }

    public static Boolean isRuntime(String frontend) {
        return resolveFrontendType(frontend).contains(RUNTIME_FRONTEND_TYPE);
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

}
