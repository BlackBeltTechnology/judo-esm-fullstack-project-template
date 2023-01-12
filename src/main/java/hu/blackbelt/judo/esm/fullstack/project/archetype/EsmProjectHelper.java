package hu.blackbelt.judo.esm.fullstack.project.archetype;

import com.github.jknack.handlebars.internal.lang3.StringUtils;
import lombok.SneakyThrows;
import lombok.extern.java.Log;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.List;
import java.util.stream.Collectors;

import static java.util.Arrays.stream;

@Log
public class EsmProjectHelper {

    @SneakyThrows
    public static void registerSpEL(StandardEvaluationContext context) {
        // context.registerFunction("getMessages", ProjectHelper.class.getDeclaredMethod("getMessages", new Class[]{Application.class}));
        context.registerFunction("plainName", EsmProjectHelper.class.getDeclaredMethod("plainName", new Class[]{String.class}));
        context.registerFunction("cleanup", EsmProjectHelper.class.getDeclaredMethod("cleanup", new Class[]{String.class}));
        context.registerFunction("pathName", EsmProjectHelper.class.getDeclaredMethod("pathName", new Class[]{String.class}));
        context.registerFunction("fqClass", EsmProjectHelper.class.getDeclaredMethod("fqClass", new Class[]{String.class}));
        context.registerFunction("fqClassWithoutModel", EsmProjectHelper.class.getDeclaredMethod("fqClassWithoutModel", new Class[]{String.class}));
        context.registerFunction("path", EsmProjectHelper.class.getDeclaredMethod("path", new Class[]{String.class}));
        context.registerFunction("packageName", EsmProjectHelper.class.getDeclaredMethod("packageName", new Class[]{String.class}));
        context.registerFunction("modelName", EsmProjectHelper.class.getDeclaredMethod("modelName", new Class[]{String.class}));
        context.registerFunction("capitalize", EsmProjectHelper.class.getDeclaredMethod("capitalizeEL", new Class[]{String.class}));
        //        context.registerFunction("groupId", ProjectHelper.class.getDeclaredMethod("groupId", new Class[]{String.class}));
    }

    public static String plainName(String input) {
        return input
//                .replaceAll("[^\\\\u(\\p{XDigit}{4})]", "_")
                .replaceAll("[^\\.A-Za-z0-9_]", "_").toLowerCase();
    }

    public static String cleanup(String string) {
        return string.replaceAll("[\\n\\t ]", "");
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

    public static String resolveFrontendType(String frontend) {
        return frontend != null ? frontend : "flutter";
    }

    public static Boolean isFlutter(String frontend) {
        return frontend == null || frontend.equals("flutter");
    }

    public static Boolean isReact(String frontend) {
        return !isFlutter(frontend);
    }
}
